package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.ui.screens.ThemePresetTile
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.SonoraThemePresets

fun LazyListScope.adminThemesItems(
    appSettings: AppSettings?,
    activeTheme: SonoraThemeConfig,
    adminPresets: List<SonoraThemeConfig>,
    selectedFilter: String = "Tümü",
    isBusy: Boolean,
    onSelectFilter: (String) -> Unit = {},
    onResetDefaultTheme: () -> Unit = {},
    onSetGlobalDefault: (SonoraThemeConfig) -> Unit,
    onPreviewLocally: (SonoraThemeConfig) -> Unit,
    onToggleForceDefault: (Boolean) -> Unit,
    onToggleAllowCustomThemes: (Boolean) -> Unit,
    onToggleAllowPhotoBackgrounds: (Boolean) -> Unit,
    onOpenNewAdminPreset: () -> Unit,
    onEditAdminPreset: (SonoraThemeConfig) -> Unit,
    onDeleteAdminPreset: (String) -> Unit,
    onOpenUserThemeStudio: () -> Unit
) {
    val defaultThemeId = appSettings?.defaultThemeId ?: SonoraThemePresets.DEFAULT_ID
    val forceDefault = appSettings?.forceDefaultTheme ?: false
    val allowCustom = appSettings?.allowCustomThemes ?: true
    val allowPhotos = appSettings?.allowPhotoBackgrounds ?: true
    val defaultTheme = SonoraThemePresets.byId(defaultThemeId, adminPresets)
    val themeFilters = listOf("Tümü", "Koyu", "Aydınlık")
    val filteredPresets = when (selectedFilter) {
        "Koyu" -> SonoraThemePresets.ALL.filter { it.isDark }
        "Aydınlık" -> SonoraThemePresets.ALL.filter { !it.isDark }
        else -> SonoraThemePresets.ALL
    }

    // Live Preview of Global Default Theme
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Küresel Varsayılan Tema", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = defaultTheme.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                ThemeLivePreviewCard(theme = defaultTheme, heightDp = 166)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenNewAdminPreset,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_new_preset_theme_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Özel Preset", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenUserThemeStudio,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_open_theme_studio_btn")
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tema Stüdyosu", maxLines = 1)
                    }
                }
                if (defaultThemeId != SonoraThemePresets.DEFAULT_ID || forceDefault) {
                    OutlinedButton(
                        onClick = onResetDefaultTheme,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_reset_default_theme_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Varsayılanı Sıfırla (Obsidyen Altın)", maxLines = 1)
                    }
                }
            }
        }
    }

    // Theme Governance Policies
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tema Politikaları & İzinler", style = MaterialTheme.typography.titleMedium)

                AdminThemePolicyRow(
                    icon = Icons.Rounded.Lock,
                    title = "Varsayılan Temayı Zorla",
                    subtitle = "Açıkken tüm dinleyiciler seçtiğiniz küresel temayı kullanır.",
                    checked = forceDefault,
                    onCheckedChange = onToggleForceDefault
                )
                AdminThemePolicyRow(
                    icon = Icons.Rounded.Palette,
                    title = "Kullanıcı Özel Temaları",
                    subtitle = "Dinleyicilerin kendi renk/şekil temalarını tasarlamasına izin ver.",
                    checked = allowCustom,
                    onCheckedChange = onToggleAllowCustomThemes
                )
                AdminThemePolicyRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = "Fotoğraflı Arkaplan İzni",
                    subtitle = "Galeriden arkaplan fotoğrafı ekleyip cam/blur efekti kullanma.",
                    checked = allowPhotos,
                    onCheckedChange = onToggleAllowPhotoBackgrounds
                )
            }
        }
    }

    // Admin Custom Studio Presets (persisted in Firestore for ALL users)
    if (adminPresets.isNotEmpty()) {
        item {
            Text(
                text = "Yönetici Özel Koleksiyonu (${adminPresets.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        items(adminPresets.size) { index ->
            val preset = adminPresets[index]
            val isDefault = preset.id == defaultThemeId
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    if (isDefault) 2.dp else 1.dp,
                    if (isDefault) preset.primaryColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (isDefault) "Küresel Varsayılan • ${preset.tagline}" else preset.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onSetGlobalDefault(preset) }) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Varsayılan yap",
                            tint = if (isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditAdminPreset(preset) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteAdminPreset(preset.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    // Curated Preset Themes Grid
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Hazır Stüdyo Temaları (${filteredPresets.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Bir temaya dokunarak anında önizleyin ve tüm kullanıcılar için varsayılan yapın.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(themeFilters, key = { it }) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }

    val rows = filteredPresets.chunked(2)
    items(rows.size) { rowIdx ->
        val pair = rows[rowIdx]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            pair.forEach { preset ->
                val isDefault = preset.id == defaultThemeId
                val isActive = preset.id == activeTheme.id
                ThemePresetTile(
                    theme = preset,
                    isSelected = isDefault,
                    enabled = !isBusy,
                    badgeText = when {
                        isDefault -> "Varsayılan"
                        isActive -> "Önizleniyor"
                        preset.isDark -> "Koyu Tema"
                        else -> "Aydınlık Tema"
                    },
                    onClick = {
                        onPreviewLocally(preset)
                        onSetGlobalDefault(preset)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdminThemePolicyRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
