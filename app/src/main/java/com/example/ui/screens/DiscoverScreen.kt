package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.CatalogConfig
import com.example.data.MUSIC_GENRES
import com.example.data.PromoConfig
import com.example.data.Track
import com.example.data.UiState
import com.example.player.PlayerState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.StudioAnnouncementBanner
import com.example.ui.components.TrackRow

@Composable
fun DiscoverScreen(
    displayName: String,
    isAdmin: Boolean,
    tracksState: UiState<List<Track>>,
    heroConfig: CatalogConfig?,
    promoConfig: PromoConfig?,
    favoriteIds: Set<String>,
    selectedGenre: String,
    playerState: PlayerState,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSelectGenre: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSeedStarterCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bannerDismissed by remember(promoConfig?.title, promoConfig?.message) { mutableStateOf(false) }
    val visibleTracks = when (tracksState) {
        is UiState.Success -> {
            val base = if (isAdmin) tracksState.data.filter { it.published } else tracksState.data
            if (selectedGenre == "Tümü") base else base.filter { it.genre == selectedGenre }
        }
        else -> emptyList()
    }
    val allPublished = remember(tracksState, isAdmin) {
        when (tracksState) {
            is UiState.Success -> if (isAdmin) tracksState.data.filter { it.published } else tracksState.data
            else -> emptyList()
        }
    }
    val featuredTracks = remember(allPublished) {
        allPublished.filter { it.featured }.ifEmpty { allPublished.take(5) }
    }
    val heroTrack = remember(heroConfig, allPublished) {
        val targetId = heroConfig?.featuredTrackId.orEmpty()
        allPublished.firstOrNull { it.id == targetId } ?: featuredTracks.firstOrNull()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HOŞ GELDİN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displayName.substringBefore(" "),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isAdmin) {
                    Surface(
                        modifier = Modifier
                            .testTag("discover_admin_badge")
                            .clickable(onClick = onOpenAdminPanel),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = stringResource(R.string.cd_admin_shield),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Admin",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Hero Studio Showcase Card
        if (heroConfig == null || heroConfig.active) {
            item {
                HeroShowcaseCard(
                    headline = heroConfig?.headline?.ifBlank { "Geceye Özel Seçki" } ?: "Geceye Özel Seçki",
                    subtitle = heroConfig?.subtitle?.ifBlank {
                        "Sonora stüdyosundan özenle seçilmiş yüksek kaliteli kayıtlar."
                    } ?: "Sonora stüdyosundan özenle seçilmiş yüksek kaliteli kayıtlar.",
                    heroTrack = heroTrack,
                    onPlayHero = {
                        heroTrack?.let { onPlayTrack(it, allPublished) }
                    }
                )
            }
        }

        // First-Party Studio Announcement Banner
        if (promoConfig != null && promoConfig.enabled && promoConfig.title.isNotBlank() && !bannerDismissed) {
            item {
                StudioAnnouncementBanner(
                    promo = promoConfig,
                    onDismiss = { bannerDismissed = true }
                )
            }
        }

        when (tracksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    SonoraEmptyState(
                        title = "Bağlantı Sorunu",
                        description = tracksState.message
                    )
                }
            }
            is UiState.Success -> {
                if (allPublished.isEmpty()) {
                    item {
                        if (isAdmin) {
                            SonoraEmptyState(
                                title = stringResource(R.string.empty_catalog_admin_title),
                                description = stringResource(R.string.empty_catalog_admin_desc),
                                action = {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = onOpenAdminPanel,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("empty_admin_add_btn")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Yönetici Stüdyosunu Aç")
                                        }
                                        OutlinedButton(
                                            onClick = onSeedStarterCatalog,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("empty_seed_catalog_btn")
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Örnek 3 Parça Yükle", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            )
                        } else {
                            SonoraEmptyState(
                                title = stringResource(R.string.empty_catalog_listener_title),
                                description = stringResource(R.string.empty_catalog_listener_desc)
                            )
                        }
                    }
                } else {
                    // Featured Carousel
                    if (featuredTracks.isNotEmpty()) {
                        item {
                            Text(
                                text = "Öne Çıkanlar",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 4.dp)
                            ) {
                                items(featuredTracks, key = { "feat_${it.id}" }) { track ->
                                    FeaturedAlbumCard(
                                        track = track,
                                        isCurrent = playerState.currentTrack?.id == track.id,
                                        onClick = { onPlayTrack(track, allPublished) }
                                    )
                                }
                            }
                        }
                    }

                    // Genre Chips
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(MUSIC_GENRES, key = { it }) { genre ->
                                val selected = genre == selectedGenre
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectGenre(genre) },
                                    label = {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag("genre_chip_$genre")
                                )
                            }
                        }
                    }

                    // All Tracks Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedGenre == "Tümü") "Tüm Parçalar" else "$selectedGenre Parçaları",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${visibleTracks.size} parça",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (visibleTracks.isEmpty()) {
                        item {
                            SonoraEmptyState(
                                title = "Bu Türde Parça Yok",
                                description = "Başka bir tür seçerek kataloğu keşfetmeye devam et."
                            )
                        }
                    } else {
                        items(visibleTracks, key = { it.id }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = playerState.currentTrack?.id == track.id,
                                isPlaying = playerState.currentTrack?.id == track.id && playerState.isPlaying,
                                isFavorite = favoriteIds.contains(track.id),
                                onClick = { onPlayTrack(track, visibleTracks) },
                                onFavoriteClick = { onToggleFavorite(track.id) },
                                onAddToPlaylistClick = { onAddToPlaylist(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroShowcaseCard(
    headline: String,
    subtitle: String,
    heroTrack: Track?,
    onPlayHero: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .testTag("hero_showcase_card")
            .clickable(enabled = heroTrack != null, onClick = onPlayHero),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val context = LocalContext.current
            AsyncImage(
                model = remember(context) {
                    ImageRequest.Builder(context)
                        .data(R.drawable.img_hero_studio)
                        .crossfade(true)
                        .build()
                },
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            0.62f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            1.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.28f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "SONORA VİTRİN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Column(modifier = Modifier.fillMaxWidth(0.84f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (heroTrack != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "${heroTrack.title} • ${heroTrack.artist}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedAlbumCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(156.dp)
            .testTag("featured_card_${track.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.size(136.dp)) {
                CoverArtwork(
                    coverUrl = track.coverUrl,
                    contentDescription = stringResource(R.string.cd_cover_art),
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 14.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
