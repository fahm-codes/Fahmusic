"""Fahmusic backend: YouTube audio search, streaming proxy, download, radio mix & lyrics."""

from __future__ import annotations

import asyncio
import html
import os
import mimetypes
import re
import time
from pathlib import Path
from typing import Any
from urllib.parse import quote

import httpx
import yt_dlp
from fastapi import FastAPI, HTTPException, Query, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, JSONResponse, StreamingResponse
from fastapi.staticfiles import StaticFiles

ROOT_DIR = Path(__file__).resolve().parent.parent
FRONTEND_DIR = ROOT_DIR / "frontend"

VIDEO_ID_RE = re.compile(r"^[A-Za-z0-9_-]{11}$")
SPOTIFY_PLAYLIST_URL_RE = re.compile(
    r"^https://open\.spotify\.com/playlist/([A-Za-z0-9]+)(?:[/?#].*)?$",
    re.IGNORECASE,
)
SPOTIFY_TRACK_ROW_RE = re.compile(
    r'<li\b[^>]*data-testid="tracklist-row-\d+"[^>]*>(.*?)</li>',
    re.IGNORECASE | re.DOTALL,
)
CLEAN_TITLE_RE = re.compile(
    r"\s*[\(\[](?:official\s*(?:music\s*)?video|official\s*audio|lyric(?:s)?(?:\s*video)?|hd|4k|mv|full\s*video|audio)[\)\]]",
    re.IGNORECASE,
)

# ponytail: single-process in-memory TTL caches; swap for Redis/SQLite if running multiple workers.
STREAM_CACHE: dict[str, tuple[float, dict[str, Any]]] = {}
HOME_CACHE: dict[str, tuple[float, dict[str, Any]]] = {}
STREAM_TTL_SECONDS = 1800
HOME_TTL_SECONDS = 6 * 3600

app = FastAPI(title="Fahmusic API", version="1.1.5")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
    expose_headers=["Content-Length", "Content-Range", "Accept-Ranges", "Content-Disposition"],
)

NEGATIVE_MUSIC_KEYWORDS = (
    "cover", "live", "acoustic", "karaoke", "reaction", "unplugged",
    "mashup", "jukebox", "nonstop", "non-stop", "full album", "compilation",
    "playlist", "1 hour", "2 hour", "3 hour", "lesson", "grammar",
    "tutorial", "explained", "lecture", "syllabus", "class ", "chapter ",
    "byakoron", "ব্যাকরণ", "সমাস", "ক্লাস",
    "short film", "natok", "telefilm", "drama", "web series", "vlog", "prank",
)

REGIONAL_TRENDING: dict[str, tuple[str, str]] = {
    "BD": ("Trending in Bangladesh", "bangla hit songs official audio"),
    "IN": ("Trending in India", "hindi bollywood hit songs official audio"),
    "PK": ("Trending in Pakistan", "pakistani pop coke studio official audio"),
    "GB": ("Trending in UK", "uk top hits official audio"),
    "US": ("Trending in US", "billboard hot 100 official audio"),
    "CA": ("Trending in Canada", "canada top hits official audio"),
    "AU": ("Trending in Australia", "australia top hits official audio"),
    "AE": ("Trending in UAE", "arabic english top hits official audio"),
    "JP": ("Trending in Japan", "j-pop top hits official audio"),
    "KR": ("Trending in South Korea", "k-pop top hits official audio"),
    "GLOBAL": ("Global Top Hits", "global top music hits official audio"),
}

HOME_SECTIONS = [
    ("Bangla Bands & Indie", "Amar Kobita BAGDHARA official audio"),
    ("Pakistani & Coke Studio", "Jhol Coke Studio official audio"),
    ("Hindi Romance & OSTs", "Khat Navjot Ahuja official audio"),
    ("Global Pop & Crossover", "The Weeknd official audio"),
]

WRAPPED_CACHE: dict[str, tuple[float, dict[str, Any]]] = {}
WRAPPED_TTL_SECONDS = 1800


def _validate_video_id(video_id: str) -> str:
    if not VIDEO_ID_RE.match(video_id):
        raise HTTPException(status_code=400, detail="অবৈধ ভিডিও আইডি।")
    return video_id


def _decode_spotify_text(raw: str) -> str:
    text = re.sub(r"<[^>]*>", "", raw)
    return html.unescape(re.sub(r"\s+", " ", text)).replace("\xa0", " ").strip()


def _thumbnail_for(video_id: str, entry: dict[str, Any] | None = None) -> str:
    if entry:
        thumbs = entry.get("thumbnails") or []
        if thumbs and isinstance(thumbs, list):
            url = thumbs[-1].get("url")
            if url:
                return url
        if entry.get("thumbnail"):
            return entry["thumbnail"]
    return f"https://i.ytimg.com/vi/{video_id}/hqdefault.jpg"


def _normalize_entry(entry: dict[str, Any]) -> dict[str, Any] | None:
    vid = entry.get("id")
    if not vid or not VIDEO_ID_RE.match(str(vid)):
        return None
    title = (entry.get("title") or "").strip()
    if not title or title in ("[Deleted video]", "[Private video]"):
        return None
    artist = (
        entry.get("channel")
        or entry.get("uploader")
        or entry.get("artist")
        or "অজানা শিল্পী"
    )
    artist = re.sub(r"\s*-\s*Topic$", "", str(artist)).strip()
    duration = entry.get("duration")
    return {
        "id": str(vid),
        "title": title,
        "artist": artist,
        "duration": int(duration) if isinstance(duration, (int, float)) else 0,
        "thumbnail": _thumbnail_for(str(vid), entry),
    }


def _ydl_extract(target: str, opts: dict[str, Any]) -> dict[str, Any]:
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(target, download=False)
    return info or {}


def _is_valid_single_music_track(item: dict[str, Any]) -> bool:
    title = (item.get("title") or "").lower()
    artist = (item.get("artist") or "").lower()
    if any(kw in title for kw in NEGATIVE_MUSIC_KEYWORDS):
        return False
    if any(bad in artist for bad in ("education", "academy", "grammar")):
        return False
    dur = int(item.get("duration") or 0)
    if 0 < dur < 35 or dur > 600:
        return False
    return True


def _parse_iso_duration(iso: str) -> int:
    m = re.match(r"^PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?$", iso or "")
    if not m:
        return 0
    return int(m.group(1) or 0) * 3600 + int(m.group(2) or 0) * 60 + int(m.group(3) or 0)


def _search_youtube_data_api_sync(query: str, limit: int, region: str) -> list[dict[str, Any]]:
    api_key = os.getenv("FAHMUSIC_YOUTUBE_API_KEY", "").strip()
    if not api_key:
        return []
    params: dict[str, Any] = {
        "part": "snippet",
        "type": "video",
        "videoCategoryId": "10",
        "maxResults": min(limit * 2, 50),
        "q": f"{query} -cover -live -acoustic",
        "key": api_key,
    }
    if region and region != "GLOBAL":
        params["regionCode"] = region
    with httpx.Client(timeout=10.0) as client:
        r = client.get("https://www.googleapis.com/youtube/v3/search", params=params)
        if r.status_code != 200:
            return []
        raw_items = r.json().get("items") or []
        candidates: list[dict[str, Any]] = []
        for obj in raw_items:
            vid = (obj.get("id") or {}).get("videoId")
            snip = obj.get("snippet") or {}
            if not vid or not VIDEO_ID_RE.match(vid):
                continue
            title = html.unescape((snip.get("title") or "").strip())
            if not title:
                continue
            thumbs = snip.get("thumbnails") or {}
            thumb = (thumbs.get("high") or thumbs.get("medium") or thumbs.get("default") or {}).get("url")
            candidates.append({
                "id": vid,
                "title": title,
                "artist": re.sub(r"\s*-\s*Topic$", "", (snip.get("channelTitle") or "Unknown Artist")).strip(),
                "duration": 0,
                "thumbnail": thumb or _thumbnail_for(vid),
            })
        if candidates:
            vr = client.get(
                "https://www.googleapis.com/youtube/v3/videos",
                params={"part": "contentDetails", "id": ",".join(c["id"] for c in candidates), "key": api_key},
            )
            if vr.status_code == 200:
                dmap = {
                    i["id"]: _parse_iso_duration((i.get("contentDetails") or {}).get("duration", ""))
                    for i in (vr.json().get("items") or [])
                    if i.get("id")
                }
                for c in candidates:
                    c["duration"] = dmap.get(c["id"], 0)
        return [c for c in candidates if _is_valid_single_music_track(c)][:limit]


def _search_sync(query: str, limit: int, region: str = "GLOBAL", music_only: bool = True) -> list[dict[str, Any]]:
    if music_only:
        api_hits = _search_youtube_data_api_sync(query, limit, region)
        if api_hits:
            return api_hits
    opts = {
        "quiet": True,
        "no_warnings": True,
        "extract_flat": "in_playlist",
        "skip_download": True,
        "ignoreerrors": True,
    }
    search_q = f"{query} song -cover -live -acoustic -grammar -lesson" if music_only else query
    info = _ydl_extract(f"ytsearch{min(limit * 2, 40)}:{search_q}", opts)
    entries = info.get("entries") or []
    results: list[dict[str, Any]] = []
    seen: set[str] = set()
    for entry in entries:
        if not entry:
            continue
        item = _normalize_entry(entry)
        if not item or item["id"] in seen:
            continue
        if music_only and not _is_valid_single_music_track(item):
            continue
        seen.add(item["id"])
        results.append(item)
        if len(results) >= limit:
            break
    return results


def _radio_sync(
    video_id: str,
    limit: int,
    fallback_query: str = "",
    mode: str = "song",
    artist: str = "",
    region: str = "GLOBAL",
    exclude_ids: set[str] | None = None,
) -> list[dict[str, Any]]:
    excluded = set(exclude_ids or ())
    if video_id:
        excluded.add(video_id)
    results: list[dict[str, Any]] = []
    seen: set[str] = set()

    def add_items(items: list[dict[str, Any]]) -> None:
        for item in items:
            if not item:
                continue
            iid = item.get("id")
            if not iid or iid in excluded or iid in seen:
                continue
            if not _is_valid_single_music_track(item):
                continue
            seen.add(iid)
            results.append(item)
            if len(results) >= limit:
                return

    # 1. Prefer YouTube Data API v3 (type=video, videoCategoryId=10) when configured
    seed_query = (
        f"{artist} similar artists official audio" if mode == "artist" and artist
        else f"{fallback_query} {artist} similar song official audio".strip()
        if (fallback_query or artist)
        else REGIONAL_TRENDING.get(region, REGIONAL_TRENDING["GLOBAL"])[1]
    )
    api_hits = _search_youtube_data_api_sync(seed_query, limit + 8, region)
    if api_hits:
        add_items(api_hits)

    # 2. For Song Radio, also expand YouTube RD mix playlist via yt-dlp
    if len(results) < limit and mode != "artist" and video_id and VIDEO_ID_RE.match(video_id):
        opts = {
            "quiet": True,
            "no_warnings": True,
            "extract_flat": "in_playlist",
            "playlistend": limit + 10,
            "skip_download": True,
            "ignoreerrors": True,
        }
        try:
            info = _ydl_extract(
                f"https://www.youtube.com/watch?v={video_id}&list=RD{video_id}",
                opts,
            )
            normalized = [_normalize_entry(e) for e in (info.get("entries") or []) if e]
            add_items([n for n in normalized if n])
        except Exception:
            pass

    # 3. Fallback search by artist / mood / region so playback never stalls
    if len(results) < limit:
        search_target = (
            f"{artist} official audio" if mode == "artist" and artist
            else f"{artist or fallback_query or 'global hits'} official audio"
        )
        try:
            add_items(_search_sync(search_target, limit + 8, region, True))
        except Exception:
            pass

    return results[:limit]


def _resolve_stream_sync(video_id: str) -> dict[str, Any]:
    opts = {
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
        "skip_download": True,
        "format": "bestaudio[ext=m4a]/bestaudio[ext=webm]/bestaudio/best",
        "geo_bypass": True,
    }
    url = f"https://www.youtube.com/watch?v={video_id}"
    info = _ydl_extract(url, opts)
    stream_url = info.get("url")
    if not stream_url:
        raise RuntimeError("অডিও স্ট্রিম পাওয়া যায়নি।")

    ext = info.get("ext") or "m4a"
    mime_map = {
        "m4a": "audio/mp4",
        "mp4": "audio/mp4",
        "webm": "audio/webm",
        "opus": "audio/webm",
        "mp3": "audio/mpeg",
        "ogg": "audio/ogg",
    }
    content_type = mime_map.get(ext) or mimetypes.guess_type(f"a.{ext}")[0] or "audio/mp4"
    meta = _normalize_entry(info) or {
        "id": video_id,
        "title": info.get("title") or video_id,
        "artist": info.get("uploader") or "অজানা শিল্পী",
        "duration": int(info.get("duration") or 0),
        "thumbnail": _thumbnail_for(video_id, info),
    }
    return {
        **meta,
        "stream_url": stream_url,
        "ext": ext,
        "content_type": content_type,
        "headers": info.get("http_headers") or {},
    }


async def _get_stream_info(video_id: str, force_refresh: bool = False) -> dict[str, Any]:
    now = time.time()
    cached = STREAM_CACHE.get(video_id)
    if cached and not force_refresh and cached[0] > now:
        return cached[1]
    try:
        info = await asyncio.to_thread(_resolve_stream_sync, video_id)
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"গানটি লোড করা যায়নি: {exc}") from exc
    STREAM_CACHE[video_id] = (now + STREAM_TTL_SECONDS, info)
    return info


def _safe_filename(title: str, ext: str) -> str:
    cleaned = re.sub(r'[\\/:*?"<>|\r\n]+', " ", title).strip()
    cleaned = re.sub(r"\s+", " ", cleaned)[:120] or "fahmusic-track"
    return f"{cleaned}.{ext}"


def _clean_lyrics_query(text: str) -> str:
    cleaned = CLEAN_TITLE_RE.sub("", text or "")
    cleaned = re.sub(r"\s*\|.*$", "", cleaned)
    cleaned = re.sub(r"\s*-\s*Topic$", "", cleaned, flags=re.IGNORECASE)
    return cleaned.strip()


@app.get("/api/health")
async def health() -> dict[str, Any]:
    return {
        "ok": True,
        "app": "Fahmusic",
        "version": "1.1.5",
        "yt_dlp": yt_dlp.version.__version__,
        "youtube_api_enabled": bool(os.getenv("FAHMUSIC_YOUTUBE_API_KEY", "").strip()),
    }


@app.get("/api/spotify/playlist")
async def spotify_playlist(
    url: str = Query(..., min_length=1, max_length=500),
) -> dict[str, Any]:
    match = SPOTIFY_PLAYLIST_URL_RE.fullmatch(url.strip())
    if not match:
        raise HTTPException(
            status_code=400,
            detail="Paste a public Spotify playlist URL.",
        )

    playlist_id = match.group(1)
    canonical_url = f"https://open.spotify.com/playlist/{playlist_id}"
    headers = {
        "User-Agent": "Fahmusic/1.0",
    }
    try:
        async with httpx.AsyncClient(timeout=15.0, follow_redirects=True) as client:
            metadata_response = await client.get(
                "https://open.spotify.com/oembed",
                params={"url": canonical_url},
                headers=headers,
            )
            metadata_response.raise_for_status()
            metadata = metadata_response.json()

            embed_response = await client.get(
                f"https://open.spotify.com/embed/playlist/{playlist_id}",
                headers={
                    "User-Agent": (
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 "
                        "Chrome/131.0 Mobile Safari/537.36"
                    ),
                },
            )
            embed_response.raise_for_status()
    except httpx.HTTPError as exc:
        raise HTTPException(
            status_code=502,
            detail="Spotify could not load this public playlist.",
        ) from exc
    except ValueError as exc:
        raise HTTPException(
            status_code=502,
            detail="Spotify returned invalid playlist metadata.",
        ) from exc

    tracks = []
    for index, row_match in enumerate(SPOTIFY_TRACK_ROW_RE.finditer(embed_response.text)):
        row = row_match.group(1)
        title_match = re.search(r"<h3\b[^>]*>(.*?)</h3>", row, re.IGNORECASE | re.DOTALL)
        artist_match = re.search(r"<h4\b[^>]*>(.*?)</h4>", row, re.IGNORECASE | re.DOTALL)
        duration_match = re.search(
            r'data-testid="duration-cell"[^>]*>(.*?)</div>',
            row,
            re.IGNORECASE | re.DOTALL,
        )
        title = _decode_spotify_text(title_match.group(1)) if title_match else ""
        artist = _decode_spotify_text(artist_match.group(1)) if artist_match else ""
        if not title or not artist:
            continue
        duration_text = _decode_spotify_text(duration_match.group(1)) if duration_match else ""
        duration_parts = [int(part) for part in duration_text.split(":") if part.isdigit()]
        duration = (
            duration_parts[0] * 60 + duration_parts[1]
            if len(duration_parts) == 2
            else duration_parts[0] * 3600 + duration_parts[1] * 60 + duration_parts[2]
            if len(duration_parts) == 3
            else 0
        )
        tracks.append({
            "id": f"spotify_{playlist_id}_{index}",
            "title": title,
            "artist": artist,
            "duration": duration,
            "thumbnail": str(metadata.get("thumbnail_url") or ""),
        })
        if len(tracks) >= 200:
            break

    name = str(metadata.get("title") or "").strip()
    if not name or not tracks:
        raise HTTPException(
            status_code=502,
            detail="Spotify returned no public track listing for this playlist.",
        )
    return {
        "id": playlist_id,
        "name": name,
        "cover": str(metadata.get("thumbnail_url") or ""),
        "tracks": tracks,
    }


@app.get("/api/home")
async def home(
    region: str = Query("BD", max_length=10),
) -> dict[str, Any]:
    reg = region.strip().upper()
    if reg not in REGIONAL_TRENDING:
        reg = "GLOBAL"
    now = time.time()
    cached = HOME_CACHE.get(reg)
    if cached and cached[0] > now:
        return cached[1]

    regional_title, regional_query = REGIONAL_TRENDING[reg]
    all_defs = [(regional_title, regional_query), *HOME_SECTIONS]

    async def load_section(label: str, query: str) -> dict[str, Any]:
        try:
            tracks = await asyncio.to_thread(_search_sync, query, 10, reg, True)
        except Exception:
            tracks = []
        return {"title": label, "query": query, "tracks": tracks}

    sections = await asyncio.gather(*(load_section(t, q) for t, q in all_defs))
    payload = {
        "version": "1.1.5",
        "region": reg,
        "radio_mode": "auto",
        "sections": [s for s in sections if s["tracks"]],
    }
    if payload["sections"]:
        HOME_CACHE[reg] = (now + HOME_TTL_SECONDS, payload)
    return payload


@app.get("/api/search")
async def search(
    q: str = Query(..., min_length=1, max_length=150),
    limit: int = Query(15, ge=1, le=30),
    region: str = Query("GLOBAL", max_length=10),
    music_only: bool = Query(True),
) -> dict[str, Any]:
    reg = region.strip().upper()
    if reg not in REGIONAL_TRENDING:
        reg = "GLOBAL"
    try:
        tracks = await asyncio.to_thread(_search_sync, q.strip(), limit, reg, music_only)
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Search failed: {exc}") from exc
    return {"query": q.strip(), "region": reg, "music_only": music_only, "tracks": tracks}


@app.get("/api/radio/auto")
async def radio_auto(
    seed_id: str = Query("", max_length=20),
    q: str = Query("", max_length=150),
    artist: str = Query("", max_length=150),
    mode: str = Query("song", max_length=20),
    region: str = Query("GLOBAL", max_length=10),
    limit: int = Query(18, ge=1, le=30),
    exclude: str = Query("", max_length=1200),
) -> dict[str, Any]:
    reg = region.strip().upper()
    if reg not in REGIONAL_TRENDING:
        reg = "GLOBAL"
    norm_mode = "artist" if mode.strip().lower() == "artist" else "song"
    clean_seed = seed_id.strip() if VIDEO_ID_RE.match(seed_id.strip()) else ""
    excluded = {x.strip() for x in exclude.split(",") if x.strip()}
    try:
        tracks = await asyncio.to_thread(
            _radio_sync,
            clean_seed,
            limit,
            q.strip(),
            norm_mode,
            artist.strip(),
            reg,
            excluded,
        )
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Auto Radio failed: {exc}") from exc
    return {
        "mode": norm_mode,
        "seed_id": clean_seed,
        "artist": artist.strip(),
        "region": reg,
        "tracks": tracks,
    }


@app.get("/api/radio/{video_id}")
async def radio(
    video_id: str,
    limit: int = Query(20, ge=1, le=30),
    q: str = Query("", max_length=150),
    artist: str = Query("", max_length=150),
    mode: str = Query("song", max_length=20),
    region: str = Query("GLOBAL", max_length=10),
) -> dict[str, Any]:
    vid = _validate_video_id(video_id)
    reg = region.strip().upper() if region.strip().upper() in REGIONAL_TRENDING else "GLOBAL"
    norm_mode = "artist" if mode.strip().lower() == "artist" else "song"
    try:
        tracks = await asyncio.to_thread(_radio_sync, vid, limit, q.strip(), norm_mode, artist.strip(), reg, None)
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Auto Radio failed: {exc}") from exc
    return {"seed": vid, "mode": norm_mode, "tracks": tracks}


@app.get("/api/wrapped/2026")
async def wrapped_2026(
    region: str = Query("GLOBAL", max_length=10),
) -> dict[str, Any]:
    reg = region.strip().upper() if region.strip().upper() in REGIONAL_TRENDING else "GLOBAL"
    now = time.time()
    cached = WRAPPED_CACHE.get(reg)
    if cached and cached[0] > now:
        return cached[1]

    queries = {
        "top_tracks_global": "top global songs 2026 official audio",
        "top_artists_global": "most popular music artists 2026 official audio",
        "best_videos_2026": "best official music video 2026",
    }

    async def fetch_bucket(key: str, query: str) -> tuple[str, list[dict[str, Any]]]:
        try:
            items = await asyncio.to_thread(_search_sync, query, 12, reg, True)
        except Exception:
            items = []
        return key, items

    pairs = await asyncio.gather(*(fetch_bucket(k, q) for k, q in queries.items()))
    buckets = dict(pairs)
    payload = {
        "year": 2026,
        "region": reg,
        **buckets,
    }
    if any(buckets.values()):
        WRAPPED_CACHE[reg] = (now + WRAPPED_TTL_SECONDS, payload)
    return payload


@app.get("/api/info/{video_id}")
async def track_info(video_id: str) -> dict[str, Any]:
    vid = _validate_video_id(video_id)
    info = await _get_stream_info(vid)
    return {
        "id": info["id"],
        "title": info["title"],
        "artist": info["artist"],
        "duration": info["duration"],
        "thumbnail": info["thumbnail"],
        "ext": info["ext"],
    }


async def _proxy_audio(
    video_id: str,
    request: Request,
    download_title: str | None = None,
) -> StreamingResponse:
    info = await _get_stream_info(video_id)

    async def open_upstream(stream_info: dict[str, Any]) -> tuple[httpx.AsyncClient, httpx.Response]:
        headers = {}
        for k, v in (stream_info.get("headers") or {}).items():
            if k.lower() in ("user-agent", "accept", "accept-language", "referer"):
                headers[k] = v
        range_header = request.headers.get("range")
        if range_header and download_title is None:
            headers["Range"] = range_header
        client = httpx.AsyncClient(timeout=httpx.Timeout(30.0, read=60.0), follow_redirects=True)
        req = client.build_request("GET", stream_info["stream_url"], headers=headers)
        resp = await client.send(req, stream=True)
        return client, resp

    client, resp = await open_upstream(info)
    if resp.status_code in (403, 404, 410):
        await resp.aclose()
        await client.aclose()
        info = await _get_stream_info(video_id, force_refresh=True)
        client, resp = await open_upstream(info)

    if resp.status_code >= 400:
        status = resp.status_code
        await resp.aclose()
        await client.aclose()
        raise HTTPException(status_code=502, detail=f"অডিও স্ট্রিম ত্রুটি ({status})।")

    response_headers: dict[str, str] = {
        "Accept-Ranges": "bytes",
        "Cache-Control": "no-store",
    }
    for header in ("content-length", "content-range"):
        val = resp.headers.get(header)
        if val:
            response_headers[header.title()] = val

    if download_title is not None:
        filename = _safe_filename(download_title or info["title"], info["ext"])
        ascii_fallback = re.sub(r"[^\x20-\x7E]+", "_", filename).strip("_") or f"track.{info['ext']}"
        encoded = quote(filename)
        response_headers["Content-Disposition"] = (
            f"attachment; filename=\"{ascii_fallback}\"; filename*=UTF-8''{encoded}"
        )

    async def body_iter():
        try:
            async for chunk in resp.aiter_bytes(chunk_size=65536):
                yield chunk
        finally:
            await resp.aclose()
            await client.aclose()

    return StreamingResponse(
        body_iter(),
        status_code=resp.status_code,
        media_type=info["content_type"],
        headers=response_headers,
    )


@app.get("/api/stream/{video_id}")
async def stream(video_id: str, request: Request) -> StreamingResponse:
    vid = _validate_video_id(video_id)
    return await _proxy_audio(vid, request)


@app.get("/api/download/{video_id}")
async def download(
    video_id: str,
    request: Request,
    title: str = Query("", max_length=200),
) -> StreamingResponse:
    vid = _validate_video_id(video_id)
    return await _proxy_audio(vid, request, download_title=title)


@app.get("/api/lyrics")
async def lyrics(
    title: str = Query(..., min_length=1, max_length=200),
    artist: str = Query("", max_length=150),
) -> JSONResponse:
    clean_title = _clean_lyrics_query(title)
    clean_artist = _clean_lyrics_query(artist)
    params = {"track_name": clean_title}
    if clean_artist and clean_artist != "অজানা শিল্পী":
        params["artist_name"] = clean_artist

    async with httpx.AsyncClient(timeout=10.0) as client:
        try:
            best = None
            # 1. Exact match via LRCLIB /api/get (free, no auth)
            if clean_artist and clean_artist != "অজানা শিল্পী":
                exact = await client.get(
                    "https://lrclib.net/api/get",
                    params=params,
                    headers={"User-Agent": "Fahmusic/1.1.4 (https://github.com/fahm-codes/Fahmusic)"},
                )
                if exact.status_code == 200:
                    data = exact.json()
                    if data.get("syncedLyrics") or data.get("plainLyrics"):
                        best = data
            # 2. Fallback to /api/search if exact lookup misses
            if not best:
                resp = await client.get(
                    "https://lrclib.net/api/search",
                    params=params,
                    headers={"User-Agent": "Fahmusic/1.1.4 (https://github.com/fahm-codes/Fahmusic)"},
                )
                items = resp.json() if resp.status_code == 200 else []
                if not items:
                    resp = await client.get(
                        "https://lrclib.net/api/search",
                        params={"q": clean_title},
                        headers={"User-Agent": "Fahmusic/1.1.4 (https://github.com/fahm-codes/Fahmusic)"},
                    )
                    items = resp.json() if resp.status_code == 200 else []
                best = next(
                    (i for i in items if i.get("syncedLyrics") or i.get("plainLyrics")),
                    None,
                )
        except Exception:
            return JSONResponse({"found": False, "plainLyrics": "", "syncedLyrics": ""})

    if not best:
        return JSONResponse({"found": False, "plainLyrics": "", "syncedLyrics": ""})
    return JSONResponse(
        {
            "found": True,
            "trackName": best.get("trackName") or clean_title,
            "artistName": best.get("artistName") or clean_artist,
            "syncedLyrics": best.get("syncedLyrics") or "",
            "plainLyrics": best.get("plainLyrics") or "",
        }
    )


if FRONTEND_DIR.exists():
    @app.get("/")
    async def serve_index() -> FileResponse:
        return FileResponse(FRONTEND_DIR / "index.html")

    app.mount("/", StaticFiles(directory=str(FRONTEND_DIR), html=True), name="frontend")
