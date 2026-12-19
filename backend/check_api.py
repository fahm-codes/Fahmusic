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

    # 4. Required API routes exist
    routes = {r.path for r in main.app.routes}
    for expected in (
        "/api/health",
        "/api/home",
        "/api/search",
        "/api/radio/{video_id}",
        "/api/stream/{video_id}",
        "/api/download/{video_id}",
        "/api/lyrics",
    ):
        assert expected in routes, f"Missing route: {expected}"

    print("OK: Fahmusic backend checks passed.")


if __name__ == "__main__":
    run_checks()
