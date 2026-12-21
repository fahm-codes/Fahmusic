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

app = FastAPI(title="Fahmusic API", version="1.1.8")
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
    ("Late Night Lo-Fi & Chill", "chill lo-fi beats study music"),
    ("90s & 2000s Classics", "classic bangla hindi pop hits"),
    ("Soulful & Melodic", "Anuv Jain Prateek Kuhad official audio"),
    ("Hip-Hop & R&B Hits", "top global hip hop r&b songs"),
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


# ---------- SimpMusic-style YouTube Music InnerTube client ----------
YTM_API_BASE = "https://music.youtube.com/youtubei/v1"
YT_API_BASE = "https://www.youtube.com/youtubei/v1"
YTM_WEB_VERSION = "1.20250115.01.00"
VISIONOS_CLIENT_VERSION = "1.02"
VISIONOS_USER_AGENT = (
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 "
    "(KHTML, like Gecko) Version/26.0 Safari/605.1.15"
)
_visitor_cache: dict[str, Any] = {"value": "", "expires_at": 0.0, "verified": False}
YTM_FILTER_PARAMS = {
    "SONGS": "EgWKAQIIAWoKEAkQBRAKEAMQBA==",
    "ALBUMS": "EgWKAQIYAWoKEAkQBRAKEAMQBA==",
    "ARTISTS": "EgWKAQIgAWoKEAkQBRAKEAMQBA==",
}
CLOCK_RE = re.compile(r"^\d{1,2}(:\d{2}){1,2}$")


def _get_visionos_visitor_data(region: str = "GLOBAL", force_refresh: bool = False) -> str:
    now = time.time()
    if not force_refresh and _visitor_cache["value"] and _visitor_cache["expires_at"] > now:
        return str(_visitor_cache["value"])
    gl = "US" if not region or region == "GLOBAL" else region.upper()
    try:
        with httpx.Client(timeout=10.0) as client:
            r = client.post(
                f"{YT_API_BASE}/visitor_id?prettyPrint=false",
                json={"context": {"client": {"clientName": "VISIONOS", "clientVersion": VISIONOS_CLIENT_VERSION, "hl": "en", "gl": gl}}},
                headers={
                    "User-Agent": VISIONOS_USER_AGENT,
                    "Origin": "https://www.youtube.com",
                    "Referer": "https://www.youtube.com/",
                },
            )
            if r.status_code == 200:
                vd = str(((r.json() or {}).get("responseContext") or {}).get("visitorData") or "")
                if vd:
                    _visitor_cache["value"] = vd
                    _visitor_cache["expires_at"] = now + 6 * 3600
                    _visitor_cache["verified"] = False
                    return vd
    except Exception:
        pass
    return ""


def _ytm_context(region: str = "GLOBAL", visionos_player: bool = False, visitor_data: str = "") -> dict[str, Any]:
    gl = "US" if not region or region == "GLOBAL" else region.upper()
    client: dict[str, Any] = {
        "clientName": "VISIONOS" if visionos_player else "WEB_REMIX",
        "clientVersion": VISIONOS_CLIENT_VERSION if visionos_player else YTM_WEB_VERSION,
        "hl": "en",
        "gl": gl,
    }
    if visionos_player:
        client.update({
            "deviceMake": "Apple",
            "deviceModel": "RealityDevice17,1",
            "userAgent": VISIONOS_USER_AGENT,
            "osName": "visionOS",
            "osVersion": "26.5.23O471",
        })
        if visitor_data:
            client["visitorData"] = visitor_data
    return {"client": client}


def _ytm_post(
    endpoint: str,
    payload: dict[str, Any],
    visionos_player: bool = False,
    visitor_data: str = "",
) -> dict[str, Any] | None:
    base = YT_API_BASE if visionos_player else YTM_API_BASE
    origin = "https://www.youtube.com" if visionos_player else "https://music.youtube.com"
    headers = {
        "User-Agent": (
            VISIONOS_USER_AGENT
            if visionos_player
            else "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36"
        ),
        "Origin": origin,
        "Referer": f"{origin}/",
        "X-YouTube-Client-Name": "101" if visionos_player else "67",
        "X-YouTube-Client-Version": VISIONOS_CLIENT_VERSION if visionos_player else YTM_WEB_VERSION,
    }
    if visionos_player and visitor_data:
        headers["X-Goog-Visitor-Id"] = visitor_data
    try:
        with httpx.Client(timeout=10.0) as client:
            r = client.post(f"{base}/{endpoint}?prettyPrint=false", json=payload, headers=headers)
            if r.status_code != 200:
                return None
            return r.json()
    except Exception:
        return None


def _collect_key(node: Any, key: str, out: list[dict[str, Any]]) -> None:
    if isinstance(node, dict):
        val = node.get(key)
        if isinstance(val, dict):
            out.append(val)
        for v in node.values():
            _collect_key(v, key, out)
    elif isinstance(node, list):
        for item in node:
            _collect_key(item, key, out)


def _runs_text(obj: dict[str, Any] | None) -> str:
    if not isinstance(obj, dict):
        return ""
    if isinstance(obj.get("simpleText"), str):
        return obj["simpleText"].strip()
    runs = obj.get("runs") or []
    return "".join(str(r.get("text") or "") for r in runs if isinstance(r, dict)).strip()


def _best_ytm_thumb(container: dict[str, Any] | None, vid: str = "") -> str:
    if isinstance(container, dict):
        thumbs = (
            ((container.get("musicThumbnailRenderer") or {}).get("thumbnail") or {}).get("thumbnails")
            or container.get("thumbnails")
            or []
        )
        urls = [str(t.get("url") or "") for t in thumbs if isinstance(t, dict) and t.get("url")]
        if urls:
            return urls[-1]
    return _thumbnail_for(vid) if vid else ""


def _parse_clock_seconds(raw: str) -> int:
    if not raw or not CLOCK_RE.match(raw.strip()):
        return 0
    parts = [int(p) for p in raw.strip().split(":")]
    if len(parts) == 2:
        return parts[0] * 60 + parts[1]
    if len(parts) == 3:
        return parts[0] * 3600 + parts[1] * 60 + parts[2]
    return 0


def _parse_ytm_responsive_track(renderer: dict[str, Any]) -> dict[str, Any] | None:
    vid = (
        (renderer.get("playlistItemData") or {}).get("videoId")
        or (
            (
                ((renderer.get("overlay") or {}).get("musicItemThumbnailOverlayRenderer") or {})
                .get("content", {})
                .get("musicPlayButtonRenderer", {})
                .get("playNavigationEndpoint", {})
                .get("watchEndpoint", {})
            ).get("videoId")
        )
    )
    if not vid or not VIDEO_ID_RE.match(str(vid)):
        return None
    flex = renderer.get("flexColumns") or []
    if not flex:
        return None
    title = _runs_text(((flex[0].get("musicResponsiveListItemFlexColumnRenderer") or {}).get("text")))
    if not title:
        return None
    runs = (
        ((flex[1].get("musicResponsiveListItemFlexColumnRenderer") or {}).get("text") or {}).get("runs")
        if len(flex) > 1
        else []
    ) or []
    parts = [
        str(r.get("text") or "").strip()
        for r in runs
        if isinstance(r, dict) and str(r.get("text") or "").strip() not in ("", "•", "·", ",")
    ]
    dur_text = next((p for p in reversed(parts) if CLOCK_RE.match(p)), "")
    clean_parts = [
        p for p in parts
        if not CLOCK_RE.match(p)
        and p.lower() not in ("song", "video", "single")
        and not p.lower().endswith(("plays", "views"))
    ]
    artist = re.sub(r"\s*-\s*Topic$", "", clean_parts[0] if clean_parts else "Unknown Artist", flags=re.IGNORECASE).strip()
    return {
        "id": str(vid),
        "title": title,
        "artist": artist or "Unknown Artist",
        "duration": _parse_clock_seconds(dur_text),
        "thumbnail": _best_ytm_thumb(renderer.get("thumbnail"), str(vid)),
    }


def _parse_ytm_panel_track(renderer: dict[str, Any]) -> dict[str, Any] | None:
    vid = renderer.get("videoId")
    if not vid or not VIDEO_ID_RE.match(str(vid)):
        return None
    title = _runs_text(renderer.get("title"))
    if not title:
        return None
    artist_raw = _runs_text(renderer.get("shortBylineText")).split(" • ")[0]
    artist = re.sub(r"\s*-\s*Topic$", "", artist_raw, flags=re.IGNORECASE).strip() or "Unknown Artist"
    return {
        "id": str(vid),
        "title": title,
        "artist": artist,
        "duration": _parse_clock_seconds(_runs_text(renderer.get("lengthText"))),
        "thumbnail": _best_ytm_thumb(renderer.get("thumbnail"), str(vid)),
    }


def _ytmusic_search_sync(
    query: str,
    limit: int,
    region: str = "GLOBAL",
    filter_type: str = "SONGS",
) -> list[dict[str, Any]]:
    params = YTM_FILTER_PARAMS.get(filter_type.upper(), YTM_FILTER_PARAMS["SONGS"])
    root = _ytm_post("search", {"context": _ytm_context(region), "query": query, "params": params})
    if not root:
        return []
    renderers: list[dict[str, Any]] = []
    _collect_key(root, "musicResponsiveListItemRenderer", renderers)
    out: list[dict[str, Any]] = []
    seen: set[str] = set()
    for r in renderers:
        if filter_type.upper() == "ARTISTS":
            bid = ((r.get("navigationEndpoint") or {}).get("browseEndpoint") or {}).get("browseId")
            flex = r.get("flexColumns") or []
            name = _runs_text(((flex[0].get("musicResponsiveListItemFlexColumnRenderer") or {}).get("text"))) if flex else ""
            if bid and str(bid).startswith("UC") and name and bid not in seen:
                seen.add(bid)
                out.append({"browseId": bid, "name": name, "thumbnail": _best_ytm_thumb(r.get("thumbnail"))})
        else:
            item = _parse_ytm_responsive_track(r)
            if item and item["id"] not in seen and _is_valid_single_music_track(item):
                seen.add(item["id"])
                out.append(item)
        if len(out) >= limit:
            break
    return out


def _ytmusic_browse_artist_sync(browse_id: str, region: str = "GLOBAL") -> dict[str, Any] | None:
    if not browse_id:
        return None
    root = _ytm_post("browse", {"context": _ytm_context(region), "browseId": browse_id})
    if not root:
        return None
    hdr = (root.get("header") or {}).get("musicImmersiveHeaderRenderer") or (root.get("header") or {}).get("musicVisualHeaderRenderer") or {}
    name = _runs_text(hdr.get("title"))
    thumb = _best_ytm_thumb(hdr.get("thumbnail"))

    top_songs: list[dict[str, Any]] = []
    albums: list[dict[str, Any]] = []
    singles: list[dict[str, Any]] = []

    shelves: list[dict[str, Any]] = []
    _collect_key(root, "musicShelfRenderer", shelves)
    for sh in shelves:
        rows: list[dict[str, Any]] = []
        _collect_key(sh, "musicResponsiveListItemRenderer", rows)
        for row in rows:
            item = _parse_ytm_responsive_track(row)
            if item:
                top_songs.append(item)

    carousels: list[dict[str, Any]] = []
    _collect_key(root, "musicCarouselShelfRenderer", carousels)
    for c in carousels:
        ctitle = _runs_text(((c.get("header") or {}).get("musicCarouselShelfBasicHeaderRenderer") or {}).get("title")).lower()
        cards: list[dict[str, Any]] = []
        _collect_key(c, "musicTwoRowItemRenderer", cards)
        parsed = []
        for card in cards:
            nav = card.get("navigationEndpoint") or {}
            vid = (nav.get("watchEndpoint") or {}).get("videoId")
            bid = (nav.get("browseEndpoint") or {}).get("browseId")
            tid = vid or bid
            ttitle = _runs_text(card.get("title"))
            if tid and ttitle:
                parsed.append({
                    "id": tid,
                    "title": ttitle,
                    "artist": name or _runs_text(card.get("subtitle")),
                    "duration": 0,
                    "thumbnail": _best_ytm_thumb(card.get("thumbnailRenderer"), str(vid or "")),
                })
        if "album" in ctitle:
            albums.extend(parsed)
        elif "single" in ctitle or "ep" in ctitle:
            singles.extend(parsed)
        elif "song" in ctitle:
            top_songs.extend([p for p in parsed if VIDEO_ID_RE.match(p["id"])])

    return {
        "browseId": browse_id,
        "name": name or "Artist",
        "thumbnail": thumb,
        "top_songs": list({t["id"]: t for t in top_songs}.values()),
        "albums": list({t["id"]: t for t in albums}.values()),
        "singles": list({t["id"]: t for t in singles}.values()),
    }


def _ytmusic_next_sync(
    video_id: str,
    limit: int = 18,
    region: str = "GLOBAL",
    exclude_ids: set[str] | None = None,
) -> list[dict[str, Any]]:
    if not video_id or not VIDEO_ID_RE.match(video_id):
        return []
    root = _ytm_post(
        "next",
        {
            "context": _ytm_context(region),
            "videoId": video_id,
            "playlistId": f"RDAMVM{video_id}",
            "isAudioOnly": True,
            "enablePersistentPlaylistPanel": True,
        },
    )
    if not root:
        return []
    panels: list[dict[str, Any]] = []
    _collect_key(root, "playlistPanelVideoRenderer", panels)
    excluded = set(exclude_ids or ())
    excluded.add(video_id)
    out: list[dict[str, Any]] = []
    seen: set[str] = set()
    for p in panels:
        item = _parse_ytm_panel_track(p)
        if not item or item["id"] in excluded or item["id"] in seen:
            continue
        if not _is_valid_single_music_track(item):
            continue
        seen.add(item["id"])
        out.append(item)
        if len(out) >= limit:
            break
    return out


def _probe_mid_range(url: str, content_length: int) -> bool:
    start = content_length // 2 if content_length > 2048 else 0
    try:
        with httpx.Client(timeout=8.0, follow_redirects=True) as client:
            r = client.get(
                url,
                headers={"User-Agent": VISIONOS_USER_AGENT, "Range": f"bytes={start}-{start + 1}"},
            )
            return r.status_code in (200, 206)
    except Exception:
        return False


def _ytmusic_player_stream_sync(video_id: str, region: str = "GLOBAL") -> dict[str, Any] | None:
    max_attempts = 2 if _visitor_cache.get("verified") else 5
    root = None
    best = None
    for attempt in range(max_attempts):
        vd = _get_visionos_visitor_data(region, force_refresh=(attempt > 0))
        if not vd:
            continue
        candidate = _ytm_post(
            "player",
            {
                "context": _ytm_context(region, visionos_player=True, visitor_data=vd),
                "videoId": video_id,
                "contentCheckOk": True,
                "racyCheckOk": True,
            },
            visionos_player=True,
            visitor_data=vd,
        )
        if not candidate:
            continue
        status = (candidate.get("playabilityStatus") or {}).get("status")
        if status and str(status).upper() != "OK":
            continue
        formats = [
            f for f in ((candidate.get("streamingData") or {}).get("adaptiveFormats") or [])
            if isinstance(f, dict) and str(f.get("mimeType") or "").startswith("audio/") and f.get("url")
        ]
        if not formats:
            continue
        formats.sort(
            key=lambda f: (
                5 if int(f.get("itag") or 0) == 251
                else 4 if int(f.get("itag") or 0) == 140
                else 3 if ("opus" in str(f.get("mimeType") or "").lower() or "webm" in str(f.get("mimeType") or "").lower())
                else 2 if "audio/mp4" in str(f.get("mimeType") or "").lower()
                else 1,
                max(int(f.get("averageBitrate") or 0), int(f.get("bitrate") or 0)),
            ),
            reverse=True,
        )
        cand_best = formats[0]
        if _visitor_cache.get("verified") and attempt == 0:
            root, best = candidate, cand_best
            break
        if _probe_mid_range(str(cand_best["url"]), int(cand_best.get("contentLength") or 0)):
            _visitor_cache["verified"] = True
            root, best = candidate, cand_best
            break
        _visitor_cache["verified"] = False
    if not root or not best:
        return None
    raw_mime = str(best.get("mimeType") or "audio/mp4").split(";")[0].strip()
    full_mime = str(best.get("mimeType") or "").lower()
    itag = int(best.get("itag") or 0)
    kbps = max(int(best.get("averageBitrate") or 0), int(best.get("bitrate") or 0)) // 1000
    codec_name = "Opus" if (itag == 251 or "webm" in raw_mime or "opus" in full_mime) else "AAC" if (itag == 140 or "mp4" in raw_mime) else "Audio"
    codec_label = f"{codec_name} • ~{kbps} kbps" if kbps > 0 else codec_name
    ext = "webm" if "webm" in raw_mime else "mp3" if "mpeg" in raw_mime else "m4a"
    details = root.get("videoDetails") or {}
    return {
        "id": video_id,
        "title": str(details.get("title") or video_id),
        "artist": re.sub(r"\s*-\s*Topic$", "", str(details.get("author") or "Unknown Artist"), flags=re.IGNORECASE).strip(),
        "duration": int(details.get("lengthSeconds") or 0),
        "thumbnail": _best_ytm_thumb(details.get("thumbnail"), video_id),
        "stream_url": str(best["url"]),
        "ext": ext,
        "content_type": raw_mime,
        "bitrate_kbps": kbps,
        "codec_label": codec_label,
        "headers": {"User-Agent": VISIONOS_USER_AGENT},
    }


def _search_sync(query: str, limit: int, region: str = "GLOBAL", music_only: bool = True) -> list[dict[str, Any]]:
    if music_only:
        # 1. Primary: YouTube Music InnerTube SONGS filter (no API key needed)
        ytm_hits = _ytmusic_search_sync(query, limit, region, "SONGS")
        if ytm_hits:
            return ytm_hits
        # 2. Secondary (optional): YouTube Data API v3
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

    # 1. For Artist Radio, resolve official YT Music `browseId` -> Top Songs first
    if mode == "artist" and artist:
        found_artists = _ytmusic_search_sync(artist, 1, region, "ARTISTS")
        if found_artists:
            disc = _ytmusic_browse_artist_sync(found_artists[0]["browseId"], region)
            if disc and disc.get("top_songs"):
                add_items(disc["top_songs"])

    # 2. Primary: YouTube Music InnerTube `next` endpoint seeded by official videoId (`RDAMVM{id}`)
    next_seed = video_id if (video_id and VIDEO_ID_RE.match(video_id)) else (results[0]["id"] if results else "")
    if len(results) < limit and next_seed:
        add_items(_ytmusic_next_sync(next_seed, limit + 10, region, excluded))
    # 2b. Second-hop seed expansion so Radio & Up Next stay deeply populated (30-40 tracks)
    if len(results) < limit and len(results) >= 3:
        hop_seed = results[min(2, len(results) - 1)]["id"]
        add_items(_ytmusic_next_sync(hop_seed, limit + 10, region, excluded | seen))

    # 3. Secondary fallback: yt-dlp RD mix playlist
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


def _resolve_stream_ydl_sync(video_id: str) -> dict[str, Any]:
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


def _resolve_stream_sync(video_id: str, prefer_ydl: bool = False) -> dict[str, Any]:
    # 1. Primary: direct audio-only stream via YouTube Music InnerTube `player`
    if not prefer_ydl:
        ytm_stream = _ytmusic_player_stream_sync(video_id)
        if ytm_stream:
            return ytm_stream

    # 2. Fallback: yt-dlp extraction
    return _resolve_stream_ydl_sync(video_id)


async def _get_stream_info(video_id: str, force_refresh: bool = False, prefer_ydl: bool = False) -> dict[str, Any]:
    now = time.time()
    cached = STREAM_CACHE.get(video_id)
    if cached and not force_refresh and not prefer_ydl and cached[0] > now:
        return cached[1]
    try:
        info = await asyncio.to_thread(_resolve_stream_sync, video_id, prefer_ydl)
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
        "version": "1.1.8",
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
            tracks = await asyncio.to_thread(_search_sync, query, 20, reg, True)
        except Exception:
            tracks = []
        return {"title": label, "query": query, "tracks": tracks}

    sections = await asyncio.gather(*(load_section(t, q) for t, q in all_defs))
    payload = {
        "version": "1.1.8",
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
    limit: int = Query(30, ge=1, le=50),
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


@app.get("/api/artist")
async def artist_lookup(
    name: str = Query(..., min_length=1, max_length=150),
    region: str = Query("GLOBAL", max_length=10),
) -> dict[str, Any]:
    reg = region.strip().upper() if region.strip().upper() in REGIONAL_TRENDING else "GLOBAL"
    clean_name = name.strip()

    def load_full() -> dict[str, Any] | None:
        matches = _ytmusic_search_sync(clean_name, 1, reg, "ARTISTS")
        disc = _ytmusic_browse_artist_sync(matches[0]["browseId"], reg) if matches else None
        all_songs: list[dict[str, Any]] = []
        seen: set[str] = set()
        for t in (disc.get("top_songs") if disc else []) or []:
            if t["id"] not in seen:
                seen.add(t["id"])
                all_songs.append(t)
        # Supplement with InnerTube SONGS search so the user sees all official artist tracks
        extra = _ytmusic_search_sync(clean_name, 50, reg, "SONGS")
        target = ((disc or {}).get("name") or clean_name).lower()
        for t in extra:
            if t["id"] in seen:
                continue
            if target in t.get("artist", "").lower() or not all_songs:
                seen.add(t["id"])
                all_songs.append(t)
        if not disc and not all_songs:
            return None
        return {
            "browseId": (disc or {}).get("browseId", ""),
            "name": (disc or {}).get("name", clean_name),
            "thumbnail": (disc or {}).get("thumbnail") or (all_songs[0]["thumbnail"] if all_songs else ""),
            "top_songs": (disc or {}).get("top_songs", all_songs[:10]),
            "all_songs": all_songs,
            "albums": (disc or {}).get("albums", []),
            "singles": (disc or {}).get("singles", []),
        }

    result = await asyncio.to_thread(load_full)
    if not result:
        raise HTTPException(status_code=404, detail="Artist not found.")
    return result


@app.get("/api/artist/{browse_id}")
async def artist_browse(
    browse_id: str,
    region: str = Query("GLOBAL", max_length=10),
) -> dict[str, Any]:
    reg = region.strip().upper() if region.strip().upper() in REGIONAL_TRENDING else "GLOBAL"
    disc = await asyncio.to_thread(_ytmusic_browse_artist_sync, browse_id.strip(), reg)
    if not disc:
        raise HTTPException(status_code=404, detail="Artist discography not found.")
    return disc


@app.get("/api/radio/auto")
async def radio_auto(
    seed_id: str = Query("", max_length=20),
    q: str = Query("", max_length=150),
    artist: str = Query("", max_length=150),
    mode: str = Query("song", max_length=20),
    region: str = Query("GLOBAL", max_length=10),
    limit: int = Query(35, ge=1, le=50),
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
    limit: int = Query(35, ge=1, le=50),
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

    async def open_upstream(stream_info: dict[str, Any], range_override: str | None = None) -> tuple[httpx.AsyncClient, httpx.Response]:
        headers = {}
        for k, v in (stream_info.get("headers") or {}).items():
            if k.lower() in ("user-agent", "accept", "accept-language", "referer"):
                headers[k] = v
        range_header = request.headers.get("range")
        # InnerTube IOS audio URLs reject requests without a Range header (403 Forbidden).
        headers["Range"] = range_override or (range_header if (range_header and download_title is None) else "bytes=0-")
        client = httpx.AsyncClient(timeout=httpx.Timeout(30.0, read=60.0), follow_redirects=True)
        req = client.build_request("GET", stream_info["stream_url"], headers=headers)
        resp = await client.send(req, stream=True)
        return client, resp

    client_sent_range = bool(request.headers.get("range")) and download_title is None
    chunk_mode = False
    chunk_size = 512 * 1024  # 512 KB bounded chunks bypass Google CDN 403 on open-ended bytes=0-

    client, resp = await open_upstream(info)
    if resp.status_code in (403, 404, 410):
        await resp.aclose()
        await client.aclose()
        info = await _get_stream_info(video_id, force_refresh=True, prefer_ydl=True)
        client, resp = await open_upstream(info)

    # Bounded-range fallback when both open-ended bytes=0- and yt-dlp hit 403 on certain tracks (e.g. ricvj03PHSU)
    if resp.status_code in (403, 404, 410) and not client_sent_range:
        await resp.aclose()
        await client.aclose()
        info = await _get_stream_info(video_id, force_refresh=True, prefer_ydl=False)
        client, resp = await open_upstream(info, range_override=f"bytes=0-{chunk_size - 1}")
        chunk_mode = resp.status_code == 206

    if resp.status_code >= 400:
        status = resp.status_code
        await resp.aclose()
        await client.aclose()
        raise HTTPException(status_code=502, detail=f"অডিও স্ট্রিম ত্রুটি ({status})।")

    response_headers: dict[str, str] = {
        "Accept-Ranges": "bytes",
        "Cache-Control": "no-store",
    }
    total_size: int | None = None
    content_range = resp.headers.get("content-range") or ""
    if "/" in content_range:
        tail = content_range.rsplit("/", 1)[-1].strip()
        if tail.isdigit():
            total_size = int(tail)

    if chunk_mode and total_size is not None:
        response_headers["Content-Length"] = str(total_size)
    else:
        for header in ("content-length", "content-range"):
            val = resp.headers.get(header)
            if val and (client_sent_range or header != "content-range"):
                response_headers[header.title()] = val
    out_status = resp.status_code if client_sent_range else 200

    if download_title is not None:
        filename = _safe_filename(download_title or info["title"], info["ext"])
        ascii_fallback = re.sub(r"[^\x20-\x7E]+", "_", filename).strip("_") or f"track.{info['ext']}"
        encoded = quote(filename)
        response_headers["Content-Disposition"] = (
            f"attachment; filename=\"{ascii_fallback}\"; filename*=UTF-8''{encoded}"
        )

    base_headers = {
        k: v for k, v in (info.get("headers") or {}).items()
        if k.lower() in ("user-agent", "accept", "accept-language", "referer")
    }
    stream_url = info["stream_url"]

    async def body_iter():
        nonlocal client, resp
        try:
            if not chunk_mode or total_size is None:
                async for chunk in resp.aiter_bytes(chunk_size=65536):
                    yield chunk
                return

            # Yield first already-open bounded chunk, then fetch remaining bounded ranges seamlessly.
            sent = 0
            async for chunk in resp.aiter_bytes(chunk_size=65536):
                sent += len(chunk)
                yield chunk
            await resp.aclose()

            while sent < total_size:
                end = min(sent + chunk_size - 1, total_size - 1)
                hdrs = {**base_headers, "Range": f"bytes={sent}-{end}"}
                req = client.build_request("GET", stream_url, headers=hdrs)
                next_resp = await client.send(req, stream=True)
                if next_resp.status_code >= 400:
                    await next_resp.aclose()
                    break
                async for chunk in next_resp.aiter_bytes(chunk_size=65536):
                    sent += len(chunk)
                    yield chunk
                await next_resp.aclose()
        finally:
            try:
                await resp.aclose()
            except Exception:
                pass
            await client.aclose()

    return StreamingResponse(
        body_iter(),
        status_code=out_status,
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
    duration: float = Query(0, ge=0, le=3600),
) -> JSONResponse:
    clean_title = _clean_lyrics_query(title)
    clean_artist = _clean_lyrics_query(artist)
    params: dict[str, Any] = {"track_name": clean_title}
    if clean_artist and clean_artist != "অজানা শিল্পী":
        params["artist_name"] = clean_artist
    exact_params = dict(params)
    if duration > 0:
        exact_params["duration"] = int(round(duration))

    async with httpx.AsyncClient(timeout=10.0) as client:
        try:
            best = None
            # 1. Exact match via LRCLIB /api/get (with duration when known for tight sync!)
            if clean_artist and clean_artist != "অজানা শিল্পী":
                exact = await client.get(
                    "https://lrclib.net/api/get",
                    params=exact_params,
                    headers={"User-Agent": "Fahmusic/1.1.8 (https://github.com/fahm-codes/Fahmusic)"},
                )
                if exact.status_code == 200:
                    data = exact.json()
                    if data.get("syncedLyrics") or data.get("plainLyrics"):
                        best = data
            # 2. Fallback to /api/search, picking closest duration with syncedLyrics preferred
            if not best:
                resp = await client.get(
                    "https://lrclib.net/api/search",
                    params=params,
                    headers={"User-Agent": "Fahmusic/1.1.8 (https://github.com/fahm-codes/Fahmusic)"},
                )
                items = resp.json() if resp.status_code == 200 else []
                if not items:
                    resp = await client.get(
                        "https://lrclib.net/api/search",
                        params={"q": clean_title},
                        headers={"User-Agent": "Fahmusic/1.1.8 (https://github.com/fahm-codes/Fahmusic)"},
                    )
                    items = resp.json() if resp.status_code == 200 else []
                candidates = [i for i in items if i.get("syncedLyrics") or i.get("plainLyrics")]
                if candidates:
                    candidates.sort(
                        key=lambda i: (
                            0 if i.get("syncedLyrics") else 1,
                            abs(float(i.get("duration") or 0) - duration) if duration > 0 else 0.0,
                        )
                    )
                    best = candidates[0]
        except Exception:
            return JSONResponse({"found": False, "plainLyrics": "", "syncedLyrics": ""})

    if not best:
        return JSONResponse({"found": False, "plainLyrics": "", "syncedLyrics": ""})
    return JSONResponse(
        {
            "found": True,
            "trackName": best.get("trackName") or clean_title,
            "artistName": best.get("artistName") or clean_artist,
            "duration": best.get("duration") or 0,
            "syncedLyrics": best.get("syncedLyrics") or "",
            "plainLyrics": best.get("plainLyrics") or "",
        }
    )


_credits_cache: dict[str, dict[str, Any]] = {}


def _parse_description_credits(desc: str, fallback_artist: str = "", fallback_album: str = "", fallback_date: str = "") -> dict[str, Any]:
    performed: list[str] = []
    written: list[str] = []
    produced: list[str] = []
    album = fallback_album.strip()
    release_date = fallback_date.strip()
    label = ""
    provider = ""

    def _add_unique(target: list[str], name: str) -> None:
        clean = re.sub(r"\s*-\s*Topic$", "", name, flags=re.IGNORECASE).strip()
        if clean and clean.lower() != "unknown artist" and clean not in target:
            target.append(clean)

    lines = [l.strip() for l in (desc or "").splitlines() if l.strip()]
    is_topic = any(l.lower().startswith("provided to youtube by ") for l in lines)
    for i, line in enumerate(lines):
        ll = line.lower()
        if ll.startswith("provided to youtube by "):
            provider = line.split("by ", 1)[-1].strip()
        elif ll.startswith("released on:"):
            d = line.split(":", 1)[-1].strip()
            if d:
                release_date = d
        elif line.startswith(("℗", "©")):
            if not label:
                label = line
        elif is_topic and " · " in line and not performed:
            parts = [p.strip() for p in line.split(" · ") if p.strip()]
            if len(parts) >= 2:
                for p in parts[1:]:
                    _add_unique(performed, p)
                nxt = lines[i + 1] if i + 1 < len(lines) else ""
                if nxt and not nxt.startswith(("℗", "©")) and ":" not in nxt and not nxt.lower().startswith("auto-generated"):
                    album = nxt
        elif ":" in line and not ll.startswith(("http", "released on:")):
            role, names_raw = [x.strip() for x in line.split(":", 1)]
            rl = role.lower()
            if names_raw and len(names_raw) < 180:
                names = [n.strip() for n in re.split(r"[,/&]", names_raw) if 2 <= len(n.strip()) <= 60]
                if "producer" in rl or "produced by" in rl:
                    for n in names:
                        _add_unique(produced, n)
                if any(k in rl for k in ("composer", "lyricist", "writer", "written by", "songwriter")) or rl == "lyrics":
                    for n in names:
                        _add_unique(written, n)
                if any(k in rl for k in ("performer", "vocals", "vocalist", "artist")):
                    for n in names:
                        _add_unique(performed, n)
    if not performed and fallback_artist:
        _add_unique(performed, fallback_artist)
    final_label = label or provider
    source = "YouTube Music" if is_topic else ("YouTube" if final_label else "")
    return {
        "performed_by": performed,
        "written_by": written,
        "produced_by": produced,
        "album": album,
        "release_date": release_date,
        "label": final_label,
        "source": source,
    }


def _fetch_credits_sync(video_id: str, title: str = "", artist: str = "", region: str = "BD") -> dict[str, Any]:
    if video_id in _credits_cache:
        return _credits_cache[video_id]
    vd = _get_visionos_visitor_data(region)
    root = _ytm_post(
        "player",
        {"context": _ytm_context(region, visionos_player=True, visitor_data=vd), "videoId": video_id, "contentCheckOk": True, "racyCheckOk": True},
        visionos_player=True,
        visitor_data=vd,
    ) if vd else None
    det = (root or {}).get("videoDetails") or {}
    author = re.sub(r"\s*-\s*Topic$", "", str(det.get("author") or artist or ""), flags=re.IGNORECASE).strip()
    desc = str(det.get("shortDescription") or "")
    mf_date = str((((root or {}).get("microformat") or {}).get("playerMicroformatRenderer") or {}).get("publishDate") or "")
    fmts = [
        f for f in (((root or {}).get("streamingData") or {}).get("adaptiveFormats") or [])
        if isinstance(f, dict) and str(f.get("mimeType") or "").startswith("audio/") and f.get("url")
    ]
    audio_quality = ""
    if fmts:
        fmts.sort(
            key=lambda f: (
                5 if int(f.get("itag") or 0) == 251
                else 4 if int(f.get("itag") or 0) == 140
                else 3 if ("opus" in str(f.get("mimeType") or "").lower() or "webm" in str(f.get("mimeType") or "").lower())
                else 2 if "audio/mp4" in str(f.get("mimeType") or "").lower()
                else 1,
                max(int(f.get("averageBitrate") or 0), int(f.get("bitrate") or 0)),
            ),
            reverse=True,
        )
        bf = fmts[0]
        itag = int(bf.get("itag") or 0)
        fm = str(bf.get("mimeType") or "").lower()
        kbps = max(int(bf.get("averageBitrate") or 0), int(bf.get("bitrate") or 0)) // 1000
        cn = "Opus" if (itag == 251 or "opus" in fm or "webm" in fm) else "AAC" if (itag == 140 or "mp4" in fm) else "Audio"
        audio_quality = f"{cn} • ~{kbps} kbps" if kbps > 0 else cn

    credits = _parse_description_credits(desc, fallback_artist=author, fallback_date=mf_date)
    credits["audio_quality"] = audio_quality
    credits["title"] = str(det.get("title") or title or "")
    if any((credits["performed_by"], credits["written_by"], credits["produced_by"], credits["label"], credits["album"])):
        _credits_cache[video_id] = credits
    return credits


@app.get("/api/credits/{video_id}")
async def credits_endpoint(
    video_id: str,
    title: str = Query("", max_length=200),
    artist: str = Query("", max_length=150),
    region: str = Query("BD", max_length=12),
) -> JSONResponse:
    if not VIDEO_ID_RE.match(video_id):
        raise HTTPException(status_code=400, detail="Invalid video ID.")
    data = await asyncio.to_thread(_fetch_credits_sync, video_id, title, artist, region)
    return JSONResponse(data)


if FRONTEND_DIR.exists():
    @app.get("/")
    async def serve_index() -> FileResponse:
        return FileResponse(FRONTEND_DIR / "index.html")

    app.mount("/", StaticFiles(directory=str(FRONTEND_DIR), html=True), name="frontend")
