package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.PluginConfig

data class AdminPluginDef(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val icon: ImageVector,
    val isEnabled: (AppSettings, PluginConfig) -> Boolean,
    val setEnabled: (AppSettings, PluginConfig, Boolean) -> Pair<AppSettings, PluginConfig>,
    val summary: (PluginConfig) -> String
)

val ADMIN_PLUGINS = listOf(
    AdminPluginDef(
        id = "sleep_timer",
        title = "Uyku Zamanlayıcısı",
        description = "Oynatıcıda belirtilen dakika sonunda müziği otomatik durdurur.",
        category = "Oynatıcı",
        icon = Icons.Rounded.Bedtime,
        isEnabled = { s, _ -> s.enableSleepTimer },
        setEnabled = { s, c, v -> s.copy(enableSleepTimer = v) to c },
        summary = { "Varsayılan: ${it.sleepDefaultMinutes} dk • Seçenekler: ${it.sleepOptionsCsv}" }
    ),
    AdminPluginDef(
        id = "playback_speed",
        title = "Oynatma Hızı Kontrolü",
        description = "Oynatıcıda gerçek zamanlı ses hızı ayarı sunar.",
        category = "Oynatıcı",
        icon = Icons.Rounded.Speed,
        isEnabled = { s, _ -> s.enablePlaybackSpeed },
        setEnabled = { s, c, v -> s.copy(enablePlaybackSpeed = v) to c },
        summary = { "Varsayılan: ${it.speedDefault}x • Maks: ${it.speedMax}x" }
    ),
    AdminPluginDef(
        id = "equalizer",
        title = "Ekolayzer & Ses Modları",
        description = "Bas, Vokal, Gece ve Canlı mod kazançlarını yönetir.",
        category = "Oynatıcı",
        icon = Icons.Rounded.Equalizer,
        isEnabled = { s, _ -> s.enableEqualizer },
        setEnabled = { s, c, v -> s.copy(enableEqualizer = v) to c },
        summary = { "Mod: ${it.eqDefaultPreset} • Bas: +${it.eqBassBoostMb} mB • Canlı: +${it.eqLoudGainMb} mB" }
    ),
    AdminPluginDef(
        id = "visualizer",
        title = "Canlı Eşitleyici Animasyonu",
        description = "Çalan parçalarda hareketli ritim çubukları çizer.",
        category = "Oynatıcı",
        icon = Icons.Rounded.GraphicEq,
        isEnabled = { s, _ -> s.enableVisualizer },
        setEnabled = { s, c, v -> s.copy(enableVisualizer = v) to c },
        summary = { "Çubuk: ${it.visualizerBarCount} • Hassasiyet: ${it.visualizerSensitivity}x" }
    ),
    AdminPluginDef(
        id = "autoplay",
        title = "Otomatik Sıra (Autoplay)",
        description = "Parça bittiğinde kuyruktaki sonraki parçaya otomatik geçer.",
        category = "Oynatıcı",
        icon = Icons.Rounded.PlaylistPlay,
        isEnabled = { s, _ -> s.enableAutoplay },
        setEnabled = { s, c, v -> s.copy(enableAutoplay = v) to c },
        summary = { if (it.autoplayLoopDefault) "Liste döngüsü açık" else "Tek seferlik sıra" }
    ),
    AdminPluginDef(
        id = "background_playback",
        title = "Arka Plan Çalma Servisi",
        description = "Ekran kapandığında ve uygulamadan çıkınca müzik çalmaya devam eder.",
        category = "Oynatıcı",
        icon = Icons.Rounded.Headphones,
        isEnabled = { _, c -> c.enableBackgroundPlayback },
        setEnabled = { s, c, v -> s to c.copy(enableBackgroundPlayback = v) },
        summary = { if (it.bgStopOnTaskRemoved) "Kapatınca durdur" else "Arka planda kesintisiz" }
    ),
    AdminPluginDef(
        id = "lyrics",
        title = "Şarkı Sözleri Paneli",
        description = "Oynatıcıda sözlerin görünümünü ve yazı boyutunu ayarlar.",
        category = "Oynatıcı",
        icon = Icons.Rounded.Lyrics,
        isEnabled = { _, c -> c.enableLyrics },
        setEnabled = { s, c, v -> s to c.copy(enableLyrics = v) },
        summary = { "Yazı boyutu: ${it.lyricsFontSizeSp}sp • ${if (it.lyricsCentered) "Ortalı" else "Sola yaslı"}" }
    ),
    AdminPluginDef(
        id = "custom_themes",
        title = "Kullanıcı Tema Stüdyosu",
        description = "Dinleyicilerin kendi özel temalarını kaydetmesini sağlar.",
        category = "Tema",
        icon = Icons.Rounded.Palette,
        isEnabled = { s, _ -> s.allowCustomThemes },
        setEnabled = { s, c, v -> s.copy(allowCustomThemes = v) to c },
        summary = { "Kişi başı maks: ${it.maxUserThemes} özel tema" }
    ),
    AdminPluginDef(
        id = "photo_bg",
        title = "Fotoğraflı Arkaplan Eklentisi",
        description = "Galeriden arkaplan fotoğrafı ve karartma sınırını yönetir.",
        category = "Tema",
        icon = Icons.Rounded.PhotoLibrary,
        isEnabled = { s, _ -> s.allowPhotoBackgrounds },
        setEnabled = { s, c, v -> s.copy(allowPhotoBackgrounds = v) to c },
        summary = { "Maks karartma: %${it.photoMaxDimPercent}" }
    ),
    AdminPluginDef(
        id = "search_filters",
        title = "Gelişmiş Arama Modülü",
        description = "Arama çubuğu metni ve tür filtrelerini yönetir.",
        category = "Katalog",
        icon = Icons.Rounded.FilterAlt,
        isEnabled = { s, _ -> s.enableSearchFilters },
        setEnabled = { s, c, v -> s.copy(enableSearchFilters = v) to c },
        summary = { "İpucu: \"${it.searchPlaceholder}\"" }
    ),
    AdminPluginDef(
        id = "offline_badges",
        title = "Çevrimdışı Boyut Rozetleri",
        description = "İndirilen dosyalarda gösterilecek rozet stilini belirler.",
        category = "Katalog",
        icon = Icons.Rounded.DownloadDone,
        isEnabled = { s, _ -> s.enableOfflineBadges },
        setEnabled = { s, c, v -> s.copy(enableOfflineBadges = v) to c },
        summary = { "Stil: ${it.offlineBadgeStyle}" }
    ),
    AdminPluginDef(
        id = "welcome_banner",
        title = "Karşılama Mesajı Şeridi",
        description = "Keşfet ekranı üstündeki yönetici karşılama notunu düzenler.",
        category = "Keşfet",
        icon = Icons.Rounded.WavingHand,
        isEnabled = { s, _ -> s.enableWelcomeBanner },
        setEnabled = { s, c, v -> s.copy(enableWelcomeBanner = v) to c },
        summary = { it.welcomeCustomText }
    ),
    AdminPluginDef(
        id = "promo_banner",
        title = "Duyuru & Kampanya Motoru",
        description = "Stüdyo duyurularının otomatik kapanma süresini yönetir.",
        category = "Keşfet",
        icon = Icons.Rounded.Campaign,
        isEnabled = { s, _ -> s.enablePromoBanner },
        setEnabled = { s, c, v -> s.copy(enablePromoBanner = v) to c },
        summary = { if (it.promoAutoDismissSec <= 0) "Manuel kapatılır" else "${it.promoAutoDismissSec} sn sonra kapanır" }
    ),
    AdminPluginDef(
        id = "notifications",
        title = "Bildirim & Popup Motoru",
        description = "Büyük bildirimler ve uygulama içi popup akışını kontrol eder.",
        category = "Bildirim",
        icon = Icons.Rounded.NotificationsActive,
        isEnabled = { _, c -> c.enableNotifications },
        setEnabled = { s, c, v -> s to c.copy(enableNotifications = v) },
        summary = { if (it.popupAutoShow) "Otomatik popup açık" else "Sadece gelen kutusu" }
    ),
    AdminPluginDef(
        id = "smart_enhance",
        title = "Otomatik Resim İyileştirme",
        description = "Popup görselleri açıldığında otomatik ışık/kontrast iyileştirmesi yapar.",
        category = "Bildirim",
        icon = Icons.Rounded.AutoAwesome,
        isEnabled = { _, c -> c.enableSmartEnhance },
        setEnabled = { s, c, v -> s to c.copy(enableSmartEnhance = v) },
        summary = { "Varsayılan güç: %${it.smartEnhanceStrength}" }
    )
)

private val PLUGIN_CATEGORIES = listOf("Tümü", "Oynatıcı", "Tema", "Katalog", "Keşfet", "Bildirim")

fun countActivePlugins(settings: AppSettings?): Int {
    val s = settings ?: AppSettings()
    val c = PluginConfig.fromJsonString(s.pluginConfigJson)
    return ADMIN_PLUGINS.count { it.isEnabled(s, c) }
}

fun LazyListScope.adminPluginsItems(
    appSettings: AppSettings?,
    selectedCategory: String,
    searchQuery: String = "",
    isBusy: Boolean,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit = {},
    onUpdateSettings: (AppSettings, String) -> Unit,
    onEditPlugin: (AdminPluginDef) -> Unit
) {
    val current = appSettings ?: AppSettings()
    val config = PluginConfig.fromJsonString(current.pluginConfigJson)
    val activeCount = ADMIN_PLUGINS.count { it.isEnabled(current, config) }
    val q = searchQuery.trim().lowercase()
    val filtered = ADMIN_PLUGINS.filter { p ->
        val catOk = selectedCategory == "Tümü" || p.category == selectedCategory
        val qOk = q.isEmpty() ||
            p.title.lowercase().contains(q) ||
            p.description.lowercase().contains(q) ||
            p.category.lowercase().contains(q)
        catOk && qOk
    }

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text("Profesyonel Eklenti Merkezi", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$activeCount / ${ADMIN_PLUGINS.size} eklenti aktif • Her eklenti düzenlenebilir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            var s = current
                            var c = config
                            ADMIN_PLUGINS.forEach {
                                val (ns, nc) = it.setEnabled(s, c, true)
                                s = ns
                                c = nc
                            }
                            onUpdateSettings(s.copy(pluginConfigJson = c.toJsonString()), "Tüm eklentiler açıldı")
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text("Tümünü Aç", maxLines = 1) }
                    OutlinedButton(
                        onClick = {
                            var s = current
                            var c = config
                            ADMIN_PLUGINS.forEach {
                                val (ns, nc) = it.setEnabled(s, c, false)
                                s = ns
                                c = nc
                            }
                            onUpdateSettings(s.copy(pluginConfigJson = c.toJsonString()), "Tüm eklentiler kapatıldı")
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Tümünü Kapat", maxLines = 1) }
                }
            }
        }
    }

    item {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            placeholder = { Text("Eklenti veya özellik ara...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_plugins_search")
        )
    }

    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PLUGIN_CATEGORIES, key = { it }) { cat ->
                FilterChip(
                    selected = cat == selectedCategory,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat) },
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

    items(filtered.size) { index ->
        val plugin = filtered[index]
        val enabled = plugin.isEnabled(current, config)
        PluginCard(
            plugin = plugin,
            summaryText = plugin.summary(config),
            enabled = enabled,
            isBusy = isBusy,
            onToggle = { nextVal ->
                val (ns, nc) = plugin.setEnabled(current, config, nextVal)
                onUpdateSettings(
                    ns.copy(pluginConfigJson = nc.toJsonString()),
                    "Eklenti ${if (nextVal) "açıldı" else "kapatıldı"}: ${plugin.title}"
                )
            },
            onEdit = { onEditPlugin(plugin) }
        )
    }
}

@Composable
private fun PluginCard(
    plugin: AdminPluginDef,
    summaryText: String,
    enabled: Boolean,
    isBusy: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plugin_card_${plugin.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = plugin.icon,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(plugin.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = plugin.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    enabled = !isBusy,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("plugin_edit_${plugin.id}")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Düzenle")
                }
            }
        }
    }
}

@Composable
fun PluginConfigEditorDialog(
    plugin: AdminPluginDef,
    currentConfig: PluginConfig,
    onDismiss: () -> Unit,
    onSave: (PluginConfig) -> Unit
) {
    var draft by remember(plugin.id, currentConfig) { mutableStateOf(currentConfig) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(plugin.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("${plugin.title} Ayarları")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (plugin.id) {
                    "sleep_timer" -> {
                        var mins by remember { mutableFloatStateOf(draft.sleepDefaultMinutes.toFloat()) }
                        Text("Varsayılan Uyku Süresi: ${mins.toInt()} dk", style = MaterialTheme.typography.labelLarge)
                        Slider(value = mins, onValueChange = { mins = it; draft = draft.copy(sleepDefaultMinutes = it.toInt()) }, valueRange = 5f..120f)
                        OutlinedTextField(
                            value = draft.sleepOptionsCsv,
                            onValueChange = { draft = draft.copy(sleepOptionsCsv = it.take(60)) },
                            label = { Text("Dakika Seçenekleri (virgülle)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "playback_speed" -> {
                        var defSp by remember { mutableFloatStateOf(draft.speedDefault) }
                        var maxSp by remember { mutableFloatStateOf(draft.speedMax) }
                        Text("Varsayılan Hız: ${"%.2f".format(defSp)}x")
                        Slider(value = defSp, onValueChange = { defSp = it; draft = draft.copy(speedDefault = it) }, valueRange = 0.75f..2.0f)
                        Text("Maksimum Hız Sınırı: ${"%.2f".format(maxSp)}x")
                        Slider(value = maxSp, onValueChange = { maxSp = it; draft = draft.copy(speedMax = it) }, valueRange = 1.25f..2.5f)
                    }
                    "equalizer" -> {
                        var bass by remember { mutableFloatStateOf(draft.eqBassBoostMb.toFloat()) }
                        var loud by remember { mutableFloatStateOf(draft.eqLoudGainMb.toFloat()) }
                        Text("Bas Güçlendirme: +${bass.toInt()} mB")
                        Slider(value = bass, onValueChange = { bass = it; draft = draft.copy(eqBassBoostMb = it.toInt()) }, valueRange = 0f..1200f)
                        Text("Canlı Mod Kazancı: +${loud.toInt()} mB")
                        Slider(value = loud, onValueChange = { loud = it; draft = draft.copy(eqLoudGainMb = it.toInt()) }, valueRange = 0f..1200f)
                    }
                    "visualizer" -> {
                        var bars by remember { mutableFloatStateOf(draft.visualizerBarCount.toFloat()) }
                        var sens by remember { mutableFloatStateOf(draft.visualizerSensitivity) }
                        Text("Çubuk Sayısı: ${bars.toInt()}")
                        Slider(value = bars, onValueChange = { bars = it; draft = draft.copy(visualizerBarCount = it.toInt()) }, valueRange = 6f..36f)
                        Text("Hassasiyet: ${"%.1f".format(sens)}x")
                        Slider(value = sens, onValueChange = { sens = it; draft = draft.copy(visualizerSensitivity = it) }, valueRange = 0.5f..2.0f)
                    }
                    "autoplay" -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Varsayılan Liste Döngüsü")
                            Switch(checked = draft.autoplayLoopDefault, onCheckedChange = { draft = draft.copy(autoplayLoopDefault = it) })
                        }
                    }
                    "background_playback" -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Uygulama Kapanınca Durdur")
                            Switch(checked = draft.bgStopOnTaskRemoved, onCheckedChange = { draft = draft.copy(bgStopOnTaskRemoved = it) })
                        }
                    }
                    "lyrics" -> {
                        var size by remember { mutableFloatStateOf(draft.lyricsFontSizeSp.toFloat()) }
                        Text("Yazı Boyutu: ${size.toInt()} sp")
                        Slider(value = size, onValueChange = { size = it; draft = draft.copy(lyricsFontSizeSp = it.toInt()) }, valueRange = 13f..24f)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Metni Ortala")
                            Switch(checked = draft.lyricsCentered, onCheckedChange = { draft = draft.copy(lyricsCentered = it) })
                        }
                    }
                    "custom_themes" -> {
                        var maxT by remember { mutableFloatStateOf(draft.maxUserThemes.toFloat()) }
                        Text("Kullanıcı Başı Maks. Tema: ${maxT.toInt()}")
                        Slider(value = maxT, onValueChange = { maxT = it; draft = draft.copy(maxUserThemes = it.toInt()) }, valueRange = 1f..30f)
                    }
                    "photo_bg" -> {
                        var dim by remember { mutableFloatStateOf(draft.photoMaxDimPercent.toFloat()) }
                        Text("Maks. Karartma Sınırı: %${dim.toInt()}")
                        Slider(value = dim, onValueChange = { dim = it; draft = draft.copy(photoMaxDimPercent = it.toInt()) }, valueRange = 30f..95f)
                    }
                    "search_filters" -> {
                        OutlinedTextField(
                            value = draft.searchPlaceholder,
                            onValueChange = { draft = draft.copy(searchPlaceholder = it.take(80)) },
                            label = { Text("Arama Çubuğu Metni") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "offline_badges" -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("BOYUT", "TARIH", "SADE")) { style ->
                                FilterChip(
                                    selected = draft.offlineBadgeStyle == style,
                                    onClick = { draft = draft.copy(offlineBadgeStyle = style) },
                                    label = { Text(style) }
                                )
                            }
                        }
                    }
                    "welcome_banner" -> {
                        OutlinedTextField(
                            value = draft.welcomeCustomText,
                            onValueChange = { draft = draft.copy(welcomeCustomText = it.take(180)) },
                            label = { Text("Karşılama Metni") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "promo_banner" -> {
                        var sec by remember { mutableFloatStateOf(draft.promoAutoDismissSec.toFloat()) }
                        Text("Otomatik Kapanma: ${if (sec.toInt() == 0) "Kapalı" else "${sec.toInt()} sn"}")
                        Slider(value = sec, onValueChange = { sec = it; draft = draft.copy(promoAutoDismissSec = it.toInt()) }, valueRange = 0f..60f)
                    }
                    "notifications" -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Popup Otomatik Açılış")
                            Switch(checked = draft.popupAutoShow, onCheckedChange = { draft = draft.copy(popupAutoShow = it) })
                        }
                    }
                    "smart_enhance" -> {
                        var str by remember { mutableFloatStateOf(draft.smartEnhanceStrength.toFloat()) }
                        Text("Varsayılan İyileştirme Gücü: %${str.toInt()}")
                        Slider(value = str, onValueChange = { str = it; draft = draft.copy(smartEnhanceStrength = it.toInt()) }, valueRange = 0f..100f)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
