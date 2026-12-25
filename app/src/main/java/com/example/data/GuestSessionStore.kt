package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class LocalGuestSession(
    val guestId: String,
    val displayName: String,
    val phone: String = "",
    val deviceModel: String = "",
    val deviceBrand: String = "",
    val androidVersion: String = "",
    val appVersion: String = "",
    val networkType: String = "",
    val locale: String = "",
    val ipAddress: String = "",
    val sessionCount: Int = 1,
    val totalPlays: Int = 0,
    val firstSeenMs: Long = System.currentTimeMillis(),
    val lastSeenMs: Long = System.currentTimeMillis()
)

class GuestSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sonora_guest_store", Context.MODE_PRIVATE)

    private val _activeSession = MutableStateFlow<LocalGuestSession?>(null)
    val activeSession: StateFlow<LocalGuestSession?> = _activeSession.asStateFlow()

    private val _guestHistory = MutableStateFlow<List<LocalGuestSession>>(emptyList())
    val guestHistory: StateFlow<List<LocalGuestSession>> = _guestHistory.asStateFlow()

    private val _localFavorites = MutableStateFlow<Set<String>>(emptySet())
    val localFavorites: StateFlow<Set<String>> = _localFavorites.asStateFlow()

    private val _localPlaylists = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val localPlaylists: StateFlow<List<UserPlaylist>> = _localPlaylists.asStateFlow()

    @Volatile
    private var loaded = false

    suspend fun loadAsync() = withContext(Dispatchers.IO) {
        if (loaded) return@withContext
        val history = readHistory()
        val activeId = prefs.getString(KEY_ACTIVE_ID, null)
        _guestHistory.value = history
        _activeSession.value = activeId?.let { id -> history.firstOrNull { it.guestId == id } }
        _localFavorites.value = prefs.getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toSet()
        _localPlaylists.value = readPlaylists()
        loaded = true
    }

    suspend fun startGuestSession(
        name: String,
        phone: String,
        telemetry: DeviceTelemetry
    ): LocalGuestSession =
        withContext(Dispatchers.IO) {
            loadAsync()
            val cleanName = name.trim().take(40).ifEmpty { "Misafir" }
            val cleanPhone = phone.trim().take(24)
            val phoneDigits = cleanPhone.filter { it.isDigit() }
            val now = System.currentTimeMillis()
            val existing = _guestHistory.value.firstOrNull { saved ->
                val savedDigits = saved.phone.filter { it.isDigit() }
                (phoneDigits.length >= 10 && savedDigits == phoneDigits) ||
                    (savedDigits.isEmpty() && saved.displayName.equals(cleanName, ignoreCase = true))
            }
            val session = if (existing != null) {
                existing.copy(
                    displayName = cleanName,
                    phone = cleanPhone.ifBlank { existing.phone },
                    deviceModel = telemetry.deviceModel,
                    deviceBrand = telemetry.deviceBrand,
                    androidVersion = telemetry.androidVersion,
                    appVersion = telemetry.appVersion,
                    networkType = telemetry.networkType,
                    locale = telemetry.locale,
                    ipAddress = telemetry.ipAddress,
                    sessionCount = existing.sessionCount + 1,
                    lastSeenMs = now
                )
            } else {
                LocalGuestSession(
                    guestId = "guest_${UUID.randomUUID().toString().take(8)}",
                    displayName = cleanName,
                    phone = cleanPhone,
                    deviceModel = telemetry.deviceModel,
                    deviceBrand = telemetry.deviceBrand,
                    androidVersion = telemetry.androidVersion,
                    appVersion = telemetry.appVersion,
                    networkType = telemetry.networkType,
                    locale = telemetry.locale,
                    ipAddress = telemetry.ipAddress,
                    sessionCount = 1,
                    totalPlays = 0,
                    firstSeenMs = now,
                    lastSeenMs = now
                )
            }
            val updated = listOf(session) + _guestHistory.value.filterNot { it.guestId == session.guestId }
            saveHistory(updated)
            prefs.edit().putString(KEY_ACTIVE_ID, session.guestId).apply()
            _guestHistory.value = updated
            _activeSession.value = session
            session
        }

    suspend fun updateActiveTelemetry(telemetry: DeviceTelemetry) = withContext(Dispatchers.IO) {
        val current = _activeSession.value ?: return@withContext
        val updatedSession = current.copy(
            deviceModel = telemetry.deviceModel,
            deviceBrand = telemetry.deviceBrand,
            androidVersion = telemetry.androidVersion,
            appVersion = telemetry.appVersion,
            networkType = telemetry.networkType,
            locale = telemetry.locale,
            ipAddress = telemetry.ipAddress,
            lastSeenMs = System.currentTimeMillis()
        )
        val updated = listOf(updatedSession) + _guestHistory.value.filterNot { it.guestId == updatedSession.guestId }
        saveHistory(updated)
        _guestHistory.value = updated
        _activeSession.value = updatedSession
    }

    suspend fun incrementActivePlays() = withContext(Dispatchers.IO) {
        val current = _activeSession.value ?: return@withContext
        val updatedSession = current.copy(
            totalPlays = current.totalPlays + 1,
            lastSeenMs = System.currentTimeMillis()
        )
        val updated = listOf(updatedSession) + _guestHistory.value.filterNot { it.guestId == updatedSession.guestId }
        saveHistory(updated)
        _guestHistory.value = updated
        _activeSession.value = updatedSession
    }

    suspend fun renameActiveGuest(newName: String) = withContext(Dispatchers.IO) {
        val current = _activeSession.value ?: return@withContext
        val clean = newName.trim().take(40)
        if (clean.length < 2) return@withContext
        val updatedSession = current.copy(displayName = clean, lastSeenMs = System.currentTimeMillis())
        val updated = listOf(updatedSession) + _guestHistory.value.filterNot { it.guestId == updatedSession.guestId }
        saveHistory(updated)
        _guestHistory.value = updated
        _activeSession.value = updatedSession
    }

    suspend fun signOutGuest() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_ACTIVE_ID).apply()
        _activeSession.value = null
    }

    suspend fun deleteGuestRecord(guestId: String) = withContext(Dispatchers.IO) {
        val updated = _guestHistory.value.filterNot { it.guestId == guestId }
        saveHistory(updated)
        _guestHistory.value = updated
        if (_activeSession.value?.guestId == guestId) {
            prefs.edit().remove(KEY_ACTIVE_ID).apply()
            _activeSession.value = null
        }
    }

    suspend fun toggleLocalFavorite(trackId: String) = withContext(Dispatchers.IO) {
        val current = _localFavorites.value.toMutableSet()
        if (!current.add(trackId)) current.remove(trackId)
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
        _localFavorites.value = current
    }

    suspend fun createLocalPlaylist(name: String, description: String) = withContext(Dispatchers.IO) {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return@withContext
        val pl = UserPlaylist(
            id = "local_pl_${System.currentTimeMillis()}",
            name = clean,
            description = description.trim().take(200),
            trackIds = emptyList()
        )
        val updated = listOf(pl) + _localPlaylists.value
        savePlaylists(updated)
        _localPlaylists.value = updated
    }

    suspend fun deleteLocalPlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        val updated = _localPlaylists.value.filterNot { it.id == playlistId }
        savePlaylists(updated)
        _localPlaylists.value = updated
    }

    suspend fun addTrackToLocalPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val updated = _localPlaylists.value.map { pl ->
            if (pl.id == playlistId && !pl.trackIds.contains(trackId)) {
                pl.copy(trackIds = (pl.trackIds + trackId).take(100))
            } else pl
        }
        savePlaylists(updated)
        _localPlaylists.value = updated
    }

    suspend fun removeTrackFromLocalPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val updated = _localPlaylists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(trackIds = pl.trackIds.filterNot { it == trackId }) else pl
        }
        savePlaylists(updated)
        _localPlaylists.value = updated
    }

    private fun readHistory(): List<LocalGuestSession> {
        return try {
            val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        LocalGuestSession(
                            guestId = o.optString("guestId"),
                            displayName = o.optString("displayName", "Misafir"),
                            phone = o.optString("phone", ""),
                            deviceModel = o.optString("deviceModel"),
                            deviceBrand = o.optString("deviceBrand"),
                            androidVersion = o.optString("androidVersion"),
                            appVersion = o.optString("appVersion"),
                            networkType = o.optString("networkType"),
                            locale = o.optString("locale"),
                            ipAddress = o.optString("ipAddress"),
                            sessionCount = o.optInt("sessionCount", 1),
                            totalPlays = o.optInt("totalPlays", 0),
                            firstSeenMs = o.optLong("firstSeenMs", 0L),
                            lastSeenMs = o.optLong("lastSeenMs", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.lastSeenMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveHistory(list: List<LocalGuestSession>) {
        val arr = JSONArray()
        list.take(50).forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("guestId", s.guestId)
                    put("displayName", s.displayName)
                    put("phone", s.phone)
                    put("deviceModel", s.deviceModel)
                    put("deviceBrand", s.deviceBrand)
                    put("androidVersion", s.androidVersion)
                    put("appVersion", s.appVersion)
                    put("networkType", s.networkType)
                    put("locale", s.locale)
                    put("ipAddress", s.ipAddress)
                    put("sessionCount", s.sessionCount)
                    put("totalPlays", s.totalPlays)
                    put("firstSeenMs", s.firstSeenMs)
                    put("lastSeenMs", s.lastSeenMs)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun readPlaylists(): List<UserPlaylist> {
        return try {
            val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val idsArr = o.optJSONArray("trackIds") ?: JSONArray()
                    val ids = (0 until idsArr.length()).mapNotNull { idsArr.optString(it).takeIf(String::isNotBlank) }
                    add(
                        UserPlaylist(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            description = o.optString("description"),
                            trackIds = ids
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePlaylists(list: List<UserPlaylist>) {
        val arr = JSONArray()
        list.forEach { pl ->
            arr.put(
                JSONObject().apply {
                    put("id", pl.id)
                    put("name", pl.name)
                    put("description", pl.description)
                    put("trackIds", JSONArray(pl.trackIds))
                }
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    private companion object {
        const val KEY_ACTIVE_ID = "active_guest_id"
        const val KEY_HISTORY = "guest_history_json"
        const val KEY_FAVORITES = "local_favorites"
        const val KEY_PLAYLISTS = "local_playlists_json"
    }
}
