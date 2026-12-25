package com.example.data

import android.net.Uri
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class YouTubeMusicProvider(baseUrl: String) : ExternalMusicProvider {
    private val baseUrl = baseUrl.trim().trimEnd('/')

    override val isConfigured: Boolean
        get() = baseUrl.startsWith("https://")

    override suspend fun search(query: String): Result<List<OnlineSearchResult>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("YouTube Music arama sunucusu henüz yapılandırılmadı.")
                )
            }

            var connection: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl/api/search?q=${Uri.encode(query)}&limit=20")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "SonoraMusicAndroid/1.0")
                }

                val responseCode = connection.responseCode
                val responseBody = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                if (responseCode !in 200..299) {
                    val detail = runCatching { JSONObject(responseBody).optString("detail") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    throw IOException(detail ?: "Arama sunucusu HTTP $responseCode yanıtı verdi.")
                }

                val results = JSONObject(responseBody).optJSONArray("results")
                    ?: throw IOException("Arama sunucusundan geçersiz yanıt alındı.")
                val mapped = buildList {
                    for (index in 0 until results.length()) {
                        val result = results.optJSONObject(index) ?: continue
                        val videoId = result.optString("videoId").takeIf(::isValidVideoId) ?: continue
                        val title = result.optString("title").trim().takeIf { it.isNotEmpty() } ?: continue
                        add(
                            OnlineSearchResult(
                                id = "youtube_$videoId",
                                title = title,
                                artist = result.optString("artist").ifBlank { "YouTube Music" },
                                album = result.optString("album"),
                                genre = result.optString("genre", "Music"),
                                audioUrl = "$baseUrl/api/audio/$videoId",
                                coverUrl = result.optString("coverUrl"),
                                durationSec = result.optLong("durationSec", 0L).coerceAtLeast(0L),
                                source = SearchSource.YOUTUBE,
                                isPreview = false,
                                downloadable = true
                            )
                        )
                    }
                }
                Result.success(mapped)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                connection?.disconnect()
            }
        }

    override suspend fun resolveStreamUrl(item: OnlineSearchResult): Result<OnlineSearchResult> =
        item.id.removePrefix("youtube_").takeIf {
            isConfigured && item.source == SearchSource.YOUTUBE && isValidVideoId(it)
        }?.let { videoId ->
            Result.success(item.copy(audioUrl = "$baseUrl/api/audio/$videoId"))
        } ?: Result.failure(IllegalArgumentException("YouTube Music parçası geçersiz."))

    private fun isValidVideoId(videoId: String): Boolean =
        videoId.matches(Regex("[A-Za-z0-9_-]{11}"))
}
