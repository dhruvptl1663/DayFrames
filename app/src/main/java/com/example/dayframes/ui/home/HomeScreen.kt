package com.example.dayframes.ui.home

import com.example.dayframes.ui.components.LocalDaylineHazeState
import com.example.dayframes.ui.components.daylineHazeSource
import com.example.dayframes.ui.components.rememberDaylineHazeState
import androidx.compose.runtime.CompositionLocalProvider
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.dayframes.R
import com.example.dayframes.notifications.ReminderScheduler
import com.example.dayframes.ui.camera.MemoryReview
import com.example.dayframes.ui.components.DaylineToast
import com.example.dayframes.ui.onboarding.DaylineSettings
import com.example.dayframes.ui.onboarding.OnboardingPreferences
import com.example.dayframes.ui.theme.ambientScreenBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun HomeScreen(
    day: LocalDate,
    state: JournalState,
    journal: JournalPhotos,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onReplayOnboarding: () -> Unit = {},
    snackbar: SnackbarHostState,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceSheet by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }
    var memoriesMoodFilter by rememberSaveable { mutableStateOf<String?>(null) }

    val actions = rememberMemoryActions(journal)
    val editingPhoto = state.photos.find { it.id == actions.editingId }
    var lastEditingPhoto by remember { mutableStateOf<JournalPhoto?>(null) }
    SideEffect {
        if (editingPhoto != null) lastEditingPhoto = editingPhoto
    }
    val optionsPhoto = state.photos.find { it.id == actions.optionsId }
    val deletePhoto = state.photos.find { it.id == actions.confirmDeleteId }
    val heading = stringResource(R.string.add_memory)

    var prefs by remember { mutableStateOf(OnboardingPreferences.load(context)) }
    var settings by remember { mutableStateOf(OnboardingPreferences.loadSettings(context)) }
    var pendingReminder by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val chosen = pendingReminder
        pendingReminder = null
        if (granted && chosen != null) {
            OnboardingPreferences.updateReminder(context, true, chosen.first, chosen.second)
            ReminderScheduler.schedule(context, chosen.first, chosen.second, startTomorrow = false)
            prefs = OnboardingPreferences.load(context)
        }
    }

    val recentPlaces = remember(state.photos) {
        state.photos.mapNotNull { it.location?.trim()?.takeIf { loc -> loc.isNotEmpty() } }
            .distinct()
            .take(8)
    }

    var tab by rememberSaveable { mutableStateOf(JournalTab.Home) }
    val calendarScroll = rememberLazyListState()
    var calendarDate by rememberSaveable { mutableLongStateOf(day.toEpochDay()) }
    val activeTab = if (tab == JournalTab.Timeline) JournalTab.Calendar else tab

    BackHandler(
        enabled = editingPhoto == null && !settingsOpen && activeTab != JournalTab.Home &&
            !sourceSheet && viewing == null,
    ) {
        tab = JournalTab.Home
    }
    BackHandler(enabled = settingsOpen && editingPhoto == null && viewing == null) {
        settingsOpen = false
    }

    val journalList = rememberLazyListState()
    val homeFeedState = rememberSaveableStateHolder()
    val boardView = rememberSaveable(saver = BoardView.Saver) { BoardView() }
    var latestId by rememberSaveable { mutableStateOf<String?>(null) }
    var initializedHome by rememberSaveable { mutableStateOf(false) }
    var showAddedToast by remember { mutableStateOf(false) }
    val newestTodayId = state.photos.firstOrNull { it.date == day }?.id
    val newest = state.photos.firstOrNull()?.id

    LaunchedEffect(state.loading, newestTodayId) {
        if (!state.loading) {
            if (!initializedHome) {
                initializedHome = true
            } else if (newestTodayId != null && newestTodayId != latestId) {
                showAddedToast = true
                delay(2000L)
                showAddedToast = false
            }
        }
    }
    LaunchedEffect(newest) {
        if (newest != null) {
            if (latestId != null && newest != latestId) {
                boardView.reset()
                journalList.requestScrollToItem(0)
            }
            latestId = newest
        }
    }

    var originId by rememberSaveable { mutableStateOf<String?>(null) }
    var originPosition by rememberSaveable { mutableFloatStateOf(0f) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var restoreFocus by remember { mutableStateOf<String?>(null) }
    val selected = state.photos.find { it.id == viewing }
    LaunchedEffect(viewing, selected, state.loading) {
        if (viewing != null && selected == null && !state.loading) viewing = null
    }
    val close = { viewing = null }
    BackHandler(enabled = editingPhoto == null && viewing != null, onBack = close)

    val animated = motionEnabled()
    val route = updateTransition(selected, label = "Memory detail")
    val progress = route.animateFloat(
        transitionSpec = {
            tween(
                if (!animated) 0 else if (targetState != null) OpenMillis else ReturnMillis,
                easing = LinearEasing,
            )
        },
        label = "Photo presentation",
    ) { if (it == null) 0f else 1f }

    LaunchedEffect(route.currentState, route.targetState, route.isRunning) {
        if (!route.isRunning && route.currentState == null && route.targetState == null && originId != null) {
            restoreFocus = originId
            originId = null
            preview = null
        }
    }

    SharedTransitionLayout {
        route.AnimatedContent(
            contentKey = { it?.id },
            transitionSpec = {
                val duration = if (targetState == null) ReturnMillis else OpenMillis
                (fadeIn(tween(if (animated) duration else 0)) togetherWith
                    fadeOut(tween(if (animated) duration else 0))).using(null)
            },
        ) { detail ->
            val detailScene = this
            val photoMotion = PhotoTransition(
                this@SharedTransitionLayout,
                detailScene,
                viewing != null,
                animated && activeTab == JournalTab.Home,
            )
            if (detail != null) {
                MemoryDetail(
                    photo = detail,
                    journal = journal,
                    motion = photoMotion,
                    progress = progress,
                    origin = originPosition,
                    preview = preview?.takeIf { originId == detail.id },
                    close = close,
                    recentPlaces = recentPlaces,
                )
            } else {
                val openMemory = { photo: JournalPhoto, position: Float ->
                    if (viewing == null && !route.isRunning) {
                        originId = photo.id
                        originPosition = position
                        preview = thumbnail(photo)
                        viewing = photo.id
                    }
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .ambientScreenBackground(),
                ) {
                    val homeMotion = PhotoTransition(
                        this@SharedTransitionLayout,
                        detailScene,
                        viewing != null,
                        animated && activeTab == JournalTab.Home,
                    )

                    // Tab content is the backdrop the floating tab bar and toast blur (Figma Glass/Bar).
                    val tabHaze = rememberDaylineHazeState()
                    AnimatedContent(
                        targetState = activeTab,
                        modifier = Modifier
                            .fillMaxSize()
                            .daylineHazeSource(tabHaze)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                            ),
                        transitionSpec = {
                            if (!animated) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val forward = tabOrder(targetState) >= tabOrder(initialState)
                                val enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                                    if (forward) it / 12 else -it / 12
                                } + fadeIn(tween(210))
                                val exit = slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) {
                                    if (forward) -it / 14 else it / 14
                                } + fadeOut(tween(150))
                                enter togetherWith exit
                            }
                        },
                        label = "HomeTabContent",
                    ) { displayedTab ->
                        when (displayedTab) {
                            JournalTab.Home -> homeFeedState.SaveableStateProvider("home") {
                                DaylineHomeToday(
                                    today = day,
                                    state = state,
                                    listState = journalList,
                                    motion = homeMotion,
                                    restoreFocus = restoreFocus,
                                    onFocusRestored = { restoreFocus = null },
                                    onCamera = onCamera,
                                    onOpen = openMemory,
                                    actions = actions,
                                )
                            }
                            JournalTab.Calendar, JournalTab.Timeline -> JournalCalendar(
                                today = day,
                                selected = LocalDate.ofEpochDay(calendarDate),
                                photos = state.photos,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 84.dp),
                                list = calendarScroll,
                                loading = state.loading,
                                canAdd = !state.saving,
                                onSelect = { calendarDate = it.toEpochDay() },
                                onOpen = { photo -> openMemory(photo, 0.5f) },
                                onAdd = { sourceSheet = true },
                            )
                            JournalTab.Board -> MemoriesScreen(
                                today = day,
                                photos = state.photos,
                                initialMoodFilter = memoriesMoodFilter,
                                onConsumeInitialFilter = { memoriesMoodFilter = null },
                                modifier = Modifier.fillMaxSize(),
                                onOpen = openMemory,
                                onAdd = onCamera,
                            )
                            JournalTab.Profile -> YouProfileScreen(
                                today = day,
                                photos = state.photos,
                                profileName = settings.profileName,
                                canAdd = !state.saving && !state.loading,
                                modifier = Modifier.fillMaxSize(),
                                onCamera = onCamera,
                                onOpenSettings = { settingsOpen = true },
                                onRenameProfile = { updatedName ->
                                    val updated = settings.copy(profileName = updatedName)
                                    settings = updated
                                    OnboardingPreferences.updateSettings(context, updated)
                                },
                                onOpenPhoto = openMemory,
                                onSelectMoodFilter = { mood ->
                                    memoriesMoodFilter = mood
                                    tab = JournalTab.Board
                                },
                            )
                        }
                    }

                    CompositionLocalProvider(LocalDaylineHazeState provides tabHaze) {
                    JournalNavigation(
                        active = activeTab,
                        onSelect = { tab = it },
                        canAdd = !state.saving && !state.loading,
                        onAdd = onCamera,
                        addLabel = stringResource(R.string.camera),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    DaylineToast(
                        visible = showAddedToast,
                        message = stringResource(R.string.dayline_added_to_today),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                            .padding(top = 60.dp),
                    )
                    }

                    SnackbarHost(
                        hostState = snackbar,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 96.dp),
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = settingsOpen && editingPhoto == null,
        enter = if (animated) {
            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
        } else {
            EnterTransition.None
        },
        exit = if (animated) {
            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180))
        } else {
            ExitTransition.None
        },
    ) {
        SettingsScreen(
            photos = state.photos,
            prefs = prefs,
            settings = settings,
            onUpdateSettings = { updated ->
                settings = updated
                OnboardingPreferences.updateSettings(context, updated)
            },
            onUpdateReminder = { enabled, hour24, minute ->
                if (!enabled) {
                    OnboardingPreferences.updateReminder(context, false, hour24, minute)
                    ReminderScheduler.cancel(context)
                    prefs = OnboardingPreferences.load(context)
                } else {
                    val granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        OnboardingPreferences.updateReminder(context, true, hour24, minute)
                        ReminderScheduler.schedule(context, hour24, minute, startTomorrow = false)
                        prefs = OnboardingPreferences.load(context)
                    } else {
                        pendingReminder = hour24 to minute
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            },
            onDeleteAllData = {
                scope.launch {
                    journal.deleteAll()
                    viewing = null
                    settingsOpen = false
                }
            },
            onReplayOnboarding = {
                settingsOpen = false
                onReplayOnboarding()
            },
            onBack = { settingsOpen = false },
        )
    }

    AnimatedVisibility(
        visible = editingPhoto != null,
        enter = if (animated) {
            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(tween(220))
        } else {
            EnterTransition.None
        },
        exit = if (animated) {
            slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 8 } + fadeOut(tween(180))
        } else {
            ExitTransition.None
        },
    ) {
        val target = editingPhoto ?: lastEditingPhoto
        if (target != null) {
            MemoryReview(
                target,
                saving = actions.busy,
                failed = false,
                editing = true,
                recentPlaces = recentPlaces,
                onBack = { actions.dismissEdit() },
                onDelete = {
                    actions.dismissEdit()
                    actions.selectOption(target, MemoryOption.Delete)
                },
                onSave = { caption, place, mood -> actions.saveEdit(target, caption, place, mood) },
            )
        }
    }

    if (sourceSheet) {
        HomeSourceSheet(
            title = heading,
            onDismiss = { sourceSheet = false },
            onCamera = {
                sourceSheet = false
                onCamera()
            },
            onGallery = {
                sourceSheet = false
                onGallery()
            },
        )
    }

    if (optionsPhoto != null) {
        MemoryOptionsSheet(
            onDismiss = { actions.dismissOptions() },
            onSelect = { actions.selectOption(optionsPhoto, it) },
        )
    }

    if (deletePhoto != null) {
        DeleteMemoryDialog(
            dayLabel = deletePhoto.date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
            onDismiss = { actions.dismissDelete() },
            onConfirm = { actions.confirmDelete(deletePhoto) },
        )
    }
}

private fun tabOrder(tab: JournalTab): Int = when (tab) {
    JournalTab.Home -> 0
    JournalTab.Calendar, JournalTab.Timeline -> 1
    JournalTab.Board -> 2
    JournalTab.Profile -> 3
}
