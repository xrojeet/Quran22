package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AmbientChannel
import com.example.data.AmbientChannelState
import com.example.data.Broadcast
import com.example.data.DefaultReciters
import com.example.data.ManualSurah
import com.example.data.Reciter
import com.example.data.StoryEpisode
import com.example.ui.components.AmbientMixerPanel
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArabicTitleStyle
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings

@Composable
fun HomeScreen(
    userDisplayName: String,
    reciters: List<Reciter>,
    manualSurahs: List<ManualSurah>,
    stories: List<StoryEpisode>,
    ambientChannels: List<AmbientChannelState>,
    activeBroadcast: Broadcast?,
    showStoriesSection: Boolean = true,
    showAmbientMixerOnHome: Boolean = true,
    onDismissBroadcast: (String) -> Unit,
    onOpenReciter: (Reciter) -> Unit,
    onPlayReciterNow: (Reciter) -> Unit,
    onSeeAllReciters: () -> Unit,
    onOpenStory: (StoryEpisode) -> Unit,
    onSeeAllStories: () -> Unit,
    onToggleAmbient: (AmbientChannel) -> Unit,
    onSetAmbientVolume: (AmbientChannel, Float) -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    val visibleReciters = reciters.filter { it.published }.sortedBy { it.orderIndex }
    val visibleStories = stories.filter { it.published }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (activeBroadcast != null) {
            item(key = "broadcast_${activeBroadcast.id}") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.accentSecondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("one_time_broadcast_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = strings.announcement,
                            tint = palette.accentSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeBroadcast.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accentSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = activeBroadcast.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                        IconButton(
                            onClick = { onDismissBroadcast(activeBroadcast.id) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("dismiss_broadcast_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.dismiss,
                                tint = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Hero Sanctuary Card
        item(key = "hero_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable {
                        visibleReciters.firstOrNull {
                            DefaultReciters.countDistinctAvailableSurahs(it, manualSurahs) > 0
                        }?.let(onPlayReciterNow)
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_sanctuary),
                    contentDescription = "Sakinah midnight sanctuary",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.90f),
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "As-salamu alaykum, ${userDisplayName.substringBefore(" ")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Find Stillness in\nQuran & Focus",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val firstPlayable = visibleReciters.firstOrNull {
                            DefaultReciters.countDistinctAvailableSurahs(it, manualSurahs) > 0
                        }
                        Button(
                            onClick = { firstPlayable?.let(onPlayReciterNow) },
                            enabled = firstPlayable != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier.testTag("home_quick_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.resumeSession, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Featured Reciters
        item(key = "featured_reciters_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.featuredReciters, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    Text(strings.curatedForReflection, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Text(
                    text = strings.seeAll,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSeeAllReciters)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("home_see_all_reciters")
                )
            }
        }

        item(key = "featured_reciters_row") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleReciters.take(8), key = { it.id }) { reciter ->
                    val count = DefaultReciters.countDistinctAvailableSurahs(reciter, manualSurahs)
                    GlassCard(
                        modifier = Modifier
                            .width(176.dp)
                            .testTag("home_reciter_card_${reciter.id}"),
                        onClick = { onOpenReciter(reciter) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        ReciterAvatar(photoUrl = reciter.photoUrl, name = reciter.name, size = 54.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = reciter.arabicName,
                            style = ArabicTitleStyle,
                            color = palette.accentSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = reciter.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$count ${strings.surahCountSuffix} • ${reciter.country}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (showAmbientMixerOnHome) {
            item(key = "home_ambient_mixer") {
                AmbientMixerPanel(
                    channels = ambientChannels,
                    onToggle = onToggleAmbient,
                    onVolumeChange = onSetAmbientVolume
                )
            }
        }

        if (showStoriesSection) {
            item(key = "stories_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.storiesTitle, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                        Text(strings.storiesSubtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    Text(
                        text = strings.seeAll,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onSeeAllStories)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("home_see_all_stories")
                    )
                }
            }

            items(visibleStories.take(3), key = { "home_story_${it.id}" }) { episode ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenStory(episode) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.accentSecondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!episode.coverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = episode.coverUrl,
                                    contentDescription = episode.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = if (episode.mediaType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.Podcasts,
                                    contentDescription = episode.mediaType,
                                    tint = palette.accentSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${episode.category} • ${episode.mediaType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                            Text(
                                text = episode.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = episode.speaker,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = strings.playNow,
                            tint = palette.accentSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReciterAvatar(
    photoUrl: String?,
    name: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalSakinahPalette.current
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "Q" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(palette.accent.copy(alpha = 0.28f), palette.accentSecondary.copy(alpha = 0.25f)))),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
        }
    }
}
