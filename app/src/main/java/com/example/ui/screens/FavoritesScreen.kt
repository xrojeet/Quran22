package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DefaultReciters
import com.example.data.DownloadedSurahRecord
import com.example.data.ManualSurah
import com.example.data.PlayableSurahTrack
import com.example.data.Reciter
import com.example.data.UserFavorite
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings
import com.example.ui.theme.SakinahRose

@Composable
fun FavoritesScreen(
    favorites: List<UserFavorite>,
    reciters: List<Reciter>,
    manualSurahs: List<ManualSurah>,
    offlineDownloads: List<DownloadedSurahRecord>,
    downloadProgress: Map<String, Int>,
    onOpenReciter: (Reciter) -> Unit,
    onPlayFavoriteSurah: (Reciter, Int) -> Unit,
    onDownloadInApp: (PlayableSurahTrack) -> Unit,
    onRemoveFavoriteReciter: (Reciter) -> Unit,
    bottomContentPadding: Dp
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    val favReciters = favorites.filter { it.favType == "reciter" }
    val favSurahs = favorites.filter { it.favType == "surah" }
    val downloadedIds = remember(offlineDownloads) { offlineDownloads.map { it.trackId }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(strings.favoritesTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Text(
            text = strings.favoritesSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(14.dp))

        if (favorites.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = SakinahRose.copy(alpha = 0.7f),
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(strings.noFavoritesYet, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.noFavoritesHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (favReciters.isNotEmpty()) {
                    item(key = "fav_reciters_hdr") {
                        Text(strings.favoriteReciters, style = MaterialTheme.typography.titleLarge, color = palette.accent)
                    }
                    items(favReciters, key = { it.id }) { fav ->
                        val reciter = reciters.firstOrNull { it.id == fav.targetId }
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { reciter?.let(onOpenReciter) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ReciterAvatar(photoUrl = reciter?.photoUrl, name = fav.title, size = 48.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(fav.subtitle.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                                if (reciter != null) {
                                    IconButton(onClick = { onRemoveFavoriteReciter(reciter) }) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = "Remove", tint = SakinahRose)
                                    }
                                }
                            }
                        }
                    }
                }

                if (favSurahs.isNotEmpty()) {
                    item(key = "fav_surahs_hdr") {
                        Spacer(Modifier.height(6.dp))
                        Text(strings.favoriteSurahs, style = MaterialTheme.typography.titleLarge, color = palette.accentSecondary)
                    }
                    items(favSurahs, key = { it.id }) { fav ->
                        val reciter = reciters.firstOrNull { it.id == fav.reciterId }
                        val tracks = reciter?.let { DefaultReciters.resolvePlayableTracks(it, manualSurahs) }.orEmpty()
                        val trackIdx = tracks.indexOfFirst { it.surahInfo.number.toLong() == fav.surahNumber }
                        val track = tracks.getOrNull(trackIdx)
                        val isDownloaded = track != null && track.trackId in downloadedIds
                        val pct = track?.let { downloadProgress[it.trackId] }

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (reciter != null && trackIdx >= 0) {
                                    onPlayFavoriteSurah(reciter, trackIdx)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(fav.subtitle.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                                }
                                if (reciter != null && trackIdx >= 0) {
                                    IconButton(onClick = { onPlayFavoriteSurah(reciter, trackIdx) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Surah", tint = palette.accent)
                                    }
                                }
                                if (track != null) {
                                    when {
                                        pct != null -> {
                                            Box(
                                                modifier = Modifier.size(44.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    progress = { (pct / 100f).coerceIn(0.05f, 1f) },
                                                    strokeWidth = 2.5.dp,
                                                    color = palette.accent,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                                Text(
                                                    "$pct%",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }
                                        isDownloaded -> {
                                            IconButton(onClick = { }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = strings.downloadedBadge, tint = palette.accent)
                                            }
                                        }
                                        else -> {
                                            IconButton(onClick = { onDownloadInApp(track) }) {
                                                Icon(Icons.Rounded.DownloadForOffline, contentDescription = strings.downloadInApp, tint = palette.accentSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
