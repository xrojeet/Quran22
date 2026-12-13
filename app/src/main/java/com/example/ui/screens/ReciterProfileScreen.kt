package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DefaultReciters
import com.example.data.DownloadedSurahRecord
import com.example.data.ManualSurah
import com.example.data.PlayableSurahTrack
import com.example.data.PlaybackSource
import com.example.data.PlayerUiState
import com.example.data.Reciter
import com.example.data.UserFavorite
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArabicDisplayStyle
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings
import com.example.ui.theme.SakinahRose

@Composable
fun ReciterProfileScreen(
    reciter: Reciter,
    manualSurahs: List<ManualSurah>,
    favorites: List<UserFavorite>,
    playerState: PlayerUiState,
    offlineDownloads: List<DownloadedSurahRecord>,
    downloadProgress: Map<String, Int>,
    onBack: () -> Unit,
    onPlayTrackIndex: (Int) -> Unit,
    onDownloadInApp: (PlayableSurahTrack) -> Unit,
    onExportMp3ToDevice: (PlayableSurahTrack) -> Unit,
    onDeleteOfflineTrack: (String) -> Unit,
    onToggleFavoriteReciter: () -> Unit,
    onToggleFavoriteSurah: (PlayableSurahTrack) -> Unit,
    bottomContentPadding: Dp
) {
    BackHandler(onBack = onBack)

    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current

    var surahFilter by remember { mutableStateOf("") }
    val allTracks = remember(reciter, manualSurahs) {
        DefaultReciters.resolvePlayableTracks(reciter, manualSurahs)
    }
    val exactSurahCount = remember(reciter, manualSurahs) {
        DefaultReciters.countDistinctAvailableSurahs(reciter, manualSurahs)
    }
    val isReciterFav = favorites.any { it.favType == "reciter" && it.targetId == reciter.id }
    val activeTrackId = (playerState.currentSource as? PlaybackSource.QuranTrack)?.track?.trackId
    val downloadedTrackIds = remember(offlineDownloads) {
        offlineDownloads.map { it.trackId }.toSet()
    }

    val filteredTracks = remember(allTracks, surahFilter) {
        if (surahFilter.isBlank()) allTracks
        else allTracks.filter { track ->
            track.surahInfo.englishName.contains(surahFilter, ignoreCase = true) ||
                track.surahInfo.arabicName.contains(surahFilter, ignoreCase = true) ||
                track.surahInfo.number.toString() == surahFilter.trim() ||
                (track.customTitle?.contains(surahFilter, ignoreCase = true) == true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "back_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reciter_profile_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Reciters",
                        tint = palette.textPrimary
                    )
                }
                Text("Reciter Profile", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
        }

        item(key = "profile_hero") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ReciterAvatar(photoUrl = reciter.photoUrl, name = reciter.name, size = 76.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reciter.arabicName,
                            style = ArabicDisplayStyle,
                            color = palette.accentSecondary
                        )
                        Text(
                            text = reciter.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${reciter.country} • $exactSurahCount ${strings.surahCountSuffix} ${strings.surahsAvailable}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accent
                        )
                    }
                }

                if (reciter.bio.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = reciter.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayTrackIndex(0) },
                        enabled = allTracks.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reciter_play_all_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.playAll} ($exactSurahCount)")
                    }

                    OutlinedButton(
                        onClick = onToggleFavoriteReciter,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isReciterFav) SakinahRose else palette.glassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reciter_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isReciterFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite Reciter",
                            tint = if (isReciterFav) SakinahRose else palette.textPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isReciterFav) "Favorited" else "Favorite",
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        if (allTracks.isNotEmpty()) {
            item(key = "surah_search") {
                OutlinedTextField(
                    value = surahFilter,
                    onValueChange = { surahFilter = it },
                    placeholder = { Text("Filter playable Surahs by name or number...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.glassSurface,
                        unfocusedContainerColor = palette.glassSurface,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.glassBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (allTracks.isEmpty()) {
            item(key = "empty_surahs") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("0 Playable Surahs", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = "This reciter does not have any published Surahs yet. Admins can assign server Surahs or upload manual Surah MP3s.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredTracks, key = { _, t -> t.trackId }) { _, track ->
                val actualIndex = allTracks.indexOfFirst { it.trackId == track.trackId }.coerceAtLeast(0)
                val isCurrent = track.trackId == activeTrackId
                val isSurahFav = favorites.any {
                    it.favType == "surah" && it.reciterId == reciter.id && it.surahNumber == track.surahInfo.number.toLong()
                }
                val isDownloaded = track.trackId in downloadedTrackIds
                val progressPct = downloadProgress[track.trackId]
                var overflowMenuOpen by remember { mutableStateOf(false) }

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_item_${track.surahInfo.number}"),
                    borderColor = if (isCurrent) palette.glassBorderAccent else palette.glassBorder,
                    onClick = { onPlayTrackIndex(actualIndex) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) palette.accent.copy(alpha = 0.22f) else palette.accentSecondary.copy(alpha = 0.14f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (isCurrent && playerState.isPlaying) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Playing",
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${track.surahInfo.number}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) palette.accent else palette.accentSecondary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = track.customTitle ?: track.surahInfo.englishName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) palette.accent else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (track.isManualUpload) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.accentSecondary.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "Studio",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${track.surahInfo.arabicName} • ${track.surahInfo.ayahCount} Ayahs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isDownloaded) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = strings.downloadedBadge,
                                                tint = palette.accent,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = strings.downloadedBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = palette.accent
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { onToggleFavoriteSurah(track) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (isSurahFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite Surah",
                                tint = if (isSurahFav) SakinahRose else palette.textSecondary
                            )
                        }

                        // In-app offline download with live 0%..100% progress ring
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("download_surah_${track.surahInfo.number}"),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                progressPct != null -> {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { (progressPct / 100f).coerceIn(0.05f, 1f) },
                                            strokeWidth = 2.5.dp,
                                            color = palette.accent,
                                            trackColor = palette.glassBorder,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = "$progressPct%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                                isDownloaded -> {
                                    IconButton(onClick = { overflowMenuOpen = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = strings.downloadedBadge,
                                            tint = palette.accent
                                        )
                                    }
                                }
                                else -> {
                                    IconButton(onClick = { onDownloadInApp(track) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadForOffline,
                                            contentDescription = strings.downloadInApp,
                                            tint = palette.accentSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Overflow menu for secondary "Save MP3 to Device" or "Delete Offline"
                        Box {
                            IconButton(
                                onClick = { overflowMenuOpen = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Surah options",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = overflowMenuOpen,
                                onDismissRequest = { overflowMenuOpen = false },
                                containerColor = palette.glassSurfaceElevated
                            ) {
                                if (!isDownloaded && progressPct == null) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, tint = palette.accent)
                                        },
                                        text = { Text(strings.downloadInApp, color = palette.textPrimary) },
                                        onClick = {
                                            overflowMenuOpen = false
                                            onDownloadInApp(track)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.accentSecondary)
                                    },
                                    text = { Text(strings.saveMp3ToDevice, color = palette.textPrimary) },
                                    onClick = {
                                        overflowMenuOpen = false
                                        onExportMp3ToDevice(track)
                                    }
                                )
                                if (isDownloaded) {
                                    DropdownMenuItem(
                                        text = { Text(strings.removeOffline, color = palette.danger) },
                                        onClick = {
                                            overflowMenuOpen = false
                                            onDeleteOfflineTrack(track.trackId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
