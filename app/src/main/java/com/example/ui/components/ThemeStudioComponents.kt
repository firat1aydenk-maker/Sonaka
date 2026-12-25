package com.example.ui.components

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.ACCENT_COLOR_SWATCHES
import com.example.ui.theme.BACKGROUND_SWATCHES
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.computeContrastLabel
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.formatHexRgb
import kotlinx.coroutines.launch
import kotlin.random.Random
import java.io.File
import java.util.UUID

@Composable
fun ThemeLivePreviewCard(
    theme: SonoraThemeConfig,
    modifier: Modifier = Modifier,
    heightDp: Int = 186
) {
    val context = LocalContext.current
    val r = theme.cornerRadiusDp.coerceIn(6f, 28f)
    val cardAlpha = if (theme.hasPhoto) theme.cardAlpha.coerceIn(0.45f, 0.96f) else 1f
    val photoFile = remember(theme.photoPath) {
        theme.photoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(r.dp))
            .background(theme.backgroundColor)
            .border(1.dp, theme.outlineColor.copy(alpha = 0.7f), RoundedCornerShape(r.dp))
    ) {
        if (photoFile != null) {
            val imgMod = if (theme.photoBlurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.fillMaxSize().blur((theme.photoBlurDp * 0.5f).dp)
            } else {
                Modifier.fillMaxSize()
            }
            AsyncImage(
                model = remember(photoFile) {
                    ImageRequest.Builder(context).data(photoFile).size(640).crossfade(true).build()
                },
                contentDescription = "Tema önizleme arkaplanı",
                contentScale = ContentScale.Crop,
                modifier = imgMod
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.backgroundColor.copy(alpha = theme.photoDimAlpha.coerceIn(0.18f, 0.92f)))
            )
        }
        if (theme.accentGlow) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to theme.primaryColor.copy(alpha = if (theme.isDark) 0.24f else 0.14f),
                            0.5f to theme.secondaryColor.copy(alpha = if (theme.isDark) 0.09f else 0.05f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Mock Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (theme.isDark) "KOYU STÜDYO" else "AYDINLIK STÜDYO",
                        fontSize = (9f * theme.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.primaryColor
                    )
                    Text(
                        text = theme.name,
                        fontSize = (15f * theme.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = theme.primaryColor.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = if (theme.hasPhoto) {
                            "Cam %${(theme.cardAlpha * 100).toInt()} • Blur ${theme.photoBlurDp.toInt()}"
                        } else {
                            "Önizleme"
                        },
                        fontSize = 10.sp,
                        color = theme.primaryColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Mock Track Row Card
            Surface(
                shape = RoundedCornerShape((r * 0.78f).dp),
                color = theme.surfaceColor.copy(alpha = cardAlpha),
                border = BorderStroke(1.dp, theme.outlineColor.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape((r * 0.48f).dp))
                            .background(
                                Brush.linearGradient(listOf(theme.primaryColor, theme.secondaryColor))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (theme.isDark) Color(0xFF0A0B0F) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gece Frekansı",
                            fontSize = (12f * theme.fontScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimaryColor,
                            maxLines = 1
                        )
                        Text(
                            text = "Sonora Collective",
                            fontSize = (10f * theme.fontScale).sp,
                            color = theme.textSecondaryColor,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = theme.tertiaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Mock Mini Player Bar
            Surface(
                shape = RoundedCornerShape((r * 0.85f).dp),
                color = theme.surfaceElevatedColor.copy(alpha = (cardAlpha + 0.04f).coerceAtMost(1f)),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(2.5.dp)
                            .background(theme.primaryColor)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Şimdi Çalıyor • 02:14",
                            fontSize = 11.sp,
                            color = theme.textPrimaryColor
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (theme.isDark) Color(0xFF0A0B0F) else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeBuilderSheet(
    initialTheme: SonoraThemeConfig?,
    allowPhotoBackgrounds: Boolean,
    isAdminPresetMode: Boolean = false,
    onImportPhoto: suspend (android.net.Uri) -> Result<String>,
    onDismiss: () -> Unit,
    onSave: (SonoraThemeConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val seed = initialTheme ?: SonoraThemeConfig(
        id = if (isAdminPresetMode) "preset_adm_${UUID.randomUUID().toString().take(6)}"
        else "custom_${UUID.randomUUID().toString().take(8)}",
        name = if (isAdminPresetMode) "Yeni Stüdyo Teması" else "Benim Temam",
        tagline = if (isAdminPresetMode) "Yönetici preset teması" else "Kişisel tasarım"
    )

    var name by remember { mutableStateOf(if (initialTheme?.isBuiltIn == true) "${initialTheme.name} Kopyası" else seed.name) }
    var tagline by remember { mutableStateOf(seed.tagline) }
    var isDark by remember { mutableStateOf(seed.isDark) }
    var primaryHex by remember { mutableLongStateOf(seed.primaryHex) }
    var secondaryHex by remember { mutableLongStateOf(seed.secondaryHex) }
    var tertiaryHex by remember { mutableLongStateOf(seed.tertiaryHex) }
    var backgroundHex by remember { mutableLongStateOf(seed.backgroundHex) }
    var surfaceHex by remember { mutableLongStateOf(seed.surfaceHex) }
    var surfaceElevatedHex by remember { mutableLongStateOf(seed.surfaceElevatedHex) }
    var textPrimaryHex by remember { mutableLongStateOf(seed.textPrimaryHex) }
    var textSecondaryHex by remember { mutableLongStateOf(seed.textSecondaryHex) }
    var outlineHex by remember { mutableLongStateOf(seed.outlineHex) }
    var photoPath by remember { mutableStateOf(if (isAdminPresetMode) null else seed.photoPath) }
    var photoDimAlpha by remember { mutableFloatStateOf(seed.photoDimAlpha) }
    var photoBlurDp by remember { mutableFloatStateOf(seed.photoBlurDp) }
    var cardAlpha by remember { mutableFloatStateOf(seed.cardAlpha) }
    var cornerRadiusDp by remember { mutableFloatStateOf(seed.cornerRadiusDp) }
    var fontScale by remember { mutableFloatStateOf(seed.fontScale) }
    var accentGlow by remember { mutableStateOf(seed.accentGlow) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val draftId = remember(initialTheme?.id, isAdminPresetMode) {
        if (initialTheme == null || initialTheme.isBuiltIn) {
            if (isAdminPresetMode) "preset_adm_${UUID.randomUUID().toString().take(6)}"
            else "custom_${UUID.randomUUID().toString().take(8)}"
        } else {
            initialTheme.id
        }
    }

    val draftTheme = SonoraThemeConfig(
        id = draftId,
        name = name.ifBlank { "Özel Tema" },
        tagline = tagline.ifBlank { "Kişisel tasarım" },
        isDark = isDark,
        isBuiltIn = false,
        isAdminPreset = isAdminPresetMode,
        primaryHex = primaryHex,
        secondaryHex = secondaryHex,
        tertiaryHex = tertiaryHex,
        backgroundHex = backgroundHex,
        surfaceHex = surfaceHex,
        surfaceElevatedHex = surfaceElevatedHex,
        textPrimaryHex = textPrimaryHex,
        textSecondaryHex = textSecondaryHex,
        outlineHex = outlineHex,
        photoPath = photoPath,
        photoDimAlpha = photoDimAlpha,
        photoBlurDp = photoBlurDp,
        cardAlpha = cardAlpha,
        cornerRadiusDp = cornerRadiusDp,
        fontScale = fontScale,
        accentGlow = accentGlow
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoError = null
            scope.launch {
                onImportPhoto(uri)
                    .onSuccess { path -> photoPath = path }
                    .onFailure { err -> photoError = err.localizedMessage ?: "Fotoğraf eklenemedi." }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isAdminPresetMode) "Stüdyo Tema Oluşturucu" else "Kendi Temanı Tasarla",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // Live Preview
            ThemeLivePreviewCard(theme = draftTheme, heightDp = 178)

            // Contrast & HEX Readout + Surprise Randomizer
            val ratio = contrastRatio(backgroundHex, textPrimaryHex)
            val contrastText = computeContrastLabel(backgroundHex, textPrimaryHex)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (ratio >= 4.5) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (ratio >= 4.5) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = contrastText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ratio >= 4.5) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val bg = BACKGROUND_SWATCHES.random(Random)
                        val p = ACCENT_COLOR_SWATCHES.random(Random)
                        val s = ACCENT_COLOR_SWATCHES.filter { it.hex != p.hex }.random(Random)
                        val t = ACCENT_COLOR_SWATCHES.filter { it.hex != p.hex && it.hex != s.hex }.random(Random)
                        isDark = bg.isDark
                        backgroundHex = bg.bgHex
                        surfaceHex = bg.surfaceHex
                        surfaceElevatedHex = bg.elevatedHex
                        textPrimaryHex = bg.textPrimaryHex
                        textSecondaryHex = bg.textSecondaryHex
                        outlineHex = bg.outlineHex
                        primaryHex = p.hex
                        secondaryHex = s.hex
                        tertiaryHex = t.hex
                        cornerRadiusDp = listOf(12f, 16f, 18f, 22f, 24f).random(Random)
                        accentGlow = bg.isDark
                        if (name.isBlank() || name == "Benim Temam" || name == "Yeni Stüdyo Teması") {
                            name = "${bg.name} ${p.name}"
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp).testTag("theme_surprise_btn")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sürpriz", maxLines = 1)
                }
            }

            // Compact HEX color palette strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HexPill("Ana", primaryHex, Modifier.weight(1f))
                HexPill("İkincil", secondaryHex, Modifier.weight(1f))
                HexPill("Zemin", backgroundHex, Modifier.weight(1f))
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                label = { Text("Tema Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("theme_builder_name_input")
            )

            OutlinedTextField(
                value = tagline,
                onValueChange = { if (it.length <= 80) tagline = it },
                label = { Text("Kısa Açıklama") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Photo Background Picker (Zero-permission Android Photo Picker)
            if (allowPhotoBackgrounds && !isAdminPresetMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Arkaplan Fotoğrafı", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("theme_pick_photo_btn")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (photoPath == null) "Galeriden Fotoğraf Seç" else "Fotoğrafı Değiştir", maxLines = 1)
                            }
                            if (photoPath != null) {
                                IconButton(
                                    onClick = { photoPath = null },
                                    modifier = Modifier.testTag("theme_remove_photo_btn")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Fotoğrafı kaldır", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        if (!photoError.isNullOrBlank()) {
                            Text(photoError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        if (photoPath != null) {
                            ThemeSliderRow("Arkaplan Karartma", "${(photoDimAlpha * 100).toInt()}%", photoDimAlpha, 0.20f..0.92f) {
                                photoDimAlpha = it
                            }
                            ThemeSliderRow("Bulanıklık (Blur)", "${photoBlurDp.toInt()} dp", photoBlurDp, 0f..22f) {
                                photoBlurDp = it
                            }
                            ThemeSliderRow("Kart Saydamlığı (Cam)", "${(cardAlpha * 100).toInt()}%", cardAlpha, 0.45f..1.0f) {
                                cardAlpha = it
                            }
                        }
                    }
                }
            }

            // Base Surface Palette
            Text("Arkaplan Paleti (Koyu / Açık)", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BACKGROUND_SWATCHES, key = { it.name }) { sw ->
                    val selected = backgroundHex == sw.bgHex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(sw.bgHex),
                        border = BorderStroke(
                            if (selected) 2.5.dp else 1.dp,
                            if (selected) Color(primaryHex) else Color(sw.outlineHex)
                        ),
                        modifier = Modifier
                            .width(96.dp)
                            .height(54.dp)
                            .clickable {
                                isDark = sw.isDark
                                backgroundHex = sw.bgHex
                                surfaceHex = sw.surfaceHex
                                surfaceElevatedHex = sw.elevatedHex
                                textPrimaryHex = sw.textPrimaryHex
                                textSecondaryHex = sw.textSecondaryHex
                                outlineHex = sw.outlineHex
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                            Text(
                                text = sw.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(sw.textPrimaryHex),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Color Pickers
            ColorSwatchPickerRow("Ana Renk (Primary)", primaryHex) { primaryHex = it }
            ColorSwatchPickerRow("İkincil Renk (Secondary)", secondaryHex) { secondaryHex = it }
            ColorSwatchPickerRow("Vurgu Rengi (Tertiary)", tertiaryHex) { tertiaryHex = it }

            // Shape & Typography sliders
            ThemeSliderRow("Köşe Yuvarlaklığı", "${cornerRadiusDp.toInt()} dp", cornerRadiusDp, 6f..28f) {
                cornerRadiusDp = it
            }
            ThemeSliderRow("Yazı Ölçeği", "${"%.2f".format(fontScale)}x", fontScale, 0.90f..1.15f) {
                fontScale = it
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ortam Parıltısı (Ambient Glow)", style = MaterialTheme.typography.titleSmall)
                    Text("Üst kısımda yumuşak tema ışığı geçişi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = accentGlow,
                    onCheckedChange = { accentGlow = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Button(
                onClick = { onSave(draftTheme) },
                enabled = name.trim().length >= 2,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("theme_builder_save_btn")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isAdminPresetMode) "Stüdyo Teması Olarak Yayınla" else "Kaydet ve Hemen Uygula")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColorSwatchPickerRow(
    label: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ACCENT_COLOR_SWATCHES, key = { "${label}_${it.name}" }) { sw ->
                val isSelected = selectedHex == sw.hex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onSelect(sw.hex) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 38.dp else 32.dp)
                            .clip(CircleShape)
                            .background(Color(sw.hex))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = sw.name,
                                tint = if (sw.hex == 0xFFE2E8F0) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun HexPill(
    label: String,
    hex: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )
            Text(
                text = "$label ${formatHexRgb(hex)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

