package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientSoundEngine
import com.example.audio.BackgroundVideoPreloader
import com.example.audio.OfflineDownloadsManager
import com.example.audio.SakinahPlayerController
import com.example.data.AdminUploadLog
import com.example.data.AmbientChannel
import com.example.data.AmbientChannelState
import com.example.data.AppCustomizationSettings
import com.example.data.AppLanguage
import com.example.data.BackgroundVideo
import com.example.data.Broadcast
import com.example.data.CustomAmbientSound
import com.example.data.DefaultReciters
import com.example.data.DownloadedSurahRecord
import com.example.data.ManualSurah
import com.example.data.PlayableSurahTrack
import com.example.data.PlayerUiState
import com.example.data.Reciter
import com.example.data.SakinahRepository
import com.example.data.SakinahThemeMode
import com.example.data.SleepTimerOption
import com.example.data.SleepTimerUiState
import com.example.data.StoryEpisode
import com.example.data.SurahCatalog
import com.example.data.UserFavorite
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SakinahTab(val label: String) {
    HOME("Home"),
    RECITERS("Reciters"),
    DOWNLOADS("Offline"),
    STORIES("Stories & Talks"),
    FAVORITES("Favorites"),
    SETTINGS("Settings"),
    ADMIN("Admin Portal")
}

@OptIn(ExperimentalCoroutinesApi::class)
class SakinahViewModel(
    private val repository: SakinahRepository,
    appContext: Context,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        repository.isPrimaryAdminEmail(firebaseUser.email) && firebaseUser.isEmailVerified
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val ambientEngine = AmbientSoundEngine(appContext)
    val backgroundVideoPreloader = BackgroundVideoPreloader(appContext)
    val offlineDownloadsManager = OfflineDownloadsManager(appContext)

    private val _sleepTimerState = MutableStateFlow(SleepTimerUiState())
    val sleepTimerState: StateFlow<SleepTimerUiState> = _sleepTimerState.asStateFlow()
    private var sleepTimerJob: Job? = null

    val playerController: SakinahPlayerController = SakinahPlayerController(
        context = appContext,
        onRequestNextReciterQueue = { currentReciterId ->
            findNextReciterQueue(currentReciterId)
        },
        onResolveOfflineTrackUri = { trackId ->
            offlineDownloadsManager.getLocalUriIfAvailable(trackId)
        },
        onMainPlaybackActiveChanged = { active ->
            ambientEngine.setMainPlaybackActive(active)
        },
        onShouldStopAtTrackCompletion = {
            _sleepTimerState.value.selectedOption == SleepTimerOption.END_OF_SURAH
        },
        onSleepEndOfSurahStopped = {
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            _sleepTimerState.value = SleepTimerUiState()
            ambientEngine.setFadeMultiplier(1f)
            playerController.setVolumeScale(1f)
            _toastMessages.tryEmit("Sleep timer finished (End of Surah) — playback paused")
        }
    )

    val playerState: StateFlow<PlayerUiState> = playerController.uiState
    val ambientChannels: StateFlow<List<AmbientChannelState>> = ambientEngine.channels
    val activeCustomAmbientSound: StateFlow<CustomAmbientSound?> = ambientEngine.activeCustomSound
    val customAmbientVolume: StateFlow<Float> = ambientEngine.customVolume
    val offlineDownloads: StateFlow<List<DownloadedSurahRecord>> = offlineDownloadsManager.downloads
    val downloadProgress: StateFlow<Map<String, Int>> = offlineDownloadsManager.activeProgress

    val appCustomization: StateFlow<AppCustomizationSettings> = repository.observeAppCustomization()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppCustomizationSettings())

    val activeTheme: StateFlow<SakinahThemeMode> = combine(
        repository.observeUserThemeId(),
        appCustomization
    ) { userOverrideId, globalConfig ->
        SakinahThemeMode.fromId(userOverrideId ?: globalConfig.defaultThemeId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SakinahThemeMode.MIDNIGHT_OBSIDIAN)

    val activeLanguage: StateFlow<AppLanguage> = combine(
        repository.observeUserLanguageCode(),
        appCustomization
    ) { userLangCode, globalConfig ->
        AppLanguage.fromCode(userLangCode ?: globalConfig.defaultLanguageCode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.ENGLISH)

    val reciters: StateFlow<List<Reciter>> = _isAdmin
        .flatMapLatest { admin -> repository.observeReciters(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultReciters.seededReciters)

    val manualSurahs: StateFlow<List<ManualSurah>> = _isAdmin
        .flatMapLatest { admin -> repository.observeManualSurahs(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val stories: StateFlow<List<StoryEpisode>> = _isAdmin
        .flatMapLatest { admin -> repository.observeStories(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultReciters.seededStories)

    val backgroundVideos: StateFlow<List<BackgroundVideo>> = _isAdmin
        .flatMapLatest { admin -> repository.observeBackgroundVideos(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultReciters.seededBackgroundVideos)

    val customAmbientSounds: StateFlow<List<CustomAmbientSound>> = _isAdmin
        .flatMapLatest { admin -> repository.observeCustomAmbientSounds(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val broadcasts: StateFlow<List<Broadcast>> = _isAdmin
        .flatMapLatest { admin -> repository.observeBroadcasts(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favorites: StateFlow<List<UserFavorite>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val seenBroadcastIds: StateFlow<Set<String>> = repository.observeSeenBroadcastIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val uploadLogs: StateFlow<List<AdminUploadLog>> = _isAdmin
        .flatMapLatest { admin -> repository.observeUploadLogs(admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedBackgroundId: StateFlow<String> = repository.observeSelectedBackgroundId()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "bg_preset_sanctuary")

    val activeBroadcast: StateFlow<Broadcast?> = combine(broadcasts, seenBroadcastIds) { list, seen ->
        list.firstOrNull { it.published && it.id.isNotBlank() && it.id !in seen }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _selectedTab = MutableStateFlow(SakinahTab.HOME)
    val selectedTab: StateFlow<SakinahTab> = _selectedTab.asStateFlow()

    private val _openedReciterId = MutableStateFlow<String?>(null)
    val openedReciterId: StateFlow<String?> = _openedReciterId.asStateFlow()

    private val _isNowPlayingExpanded = MutableStateFlow(false)
    val isNowPlayingExpanded: StateFlow<Boolean> = _isNowPlayingExpanded.asStateFlow()

    private val _isReciterSwitcherOpen = MutableStateFlow(false)
    val isReciterSwitcherOpen: StateFlow<Boolean> = _isReciterSwitcherOpen.asStateFlow()

    private val _activeVideoStory = MutableStateFlow<StoryEpisode?>(null)
    val activeVideoStory: StateFlow<StoryEpisode?> = _activeVideoStory.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            try {
                val adminVerified = repository.ensureUserProfileAndCheckAdmin(firebaseUser)
                _isAdmin.value = adminVerified
                if (adminVerified) {
                    repository.seedCatalogIfEmptyAsAdmin()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch {
            try {
                customAmbientSounds.collect { sounds ->
                    ambientEngine.syncCustomCatalog(sounds)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch {
            try {
                appCustomization.collect { cfg ->
                    backgroundVideoPreloader.setAutoPlayEnabled(cfg.autoPlayBackgroundVideo)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
        viewModelScope.launch {
            try {
                combine(backgroundVideos, selectedBackgroundId) { videos, selectedId ->
                    val active = videos.firstOrNull { it.id == selectedId } ?: videos.firstOrNull()
                    active?.videoUrl?.trim().orEmpty()
                }.collect { url ->
                    backgroundVideoPreloader.preloadVideo(url)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    fun selectTab(tab: SakinahTab) {
        if (tab == SakinahTab.ADMIN && !_isAdmin.value) return
        _selectedTab.value = tab
        _openedReciterId.value = null
    }

    fun openReciterProfile(reciterId: String) {
        _openedReciterId.value = reciterId
    }

    fun closeReciterProfile() {
        _openedReciterId.value = null
    }

    fun expandNowPlaying() {
        if (playerState.value.currentSource != null) {
            _isNowPlayingExpanded.value = true
            backgroundVideoPreloader.playSynchronously()
        }
    }

    fun collapseNowPlaying() {
        _isNowPlayingExpanded.value = false
        if (!appCustomization.value.autoPlayBackgroundVideo) {
            backgroundVideoPreloader.pause()
        }
    }

    fun openReciterSwitcher() {
        if (playerState.value.currentSource is com.example.data.PlaybackSource.QuranTrack) {
            _isReciterSwitcherOpen.value = true
        }
    }

    fun closeReciterSwitcher() {
        _isReciterSwitcherOpen.value = false
    }

    fun switchReciterForCurrentSurah(reciter: Reciter) {
        val currentTrack = (playerState.value.currentSource as? com.example.data.PlaybackSource.QuranTrack)?.track ?: return
        if (currentTrack.reciterId == reciter.id) {
            _isReciterSwitcherOpen.value = false
            return
        }

        val queue = playableTracksForReciter(reciter)
        if (queue.isEmpty()) {
            _toastMessages.tryEmit("${reciter.name} currently has 0 playable Surahs.")
            return
        }

        val currentSurahNumber = currentTrack.surahInfo.number
        val matchingIndex = queue.indexOfFirst { it.surahInfo.number == currentSurahNumber }
        if (matchingIndex == -1) {
            _toastMessages.tryEmit("${currentTrack.surahInfo.englishName} is not available for ${reciter.name}.")
            return
        }

        val keepAmbient = ambientChannels.value.any { it.enabled } || activeCustomAmbientSound.value != null
        _isReciterSwitcherOpen.value = false
        backgroundVideoPreloader.playSynchronously()
        playerController.playQuranQueue(
            tracks = queue,
            startIndex = matchingIndex,
            preserveAmbientOnAdvance = keepAmbient
        )
    }

    fun togglePlayPauseSynced() {
        val willStart = !playerState.value.isPlaying
        if (willStart) {
            backgroundVideoPreloader.playSynchronously()
        }
        playerController.togglePlayPause()
    }

    fun openVideoStory(episode: StoryEpisode) {
        playerController.pauseIfPlaying()
        backgroundVideoPreloader.pause()
        _activeVideoStory.value = episode
    }

    fun closeVideoStory() {
        _activeVideoStory.value = null
        if (appCustomization.value.autoPlayBackgroundVideo) {
            backgroundVideoPreloader.playSynchronously()
        }
    }

    fun playableTracksForReciter(reciter: Reciter): List<PlayableSurahTrack> =
        DefaultReciters.resolvePlayableTracks(reciter, manualSurahs.value)

    fun surahCountForReciter(reciter: Reciter): Int =
        DefaultReciters.countDistinctAvailableSurahs(reciter, manualSurahs.value)

    fun playReciterSurah(reciter: Reciter, startTrackIndex: Int = 0) {
        val queue = playableTracksForReciter(reciter)
        if (queue.isEmpty()) {
            _toastMessages.tryEmit("${reciter.name} currently has 0 playable Surahs.")
            return
        }
        backgroundVideoPreloader.playSynchronously()
        playerController.playQuranQueue(queue, startTrackIndex)
    }

    fun playOfflineRecord(record: DownloadedSurahRecord) {
        val reciter = reciters.value.firstOrNull { it.id == record.reciterId }
        val surahInfo = SurahCatalog.getByNumber(record.surahNumber)
        val offlineTrack = PlayableSurahTrack(
            trackId = record.trackId,
            reciterId = record.reciterId,
            reciterName = record.reciterName,
            reciterArabicName = record.reciterArabicName,
            surahInfo = surahInfo,
            audioUrl = android.net.Uri.fromFile(java.io.File(record.localFilePath)).toString(),
            customTitle = record.customTitle
        )
        val allOfflineTracks = offlineDownloads.value.map { r ->
            PlayableSurahTrack(
                trackId = r.trackId,
                reciterId = r.reciterId,
                reciterName = r.reciterName,
                reciterArabicName = r.reciterArabicName,
                surahInfo = SurahCatalog.getByNumber(r.surahNumber),
                audioUrl = android.net.Uri.fromFile(java.io.File(r.localFilePath)).toString(),
                customTitle = r.customTitle
            )
        }.ifEmpty { listOf(offlineTrack) }
        val idx = allOfflineTracks.indexOfFirst { it.trackId == record.trackId }.coerceAtLeast(0)
        backgroundVideoPreloader.playSynchronously()
        playerController.playQuranQueue(allOfflineTracks, idx)
    }

    fun playTrackInCurrentQueue(index: Int) {
        val queue = playerState.value.queue
        if (queue.isNotEmpty() && index in queue.indices) {
            backgroundVideoPreloader.playSynchronously()
            playerController.playQuranQueue(queue, index)
        }
    }

    fun playAudioStory(episode: StoryEpisode) {
        backgroundVideoPreloader.playSynchronously()
        playerController.playAudioStory(episode)
    }

    private fun findNextReciterQueue(currentReciterId: String): List<PlayableSurahTrack> {
        val ordered = reciters.value.filter { it.published }.sortedBy { it.orderIndex }
        if (ordered.isEmpty()) return emptyList()
        val currentIdx = ordered.indexOfFirst { it.id == currentReciterId }
        val startSearch = if (currentIdx == -1) 0 else currentIdx + 1
        for (offset in ordered.indices) {
            val idx = (startSearch + offset) % ordered.size
            val candidate = ordered[idx]
            if (candidate.id == currentReciterId && ordered.size > 1) continue
            val candidateQueue = playableTracksForReciter(candidate)
            if (candidateQueue.isNotEmpty()) return candidateQueue
        }
        return emptyList()
    }

    // --- Offline In-App Downloads & Device Export ---

    fun downloadSurahInApp(track: PlayableSurahTrack) {
        viewModelScope.launch {
            val res = offlineDownloadsManager.downloadTrackInApp(track)
            res.onSuccess {
                _toastMessages.tryEmit("${track.surahInfo.englishName} saved for offline playback")
            }.onFailure { err ->
                _toastMessages.tryEmit("Offline download failed: ${err.localizedMessage ?: "Connection error"}")
            }
        }
    }

    fun exportSurahMp3ToDevice(track: PlayableSurahTrack) {
        viewModelScope.launch {
            val localUri = offlineDownloadsManager.getLocalUriIfAvailable(track.trackId)
            val exportTrack = if (localUri != null) track.copy(audioUrl = localUri) else track
            val result = playerController.downloadSurahMp3(exportTrack)
            result.onSuccess { msg -> _toastMessages.tryEmit(msg) }
                .onFailure { err -> _toastMessages.tryEmit("Save failed: ${err.localizedMessage ?: "Unavailable"}") }
        }
    }

    fun exportOfflineRecordToDevice(record: DownloadedSurahRecord) {
        val track = PlayableSurahTrack(
            trackId = record.trackId,
            reciterId = record.reciterId,
            reciterName = record.reciterName,
            reciterArabicName = record.reciterArabicName,
            surahInfo = SurahCatalog.getByNumber(record.surahNumber),
            audioUrl = android.net.Uri.fromFile(java.io.File(record.localFilePath)).toString(),
            customTitle = record.customTitle
        )
        exportSurahMp3ToDevice(track)
    }

    fun deleteOfflineSurah(trackId: String) {
        viewModelScope.launch {
            if (offlineDownloadsManager.deleteDownload(trackId)) {
                _toastMessages.tryEmit("Removed offline Surah")
            }
        }
    }

    fun clearAllOfflineSurahs() {
        viewModelScope.launch {
            offlineDownloadsManager.clearAllDownloads()
            _toastMessages.tryEmit("Cleared all offline Surah downloads")
        }
    }

    // --- Theme, Language & App Customization ---

    fun setThemeMode(mode: SakinahThemeMode) {
        viewModelScope.launch {
            repository.setUserThemeId(mode.id)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setUserLanguageCode(language.code)
        }
    }

    fun saveAppCustomization(settings: AppCustomizationSettings) {
        viewModelScope.launch {
            repository.saveAppCustomization(settings)
                .onSuccess {
                    _toastMessages.tryEmit("Global app settings saved")
                }
                .onFailure { err ->
                    _toastMessages.tryEmit("Settings error: ${err.localizedMessage}")
                }
        }
    }

    // --- Ambient & Sleep Timer ---

    fun toggleAmbientChannel(channel: AmbientChannel) = ambientEngine.toggleChannel(channel)

    fun setAmbientVolume(channel: AmbientChannel, volume: Float) = ambientEngine.setVolume(channel, volume)

    fun toggleCustomAmbientSound(sound: CustomAmbientSound) = ambientEngine.toggleCustomSound(sound)

    fun setCustomAmbientVolume(volume: Float) = ambientEngine.setCustomVolume(volume)

    fun turnOffAllAmbient() = ambientEngine.stopAll()

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        playerController.setVolumeScale(1f)
        ambientEngine.setFadeMultiplier(1f)

        when (option) {
            SleepTimerOption.OFF -> {
                _sleepTimerState.value = SleepTimerUiState()
                _toastMessages.tryEmit("Sleep timer turned off")
            }
            SleepTimerOption.END_OF_SURAH -> {
                _sleepTimerState.value = SleepTimerUiState(
                    selectedOption = SleepTimerOption.END_OF_SURAH,
                    remainingMs = 0L
                )
                _toastMessages.tryEmit("Sleep timer set: End of Current Surah")
            }
            else -> {
                val totalMs = (option.minutes ?: 15) * 60_000L
                _sleepTimerState.value = SleepTimerUiState(
                    selectedOption = option,
                    remainingMs = totalMs
                )
                _toastMessages.tryEmit("Sleep timer started: ${option.label}")
                sleepTimerJob = viewModelScope.launch {
                    var remaining = totalMs
                    while (remaining > 0L) {
                        delay(1000L)
                        remaining = (remaining - 1000L).coerceAtLeast(0L)
                        _sleepTimerState.value = SleepTimerUiState(
                            selectedOption = option,
                            remainingMs = remaining
                        )
                        if (remaining in 1L..3000L) {
                            val scale = (remaining / 3000f).coerceIn(0.05f, 1f)
                            playerController.setVolumeScale(scale)
                            ambientEngine.setFadeMultiplier(scale)
                        }
                    }
                    playerController.pauseIfPlaying()
                    ambientEngine.setMainPlaybackActive(false)
                    playerController.setVolumeScale(1f)
                    ambientEngine.setFadeMultiplier(1f)
                    _sleepTimerState.value = SleepTimerUiState()
                    _toastMessages.tryEmit("Sleep timer finished — playback paused")
                }
            }
        }
    }

    fun selectBackgroundVideo(videoId: String) {
        viewModelScope.launch {
            repository.setSelectedBackgroundId(videoId)
        }
    }

    fun toggleFavoriteReciter(reciter: Reciter) {
        val isFav = favorites.value.any { it.favType == "reciter" && it.targetId == reciter.id }
        viewModelScope.launch {
            repository.toggleFavoriteReciter(reciter, isFav)
                .onFailure { _toastMessages.tryEmit("Unable to update favorite.") }
        }
    }

    fun toggleFavoriteSurah(track: PlayableSurahTrack) {
        val isFav = favorites.value.any {
            it.favType == "surah" && it.reciterId == track.reciterId && it.surahNumber == track.surahInfo.number.toLong()
        }
        viewModelScope.launch {
            repository.toggleFavoriteSurah(track, isFav)
                .onFailure { _toastMessages.tryEmit("Unable to update favorite.") }
        }
    }

    fun dismissBroadcast(broadcastId: String) {
        viewModelScope.launch {
            repository.markBroadcastSeen(broadcastId)
        }
    }

    // --- Admin Actions ---

    fun saveReciter(reciter: Reciter, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.upsertReciter(reciter)
            res.onSuccess {
                _toastMessages.tryEmit("Saved ${reciter.name}")
                onDone(true)
            }.onFailure { err ->
                _toastMessages.tryEmit("Failed: ${err.localizedMessage}")
                onDone(false)
            }
        }
    }

    fun moveReciterOrder(reciter: Reciter, direction: Int) {
        val sorted = reciters.value.sortedBy { it.orderIndex }
        val index = sorted.indexOfFirst { it.id == reciter.id }
        val targetIndex = index + direction
        if (index == -1 || targetIndex !in sorted.indices) return
        val other = sorted[targetIndex]
        viewModelScope.launch {
            repository.swapReciterOrder(reciter, other)
        }
    }

    fun publishManualSurah(
        reciter: Reciter,
        surahNumber: Int,
        title: String,
        audioUrl: String,
        durationLabel: String?,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.publishManualSurah(reciter, surahNumber, title, audioUrl, durationLabel)
            res.onSuccess {
                _toastMessages.tryEmit("Published Surah $surahNumber for ${reciter.name}")
                onDone(true)
            }.onFailure { err ->
                _toastMessages.tryEmit("Upload failed: ${err.localizedMessage}")
                onDone(false)
            }
        }
    }

    fun saveStoryEpisode(episode: StoryEpisode, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveStoryEpisode(episode)
            res.onSuccess {
                val label = if (episode.published) "Published" else "Saved draft"
                _toastMessages.tryEmit("$label: ${episode.title}")
                onDone(true)
            }.onFailure { err ->
                _toastMessages.tryEmit("Error saving episode: ${err.localizedMessage}")
                onDone(false)
            }
        }
    }

    fun deleteStoryEpisode(storyId: String) {
        viewModelScope.launch {
            repository.deleteStoryEpisode(storyId)
                .onSuccess { _toastMessages.tryEmit("Episode removed") }
        }
    }

    fun saveBackgroundVideo(title: String, videoUrl: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveBackgroundVideo(title, videoUrl)
                .onSuccess {
                    _toastMessages.tryEmit("Added background video: $title")
                    onDone(true)
                }
                .onFailure { err ->
                    _toastMessages.tryEmit("Error: ${err.localizedMessage}")
                    onDone(false)
                }
        }
    }

    fun saveCustomAmbientSound(
        soundId: String,
        title: String,
        audioUrl: String,
        fileExtension: String?,
        iconName: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveCustomAmbientSound(
                soundId = soundId,
                title = title,
                audioUrl = audioUrl,
                fileExtension = fileExtension,
                iconName = iconName
            ).onSuccess {
                val msg = if (soundId.isBlank()) "Published ambient sound: $title" else "Updated ambient sound: $title"
                _toastMessages.tryEmit(msg)
                onDone(true)
            }.onFailure { err ->
                _toastMessages.tryEmit("Failed to save ambient sound: ${err.localizedMessage}")
                onDone(false)
            }
        }
    }

    fun deleteCustomAmbientSound(sound: CustomAmbientSound) {
        viewModelScope.launch {
            repository.deleteCustomAmbientSound(sound.id)
                .onSuccess {
                    if (activeCustomAmbientSound.value?.id == sound.id) {
                        ambientEngine.stopAll()
                    }
                    _toastMessages.tryEmit("Removed ambient sound: ${sound.title}")
                }
                .onFailure { err ->
                    _toastMessages.tryEmit("Failed to delete: ${err.localizedMessage}")
                }
        }
    }

    fun publishBroadcast(title: String, message: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.publishBroadcast(title, message)
                .onSuccess {
                    _toastMessages.tryEmit("Broadcast published to listeners")
                    onDone(true)
                }
                .onFailure { err ->
                    _toastMessages.tryEmit("Error: ${err.localizedMessage}")
                    onDone(false)
                }
        }
    }

    fun buildBackupJson(): String = repository.buildBackupJson(
        reciters = reciters.value,
        manualSurahs = manualSurahs.value,
        stories = stories.value,
        backgroundVideos = backgroundVideos.value,
        broadcasts = broadcasts.value,
        customAmbientSounds = customAmbientSounds.value
    )

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
        playerController.release()
        ambientEngine.release()
        backgroundVideoPreloader.release()
    }
}
