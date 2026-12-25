import unittest
from unittest.mock import patch

from fastapi import HTTPException

from app.main import download_audio, map_search_results, search


class YouTubeMusicApiTests(unittest.TestCase):
    def test_maps_search_metadata_and_ignores_invalid_entries(self) -> None:
        results = map_search_results(
            [
                {
                    "id": "abcdefghijk",
                    "title": " Song title ",
                    "uploader": "Artist",
                    "duration": 195.7,
                    "thumbnails": [{"url": "https://img.youtube.com/low"}],
                },
                {"id": "not-a-video-id", "title": "Invalid"},
                {"id": "lmnopqrstuv", "title": ""},
            ]
        )

        self.assertEqual(len(results), 1)
        self.assertEqual(
            results[0],
            {
                "videoId": "abcdefghijk",
                "title": "Song title",
                "artist": "Artist",
                "album": "",
                "genre": "Music",
                "coverUrl": "https://img.youtube.com/low",
                "durationSec": 195,
            },
        )

    @patch("app.main.yt_dlp.YoutubeDL")
    def test_search_uses_bounded_yt_dlp_query(self, youtube_dl: unittest.mock.Mock) -> None:
        downloader = youtube_dl.return_value.__enter__.return_value
        downloader.extract_info.return_value = {"entries": []}

        self.assertEqual(search("Daft Punk", 2), {"results": []})
        downloader.extract_info.assert_called_once_with("ytsearch2:Daft Punk", download=False)

    def test_audio_endpoint_rejects_invalid_video_ids(self) -> None:
        with self.assertRaises(HTTPException) as error:
            download_audio("not-a-video-id")

        self.assertEqual(error.exception.status_code, 400)


if __name__ == "__main__":
    unittest.main()
