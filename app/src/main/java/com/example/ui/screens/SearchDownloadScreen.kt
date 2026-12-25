package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OfflineTrack
import com.example.data.OnlineSearchResult
import com.example.data.SearchSource
import com.example.data.Track
import com.example.data.UiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.formatDurationSec

@Composable
fun SearchDownloadScreen(
    onlineQuery: String,
    onlineResults: List<OnlineSearchResult>,
    isSearchingOnline: Boolean,
    isExternalProviderConfigured: Boolean,
    allowDownloads: Boolean,
    onlineSearchError: String?,
    tracksState: UiState<List<Track>>,
    isAdmin: Boolean,
    offlineTracks: List<OfflineTrack>,
    downloadProgress: Map<String, Float>,
    bottomContentPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onPlayResult: (OnlineSearchResult, List<OnlineSearchResult>) -> Unit,
    onDownloadResult: (OnlineSearchResult) -> Unit,
    onImportLocalAudio: (Uri) -> Unit,
    onPlayOfflineTrack: (OfflineTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val localAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLocalAudio(uri)
    }

    val downloadedIds = remember(offlineTracks) { offlineTracks.map { it.id }.toSet() }

    val sonoraMatches = remember(tracksState, onlineQuery, isAdmin) {
        val base = when (tracksState) {
            is UiState.Success -> if (isAdmin) tracksState.data.filter { it.published } else tracksState.data
            else -> emptyList()
        }
        val q = onlineQuery.trim().lowercase()
        val matched = if (q.isEmpty()) base else base.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
        matched.map { t ->
            OnlineSearchResult(
                id = "sonora_${t.id}",
                title = t.title,
                artist = t.artist,
                album = t.album,
                genre = t.genre,
                audioUrl = t.audioUrl,
                coverUrl = t.coverUrl,
                durationSec = t.durationSec,
                source = SearchSource.SONORA,
                isPreview = false,
                downloadable = allowDownloads
            )
        }
    }

    val combinedResults = remember(sonoraMatches, onlineResults) {
        sonoraMatches + onlineResults
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ARAMA & İNDİRME ALTYAPISI",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Ara ve İndir",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Sonora kataloğunda ara, kendi API/kütüphaneni bağla veya cihazındaki ses dosyalarını ekle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Search input + action button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = onlineQuery,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "Şarkı veya sanatçı yaz...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (onlineQuery.isNotEmpty()) {
                            IconButton(onClick = { onSubmitSearch("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            onSubmitSearch(onlineQuery)
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("online_search_input")
                )

                Button(
                    onClick = {
                        keyboardController?.hide()
                        onSubmitSearch(onlineQuery)
                    },
                    enabled = onlineQuery.trim().isNotEmpty() && !isSearchingOnline,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("online_search_btn")
                ) {
                    if (isSearchingOnline) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Ara")
                    }
                }
            }
        }

        // Local audio import (zero storage permissions)
        if (allowDownloads) {
            item {
                OutlinedButton(
                    onClick = { localAudioPicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_local_audio_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cihazdan MP3 / Ses Dosyası Ekle",
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Pluggable External Provider Slot Banner
        if (!isExternalProviderConfigured) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Dış İndirme Altyapısı Hazır (Boş)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Kendi API veya uygulama içi kütüphanenizi ExternalMusicProvider arayüzü üzerinden MusicSearchRepository sınıfına bağlayabilirsiniz. Bağlandığında sonuçlar otomatik olarak burada listelenir ve çevrimdışı oynatıcıya indirilebilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (!allowDownloads) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "İndirme özelliği yönetici tarafından geçici olarak kapatıldı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (!onlineSearchError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = onlineSearchError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (isSearchingOnline) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (sonoraMatches.isNotEmpty()) {
            item {
                Text(
                    text = "Sonora Kataloğu (${sonoraMatches.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(sonoraMatches, key = { it.id }) { item ->
                val isDownloaded = downloadedIds.contains(item.id)
                SearchSlotResultRow(
                    item = item,
                    isDownloaded = isDownloaded,
                    progress = downloadProgress[item.id],
                    onPlay = {
                        if (isDownloaded) {
                            offlineTracks.firstOrNull { it.id == item.id }?.let(onPlayOfflineTrack)
                                ?: onPlayResult(item, combinedResults)
                        } else {
                            onPlayResult(item, combinedResults)
                        }
                    },
                    onDownload = { onDownloadResult(item) }
                )
            }
        }

        if (onlineResults.isNotEmpty()) {
            item {
                Text(
                    text = "Özel Sağlayıcı Sonuçları (${onlineResults.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(onlineResults, key = { it.id }) { item ->
                val isDownloaded = downloadedIds.contains(item.id)
                SearchSlotResultRow(
                    item = item,
                    isDownloaded = isDownloaded,
                    progress = downloadProgress[item.id],
                    onPlay = {
                        if (isDownloaded) {
                            offlineTracks.firstOrNull { it.id == item.id }?.let(onPlayOfflineTrack)
                                ?: onPlayResult(item, combinedResults)
                        } else {
                            onPlayResult(item, combinedResults)
                        }
                    },
                    onDownload = { onDownloadResult(item) }
                )
            }
        } else if (sonoraMatches.isEmpty() && !isSearchingOnline) {
            item {
                SonoraEmptyState(
                    title = "Katalog Sonucu Yok",
                    description = "Kendi API/kütüphanenizi eklediğinizde veya cihazdan MP3 aktardığınızda parçalar burada görünür."
                )
            }
        }
    }
}

@Composable
private fun SearchSlotResultRow(
    item: OnlineSearchResult,
    isDownloaded: Boolean,
    progress: Float?,
    onPlay: () -> Unit,
    onDownload: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_result_${item.id}")
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isDownloaded) MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(54.dp)) {
                CoverArtwork(
                    coverUrl = item.coverUrl,
                    contentDescription = stringResource(R.string.cd_cover_art),
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 12.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    val meta = buildString {
                        append(if (isDownloaded) "Çevrimdışı Hazır" else item.source.label)
                        if (item.durationSec > 0L) {
                            append(" • ")
                            append(formatDurationSec(item.durationSec))
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDownloaded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            when {
                progress != null -> Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
                isDownloaded -> IconButton(
                    onClick = onPlay,
                    modifier = Modifier.testTag("downloaded_play_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Çevrimdışı oynat",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                item.downloadable -> IconButton(
                    onClick = onDownload,
                    modifier = Modifier.testTag("download_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Çevrimdışı indir",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
