package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeStore
import com.example.ui.AppNavigation
import com.example.ui.theme.SonoraTheme
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.SonoraThemePresets

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val themeStore = remember { ThemeStore(applicationContext) }
            LaunchedEffect(themeStore) {
                themeStore.loadAsync()
            }

            val selectedThemeId by themeStore.selectedThemeId.collectAsStateWithLifecycle()
            val customThemes by themeStore.customThemes.collectAsStateWithLifecycle()

            var adminDefaultThemeId by remember { mutableStateOf(SonoraThemePresets.DEFAULT_ID) }
            var forceAdminDefault by remember { mutableStateOf(false) }
            var adminPresets by remember { mutableStateOf<List<SonoraThemeConfig>>(emptyList()) }

            val activeTheme = remember(
                selectedThemeId,
                customThemes,
                adminDefaultThemeId,
                forceAdminDefault,
                adminPresets
            ) {
                if (forceAdminDefault && adminDefaultThemeId.isNotBlank()) {
                    SonoraThemePresets.byId(adminDefaultThemeId, adminPresets)
                } else {
                    val pool = customThemes + adminPresets + SonoraThemePresets.ALL
                    pool.firstOrNull { it.id == selectedThemeId }
                        ?: SonoraThemePresets.byId(adminDefaultThemeId, adminPresets)
                }
            }

            SonoraTheme(themeConfig = activeTheme) {
                AppNavigation(
                    themeStore = themeStore,
                    activeTheme = activeTheme,
                    onRemoteThemePolicyChanged = { defaultId, force, presets ->
                        adminDefaultThemeId = defaultId
                        forceAdminDefault = force
                        adminPresets = presets
                    }
                )
            }
        }
    }
}
