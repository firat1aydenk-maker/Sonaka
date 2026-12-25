package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class SonoraThemeConfig(
    val id: String,
    val name: String,
    val tagline: String = "",
    val isDark: Boolean = true,
    val isBuiltIn: Boolean = false,
    val isAdminPreset: Boolean = false,
    val primaryHex: Long = 0xFFF5A623,
    val secondaryHex: Long = 0xFF4FD1C5,
    val tertiaryHex: Long = 0xFFFF6B57,
    val backgroundHex: Long = 0xFF0A0B0F,
    val surfaceHex: Long = 0xFF12141C,
    val surfaceElevatedHex: Long = 0xFF212534,
    val textPrimaryHex: Long = 0xFFF7F8FC,
    val textSecondaryHex: Long = 0xFF9BA3B8,
    val outlineHex: Long = 0xFF262B3D,
    val photoPath: String? = null,
    val photoDimAlpha: Float = 0.62f,
    val photoBlurDp: Float = 0f,
    val cardAlpha: Float = 0.90f,
    val cornerRadiusDp: Float = 18f,
    val fontScale: Float = 1.0f,
    val accentGlow: Boolean = true
) {
    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val tertiaryColor: Color get() = Color(tertiaryHex)
    val backgroundColor: Color get() = Color(backgroundHex)
    val surfaceColor: Color get() = Color(surfaceHex)
    val surfaceElevatedColor: Color get() = Color(surfaceElevatedHex)
    val textPrimaryColor: Color get() = Color(textPrimaryHex)
    val textSecondaryColor: Color get() = Color(textSecondaryHex)
    val outlineColor: Color get() = Color(outlineHex)
    val hasPhoto: Boolean get() = !photoPath.isNullOrBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("tagline", tagline)
        put("isDark", isDark)
        put("isBuiltIn", isBuiltIn)
        put("isAdminPreset", isAdminPreset)
        put("primaryHex", primaryHex)
        put("secondaryHex", secondaryHex)
        put("tertiaryHex", tertiaryHex)
        put("backgroundHex", backgroundHex)
        put("surfaceHex", surfaceHex)
        put("surfaceElevatedHex", surfaceElevatedHex)
        put("textPrimaryHex", textPrimaryHex)
        put("textSecondaryHex", textSecondaryHex)
        put("outlineHex", outlineHex)
        put("photoPath", photoPath.orEmpty())
        put("photoDimAlpha", photoDimAlpha.toDouble())
        put("photoBlurDp", photoBlurDp.toDouble())
        put("cardAlpha", cardAlpha.toDouble())
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("fontScale", fontScale.toDouble())
        put("accentGlow", accentGlow)
    }

    companion object {
        fun fromJson(obj: JSONObject): SonoraThemeConfig = SonoraThemeConfig(
            id = obj.optString("id", "custom_${System.currentTimeMillis()}"),
            name = obj.optString("name", "Özel Tema").take(40),
            tagline = obj.optString("tagline", "Kişisel tema").take(80),
            isDark = obj.optBoolean("isDark", true),
            isBuiltIn = obj.optBoolean("isBuiltIn", false),
            isAdminPreset = obj.optBoolean("isAdminPreset", false),
            primaryHex = obj.optLong("primaryHex", 0xFFF5A623),
            secondaryHex = obj.optLong("secondaryHex", 0xFF4FD1C5),
            tertiaryHex = obj.optLong("tertiaryHex", 0xFFFF6B57),
            backgroundHex = obj.optLong("backgroundHex", 0xFF0A0B0F),
            surfaceHex = obj.optLong("surfaceHex", 0xFF12141C),
            surfaceElevatedHex = obj.optLong("surfaceElevatedHex", 0xFF212534),
            textPrimaryHex = obj.optLong("textPrimaryHex", 0xFFF7F8FC),
            textSecondaryHex = obj.optLong("textSecondaryHex", 0xFF9BA3B8),
            outlineHex = obj.optLong("outlineHex", 0xFF262B3D),
            photoPath = obj.optString("photoPath", "").takeIf { it.isNotBlank() },
            photoDimAlpha = obj.optDouble("photoDimAlpha", 0.62).toFloat().coerceIn(0.15f, 0.92f),
            photoBlurDp = obj.optDouble("photoBlurDp", 0.0).toFloat().coerceIn(0f, 24f),
            cardAlpha = obj.optDouble("cardAlpha", 0.90).toFloat().coerceIn(0.45f, 1.0f),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", 18.0).toFloat().coerceIn(6f, 28f),
            fontScale = obj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.88f, 1.15f),
            accentGlow = obj.optBoolean("accentGlow", true)
        )

        fun listToJsonString(list: List<SonoraThemeConfig>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String): List<SonoraThemeConfig> {
            if (raw.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(fromJson(obj))
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

data class AccentSwatch(val name: String, val hex: Long)

val ACCENT_COLOR_SWATCHES = listOf(
    AccentSwatch("Kehribar", 0xFFF5A623),
    AccentSwatch("Altın", 0xFFEAB308),
    AccentSwatch("Mercan", 0xFFFF6B57),
    AccentSwatch("Kızıl", 0xFFE11D48),
    AccentSwatch("Gül", 0xFFF472B6),
    AccentSwatch("Lavanta", 0xFFA78BFA),
    AccentSwatch("Mor", 0xFF8B5CF6),
    AccentSwatch("İndigo", 0xFF6366F1),
    AccentSwatch("Kobalt", 0xFF3B82F6),
    AccentSwatch("Camgöbeği", 0xFF22D3EE),
    AccentSwatch("Turkuaz", 0xFF4FD1C5),
    AccentSwatch("Zümrüt", 0xFF10B981),
    AccentSwatch("Nane", 0xFF34D399),
    AccentSwatch("Limon", 0xFFA3E635),
    AccentSwatch("Bakır", 0xFFD97706),
    AccentSwatch("Titanyum", 0xFFE2E8F0)
)

data class BackgroundSwatch(
    val name: String,
    val isDark: Boolean,
    val bgHex: Long,
    val surfaceHex: Long,
    val elevatedHex: Long,
    val textPrimaryHex: Long,
    val textSecondaryHex: Long,
    val outlineHex: Long
)

val BACKGROUND_SWATCHES = listOf(
    BackgroundSwatch("Obsidyen", true, 0xFF0A0B0F, 0xFF12141C, 0xFF212534, 0xFFF7F8FC, 0xFF9BA3B8, 0xFF262B3D),
    BackgroundSwatch("Saf OLED", true, 0xFF000000, 0xFF0D0D10, 0xFF1A1A22, 0xFFFFFFFF, 0xFFA1A1AA, 0xFF27272A),
    BackgroundSwatch("Gece Mavisi", true, 0xFF070D1A, 0xFF0E1729, 0xFF1A2842, 0xFFF1F5F9, 0xFF94A3B8, 0xFF243554),
    BackgroundSwatch("Orman", true, 0xFF07130E, 0xFF0F2019, 0xFF193328, 0xFFF0FDF4, 0xFF86EFAC, 0xFF214234),
    BackgroundSwatch("Bordo Gece", true, 0xFF14070B, 0xFF210E14, 0xFF341821, 0xFFFFF1F2, 0xFFFDA4AF, 0xFF47202D),
    BackgroundSwatch("Dumanlı Mor", true, 0xFF0F0A17, 0xFF1A1226, 0xFF2B1F3D, 0xFFFAF5FF, 0xFFC4B5FD, 0xFF3A2A52),
    BackgroundSwatch("Espresso", true, 0xFF120C08, 0xFF1D140E, 0xFF2E2017, 0xFFFEF3C7, 0xFFD6B99A, 0xFF402C20),
    BackgroundSwatch("Buzul Açık", false, 0xFFF4F6FB, 0xFFFFFFFF, 0xFFE8EDF5, 0xFF0F172A, 0xFF475569, 0xFFCBD5E1),
    BackgroundSwatch("Krem Stüdyo", false, 0xFFFAF6F0, 0xFFFFFFFF, 0xFFF0E8DC, 0xFF1F1610, 0xFF6B5849, 0xFFDCD0BE)
)

object SonoraThemePresets {
    val DEFAULT_ID = "obsidyen_altin"

    val ALL: List<SonoraThemeConfig> = listOf(
        SonoraThemeConfig(
            id = "obsidyen_altin",
            name = "Obsidyen Altın",
            tagline = "Karanlık stüdyo ve sıcak kehribar",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFF5A623,
            secondaryHex = 0xFF4FD1C5,
            tertiaryHex = 0xFFFF6B57,
            backgroundHex = 0xFF0A0B0F,
            surfaceHex = 0xFF12141C,
            surfaceElevatedHex = 0xFF212534,
            textPrimaryHex = 0xFFF7F8FC,
            textSecondaryHex = 0xFF9BA3B8,
            outlineHex = 0xFF262B3D,
            cornerRadiusDp = 18f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "gece_okyanusu",
            name = "Gece Okyanusu",
            tagline = "Derin lacivert ve elektrik turkuaz",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFF22D3EE,
            secondaryHex = 0xFF818CF8,
            tertiaryHex = 0xFF38BDF8,
            backgroundHex = 0xFF060C18,
            surfaceHex = 0xFF0D172B,
            surfaceElevatedHex = 0xFF172744,
            textPrimaryHex = 0xFFF0F9FF,
            textSecondaryHex = 0xFF94A3B8,
            outlineHex = 0xFF1E3254,
            cornerRadiusDp = 20f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "zumrut_studyo",
            name = "Zümrüt Stüdyo",
            tagline = "Mat arduvaz ve canlı zümrüt",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFF10B981,
            secondaryHex = 0xFFA3E635,
            tertiaryHex = 0xFF34D399,
            backgroundHex = 0xFF06110D,
            surfaceHex = 0xFF0E1F18,
            surfaceElevatedHex = 0xFF183328,
            textPrimaryHex = 0xFFECFDF5,
            textSecondaryHex = 0xFF8FBFA9,
            outlineHex = 0xFF1E4032,
            cornerRadiusDp = 16f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "kizil_kadife",
            name = "Kızıl Kadife",
            tagline = "Sahne ışıkları ve derin bordo",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFF43F5E,
            secondaryHex = 0xFFFBBF24,
            tertiaryHex = 0xFFFB7185,
            backgroundHex = 0xFF12070B,
            surfaceHex = 0xFF1F0D13,
            surfaceElevatedHex = 0xFF331520,
            textPrimaryHex = 0xFFFFF1F2,
            textSecondaryHex = 0xFFCFA3AF,
            outlineHex = 0xFF471F2D,
            cornerRadiusDp = 22f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "kuzey_isiklari",
            name = "Kuzey Işıkları",
            tagline = "Arktik gece ve aurora parıltısı",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFF34D399,
            secondaryHex = 0xFFA78BFA,
            tertiaryHex = 0xFF38BDF8,
            backgroundHex = 0xFF070C14,
            surfaceHex = 0xFF101926,
            surfaceElevatedHex = 0xFF1B2A3E,
            textPrimaryHex = 0xFFF1F5F9,
            textSecondaryHex = 0xFF94ADC2,
            outlineHex = 0xFF233852,
            cornerRadiusDp = 24f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "lavanta_dumani",
            name = "Lavanta Dumanı",
            tagline = "Yumuşak mor ve şeftali tonları",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFA78BFA,
            secondaryHex = 0xFFFDA4AF,
            tertiaryHex = 0xFFF9A8D4,
            backgroundHex = 0xFF0E0916,
            surfaceHex = 0xFF181024,
            surfaceElevatedHex = 0xFF271B3A,
            textPrimaryHex = 0xFFFAF5FF,
            textSecondaryHex = 0xFFB8A6D9,
            outlineHex = 0xFF382752,
            cornerRadiusDp = 22f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "bakir_analog",
            name = "Bakır Analog",
            tagline = "Plak sıcaklığı ve espresso",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFD97706,
            secondaryHex = 0xFF84CC16,
            tertiaryHex = 0xFFEA580C,
            backgroundHex = 0xFF110B07,
            surfaceHex = 0xFF1C130C,
            surfaceElevatedHex = 0xFF2E1F14,
            textPrimaryHex = 0xFFFEF3C7,
            textSecondaryHex = 0xFFC4A78B,
            outlineHex = 0xFF422D1E,
            cornerRadiusDp = 14f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "buzul_minimal",
            name = "Buzul Minimal",
            tagline = "Ferah gündüz modu ve kobalt",
            isDark = false,
            isBuiltIn = true,
            primaryHex = 0xFF2563EB,
            secondaryHex = 0xFF0D9488,
            tertiaryHex = 0xFFEA580C,
            backgroundHex = 0xFFF3F6FC,
            surfaceHex = 0xFFFFFFFF,
            surfaceElevatedHex = 0xFFE6ECF7,
            textPrimaryHex = 0xFF0F172A,
            textSecondaryHex = 0xFF475569,
            outlineHex = 0xFFCBD5E1,
            cornerRadiusDp = 18f,
            accentGlow = false
        ),
        SonoraThemeConfig(
            id = "gul_kuvarsi",
            name = "Gül Kuvarsı",
            tagline = "Zarif pembe altın ve gül ağacı",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFF472B6,
            secondaryHex = 0xFFFCD34D,
            tertiaryHex = 0xFFE879F9,
            backgroundHex = 0xFF120911,
            surfaceHex = 0xFF1E101C,
            surfaceElevatedHex = 0xFF311B2E,
            textPrimaryHex = 0xFFFDF2F8,
            textSecondaryHex = 0xFFCFA5BC,
            outlineHex = 0xFF442640,
            cornerRadiusDp = 24f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "solar_amber",
            name = "Solar Amber",
            tagline = "Gün batımı turuncusu ve kömür",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFFB923C,
            secondaryHex = 0xFFFACC15,
            tertiaryHex = 0xFFF87171,
            backgroundHex = 0xFF110D0A,
            surfaceHex = 0xFF1C1611,
            surfaceElevatedHex = 0xFF2D231B,
            textPrimaryHex = 0xFFFFF7ED,
            textSecondaryHex = 0xFFC7B29E,
            outlineHex = 0xFF403126,
            cornerRadiusDp = 18f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "orman_akustik",
            name = "Orman Akustik",
            tagline = "Doğal çam gölgesi ve yosun yeşili",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFF84CC16,
            secondaryHex = 0xFFEAB308,
            tertiaryHex = 0xFF2DD4BF,
            backgroundHex = 0xFF0A0F0A,
            surfaceHex = 0xFF131B12,
            surfaceElevatedHex = 0xFF202D1E,
            textPrimaryHex = 0xFFF7FEE7,
            textSecondaryHex = 0xFFA3B899,
            outlineHex = 0xFF2D3F2A,
            cornerRadiusDp = 16f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "karbon_mono",
            name = "Karbon Mono",
            tagline = "Saf OLED siyah ve titanyum beyaz",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFE2E8F0,
            secondaryHex = 0xFF94A3B8,
            tertiaryHex = 0xFF38BDF8,
            backgroundHex = 0xFF000000,
            surfaceHex = 0xFF0E0E11,
            surfaceElevatedHex = 0xFF1C1C22,
            textPrimaryHex = 0xFFFFFFFF,
            textSecondaryHex = 0xFFA1A1AA,
            outlineHex = 0xFF27272E,
            cornerRadiusDp = 12f,
            accentGlow = false
        ),
        SonoraThemeConfig(
            id = "gece_neon",
            name = "Gece Neon",
            tagline = "Siber gece, fuşya ve elektrik mavi",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFF00E5FF,
            secondaryHex = 0xFFFF2E97,
            tertiaryHex = 0xFF7C4DFF,
            backgroundHex = 0xFF05060F,
            surfaceHex = 0xFF0C1024,
            surfaceElevatedHex = 0xFF151C3D,
            textPrimaryHex = 0xFFF2F6FF,
            textSecondaryHex = 0xFF95A3CC,
            outlineHex = 0xFF243063,
            cornerRadiusDp = 20f,
            accentGlow = true
        ),
        SonoraThemeConfig(
            id = "safir_kristal",
            name = "Safir Kristal",
            tagline = "Berrak gündüz yüzeyi ve derin safir",
            isDark = false,
            isBuiltIn = true,
            primaryHex = 0xFF1D4ED8,
            secondaryHex = 0xFF0891B2,
            tertiaryHex = 0xFF7C3AED,
            backgroundHex = 0xFFEFF4FC,
            surfaceHex = 0xFFFFFFFF,
            surfaceElevatedHex = 0xFFE1E9F8,
            textPrimaryHex = 0xFF0F172A,
            textSecondaryHex = 0xFF475569,
            outlineHex = 0xFFBFDBFE,
            cornerRadiusDp = 20f,
            accentGlow = false
        ),
        SonoraThemeConfig(
            id = "mocha_kadife",
            name = "Mocha Kadife",
            tagline = "Kavrulmuş kahve ve şampanya altını",
            isDark = true,
            isBuiltIn = true,
            primaryHex = 0xFFE0B07B,
            secondaryHex = 0xFF9AD1B8,
            tertiaryHex = 0xFFD4886A,
            backgroundHex = 0xFF140F0C,
            surfaceHex = 0xFF1F1713,
            surfaceElevatedHex = 0xFF2E221C,
            textPrimaryHex = 0xFFFAF3EB,
            textSecondaryHex = 0xFFC2AE9C,
            outlineHex = 0xFF423229,
            cornerRadiusDp = 16f,
            accentGlow = true
        )
    )

    fun byId(id: String, extraPresets: List<SonoraThemeConfig> = emptyList()): SonoraThemeConfig =
        (ALL + extraPresets).firstOrNull { it.id == id } ?: ALL.first()
}

fun formatHexRgb(argb: Long): String = "#%06X".format(argb and 0xFFFFFFL)

private fun relativeLuminance(argb: Long): Double {
    fun channel(shift: Int): Double {
        val c = ((argb shr shift) and 0xFFL).toDouble() / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

fun contrastRatio(bgHex: Long, textHex: Long): Double {
    val l1 = relativeLuminance(bgHex)
    val l2 = relativeLuminance(textHex)
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

fun computeContrastLabel(bgHex: Long, textHex: Long): String {
    val ratio = contrastRatio(bgHex, textHex)
    val tier = when {
        ratio >= 7.0 -> "Yüksek Kontrast"
        ratio >= 4.5 -> "İyi Kontrast"
        else -> "Düşük Kontrast"
    }
    return "$tier • ${"%.1f".format(ratio)}:1"
}

