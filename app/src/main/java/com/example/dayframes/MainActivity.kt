package com.example.dayframes

import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.dayframes.notifications.ReminderScheduler
import com.example.dayframes.ui.camera.CameraAspectRatio
import com.example.dayframes.ui.camera.MemoryCamera
import com.example.dayframes.ui.camera.MemoryReview
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.home.HomeScreen
import com.example.dayframes.ui.home.JournalPhoto
import com.example.dayframes.ui.home.JournalPhotos
import com.example.dayframes.ui.home.MediaType
import com.example.dayframes.ui.home.cameraUri
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.saveMemoryToGallery
import com.example.dayframes.ui.onboarding.OnboardingData
import com.example.dayframes.ui.onboarding.OnboardingDraftMedia
import com.example.dayframes.ui.onboarding.OnboardingPreferences
import com.example.dayframes.ui.onboarding.OnboardingScreen
import com.example.dayframes.ui.theme.DayFramesTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.UUID

private sealed interface RootScreen {
    data object Loading : RootScreen
    data object Onboarding : RootScreen
    data object Journal : RootScreen
    data object Camera : RootScreen
    data class Review(val photo: JournalPhoto) : RootScreen
}

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val journal = ViewModelProvider(this)[JournalPhotos::class.java]
        setContent {
            val state by journal.state.collectAsState()
            val snackbar = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            var targetDay by rememberSaveable { mutableStateOf<String?>(null) }
            var cameraOpen by rememberSaveable { mutableStateOf(false) }
            var cameraRatio by rememberSaveable { mutableStateOf(CameraAspectRatio.Standard) }
            var draftFilename by rememberSaveable { mutableStateOf<String?>(null) }
            var captureTime by rememberSaveable { mutableStateOf<String?>(null) }
            var draftIsVideo by rememberSaveable { mutableStateOf(false) }
            var draftDurationMs by rememberSaveable { mutableStateOf<Long?>(null) }
            var appUnlocked by rememberSaveable {
                mutableStateOf(!OnboardingPreferences.loadSettings(this@MainActivity).appLockEnabled)
            }
            @Suppress("DEPRECATION")
            val lockLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                if (result.resultCode == RESULT_OK) appUnlocked = true
            }
            fun promptDeviceUnlock() {
                val km = getSystemService(KeyguardManager::class.java)
                @Suppress("DEPRECATION")
                val intent: Intent? = if (km != null && km.isKeyguardSecure) {
                    km.createConfirmDeviceCredentialIntent(
                        getString(R.string.dayline_wordmark),
                        getString(R.string.dayline_face_id_lock),
                    )
                } else {
                    null
                }
                if (intent != null) {
                    lockLauncher.launch(intent)
                } else {
                    appUnlocked = true
                }
            }
            LaunchedEffect(Unit) {
                if (!appUnlocked) promptDeviceUnlock()
            }
            var onboardingCompleted by rememberSaveable {
                mutableStateOf(
                    if (OnboardingPreferences.hasCompletedFlag(this)) {
                        OnboardingPreferences.isCompleted(this)
                    } else {
                        null
                    },
                )
            }
            var onboardingData by rememberSaveable(stateSaver = OnboardingData.saver(today)) {
                mutableStateOf(OnboardingData())
            }
            var onboardingCameraFile by rememberSaveable { mutableStateOf<String?>(null) }
            var onboardingCameraTime by rememberSaveable { mutableStateOf<String?>(null) }
            var onboardingGalleryUriString by rememberSaveable { mutableStateOf<String?>(null) }
            val onboardingDraft = remember(onboardingCameraFile, onboardingCameraTime, onboardingGalleryUriString) {
                when {
                    onboardingCameraFile != null && onboardingCameraTime != null -> {
                        OnboardingDraftMedia.CameraCapture(
                            file = File(File(cacheDir, "camera"), onboardingCameraFile!!),
                            capturedAt = OffsetDateTime.parse(onboardingCameraTime),
                        )
                    }
                    onboardingGalleryUriString != null -> {
                        OnboardingDraftMedia.GallerySelection(android.net.Uri.parse(onboardingGalleryUriString))
                    }
                    else -> null
                }
            }
            LaunchedEffect(state.loading, state.photos) {
                if (!state.loading && onboardingCompleted == null) {
                    if (state.photos.isNotEmpty()) {
                        OnboardingPreferences.markCompletedOnly(this@MainActivity)
                        onboardingCompleted = true
                    } else {
                        onboardingCompleted = false
                    }
                }
            }
            LaunchedEffect(onboardingCompleted) {
                if (onboardingCompleted == true) {
                    val record = OnboardingPreferences.load(this@MainActivity)
                    if (record.reminderEnabled) {
                        ReminderScheduler.schedule(
                            this@MainActivity,
                            record.reminderHour,
                            record.reminderMinute,
                            startTomorrow = false,
                        )
                    }
                }
            }
            val draft = remember(draftFilename, captureTime, draftIsVideo, draftDurationMs) {
                draftFilename?.let { name ->
                    val file = File(File(cacheDir, "camera"), name)
                    val time = OffsetDateTime.parse(captureTime)
                    JournalPhoto(
                        id = file.nameWithoutExtension,
                        date = time.toLocalDate(),
                        file = file,
                        revision = time.toInstant().toEpochMilli(),
                        capturedAt = time,
                        mediaType = if (draftIsVideo) MediaType.Video else MediaType.Photo,
                        mimeType = if (draftIsVideo) "video/mp4" else null,
                        durationMs = draftDurationMs,
                    )
                }
            }
            LaunchedEffect(draft, state.photos) {
                if (draft != null && state.photos.any { it.id == draft.id }) {
                    draft.file.delete()
                    draftFilename = null
                    captureTime = null
                    draftIsVideo = false
                    draftDurationMs = null
                    cameraOpen = false
                    cameraRatio = CameraAspectRatio.Standard
                }
            }
            val pages = rememberSaveableStateHolder()
            val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) journal.save(targetDay?.let(LocalDate::parse) ?: today, uri)
                targetDay = null
            }

            LaunchedEffect(today) {
                val now = ZonedDateTime.now()
                delay(Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone)).toMillis() + 1)
                today = LocalDate.now()
            }
            LaunchedEffect(state.saveFailed) {
                if (state.saveFailed && draft == null && onboardingCompleted == true) {
                    snackbar.showSnackbar(getString(R.string.save_error))
                    journal.clearError()
                }
            }

            val recentPlaces = remember(state.photos) {
                state.photos.mapNotNull { it.location?.trim()?.takeIf { loc -> loc.isNotEmpty() } }
                    .distinct()
                    .take(8)
            }

            DayFramesTheme {
                val animated = motionEnabled()
                if (!appUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DayFramesTheme.colors.bgBase),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(DayFramesTheme.colors.bgCard),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_dl_faceid),
                                    contentDescription = null,
                                    tint = DayFramesTheme.colors.accentAmber,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.dayline_face_id_lock),
                                style = DayFramesTheme.typography.displayTitle2,
                                color = DayFramesTheme.colors.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.dayline_only_on_phone),
                                style = DayFramesTheme.typography.footnote,
                                color = DayFramesTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            DaylinePillButton(
                                label = stringResource(R.string.onboarding_continue),
                                onClick = { promptDeviceUnlock() },
                                style = DaylinePillStyle.Amber,
                            )
                        }
                    }
                    return@DayFramesTheme
                }
                val rootScreen: RootScreen = when {
                    onboardingCompleted == null -> RootScreen.Loading
                    draft != null -> RootScreen.Review(draft)
                    cameraOpen -> RootScreen.Camera
                    onboardingCompleted == false -> RootScreen.Onboarding
                    else -> RootScreen.Journal
                }
                AnimatedContent(
                    targetState = rootScreen,
                    contentKey = {
                        when (it) {
                            RootScreen.Loading -> "loading"
                            RootScreen.Onboarding -> "onboarding"
                            is RootScreen.Review -> "review-${it.photo.id}"
                            RootScreen.Camera -> "camera"
                            RootScreen.Journal -> "journal"
                        }
                    },
                    transitionSpec = {
                        if (!animated) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else when {
                            (initialState == RootScreen.Journal || initialState == RootScreen.Onboarding) &&
                                targetState == RootScreen.Camera ->
                                (slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 6 } +
                                    fadeIn(tween(240))) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(tween(240), targetScale = 0.97f))
                            initialState == RootScreen.Camera &&
                                (targetState == RootScreen.Journal || targetState == RootScreen.Onboarding) ->
                                (fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.97f)) togetherWith
                                    (slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } +
                                        fadeOut(tween(200)))
                            else ->
                                (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                                    scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.985f)) togetherWith
                                    fadeOut(tween(200))
                        }
                    },
                    label = "RootScreen",
                ) { screen ->
                    when (screen) {
                        RootScreen.Loading -> Box(
                            Modifier
                                .fillMaxSize()
                                .background(DayFramesTheme.colors.bgBase),
                        )
                        RootScreen.Onboarding -> pages.SaveableStateProvider("onboarding") {
                            OnboardingScreen(
                                today = today,
                                data = onboardingData,
                                onDataChange = { onboardingData = it },
                                journalState = state,
                                journal = journal,
                                draftMedia = onboardingDraft,
                                onClearDraft = {
                                    onboardingCameraFile = null
                                    onboardingCameraTime = null
                                    onboardingGalleryUriString = null
                                },
                                onOpenCamera = {
                                    cameraRatio = CameraAspectRatio.entries.random()
                                    cameraOpen = true
                                },
                                onSelectGalleryUri = { uri ->
                                    onboardingCameraFile = null
                                    onboardingCameraTime = null
                                    onboardingGalleryUriString = uri.toString()
                                },
                                onCompleted = {
                                    onboardingCompleted = true
                                },
                            )
                        }
                        is RootScreen.Review -> MemoryReview(
                            screen.photo,
                            saving = state.saving,
                            failed = state.saveFailed,
                            recentPlaces = recentPlaces,
                            onBack = {
                                if (!journal.state.value.saving) {
                                    screen.photo.file.delete()
                                    draftFilename = null
                                    captureTime = null
                                    draftIsVideo = false
                                    draftDurationMs = null
                                    journal.clearError()
                                }
                            },
                            onSave = { caption, location, mood ->
                                journal.save(
                                    day = screen.photo.date,
                                    source = cameraUri(this@MainActivity, screen.photo.file),
                                    id = UUID.fromString(screen.photo.id),
                                    capturedAt = requireNotNull(screen.photo.capturedAt),
                                    caption = caption,
                                    location = location,
                                    mood = mood,
                                    onSaved = { savedPhoto ->
                                        val cfg = OnboardingPreferences.loadSettings(this@MainActivity)
                                        if (cfg.saveCopyToPhotos) {
                                            scope.launch {
                                                runCatching { saveMemoryToGallery(this@MainActivity, savedPhoto) }
                                            }
                                        }
                                    },
                                )
                            },
                        )
                        RootScreen.Camera -> MemoryCamera(
                            ratio = cameraRatio,
                            onRatioChange = { cameraRatio = it },
                            onClose = {
                                cameraOpen = false
                                cameraRatio = CameraAspectRatio.Standard
                            },
                        ) { file, capturedAt ->
                            if (onboardingCompleted == false) {
                                onboardingGalleryUriString = null
                                onboardingCameraTime = capturedAt.toString()
                                onboardingCameraFile = file.name
                                cameraOpen = false
                                cameraRatio = CameraAspectRatio.Standard
                            } else {
                                draftIsVideo = false
                                draftDurationMs = null
                                captureTime = capturedAt.toString()
                                draftFilename = file.name
                            }
                        }
                        RootScreen.Journal -> pages.SaveableStateProvider("journal") {
                            HomeScreen(
                                day = today,
                                state = state,
                                journal = journal,
                                onCamera = {
                                    cameraRatio = CameraAspectRatio.entries.random()
                                    cameraOpen = true
                                },
                                onGallery = {
                                    try {
                                        targetDay = today.toString()
                                        gallery.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                        )
                                    } catch (_: Exception) {
                                        targetDay = null
                                        scope.launch { snackbar.showSnackbar(getString(R.string.open_error)) }
                                    }
                                },
                                onReplayOnboarding = {
                                    OnboardingPreferences.resetForReplay(this@MainActivity)
                                    onboardingCameraFile = null
                                    onboardingCameraTime = null
                                    onboardingGalleryUriString = null
                                    onboardingData = OnboardingData()
                                    onboardingCompleted = false
                                },
                                snackbar = snackbar,
                            )
                        }
                    }
                }
            }
        }
    }
}
