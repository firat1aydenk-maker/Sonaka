package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class OfflineDownloadManager(context: Context) {
    private val appContext = context.applicationContext
    private val musicDir: File by lazy { File(appContext.filesDir, "offline_music") }
    private val coversDir: File by lazy { File(musicDir, "covers") }
    private val indexFile: File by lazy { File(musicDir, "index.json") }

    private val _downloads = MutableStateFlow<List<OfflineTrack>>(emptyList())
    val downloads: StateFlow<List<OfflineTrack>> = _downloads.asStateFlow()

    private val _progressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    val progressMap: StateFlow<Map<String, Float>> = _progressMap.asStateFlow()

    private val lock = Any()
    private val loadMutex = Mutex()
    @Volatile
    private var isLoaded = false

    suspend fun loadExisting() = withContext(Dispatchers.IO) {
        if (isLoaded) return@withContext
        loadMutex.withLock {
            if (isLoaded) return@withLock
            musicDir.mkdirs()
            coversDir.mkdirs()
            val loaded = loadIndex()
            synchronized(lock) {
                _downloads.value = loaded
            }
            isLoaded = true
        }
    }

    fun isDownloaded(trackId: String): Boolean {
        val cleanId = sanitizeId(trackId)
        return _downloads.value.any { it.id == cleanId && File(it.localAudioPath).exists() }
    }

    fun totalStorageBytes(): Long =
        _downloads.value.sumOf { it.fileSizeBytes }

    suspend fun download(item: OnlineSearchResult): Result<OfflineTrack> =
        withContext(Dispatchers.IO) {
            loadExisting()
            val cleanId = sanitizeId(item.id)
            if (!item.audioUrl.startsWith("https://")) {
                return@withContext Result.failure(
                    IllegalArgumentException("Yalnızca güvenli HTTPS ses bağlantıları indirilebilir.")
                )
            }
            if (_progressMap.value.containsKey(cleanId)) {
                return@withContext Result.failure(
                    IllegalStateException("Bu parça zaten indiriliyor.")
                )
            }

            _progressMap.update { it + (cleanId to 0.02f) }

            var tempFile: File? = null
            var connection: HttpURLConnection? = null

            try {
                val url = URL(item.audioUrl)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    setRequestProperty("User-Agent", "SonoraMusicAndroid/1.0")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("İndirme başarısız oldu (HTTP $code).")
                    )
                }

                val contentLength = connection.contentLengthLong
                val maxBytes = 60L * 1024L * 1024L // 60 MB safety cap per file
                if (contentLength > maxBytes) {
                    return@withContext Result.failure(
                        IllegalStateException("Dosya çok büyük (en fazla 60 MB).")
                    )
                }

                val ext = inferAudioExtension(item.audioUrl, connection.contentType)
                val downloadTempFile = File(musicDir, "$cleanId.$ext.part")
                tempFile = downloadTempFile
                val targetFile = File(musicDir, "$cleanId.$ext")
                var totalRead = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(downloadTempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        var lastReported = 0.02f
                        while (input.read(buffer).also { read = it } != -1) {
                            totalRead += read
                            if (totalRead > maxBytes) {
                                throw IllegalStateException("Dosya 60 MB sınırını aştı.")
                            }
                            output.write(buffer, 0, read)
                            if (contentLength > 0L) {
                                val pct = (totalRead.toFloat() / contentLength.toFloat()).coerceIn(0.02f, 0.98f)
                                if (pct - lastReported >= 0.04f) {
                                    lastReported = pct
                                    _progressMap.update { it + (cleanId to pct) }
                                }
                            }
                        }
                    }
                }

                if (totalRead <= 0L) {
                    downloadTempFile.delete()
                    return@withContext Result.failure(IllegalStateException("İndirilen dosya boş."))
                }

                if (targetFile.exists()) targetFile.delete()
                if (!downloadTempFile.renameTo(targetFile)) {
                    downloadTempFile.copyTo(targetFile, overwrite = true)
                    downloadTempFile.delete()
                }

                val localCoverPath = if (item.coverUrl.startsWith("https://")) {
                    downloadCoverSafe(cleanId, item.coverUrl)
                } else null

                val saved = OfflineTrack(
                    id = cleanId,
                    title = item.title,
                    artist = item.artist,
                    album = item.album,
                    genre = item.genre,
                    localAudioPath = targetFile.absolutePath,
                    localCoverPath = localCoverPath,
                    remoteCoverUrl = item.coverUrl,
                    durationSec = item.durationSec,
                    fileSizeBytes = targetFile.length(),
                    source = item.source.name,
                    isPreview = item.isPreview,
                    downloadedAtMs = System.currentTimeMillis()
                )

                synchronized(lock) {
                    val updated = listOf(saved) + _downloads.value.filterNot { it.id == cleanId }
                    saveIndex(updated)
                    _downloads.value = updated
                }
                Result.success(saved)
            } catch (e: CancellationException) {
                tempFile?.delete()
                throw e
            } catch (e: Exception) {
                tempFile?.delete()
                Result.failure(
                    IllegalStateException(e.localizedMessage ?: "Parça indirilemedi.")
                )
            } finally {
                connection?.disconnect()
                _progressMap.update { it - cleanId }
            }
        }

    suspend fun importLocalUri(uri: Uri): Result<OfflineTrack> = withContext(Dispatchers.IO) {
        loadExisting()
        val resolver = appContext.contentResolver
        val maxBytes = 100L * 1024L * 1024L // 100 MB safety cap
        var displayName = "Cihazdan Parça"
        var declaredSize = -1L

        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            declaredSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

            if (declaredSize > maxBytes) {
                return@withContext Result.failure(IllegalStateException("Ses dosyası çok büyük (en fazla 100 MB)."))
            }

            val ext = inferLocalExtension(displayName, resolver.getType(uri))
            val cleanId = sanitizeId("local_${displayName.substringBeforeLast('.')}_${uri.toString().hashCode().toUInt()}")
            val targetFile = File(musicDir, "$cleanId.$ext")
            val tempFile = File(musicDir, "$cleanId.$ext.part")

            var totalRead = 0L
            val input = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Seçilen dosya açılamadı."))
            input.use { stream ->
                FileOutputStream(tempFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (stream.read(buffer).also { read = it } != -1) {
                        totalRead += read
                        if (totalRead > maxBytes) {
                            tempFile.delete()
                            return@withContext Result.failure(IllegalStateException("Dosya 100 MB sınırını aştı."))
                        }
                        out.write(buffer, 0, read)
                    }
                }
            }

            if (totalRead <= 0L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("Seçilen dosya boş."))
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            var metaTitle = displayName.substringBeforeLast('.').ifBlank { "Cihazdan Parça" }
            var metaArtist = "Yerel Dosya"
            var metaAlbum = "Cihaz"
            var metaGenre = "Diğer"
            var durationSec = 0L

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(targetFile.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.trim()?.takeIf { it.isNotEmpty() }?.let { metaTitle = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.trim()?.takeIf { it.isNotEmpty() }?.let { metaArtist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.trim()?.takeIf { it.isNotEmpty() }?.let { metaAlbum = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                    ?.trim()?.takeIf { it.isNotEmpty() }?.let { metaGenre = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { durationSec = (it / 1000L).coerceAtLeast(0L) }
            } catch (_: Exception) {
                // Keep filename fallback metadata
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }

            val saved = OfflineTrack(
                id = cleanId,
                title = metaTitle.take(120),
                artist = metaArtist.take(100),
                album = metaAlbum.take(100),
                genre = metaGenre.take(40),
                localAudioPath = targetFile.absolutePath,
                localCoverPath = null,
                remoteCoverUrl = "preset:analog",
                durationSec = durationSec,
                fileSizeBytes = targetFile.length(),
                source = SearchSource.LOCAL.name,
                isPreview = false,
                downloadedAtMs = System.currentTimeMillis()
            )

            synchronized(lock) {
                val updated = listOf(saved) + _downloads.value.filterNot { it.id == cleanId }
                saveIndex(updated)
                _downloads.value = updated
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Ses dosyası eklenemedi."))
        }
    }

    suspend fun deleteDownload(trackId: String): Result<Unit> = withContext(Dispatchers.IO) {
        loadExisting()
        val cleanId = sanitizeId(trackId)
        try {
            synchronized(lock) {
                val existing = _downloads.value.firstOrNull { it.id == cleanId }
                if (existing != null) {
                    File(existing.localAudioPath).delete()
                    existing.localCoverPath?.let { File(it).delete() }
                }
                val updated = _downloads.value.filterNot { it.id == cleanId }
                saveIndex(updated)
                _downloads.value = updated
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun inferLocalExtension(fileName: String, mimeType: String?): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".m4a") || mimeType?.contains("mp4") == true -> "m4a"
            lower.endsWith(".ogg") || mimeType?.contains("ogg") == true -> "ogg"
            lower.endsWith(".wav") || mimeType?.contains("wav") == true -> "wav"
            lower.endsWith(".flac") || mimeType?.contains("flac") == true -> "flac"
            lower.endsWith(".aac") || mimeType?.contains("aac") == true -> "aac"
            else -> "mp3"
        }
    }

    private fun downloadCoverSafe(cleanId: String, coverUrl: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val coverFile = File(coversDir, "$cleanId.jpg")
            conn = (URL(coverUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    FileOutputStream(coverFile).use { output ->
                        input.copyTo(output)
                    }
                }
                coverFile.absolutePath.takeIf { coverFile.length() > 0L }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun inferAudioExtension(url: String, contentType: String?): String {
        val clean = url.substringBefore("?").lowercase()
        return when {
            clean.endsWith(".m4a") || contentType?.contains("audio/mp4", ignoreCase = true) == true -> "m4a"
            clean.endsWith(".webm") || contentType?.contains("webm", ignoreCase = true) == true -> "webm"
            clean.endsWith(".ogg") || contentType?.contains("ogg", ignoreCase = true) == true -> "ogg"
            clean.endsWith(".wav") || contentType?.contains("wav", ignoreCase = true) == true -> "wav"
            clean.endsWith(".aac") || contentType?.contains("aac", ignoreCase = true) == true -> "aac"
            clean.endsWith(".mp3") || contentType?.contains("audio/mpeg", ignoreCase = true) == true -> "mp3"
            else -> "mp3"
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80).ifEmpty { "track_${System.currentTimeMillis()}" }

    private fun loadIndex(): List<OfflineTrack> {
        return try {
            if (!indexFile.exists()) return emptyList()
            val arr = JSONArray(indexFile.readText())
            val list = ArrayList<OfflineTrack>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val audioPath = obj.optString("localAudioPath")
                if (audioPath.isEmpty() || !File(audioPath).exists()) continue
                val coverPath = obj.optString("localCoverPath").takeIf { it.isNotEmpty() && File(it).exists() }
                list.add(
                    OfflineTrack(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        artist = obj.optString("artist"),
                        album = obj.optString("album"),
                        genre = obj.optString("genre"),
                        localAudioPath = audioPath,
                        localCoverPath = coverPath,
                        remoteCoverUrl = obj.optString("remoteCoverUrl", "preset:midnight"),
                        durationSec = obj.optLong("durationSec", 0L),
                        fileSizeBytes = obj.optLong("fileSizeBytes", File(audioPath).length()),
                        source = obj.optString("source", "SONORA"),
                        isPreview = obj.optBoolean("isPreview", false),
                        downloadedAtMs = obj.optLong("downloadedAtMs", 0L)
                    )
                )
            }
            list.sortedByDescending { it.downloadedAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveIndex(list: List<OfflineTrack>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("album", t.album)
                    put("genre", t.genre)
                    put("localAudioPath", t.localAudioPath)
                    put("localCoverPath", t.localCoverPath ?: "")
                    put("remoteCoverUrl", t.remoteCoverUrl)
                    put("durationSec", t.durationSec)
                    put("fileSizeBytes", t.fileSizeBytes)
                    put("source", t.source)
                    put("isPreview", t.isPreview)
                    put("downloadedAtMs", t.downloadedAtMs)
                }
            )
        }
        indexFile.writeText(arr.toString())
    }
}

fun formatFileSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return "%.1f MB".format(mb)
}
