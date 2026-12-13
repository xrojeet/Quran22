package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.SurfaceTexture
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.provider.Settings
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AmbientIconCatalog
import com.example.audio.BackgroundVideoPreloader
import com.example.audio.applyCenterCropMatrix
import com.example.data.AmbientChannel
import com.example.data.AmbientChannelState
import com.example.data.BackgroundVideo
import com.example.data.CustomAmbientSound
import com.example.data.DownloadedSurahRecord
import com.example.data.PlaybackSource
import com.example.data.PlayerUiState
import com.example.data.Reciter
import com.example.data.SleepTimerOption
import com.example.data.SleepTimerUiState
import com.example.data.UserFavorite
import com.example.ui.screens.ReciterAvatar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArabicDisplayStyle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SakinahGold
import com.example.ui.theme.SakinahIndigo
import com.example.ui.theme.SakinahRose
import com.example.ui.theme.SakinahTeal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private enum class NowPlayingSheet {
    AMBIENT_MIXER,
    SLEEP_TIMER,
    SETTINGS_MENU,
    MORE_OPTIONS,
    QURAN_TEXT,
    CAST_OUTPUT,
    QUEUE_LIST
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    reciters: List<Reciter>,
    ambientChannels: List<AmbientChannelState>,
    customAmbientSounds: List<CustomAmbientSound>,
    activeCustomAmbient: CustomAmbientSound?,
    customAmbientVolume: Float,
    backgroundVideos: List<BackgroundVideo>,
    selectedBackgroundId: String,
    favorites: List<UserFavorite>,
    sleepTimerState: SleepTimerUiState,
    offlineDownloads: List<DownloadedSurahRecord> = emptyList(),
    downloadProgress: Map<String, Int> = emptyMap(),
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onDownloadCurrentInApp: () -> Unit,
    onExportCurrentToDevice: () -> Unit = {},
    onToggleFavoriteCurrent: () -> Unit,
    onToggleAmbient: (AmbientChannel) -> Unit,
    onSetAmbientVolume: (AmbientChannel, Float) -> Unit,
    onToggleCustomAmbient: (CustomAmbientSound) -> Unit,
    onSetCustomAmbientVolume: (Float) -> Unit,
    onTurnOffAllAmbient: () -> Unit,
    onSelectBackground: (String) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onOpenReciterSwitcher: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCollapse)

    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    val source = playerState.currentSource ?: return

    var activeSheet by remember { mutableStateOf<NowPlayingSheet?>(null) }

    val activeChannels = remember(ambientChannels) {
        ambientChannels.filter { it.enabled && it.volume > 0.01f }
    }
    val ambientPillLabel = remember(activeCustomAmbient, activeChannels, strings) {
        when {
            activeCustomAmbient != null -> activeCustomAmbient.title
            activeChannels.size == 1 -> activeChannels.first().channel.shortLabel
            activeChannels.size > 1 -> "${activeChannels.first().channel.shortLabel} +${activeChannels.size - 1}"
            else -> strings.ambientOff
        }
    }
    val ambientPillIcon = remember(activeCustomAmbient, activeChannels) {
        when {
            activeCustomAmbient != null -> AmbientIconCatalog.resolveIcon(activeCustomAmbient.iconName)
            activeChannels.isEmpty() -> Icons.Rounded.WaterDrop
            else -> when (activeChannels.first().channel) {
                AmbientChannel.RAIN -> Icons.Rounded.WaterDrop
                AmbientChannel.OCEAN -> Icons.Rounded.Waves
                AmbientChannel.WIND -> Icons.Rounded.Air
                AmbientChannel.STREAM -> Icons.Rounded.Water
            }
        }
    }
    val isAnyAmbientActive = activeCustomAmbient != null || activeChannels.isNotEmpty()

    val (trackTitle, artistName, avatarPhotoUrl) = when (source) {
        is PlaybackSource.QuranTrack -> {
            val reciter = reciters.firstOrNull { it.id == source.track.reciterId }
            val title = source.track.customTitle ?: "${source.track.surahInfo.number}. ${source.track.surahInfo.englishName}"
            Triple(title, source.track.reciterName, reciter?.photoUrl)
        }
        is PlaybackSource.AudioStory -> {
            Triple(source.episode.title, source.episode.speaker, source.episode.coverUrl)
        }
    }

    val isFav = (source as? PlaybackSource.QuranTrack)?.let { q ->
        favorites.any {
            it.favType == "surah" &&
                it.reciterId == q.track.reciterId &&
                it.surahNumber == q.track.surahInfo.number.toLong()
        }
    } ?: false

    var verticalDragTotal by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragTotal = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            verticalDragTotal += dragAmount
                            if (verticalDragTotal > 140f) {
                                verticalDragTotal = 0f
                                onCollapse()
                            }
                        }
                    },
                    onDragEnd = { verticalDragTotal = 0f }
                )
            }
    ) {
        // Subtle atmospheric gradient scrim for legibility over bright or dark videos
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.56f),
                        0.22f to Color.Black.copy(alpha = 0.14f),
                        0.52f to Color.Black.copy(alpha = 0.22f),
                        0.76f to Color.Black.copy(alpha = 0.72f),
                        1.0f to Color.Black.copy(alpha = 0.94f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Center Drag-Handle Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCollapse)
                    .padding(top = 8.dp, bottom = 10.dp)
                    .testTag("now_playing_collapse_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.52f))
                )
            }

            // 2. Top Bar: Left Ambient Pill + Optional Active Sleep Badge + Right Gear Settings Circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    border = BorderStroke(
                        1.dp,
                        if (isAnyAmbientActive) SakinahTeal.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { activeSheet = NowPlayingSheet.AMBIENT_MIXER }
                        .testTag("now_playing_ambient_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = ambientPillIcon,
                            contentDescription = "Ambient sound",
                            tint = if (isAnyAmbientActive) SakinahTeal else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ambientPillLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sleepTimerState.isActive) {
                        val badgeLabel = if (sleepTimerState.selectedOption == SleepTimerOption.END_OF_SURAH) {
                            "End of Surah"
                        } else {
                            formatZeroPaddedMs(sleepTimerState.remainingMs)
                        }
                        Surface(
                            shape = CircleShape,
                            color = SakinahGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SakinahGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { activeSheet = NowPlayingSheet.SLEEP_TIMER }
                                .testTag("now_playing_sleep_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = "Active sleep timer",
                                    tint = SakinahGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SakinahGold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { activeSheet = NowPlayingSheet.SETTINGS_MENU }
                            .testTag("now_playing_settings_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Player Settings",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Open cinematic space for background video
            Spacer(Modifier.weight(1f))

            if (playerState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SakinahRose.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, SakinahRose.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = playerState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 3. Lower-Middle Info Row: Reciter Avatar | Bold White Surah Title + Reciter Name | Favorite Star Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReciterAvatar(
                    photoUrl = avatarPhotoUrl,
                    name = artistName,
                    size = 50.dp,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    if (source is PlaybackSource.QuranTrack) {
                        ClickableReciterButton(
                            reciterName = artistName,
                            textColor = Color.White.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            chevronSizeDp = 18,
                            onClick = onOpenReciterSwitcher,
                            modifier = Modifier.testTag("now_playing_reciter_switcher_button")
                        )
                    } else {
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = if (isFav) 0.18f else 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (isFav) SakinahGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = source is PlaybackSource.QuranTrack, onClick = onToggleFavoriteCurrent)
                        .testTag("now_playing_favorite_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite Surah",
                            tint = if (isFav) SakinahGold else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 4. Main Controls Row: Speed ("1×") | Previous | Large White Play/Pause | Next | Three-dots ("•••")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCycleSpeed)
                        .testTag("now_playing_speed_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatSpeedLabel(playerState.playbackSpeed),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (abs(playerState.playbackSpeed - 1.0f) > 0.05f) SakinahTeal else Color.White.copy(alpha = 0.9f)
                    )
                }

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("now_playing_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous / Rewind",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("now_playing_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(34.dp),
                            color = Color.White,
                            strokeWidth = 3.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    enabled = source is PlaybackSource.QuranTrack,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("now_playing_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Surah",
                        tint = if (source is PlaybackSource.QuranTrack) Color.White else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = { activeSheet = NowPlayingSheet.MORE_OPTIONS },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("now_playing_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More options & Sleep Timer",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 5. Seek Bar: Thick Rounded White Progress Bar on Dark Translucent Track + Elapsed / -Remaining Time
            val duration = playerState.durationMs.coerceAtLeast(1L)
            val progressFraction = (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            val remainingMs = (playerState.durationMs - playerState.positionMs).coerceAtLeast(0L)

            ThickWhiteSeekBar(
                progress = progressFraction,
                onSeekFraction = { frac -> onSeekTo((frac * duration).toLong()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_seek_slider")
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatZeroPaddedMs(playerState.positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Text(
                    text = "-${formatZeroPaddedMs(remainingMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }

            Spacer(Modifier.height(14.dp))

            // 6. Bottom 4-Icon Utility Bar: Speaker/Volume | Arabic "ق" (Quran text) | Cast | Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { activeSheet = NowPlayingSheet.AMBIENT_MIXER },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("now_playing_util_volume")
                ) {
                    Icon(
                        imageVector = if (isAnyAmbientActive) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Ambient Mixer & Volume",
                        tint = if (isAnyAmbientActive) SakinahTeal else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(23.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { activeSheet = NowPlayingSheet.QURAN_TEXT }
                        .testTag("now_playing_util_quran"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ق",
                        fontFamily = AmiriFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                IconButton(
                    onClick = { activeSheet = NowPlayingSheet.CAST_OUTPUT },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("now_playing_util_cast")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Audio Output & Cast",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = { activeSheet = NowPlayingSheet.QUEUE_LIST },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("now_playing_util_queue")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Surah Queue",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    // --- Modal Bottom Sheets ---
    if (activeSheet != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            containerColor = MidnightSlate,
            contentColor = TextPrimary
        ) {
            when (activeSheet) {
                NowPlayingSheet.AMBIENT_MIXER -> {
                    AmbientSelectorSheetContent(
                        channels = ambientChannels,
                        customSounds = customAmbientSounds,
                        activeCustomSound = activeCustomAmbient,
                        customVolume = customAmbientVolume,
                        isMainPlaying = playerState.isPlaying,
                        onTurnOffAll = onTurnOffAllAmbient,
                        onToggleChannel = onToggleAmbient,
                        onSetChannelVolume = onSetAmbientVolume,
                        onToggleCustomSound = onToggleCustomAmbient,
                        onSetCustomVolume = onSetCustomAmbientVolume,
                        onClose = { activeSheet = null }
                    )
                }

                NowPlayingSheet.SLEEP_TIMER -> {
                    SleepTimerSheetContent(
                        sleepTimerState = sleepTimerState,
                        onSelectOption = { opt ->
                            onSelectSleepTimer(opt)
                            if (opt == SleepTimerOption.OFF) activeSheet = null
                        }
                    )
                }

                NowPlayingSheet.MORE_OPTIONS, NowPlayingSheet.SETTINGS_MENU -> {
                    val activeTrackId = (source as? PlaybackSource.QuranTrack)?.track?.trackId
                    val isDownloaded = activeTrackId != null && offlineDownloads.any { it.trackId == activeTrackId }
                    val activeProgressPct = activeTrackId?.let { downloadProgress[it] }
                    MoreAndSettingsSheetContent(
                        source = source,
                        playbackSpeed = playerState.playbackSpeed,
                        sleepTimerState = sleepTimerState,
                        backgroundVideos = backgroundVideos,
                        selectedBackgroundId = selectedBackgroundId,
                        isCurrentDownloaded = isDownloaded,
                        currentDownloadProgress = activeProgressPct,
                        onOpenSleepTimer = { activeSheet = NowPlayingSheet.SLEEP_TIMER },
                        onSetSpeed = onSetSpeed,
                        onSelectBackground = onSelectBackground,
                        onDownloadCurrentInApp = onDownloadCurrentInApp,
                        onExportCurrentToDevice = {
                            onExportCurrentToDevice()
                            activeSheet = null
                        },
                        onOpenAmbient = { activeSheet = NowPlayingSheet.AMBIENT_MIXER }
                    )
                }

                NowPlayingSheet.QURAN_TEXT -> {
                    QuranSurahOverviewSheet(source = source)
                }

                NowPlayingSheet.CAST_OUTPUT -> {
                    CastAndAudioOutputSheet()
                }

                NowPlayingSheet.QUEUE_LIST -> {
                    SurahQueueSheetContent(
                        playerState = playerState,
                        onPlayIndex = { idx ->
                            onPlayQueueIndex(idx)
                            activeSheet = null
                        }
                    )
                }

                null -> Unit
            }
        }
    }
}

@Composable
private fun ThickWhiteSeekBar(
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val clamped = progress.coerceIn(0f, 1f)

        // Dark translucent track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.24f))
        )
        // Thick rounded white active bar
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        // Subtle crisp white knob aligned on track
        val knobSizePx = with(density) { 12.dp.toPx() }
        val knobX = ((clamped * trackWidthPx) - (knobSizePx / 2f)).coerceIn(0f, (trackWidthPx - knobSizePx).coerceAtLeast(0f))
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = Offset(x = knobX + knobSizePx / 2f, y = size.height / 2f)
            )
        }
    }
}

@Composable
private fun AmbientSelectorSheetContent(
    channels: List<AmbientChannelState>,
    customSounds: List<CustomAmbientSound>,
    activeCustomSound: CustomAmbientSound?,
    customVolume: Float,
    isMainPlaying: Boolean,
    onTurnOffAll: () -> Unit,
    onToggleChannel: (AmbientChannel) -> Unit,
    onSetChannelVolume: (AmbientChannel, Float) -> Unit,
    onToggleCustomSound: (CustomAmbientSound) -> Unit,
    onSetCustomVolume: (Float) -> Unit,
    onClose: () -> Unit
) {
    val publishedCustom = remember(customSounds) { customSounds.filter { it.published } }
    val anyActive = activeCustomSound != null || channels.any { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Ambient Sound & Mixer", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    text = if (isMainPlaying) "Playing alongside recitation" else "Auto-syncs when recitation plays",
                    style = MaterialTheme.typography.bodySmall,
                    color = SakinahTeal
                )
            }
            OutlinedButton(
                onClick = {
                    onTurnOffAll()
                    onClose()
                },
                enabled = anyActive,
                border = BorderStroke(1.dp, if (anyActive) SakinahRose.copy(alpha = 0.5f) else GlassBorder)
            ) {
                Text("Off", color = if (anyActive) SakinahRose else TextSecondary)
            }
        }

        Spacer(Modifier.height(14.dp))

        Text("Built-in Soundscapes", style = MaterialTheme.typography.labelLarge, color = SakinahGold)
        Spacer(Modifier.height(8.dp))

        channels.forEach { state ->
            val icon = when (state.channel) {
                AmbientChannel.RAIN -> Icons.Rounded.WaterDrop
                AmbientChannel.OCEAN -> Icons.Rounded.Waves
                AmbientChannel.WIND -> Icons.Rounded.Air
                AmbientChannel.STREAM -> Icons.Rounded.Water
            }
            AmbientRowCard(
                icon = icon,
                title = state.channel.label,
                subtitle = state.channel.subtitle,
                enabled = state.enabled,
                volume = state.volume,
                onToggle = { onToggleChannel(state.channel) },
                onVolumeChange = { onSetChannelVolume(state.channel, it) },
                testTag = "ambient_toggle_${state.channel.name.lowercase()}"
            )
            Spacer(Modifier.height(8.dp))
        }

        if (publishedCustom.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Custom Ambient Effects", style = MaterialTheme.typography.labelLarge, color = SakinahGold)
            Spacer(Modifier.height(8.dp))
            publishedCustom.forEach { custom ->
                val isSelected = activeCustomSound?.id == custom.id
                val customIcon = remember(custom.iconName) { AmbientIconCatalog.resolveIcon(custom.iconName) }
                AmbientRowCard(
                    icon = customIcon,
                    title = custom.title,
                    subtitle = custom.fileExtension?.uppercase()?.let { "$it Audio Loop" } ?: "Custom Audio Loop",
                    enabled = isSelected,
                    volume = customVolume,
                    onToggle = { onToggleCustomSound(custom) },
                    onVolumeChange = onSetCustomVolume,
                    testTag = "custom_ambient_${custom.id}"
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AmbientRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    volume: Float,
    onToggle: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = if (enabled) 0.08f else 0.03f))
            .border(
                1.dp,
                if (enabled) SakinahTeal.copy(alpha = 0.5f) else GlassBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled) SakinahTeal else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianVoid,
                    checkedTrackColor = SakinahTeal
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
        if (enabled) {
            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                    thumbColor = SakinahGold,
                    activeTrackColor = SakinahGold,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )
        }
    }
}

@Composable
private fun SleepTimerSheetContent(
    sleepTimerState: SleepTimerUiState,
    onSelectOption: (SleepTimerOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = "Sleep Mode",
                tint = SakinahGold,
                modifier = Modifier.size(26.dp)
            )
            Column {
                Text("Sleep Mode", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    text = if (sleepTimerState.isActive) {
                        if (sleepTimerState.selectedOption == SleepTimerOption.END_OF_SURAH) {
                            "Stops Quran & ambient audio when Surah ends"
                        } else {
                            "Remaining: ${formatZeroPaddedMs(sleepTimerState.remainingMs)}"
                        }
                    } else {
                        "Smoothly pauses both Quran & ambient sound"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (sleepTimerState.isActive) SakinahGold else TextSecondary
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        SleepTimerOption.entries.forEach { option ->
            val selected = sleepTimerState.selectedOption == option
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) SakinahGold.copy(alpha = 0.18f) else GlassSurface,
                border = BorderStroke(1.dp, if (selected) SakinahGold.copy(alpha = 0.6f) else GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectOption(option) }
                    .testTag("sleep_timer_option_${option.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (option == SleepTimerOption.OFF) Icons.Rounded.Close else Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (selected) SakinahGold else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) SakinahGold else TextPrimary
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = SakinahGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreAndSettingsSheetContent(
    source: PlaybackSource,
    playbackSpeed: Float,
    sleepTimerState: SleepTimerUiState,
    backgroundVideos: List<BackgroundVideo>,
    selectedBackgroundId: String,
    isCurrentDownloaded: Boolean,
    currentDownloadProgress: Int?,
    onOpenSleepTimer: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSelectBackground: (String) -> Unit,
    onDownloadCurrentInApp: () -> Unit,
    onExportCurrentToDevice: () -> Unit,
    onOpenAmbient: () -> Unit
) {
    val strings = LocalSakinahStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(strings.settingsAndSleep, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Spacer(Modifier.height(14.dp))

        // Sleep Mode (Moon/Timer icon)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (sleepTimerState.isActive) SakinahGold.copy(alpha = 0.16f) else GlassSurface,
            border = BorderStroke(1.dp, if (sleepTimerState.isActive) SakinahGold.copy(alpha = 0.5f) else GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenSleepTimer)
                .testTag("more_menu_sleep_timer")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = strings.sleepTimerTitle, tint = SakinahGold)
                    Column {
                        Text(strings.sleepTimerTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (sleepTimerState.isActive) {
                                if (sleepTimerState.selectedOption == SleepTimerOption.END_OF_SURAH) "Active: End of Current Surah"
                                else "Active: ${formatZeroPaddedMs(sleepTimerState.remainingMs)}"
                            } else "Off • Tap to set timer",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sleepTimerState.isActive) SakinahGold else TextSecondary
                        )
                    }
                }
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = SakinahGold)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Ambient Sound Mixer shortcut
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenAmbient)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = strings.ambientMenuTitle, tint = SakinahTeal)
                Column {
                    Text(strings.ambientMenuTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(strings.ambientMixerSubtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        if (source is PlaybackSource.QuranTrack) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isCurrentDownloaded) SakinahTeal.copy(alpha = 0.14f) else GlassSurface,
                border = BorderStroke(1.dp, if (isCurrentDownloaded) SakinahTeal.copy(alpha = 0.5f) else GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !isCurrentDownloaded && currentDownloadProgress == null, onClick = onDownloadCurrentInApp)
                    .testTag("now_playing_download_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when {
                        currentDownloadProgress != null -> {
                            CircularProgressIndicator(
                                progress = { (currentDownloadProgress / 100f).coerceIn(0.05f, 1f) },
                                strokeWidth = 2.5.dp,
                                color = SakinahTeal,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        isCurrentDownloaded -> {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = strings.downloadedBadge, tint = SakinahTeal)
                        }
                        else -> {
                            Icon(Icons.Rounded.DownloadForOffline, contentDescription = strings.downloadInApp, tint = SakinahGold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                currentDownloadProgress != null -> "${strings.downloading} ($currentDownloadProgress%)"
                                isCurrentDownloaded -> strings.downloadedBadge
                                else -> strings.downloadInApp
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${source.track.surahInfo.englishName} — ${source.track.reciterName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onExportCurrentToDevice)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = strings.saveMp3ToDevice, tint = SakinahGold)
                    Text(strings.saveMp3ToDevice, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = SakinahTeal, modifier = Modifier.size(18.dp))
            Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                val selected = abs(playbackSpeed - speed) < 0.05f
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) SakinahTeal.copy(alpha = 0.22f) else GlassSurface,
                    border = BorderStroke(1.dp, if (selected) SakinahTeal else GlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSetSpeed(speed) }
                ) {
                    Text(
                        text = formatSpeedLabel(speed),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) SakinahTeal else TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }

        if (backgroundVideos.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Landscape, contentDescription = null, tint = SakinahGold, modifier = Modifier.size(18.dp))
                Text("Muted Background Scene", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Spacer(Modifier.height(8.dp))
            backgroundVideos.forEach { bg ->
                val selected = bg.id == selectedBackgroundId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) SakinahTeal.copy(alpha = 0.18f) else GlassSurface,
                    border = BorderStroke(1.dp, if (selected) SakinahTeal else GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectBackground(bg.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(bg.title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = SakinahTeal, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranSurahOverviewSheet(source: PlaybackSource) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        when (source) {
            is PlaybackSource.QuranTrack -> {
                val surah = source.track.surahInfo
                Text(
                    text = surah.arabicName,
                    style = ArabicDisplayStyle,
                    color = SakinahGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${surah.number}. ${surah.englishName} (${surah.meaning})",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${surah.revelationType} • ${surah.ayahCount} Ayahs • ${source.track.reciterName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SakinahTeal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = GlassBorder)
                Spacer(Modifier.height(16.dp))
                if (surah.number != 9) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        fontFamily = AmiriFontFamily,
                        fontSize = 24.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                }
                if (surah.number == 1) {
                    val fatihahVerses = listOf(
                        "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                        "الرَّحْمَٰنِ الرَّحِيمِ",
                        "مَالِكِ يَوْمِ الدِّينِ",
                        "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
                        "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
                        "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ"
                    )
                    fatihahVerses.forEachIndexed { idx, ayah ->
                        Text(
                            text = "$ayah ﴿${idx + 2}﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            color = TextPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )
                    }
                } else {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Listening in Focus",
                            style = MaterialTheme.typography.titleMedium,
                            color = SakinahGold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Surah ${surah.englishName} (${surah.arabicName}) contains ${surah.ayahCount} verses revealed in ${surah.revelationType}. Reflect calmly on the recitation of ${source.track.reciterName}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            is PlaybackSource.AudioStory -> {
                Text(source.episode.category, style = MaterialTheme.typography.labelLarge, color = SakinahGold)
                Spacer(Modifier.height(6.dp))
                Text(source.episode.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(source.episode.speaker, style = MaterialTheme.typography.bodyMedium, color = SakinahTeal)
                Spacer(Modifier.height(12.dp))
                Text(source.episode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun CastAndAudioOutputSheet() {
    val context = LocalContext.current
    val devices = remember(context) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text("Audio Output & Devices", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Text(
            text = "Quran recitation and ambient audio route together to your active speaker or wireless device.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(14.dp))

        devices.take(5).forEach { dev ->
            val label = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Audio"
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
                else -> "Audio Output"
            }
            val icon = when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> Icons.Rounded.BluetoothAudio
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> Icons.Rounded.Headphones
                else -> Icons.Rounded.Speaker
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = SakinahTeal)
                    Text(label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                    context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = SakinahTeal, contentColor = ObsidianVoid),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Switch Bluetooth / Cast Output")
        }
    }
}

@Composable
private fun SurahQueueSheetContent(
    playerState: PlayerUiState,
    onPlayIndex: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text("Recitation Queue (${playerState.queue.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Spacer(Modifier.height(10.dp))

        if (playerState.queue.isEmpty()) {
            Text(
                text = "Single episode playback is active.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 20.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(playerState.queue, key = { idx, t -> "${t.trackId}_$idx" }) { index, track ->
                    val isCurrent = index == playerState.queueIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) SakinahTeal.copy(alpha = 0.16f) else GlassSurface,
                        border = BorderStroke(1.dp, if (isCurrent) SakinahTeal.copy(alpha = 0.55f) else GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayIndex(index) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${track.surahInfo.number}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) SakinahTeal else SakinahGold,
                                modifier = Modifier.width(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.customTitle ?: track.surahInfo.englishName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) SakinahTeal else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.surahInfo.arabicName} • ${track.reciterName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = "Now playing", tint = SakinahTeal)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSpeedLabel(speed: Float): String {
    return when {
        abs(speed - 1.0f) < 0.05f -> "1×"
        abs(speed - 2.0f) < 0.05f -> "2×"
        abs(speed - 1.5f) < 0.05f -> "1.5×"
        else -> "${speed}×"
    }
}

/**
 * Preserved shared AmbientMixerPanel used by HomeScreen.
 */
@Composable
fun AmbientMixerPanel(
    channels: List<AmbientChannelState>,
    onToggle: (AmbientChannel) -> Unit,
    onVolumeChange: (AmbientChannel, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = palette.glassSurface
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = strings.ambientMixer,
                tint = palette.accent,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = strings.ambientMixer,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = strings.ambientSyncNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        channels.forEach { state ->
            val icon = when (state.channel) {
                AmbientChannel.RAIN -> Icons.Rounded.WaterDrop
                AmbientChannel.OCEAN -> Icons.Rounded.Waves
                AmbientChannel.WIND -> Icons.Rounded.Air
                AmbientChannel.STREAM -> Icons.Rounded.Water
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.textPrimary.copy(alpha = if (state.enabled) 0.08f else 0.03f))
                    .border(
                        1.dp,
                        if (state.enabled) palette.accent.copy(alpha = 0.45f) else palette.glassBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = state.channel.label,
                        tint = if (state.enabled) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.channel.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = state.channel.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = { onToggle(state.channel) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent,
                            checkedTrackColor = palette.accent
                        ),
                        modifier = Modifier.testTag("ambient_toggle_${state.channel.name.lowercase()}")
                    )
                }

                if (state.enabled) {
                    Slider(
                        value = state.volume,
                        onValueChange = { onVolumeChange(state.channel, it) },
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentSecondary,
                            activeTrackColor = palette.accentSecondary,
                            inactiveTrackColor = palette.textPrimary.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("ambient_volume_${state.channel.name.lowercase()}")
                    )
                }
            }
        }
    }
}

/**
 * Persistent background host mounted at app root so custom background videos stay preloaded
 * immediately upon app launch and reveal over the smooth ambient poster with a 200ms fade.
 */
@Composable
fun PersistentCinematicBackgroundHost(
    backgroundVideo: BackgroundVideo?,
    preloader: BackgroundVideoPreloader,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val videoUrl = backgroundVideo?.videoUrl?.trim().orEmpty()
    if (!isVisible && videoUrl.isEmpty()) return

    val isVideoReady by preloader.isVideoReady.collectAsStateWithLifecycle()
    val videoSize by preloader.videoSize.collectAsStateWithLifecycle()
    val latestVideoSize by androidx.compose.runtime.rememberUpdatedState(videoSize)
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val videoAlpha by animateFloatAsState(
        targetValue = if (isVisible && videoUrl.isNotEmpty() && isVideoReady) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "video_opacity_fade"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .onSizeChanged { newSize ->
                containerSize = newSize
                textureViewRef?.let { tv ->
                    applyCenterCropMatrix(
                        textureView = tv,
                        viewWidth = newSize.width,
                        viewHeight = newSize.height,
                        videoWidth = latestVideoSize.first,
                        videoHeight = latestVideoSize.second
                    )
                }
            }
    ) {
        // 1. Always-ready smooth dark ambient gradient / preset poster frame underneath when visible
        if (isVisible) {
            AmbientPosterScene(presetKey = backgroundVideo?.presetKey ?: "SANCTUARY_NIGHT")
        }

        // 2. Persistent TextureView layered above poster whenever a custom video URL is active
        if (videoUrl.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = false
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                preloader.attachSurfaceTexture(surface)
                                applyCenterCropMatrix(
                                    textureView = this@apply,
                                    viewWidth = width,
                                    viewHeight = height,
                                    videoWidth = latestVideoSize.first,
                                    videoHeight = latestVideoSize.second
                                )
                            }

                            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                                applyCenterCropMatrix(
                                    textureView = this@apply,
                                    viewWidth = width,
                                    viewHeight = height,
                                    videoWidth = latestVideoSize.first,
                                    videoHeight = latestVideoSize.second
                                )
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                preloader.detachSurfaceTexture()
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }.also { textureViewRef = it }
                },
                update = { view ->
                    textureViewRef = view
                    if (containerSize.width > 0 && containerSize.height > 0) {
                        applyCenterCropMatrix(
                            textureView = view,
                            viewWidth = containerSize.width,
                            viewHeight = containerSize.height,
                            videoWidth = latestVideoSize.first,
                            videoHeight = latestVideoSize.second
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoAlpha }
            )
        }
    }
}

@Composable
private fun AmbientPosterScene(presetKey: String) {
    val transition = rememberInfiniteTransition(label = "bg_loop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    when (presetKey) {
        "OCEAN_MIST" -> {
            Image(
                painter = painterResource(id = R.drawable.img_bg_ocean_mist),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.88f)
            )
        }
        "AURORA_FLOW" -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shiftX = sin(phase) * size.width * 0.14f
                val shiftY = sin(phase * 0.7f) * size.height * 0.08f
                drawRect(ObsidianVoid)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SakinahTeal.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.5f + shiftX, size.height * 0.32f + shiftY),
                        radius = size.width * 0.85f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SakinahIndigo.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(size.width * 0.45f - shiftX, size.height * 0.68f - shiftY),
                        radius = size.width * 0.9f
                    )
                )
            }
        }
        else -> {
            Image(
                painter = painterResource(id = R.drawable.img_hero_sanctuary),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.84f)
            )
        }
    }
}
