package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminNotification
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.CatalogConfig
import com.example.data.RegistrationStatus
import com.example.data.DeviceInfoCollector
import com.example.data.DeviceTelemetry
import com.example.data.GuestSessionStore
import com.example.data.LocalGuestSession
import com.example.data.MusicRepository
import com.example.data.MusicSearchRepository
import com.example.data.OfflineDownloadManager
import com.example.data.OfflineTrack
import com.example.data.OnlineSearchResult
import com.example.data.PromoConfig
import com.example.data.Track
import com.example.data.UiState
import com.example.data.UserPlaylist
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(
    private val app: Application,
    private val repository: MusicRepository,
    private val downloadManager: OfflineDownloadManager,
    private val searchRepository: MusicSearchRepository,
    private val guestStore: GuestSessionStore,
    val currentUserId: String,
    val isAdmin: Boolean
) : ViewModel() {

    val isExternalProviderConfigured: Boolean
        get() = searchRepository.isExternalProviderConfigured

    val tracksState: StateFlow<UiState<List<Track>>> = repository.observeTracks(asAdmin = isAdmin)
        .map<List<Track>, UiState<List<Track>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tracks", rootError)
            emit(UiState.Error(rootError.message ?: "Müzik kataloğu yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val heroConfig: StateFlow<CatalogConfig?> = repository.observeHeroConfig()
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val promoConfig: StateFlow<PromoConfig?> = repository.observePromoConfig()
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val appSettings: StateFlow<AppSettings?> = repository.observeAppSettings()
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val ownProfile: StateFlow<UserProfile?> = repository.observeOwnProfile(currentUserId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val allUsers: StateFlow<List<UserProfile>> = if (isAdmin) {
        repository.observeAllUsers()
            .catch { error ->
                Log.w(TAG, "Error observing users", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
    } else {
        flowOf(emptyList<UserProfile>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
    }

    val auditLogs: StateFlow<List<AuditLog>> = if (isAdmin) {
        repository.observeAuditLogs()
            .catch { error ->
                Log.w(TAG, "Error observing audit logs", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
    } else {
        flowOf(emptyList<AuditLog>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
    }

    val userNotifications: StateFlow<List<AdminNotification>> = repository.observeUserNotifications(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val allNotifications: StateFlow<List<AdminNotification>> = if (isAdmin) {
        repository.observeAllNotifications()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
    } else {
        flowOf(emptyList<AdminNotification>())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
    }

    val guestHistory: StateFlow<List<LocalGuestSession>> = guestStore.guestHistory

    val favoriteIds: StateFlow<Set<String>> = repository.observeFavorites(currentUserId)
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val playlists: StateFlow<List<UserPlaylist>> = repository.observePlaylists(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val offlineTracks: StateFlow<List<OfflineTrack>> = downloadManager.downloads
    val downloadProgress: StateFlow<Map<String, Float>> = downloadManager.progressMap

    private val _selectedGenre = MutableStateFlow("Tümü")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _onlineQuery = MutableStateFlow("")
    val onlineQuery: StateFlow<String> = _onlineQuery.asStateFlow()

    private val _onlineResults = MutableStateFlow<List<OnlineSearchResult>>(emptyList())
    val onlineResults: StateFlow<List<OnlineSearchResult>> = _onlineResults.asStateFlow()

    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _onlineSearchError = MutableStateFlow<String?>(null)
    val onlineSearchError: StateFlow<String?> = _onlineSearchError.asStateFlow()

    private val _hasSearchedOnline = MutableStateFlow(false)
    val hasSearchedOnline: StateFlow<Boolean> = _hasSearchedOnline.asStateFlow()

    private val _currentTelemetry = MutableStateFlow<DeviceTelemetry?>(null)
    val currentTelemetry: StateFlow<DeviceTelemetry?> = _currentTelemetry.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            downloadManager.loadExisting()
        }
        viewModelScope.launch {
            guestStore.loadAsync()
        }
        viewModelScope.launch {
            val telemetry = DeviceInfoCollector.collectWithPublicIp(app)
            _currentTelemetry.value = telemetry
            repository.syncUserProfile(telemetry)
            repository.logAuditEvent(
                action = "LOGIN",
                details = if (isAdmin) "Yönetici oturumu açıldı" else "Google ile oturum açıldı",
                telemetry = telemetry
            )
        }
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateOnlineQuery(query: String) {
        _onlineQuery.value = query
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun recordTrackPlay(trackTitle: String) {
        viewModelScope.launch {
            repository.recordTrackPlay(trackTitle, _currentTelemetry.value)
            repository.updatePresenceHeartbeat(trackTitle)
        }
    }

    fun sendPresenceHeartbeat(currentTrackTitle: String = "") {
        viewModelScope.launch {
            repository.updatePresenceHeartbeat(currentTrackTitle)
        }
    }

    fun submitRegistration(firstName: String, lastName: String, phone: String, email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitRegistration(firstName, lastName, phone, email, _currentTelemetry.value)
            _isBusy.value = false
            res.onSuccess {
                repository.logAuditEvent(
                    action = "REGISTRATION_SUBMITTED",
                    details = "Kayıt başvurusu gönderildi: $firstName $lastName ($phone)",
                    telemetry = _currentTelemetry.value
                )
                _feedbackMessage.value = "Kayıt başvurunuz gönderildi. Yönetici onayı bekleniyor."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Başvuru gönderilemedi."
            }
        }
    }

    fun performOnlineSearch(rawQuery: String = _onlineQuery.value) {
        val q = rawQuery.trim()
        _onlineQuery.value = rawQuery
        if (q.isEmpty()) {
            _onlineResults.value = emptyList()
            _onlineSearchError.value = null
            _hasSearchedOnline.value = false
            return
        }
        viewModelScope.launch {
            _isSearchingOnline.value = true
            _onlineSearchError.value = null
            _hasSearchedOnline.value = true
            val result = searchRepository.searchOnline(q)
            _isSearchingOnline.value = false
            result.onSuccess { list ->
                _onlineResults.value = list
            }.onFailure { err ->
                _onlineResults.value = emptyList()
                _onlineSearchError.value = err.localizedMessage ?: "Arama başarısız oldu."
            }
        }
    }

    fun resolveForPlayback(item: OnlineSearchResult, onResolved: (OnlineSearchResult) -> Unit) {
        viewModelScope.launch {
            val res = searchRepository.resolvePlayable(item)
            res.onSuccess(onResolved)
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Parça bağlantısı çözümlenemedi."
                }
        }
    }

    fun downloadTrack(item: OnlineSearchResult) {
        if (appSettings.value?.allowDownloads == false && !isAdmin) {
            _feedbackMessage.value = "İndirme özelliği yönetici tarafından geçici olarak kapatıldı."
            return
        }
        if (downloadManager.isDownloaded(item.id)) {
            _feedbackMessage.value = "\"${item.title}\" zaten İndirilenler'de."
            return
        }
        viewModelScope.launch {
            searchRepository.resolvePlayable(item).onSuccess { resolved ->
                downloadManager.download(resolved)
                    .onSuccess { saved ->
                        _feedbackMessage.value = "\"${saved.title}\" çevrimdışı dinlemeye hazır."
                    }.onFailure { err ->
                        _feedbackMessage.value = err.localizedMessage ?: "İndirme başarısız."
                    }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Ses bağlantısı çözümlenemedi."
            }
        }
    }

    fun importLocalAudio(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = downloadManager.importLocalUri(uri)
            _isBusy.value = false
            res.onSuccess { saved ->
                _feedbackMessage.value = "\"${saved.title}\" İndirilenler'e eklendi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Ses dosyası eklenemedi."
            }
        }
    }

    fun deleteOfflineTrack(offlineTrack: OfflineTrack) {
        viewModelScope.launch {
            val res = downloadManager.deleteDownload(offlineTrack.id)
            res.onSuccess {
                _feedbackMessage.value = "\"${offlineTrack.title}\" cihazdan silindi."
            }.onFailure {
                _feedbackMessage.value = "Dosya silinemedi."
            }
        }
    }

    fun toggleFavorite(trackId: String) {
        val isFav = favoriteIds.value.contains(trackId)
        viewModelScope.launch {
            val result = repository.toggleFavorite(currentUserId, trackId, isFav)
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Favori güncellenemedi."
            }
        }
    }

    fun createPlaylist(name: String, description: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPlaylist(currentUserId, name, description)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Çalma listesi oluşturuldu."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Liste oluşturulamadı."
            }
        }
    }

    fun addTrackToPlaylist(playlist: UserPlaylist, trackId: String) {
        if (playlist.trackIds.contains(trackId)) {
            _feedbackMessage.value = "Bu parça zaten \"${playlist.name}\" listesinde."
            return
        }
        viewModelScope.launch {
            val updated = playlist.trackIds + trackId
            val result = repository.updatePlaylistTracks(currentUserId, playlist.id, updated)
            result.onSuccess {
                _feedbackMessage.value = "\"${playlist.name}\" listesine eklendi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Listeye eklenemedi."
            }
        }
    }

    fun removeTrackFromPlaylist(playlist: UserPlaylist, trackId: String) {
        viewModelScope.launch {
            val updated = playlist.trackIds.filterNot { it == trackId }
            val result = repository.updatePlaylistTracks(currentUserId, playlist.id, updated)
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Parça kaldırılamadı."
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val result = repository.deletePlaylist(currentUserId, playlistId)
            result.onSuccess {
                _feedbackMessage.value = "Liste silindi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Liste silinemedi."
            }
        }
    }

    // --- ADMIN ACTIONS ---

    fun saveTrack(track: Track, onComplete: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveTrack(track)
            _isBusy.value = false
            result.onSuccess {
                val action = if (track.id.isBlank()) "TRACK_ADDED" else "TRACK_UPDATED"
                repository.logAuditEvent(action, "Parça: ${track.title}", _currentTelemetry.value)
                _feedbackMessage.value = if (track.id.isBlank()) "Yeni parça eklendi." else "Parça güncellendi."
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Parça kaydedilemedi."
            }
        }
    }

    fun toggleTrackPublished(track: Track) {
        if (!isAdmin) return
        viewModelScope.launch {
            val next = !track.published
            val result = repository.toggleTrackPublished(track.id, next)
            result.onSuccess {
                _feedbackMessage.value = if (next) "Parça yayına alındı." else "Parça taslağa alındı."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Durum güncellenemedi."
            }
        }
    }

    fun toggleTrackFeatured(track: Track) {
        if (!isAdmin) return
        viewModelScope.launch {
            val next = !track.featured
            val result = repository.toggleTrackFeatured(track.id, next)
            result.onSuccess {
                _feedbackMessage.value = if (next) "Öne çıkarıldı." else "Öne çıkarılanlardan kaldırıldı."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Durum güncellenemedi."
            }
        }
    }

    fun bulkSetPublished(published: Boolean) {
        if (!isAdmin) return
        val ids = (tracksState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.bulkSetPublished(ids, published)
            _isBusy.value = false
            result.onSuccess { count ->
                repository.logAuditEvent(
                    "CONFIG_UPDATED",
                    if (published) "$count parça toplu yayınlandı" else "$count parça toplu taslağa alındı",
                    _currentTelemetry.value
                )
                _feedbackMessage.value = if (published) "$count parça yayına alındı." else "$count parça taslağa alındı."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Toplu işlem başarısız."
            }
        }
    }

    fun deleteTrack(trackId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTrack(trackId)
            _isBusy.value = false
            result.onSuccess {
                repository.logAuditEvent("TRACK_DELETED", "Parça silindi ($trackId)", _currentTelemetry.value)
                _feedbackMessage.value = "Parça silindi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Parça silinemedi."
            }
        }
    }

    fun saveHeroConfig(headline: String, subtitle: String, featuredTrackId: String, active: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveHeroConfig(headline, subtitle, featuredTrackId, active)
            _isBusy.value = false
            result.onSuccess {
                repository.logAuditEvent("CONFIG_UPDATED", "Vitrin bannerı güncellendi", _currentTelemetry.value)
                _feedbackMessage.value = "Vitrin ayarları güncellendi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Vitrin kaydedilemedi."
            }
        }
    }

    fun savePromoConfig(
        enabled: Boolean,
        title: String,
        message: String,
        actionLabel: String,
        actionUrl: String,
        intervalTracks: Long,
        cooldownMinutes: Long
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePromoConfig(
                enabled, title, message, actionLabel, actionUrl, intervalTracks, cooldownMinutes
            )
            _isBusy.value = false
            result.onSuccess {
                repository.logAuditEvent("CONFIG_UPDATED", "Duyuru ayarları güncellendi", _currentTelemetry.value)
                _feedbackMessage.value = "Duyuru ve sıklık ayarları kaydedildi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Duyuru ayarları kaydedilemedi."
            }
        }
    }

    fun saveAppSettings(
        settings: AppSettings,
        auditDetails: String = "Uygulama, tema ve eklenti ayarları güncellendi",
        auditAction: String = "CONFIG_UPDATED"
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveAppSettings(settings)
            _isBusy.value = false
            result.onSuccess {
                repository.logAuditEvent(auditAction, auditDetails, _currentTelemetry.value)
                _feedbackMessage.value = "Ayarlar kaydedildi ve tüm cihazlara uygulandı."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Ayarlar kaydedilemedi."
            }
        }
    }

    fun duplicateTrack(track: Track) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.duplicateTrack(track)
            _isBusy.value = false
            result.onSuccess {
                repository.logAuditEvent("TRACK_ADDED", "Parça kopyalandı: ${track.title}", _currentTelemetry.value)
                _feedbackMessage.value = "\"${track.title}\" taslak olarak kopyalandı."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Parça kopyalanamadı."
            }
        }
    }

    fun moderateUser(user: UserProfile, blocked: Boolean, adminNote: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.moderateUser(user.userId, blocked, adminNote)
            _isBusy.value = false
            result.onSuccess {
                val action = if (blocked) "USER_BLOCKED" else "USER_UNBLOCKED"
                repository.logAuditEvent(
                    action,
                    "${user.displayName} (${if (blocked) "Hesap kapatıldı: $adminNote" else "Hesap açıldı"})",
                    _currentTelemetry.value
                )
                _feedbackMessage.value = if (blocked) "${user.displayName} hesabı kapatıldı." else "${user.displayName} hesabı yeniden açıldı."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Kullanıcı güncellenemedi."
            }
        }
    }

    fun reviewRegistration(user: UserProfile, status: String, note: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.reviewRegistration(user.userId, status, note)
            _isBusy.value = false
            result.onSuccess {
                val label = RegistrationStatus.label(status)
                repository.logAuditEvent(
                    "REGISTRATION_$status",
                    "${user.displayName} → $label ${if (note.isNotBlank()) "($note)" else ""}".trim(),
                    _currentTelemetry.value
                )
                _feedbackMessage.value = "${user.displayName}: $label olarak güncellendi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Başvuru durumu güncellenemedi."
            }
        }
    }

    fun sendNotification(
        base: AdminNotification,
        onComplete: () -> Unit = {}
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val users = allUsers.value
            val sendRes: Result<Int> = when (base.targetAudience) {
                "ALL", "SINGLE" -> {
                    repository.sendNotification(base).map { 1 }
                }
                "ACTIVE" -> {
                    val cutoff = System.currentTimeMillis() - 15L * 60L * 1000L
                    val targets = users.filter {
                        val ts = if (it.lastActiveAtMs > 0L) it.lastActiveAtMs else (it.updatedAt?.toDate()?.time ?: 0L)
                        ts >= cutoff
                    }
                    if (targets.isEmpty()) {
                        Result.failure(IllegalStateException("Son 15 dakikada aktif kullanıcı bulunamadı."))
                    } else {
                        var count = 0
                        for (u in targets) {
                            if (repository.sendNotification(base.copy(targetUserId = u.userId, targetUserName = u.displayName)).isSuccess) count++
                        }
                        Result.success(count)
                    }
                }
                "APPROVED" -> {
                    val targets = users.filter { it.registrationStatus == RegistrationStatus.APPROVED }
                    if (targets.isEmpty()) {
                        Result.failure(IllegalStateException("Onaylı kullanıcı bulunamadı."))
                    } else {
                        var count = 0
                        for (u in targets) {
                            if (repository.sendNotification(base.copy(targetUserId = u.userId, targetUserName = u.displayName)).isSuccess) count++
                        }
                        Result.success(count)
                    }
                }
                else -> {
                    if (users.isEmpty()) {
                        repository.sendNotification(base.copy(targetUserId = "ALL", targetUserName = "Tüm Kullanıcılar")).map { 1 }
                    } else {
                        var count = 0
                        for (u in users) {
                            if (repository.sendNotification(base.copy(targetUserId = u.userId, targetUserName = u.displayName)).isSuccess) count++
                        }
                        Result.success(count)
                    }
                }
            }
            _isBusy.value = false
            sendRes.onSuccess { sentCount ->
                repository.logAuditEvent(
                    "NOTIFICATION_SENT",
                    "${base.type} (${base.targetAudience}) → $sentCount alıcı: ${base.title}",
                    _currentTelemetry.value
                )
                _feedbackMessage.value = if (base.targetAudience == "ALL") {
                    "Toplu bildirim tüm kullanıcılara gönderildi."
                } else {
                    "Bildirim $sentCount hedefe gönderildi."
                }
                onComplete()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Bildirim gönderilemedi."
            }
        }
    }

    fun deleteNotification(notifId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = repository.deleteNotification(notifId)
            res.onSuccess {
                _feedbackMessage.value = "Bildirim silindi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Bildirim silinemedi."
            }
        }
    }

    fun deleteUserRecord(user: UserProfile) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteUserRecord(user.userId)
            _isBusy.value = false
            result.onSuccess {
                repository.logAuditEvent("USER_DELETED", "Kayıt silindi: ${user.displayName}", _currentTelemetry.value)
                _feedbackMessage.value = "${user.displayName} kaydı silindi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Kullanıcı silinemedi."
            }
        }
    }

    fun deleteGuestRecord(guestId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            guestStore.deleteGuestRecord(guestId)
            _feedbackMessage.value = "Yerel misafir kaydı silindi."
        }
    }

    fun clearAuditLogs() {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.clearAuditLogs()
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = "$count kayıt temizlendi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Kayıtlar temizlenemedi."
            }
        }
    }

    fun seedStarterCatalog() {
        if (!isAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedStarterCatalog()
            _isBusy.value = false
            result.onSuccess { added ->
                repository.logAuditEvent("TRACK_ADDED", "$added başlangıç parçası yüklendi", _currentTelemetry.value)
                _feedbackMessage.value = "$added başlangıç parçası stüdyoya eklendi."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Katalog yüklenemedi."
            }
        }
    }

    private companion object {
        const val TAG = "MusicVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
