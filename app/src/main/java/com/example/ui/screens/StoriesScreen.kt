package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StoryEpisode
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings

@Composable
fun StoriesScreen(
    stories: List<StoryEpisode>,
    onPlayAudioStory: (StoryEpisode) -> Unit,
    onOpenVideoStory: (StoryEpisode) -> Unit,
    bottomContentPadding: Dp
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    val published = remember(stories) { stories.filter { it.published } }
    val categories = remember(published) {
        listOf("All") + published.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = remember(published, selectedCategory) {
        if (selectedCategory == "All") published
        else published.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Text(strings.storiesTitle, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Text(
            text = strings.storiesSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { category ->
                val selected = category == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = category },
                    label = { Text(if (category == "All") strings.allLabel else category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.2f),
                        selectedLabelColor = palette.accent,
                        containerColor = palette.glassSurface,
                        labelColor = palette.textSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.glassBorder,
                        selectedBorderColor = palette.accent.copy(alpha = 0.6f)
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.noEpisodesYet,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.id }) { episode ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_card_${episode.id}"),
                        onClick = {
                            if (episode.mediaType == "VIDEO") onOpenVideoStory(episode)
                            else onPlayAudioStory(episode)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            if (!episode.coverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = episode.coverUrl,
                                    contentDescription = episode.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_story_cover),
                                    contentDescription = episode.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.bgTop.copy(alpha = 0.84f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (episode.mediaType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.Podcasts,
                                        contentDescription = null,
                                        tint = if (episode.mediaType == "VIDEO") palette.accentSecondary else palette.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${episode.mediaType} • ${episode.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = episode.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = listOfNotNull(episode.speaker, episode.durationLabel).joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accent
                        )
                        if (episode.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = episode.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (episode.mediaType == "VIDEO") onOpenVideoStory(episode)
                                else onPlayAudioStory(episode)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (episode.mediaType == "VIDEO") palette.accentSecondary else palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (episode.mediaType == "VIDEO") "Watch Video Episode" else "Listen to Episode")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoStoryPlayerScreen(
    episode: StoryEpisode,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalSakinahPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgTop)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("video_player_close")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Stories",
                        tint = palette.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = episode.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSecondary
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.bgTop)
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.parse(episode.mediaUrl))
                            setOnPreparedListener { mp ->
                                mp.setVolume(1f, 1f)
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(18.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(episode.title, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(episode.speaker, style = MaterialTheme.typography.titleMedium, color = palette.accent)
                if (episode.description.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(episode.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
        }
    }
}
