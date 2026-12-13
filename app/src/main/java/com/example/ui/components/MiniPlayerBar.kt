package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AmbientChannelState
import com.example.data.PlaybackSource
import com.example.data.PlayerUiState
import com.example.data.SleepTimerOption
import com.example.data.SleepTimerUiState
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    ambientChannels: List<AmbientChannelState>,
    hasCustomAmbientActive: Boolean = false,
    sleepTimerState: SleepTimerUiState = SleepTimerUiState(),
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenReciterSwitcher: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    val source = playerState.currentSource ?: return
    val activeAmbientCount = ambientChannels.count { it.enabled } + if (hasCustomAmbientActive) 1 else 0

    val title = when (source) {
        is PlaybackSource.QuranTrack -> {
            source.track.customTitle ?: "${source.track.surahInfo.number}. ${source.track.surahInfo.englishName}"
        }
        is PlaybackSource.AudioStory -> source.episode.title
    }

    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(20.dp),
        color = palette.glassSurfaceElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.glassBorderAccent),
        tonalElevation = 8.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.25f),
                                    palette.accentSecondary.copy(alpha = 0.2f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Now playing indicator",
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (source) {
                            is PlaybackSource.QuranTrack -> {
                                ClickableReciterButton(
                                    reciterName = source.track.reciterName,
                                    textColor = palette.textSecondary,
                                    fontSize = 12.sp,
                                    chevronSizeDp = 16,
                                    onClick = onOpenReciterSwitcher,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .testTag("mini_player_reciter_switcher_button")
                                )
                            }
                            is PlaybackSource.AudioStory -> {
                                Text(
                                    text = "${source.episode.speaker} • ${source.episode.category}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                        if (activeAmbientCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = palette.accent.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = "Ambient active",
                                        tint = palette.accent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = "$activeAmbientCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                        if (sleepTimerState.isActive) {
                            Surface(
                                shape = CircleShape,
                                color = palette.accentSecondary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Sleep timer active",
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = if (sleepTimerState.selectedOption == SleepTimerOption.END_OF_SURAH) "End"
                                        else formatZeroPaddedMs(sleepTimerState.remainingMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                if (playerState.isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(22.dp),
                        strokeWidth = 2.dp,
                        color = palette.accent
                    )
                } else {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_player_play_pause")
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) strings.pauseLabel else strings.playNow,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                if (source is PlaybackSource.QuranTrack) {
                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next Surah",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = palette.accent,
                trackColor = palette.bgTop.copy(alpha = 0.5f)
            )
        }
    }
}
