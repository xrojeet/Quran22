package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguage
import com.example.data.PlaybackSource
import com.example.data.SakinahRepository
import com.example.data.SakinahThemeMode
import com.example.ui.SakinahTab
import com.example.ui.SakinahViewModel
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingScreen
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.PersistentCinematicBackgroundHost
import com.example.ui.components.QuickReciterSwitcherDialog
import com.example.ui.components.SakinahLogo
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReciterAvatar
import com.example.ui.screens.ReciterProfileScreen
import com.example.ui.screens.RecitersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoriesScreen
import com.example.ui.screens.VideoStoryPlayerScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.LocalSakinahPalette
import com.example.ui.theme.LocalSakinahStrings
import com.example.ui.theme.SakinahTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Throwable) {
        }
        enableEdgeToEdge()
        setContent {
            SakinahAppContent()
        }
    }
}

@Composable
fun SakinahAppContent() {
    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        try {
            Firebase.auth.addAuthStateListener(listener)
        } catch (_: Throwable) {
        }
        onDispose {
            try {
                Firebase.auth.removeAuthStateListener(listener)
            } catch (_: Throwable) {
            }
        }
    }

    val user = currentUser
    if (user == null) {
        SakinahTheme(
            themeMode = SakinahThemeMode.MIDNIGHT_OBSIDIAN,
            language = AppLanguage.ENGLISH
        ) {
            AuthScreen(onAuthSuccess = {
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            })
        }
    } else {
        key(user.uid) {
            AuthenticatedSakinahShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedSakinahShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: SakinahViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = SakinahRepository(app)
                SakinahViewModel(repo, app, user)
            }
        }
    )

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val reciters by vm.reciters.collectAsStateWithLifecycle()
    val manualSurahs by vm.manualSurahs.collectAsStateWithLifecycle()
    val stories by vm.stories.collectAsStateWithLifecycle()
    val backgroundVideos by vm.backgroundVideos.collectAsStateWithLifecycle()
    val customAmbientSounds by vm.customAmbientSounds.collectAsStateWithLifecycle()
    val broadcasts by vm.broadcasts.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val uploadLogs by vm.uploadLogs.collectAsStateWithLifecycle()
    val selectedBackgroundId by vm.selectedBackgroundId.collectAsStateWithLifecycle()
    val activeBroadcast by vm.activeBroadcast.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val ambientChannels by vm.ambientChannels.collectAsStateWithLifecycle()
    val activeCustomAmbientSound by vm.activeCustomAmbientSound.collectAsStateWithLifecycle()
    val customAmbientVolume by vm.customAmbientVolume.collectAsStateWithLifecycle()
    val sleepTimerState by vm.sleepTimerState.collectAsStateWithLifecycle()
    val offlineDownloads by vm.offlineDownloads.collectAsStateWithLifecycle()
    val downloadProgress by vm.downloadProgress.collectAsStateWithLifecycle()
    val appCustomization by vm.appCustomization.collectAsStateWithLifecycle()
    val activeTheme by vm.activeTheme.collectAsStateWithLifecycle()
    val activeLanguage by vm.activeLanguage.collectAsStateWithLifecycle()

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val openedReciterId by vm.openedReciterId.collectAsStateWithLifecycle()
    val isNowPlayingExpanded by vm.isNowPlayingExpanded.collectAsStateWithLifecycle()
    val isReciterSwitcherOpen by vm.isReciterSwitcherOpen.collectAsStateWithLifecycle()
    val activeVideoStory by vm.activeVideoStory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val visibleTabs = remember(isAdmin, appCustomization.showStoriesSection) {
        SakinahTab.entries.filter { tab ->
            when (tab) {
                SakinahTab.ADMIN -> isAdmin
                SakinahTab.STORIES -> appCustomization.showStoriesSection
                else -> true
            }
        }
    }

    LaunchedEffect(visibleTabs, selectedTab) {
        if (selectedTab !in visibleTabs) {
            vm.selectTab(SakinahTab.HOME)
        }
    }

    val showNowPlaying = isNowPlayingExpanded && playerState.currentSource != null
    val activeBg = remember(backgroundVideos, selectedBackgroundId) {
        backgroundVideos.firstOrNull { it.id == selectedBackgroundId }
            ?: backgroundVideos.firstOrNull()
    }

    val bottomPaddingForLists = if (playerState.currentSource != null) 110.dp else 24.dp

    SakinahTheme(themeMode = activeTheme, language = activeLanguage) {
        val palette = LocalSakinahPalette.current
        val strings = LocalSakinahStrings.current

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 720.dp

            // Persistent mounted background host: preloads & runs custom video immediately on app launch
            PersistentCinematicBackgroundHost(
                backgroundVideo = activeBg,
                preloader = vm.backgroundVideoPreloader,
                isVisible = showNowPlaying,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (showNowPlaying) 1f else -1f)
            )

            ObsidianBackdrop(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = palette.glassSurfaceElevated,
                                contentColor = palette.textPrimary,
                                actionColor = palette.accent
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                            ) {
                                if (playerState.currentSource != null) {
                                    MiniPlayerBar(
                                        playerState = playerState,
                                        ambientChannels = ambientChannels,
                                        hasCustomAmbientActive = activeCustomAmbientSound != null,
                                        sleepTimerState = sleepTimerState,
                                        onExpand = vm::expandNowPlaying,
                                        onTogglePlayPause = vm::togglePlayPauseSynced,
                                        onSkipNext = vm.playerController::skipNext,
                                        onOpenReciterSwitcher = vm::openReciterSwitcher
                                    )
                                }
                                SakinahBottomNavBar(
                                    tabs = visibleTabs,
                                    selectedTab = selectedTab,
                                    onSelectTab = vm::selectTab
                                )
                            }
                        } else if (playerState.currentSource != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(start = 88.dp, end = 16.dp, bottom = 8.dp)
                            ) {
                                MiniPlayerBar(
                                    playerState = playerState,
                                    ambientChannels = ambientChannels,
                                    hasCustomAmbientActive = activeCustomAmbientSound != null,
                                    sleepTimerState = sleepTimerState,
                                    onExpand = vm::expandNowPlaying,
                                    onTogglePlayPause = vm::togglePlayPauseSynced,
                                    onSkipNext = vm.playerController::skipNext,
                                    onOpenReciterSwitcher = vm::openReciterSwitcher
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            SakinahNavRail(
                                tabs = visibleTabs,
                                selectedTab = selectedTab,
                                onSelectTab = vm::selectTab
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            SakinahTopHeader(
                                user = user,
                                isAdmin = isAdmin,
                                appTitle = appCustomization.customAppTitle,
                                appSubtitle = appCustomization.customAppSubtitle,
                                onOpenSettings = { vm.selectTab(SakinahTab.SETTINGS) },
                                onSignOut = {
                                    vm.playerController.stopPlayback()
                                    vm.ambientEngine.stopAll()
                                    signOutUser(credentialManager, scope)
                                }
                            )

                            val openedReciter = openedReciterId?.let { id ->
                                reciters.firstOrNull { it.id == id }
                            }

                            if (openedReciter != null) {
                                ReciterProfileScreen(
                                    reciter = openedReciter,
                                    manualSurahs = manualSurahs,
                                    favorites = favorites,
                                    playerState = playerState,
                                    offlineDownloads = offlineDownloads,
                                    downloadProgress = downloadProgress,
                                    onBack = vm::closeReciterProfile,
                                    onPlayTrackIndex = { idx -> vm.playReciterSurah(openedReciter, idx) },
                                    onDownloadInApp = vm::downloadSurahInApp,
                                    onExportMp3ToDevice = vm::exportSurahMp3ToDevice,
                                    onDeleteOfflineTrack = vm::deleteOfflineSurah,
                                    onToggleFavoriteReciter = { vm.toggleFavoriteReciter(openedReciter) },
                                    onToggleFavoriteSurah = vm::toggleFavoriteSurah,
                                    bottomContentPadding = bottomPaddingForLists
                                )
                            } else {
                                when (selectedTab) {
                                    SakinahTab.HOME -> HomeScreen(
                                        userDisplayName = user.displayName ?: "Friend",
                                        reciters = reciters,
                                        manualSurahs = manualSurahs,
                                        stories = stories,
                                        ambientChannels = ambientChannels,
                                        activeBroadcast = activeBroadcast,
                                        showStoriesSection = appCustomization.showStoriesSection,
                                        showAmbientMixerOnHome = appCustomization.showAmbientMixerOnHome,
                                        onDismissBroadcast = vm::dismissBroadcast,
                                        onOpenReciter = { vm.openReciterProfile(it.id) },
                                        onPlayReciterNow = {
                                            vm.playReciterSurah(it, 0)
                                            vm.expandNowPlaying()
                                        },
                                        onSeeAllReciters = { vm.selectTab(SakinahTab.RECITERS) },
                                        onOpenStory = { ep ->
                                            if (ep.mediaType == "VIDEO") vm.openVideoStory(ep)
                                            else {
                                                vm.playAudioStory(ep)
                                                vm.expandNowPlaying()
                                            }
                                        },
                                        onSeeAllStories = { vm.selectTab(SakinahTab.STORIES) },
                                        onToggleAmbient = vm::toggleAmbientChannel,
                                        onSetAmbientVolume = vm::setAmbientVolume,
                                        bottomContentPadding = bottomPaddingForLists
                                    )

                                    SakinahTab.RECITERS -> RecitersScreen(
                                        reciters = reciters,
                                        manualSurahs = manualSurahs,
                                        favorites = favorites,
                                        onOpenReciter = { vm.openReciterProfile(it.id) },
                                        onPlayReciter = { vm.playReciterSurah(it, 0) },
                                        onToggleFavoriteReciter = vm::toggleFavoriteReciter,
                                        bottomContentPadding = bottomPaddingForLists
                                    )

                                    SakinahTab.DOWNLOADS -> DownloadsScreen(
                                        downloads = offlineDownloads,
                                        playerState = playerState,
                                        onPlayOfflineRecord = vm::playOfflineRecord,
                                        onExportRecordToDevice = vm::exportOfflineRecordToDevice,
                                        onDeleteRecord = { record -> vm.deleteOfflineSurah(record.trackId) },
                                        onClearAll = vm::clearAllOfflineSurahs,
                                        bottomContentPadding = bottomPaddingForLists
                                    )

                                    SakinahTab.STORIES -> StoriesScreen(
                                        stories = stories,
                                        onPlayAudioStory = { ep ->
                                            vm.playAudioStory(ep)
                                            vm.expandNowPlaying()
                                        },
                                        onOpenVideoStory = vm::openVideoStory,
                                        bottomContentPadding = bottomPaddingForLists
                                    )

                                    SakinahTab.FAVORITES -> FavoritesScreen(
                                        favorites = favorites,
                                        reciters = reciters,
                                        manualSurahs = manualSurahs,
                                        offlineDownloads = offlineDownloads,
                                        downloadProgress = downloadProgress,
                                        onOpenReciter = { vm.openReciterProfile(it.id) },
                                        onPlayFavoriteSurah = { rec, idx -> vm.playReciterSurah(rec, idx) },
                                        onDownloadInApp = vm::downloadSurahInApp,
                                        onRemoveFavoriteReciter = vm::toggleFavoriteReciter,
                                        bottomContentPadding = bottomPaddingForLists
                                    )

                                    SakinahTab.SETTINGS -> SettingsScreen(
                                        isAdmin = isAdmin,
                                        activeTheme = activeTheme,
                                        activeLanguage = activeLanguage,
                                        offlineDownloads = offlineDownloads,
                                        appCustomization = appCustomization,
                                        onSelectTheme = vm::setThemeMode,
                                        onSelectLanguage = vm::setLanguage,
                                        onOpenOfflineLibrary = { vm.selectTab(SakinahTab.DOWNLOADS) },
                                        onClearAllDownloads = vm::clearAllOfflineSurahs,
                                        onSaveAppCustomization = vm::saveAppCustomization,
                                        onOpenAdminPortal = { if (isAdmin) vm.selectTab(SakinahTab.ADMIN) },
                                        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                        bottomContentPadding = bottomPaddingForLists
                                    )

                                    SakinahTab.ADMIN -> if (isAdmin) {
                                        AdminPortalScreen(
                                            reciters = reciters,
                                            manualSurahs = manualSurahs,
                                            stories = stories,
                                            backgroundVideos = backgroundVideos,
                                            customAmbientSounds = customAmbientSounds,
                                            broadcasts = broadcasts,
                                            uploadLogs = uploadLogs,
                                            onSaveReciter = vm::saveReciter,
                                            onMoveReciterOrder = vm::moveReciterOrder,
                                            onPublishManualSurah = vm::publishManualSurah,
                                            onSaveStoryEpisode = vm::saveStoryEpisode,
                                            onDeleteStoryEpisode = vm::deleteStoryEpisode,
                                            onSaveBackgroundVideo = vm::saveBackgroundVideo,
                                            onSaveCustomAmbientSound = vm::saveCustomAmbientSound,
                                            onDeleteCustomAmbientSound = vm::deleteCustomAmbientSound,
                                            onPublishBroadcast = vm::publishBroadcast,
                                            onBuildBackupJson = vm::buildBackupJson,
                                            onShowMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            },
                                            bottomContentPadding = bottomPaddingForLists
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-Screen Cinematic Now Playing Controls over Persistent Background Layer
            if (showNowPlaying) {
                NowPlayingScreen(
                    playerState = playerState,
                    reciters = reciters,
                    ambientChannels = ambientChannels,
                    customAmbientSounds = customAmbientSounds,
                    activeCustomAmbient = activeCustomAmbientSound,
                    customAmbientVolume = customAmbientVolume,
                    backgroundVideos = backgroundVideos,
                    selectedBackgroundId = selectedBackgroundId,
                    favorites = favorites,
                    sleepTimerState = sleepTimerState,
                    offlineDownloads = offlineDownloads,
                    downloadProgress = downloadProgress,
                    onCollapse = vm::collapseNowPlaying,
                    onTogglePlayPause = vm::togglePlayPauseSynced,
                    onSeekTo = vm.playerController::seekTo,
                    onSkipNext = vm.playerController::skipNext,
                    onSkipPrevious = vm.playerController::skipPrevious,
                    onCycleSpeed = vm.playerController::cyclePlaybackSpeed,
                    onSetSpeed = vm.playerController::setPlaybackSpeed,
                    onDownloadCurrentInApp = {
                        (playerState.currentSource as? PlaybackSource.QuranTrack)?.track?.let(vm::downloadSurahInApp)
                    },
                    onExportCurrentToDevice = {
                        (playerState.currentSource as? PlaybackSource.QuranTrack)?.track?.let(vm::exportSurahMp3ToDevice)
                    },
                    onToggleFavoriteCurrent = {
                        (playerState.currentSource as? PlaybackSource.QuranTrack)?.track?.let(vm::toggleFavoriteSurah)
                    },
                    onToggleAmbient = vm::toggleAmbientChannel,
                    onSetAmbientVolume = vm::setAmbientVolume,
                    onToggleCustomAmbient = vm::toggleCustomAmbientSound,
                    onSetCustomAmbientVolume = vm::setCustomAmbientVolume,
                    onTurnOffAllAmbient = vm::turnOffAllAmbient,
                    onSelectBackground = vm::selectBackgroundVideo,
                    onSelectSleepTimer = vm::setSleepTimer,
                    onPlayQueueIndex = vm::playTrackInCurrentQueue,
                    onOpenReciterSwitcher = vm::openReciterSwitcher,
                    modifier = Modifier.zIndex(2f)
                )
            }

            // Sleek Glassmorphism Quick Reciter Switcher Modal ("Select Reciter")
            val activeQuranTrack = (playerState.currentSource as? PlaybackSource.QuranTrack)?.track
            if (isReciterSwitcherOpen && activeQuranTrack != null) {
                QuickReciterSwitcherDialog(
                    reciters = reciters,
                    manualSurahs = manualSurahs,
                    isAdmin = isAdmin,
                    activeReciterId = activeQuranTrack.reciterId,
                    currentSurah = activeQuranTrack.surahInfo,
                    onSelectReciter = vm::switchReciterForCurrentSurah,
                    onDismiss = vm::closeReciterSwitcher
                )
            }

            // Responsive Video Episode Player
            activeVideoStory?.let { episode ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(3f)
                ) {
                    VideoStoryPlayerScreen(
                        episode = episode,
                        onClose = vm::closeVideoStory
                    )
                }
            }
        }
    }
}

@Composable
private fun SakinahTopHeader(
    user: FirebaseUser,
    isAdmin: Boolean,
    appTitle: String,
    appSubtitle: String,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SakinahLogo(size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = appTitle.ifBlank { "Sakinah" },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accentSecondary.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "ADMIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = appSubtitle.ifBlank { "Quran, Ambient Focus & Reflections" },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = strings.settingsTitle,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("account_menu_button")
                ) {
                    ReciterAvatar(
                        photoUrl = user.photoUrl?.toString(),
                        name = user.displayName ?: user.email ?: "User",
                        size = 36.dp
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.glassSurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(user.displayName ?: "Listener", color = palette.textPrimary)
                                Text(user.email.orEmpty(), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        },
                        onClick = { menuExpanded = false }
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.accent)
                        },
                        text = { Text(strings.settingsTitle, color = palette.textPrimary) },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        }
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = palette.accentSecondary)
                        },
                        text = { Text(strings.signOut, color = palette.textPrimary) },
                        onClick = {
                            menuExpanded = false
                            onSignOut()
                        },
                        modifier = Modifier.testTag("sign_out_menu_item")
                    )
                }
            }
        }
    }
}

@Composable
private fun SakinahBottomNavBar(
    tabs: List<SakinahTab>,
    selectedTab: SakinahTab,
    onSelectTab: (SakinahTab) -> Unit
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current

    Surface(
        color = palette.navBarSurface,
        border = BorderStroke(1.dp, palette.glassBorder)
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            tabs.forEach { tab ->
                val selected = tab == selectedTab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                val tabLabel = tabLocalizedLabel(tab, strings)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) filledIcon else outlinedIcon,
                            contentDescription = tabLabel
                        )
                    },
                    label = {
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = palette.accent,
                        selectedTextColor = palette.accent,
                        unselectedIconColor = palette.textSecondary,
                        unselectedTextColor = palette.textSecondary,
                        indicatorColor = palette.accent.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun SakinahNavRail(
    tabs: List<SakinahTab>,
    selectedTab: SakinahTab,
    onSelectTab: (SakinahTab) -> Unit
) {
    val palette = LocalSakinahPalette.current
    val strings = LocalSakinahStrings.current

    Surface(
        color = palette.navBarSurface,
        border = BorderStroke(1.dp, palette.glassBorder),
        modifier = Modifier.fillMaxHeight()
    ) {
        NavigationRail(
            containerColor = Color.Transparent,
            modifier = Modifier.statusBarsPadding()
        ) {
            Spacer(Modifier.size(16.dp))
            tabs.forEach { tab ->
                val selected = tab == selectedTab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                val tabLabel = tabLocalizedLabel(tab, strings)
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) filledIcon else outlinedIcon,
                            contentDescription = tabLabel
                        )
                    },
                    label = { Text(tabLabel, maxLines = 1) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = palette.accent,
                        selectedTextColor = palette.accent,
                        unselectedIconColor = palette.textSecondary,
                        unselectedTextColor = palette.textSecondary,
                        indicatorColor = palette.accent.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}

private fun tabLocalizedLabel(tab: SakinahTab, strings: com.example.ui.theme.SakinahStrings): String = when (tab) {
    SakinahTab.HOME -> strings.navHome
    SakinahTab.RECITERS -> strings.navReciters
    SakinahTab.DOWNLOADS -> strings.navDownloads
    SakinahTab.STORIES -> strings.navStories
    SakinahTab.FAVORITES -> strings.navFavorites
    SakinahTab.SETTINGS -> strings.navSettings
    SakinahTab.ADMIN -> strings.navAdmin
}

private fun tabIcons(tab: SakinahTab) = when (tab) {
    SakinahTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
    SakinahTab.RECITERS -> Icons.Rounded.LibraryMusic to Icons.Outlined.LibraryMusic
    SakinahTab.DOWNLOADS -> Icons.Rounded.DownloadForOffline to Icons.Outlined.DownloadForOffline
    SakinahTab.STORIES -> Icons.Rounded.Podcasts to Icons.Outlined.Podcasts
    SakinahTab.FAVORITES -> Icons.Rounded.Favorite to Icons.Outlined.FavoriteBorder
    SakinahTab.SETTINGS -> Icons.Rounded.Settings to Icons.Outlined.Settings
    SakinahTab.ADMIN -> Icons.Rounded.AdminPanelSettings to Icons.Outlined.AdminPanelSettings
}
