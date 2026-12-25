package com.example.data

import android.content.Context
import android.net.Uri
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.SonoraThemePresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ThemeStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("sonora_theme_store", Context.MODE_PRIVATE)
    private val photosDir = File(appContext.filesDir, "theme_photos")

    private val _selectedThemeId = MutableStateFlow(SonoraThemePresets.DEFAULT_ID)
    val selectedThemeId: StateFlow<String> = _selectedThemeId.asStateFlow()

    private val _customThemes = MutableStateFlow<List<SonoraThemeConfig>>(emptyList())
    val customThemes: StateFlow<List<SonoraThemeConfig>> = _customThemes.asStateFlow()

    @Volatile
    private var loaded = false

    suspend fun loadAsync() = withContext(Dispatchers.IO) {
        if (loaded) return@withContext
        photosDir.mkdirs()
        _selectedThemeId.value = prefs.getString(KEY_SELECTED_THEME, SonoraThemePresets.DEFAULT_ID)
            ?.takeIf { it.isNotBlank() } ?: SonoraThemePresets.DEFAULT_ID
        val raw = prefs.getString(KEY_CUSTOM_THEMES, "").orEmpty()
        _customThemes.value = SonoraThemeConfig.listFromJsonString(raw).map { theme ->
            val cleanPhoto = theme.photoPath?.takeIf { File(it).exists() }
            if (cleanPhoto != theme.photoPath) theme.copy(photoPath = cleanPhoto) else theme
        }
        loaded = true
    }

    suspend fun selectTheme(themeId: String) = withContext(Dispatchers.IO) {
        _selectedThemeId.value = themeId
        prefs.edit().putString(KEY_SELECTED_THEME, themeId).apply()
    }

    suspend fun saveCustomTheme(theme: SonoraThemeConfig, applyNow: Boolean = true): SonoraThemeConfig =
        withContext(Dispatchers.IO) {
            loadAsync()
            val normalized = theme.copy(
                id = theme.id.ifBlank { "custom_${UUID.randomUUID().toString().take(8)}" },
                name = theme.name.trim().take(40).ifBlank { "Özel Tema" },
                tagline = theme.tagline.trim().take(80).ifBlank { "Kullanıcı teması" },
                isBuiltIn = false
            )
            val updated = listOf(normalized) + _customThemes.value.filterNot { it.id == normalized.id }
            _customThemes.value = updated
            prefs.edit().putString(KEY_CUSTOM_THEMES, SonoraThemeConfig.listToJsonString(updated)).apply()
            if (applyNow) {
                _selectedThemeId.value = normalized.id
                prefs.edit().putString(KEY_SELECTED_THEME, normalized.id).apply()
            }
            normalized
        }

    suspend fun deleteCustomTheme(themeId: String) = withContext(Dispatchers.IO) {
        loadAsync()
        val removed = _customThemes.value.firstOrNull { it.id == themeId }
        removed?.photoPath?.let { path ->
            runCatching {
                val f = File(path)
                if (f.parentFile == photosDir && f.exists()) f.delete()
            }
        }
        val updated = _customThemes.value.filterNot { it.id == themeId }
        _customThemes.value = updated
        prefs.edit().putString(KEY_CUSTOM_THEMES, SonoraThemeConfig.listToJsonString(updated)).apply()
        if (_selectedThemeId.value == themeId) {
            _selectedThemeId.value = SonoraThemePresets.DEFAULT_ID
            prefs.edit().putString(KEY_SELECTED_THEME, SonoraThemePresets.DEFAULT_ID).apply()
        }
    }

    /**
     * Copies a photo picked via the zero-permission Android Photo Picker into
     * app-private internal storage so it persists permanently across restarts.
     */
    suspend fun importThemePhoto(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            photosDir.mkdirs()
            val target = File(photosDir, "bg_${UUID.randomUUID().toString().take(10)}.jpg")
            val maxBytes = 15L * 1024L * 1024L
            var copied = 0L
            val input = appContext.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Seçilen fotoğraf açılamadı."))
            input.use { stream ->
                FileOutputStream(target).use { out ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    while (stream.read(buf).also { read = it } != -1) {
                        copied += read
                        if (copied > maxBytes) {
                            target.delete()
                            return@withContext Result.failure(
                                IllegalStateException("Fotoğraf boyutu en fazla 15 MB olabilir.")
                            )
                        }
                        out.write(buf, 0, read)
                    }
                }
            }
            if (copied <= 0L) {
                target.delete()
                return@withContext Result.failure(IllegalStateException("Seçilen dosya boş."))
            }
            Result.success(target.absolutePath)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Fotoğraf içe aktarılamadı."))
        }
    }

    fun resolveActiveTheme(
        adminDefaultThemeId: String,
        forceAdminDefault: Boolean,
        adminCustomPresets: List<SonoraThemeConfig>
    ): SonoraThemeConfig {
        if (forceAdminDefault && adminDefaultThemeId.isNotBlank()) {
            return SonoraThemePresets.byId(adminDefaultThemeId, adminCustomPresets)
        }
        val pool = _customThemes.value + adminCustomPresets + SonoraThemePresets.ALL
        return pool.firstOrNull { it.id == _selectedThemeId.value }
            ?: SonoraThemePresets.byId(adminDefaultThemeId, adminCustomPresets)
    }

    private companion object {
        const val KEY_SELECTED_THEME = "selected_theme_id"
        const val KEY_CUSTOM_THEMES = "custom_themes_json"
    }
}
