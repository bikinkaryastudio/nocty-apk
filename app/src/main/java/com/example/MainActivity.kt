package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AuthState
import com.example.data.model.ConnectedMusicService
import com.example.data.model.LibraryFilter
import com.example.data.model.NoctyTab
import com.example.data.model.SettingsCategory
import com.example.data.model.TrackDownloadStatus
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.stringsFor
import com.example.system.ApkInstallStatus
import com.example.system.InAppApkInstaller
import com.example.system.NoctyPermissionStatus
import com.example.system.PermissionCheckerHelper
import com.example.ui.components.AtmosphericMeshGlow
import com.example.ui.components.BottomProgressiveBlurOverlay
import com.example.ui.components.Ios26UnifiedMorphingDock
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalBackgroundHazeState
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.components.MoodQuickPickerSheet
import com.example.ui.components.NoctyInAppTopHeaderBar
import com.example.ui.components.NoctyUnknownSourcesGuideDialog
import com.example.ui.components.NoctyUpdateAvailableGlassDialog
import com.example.ui.components.NoctyUpdateDownloadProgressBanner
import com.example.ui.components.NoctyUpdateDownloadProgressModal
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.model.DynamicIslandRoastReaction
import com.example.data.model.NoctyNotificationType
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosEmojiText
import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.result.IntentSenderRequest
import com.example.data.remote.YtMusicAuthStep
import com.example.data.remote.YtMusicOAuthManager
import com.example.ui.screens.ArtistProfileDialog
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NoctyDmScreen
import com.example.ui.screens.NoctyNotificationCenterSheet
import com.example.ui.screens.NoctyRecapScreen
import com.example.ui.screens.NoctySocialScreen
import com.example.ui.screens.NoctyStreakSheet
import com.example.ui.screens.NoctyStudioScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchOverlayScreen
import com.example.ui.screens.ServiceImportBottomSheet
import com.example.ui.screens.ServiceManageDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpotifyWebLoginDialog
import com.example.ui.screens.launchServiceAuthFlow
import com.example.ui.screens.renderLiveRoastBitmap9x16
import com.example.ui.screens.saveSocialCardBitmapToGallery
import com.example.ui.screens.shareSocialCardBitmap
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudioSection
import com.example.ui.screens.WelcomeAuthGateScreen
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme
import com.example.ui.viewmodel.NoctyViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: NoctyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleLaunchIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
            val strings = remember(settings.language) { stringsFor(settings.language) }
            val hasTrack = playbackState.currentTrack != null

            val perfFlags = remember(settings) {
                com.example.ui.theme.NoctyPerformanceFlags(
                    hazeGlass = settings.perfHazeGlass,
                    glassRefraction = settings.perfGlassRefraction,
                    lyricsBlur = settings.perfLyricsBlur,
                    animatedAlbumArt = settings.perfAnimatedAlbumArt,
                    dynamicIslandMorph = settings.perfDynamicIslandMorph,
                    highRefreshRate = settings.perfHighRefreshRate,
                    realtimeSpectrum = settings.perfRealtimeSpectrum,
                    studioParticles = settings.perfStudioParticles,
                    automixVisuals = settings.perfAutomixVisuals
                )
            }

            CompositionLocalProvider(LocalNoctyStrings provides strings) {
                NoctyTheme(
                    themeMode = settings.themeMode,
                    glassIntensity = settings.glassIntensity,
                    hapticsEnabled = settings.hapticFeedbackEnabled,
                    performanceFlags = perfFlags,
                    dynamicPrimary = if (hasTrack) playbackState.dominantColor else null,
                    dynamicSecondary = if (hasTrack) playbackState.secondaryGlowColor else null,
                    dynamicTertiary = if (hasTrack) playbackState.tertiaryGlowColor else null
                ) {
                    NoctyRootApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleLaunchIntent(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoctyRootApp(viewModel: NoctyViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isSearchOpen by viewModel.isSearchOpen.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val homeLoading by viewModel.homeLoading.collectAsStateWithLifecycle()
    val homeRefreshing by viewModel.homeRefreshing.collectAsStateWithLifecycle()
    val indonesiaHits by viewModel.indonesiaHits.collectAsStateWithLifecycle()
    val globalTop50 by viewModel.globalTop50.collectAsStateWithLifecycle()
    val picksForYou by viewModel.picksForYou.collectAsStateWithLifecycle()
    val viralIndonesia by viewModel.viralIndonesia.collectAsStateWithLifecycle()
    val newReleases by viewModel.newReleases.collectAsStateWithLifecycle()
    val radioDjRoast by viewModel.radioDjRoast.collectAsStateWithLifecycle()
    val islandRoastReaction by viewModel.islandRoastReaction.collectAsStateWithLifecycle()
    val selectedChannelId by viewModel.selectedChannelId.collectAsStateWithLifecycle()
    val channelTracks by viewModel.channelTracks.collectAsStateWithLifecycle()

    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val localAudioTracks by viewModel.localAudioTracks.collectAsStateWithLifecycle()
    val scanningLocalAudio by viewModel.scanningLocalAudio.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val recentEntries by viewModel.recentEntries.collectAsStateWithLifecycle()
    val spaceCards by viewModel.spaceCards.collectAsStateWithLifecycle()
    val lyricWhispers by viewModel.lyricWhispers.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchLoading by viewModel.searchLoading.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()
    val lyricsLoading by viewModel.lyricsLoading.collectAsStateWithLifecycle()
    val lyricOffsetMs by viewModel.lyricOffsetMs.collectAsStateWithLifecycle()

    val artistProfile by viewModel.artistProfile.collectAsStateWithLifecycle()
    val artistLoading by viewModel.artistLoading.collectAsStateWithLifecycle()
    val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
    val appUpdateChecking by viewModel.appUpdateChecking.collectAsStateWithLifecycle()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()
    val showUpdatePromptDialog by viewModel.showUpdatePromptDialog.collectAsStateWithLifecycle()
    val apkInstallState by viewModel.apkInstallState.collectAsStateWithLifecycle()

    val twinState by viewModel.twinState.collectAsStateWithLifecycle()
    val twinServerUrl by viewModel.twinServerUrl.collectAsStateWithLifecycle()
    val ambientLayers by viewModel.ambientLayers.collectAsStateWithLifecycle()
    val incomingIslandNotification by viewModel.incomingIslandNotification.collectAsStateWithLifecycle()
    val downloadsState by viewModel.downloadsState.collectAsStateWithLifecycle()
    val playHistoryEvents by viewModel.playHistoryEvents.collectAsStateWithLifecycle()
    val critterState by viewModel.critterState.collectAsStateWithLifecycle()
    val streakState by viewModel.streakState.collectAsStateWithLifecycle()
    val coupleStreakState by viewModel.coupleStreakState.collectAsStateWithLifecycle()
    val capsuleOutcome by viewModel.capsuleOutcome.collectAsStateWithLifecycle()
    val spotifyConnection by viewModel.spotifyConnection.collectAsStateWithLifecycle()
    val ytMusicConnection by viewModel.ytMusicConnection.collectAsStateWithLifecycle()
    val playlistImportProgress by viewModel.playlistImportProgress.collectAsStateWithLifecycle()
    val resyncingPlaylistId by viewModel.resyncingPlaylistId.collectAsStateWithLifecycle()
    val isSyncingPlaylists by viewModel.isSyncingPlaylists.collectAsStateWithLifecycle()
    val pendingPlaylistSyncCount by viewModel.pendingPlaylistSyncCount.collectAsStateWithLifecycle()
    val dmThreads by viewModel.dmThreads.collectAsStateWithLifecycle()
    val dmUnreadCount = remember(dmThreads) { dmThreads.sumOf { it.unreadCount } }
    val socialUsers by viewModel.socialUsers.collectAsStateWithLifecycle()
    val remoteSocialSearchResults by viewModel.remoteSocialSearchResults.collectAsStateWithLifecycle()
    val socialSearchLoading by viewModel.socialSearchLoading.collectAsStateWithLifecycle()
    val socialFeed by viewModel.socialFeed.collectAsStateWithLifecycle()
    val myListeningNote by viewModel.myListeningNote.collectAsStateWithLifecycle()
    val inAppNotifications by viewModel.inAppNotifications.collectAsStateWithLifecycle()
    val radarMatches by viewModel.radarMatches.collectAsStateWithLifecycle()
    val mutualBlendPreviews by viewModel.mutualBlendPreviews.collectAsStateWithLifecycle()
    val pendingSocialProfileHandle by viewModel.pendingSocialProfileHandle.collectAsStateWithLifecycle()
    val socialUnreadCount = remember(inAppNotifications) { inAppNotifications.count { !it.isRead } }
    val shazamHistory by viewModel.shazamHistory.collectAsStateWithLifecycle()
    val isTwinRoomMinimized by viewModel.isTwinRoomMinimized.collectAsStateWithLifecycle()
    val moodContextState by viewModel.moodContextState.collectAsStateWithLifecycle()
    val radioDjBroadcastState by viewModel.radioDjBroadcastState.collectAsStateWithLifecycle()

    val showNowPlaying by viewModel.isNowPlayingOpen.collectAsStateWithLifecycle()
    var openDspOnSheet by remember { mutableStateOf(false) }
    var openQualityOnSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var requestedSettingsCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var settingsCategoryTick by remember { mutableIntStateOf(0) }
    var showStudio by remember { mutableStateOf(false) }
    var showRecap by rememberSaveable { mutableStateOf(false) }
    var studioInitialSection by remember { mutableStateOf<StudioSection?>(null) }
    var showEditProfile by rememberSaveable { mutableStateOf(false) }
    var showDmScreen by rememberSaveable { mutableStateOf(false) }
    var showNotificationCenter by rememberSaveable { mutableStateOf(false) }
    var activeImportService by remember { mutableStateOf<ConnectedMusicService?>(null) }
    var instantLinkGuideActive by remember { mutableStateOf(false) }
    var showServiceImportSheet by remember { mutableStateOf(false) }
    var showSpotifyWebLoginDialog by remember { mutableStateOf(false) }
    var manageDialogService by remember { mutableStateOf<ConnectedMusicService?>(null) }
    var exploreAutoFocusTick by remember { mutableIntStateOf(0) }
    var activeRoastDetailSheet by remember { mutableStateOf<DynamicIslandRoastReaction?>(null) }
    var showMoodPickerSheet by remember { mutableStateOf(false) }
    var showStreakSheet by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pendingShortcutRoute by viewModel.pendingShortcutRoute.collectAsStateWithLifecycle()
    val pendingSettingsCategory by viewModel.pendingSettingsCategory.collectAsStateWithLifecycle()
    val pendingTwinDeepLink by viewModel.pendingTwinDeepLink.collectAsStateWithLifecycle()
    val spotifyAuthToast by viewModel.spotifyAuthToast.collectAsStateWithLifecycle()
    val requestedDmFriendId by viewModel.requestedDmFriendId.collectAsStateWithLifecycle()

    LaunchedEffect(requestedDmFriendId) {
        if (!requestedDmFriendId.isNullOrBlank()) {
            showDmScreen = true
        }
    }

    LaunchedEffect(pendingSettingsCategory, authState) {
        val category = pendingSettingsCategory ?: return@LaunchedEffect
        if (authState !is AuthState.Authenticated) return@LaunchedEffect
        viewModel.closeSearch()
        viewModel.closeNowPlaying()
        showStudio = false
        showRecap = false
        showEditProfile = false
        showDmScreen = false
        requestedSettingsCategory = category
        settingsCategoryTick += 1
        showSettings = true
        viewModel.consumePendingSettingsCategory()
    }

    LaunchedEffect(pendingTwinDeepLink, authState) {
        val target = pendingTwinDeepLink ?: return@LaunchedEffect
        val authed = authState as? AuthState.Authenticated ?: return@LaunchedEffect
        viewModel.closeSearch()
        viewModel.closeNowPlaying()
        showSettings = false
        showStudio = false
        showRecap = false
        showEditProfile = false
        showDmScreen = false
        showNotificationCenter = false
        showStreakSheet = false
        activeRoastDetailSheet = null
        showMoodPickerSheet = false
        viewModel.selectTab(NoctyTab.TWIN)
        viewModel.expandTwinRoom()
        val roomCode = target.roomCode?.trim()?.uppercase()
        if (!roomCode.isNullOrBlank()) {
            val nick = authed.profile.displayName.replace("\n", " ").trim().ifBlank { "Nocty Listener" }
            viewModel.joinTwinRoom(roomCode, nick)
        }
        viewModel.consumePendingTwinDeepLink()
    }

    LaunchedEffect(spotifyAuthToast) {
        val msg = spotifyAuthToast ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        viewModel.clearSpotifyAuthToast()
    }

    LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) {
            viewModel.checkForAppUpdatesIfDue()
        }
    }

    LaunchedEffect(pendingShortcutRoute, authState, userPlaylists) {
        val route = pendingShortcutRoute ?: return@LaunchedEffect
        if (authState !is AuthState.Authenticated) return@LaunchedEffect
        when (route) {
            "studio" -> {
                viewModel.closeSearch()
                viewModel.closeNowPlaying()
                showSettings = false
                showRecap = false
                studioInitialSection = null
                showStudio = true
                viewModel.consumeShortcutRoute()
            }
            "recap" -> {
                viewModel.closeSearch()
                viewModel.closeNowPlaying()
                showSettings = false
                showStudio = false
                showRecap = true
                viewModel.consumeShortcutRoute()
            }
            "latest_playlist" -> {
                viewModel.closeSearch()
                viewModel.closeNowPlaying()
                showSettings = false
                showStudio = false
                showRecap = false
                viewModel.setLibraryFilter(LibraryFilter.PLAYLISTS)
                viewModel.selectTab(NoctyTab.LIBRARY)
                val latestPlaylist = userPlaylists.lastOrNull { it.tracks.isNotEmpty() }
                if (latestPlaylist != null) {
                    viewModel.playTrack(latestPlaylist.tracks.first(), latestPlaylist.tracks)
                }
                viewModel.consumeShortcutRoute()
            }
            else -> viewModel.consumeShortcutRoute()
        }
    }

    val isIndo = settings.language == NoctyLanguage.INDONESIAN
    val lifecycleOwner = LocalLifecycleOwner.current
    var permRefreshTick by remember { mutableIntStateOf(0) }
    var permStatus by remember {
        mutableStateOf(
            NoctyPermissionStatus(
                notificationGranted = true,
                batteryUnrestricted = true,
                audioScanGranted = false,
                recordAudioGranted = false
            )
        )
    }
    LaunchedEffect(permRefreshTick, context) {
        permStatus = withContext(Dispatchers.IO) {
            PermissionCheckerHelper.checkAll(context)
        }
    }
    var sessionPromptDismissed by rememberSaveable { mutableStateOf(false) }

    val ytMusicOAuthManager = remember { YtMusicOAuthManager() }
    val ytMusicAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            ytMusicOAuthManager.parseAuthorizationResultFromIntent(context, result.data)
                .onSuccess { accessToken ->
                    viewModel.completeYtMusicOAuthAuthorization(accessToken)
                    activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
                    showServiceImportSheet = true
                }
                .onFailure { err ->
                    viewModel.reportYtMusicAuthFailure(
                        err.message ?: "Gagal membaca izin akun Google YouTube Music."
                    )
                    activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
                    showServiceImportSheet = true
                }
        } else {
            activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
            showServiceImportSheet = true
        }
    }

    val startYtMusicOAuth: () -> Unit = {
        val activity = context as? Activity
        if (activity == null) {
            activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
            showServiceImportSheet = true
        } else {
            ytMusicOAuthManager.startAuthorization(activity) { step ->
                when (step) {
                    is YtMusicAuthStep.Authorized -> {
                        viewModel.completeYtMusicOAuthAuthorization(step.accessToken)
                        activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
                        showServiceImportSheet = true
                    }
                    is YtMusicAuthStep.NeedsResolution -> {
                        runCatching {
                            ytMusicAuthLauncher.launch(IntentSenderRequest.Builder(step.intentSender).build())
                        }.onFailure { err ->
                            viewModel.reportYtMusicAuthFailure(
                                err.message ?: "Tidak dapat membuka layar persetujuan Google OAuth."
                            )
                            activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
                            showServiceImportSheet = true
                        }
                    }
                    is YtMusicAuthStep.Failed -> {
                        viewModel.reportYtMusicAuthFailure(step.message)
                        activeImportService = ConnectedMusicService.YOUTUBE_MUSIC
                        showServiceImportSheet = true
                    }
                }
            }
        }
    }

    LaunchedEffect(showServiceImportSheet, activeImportService, ytMusicConnection.isConnected) {
        if (showServiceImportSheet &&
            activeImportService == ConnectedMusicService.YOUTUBE_MUSIC &&
            !ytMusicConnection.isConnected
        ) {
            val activity = context as? Activity ?: return@LaunchedEffect
            ytMusicOAuthManager.trySilentRefreshAccessToken(
                activity = activity,
                onSilentAuthorized = { token ->
                    viewModel.completeYtMusicOAuthAuthorization(token)
                }
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
                viewModel.syncDynamicIslandOverlayService()
                InAppApkInstaller.resumePendingUpdateIfPermitted(context)
                if (viewModel.authState.value is AuthState.Authenticated) {
                    viewModel.checkForAppUpdatesOnResume()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permRefreshTick++
        if (!PermissionCheckerHelper.isBatteryOptimizationIgnored(context)) {
            PermissionCheckerHelper.openBatteryOptimizationPrompt(context)
        } else if (granted) {
            viewModel.dismissPermissionPrompt()
        }
    }

    val contextualPostNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permRefreshTick++
        viewModel.updateSettings { s -> s.copy(hasPromptedPostNotifications = true) }
    }

    LaunchedEffect(selectedTab, showNotificationCenter, settings.hasPromptedPostNotifications) {
        val enteringSocial = selectedTab == NoctyTab.TWIN || showNotificationCenter
        if (enteringSocial &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !permStatus.notificationGranted &&
            !settings.hasPromptedPostNotifications
        ) {
            viewModel.updateSettings { s -> s.copy(hasPromptedPostNotifications = true) }
            contextualPostNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    when (val currentAuth = authState) {
        is AuthState.Splash -> {
            SplashScreen()
        }

        is AuthState.Unauthenticated -> {
            WelcomeAuthGateScreen(
                isLoading = authLoading,
                errorMessage = authError,
                currentLanguage = settings.language,
                onToggleLanguage = viewModel::setLanguage,
                onGoogleSignIn = viewModel::signInWithGoogle,
                onEmailSignIn = viewModel::signInWithEmail,
                onEmailSignUp = viewModel::signUpWithEmail,
                onGuestSignIn = viewModel::enterGuestMode,
                onClearError = viewModel::clearAuthError
            )
        }

        is AuthState.Authenticated -> {
            val bgHazeState = remember { HazeState() }
            val overlayHazeState = remember { HazeState() }
            val supportsLiquidGlassBackdrop =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            val liquidGlassBackdrop = if (supportsLiquidGlassBackdrop) {
                rememberLayerBackdrop()
            } else {
                null
            }
            var isBackdropLayoutReady by remember { mutableStateOf(false) }
            val currentTrack = playbackState.currentTrack
            val recentTracks = remember(recentEntries) { recentEntries.map { it.track } }

            val showInAppTopHeader = selectedTab != NoctyTab.PROFILE &&
                selectedTab != NoctyTab.TWIN &&
                !isSearchOpen &&
                !showNowPlaying &&
                !showSettings &&
                !showStudio &&
                !showRecap &&
                !showEditProfile &&
                !showDmScreen
            val lastHistoryTrack = remember(recentEntries, picksForYou, indonesiaHits) {
                recentEntries.firstOrNull()?.track
                    ?: picksForYou.firstOrNull()
                    ?: indonesiaHits.firstOrNull()
            }
            val showMiniPlayer = (currentTrack != null || lastHistoryTrack != null) &&
                selectedTab != NoctyTab.PROFILE &&
                !isSearchOpen &&
                !showNowPlaying &&
                !showSettings &&
                !showStudio &&
                !showRecap &&
                !showEditProfile &&
                !showDmScreen

            var isScrolledCompact by remember { mutableStateOf(false) }
            var profileTabsExpanded by remember { mutableStateOf(false) }
            var scrollDepthPx by remember { mutableFloatStateOf(0f) }

            LaunchedEffect(selectedTab, isSearchOpen) {
                scrollDepthPx = 0f
                isScrolledCompact = false
                profileTabsExpanded = false
            }

            val dockNestedScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        if (consumed.y < -1f) {
                            scrollDepthPx = (scrollDepthPx - consumed.y).coerceAtMost(420f)
                            if (scrollDepthPx > 42f && !isScrolledCompact) {
                                isScrolledCompact = true
                            }
                        } else if (consumed.y > 1f) {
                            scrollDepthPx = (scrollDepthPx - consumed.y).coerceAtLeast(0f)
                            if (scrollDepthPx <= 16f && isScrolledCompact) {
                                isScrolledCompact = false
                            }
                        } else if (available.y > 14f && isScrolledCompact) {
                            // Hit top-of-list overscroll
                            scrollDepthPx = 0f
                            isScrolledCompact = false
                        }
                        return Offset.Zero
                    }
                }
            }

            val topOverlayPadding = 0.dp
            val bottomPadding = if (showMiniPlayer) 160.dp else 104.dp

            BackHandler(enabled = isSearchOpen && !showNowPlaying && !showSettings && !showStudio && !showRecap && !showEditProfile && !showDmScreen) {
                viewModel.closeSearch()
            }
            BackHandler(enabled = !isSearchOpen && selectedTab != NoctyTab.HOME && !showNowPlaying && !showSettings && !showStudio && !showRecap && !showEditProfile && !showDmScreen) {
                viewModel.selectTab(NoctyTab.HOME)
            }

            CompositionLocalProvider(LocalLiquidGlassBackdrop provides liquidGlassBackdrop) {
            Box(modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    if (!isBackdropLayoutReady) isBackdropLayoutReady = true
                }
                .then(
                    if (supportsLiquidGlassBackdrop && isBackdropLayoutReady && liquidGlassBackdrop != null) {
                        runCatching {
                            Modifier.layerBackdrop(liquidGlassBackdrop)
                        }.getOrElse { Modifier }
                    } else {
                        Modifier
                    }
                )
            ) {
                AtmosphericMeshGlow(
                    primaryGlow = if (currentTrack != null) playbackState.dominantColor else Color.Transparent,
                    secondaryGlow = if (currentTrack != null) playbackState.secondaryGlowColor else Color.Transparent,
                    tertiaryGlow = if (currentTrack != null) playbackState.tertiaryGlowColor else Color.Transparent,
                    isPlaying = playbackState.isPlaying,
                    modifier = Modifier.hazeSource(bgHazeState)
                )

                CompositionLocalProvider(LocalBackgroundHazeState provides bgHazeState) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(dockNestedScrollConnection)
                            .hazeSource(overlayHazeState)
                    ) {
                        AnimatedVisibility(
                            visible = showInAppTopHeader,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            NoctyInAppTopHeaderBar(
                                activeTrack = currentTrack,
                                fallbackTrack = lastHistoryTrack,
                                isPlaying = playbackState.isPlaying,
                                positionMs = playbackState.positionMs,
                                moodState = moodContextState,
                                roastReaction = islandRoastReaction,
                                incomingNotification = incomingIslandNotification,
                                unreadNotificationsCount = dmUnreadCount + socialUnreadCount,
                                onTapStatusPill = {
                                    if (currentTrack != null) {
                                        openDspOnSheet = false
                                        openQualityOnSheet = false
                                        viewModel.openNowPlaying()
                                    } else if (lastHistoryTrack != null) {
                                        val resumeQueue = recentTracks.ifEmpty { listOf(lastHistoryTrack) }
                                        viewModel.playTrack(lastHistoryTrack, resumeQueue)
                                        openDspOnSheet = false
                                        openQualityOnSheet = false
                                        viewModel.openNowPlaying()
                                    }
                                },
                                onTapMoodPill = {
                                    viewModel.refreshMoodContextSignals()
                                    showMoodPickerSheet = true
                                },
                                onTapRoast = { reaction ->
                                    activeRoastDetailSheet = reaction
                                    viewModel.dismissIslandRoast()
                                },
                                onSearchClick = {
                                    viewModel.closeSearch()
                                    viewModel.selectTab(NoctyTab.EXPLORE)
                                    exploreAutoFocusTick += 1
                                },
                                onNotificationsClick = {
                                    if (islandRoastReaction != null) {
                                        activeRoastDetailSheet = islandRoastReaction
                                        viewModel.dismissIslandRoast()
                                    } else {
                                        showNotificationCenter = true
                                    }
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                        AnimatedContent(
                            targetState = isSearchOpen,
                            transitionSpec = {
                                val spec = spring<Float>(dampingRatio = 0.84f, stiffness = 420f)
                                (fadeIn(spec) + scaleIn(initialScale = 0.96f, animationSpec = spec)) togetherWith
                                    (fadeOut(spec) + scaleOut(targetScale = 0.96f, animationSpec = spec))
                            },
                            label = "searchOverlayMorph"
                        ) { searchVisible ->
                        if (searchVisible) {
                            SearchOverlayScreen(
                                query = searchQuery,
                                results = searchResults,
                                isLoading = searchLoading,
                                recentSearches = recentSearches,
                                curatedChannels = viewModel.curatedChannels,
                                currentTrackId = currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                bottomContentPadding = bottomPadding,
                                shazamCatalogPool = (picksForYou + indonesiaHits + globalTop50).distinctBy { it.id },
                                shazamHistory = shazamHistory,
                                playlists = userPlaylists,
                                favoriteTrackIds = favoriteTracks.map { it.id }.toSet(),
                                onQueryChange = viewModel::updateSearchQuery,
                                onSubmitQuery = viewModel::submitSearch,
                                onClearHistory = viewModel::clearSearchHistory,
                                onSelectChannel = { channel -> viewModel.selectChannel(channel) },
                                onPlayTrack = viewModel::playTrack,
                                onPlayNext = viewModel::playNextTrack,
                                onAddToQueue = viewModel::addToQueue,
                                onDownloadOffline = viewModel::downloadTrackOffline,
                                onAddToPlaylist = viewModel::addTrackToPlaylist,
                                onCreatePlaylistWithTrack = { name, track -> viewModel.createPlaylist(name, track) },
                                onRecordShazamMatch = viewModel::recordShazamRecognition,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenArtist = viewModel::openArtistProfile,
                                onClose = viewModel::closeSearch
                            )
                        } else {
                            when (selectedTab) {
                                NoctyTab.HOME -> HomeScreen(
                                    profile = currentAuth.profile,
                                    indonesiaHits = indonesiaHits,
                                    globalTop50 = globalTop50,
                                    picksForYou = picksForYou,
                                    recentTracks = recentTracks,
                                    curatedChannels = viewModel.curatedChannels,
                                    selectedChannelId = selectedChannelId,
                                    channelTracks = channelTracks,
                                    currentTrackId = currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    isLoading = homeLoading,
                                    topOverlayPadding = topOverlayPadding,
                                    bottomContentPadding = bottomPadding,
                                    hasIntegratedTopHeader = showInAppTopHeader,
                                    onOpenSettings = {
                                        viewModel.refreshCacheSize()
                                        showSettings = true
                                    },
                                    onOpenStudio = {
                                        studioInitialSection = null
                                        showStudio = true
                                    },
                                    onOpenRecap = { showRecap = true },
                                    onRefreshFeed = { viewModel.refreshHomeFeed(forceRefresh = true) },
                                    onSelectChannel = viewModel::selectChannel,
                                    onPlayTrack = viewModel::playTrack,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenArtist = viewModel::openArtistProfile,
                                    onOpenProfile = { viewModel.selectTab(NoctyTab.PROFILE) },
                                    viralIndonesia = viralIndonesia,
                                    newReleases = newReleases,
                                    isRefreshing = homeRefreshing,
                                    onPullToRefresh = { viewModel.refreshHomeFeed(forceRefresh = true) },
                                    radioDjRoast = radioDjRoast,
                                    onDismissRadioDj = viewModel::dismissRadioDjRoast,
                                    onMakeRadioDjSpicy = viewModel::makeRadioDjRoastSpicier,
                                    onShareRadioDjCard = { card ->
                                        scope.launch {
                                            val headline = if (isIndo) card.headlineId else card.headlineEn
                                            val text = if (isIndo) {
                                                if (card.isSpicy) card.spicyCommentaryId else card.commentaryId
                                            } else {
                                                if (card.isSpicy) card.spicyCommentaryEn else card.commentaryEn
                                            }
                                            val bmp = renderLiveRoastBitmap9x16(
                                                context = context,
                                                emoji = card.emoji,
                                                badge = "SIARAN MALAM • ${card.repeatCount}x",
                                                headline = headline,
                                                commentary = text,
                                                username = currentAuth.profile.username,
                                                track = card.track
                                            )
                                            shareSocialCardBitmap(
                                                context = context,
                                                fileName = "nocty_radio_dj_${card.id}.png",
                                                shareText = text,
                                                chooserTitle = if (isIndo) "Bagikan Kartu Roast 9:16" else "Share Roast Card 9:16",
                                                bitmap = bmp
                                            )
                                        }
                                    },
                                    streakState = streakState,
                                    onOpenStreak = { showStreakSheet = true }
                                )

                                NoctyTab.EXPLORE -> ExploreScreen(
                                    query = searchQuery,
                                    searchResults = searchResults,
                                    isSearchLoading = searchLoading,
                                    recentSearches = recentSearches,
                                    shazamHistory = shazamHistory,
                                    curatedChannels = viewModel.curatedChannels,
                                    selectedChannelId = selectedChannelId,
                                    channelTracks = channelTracks,
                                    indonesiaHits = indonesiaHits,
                                    globalTop50 = globalTop50,
                                    currentTrackId = currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    topOverlayPadding = topOverlayPadding,
                                    bottomContentPadding = bottomPadding,
                                    playlists = userPlaylists,
                                    favoriteTrackIds = favoriteTracks.map { it.id }.toSet(),
                                    hasIntegratedTopHeader = showInAppTopHeader,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSubmitQuery = viewModel::submitSearch,
                                    onClearHistory = viewModel::clearSearchHistory,
                                    onRecordShazamMatch = viewModel::recordShazamRecognition,
                                    onSelectChannel = { channel -> viewModel.selectChannel(channel) },
                                    onPlayTrack = viewModel::playTrack,
                                    onPlayNext = viewModel::playNextTrack,
                                    onAddToQueue = viewModel::addToQueue,
                                    onDownloadOffline = viewModel::downloadTrackOffline,
                                    onAddToPlaylist = viewModel::addTrackToPlaylist,
                                    onCreatePlaylistWithTrack = { name, track -> viewModel.createPlaylist(name, track) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenArtist = viewModel::openArtistProfile,
                                    autoFocusTick = exploreAutoFocusTick,
                                    isRefreshing = homeRefreshing,
                                    onPullToRefresh = { viewModel.refreshHomeFeed(forceRefresh = true) }
                                )

                                NoctyTab.LIBRARY -> LibraryScreen(
                                    activeFilter = libraryFilter,
                                    playlists = userPlaylists,
                                    likedTracks = favoriteTracks,
                                    localAudioTracks = localAudioTracks,
                                    currentTrackId = currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    isScanningLocalAudio = scanningLocalAudio,
                                    topOverlayPadding = topOverlayPadding,
                                    bottomContentPadding = bottomPadding,
                                    hasIntegratedTopHeader = showInAppTopHeader,
                                    spotifyConnection = spotifyConnection,
                                    ytMusicConnection = ytMusicConnection,
                                    onOpenServiceImportSheet = { service ->
                                        viewModel.clearImportProgress()
                                        activeImportService = service
                                        showServiceImportSheet = true
                                    },
                                    onSelectFilter = viewModel::setLibraryFilter,
                                    onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                    onOpenStudio = {
                                        studioInitialSection = null
                                        showStudio = true
                                    },
                                    onScanLocalAudio = viewModel::scanDeviceMediaStoreAudio,
                                    onImportLocalAudio = viewModel::importLocalAudioUris,
                                    onPlayTrack = viewModel::playTrack,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenArtist = viewModel::openArtistProfile,
                                    onImportNoctyBackupJson = { rawJson -> viewModel.importNoctyBackupJson(rawJson) },
                                    resyncingPlaylistId = resyncingPlaylistId,
                                    onResyncPlaylist = viewModel::resyncUserPlaylist,
                                    onToggleKeepSynced = viewModel::togglePlaylistKeepSynced,
                                    isRefreshingPlaylists = isSyncingPlaylists,
                                    pendingPlaylistSyncCount = pendingPlaylistSyncCount,
                                    isCloudAccountLoggedIn = !currentAuth.profile.isGuest,
                                    onPullToRefresh = { viewModel.refreshLibraryPlaylists(manualPull = true) },
                                    onSyncPlaylistsNow = { viewModel.refreshLibraryPlaylists(manualPull = true) },
                                    onRenamePlaylist = viewModel::renamePlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                    downloadsState = downloadsState,
                                    onToggleDownloadPinned = viewModel::toggleOfflineTrackPinned,
                                    onDeleteDownload = viewModel::deleteOfflineTrack
                                )

                                NoctyTab.TWIN -> NoctySocialScreen(
                                    profile = currentAuth.profile,
                                    activeCritterId = critterState.activeCritterId,
                                    currentTrack = currentTrack,
                                    isPlaying = playbackState.isPlaying,
                                    recentTracks = recentTracks,
                                    favoriteTracks = favoriteTracks,
                                    fallbackTracks = (picksForYou + indonesiaHits + globalTop50).distinctBy { it.id },
                                    myListeningNote = myListeningNote,
                                    socialUsers = socialUsers,
                                    remoteSearchResults = remoteSocialSearchResults,
                                    isSearchingUsers = socialSearchLoading,
                                    radarMatches = radarMatches,
                                    socialFeed = socialFeed,
                                    mutualBlends = mutualBlendPreviews,
                                    dmThreads = dmThreads,
                                    dmUnreadCount = dmUnreadCount,
                                    unreadNotificationsCount = dmUnreadCount + socialUnreadCount,
                                    pendingProfileHandle = pendingSocialProfileHandle,
                                    onConsumePendingProfileHandle = viewModel::consumePendingSocialProfileHandle,
                                    onSearchSocialUsers = viewModel::searchSocialUsers,
                                    onUpdateListeningNote = viewModel::updateMyListeningNote,
                                    onToggleFollowUser = viewModel::toggleFollowSocialUser,
                                    onReactToNote = viewModel::reactToSocialNote,
                                    onToggleLikeFeed = viewModel::toggleLikeSocialFeed,
                                    onCommentOnFeed = viewModel::commentOnSocialFeed,
                                    onSendSongToFriend = viewModel::sendSongToFriend,
                                    onInviteFriendToTwin = viewModel::inviteFriendToTwin,
                                    onSaveBlendToLibrary = viewModel::saveSocialBlendToLibrary,
                                    onOpenDm = { showDmScreen = true },
                                    onOpenDmWithHost = viewModel::openDmWithRoomHost,
                                    onOpenNotifications = { showNotificationCenter = true },
                                    onPlayTrack = viewModel::playTrack,
                                    twinState = twinState,
                                    twinServerUrl = twinServerUrl,
                                    defaultIsPublic = settings.defaultTwinRoomPublic,
                                    snitchModeEnabled = settings.snitchModeEnabled,
                                    topOverlayPadding = topOverlayPadding,
                                    bottomContentPadding = bottomPadding,
                                    hasIntegratedTopHeader = showInAppTopHeader,
                                    onCreateTwinRoom = viewModel::createTwinRoom,
                                    onJoinTwinRoom = viewModel::joinTwinRoom,
                                    onLeaveOrEndTwinRoom = viewModel::leaveOrEndTwinRoom,
                                    onRefreshPublicRooms = viewModel::refreshPublicTwinRooms,
                                    onUpdateServerUrl = viewModel::updateTwinServerUrl,
                                    onSendTwinChat = viewModel::sendTwinChat,
                                    onSendTwinPulse = viewModel::sendTwinPulse,
                                    onQueueCurrentToTwin = viewModel::queueCurrentToTwin,
                                    onSyncPlaybackToTwin = viewModel::syncPlaybackToTwin,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onApproveTwinQueue = viewModel::approveTwinQueueItem,
                                    onRejectTwinQueue = viewModel::rejectTwinQueueItem,
                                    onUpdateTwinPresence = viewModel::updateTwinPresence,
                                    onToggleSnitchMode = viewModel::toggleSnitchMode,
                                    onToggleTwinVoiceJoin = viewModel::toggleTwinVoiceJoin,
                                    onToggleTwinVoiceMute = viewModel::toggleTwinVoiceMute,
                                    onSetTwinVoiceSpeaking = viewModel::setTwinVoiceSpeaking,
                                    isTwinRoomMinimized = isTwinRoomMinimized,
                                    onMinimizeTwinRoom = viewModel::minimizeTwinRoom,
                                    onExpandTwinRoom = viewModel::expandTwinRoom
                                )

                                NoctyTab.PROFILE -> ProfileScreen(
                                    profile = currentAuth.profile,
                                    favoriteTracks = favoriteTracks,
                                    recentEntries = recentEntries,
                                    fallbackTracks = (picksForYou + indonesiaHits).distinctBy { it.id },
                                    spaceCards = spaceCards,
                                    currentTrack = currentTrack,
                                    isPlaying = playbackState.isPlaying,
                                    recapSummary = viewModel.buildRecapSummary(currentAuth.profile),
                                    lyricWhispers = lyricWhispers,
                                    critterState = critterState,
                                    capsuleOutcome = capsuleOutcome,
                                    profileBackgroundMode = settings.profileBackgroundMode,
                                    profileCustomMediaUri = settings.profileCustomMediaUri,
                                    profileBackgroundBlur = settings.profileBackgroundBlur,
                                    profileBackgroundDim = settings.profileBackgroundDim,
                                    profileBackgroundMonochrome = settings.profileBackgroundMonochrome,
                                    topOverlayPadding = topOverlayPadding,
                                    bottomContentPadding = bottomPadding,
                                    onNavigateBack = { viewModel.selectTab(NoctyTab.HOME) },
                                    onOpenEditProfile = { showEditProfile = true },
                                    onOpenSettings = {
                                        viewModel.refreshCacheSize()
                                        showSettings = true
                                    },
                                    onOpenStudio = {
                                        studioInitialSection = null
                                        showStudio = true
                                    },
                                    onOpenStudioSection = { sec ->
                                        studioInitialSection = sec
                                        showStudio = true
                                    },
                                    onOpenSlipStudio = {
                                        studioInitialSection = StudioSection.SLIP_NOCTY
                                        showStudio = true
                                    },
                                    onOpenRecap = { showRecap = true },
                                    onOpenTwin = { viewModel.selectTab(NoctyTab.TWIN) },
                                    onOpenDm = { showDmScreen = true },
                                    dmUnreadCount = dmUnreadCount,
                                    spotifyConnection = spotifyConnection,
                                    ytMusicConnection = ytMusicConnection,
                                    onConnectServiceClick = { svc ->
                                        launchServiceAuthFlow(
                                            context = context,
                                            service = svc,
                                            onRequestGoogleAccountPicker = startYtMusicOAuth,
                                            onShowSpotifyInstantSyncGuide = {
                                                activeImportService = ConnectedMusicService.SPOTIFY
                                                instantLinkGuideActive = true
                                                showServiceImportSheet = true
                                            },
                                            onOpenSpotifyLogin = {
                                                showSpotifyWebLoginDialog = true
                                            }
                                        )
                                    },
                                    onManageServiceClick = { svc -> manageDialogService = svc },
                                    onPlayTrack = viewModel::playTrack,
                                    onUpdateSpaceCard = viewModel::updateSpaceCard,
                                    onSaveLyricWhisper = viewModel::saveLyricWhisper,
                                    onSelectCritter = viewModel::selectActiveCritter,
                                    onOpenCapsule = viewModel::openMysteryVinylCapsule,
                                    onDismissCapsule = viewModel::dismissCapsuleOutcome,
                                    onOpenStreak = { showStreakSheet = true }
                                )
                            }
                        }
                        }
                        }
                    }

                    // Progressive blur + smooth dark gradient fade behind Mini Player & Floating Bottom Nav
                    val showBottomBlurScrim = !isSearchOpen &&
                        !showNowPlaying &&
                        !showSettings &&
                        !showStudio &&
                        !showRecap &&
                        !showEditProfile &&
                        !showDmScreen
                    if (showBottomBlurScrim) {
                        BottomProgressiveBlurOverlay(
                            hazeState = overlayHazeState,
                            hasMiniPlayer = showMiniPlayer,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Unified 3-Mode Morphing Liquid Glass Bottom Navigation & Mini Player
                    Ios26UnifiedMorphingDock(
                        selectedTab = selectedTab,
                        isSearchOpen = isSearchOpen,
                        isScrolledCompact = isScrolledCompact,
                        profileTabsExpanded = profileTabsExpanded,
                        hazeState = overlayHazeState,
                        profile = currentAuth.profile,
                        currentTrack = currentTrack,
                        resumeFallbackTrack = lastHistoryTrack,
                        isPlaying = playbackState.isPlaying,
                        isBuffering = (playbackState.isBuffering || playbackState.isResolvingStream || playbackState.isConnecting) && playbackState.playbackError == null,
                        positionMs = playbackState.positionMs,
                        durationMs = playbackState.durationMs,
                        dominantGlow = playbackState.dominantColor,
                        playbackError = playbackState.playbackError,
                        profileStatus = settings.profileActivityStatus,
                        onSelectTab = { tab ->
                            if (isSearchOpen) {
                                viewModel.closeSearch()
                                viewModel.selectTab(tab)
                            } else {
                                viewModel.selectTab(tab)
                            }
                            if (tab == NoctyTab.EXPLORE) {
                                exploreAutoFocusTick += 1
                            }
                        },
                        onExpandFromCompact = {
                            scrollDepthPx = 0f
                            isScrolledCompact = false
                        },
                        onToggleProfileTabsExpanded = { expanded ->
                            profileTabsExpanded = expanded
                        },
                        onSelectProfileStatus = viewModel::setProfileActivityStatus,
                        onOpenNowPlaying = {
                            openDspOnSheet = false
                            openQualityOnSheet = false
                            viewModel.openNowPlaying()
                        },
                        onPlayResumeTrack = { resumeTrack ->
                            val resumeQueue = recentTracks.ifEmpty { listOf(resumeTrack) }
                            viewModel.playTrack(resumeTrack, resumeQueue)
                        },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipNext,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp)
                    )
                }

                // Complete Native Settings Screen
                AnimatedVisibility(
                    visible = showSettings,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 }
                ) {
                    SettingsScreen(
                        profile = currentAuth.profile,
                        settings = settings,
                        currentTrack = currentTrack,
                        cacheSizeMb = cacheSizeMb,
                        deviceIslandInfo = viewModel.deviceIslandInfo,
                        appUpdateChecking = appUpdateChecking,
                        appUpdateInfo = appUpdateInfo,
                        dominantGlow = playbackState.dominantColor,
                        secondaryGlow = playbackState.secondaryGlowColor,
                        spotifyConnection = spotifyConnection,
                        ytMusicConnection = ytMusicConnection,
                        onConnectServiceClick = { svc ->
                            launchServiceAuthFlow(
                                context = context,
                                service = svc,
                                onRequestGoogleAccountPicker = startYtMusicOAuth,
                                onShowSpotifyInstantSyncGuide = {
                                    activeImportService = ConnectedMusicService.SPOTIFY
                                    instantLinkGuideActive = true
                                    showServiceImportSheet = true
                                },
                                onOpenSpotifyLogin = {
                                    showSpotifyWebLoginDialog = true
                                }
                            )
                        },
                        onManageServiceClick = { svc -> manageDialogService = svc },
                        onUpdateSettings = viewModel::updateSettings,
                        onApplyPerformancePreset = viewModel::applyPerformancePreset,
                        onSaveBenchmarkResult = viewModel::saveBenchmarkResult,
                        onTestNotificationMorph = viewModel::triggerNotificationMorphPreview,
                        onCheckForAppUpdates = { viewModel.checkForAppUpdates() },
                        onSetLanguage = viewModel::setLanguage,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetAudioQuality = viewModel::setAudioQuality,
                        onOpenDsp = {
                            if (currentTrack == null) {
                                val fallback = picksForYou.firstOrNull() ?: indonesiaHits.firstOrNull()
                                if (fallback != null) viewModel.playTrack(fallback)
                            }
                            showSettings = false
                            openDspOnSheet = true
                            viewModel.openNowPlaying()
                        },
                        onOpenStudio = {
                            showSettings = false
                            studioInitialSection = null
                            showStudio = true
                        },
                        onOpenEditProfile = {
                            showSettings = false
                            showEditProfile = true
                        },
                        onScanLocalAudio = viewModel::scanDeviceMediaStoreAudio,
                        onImportLocalAudio = viewModel::importLocalAudioUris,
                        onSelectAppIcon = viewModel::setActiveAppIcon,
                        downloadsState = downloadsState,
                        onPlayOfflineTrack = { offlineTrack -> viewModel.playTrack(offlineTrack) },
                        onToggleDownloadPinned = viewModel::toggleOfflineTrackPinned,
                        onDeleteDownload = viewModel::deleteOfflineTrack,
                        onClearCache = viewModel::clearAllCaches,
                        onSignOut = {
                            requestedSettingsCategory = null
                            showSettings = false
                            viewModel.signOut()
                        },
                        onClose = {
                            requestedSettingsCategory = null
                            showSettings = false
                        },
                        initialCategory = requestedSettingsCategory,
                        categoryNavTick = settingsCategoryTick,
                        isTestingRadioVoice = radioDjBroadcastState.isLoading || radioDjBroadcastState.isSpeaking,
                        onTestRadioDjVoice = viewModel::testRadioDjVoice
                    )
                }

                // Full-Screen Edit Profile Screen
                AnimatedVisibility(
                    visible = showEditProfile,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 }
                ) {
                    EditProfileScreen(
                        profile = currentAuth.profile,
                        settings = settings,
                        currentTrack = currentTrack,
                        fallbackTracks = (picksForYou + indonesiaHits + globalTop50).distinctBy { it.id },
                        unlockedCritterCount = critterState.unlockedCritterIds.size,
                        onSearchCoverTracks = viewModel::searchCoverArtTracks,
                        onSaveFullProfile = { name, handle, bio, moodStatus, externalLink, avatarUri, tags, bgMode, mediaUri, blur, dim, mono ->
                            viewModel.updateFullProfile(
                                displayName = name,
                                username = handle,
                                bio = bio,
                                moodStatus = moodStatus,
                                externalLink = externalLink,
                                localAvatarUri = avatarUri,
                                moodTags = tags,
                                profileBackgroundMode = bgMode,
                                profileCustomMediaUri = mediaUri,
                                profileBackgroundBlur = blur,
                                profileBackgroundDim = dim,
                                profileBackgroundMonochrome = mono
                            )
                            showEditProfile = false
                        },
                        onSignOut = {
                            showEditProfile = false
                            viewModel.signOut()
                        },
                        onCancel = { showEditProfile = false }
                    )
                }

                // Nocty Studio Screen (Audio DSP, Ambient Mixer, Lyric Card Maker)
                AnimatedVisibility(
                    visible = showStudio,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 }
                ) {
                    NoctyStudioScreen(
                        dspState = playbackState.dspState,
                        ambientLayers = ambientLayers,
                        currentTrack = currentTrack,
                        fallbackTrack = picksForYou.firstOrNull() ?: indonesiaHits.firstOrNull(),
                        dominantColor = playbackState.dominantColor,
                        secondaryColor = playbackState.secondaryGlowColor,
                        profile = currentAuth.profile,
                        recapSummary = viewModel.buildRecapSummary(currentAuth.profile),
                        recentTracks = recentTracks,
                        playEvents = playHistoryEvents,
                        recentEntries = recentEntries,
                        favoriteTracks = favoriteTracks,
                        dmThreads = dmThreads,
                        fallbackPool = (picksForYou + indonesiaHits + globalTop50).distinctBy { it.id },
                        initialSection = studioInitialSection,
                        lyricWhispers = lyricWhispers,
                        lyrics = lyrics,
                        activeCritterId = critterState.activeCritterId,
                        onSaveLyricWhisper = viewModel::saveLyricWhisper,
                        onPlayTrack = viewModel::playTrack,
                        onSlipShared = viewModel::markSlipShared,
                        onApplyStudioPreset = viewModel::applyStudioPreset,
                        onApplyEqPreset = viewModel::applyEqPreset,
                        onUpdateEqBand = viewModel::updateEqBand,
                        onSetBassBoost = viewModel::setBassBoost,
                        onSetReverbPreset = viewModel::setReverbPreset,
                        onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                        onSetPitchLock = viewModel::setPitchLock,
                        onSetLoudnessGain = viewModel::setLoudnessGain,
                        onToggleAmbientLayer = viewModel::toggleAmbientLayer,
                        onSetAmbientVolume = viewModel::setAmbientLayerVolume,
                        onMuteAllAmbient = viewModel::muteAllAmbient,
                        isPlaying = playbackState.isPlaying,
                        sleepTimerRemainingSec = playbackState.sleepTimerRemainingSec,
                        sleepTimerEndOfTrack = playbackState.sleepTimerEndOfTrack,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onClose = { showStudio = false }
                    )
                }

                // Full-screen Auvalys-style Nocty Recap Overlay
                AnimatedVisibility(
                    visible = showRecap,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 }
                ) {
                    NoctyRecapScreen(
                        profile = currentAuth.profile,
                        playEvents = playHistoryEvents,
                        recentEntries = recentEntries,
                        favoriteTracks = favoriteTracks,
                        fallbackPool = (picksForYou + indonesiaHits + globalTop50).distinctBy { it.id },
                        activeCritterId = critterState.activeCritterId,
                        isPlaying = playbackState.isPlaying,
                        onPlayTrack = viewModel::playTrack,
                        onClose = { showRecap = false }
                    )
                }

                // Full-screen Now Playing Sheet (rendered above overlays when triggered)
                AnimatedVisibility(
                    visible = showNowPlaying && currentTrack != null,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it }
                ) {
                    val activeTrack = currentTrack
                    val currentDownloadStatus = remember(activeTrack?.id, downloadsState) {
                        runCatching {
                            downloadsState[activeTrack?.id]?.status?.let { TrackDownloadStatus.valueOf(it) }
                        }.getOrNull() ?: TrackDownloadStatus.NONE
                    }
                    NowPlayingSheet(
                        playbackState = playbackState,
                        lyrics = lyrics,
                        lyricsLoading = lyricsLoading,
                        lyricOffsetMs = lyricOffsetMs,
                        lyricWhisper = activeTrack?.let { lyricWhispers[it.id] },
                        playlists = userPlaylists,
                        downloadStatus = currentDownloadStatus,
                        activeCritterId = critterState.activeCritterId,
                        dailyStreak = currentAuth.profile.dailyStreak,
                        crittersAnimationEnabled = settings.crittersAnimationEnabled,
                        showDspModalInitial = openDspOnSheet,
                        showQualityModalInitial = openQualityOnSheet,
                        onDismiss = {
                            viewModel.closeNowPlaying()
                            openDspOnSheet = false
                            openQualityOnSheet = false
                        },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSeekTo = viewModel::seekTo,
                        onSkipNext = viewModel::skipNext,
                        onSkipPrevious = viewModel::skipPrevious,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDownloadOffline = viewModel::downloadTrackOffline,
                        onSelectTrackFromQueue = { t -> viewModel.playTrack(t, playbackState.queue) },
                        onSetSleepTimer = viewModel::setSleepTimer,
                        onAdjustLyricOffset = viewModel::adjustLyricOffset,
                        onResetLyricOffset = viewModel::resetLyricOffset,
                        onApplyEqPreset = viewModel::applyEqPreset,
                        onUpdateEqBand = viewModel::updateEqBand,
                        onSetBassBoost = viewModel::setBassBoost,
                        onSetReverbPreset = viewModel::setReverbPreset,
                        onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                        onSetPitchLock = viewModel::setPitchLock,
                        onApplyStudioPreset = viewModel::applyStudioPreset,
                        onSetLoudnessGain = viewModel::setLoudnessGain,
                        onSetAudioQuality = viewModel::setAudioQuality,
                        onSelectTransitionMode = viewModel::setTransitionMode,
                        onCrossfadeSecondsChange = viewModel::setCrossfadeSeconds,
                        onSaveLyricWhisper = viewModel::saveLyricWhisper,
                        onAddToPlaylist = viewModel::addTrackToPlaylist,
                        onCreatePlaylistWithTrack = { name, track -> viewModel.createPlaylist(name, track) },
                        onOpenArtistProfile = { artist ->
                            viewModel.closeNowPlaying()
                            viewModel.openArtistProfile(artist)
                        },
                        onLoadMvStreams = viewModel::loadMvStreamsForCurrentTrack,
                        onCycleMvSource = viewModel::cycleMvSource,
                        onVibeShuffle = viewModel::vibeShuffle,
                        onOpenStudio = {
                            viewModel.closeNowPlaying()
                            studioInitialSection = null
                            showStudio = true
                        },
                        onOpenTwin = {
                            viewModel.closeNowPlaying()
                            viewModel.selectTab(NoctyTab.TWIN)
                        },
                        onOpenIslandSettings = {
                            viewModel.closeNowPlaying()
                            viewModel.refreshCacheSize()
                            showSettings = true
                        },
                        onOpenSlipNocty = {
                            viewModel.closeNowPlaying()
                            studioInitialSection = StudioSection.SLIP_NOCTY
                            showStudio = true
                        },
                        onRetryPlayback = viewModel::retryCurrentTrack,
                        moodContextState = moodContextState,
                        onSelectMoodOverride = viewModel::setManualMoodOverride,
                        radioDjRoast = radioDjRoast,
                        onDismissRadioDj = viewModel::dismissRadioDjRoast,
                        onMakeRadioDjSpicy = viewModel::makeRadioDjRoastSpicier,
                        onShareRadioDjCard = { card ->
                            scope.launch {
                                val headline = if (isIndo) card.headlineId else card.headlineEn
                                val text = if (isIndo) {
                                    if (card.isSpicy) card.spicyCommentaryId else card.commentaryId
                                } else {
                                    if (card.isSpicy) card.spicyCommentaryEn else card.commentaryEn
                                }
                                val bmp = renderLiveRoastBitmap9x16(
                                    context = context,
                                    emoji = card.emoji,
                                    badge = "SIARAN MALAM • ${card.repeatCount}x",
                                    headline = headline,
                                    commentary = text,
                                    username = currentAuth.profile.username,
                                    track = card.track
                                )
                                shareSocialCardBitmap(
                                    context = context,
                                    fileName = "nocty_radio_dj_${card.id}.png",
                                    shareText = text,
                                    chooserTitle = if (isIndo) "Bagikan Kartu Roast 9:16" else "Share Roast Card 9:16",
                                    bitmap = bmp
                                )
                            }
                        },
                        onOpenAmbientClock = {
                            viewModel.closeNowPlaying()
                            studioInitialSection = StudioSection.AMBIENT_CLOCK
                            showStudio = true
                        },
                        aiRadioDjEnabled = settings.aiRadioDjEnabled,
                        radioDjBroadcastState = radioDjBroadcastState,
                        onToggleAiRadioDj = viewModel::toggleAiRadioDj,
                        onTriggerMiniPodcast = viewModel::triggerManualMiniPodcast,
                        onStopRadioDjBroadcast = viewModel::stopActiveDjBroadcast
                    )
                }

                // Full-screen Nocty DM Mutual Friends Inbox & Chat Room
                AnimatedVisibility(
                    visible = showDmScreen,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 }
                ) {
                    NoctyDmScreen(
                        threads = dmThreads,
                        currentTrack = currentTrack,
                        knownTracks = (recentTracks + favoriteTracks + picksForYou + indonesiaHits).distinctBy { it.id },
                        lyricWhispers = lyricWhispers,
                        onBack = { showDmScreen = false },
                        onMarkThreadRead = viewModel::markDmThreadRead,
                        onSendMessage = viewModel::sendDmMessage,
                        onReactMessage = viewModel::reactDmMessage,
                        onDeleteMessage = viewModel::deleteDmMessage,
                        onPlayTrack = viewModel::playTrack,
                        onOpenTwinLounge = { track ->
                            showDmScreen = false
                            if (track != null && currentTrack?.id != track.id) {
                                viewModel.playTrack(track)
                            }
                            viewModel.selectTab(NoctyTab.TWIN)
                        },
                        snitchModeEnabled = settings.snitchModeEnabled,
                        onToggleSnitchMode = viewModel::toggleSnitchMode,
                        initialFriendId = requestedDmFriendId,
                        onConsumedInitialFriendId = viewModel::consumeRequestedDmFriendId
                    )
                }

                // Dynamic Island Spontaneous Roast Detail Sheet (9:16 Save & Share)
                activeRoastDetailSheet?.let { reaction ->
                    val roastSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    val badge = if (isIndo) reaction.badgeId else reaction.badgeEn
                    val headline = if (isIndo) reaction.shortLineId else reaction.shortLineEn
                    val fullText = if (isIndo) reaction.fullRoastId else reaction.fullRoastEn
                    ModalBottomSheet(
                        onDismissRequest = { activeRoastDetailSheet = null },
                        sheetState = roastSheetState,
                        containerColor = Color(0xF414161E),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IosEmojiText(
                                    text = reaction.emoji,
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Column {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NoctyPalette.CyanPrism
                                    )
                                    IosEmojiText(
                                        text = headline,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            IosEmojiText(
                                text = fullText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val bmp = renderLiveRoastBitmap9x16(
                                                context = context,
                                                emoji = reaction.emoji,
                                                badge = badge,
                                                headline = headline,
                                                commentary = fullText,
                                                username = currentAuth.profile.username,
                                                track = reaction.track
                                            )
                                            val ok = saveSocialCardBitmapToGallery(
                                                context = context,
                                                filePrefix = "nocty_roast_story",
                                                bitmap = bmp
                                            )
                                            Toast.makeText(
                                                context,
                                                if (ok) {
                                                    if (isIndo) "Story 9:16 tersimpan di Pictures/NOCTY!" else "9:16 Story saved to Pictures/NOCTY!"
                                                } else {
                                                    if (isIndo) "Gagal menyimpan Story." else "Failed to save Story."
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            activeRoastDetailSheet = null
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(if (isIndo) "Simpan Story 9:16" else "Save Story 9:16")
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val bmp = renderLiveRoastBitmap9x16(
                                                context = context,
                                                emoji = reaction.emoji,
                                                badge = badge,
                                                headline = headline,
                                                commentary = fullText,
                                                username = currentAuth.profile.username,
                                                track = reaction.track
                                            )
                                            shareSocialCardBitmap(
                                                context = context,
                                                fileName = "nocty_roast_${reaction.id}.png",
                                                shareText = fullText,
                                                chooserTitle = if (isIndo) "Bagikan Roast 9:16" else "Share Roast 9:16",
                                                bitmap = bmp
                                            )
                                            activeRoastDetailSheet = null
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(if (isIndo) "Bagikan" else "Share")
                                }
                            }
                        }
                    }
                }

                // Zero-Paste Spotify & YouTube Music Playlist Sync Bottom Sheet
                if (showServiceImportSheet) {
                    val connState = when (activeImportService) {
                        ConnectedMusicService.SPOTIFY -> spotifyConnection
                        ConnectedMusicService.YOUTUBE_MUSIC -> ytMusicConnection
                        null -> null
                    }
                    ServiceImportBottomSheet(
                        title = activeImportService?.title ?: "Sinkronisasi Playlist",
                        initialService = activeImportService,
                        serviceConnection = connState,
                        importProgress = playlistImportProgress,
                        onRequestLogin = { svc ->
                            launchServiceAuthFlow(
                                context = context,
                                service = svc,
                                onRequestGoogleAccountPicker = startYtMusicOAuth,
                                onShowSpotifyInstantSyncGuide = {
                                    activeImportService = ConnectedMusicService.SPOTIFY
                                    instantLinkGuideActive = true
                                },
                                onOpenSpotifyLogin = {
                                    showSpotifyWebLoginDialog = true
                                }
                            )
                        },
                        onSelectServicePlaylist = viewModel::startImportServicePlaylist,
                        onSubmitPlaylistLink = viewModel::importPlaylistFromUrl,
                        onPlayMatched = { tracks ->
                            if (tracks.isNotEmpty()) {
                                viewModel.playTrack(tracks.first(), tracks)
                            }
                        },
                        onSavePlaylistToLibrary = viewModel::saveImportedPlaylistToLibrary,
                        onClearProgress = viewModel::clearImportProgress,
                        onDismiss = {
                            viewModel.clearImportProgress()
                            instantLinkGuideActive = false
                            showServiceImportSheet = false
                        },
                        onImportBackupJson = { rawJson -> viewModel.importNoctyBackupJson(rawJson) },
                        instantLinkGuideActive = instantLinkGuideActive,
                        onResyncService = { svc -> viewModel.resyncMusicService(svc) },
                        spotifyConnection = spotifyConnection,
                        ytMusicConnection = ytMusicConnection,
                        userPlaylists = userPlaylists,
                        onSyncSelectedPlaylists = viewModel::syncSelectedServicePlaylists,
                        onSearchManualMatch = viewModel::searchManualRematchTracks,
                        onResolveUnmatchedTrack = viewModel::resolveUnmatchedSyncTrack,
                        onOpenLibraryPlaylists = {
                            viewModel.setLibraryFilter(LibraryFilter.PLAYLISTS)
                            viewModel.selectTab(NoctyTab.LIBRARY)
                        }
                    )
                }

                // In-App Spotify WebView Account Connection (Zero-Paste)
                if (showSpotifyWebLoginDialog) {
                    SpotifyWebLoginDialog(
                        onSessionCaptured = { cookieHeader ->
                            showSpotifyWebLoginDialog = false
                            activeImportService = ConnectedMusicService.SPOTIFY
                            instantLinkGuideActive = false
                            showServiceImportSheet = true
                            viewModel.completeSpotifyWebViewSession(cookieHeader)
                        },
                        onFallbackManualLink = {
                            showSpotifyWebLoginDialog = false
                            activeImportService = ConnectedMusicService.SPOTIFY
                            instantLinkGuideActive = true
                            showServiceImportSheet = true
                        },
                        onDismiss = { showSpotifyWebLoginDialog = false }
                    )
                }

                // Connected Service Manager Dialog
                manageDialogService?.let { svc ->
                    val connState = if (svc == ConnectedMusicService.SPOTIFY) spotifyConnection else ytMusicConnection
                    ServiceManageDialog(
                        state = connState,
                        isHardwareVaultReady = viewModel.isEncryptedVaultReady(),
                        onOpenPlaylists = {
                            viewModel.clearImportProgress()
                            activeImportService = svc
                            showServiceImportSheet = true
                        },
                        onDisconnect = { viewModel.disconnectMusicService(svc) },
                        onDismiss = { manageDialogService = null },
                        onResync = { viewModel.resyncMusicService(svc) }
                    )
                }

                // Artist Profile Modal
                artistProfile?.let { artistData ->
                    ArtistProfileDialog(
                        artistData = artistData,
                        isLoading = artistLoading,
                        onPlayTrack = viewModel::playTrack,
                        onDismiss = viewModel::closeArtistProfile
                    )
                }

                // Quick Mood Picker Modal (opened from Top Header Pill mood badge)
                if (showMoodPickerSheet) {
                    MoodQuickPickerSheet(
                        moodState = moodContextState,
                        onSelectMood = viewModel::setManualMoodOverride,
                        onDismiss = { showMoodPickerSheet = false }
                    )
                }

                if (showStreakSheet) {
                    NoctyStreakSheet(
                        profile = currentAuth.profile,
                        streakState = streakState,
                        coupleState = coupleStreakState,
                        socialUsers = socialUsers,
                        myCoupleInviteCode = viewModel.generateCoupleInviteCode(),
                        onToggleShowOnHome = viewModel::setShowStreakOnHome,
                        onPlayOneTrack = {
                            showStreakSheet = false
                            val pool = (recentTracks + picksForYou + indonesiaHits + globalTop50).distinctBy { it.id }
                            val target = currentTrack ?: pool.firstOrNull()
                            if (target != null) {
                                viewModel.playTrack(target, pool.ifEmpty { listOf(target) })
                            } else {
                                viewModel.selectTab(NoctyTab.EXPLORE)
                            }
                        },
                        onPairCoupleFriend = viewModel::pairCoupleWithFriend,
                        onPairCoupleByCode = viewModel::pairCoupleByCode,
                        onUnpairCouple = viewModel::unpairCouple,
                        onPokeCouplePartner = viewModel::markCouplePokeSent,
                        onDismiss = { showStreakSheet = false }
                    )
                }

                // In-App Notification Center Modal Sheet
                if (showNotificationCenter) {
                    NoctyNotificationCenterSheet(
                        notifications = inAppNotifications,
                        dmUnreadCount = dmUnreadCount,
                        onMarkAllRead = viewModel::markAllNotificationsRead,
                        onOpenDm = { showDmScreen = true },
                        onFollowBack = viewModel::acceptFollowBackFromNotification,
                        onPlayTrack = { item ->
                            showNotificationCenter = false
                            viewModel.playNotificationTrack(item)
                        },
                        onOpenNotificationTarget = { item ->
                            viewModel.markNotificationRead(item.id)
                            showNotificationCenter = false
                            when (item.type) {
                                NoctyNotificationType.APP_UPDATE -> {
                                    val url = item.deepLinkUri
                                        ?.takeIf { it.isNotBlank() }
                                        ?: "nocty://update-prompt"
                                    if (url.startsWith("nocty://")) {
                                        viewModel.handleLaunchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } else {
                                        viewModel.handleLaunchIntent(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("nocty://update-prompt"))
                                        )
                                    }
                                }
                                NoctyNotificationType.TWIN_INVITE -> {
                                    val code = item.twinRoomCode
                                    viewModel.selectTab(NoctyTab.TWIN)
                                    if (!code.isNullOrBlank()) {
                                        viewModel.joinTwinRoom(code, currentAuth.profile.displayName)
                                    }
                                }
                                NoctyNotificationType.NEW_FOLLOWER -> {
                                    val targetHandle = item.actorHandle ?: item.actorUserId
                                    if (!targetHandle.isNullOrBlank()) {
                                        viewModel.handleLaunchIntent(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("nocty://profile/$targetHandle"))
                                        )
                                    } else {
                                        viewModel.selectTab(NoctyTab.TWIN)
                                    }
                                }
                                NoctyNotificationType.SEND_SONG -> {
                                    if (item.attachedTrack != null) {
                                        viewModel.playNotificationTrack(item)
                                    } else {
                                        showDmScreen = true
                                    }
                                }
                                else -> viewModel.selectTab(NoctyTab.TWIN)
                            }
                        },
                        onDismiss = { showNotificationCenter = false }
                    )
                }

                // Single-Shot iOS 26 Permission Sheet (shown only once if notification/battery permissions are missing)
                val shouldShowPermissionSheet = !sessionPromptDismissed &&
                    !settings.hasDismissedPermissionPrompt &&
                    (!permStatus.notificationGranted || !permStatus.batteryUnrestricted)
                if (shouldShowPermissionSheet) {
                    GlassPermissionSheet(
                        notificationGranted = permStatus.notificationGranted,
                        batteryUnrestricted = permStatus.batteryUnrestricted,
                        onAllowNow = {
                            if (!permStatus.notificationGranted) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    PermissionCheckerHelper.openAppNotificationSettings(context)
                                }
                            } else if (!permStatus.batteryUnrestricted) {
                                PermissionCheckerHelper.openBatteryOptimizationPrompt(context)
                            }
                            sessionPromptDismissed = true
                            viewModel.dismissPermissionPrompt()
                        },
                        onDismissLater = {
                            sessionPromptDismissed = true
                            viewModel.dismissPermissionPrompt()
                        }
                    )
                }

                // Thin Non-Blocking In-App APK Download Progress Banner (0..100%)
                NoctyUpdateDownloadProgressBanner(
                    state = apkInstallState,
                    isIndonesian = isIndo,
                    hazeState = overlayHazeState,
                    onInstallNow = { InAppApkInstaller.installDownloadedApkIfAvailable(context) },
                    onRetry = { InAppApkInstaller.retryDownload(context) },
                    onCancelOrDismiss = {
                        if (apkInstallState.status == ApkInstallStatus.DOWNLOADING) {
                            InAppApkInstaller.cancelDownload(context)
                        } else {
                            InAppApkInstaller.clearErrorOrReset()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = if (showInAppTopHeader) 62.dp else 10.dp)
                )

                // Centered Dark Liquid Glass Modal during active APK download
                NoctyUpdateDownloadProgressModal(
                    state = apkInstallState,
                    isIndonesian = isIndo,
                    hazeState = overlayHazeState,
                    onCancel = { InAppApkInstaller.cancelDownload(context) }
                )

                // iOS Liquid Glass In-App Update Pop-Up
                val availableUpdate = appUpdateInfo
                if (showUpdatePromptDialog && availableUpdate?.isUpdateAvailable == true) {
                    NoctyUpdateAvailableGlassDialog(
                        updateInfo = availableUpdate,
                        isIndonesian = isIndo,
                        hazeState = overlayHazeState,
                        onUpdateNow = viewModel::startInAppUpdate,
                        onLater = viewModel::dismissUpdatePromptDialog
                    )
                }

                // Android 8.0+ Unknown Sources Permission Guide Dialog
                if (apkInstallState.status == ApkInstallStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION) {
                    NoctyUnknownSourcesGuideDialog(
                        targetVersion = apkInstallState.targetVersion.ifBlank {
                            appUpdateInfo?.latestVersion.orEmpty()
                        },
                        isIndonesian = isIndo,
                        hazeState = overlayHazeState,
                        onOpenSettings = {
                            runCatching {
                                context.startActivity(InAppApkInstaller.createManageUnknownSourcesIntent(context))
                            }
                        },
                        onCancel = { InAppApkInstaller.dismissPermissionGuide(context) }
                    )
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassPermissionSheet(
    notificationGranted: Boolean,
    batteryUnrestricted: Boolean,
    onAllowNow: () -> Unit,
    onDismissLater: () -> Unit
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissLater,
        sheetState = sheetState,
        containerColor = if (colors.isDark) Color(0xF214151A) else Color(0xF8F7F9FC),
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.textPrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = strings.permPromptTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            Text(
                text = strings.permPromptSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            LiquidGlassSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (notificationGranted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (notificationGranted) NoctyPalette.SuccessMint else colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.settingsPermNotificationTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (notificationGranted) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (notificationGranted) NoctyPalette.SuccessMint else NoctyPalette.WarmAmberGlow
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (batteryUnrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (batteryUnrestricted) NoctyPalette.SuccessMint else colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.settingsPermBatteryTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (batteryUnrestricted) strings.permStatusAllowedBadge else strings.permStatusNeededBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (batteryUnrestricted) NoctyPalette.SuccessMint else NoctyPalette.WarmAmberGlow
                        )
                    }
                }
            }

            Button(
                onClick = onAllowNow,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("perm_sheet_allow_now")
            ) {
                Text(
                    text = strings.permGrantNowButton,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = onDismissLater,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("perm_sheet_later")
            ) {
                Text(
                    text = strings.permLaterButton,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
            }
        }
    }
}
