package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.components.ThemeBuilderSheet
import com.example.ui.components.ThemeLivePreviewCard
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.SonoraThemePresets
import java.io.File

@Composable
fun ThemeStudioScreen(
    activeTheme: SonoraThemeConfig,
    customThemes: List<SonoraThemeConfig>,
    adminPresets: List<SonoraThemeConfig>,
    allowCustomThemes: Boolean,
    allowPhotoBackgrounds: Boolean,
    forceDefaultTheme: Boolean,
    isAdmin: Boolean,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onSelectTheme: (SonoraThemeConfig) -> Unit,
    onSaveCustomTheme: (SonoraThemeConfig) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onImportPhoto: suspend (Uri) -> Result<String>,
    modifier: Modifier = Modifier
) {
    var showBuilder by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<SonoraThemeConfig?>(null) }
    var selectedFilter by remember { mutableStateOf("Tümü") }

    val canCustomize = isAdmin || (allowCustomThemes && !forceDefaultTheme)
    val canSwitch = isAdmin || !forceDefaultTheme
    val filters = listOf("Tümü", "Koyu", "Aydınlık", "Özel")

    val filteredAdminPresets = remember(adminPresets, selectedFilter) {
        when (selectedFilter) {
            "Koyu" -> adminPresets.filter { it.isDark }
            "Aydınlık" -> adminPresets.filter { !it.isDark }
            "Özel" -> emptyList()
            else -> adminPresets
        }
    }
    val filteredBuiltIn = remember(selectedFilter) {
        when (selectedFilter) {
            "Koyu" -> SonoraThemePresets.ALL.filter { it.isDark }
            "Aydınlık" -> SonoraThemePresets.ALL.filter { !it.isDark }
            "Özel" -> emptyList()
            else -> SonoraThemePresets.ALL
        }
    }
    val filteredCustom = remember(customThemes, selectedFilter) {
        when (selectedFilter) {
            "Koyu" -> customThemes.filter { it.isDark }
            "Aydınlık" -> customThemes.filter { !it.isDark }
            else -> customThemes
        }
    }

    if (showBuilder) {
        ThemeBuilderSheet(
            initialTheme = editingTheme,
            allowPhotoBackgrounds = allowPhotoBackgrounds || isAdmin,
            isAdminPresetMode = false,
            onImportPhoto = onImportPhoto,
            onDismiss = {
                showBuilder = false
                editingTheme = null
            },
            onSave = { saved ->
                onSaveCustomTheme(saved)
                showBuilder = false
                editingTheme = null
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("theme_studio_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("GÖRÜNÜM & TASARIM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Tema Stüdyosu", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        // Active Theme Live Preview
        item {
            ThemeLivePreviewCard(theme = activeTheme, heightDp = 192)
        }

        if (forceDefaultTheme && !isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Yönetici şu anda tüm kullanıcılar için varsayılan temayı sabitledi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        if (canCustomize) {
            item {
                Button(
                    onClick = {
                        editingTheme = null
                        showBuilder = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_custom_theme_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fotoğraflı & Özel Tema Oluştur")
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters, key = { it }) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("theme_filter_$filter")
                    )
                }
            }
        }

        // User's Custom Themes
        if (filteredCustom.isNotEmpty()) {
            item {
                Text("Senin Özel Temaların (${filteredCustom.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(filteredCustom.size) { index ->
                val theme = filteredCustom[index]
                CustomThemeRow(
                    theme = theme,
                    isActive = theme.id == activeTheme.id,
                    canSwitch = canSwitch,
                    onApply = { onSelectTheme(theme) },
                    onEdit = {
                        editingTheme = theme
                        showBuilder = true
                    },
                    onDelete = { onDeleteCustomTheme(theme.id) }
                )
            }
        } else if (selectedFilter == "Özel") {
            item {
                Text(
                    text = "Henüz özel teman yok. Yukarıdan oluşturabilir veya hazır temaların kopyala ikonuna dokunarak fotoğraflı hale getirebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Admin-published Studio Presets
        if (filteredAdminPresets.isNotEmpty()) {
            item {
                Text("Stüdyo Özel Koleksiyonu (${filteredAdminPresets.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            }
            val rows = filteredAdminPresets.chunked(2)
            items(rows.size) { rIdx ->
                val pair = rows[rIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { preset ->
                        ThemePresetTile(
                            theme = preset,
                            isSelected = preset.id == activeTheme.id,
                            enabled = canSwitch,
                            onClick = { onSelectTheme(preset) },
                            onFork = if (canCustomize) {
                                {
                                    editingTheme = preset.copy(isBuiltIn = true)
                                    showBuilder = true
                                }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Built-in Studio Preset Themes
        if (filteredBuiltIn.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Hazır Stüdyo Temaları (${filteredBuiltIn.size})", style = MaterialTheme.typography.titleMedium)
                }
            }

            val presetRows = filteredBuiltIn.chunked(2)
            items(presetRows.size) { rowIndex ->
                val pair = presetRows[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { preset ->
                        ThemePresetTile(
                            theme = preset,
                            isSelected = preset.id == activeTheme.id,
                            enabled = canSwitch,
                            onClick = { onSelectTheme(preset) },
                            onFork = if (canCustomize) {
                                {
                                    editingTheme = preset
                                    showBuilder = true
                                }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CustomThemeRow(
    theme: SonoraThemeConfig,
    isActive: Boolean,
    canSwitch: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val photoFile = remember(theme.photoPath) {
        theme.photoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (isActive) 2.dp else 1.dp,
            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canSwitch, onClick = onApply)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(theme.primaryColor, theme.secondaryColor)))
            ) {
                if (photoFile != null) {
                    AsyncImage(
                        model = remember(photoFile) {
                            ImageRequest.Builder(context).data(photoFile).size(160).crossfade(true).build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(theme.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (theme.hasPhoto) {
                        Icon(Icons.Rounded.Photo, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(12.dp))
                    }
                    Text(
                        text = if (isActive) "Aktif Tema" else theme.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun ThemePresetTile(
    theme: SonoraThemeConfig,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onFork: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = theme.surfaceColor,
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.dp,
            color = if (isSelected) theme.primaryColor else theme.outlineColor.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .testTag("theme_tile_${theme.id}")
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.backgroundColor)
                    .border(1.dp, theme.outlineColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    theme.primaryColor.copy(alpha = 0.55f),
                                    theme.secondaryColor.copy(alpha = 0.25f),
                                    theme.backgroundColor
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(theme.primaryColor))
                    Box(Modifier.size(12.dp).clip(CircleShape).background(theme.secondaryColor))
                    Box(Modifier.size(12.dp).clip(CircleShape).background(theme.tertiaryColor))
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Seçili",
                        tint = theme.primaryColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = badgeText ?: if (theme.isDark) "Koyu Tema" else "Aydınlık Tema",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondaryColor,
                        maxLines = 1
                    )
                }
                if (onFork != null) {
                    IconButton(
                        onClick = onFork,
                        modifier = Modifier.testTag("theme_fork_${theme.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Kopyala ve özelleştir",
                            tint = theme.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

