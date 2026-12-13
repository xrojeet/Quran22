package com.example.audio

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.PlayableSurahTrack
import com.example.data.PlaybackSource
import com.example.data.PlayerUiState
import com.example.data.StoryEpisode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SakinahPlayerController(
    private val context: Context,
    private val onRequestNextReciterQueue: (currentReciterId: String) -> List<PlayableSurahTrack>,
    private val onResolveOfflineTrackUri: (trackId: String) -> String? = { null },
    private val onMainPlaybackActiveChanged: (Boolean) -> Unit = {},
    private val onShouldStopAtTrackCompletion: () -> Boolean = { false },
    private val onSleepEndOfSurahStopped: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var currentSpeed: Float = 1.0f
    private var volumeScale: Float = 1.0f

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    fun playQuranQueue(
        tracks: List<PlayableSurahTrack>,
        startIndex: Int = 0,
        preserveAmbientOnAdvance: Boolean = false
    ) {
        if (tracks.isEmpty()) {
            onMainPlaybackActiveChanged(false)
            _uiState.value = _uiState.value.copy(
                errorMessage = "No playable Surahs are configured for this reciter yet."
            )
            return
        }
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val track = tracks[safeIndex]
        val resolvedSource = onResolveOfflineTrackUri(track.trackId) ?: track.audioUrl
        volumeScale = 1.0f
        if (!preserveAmbientOnAdvance) {
            onMainPlaybackActiveChanged(false)
        }
        _uiState.value = PlayerUiState(
            currentSource = PlaybackSource.QuranTrack(track),
            isPlaying = false,
            isBuffering = true,
            positionMs = 0L,
            durationMs = 0L,
            playbackSpeed = currentSpeed,
            errorMessage = null,
            queue = tracks,
            queueIndex = safeIndex
        )
        startMediaPlayer(resolvedSource)
    }

    fun playAudioStory(episode: StoryEpisode) {
        if (episode.mediaUrl.isBlank()) {
            onMainPlaybackActiveChanged(false)
            _uiState.value = _uiState.value.copy(errorMessage = "Audio source unavailable for this episode.")
            return
        }
        volumeScale = 1.0f
        onMainPlaybackActiveChanged(false)
        _uiState.value = PlayerUiState(
            currentSource = PlaybackSource.AudioStory(episode),
            isPlaying = false,
            isBuffering = true,
            positionMs = 0L,
            durationMs = 0L,
            playbackSpeed = currentSpeed,
            errorMessage = null,
            queue = emptyList(),
            queueIndex = -1
        )
        startMediaPlayer(episode.mediaUrl)
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
                onMainPlaybackActiveChanged(false)
                _uiState.value = _uiState.value.copy(isPlaying = false)
            } else {
                volumeScale = 1.0f
                player.setVolume(1.0f, 1.0f)
                player.start()
                applySpeedIfPlaying(player, currentSpeed)
                onMainPlaybackActiveChanged(true)
                _uiState.value = _uiState.value.copy(isPlaying = true, errorMessage = null)
            }
        } catch (e: Exception) {
            onMainPlaybackActiveChanged(false)
            _uiState.value = _uiState.value.copy(
                isPlaying = false,
                errorMessage = "Unable to toggle playback: ${e.localizedMessage ?: "Player error"}"
            )
        }
    }

    fun pauseIfPlaying() {
        val player = mediaPlayer
        try {
            if (player != null && player.isPlaying) {
                player.pause()
            }
        } catch (_: Exception) {
        } finally {
            onMainPlaybackActiveChanged(false)
            _uiState.value = _uiState.value.copy(isPlaying = false, isBuffering = false)
        }
    }

    fun setVolumeScale(scale: Float) {
        volumeScale = scale.coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(volumeScale, volumeScale)
        } catch (_: Exception) {
        }
    }

    fun cyclePlaybackSpeed() {
        val options = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
        val idx = options.indexOfFirst { kotlin.math.abs(it - currentSpeed) < 0.05f }
        val next = options[(idx + 1) % options.size]
        setPlaybackSpeed(next)
    }

    fun setPlaybackSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.5f, 2.5f)
        _uiState.value = _uiState.value.copy(playbackSpeed = currentSpeed)
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                applySpeedIfPlaying(player, currentSpeed)
            }
        } catch (_: Exception) {
        }
    }

    private fun applySpeedIfPlaying(player: MediaPlayer, speed: Float) {
        try {
            if (kotlin.math.abs(speed - 1.0f) > 0.01f || kotlin.math.abs(player.playbackParams.speed - 1.0f) > 0.01f) {
                player.playbackParams = player.playbackParams.setSpeed(speed)
            }
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        try {
            val target = positionMs.coerceIn(0L, (_uiState.value.durationMs).coerceAtLeast(0L)).toInt()
            player.seekTo(target)
            _uiState.value = _uiState.value.copy(positionMs = target.toLong())
        } catch (_: Exception) {
        }
    }

    fun skipNext(fromCompletion: Boolean = false) {
        val state = _uiState.value
        val current = state.currentSource as? PlaybackSource.QuranTrack ?: return
        val queue = state.queue
        if (queue.isEmpty()) return

        if (state.queueIndex + 1 < queue.size) {
            playQuranQueue(queue, state.queueIndex + 1, preserveAmbientOnAdvance = fromCompletion && state.isPlaying)
        } else {
            val nextReciterQueue = onRequestNextReciterQueue(current.track.reciterId)
            if (nextReciterQueue.isNotEmpty()) {
                playQuranQueue(nextReciterQueue, 0, preserveAmbientOnAdvance = fromCompletion && state.isPlaying)
            } else {
                stopPlayback()
            }
        }
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val queue = state.queue
        if (queue.isNotEmpty() && state.queueIndex > 0) {
            playQuranQueue(queue, state.queueIndex - 1)
        } else {
            seekTo(0L)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun stopPlayback() {
        progressJob?.cancel()
        progressJob = null
        releasePlayer()
        onMainPlaybackActiveChanged(false)
        _uiState.value = PlayerUiState(playbackSpeed = currentSpeed)
    }

    private fun startMediaPlayer(urlOrUri: String) {
        progressJob?.cancel()
        releasePlayer()

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setOnPreparedListener { mp ->
                mp.setVolume(volumeScale, volumeScale)
                mp.start()
                applySpeedIfPlaying(mp, currentSpeed)
                onMainPlaybackActiveChanged(true)
                _uiState.value = _uiState.value.copy(
                    isPlaying = true,
                    isBuffering = false,
                    durationMs = mp.duration.toLong().coerceAtLeast(0L),
                    playbackSpeed = currentSpeed,
                    errorMessage = null
                )
                startProgressLoop()
            }
            setOnCompletionListener {
                val state = _uiState.value
                if (onShouldStopAtTrackCompletion()) {
                    onMainPlaybackActiveChanged(false)
                    _uiState.value = state.copy(
                        isPlaying = false,
                        isBuffering = false,
                        positionMs = state.durationMs
                    )
                    onSleepEndOfSurahStopped()
                } else if (state.currentSource is PlaybackSource.QuranTrack) {
                    skipNext(fromCompletion = true)
                } else {
                    onMainPlaybackActiveChanged(false)
                    _uiState.value = state.copy(
                        isPlaying = false,
                        isBuffering = false,
                        positionMs = state.durationMs
                    )
                }
            }
            setOnErrorListener { _, what, extra ->
                onMainPlaybackActiveChanged(false)
                _uiState.value = _uiState.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Audio stream error ($what/$extra). Check your connection or try another Surah."
                )
                true
            }
        }

        mediaPlayer = player

        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (urlOrUri.startsWith("content://") || urlOrUri.startsWith("file://")) {
                        player.setDataSource(appContext, Uri.parse(urlOrUri))
                    } else {
                        player.setDataSource(urlOrUri)
                    }
                    player.prepareAsync()
                }
            } catch (e: Exception) {
                onMainPlaybackActiveChanged(false)
                _uiState.value = _uiState.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Could not load audio: ${e.localizedMessage ?: "Invalid source"}"
                )
            }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null) {
                    try {
                        val playing = player.isPlaying
                        val pos = player.currentPosition.toLong().coerceAtLeast(0L)
                        val dur = player.duration.toLong().coerceAtLeast(0L)
                        _uiState.value = _uiState.value.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = playing
                        )
                    } catch (_: Exception) {
                    }
                }
                delay(400L)
            }
        }
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    /**
     * Downloads a single Quran Surah MP3 directly to the device's Downloads folder.
     */
    suspend fun downloadSurahMp3(track: PlayableSurahTrack): Result<String> = withContext(Dispatchers.IO) {
        try {
            val safeReciter = track.reciterName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val safeSurah = track.surahInfo.englishName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val numPadded = track.surahInfo.number.toString().padStart(3, '0')
            val fileName = "${safeReciter}_${numPadded}_${safeSurah}.mp3"

            if (track.audioUrl.startsWith("http://") || track.audioUrl.startsWith("https://")) {
                val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val request = DownloadManager.Request(Uri.parse(track.audioUrl))
                    .setTitle("${track.surahInfo.englishName} — ${track.reciterName}")
                    .setDescription("Downloading Sakinah Quran Surah MP3")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Sakinah/$fileName")
                    .setAllowedOverMetered(true)
                    .setAllowedOverRoaming(true)
                dm.enqueue(request)
                Result.success("Downloading $fileName to Downloads/Sakinah/")
            } else {
                val sourceUri = Uri.parse(track.audioUrl)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Sakinah")
                    }
                    val resolver = appContext.contentResolver
                    val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Unable to create download file"))
                    resolver.openInputStream(sourceUri)?.use { input ->
                        resolver.openOutputStream(destUri)?.use { output ->
                            input.copyTo(output)
                        }
                    } ?: return@withContext Result.failure(IllegalStateException("Unable to read audio source"))
                    Result.success("Saved $fileName to Downloads/Sakinah/")
                } else {
                    Result.failure(IllegalStateException("Local URI export requires Android 10 or newer"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun release() {
        progressJob?.cancel()
        releasePlayer()
        onMainPlaybackActiveChanged(false)
    }
}
