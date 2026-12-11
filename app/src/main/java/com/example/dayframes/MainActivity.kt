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
import com.example.dayframes.ui.components.LaunchSplash
import com.example.dayframes.ui.home.HomeScreen
import com.example.dayframes.ui.home.JournalPhoto
import com.example.dayframes.ui.home.JournalPhotos
import com.example.dayframes.ui.home.MediaType
import com.example.dayframes.ui.home.StreakCelebrationScreen
import com.example.dayframes.ui.home.StreakIncrease
import com.example.dayframes.ui.home.cameraUri
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.saveMemoryToGallery
import com.example.dayframes.ui.onboarding.OnboardingMotion
import com.example.dayframes.ui.onboarding.OnboardingPreferences
import com.example.dayframes.ui.onboarding.OnboardingScreen
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.ambientScreenBackground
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
    data class Streak(val increase: StreakIncrease) : RootScreen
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
            var launchAnimationFinished by remember {
                mutableStateOf(savedInstanceState != null || !appUnlocked)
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
                            .ambientScreenBackground(),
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
                val playLaunchAnimation = animated && !launchAnimationFinished
                val streakIncrease = state.streakIncrease
                val rootScreen: RootScreen = when {
                    playLaunchAnimation || onboardingCompleted == null -> RootScreen.Loading
                    draft != null -> RootScreen.Review(draft)
                    cameraOpen -> RootScreen.Camera
                    onboardingCompleted == false -> RootScreen.Onboarding
                    streakIncrease != null -> RootScreen.Streak(streakIncrease)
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
                            is RootScreen.Streak -> it
                            RootScreen.Journal -> "journal"
                        }
                    },
                    transitionSpec = {
                        if (!animated || targetState == RootScreen.Camera) {
                            (EnterTransition.None togetherWith ExitTransition.None).using(null)
                        } else when {
                            targetState == RootScreen.Onboarding && initialState != RootScreen.Camera ->
                                // Onboarding choreographs its own entrance.
                                fadeIn(tween(360)) togetherWith fadeOut(tween(300))
                            initialState == RootScreen.Onboarding ->
                                (fadeIn(tween(560, 140, OnboardingMotion.Arrive)) +
                                    scaleIn(tween(760, 140, OnboardingMotion.Arrive), initialScale = 0.96f)) togetherWith
                                    (fadeOut(tween(240, easing = OnboardingMotion.Depart)) +
                                        scaleOut(tween(420, easing = OnboardingMotion.Depart), targetScale = 1.03f))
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
                        RootScreen.Loading -> LaunchSplash(
                            playAnimation = playLaunchAnimation,
                            onAnimationFinished = { launchAnimationFinished = true },
                        )
                        RootScreen.Onboarding -> pages.SaveableStateProvider("onboarding") {
                            OnboardingScreen(
                                today = today,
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
                            onPhoto = { file, capturedAt ->
                                draftIsVideo = false
                                draftDurationMs = null
                                captureTime = capturedAt.toString()
                                draftFilename = file.name
                            },
                            onVideo = { file, capturedAt, durationMs ->
                                draftIsVideo = true
                                draftDurationMs = durationMs
                                captureTime = capturedAt.toString()
                                draftFilename = file.name
                            },
                        )
                        is RootScreen.Streak -> StreakCelebrationScreen(
                            increase = screen.increase,
                            photos = state.photos,
                            onContinue = { journal.dismissStreakIncrease(screen.increase) },
                        )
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
                                    // Otherwise the replay resumes on the page it ended on.
                                    pages.removeState("onboarding")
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
