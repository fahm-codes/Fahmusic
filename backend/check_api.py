"""Minimal runnable self-check for Fahmusic backend helpers & routes."""

from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))

import main  # noqa: E402


def run_checks() -> None:
    # 1. Video ID validation
    assert main._validate_video_id("dQw4w9WgXcQ") == "dQw4w9WgXcQ"
    try:
        main._validate_video_id("not-valid!")
        raise AssertionError("Expected HTTPException for invalid video ID")
    except Exception:
        pass

    # 2. Entry normalization
    entry = main._normalize_entry(
        {"id": "dQw4w9WgXcQ", "title": "Test Song", "channel": "Artist - Topic", "duration": 185.6}
    )
    assert entry is not None
    assert entry["artist"] == "Artist"
    assert entry["duration"] == 185
    assert main._normalize_entry({"id": "bad", "title": "X"}) is None
    assert main._normalize_entry({"id": "dQw4w9WgXcQ", "title": "[Deleted video]"}) is None

    # 3. Safe filename & lyrics cleanup
    assert main._safe_filename('আমার:গান/২০২৫?', "m4a") == "আমার গান ২০২৫.m4a"
    assert main._clean_lyrics_query("Song Title (Official Music Video) | Live") == "Song Title"

    # 4. Single-track music filtering (block covers, live, acoustic, grammar lessons, long mixes)
    assert main._is_valid_single_music_track({"title": "Amar Kobita Official Audio", "artist": "BAGDHARA", "duration": 240})
    assert not main._is_valid_single_music_track({"title": "Amar Kobita (Cover)", "artist": "Someone", "duration": 240})
    assert not main._is_valid_single_music_track({"title": "Warfaze Live Concert", "artist": "Warfaze", "duration": 240})
    assert not main._is_valid_single_music_track({"title": "Song Acoustic Version", "artist": "Artist", "duration": 240})
    assert not main._is_valid_single_music_track({"title": "Samas Bangla Grammar Class", "artist": "Academy", "duration": 300})
    assert not main._is_valid_single_music_track({"title": "Best Bangla Songs Jukebox", "artist": "Mix", "duration": 2400})
    assert not main._is_valid_single_music_track({"title": "HEART TOUCHING SHORT FILM: Bagdhara", "artist": "Bagdhara Media", "duration": 300})
    assert main._parse_iso_duration("PT4M15S") == 255

    # 4b. InnerTube YouTube Music parsers & filter params
    assert main.YTM_FILTER_PARAMS["SONGS"]
    assert main.YTM_FILTER_PARAMS["ALBUMS"]
    assert main.YTM_FILTER_PARAMS["ARTISTS"]
    assert main._parse_clock_seconds("3:45") == 225
    assert main._parse_clock_seconds("1:02:03") == 3723
    parsed_song = main._parse_ytm_responsive_track({
        "playlistItemData": {"videoId": "dQw4w9WgXcQ"},
        "flexColumns": [
            {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Amar Kobita"}]}}},
            {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "BAGDHARA - Topic"}, {"text": " • "}, {"text": "4:05"}]}}},
        ],
    })
    assert parsed_song is not None and parsed_song["artist"] == "BAGDHARA" and parsed_song["duration"] == 245
    parsed_next = main._parse_ytm_panel_track({
        "videoId": "dQw4w9WgXcQ",
        "title": {"runs": [{"text": "Next Official Song"}]},
        "shortBylineText": {"runs": [{"text": "Artist - Topic • 1M views"}]},
        "lengthText": {"runs": [{"text": "3:10"}]},
    })
    assert parsed_next is not None and parsed_next["artist"] == "Artist" and parsed_next["duration"] == 190

    # 5. Required API routes exist & live FM list removed
    assert not hasattr(main, "RADIO_STATIONS"), "Live FM RADIO_STATIONS should be removed"
    routes = {r.path for r in main.app.routes}
    for expected in (
        "/api/health",
        "/api/home",
        "/api/search",
        "/api/artist",
        "/api/artist/{browse_id}",
        "/api/radio/auto",
        "/api/radio/{video_id}",
        "/api/wrapped/2026",
        "/api/stream/{video_id}",
        "/api/download/{video_id}",
        "/api/lyrics",
    ):
        assert expected in routes, f"Missing route: {expected}"

    print("OK: Fahmusic backend checks passed.")


if __name__ == "__main__":
    run_checks()
