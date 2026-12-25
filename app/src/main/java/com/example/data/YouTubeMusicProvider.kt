package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest

class YouTubeMusicProvider(context: Context) : ExternalMusicProvider {
    private val appContext = context.applicationContext
    private val initializationLock = Any()

    override val isConfigured: Boolean = true

    override suspend fun search(query: String): Result<List<OnlineSearchResult>> =
        withContext(Dispatchers.IO) {
            try {
                initialize()
                val request = YoutubeDLRequest("ytsearch20:$query")
                    .addOption("--flat-playlist")
                    .addOption("--dump-single-json")
                    .addOption("--skip-download")
                    .addOption("--no-warnings")
                val response = YoutubeDL.getInstance().execute(request)
                val entries = JSONObject(response.out).optJSONArray("entries")
                    ?: return@withContext Result.success(emptyList())

                val results = buildList {
                    for (index in 0 until entries.length()) {
                        val entry = entries.optJSONObject(index) ?: continue
                        val videoId = entry.optString("id")
                            .takeIf { it.matches(VIDEO_ID_PATTERN) } ?: continue
                        val title = entry.optString("title").trim().takeIf { it.isNotEmpty() } ?: continue
                        add(
                            OnlineSearchResult(
                                id = "youtube_$videoId",
                                title = title,
                                artist = entry.optString("channel")
                                    .ifBlank { entry.optString("uploader") }
                                    .ifBlank { "YouTube" },
                                album = entry.optString("album"),
                                genre = entry.optString("genre", "Music"),
                                audioUrl = "https://www.youtube.com/watch?v=$videoId",
                                coverUrl = entry.optString("thumbnail"),
                                durationSec = entry.optLong("duration", 0L).coerceAtLeast(0L),
                                source = SearchSource.YOUTUBE,
                                isPreview = false,
                                downloadable = true
                            )
                        )
                    }
                }
                Result.success(results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun resolveStreamUrl(item: OnlineSearchResult): Result<OnlineSearchResult> =
        withContext(Dispatchers.IO) {
            val videoId = item.id.removePrefix("youtube_")
            if (item.source != SearchSource.YOUTUBE || !videoId.matches(VIDEO_ID_PATTERN)) {
                return@withContext Result.failure(
                    IllegalArgumentException("YouTube Music parçası geçersiz.")
                )
            }

            try {
                initialize()
                val request = YoutubeDLRequest("https://www.youtube.com/watch?v=$videoId")
                    .addOption("-f", "bestaudio[ext=m4a]/bestaudio")
                    .addOption("--no-warnings")
                val info = YoutubeDL.getInstance().getInfo(request)
                val audioUrl = info.url?.takeIf { it.startsWith("https://") }
                    ?: throw IllegalStateException("Ses akışı için güvenli bağlantı alınamadı.")
                Result.success(
                    item.copy(
                        title = info.title?.takeIf { it.isNotBlank() } ?: item.title,
                        artist = info.uploader?.takeIf { it.isNotBlank() } ?: item.artist,
                        coverUrl = info.thumbnail?.takeIf { it.startsWith("https://") } ?: item.coverUrl,
                        durationSec = info.duration.toLong().coerceAtLeast(0L),
                        audioUrl = audioUrl
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun initialize() {
        synchronized(initializationLock) {
            YoutubeDL.getInstance().init(appContext)
        }
    }

    private companion object {
        val VIDEO_ID_PATTERN = Regex("[A-Za-z0-9_-]{11}")
    }
}
