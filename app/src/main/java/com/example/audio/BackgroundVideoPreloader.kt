package com.example.audio

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Keeps the active muted custom background video preloaded and ready on a persistent TextureView
 * surface so playback starts synchronously with zero delay when a Surah or Now Playing starts.
 */
class BackgroundVideoPreloader(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var currentSurface: Surface? = null
    private var prepareJob: Job? = null
    private var currentUrl: String = ""
    private var isPrepared: Boolean = false
    private var wantsPlay: Boolean = true
    private var autoPlayEnabled: Boolean = true

    private val _isVideoReady = MutableStateFlow(false)
    val isVideoReady: StateFlow<Boolean> = _isVideoReady.asStateFlow()

    private val _videoSize = MutableStateFlow(0 to 0)
    val videoSize: StateFlow<Pair<Int, Int>> = _videoSize.asStateFlow()

    fun setAutoPlayEnabled(enabled: Boolean) {
        autoPlayEnabled = enabled
        if (enabled) {
            wantsPlay = true
            if (isPrepared) startPreparedPlayerSafely()
        } else {
            pause()
        }
    }

    fun preloadVideo(videoUrl: String) {
        val cleanUrl = videoUrl.trim()
        if (cleanUrl.isEmpty()) {
            clearVideo()
            return
        }
        if (cleanUrl == currentUrl && mediaPlayer != null) {
            if (isPrepared && (wantsPlay || autoPlayEnabled)) {
                startPreparedPlayerSafely()
            }
            return
        }

        prepareJob?.cancel()
        releaseMediaPlayerOnly()

        currentUrl = cleanUrl
        isPrepared = false
        wantsPlay = autoPlayEnabled
        _isVideoReady.value = false
        _videoSize.value = 0 to 0

        val mp = try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                currentSurface?.let { surface ->
                    if (surface.isValid) {
                        try {
                            setSurface(surface)
                        } catch (_: Throwable) {
                        }
                    }
                }
                setOnVideoSizeChangedListener { _, width, height ->
                    if (width > 0 && height > 0) {
                        _videoSize.value = width to height
                    }
                }
                setOnInfoListener { _, what, _ ->
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                        _isVideoReady.value = true
                    }
                    false
                }
                setOnSeekCompleteListener {
                    if (currentUrl == cleanUrl) {
                        _isVideoReady.value = true
                    }
                }
                setOnPreparedListener { prepared ->
                    if (currentUrl != cleanUrl || mediaPlayer !== prepared) return@setOnPreparedListener
                    isPrepared = true
                    try {
                        prepared.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                    } catch (_: Throwable) {
                    }
                    try {
                        prepared.isLooping = true
                        prepared.setVolume(0f, 0f)
                        prepared.seekTo(0)
                    } catch (_: Throwable) {
                    }
                    _isVideoReady.value = true
                    if (wantsPlay || autoPlayEnabled) {
                        startPreparedPlayerSafely()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (currentUrl == cleanUrl) {
                        isPrepared = false
                        _isVideoReady.value = false
                    }
                    true
                }
            }
        } catch (_: Throwable) {
            isPrepared = false
            _isVideoReady.value = false
            return
        }

        mediaPlayer = mp

        prepareJob = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (mediaPlayer !== mp || currentUrl != cleanUrl) return@withContext
                    if (cleanUrl.startsWith("content://") || cleanUrl.startsWith("file://")) {
                        mp.setDataSource(appContext, Uri.parse(cleanUrl))
                    } else {
                        mp.setDataSource(cleanUrl)
                    }
                    if (mediaPlayer !== mp || currentUrl != cleanUrl) return@withContext
                    mp.prepareAsync()
                }
            } catch (_: Throwable) {
                if (currentUrl == cleanUrl) {
                    isPrepared = false
                    _isVideoReady.value = false
                }
                if (mediaPlayer === mp) {
                    releaseMediaPlayerOnly()
                }
            }
        }
    }

    fun attachSurfaceTexture(surfaceTexture: SurfaceTexture) {
        try {
            currentSurface?.release()
        } catch (_: Throwable) {
        }
        val surface = try {
            Surface(surfaceTexture)
        } catch (_: Throwable) {
            currentSurface = null
            return
        }
        currentSurface = surface
        try {
            if (surface.isValid) {
                mediaPlayer?.setSurface(surface)
            }
            if (isPrepared && wantsPlay) {
                startPreparedPlayerSafely()
            } else if (isPrepared) {
                mediaPlayer?.seekTo(0)
            }
        } catch (_: Throwable) {
        }
    }

    fun detachSurfaceTexture() {
        try {
            mediaPlayer?.setSurface(null)
        } catch (_: Throwable) {
        }
        try {
            currentSurface?.release()
        } catch (_: Throwable) {
        }
        currentSurface = null
    }

    /**
     * Triggers playback synchronously inside the Surah/story play handler for zero-lag start.
     */
    fun playSynchronously() {
        wantsPlay = true
        if (isPrepared) {
            startPreparedPlayerSafely()
        }
    }

    fun pause() {
        wantsPlay = false
        val mp = mediaPlayer ?: return
        try {
            if (isPrepared && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Throwable) {
        }
    }

    private fun startPreparedPlayerSafely() {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        try {
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            if (!mp.isPlaying) {
                mp.start()
            }
            _isVideoReady.value = true
        } catch (_: Throwable) {
        }
    }

    private fun clearVideo() {
        prepareJob?.cancel()
        currentUrl = ""
        isPrepared = false
        _isVideoReady.value = false
        _videoSize.value = 0 to 0
        releaseMediaPlayerOnly()
    }

    private fun releaseMediaPlayerOnly() {
        try {
            mediaPlayer?.reset()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
        }
    }

    fun release() {
        clearVideo()
        try {
            currentSurface?.release()
        } catch (_: Throwable) {
        }
        currentSurface = null
    }
}

fun applyCenterCropMatrix(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int
) {
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    try {
        val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
        val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
        val (scaleX, scaleY) = if (videoAspect > viewAspect) {
            (videoAspect / viewAspect) to 1f
        } else {
            1f to (viewAspect / videoAspect)
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        }
        textureView.setTransform(matrix)
    } catch (_: Throwable) {
    }
}
