package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.DefaultReciters
import com.example.data.ManualSurah
import com.example.data.Reciter
import com.example.data.SurahInfo
import com.example.ui.screens.ReciterAvatar
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings

@Composable
fun ClickableReciterButton(
    reciterName: String,
    textColor: Color,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chevronSizeDp: Int = 18
) {
    val palette = LocalSakinahPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isHovered) palette.accent.copy(alpha = 0.22f) else palette.textPrimary.copy(alpha = 0.10f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isHovered) palette.accent.copy(alpha = 0.65f) else palette.textPrimary.copy(alpha = 0.18f)
        ),
        modifier = modifier
            .zIndex(20f)
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .hoverable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.accent),
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = reciterName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isHovered) palette.accent else textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Select reciter",
                tint = if (isHovered) palette.accent else textColor.copy(alpha = 0.92f),
                modifier = Modifier.size(chevronSizeDp.dp)
            )
        }
    }
}

@Composable
fun QuickReciterSwitcherDialog(
    reciters: List<Reciter>,
    manualSurahs: List<ManualSurah>,
    isAdmin: Boolean,
    activeReciterId: String,
    currentSurah: SurahInfo,
    onSelectReciter: (Reciter) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    val visibleReciters = remember(reciters, isAdmin) {
        reciters.filter { it.published || isAdmin }.sortedBy { it.orderIndex }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.glassSurfaceElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, palette.glassBorderAccent),
                tonalElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .heightIn(max = 560.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("quick_reciter_switcher_modal")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.selectReciterTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${currentSurah.number}. ${currentSurah.englishName} • ${strings.selectReciterSubtitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("quick_reciter_switcher_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeLabel,
                                tint = palette.textSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleReciters, key = { it.id }) { reciter ->
                            val isActive = reciter.id == activeReciterId
                            val playableTracks = remember(reciter, manualSurahs) {
                                DefaultReciters.resolvePlayableTracks(reciter, manualSurahs)
                            }
                            val hasCurrentSurah = remember(playableTracks, currentSurah.number) {
                                playableTracks.any { it.surahInfo.number == currentSurah.number }
                            }
                            val interactionSource = remember { MutableInteractionSource() }
                            val isHovered by interactionSource.collectIsHoveredAsState()

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isActive -> palette.accent.copy(alpha = 0.18f)
                                    isHovered -> palette.textPrimary.copy(alpha = 0.08f)
                                    else -> palette.textPrimary.copy(alpha = 0.04f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isActive -> palette.accent.copy(alpha = 0.65f)
                                        isHovered -> palette.textPrimary.copy(alpha = 0.25f)
                                        else -> palette.glassBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .hoverable(interactionSource)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = androidx.compose.material3.ripple(color = palette.accent)
                                    ) {
                                        onSelectReciter(reciter)
                                    }
                                    .testTag("quick_reciter_option_${reciter.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReciterAvatar(
                                        photoUrl = reciter.photoUrl,
                                        name = reciter.name,
                                        size = 44.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reciter.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                            color = if (isActive) palette.accent else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (reciter.arabicName.isNotBlank()) {
                                                Text(
                                                    text = reciter.arabicName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.accentSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                            Text(
                                                text = if (hasCurrentSurah) "${playableTracks.size} ${strings.surahCountSuffix}" else "Surah ${currentSurah.number} unavailable",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (isActive) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Active reciter",
                                                tint = palette.accent,
                                                modifier = Modifier.size(18.dp)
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
    }
}
