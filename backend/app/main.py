import logging
import re
import shutil
import tempfile
from pathlib import Path
from typing import Annotated

import yt_dlp
from fastapi import FastAPI, HTTPException, Path as ApiPath, Query
from fastapi.responses import FileResponse
from starlette.background import BackgroundTask

logger = logging.getLogger(__name__)
app = FastAPI(title="Sonaka Music API", version="1.0.0")
VIDEO_ID_PATTERN = re.compile(r"^[A-Za-z0-9_-]{11}$")
MAX_SEARCH_RESULTS = 20


def map_search_results(entries: list[dict[str, object]]) -> list[dict[str, object]]:
    results: list[dict[str, object]] = []
    for entry in entries:
        video_id = entry.get("id")
        raw_title = entry.get("title")
        title = raw_title.strip() if isinstance(raw_title, str) else ""
        if not isinstance(video_id, str) or not VIDEO_ID_PATTERN.fullmatch(video_id) or not title:
            continue

        try:
            duration_sec = max(0, int(float(entry.get("duration") or 0)))
        except (OverflowError, TypeError, ValueError):
            duration_sec = 0

        thumbnails = entry.get("thumbnails") or []
        cover_url = entry.get("thumbnail") or next(
            (
                thumbnail.get("url")
                for thumbnail in reversed(thumbnails)
                if isinstance(thumbnail, dict) and thumbnail.get("url")
            ),
            "",
        )
        if not isinstance(cover_url, str):
            cover_url = ""
        results.append(
            {
                "videoId": video_id,
                "title": title,
                "artist": entry.get("artist") or entry.get("uploader") or entry.get("channel") or "YouTube Music",
                "album": entry.get("album") or "",
                "genre": entry.get("genre") or "Music",
                "coverUrl": cover_url,
                "durationSec": duration_sec,
            }
        )
    return results


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.get("/api/search")
def search(
    q: Annotated[str, Query(min_length=1, max_length=120)],
    limit: Annotated[int, Query(ge=1, le=MAX_SEARCH_RESULTS)] = MAX_SEARCH_RESULTS,
) -> dict[str, list[dict[str, object]]]:
    query = q.strip()
    if not query:
        raise HTTPException(status_code=422, detail="Search query cannot be blank.")

    options = {
        "quiet": True,
        "no_warnings": True,
        "skip_download": True,
        "extract_flat": "in_playlist",
        "noplaylist": True,
    }
    try:
        with yt_dlp.YoutubeDL(options) as downloader:
            info = downloader.extract_info(f"ytsearch{limit}:{query}", download=False)
    except Exception as error:
        logger.exception("YouTube search failed")
        raise HTTPException(
            status_code=502,
            detail="YouTube search failed. Please retry later.",
        ) from error

    return {"results": map_search_results((info or {}).get("entries") or [])}


@app.get("/api/audio/{video_id}")
def download_audio(
    video_id: Annotated[str, ApiPath(pattern=r"^[A-Za-z0-9_-]{11}$")],
) -> FileResponse:
    if not VIDEO_ID_PATTERN.fullmatch(video_id):
        raise HTTPException(status_code=400, detail="Invalid YouTube video ID.")

    temporary_directory = Path(tempfile.mkdtemp(prefix="sonaka-audio-"))
    video_url = f"https://www.youtube.com/watch?v={video_id}"
    options = {
        "format": "bestaudio[ext=m4a]/bestaudio",
        "outtmpl": str(temporary_directory / "%(id)s.%(ext)s"),
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
    }
    try:
        with yt_dlp.YoutubeDL(options) as downloader:
            downloader.extract_info(video_url, download=True)
        audio_file = next(
            (
                path for path in temporary_directory.glob(f"{video_id}.*")
                if path.is_file() and path.suffix.lower() not in {".part", ".ytdl"}
            ),
            None,
        )
        if audio_file is None:
            raise RuntimeError("yt-dlp completed without producing an audio file.")
        media_type = {
            ".m4a": "audio/mp4",
            ".webm": "audio/webm",
            ".ogg": "audio/ogg",
            ".opus": "audio/ogg",
            ".mp3": "audio/mpeg",
            ".aac": "audio/aac",
        }.get(audio_file.suffix.lower(), "application/octet-stream")
        return FileResponse(
            audio_file,
            media_type=media_type,
            filename=f"{video_id}{audio_file.suffix}",
            background=BackgroundTask(shutil.rmtree, temporary_directory, ignore_errors=True),
        )
    except Exception as error:
        shutil.rmtree(temporary_directory, ignore_errors=True)
        logger.exception("YouTube audio download failed for %s", video_id)
        raise HTTPException(
            status_code=502,
            detail="This track could not be downloaded from YouTube.",
        ) from error
