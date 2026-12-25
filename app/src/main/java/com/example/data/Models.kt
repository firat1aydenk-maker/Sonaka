package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "merhabah5555@gmail.com"

val MUSIC_GENRES = listOf(
    "Tümü",
    "Elektronik",
    "Pop",
    "Rock",
    "Lo-Fi",
    "Caz",
    "Akustik",
    "Hip-Hop",
    "Klasik"
)

val EDITABLE_GENRES = MUSIC_GENRES.drop(1)

data class CoverPreset(
    val key: String,
    val label: String,
    @param:DrawableRes val drawableRes: Int
)

val COVER_PRESETS = listOf(
    CoverPreset("preset:midnight", "Gece Plağı", R.drawable.img_cover_midnight),
    CoverPreset("preset:horizon", "Alacakaranlık", R.drawable.img_cover_horizon),
    CoverPreset("preset:analog", "Analog Stüdyo", R.drawable.img_cover_analog),
    CoverPreset("preset:studio", "Lounge", R.drawable.img_hero_studio)
)

fun resolvePresetDrawable(coverUrl: String): Int? =
    COVER_PRESETS.firstOrNull { it.key == coverUrl }?.drawableRes

@Keep
@IgnoreExtraProperties
data class Track(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "Elektronik",
    val audioUrl: String = "",
    val coverUrl: String = "preset:midnight",
    val durationSec: Long = 0L,
    val lyrics: String = "",
    val featured: Boolean = false,
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogConfig(
    @DocumentId val id: String = "",
    val headline: String = "Geceye Özel Seçki",
    val subtitle: String = "Sonora stüdyosundan özenle seçilmiş yüksek kaliteli kayıtlar.",
    val featuredTrackId: String = "",
    val active: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val email: String = "",
    val accountType: String = "GOOGLE",
    val registrationStatus: String = "NONE", // NONE, PENDING, REVIEWING, APPROVED, REJECTED
    val registrationNote: String = "",
    val deviceModel: String = "",
    val deviceBrand: String = "",
    val androidVersion: String = "",
    val appVersion: String = "",
    val networkType: String = "",
    val locale: String = "",
    val ipAddress: String = "",
    val sessionCount: Long = 1L,
    val totalPlays: Long = 0L,
    val lastActiveAtMs: Long = 0L,
    val currentTrackTitle: String = "",
    val blocked: Boolean = false,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Sonora kısa bir bakım çalışması nedeniyle geçici olarak kullanılamıyor.",
    val allowGuestMode: Boolean = true,
    val allowDownloads: Boolean = true,
    val minAppVersion: String = "1.0",
    val welcomeBanner: String = "",
    // Theme Engine Controls
    val defaultThemeId: String = "obsidyen_altin",
    val forceDefaultTheme: Boolean = false,
    val allowCustomThemes: Boolean = true,
    val allowPhotoBackgrounds: Boolean = true,
    val customPresetsJson: String = "",
    // Real Functional Plugins / Feature Modules
    val enableSleepTimer: Boolean = true,
    val enablePlaybackSpeed: Boolean = true,
    val enableEqualizer: Boolean = true,
    val enableVisualizer: Boolean = true,
    val enableSearchFilters: Boolean = true,
    val enableOfflineBadges: Boolean = true,
    val enableWelcomeBanner: Boolean = true,
    val enablePromoBanner: Boolean = true,
    val enableProfileStats: Boolean = false,
    val enableAutoplay: Boolean = true,
    val pluginConfigJson: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val action: String = "",
    val details: String = "",
    val deviceModel: String = "",
    val ipAddress: String = "",
    val networkType: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteTrack(
    @DocumentId val id: String = "",
    val trackId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPlaylist(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoConfig(
    @DocumentId val id: String = "",
    val enabled: Boolean = false,
    val title: String = "Stüdyo Duyurusu",
    val message: String = "Sonora'da yeni parçalar ve güncellemeler sizi bekliyor.",
    val actionLabel: String = "",
    val actionUrl: String = "",
    val intervalTracks: Long = 3L,
    val cooldownMinutes: Long = 5L,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SearchSource(val label: String) {
    SONORA("Sonora Kataloğu"),
    YOUTUBE("YouTube Music"),
    CUSTOM_API("Özel API / Kütüphane"),
    DIRECT("Doğrudan Bağlantı"),
    LOCAL("Cihazdan Eklendi")
}

data class OnlineSearchResult(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val audioUrl: String,
    val coverUrl: String,
    val durationSec: Long,
    val source: SearchSource,
    val isPreview: Boolean = false,
    val downloadable: Boolean = true
)

data class OfflineTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val localAudioPath: String,
    val localCoverPath: String? = null,
    val remoteCoverUrl: String = "preset:midnight",
    val durationSec: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val source: String = "SONORA",
    val isPreview: Boolean = false,
    val downloadedAtMs: Long = 0L
) {
    fun toTrack(): Track = Track(
        id = "offline_$id",
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        audioUrl = "file://$localAudioPath",
        coverUrl = localCoverPath?.let { "file://$it" } ?: remoteCoverUrl,
        durationSec = durationSec,
        published = true
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
