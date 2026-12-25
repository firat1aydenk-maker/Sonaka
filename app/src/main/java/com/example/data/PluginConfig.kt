package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONObject

@Keep
data class PluginConfig(
    // 1. Sleep Timer
    val sleepDefaultMinutes: Int = 30,
    val sleepOptionsCsv: String = "5,15,30,45,60",
    // 2. Playback Speed
    val speedDefault: Float = 1.0f,
    val speedMax: Float = 2.0f,
    // 3. Equalizer
    val eqDefaultPreset: String = "FLAT",
    val eqBassBoostMb: Int = 450,
    val eqLoudGainMb: Int = 700,
    // 4. Visualizer
    val visualizerBarCount: Int = 18,
    val visualizerSensitivity: Float = 1.0f,
    // 5. Autoplay
    val autoplayLoopDefault: Boolean = false,
    // 6. Lyrics
    val enableLyrics: Boolean = true,
    val lyricsFontSizeSp: Int = 16,
    val lyricsCentered: Boolean = true,
    // 7. Background Playback
    val enableBackgroundPlayback: Boolean = true,
    val bgStopOnTaskRemoved: Boolean = false,
    // 8. Theme Studio
    val maxUserThemes: Int = 12,
    // 9. Photo Background
    val photoMaxDimPercent: Int = 80,
    // 10. Search Filters
    val searchPlaceholder: String = "Şarkı, sanatçı veya tür ara...",
    // 11. Offline Badges
    val offlineBadgeStyle: String = "BOYUT",
    // 12. Welcome Banner
    val welcomeCustomText: String = "Stüdyo kalitesinde müziğe hoş geldiniz.",
    // 13. Promo Engine
    val promoAutoDismissSec: Int = 0,
    // 14. Notifications & Popup Engine
    val enableNotifications: Boolean = true,
    val popupAutoShow: Boolean = true,
    // 15. Smart Image Auto-Enhancement
    val enableSmartEnhance: Boolean = true,
    val smartEnhanceStrength: Int = 65,
    // 16. Legacy Registration Flag (disabled)
    val enableRegistrationGate: Boolean = false,
    val registrationWelcomeNote: String = ""
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("sleepDefaultMinutes", sleepDefaultMinutes.coerceIn(5, 180))
        obj.put("sleepOptionsCsv", sleepOptionsCsv.take(60))
        obj.put("speedDefault", speedDefault.toDouble())
        obj.put("speedMax", speedMax.toDouble())
        obj.put("eqDefaultPreset", eqDefaultPreset.take(20))
        obj.put("eqBassBoostMb", eqBassBoostMb.coerceIn(0, 1200))
        obj.put("eqLoudGainMb", eqLoudGainMb.coerceIn(0, 1200))
        obj.put("visualizerBarCount", visualizerBarCount.coerceIn(6, 36))
        obj.put("visualizerSensitivity", visualizerSensitivity.toDouble())
        obj.put("autoplayLoopDefault", autoplayLoopDefault)
        obj.put("enableLyrics", enableLyrics)
        obj.put("lyricsFontSizeSp", lyricsFontSizeSp.coerceIn(13, 24))
        obj.put("lyricsCentered", lyricsCentered)
        obj.put("enableBackgroundPlayback", enableBackgroundPlayback)
        obj.put("bgStopOnTaskRemoved", bgStopOnTaskRemoved)
        obj.put("maxUserThemes", maxUserThemes.coerceIn(1, 50))
        obj.put("photoMaxDimPercent", photoMaxDimPercent.coerceIn(30, 95))
        obj.put("searchPlaceholder", searchPlaceholder.take(80))
        obj.put("offlineBadgeStyle", offlineBadgeStyle.take(24))
        obj.put("welcomeCustomText", welcomeCustomText.take(180))
        obj.put("promoAutoDismissSec", promoAutoDismissSec.coerceIn(0, 60))
        obj.put("enableNotifications", enableNotifications)
        obj.put("popupAutoShow", popupAutoShow)
        obj.put("enableSmartEnhance", enableSmartEnhance)
        obj.put("smartEnhanceStrength", smartEnhanceStrength.coerceIn(0, 100))
        obj.put("enableRegistrationGate", enableRegistrationGate)
        obj.put("registrationWelcomeNote", registrationWelcomeNote.take(260))
        return obj.toString()
    }

    fun parsedSleepOptions(): List<Int> {
        val parsed = sleepOptionsCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..240 }
            .distinct()
            .sorted()
        return if (parsed.isEmpty()) listOf(5, 15, 30, 45, 60) else parsed
    }

    companion object {
        fun fromJsonString(raw: String): PluginConfig {
            if (raw.isBlank()) return PluginConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val d = PluginConfig()
                PluginConfig(
                    sleepDefaultMinutes = obj.optInt("sleepDefaultMinutes", d.sleepDefaultMinutes).coerceIn(5, 180),
                    sleepOptionsCsv = obj.optString("sleepOptionsCsv", d.sleepOptionsCsv),
                    speedDefault = obj.optDouble("speedDefault", d.speedDefault.toDouble()).toFloat().coerceIn(0.75f, 2.0f),
                    speedMax = obj.optDouble("speedMax", d.speedMax.toDouble()).toFloat().coerceIn(1.25f, 2.5f),
                    eqDefaultPreset = obj.optString("eqDefaultPreset", d.eqDefaultPreset),
                    eqBassBoostMb = obj.optInt("eqBassBoostMb", d.eqBassBoostMb).coerceIn(0, 1200),
                    eqLoudGainMb = obj.optInt("eqLoudGainMb", d.eqLoudGainMb).coerceIn(0, 1200),
                    visualizerBarCount = obj.optInt("visualizerBarCount", d.visualizerBarCount).coerceIn(6, 36),
                    visualizerSensitivity = obj.optDouble("visualizerSensitivity", d.visualizerSensitivity.toDouble()).toFloat().coerceIn(0.5f, 2.0f),
                    autoplayLoopDefault = obj.optBoolean("autoplayLoopDefault", d.autoplayLoopDefault),
                    enableLyrics = obj.optBoolean("enableLyrics", d.enableLyrics),
                    lyricsFontSizeSp = obj.optInt("lyricsFontSizeSp", d.lyricsFontSizeSp).coerceIn(13, 24),
                    lyricsCentered = obj.optBoolean("lyricsCentered", d.lyricsCentered),
                    enableBackgroundPlayback = obj.optBoolean("enableBackgroundPlayback", d.enableBackgroundPlayback),
                    bgStopOnTaskRemoved = obj.optBoolean("bgStopOnTaskRemoved", d.bgStopOnTaskRemoved),
                    maxUserThemes = obj.optInt("maxUserThemes", d.maxUserThemes).coerceIn(1, 50),
                    photoMaxDimPercent = obj.optInt("photoMaxDimPercent", d.photoMaxDimPercent).coerceIn(30, 95),
                    searchPlaceholder = obj.optString("searchPlaceholder", d.searchPlaceholder),
                    offlineBadgeStyle = obj.optString("offlineBadgeStyle", d.offlineBadgeStyle),
                    welcomeCustomText = obj.optString("welcomeCustomText", d.welcomeCustomText),
                    promoAutoDismissSec = obj.optInt("promoAutoDismissSec", d.promoAutoDismissSec).coerceIn(0, 60),
                    enableNotifications = obj.optBoolean("enableNotifications", d.enableNotifications),
                    popupAutoShow = obj.optBoolean("popupAutoShow", d.popupAutoShow),
                    enableSmartEnhance = obj.optBoolean("enableSmartEnhance", d.enableSmartEnhance),
                    smartEnhanceStrength = obj.optInt("smartEnhanceStrength", d.smartEnhanceStrength).coerceIn(0, 100),
                    enableRegistrationGate = obj.optBoolean("enableRegistrationGate", d.enableRegistrationGate),
                    registrationWelcomeNote = obj.optString("registrationWelcomeNote", d.registrationWelcomeNote)
                )
            }.getOrDefault(PluginConfig())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminNotification(
    @DocumentId val id: String = "",
    val type: String = "STANDARD", // STANDARD, BIG, POPUP
    val priority: String = "NORMAL", // NORMAL, HIGH, CRITICAL
    val title: String = "",
    val body: String = "",
    val imageUrl: String = "",
    val imageBase64: String = "",
    val actionLabel: String = "",
    val actionUrl: String = "",
    val targetAudience: String = "ALL", // ALL, GOOGLE, ACTIVE, APPROVED, SINGLE
    val targetUserId: String = "ALL",
    val targetUserName: String = "Tüm Kullanıcılar",
    val autoEnhanced: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object RegistrationStatus {
    const val NONE = "NONE"
    const val PENDING = "PENDING"
    const val REVIEWING = "REVIEWING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"

    fun label(status: String): String = when (status.uppercase()) {
        PENDING -> "Onay Bekliyor"
        REVIEWING -> "Kontrol Ediliyor"
        APPROVED -> "Onaylandı"
        REJECTED -> "Reddedildi"
        else -> "Form Doldurulmadı"
    }
}

fun formatPresenceLabel(lastActiveAtMs: Long, fallbackMs: Long = 0L): Pair<String, Boolean> {
    val ts = if (lastActiveAtMs > 0L) lastActiveAtMs else fallbackMs
    if (ts <= 0L) return "Bilinmiyor" to false
    val diffMs = (System.currentTimeMillis() - ts).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 2L -> "Şu an aktif" to true
        mins < 60L -> "$mins dk önce aktif" to (mins <= 15L)
        mins < 1440L -> "${mins / 60L} saat önce aktif" to false
        else -> "${mins / 1440L} gün önce aktif" to false
    }
}
