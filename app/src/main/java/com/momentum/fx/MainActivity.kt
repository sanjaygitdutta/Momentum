package com.momentum.fx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.momentum.fx.ui.MomentumViewModel
import com.momentum.fx.ui.components.CinemaNavigationRail
import com.momentum.fx.ui.components.DockItem
import com.momentum.fx.ui.components.FloatingCinemaDock
import com.momentum.fx.ui.components.rememberAdaptiveLayoutSpec
import com.momentum.fx.ui.screens.DirectorStudioScreen
import com.momentum.fx.ui.screens.DiscoverScreen
import com.momentum.fx.ui.screens.ExportScreen
import com.momentum.fx.ui.screens.ProjectsScreen
import com.momentum.fx.ui.screens.QuickMagicScreen
import com.momentum.fx.ui.screens.SettingsScreen
import com.momentum.fx.ui.screens.WelcomeScreen
import com.momentum.fx.ui.theme.MomentumColors
import com.momentum.fx.ui.theme.MomentumTheme

private object AppRoutes {
    const val DISCOVER = "discover"
    const val STUDIO = "studio"
    const val QUICK_MAGIC = "quick_magic"
    const val PROJECTS = "projects"
    const val SETTINGS = "settings"
    const val EXPORT = "export"
}

private val cinemaDockItems = listOf(
    DockItem(AppRoutes.DISCOVER, "Home", Icons.Rounded.AutoAwesome),
    DockItem(AppRoutes.STUDIO, "Studio", Icons.Rounded.Movie),
    DockItem(AppRoutes.QUICK_MAGIC, "Magic Cam", Icons.Rounded.Videocam, isCenterOrb = true),
    DockItem(AppRoutes.PROJECTS, "Drafts", Icons.Rounded.Folder),
    DockItem(AppRoutes.SETTINGS, "Settings", Icons.Rounded.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MomentumRootApp()
        }
    }
}

@Composable
fun MomentumRootApp(viewModel: MomentumViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Google Play Memory Compliance: release unused bitmaps & audio when UI moves to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onUiHidden()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // System Photo/Video Picker for multi-clip Gallery import
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.dismissOnboardingGuide()
            viewModel.importGalleryVideos(uris)
            navController.navigate(AppRoutes.STUDIO) {
                launchSingleTop = true
            }
        }
    }

    // System Audio Picker for manual Music import (MP3 / M4A / WAV — zero extra storage permissions!)
    val musicPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomMusic(uri)
        }
    }

    fun launchGalleryImport() {
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    fun launchMusicImport() {
        musicPickerLauncher.launch(arrayOf("audio/*"))
    }

    LaunchedEffect(uiState.statusBanner) {
        uiState.statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val accentColor = Color(uiState.activeAccentHex)
    val adaptive = rememberAdaptiveLayoutSpec()

    MomentumTheme(accentColor = accentColor) {
        if (uiState.showOnboardingGuide) {
            WelcomeScreen(
                onGetStarted = viewModel::dismissOnboardingGuide,
                onImportDirectly = ::launchGalleryImport
            )
        } else {
            val onNavigateTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            Scaffold(
                containerColor = MomentumColors.ObsidianBg,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (adaptive.useNavigationRail) 18.dp else 86.dp
                        )
                    )
                }
            ) { _ ->
                Row(modifier = Modifier.fillMaxSize()) {
                    // Tablets, Foldables & Wide Landscape: sleek left-side Cinema Navigation Rail (hidden in full-screen Camera & Export)
                    if (adaptive.useNavigationRail && currentRoute != AppRoutes.EXPORT && currentRoute != AppRoutes.QUICK_MAGIC) {
                        CinemaNavigationRail(
                            items = cinemaDockItems,
                            currentRoute = currentRoute,
                            accentColor = accentColor,
                            onNavigate = onNavigateTab
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                        navController = navController,
                        startDestination = AppRoutes.DISCOVER
                    ) {
                        composable(AppRoutes.DISCOVER) {
                            DiscoverScreen(
                                uiState = uiState,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectFestivalRegion = viewModel::selectFestivalRegion,
                                onSelectCountry = viewModel::selectCelebrationCountry,
                                onLaunchTemplate = { tpl ->
                                    viewModel.selectQuickMagicTemplate(tpl)
                                    navController.navigate(AppRoutes.QUICK_MAGIC) {
                                        launchSingleTop = true
                                    }
                                },
                                onTryProFree = { tpl -> viewModel.unlockTemplateViaRewardedTrial(tpl.id) },
                                onLaunchStoryboard = { sb ->
                                    viewModel.startStoryboardProject(sb)
                                    navController.navigate(AppRoutes.STUDIO) {
                                        launchSingleTop = true
                                    }
                                },
                                onImportGalleryVideo = ::launchGalleryImport,
                                onOpenStudio = {
                                    navController.navigate(AppRoutes.STUDIO) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenPricing = {
                                    navController.navigate(AppRoutes.SETTINGS) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenGuide = viewModel::openOnboardingGuide,
                                onQuickLaunchHud = { hud ->
                                    viewModel.updateHudMode(hud)
                                    navController.navigate(AppRoutes.QUICK_MAGIC) {
                                        launchSingleTop = true
                                    }
                                },
                                onQuickLaunchCloneDuel = {
                                    if (!uiState.activeProject.cloneDuelMode) {
                                        viewModel.toggleCloneDuelMode()
                                    }
                                    navController.navigate(AppRoutes.QUICK_MAGIC) {
                                        launchSingleTop = true
                                    }
                                },
                                onVoteIdea = viewModel::toggleVoteIdea,
                                onSubmitIdea = viewModel::submitCustomFxIdea
                            )
                        }

                        composable(AppRoutes.QUICK_MAGIC) {
                            QuickMagicScreen(
                                uiState = uiState,
                                onSelectTemplate = { tpl -> viewModel.selectQuickMagicTemplate(tpl) },
                                onDragAnchor = viewModel::dragAnchor,
                                onScaleRotate = viewModel::scaleAndRotateSelectedLayer,
                                onUpdateLayer = viewModel::updateSelectedLayer,
                                onSetPlacementScope = viewModel::setSelectedLayerPlacementScope,
                                onUpdateCameraBrightness = viewModel::updateCameraBrightness,
                                onUpdateLut = viewModel::updateColorLut,
                                onUpdateHudMode = viewModel::updateHudMode,
                                onToggleAiTracking = viewModel::toggleAiTracking,
                                onVisionTracked = viewModel::onVisionTrackingUpdate,
                                onToggleGhostFrame = viewModel::toggleGhostFrame,
                                onToggleCloneDuel = viewModel::toggleCloneDuelMode,
                                onToggleGuide = viewModel::toggleShootingGuide,
                                onToggleCountdown = viewModel::toggleCountdown,
                                onPreviewSfx = viewModel::previewSelectedLayerSfx,
                                onImportGalleryVideo = ::launchGalleryImport,
                                onRecordedVideo = viewModel::attachRecordedClip,
                                onBackHome = {
                                    navController.navigate(AppRoutes.DISCOVER) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenStudio = {
                                    navController.navigate(AppRoutes.STUDIO) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(AppRoutes.STUDIO) {
                            DirectorStudioScreen(
                                uiState = uiState,
                                onBackHome = {
                                    navController.navigate(AppRoutes.DISCOVER) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onImportGalleryVideo = ::launchGalleryImport,
                                onImportCustomMusic = ::launchMusicImport,
                                onClearCustomMusic = viewModel::clearCustomMusic,
                                onVoiceoverRecorded = viewModel::attachRecordedVoiceover,
                                onClearVoiceover = viewModel::clearVoiceover,
                                onSelectClip = viewModel::selectClip,
                                onTrimClip = viewModel::trimSelectedClip,
                                onSplitClip = viewModel::splitSelectedClipAtPlayhead,
                                onUpdateClipSpeed = viewModel::updateSelectedClipSpeed,
                                onUpdateClipTransition = viewModel::updateSelectedClipTransition,
                                onRemoveClip = viewModel::removeClip,
                                onMoveClipLeft = viewModel::moveClipLeft,
                                onMoveClipRight = viewModel::moveClipRight,
                                onSelectLayer = viewModel::selectLayer,
                                onAddVfxLayer = viewModel::addVfxLayer,
                                onRemoveLayer = viewModel::removeSelectedLayer,
                                onUpdateLayer = viewModel::updateSelectedLayer,
                                onSetPlacementScope = viewModel::setSelectedLayerPlacementScope,
                                onDragAnchor = viewModel::dragAnchor,
                                onScaleRotate = viewModel::scaleAndRotateSelectedLayer,
                                onPinKeyframe = viewModel::pinKeyframeAtPlayhead,
                                onExtendLayerDuration = viewModel::extendSelectedLayerDuration,
                                onMatchLayerToFullVideo = viewModel::matchSelectedLayerToFullVideo,
                                onUpdateLut = viewModel::updateColorLut,
                                onUpdateCameraBrightness = viewModel::updateCameraBrightness,
                                onUpdateHudMode = viewModel::updateHudMode,
                                onUpdateBreakingNews = viewModel::updateBreakingNews,
                                onToggleGroundScorch = viewModel::toggleGroundScorch,
                                onToggleCloneDuel = viewModel::toggleCloneDuelMode,
                                onUpdateVoiceFx = viewModel::updateVoiceFx,
                                onUpdateAudioMix = viewModel::updateAudioMix,
                                onPreviewSfx = viewModel::previewSelectedLayerSfx,
                                onSetPlayhead = viewModel::setPlayheadMs,
                                onTogglePlay = viewModel::togglePlayback,
                                onToggleBeforeAfter = viewModel::toggleBeforeAfterSplit,
                                onSetSplitPos = viewModel::setSplitComparePosition,
                                onRenameProject = viewModel::updateProjectTitle,
                                onSaveDraft = { viewModel.saveCurrentDraft() },
                                onOpenExport = {
                                    navController.navigate(AppRoutes.EXPORT) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(AppRoutes.PROJECTS) {
                            ProjectsScreen(
                                uiState = uiState,
                                onOpenDraft = { proj ->
                                    viewModel.openDraft(proj)
                                    navController.navigate(AppRoutes.STUDIO) {
                                        launchSingleTop = true
                                    }
                                },
                                onDuplicateDraft = viewModel::duplicateDraft,
                                onDeleteDraft = viewModel::deleteDraft,
                                onCreateNew = {
                                    navController.navigate(AppRoutes.DISCOVER) {
                                        launchSingleTop = true
                                    }
                                },
                                onImportVideo = ::launchGalleryImport
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onToggleHaptics = viewModel::setHapticsEnabled,
                                onToggleDemoPro = viewModel::toggleDemoProMode,
                                onReplayWelcomeTour = viewModel::openOnboardingGuide
                            )
                        }

                        composable(AppRoutes.EXPORT) {
                            ExportScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onUpdateAspect = { viewModel.updateExportConfig(aspectRatio = it) },
                                onUpdateResolution = { viewModel.updateExportConfig(resolution = it) },
                                onUpdateFps = { viewModel.updateExportConfig(fps = it) },
                                onToggleWatermark = { viewModel.updateExportConfig(includeWatermark = it) },
                                onToggleSafeMode = { viewModel.updateExportConfig(safeCompatibilityMode = it) },
                                onToggleBreakdownReel = { viewModel.updateExportConfig(breakdownReelMode = it) },
                                onImportGalleryVideo = ::launchGalleryImport,
                                onStartExport = viewModel::startExportToGallery,
                                onCancelExport = viewModel::cancelExport,
                                onResetExport = viewModel::resetExportState,
                                onShare = { uri, target ->
                                    val intent = viewModel.buildShareIntent(uri, target)
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                        }
                    }

                        // Phones & Narrow Windows: Floating Dark-Glass Pill Navigation Dock (hidden in immersive Magic Cam, Studio & Export!)
                        if (!adaptive.useNavigationRail &&
                            currentRoute != AppRoutes.EXPORT &&
                            currentRoute != AppRoutes.QUICK_MAGIC &&
                            currentRoute != AppRoutes.STUDIO
                        ) {
                            FloatingCinemaDock(
                                items = cinemaDockItems,
                                currentRoute = currentRoute,
                                accentColor = accentColor,
                                onNavigate = onNavigateTab,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}
