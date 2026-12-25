package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.COVER_PRESETS
import com.example.data.EDITABLE_GENRES
import com.example.data.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackEditorSheet(
    initialTrack: Track?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Track) -> Unit
) {
    val isEdit = initialTrack != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialTrack?.title.orEmpty()) }
    var artist by remember { mutableStateOf(initialTrack?.artist.orEmpty()) }
    var album by remember { mutableStateOf(initialTrack?.album.orEmpty()) }
    var genre by remember { mutableStateOf(initialTrack?.genre?.ifBlank { "Elektronik" } ?: "Elektronik") }
    var audioUrl by remember { mutableStateOf(initialTrack?.audioUrl.orEmpty()) }
    var coverUrl by remember { mutableStateOf(initialTrack?.coverUrl?.ifBlank { "preset:midnight" } ?: "preset:midnight") }
    var durationInput by remember {
        mutableStateOf(
            if (initialTrack != null && initialTrack.durationSec > 0L) initialTrack.durationSec.toString() else ""
        )
    }
    var lyrics by remember { mutableStateOf(initialTrack?.lyrics.orEmpty()) }
    var featured by remember { mutableStateOf(initialTrack?.featured ?: false) }
    var published by remember { mutableStateOf(initialTrack?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEdit) "Parçayı Düzenle" else "Yeni Parça Ekle",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!validationError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Parça Adı *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            OutlinedTextField(
                value = artist,
                onValueChange = { if (it.length <= 100) artist = it },
                label = { Text("Sanatçı *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_artist_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = album,
                    onValueChange = { if (it.length <= 100) album = it },
                    label = { Text("Albüm") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = durationInput,
                    onValueChange = { txt -> durationInput = txt.filter { it.isDigit() }.take(5) },
                    label = { Text("Süre (sn)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            Text(
                text = "Tür",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EDITABLE_GENRES, key = { it }) { g ->
                    val selected = genre == g
                    FilterChip(
                        selected = selected,
                        onClick = { genre = g },
                        label = { Text(g) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = audioUrl,
                onValueChange = { audioUrl = it },
                label = { Text("Ses Akış URL (HTTPS) *") },
                placeholder = { Text("https://.../parca.mp3") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_audio_url_input")
            )

            TextButton(
                onClick = {
                    audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3"
                    if (durationInput.isBlank()) durationInput = "302"
                }
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Örnek MP3 akış bağlantısı doldur",
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = "Kapak Görseli Seç",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(COVER_PRESETS, key = { it.key }) { preset ->
                    val selected = coverUrl == preset.key
                    Surface(
                        modifier = Modifier.clickable { coverUrl = preset.key },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CoverArtwork(
                                coverUrl = preset.key,
                                contentDescription = preset.label,
                                modifier = Modifier.size(58.dp),
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = if (coverUrl.startsWith("preset:")) "" else coverUrl,
                onValueChange = { txt -> coverUrl = txt.ifBlank { "preset:midnight" } },
                label = { Text("Özel Kapak URL (isteğe bağlı, HTTPS)") },
                placeholder = { Text("https://.../kapak.jpg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = lyrics,
                onValueChange = { if (it.length <= 4000) lyrics = it },
                label = { Text("Şarkı Sözleri / Notlar") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Yayında", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Açıkken tüm dinleyiciler görebilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = published,
                            onCheckedChange = { published = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Öne Çıkar", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ana sayfa vitrin karuselinde gösterilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = featured,
                            onCheckedChange = { featured = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val t = title.trim()
                    val a = artist.trim()
                    val url = audioUrl.trim()
                    val cov = coverUrl.trim().ifEmpty { "preset:midnight" }
                    when {
                        t.isEmpty() -> validationError = "Lütfen parça adını girin."
                        a.isEmpty() -> validationError = "Lütfen sanatçı adını girin."
                        !url.startsWith("https://") -> validationError = "Ses bağlantısı https:// ile başlamalıdır."
                        !cov.startsWith("preset:") && !cov.startsWith("https://") -> {
                            validationError = "Özel kapak bağlantısı https:// ile başlamalıdır."
                        }
                        else -> {
                            validationError = null
                            val sec = durationInput.toLongOrNull()?.coerceIn(0L, 36000L) ?: 0L
                            val resultTrack = (initialTrack ?: Track()).copy(
                                title = t,
                                artist = a,
                                album = album.trim(),
                                genre = genre,
                                audioUrl = url,
                                coverUrl = cov,
                                durationSec = sec,
                                lyrics = lyrics.trim(),
                                featured = featured,
                                published = published
                            )
                            onSave(resultTrack)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("editor_save_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = if (isEdit) "Değişiklikleri Kaydet" else "Parçayı Yayınla",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
