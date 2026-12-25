# Sonaka YouTube Music API

This small API keeps YouTube extraction out of the Android APK. It searches YouTube with yt-dlp and streams the selected audio to the app for offline storage.

## Run with Docker

```sh
docker build -t sonaka-music-api ./backend
docker run --rm -p 8000:8000 sonaka-music-api
```

The API exposes `GET /health`, `GET /api/search?q=<song>&limit=20`, and `GET /api/audio/<11-character-video-id>`.

## Configure the Android app

Build the APK with the public HTTPS address of the deployed API:

```sh
./gradlew :app:assembleRelease -PmusicApiBaseUrl=https://music-api.example.com
```

Do not put a private API key in the APK. Before exposing this service publicly, place it behind HTTPS and configure request limits at the hosting platform or reverse proxy. The API only accepts bounded search queries and validated YouTube video IDs; it does not accept arbitrary download URLs.

Only download audio that you have the right to use.
