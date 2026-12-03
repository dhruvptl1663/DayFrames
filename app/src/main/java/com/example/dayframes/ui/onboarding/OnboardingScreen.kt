package com.example.dayframes.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineGlassCard
import com.example.dayframes.ui.components.DaylinePageDots
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.topInnerHighlight
import com.example.dayframes.ui.home.JournalPhotos
import com.example.dayframes.ui.home.JournalState
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime

internal sealed interface OnboardingDraftMedia {
    data class CameraCapture(val file: File, val capturedAt: OffsetDateTime) : OnboardingDraftMedia
    data class GallerySelection(val uri: Uri) : OnboardingDraftMedia
}

private enum class OnboardingStep {
    Welcome,
    HowItWorks,
    Permissions,
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun OnboardingScreen(
    today: LocalDate,
    data: OnboardingData,
    onDataChange: (OnboardingData) -> Unit,
    journalState: JournalState,
    journal: JournalPhotos,
    draftMedia: OnboardingDraftMedia?,
    onClearDraft: () -> Unit,
    onOpenCamera: () -> Unit,
    onSelectGalleryUri: (Uri) -> Unit,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val animated = motionEnabled()
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val step = OnboardingStep.entries.getOrElse(stepIndex) { OnboardingStep.Welcome }

    BackHandler(enabled = stepIndex > 0) {
        stepIndex = (stepIndex - 1).coerceAtLeast(0)
    }

    val finishOnboarding = {
        OnboardingPreferences.saveCompletion(
            context = context,
            data = data,
            reminderEnabled = false,
            reminderHour = data.reminderHour,
            reminderMinute = data.reminderMinute,
        )
        onCompleted()
    }

    AnimatedContent(
        targetState = step,
        modifier = Modifier
            .fillMaxSize()
            .background(DayFramesTheme.colors.bgBase),
        transitionSpec = {
            if (!animated) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val forward = targetState.ordinal >= initialState.ordinal
                val enter = slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) {
                    if (forward) it / 8 else -it / 8
                } + fadeIn(tween(240))
                val exit = slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                    if (forward) -it / 10 else it / 10
                } + fadeOut(tween(180))
                enter togetherWith exit
            }
        },
        label = "DaylineOnboardingStep",
    ) { currentStep ->
        when (currentStep) {
            OnboardingStep.Welcome -> OnboardingWelcomeStep(
                onStart = { stepIndex = OnboardingStep.HowItWorks.ordinal },
            )
            OnboardingStep.HowItWorks -> OnboardingHowItWorksStep(
                onContinue = { stepIndex = OnboardingStep.Permissions.ordinal },
            )
            OnboardingStep.Permissions -> OnboardingPermissionsStep(
                onContinue = finishOnboarding,
                onSkip = finishOnboarding,
            )
        }
    }
}

@Composable
private fun OnboardingWelcomeStep(
    onStart: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase),
    ) {
        Image(
            painter = painterResource(R.drawable.onboarding_welcome_hero),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.15f),
                        1.0f to Color.Black.copy(alpha = 0.82f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = DayFramesTheme.spacing.space20)
                .padding(bottom = DayFramesTheme.spacing.space24),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = stringResource(R.string.dayline_wordmark),
                style = typography.brandWordmarkLarge,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(DayFramesTheme.spacing.space16))
            Text(
                text = stringResource(R.string.dayline_welcome_headline),
                style = typography.displayTitle2,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(DayFramesTheme.spacing.space16))
            Text(
                text = stringResource(R.string.dayline_welcome_body),
                style = typography.callout,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(DayFramesTheme.spacing.space16))
            DaylinePageDots(totalCount = 3, activeIndex = 0)
            Spacer(Modifier.height(DayFramesTheme.spacing.space16))
            DaylinePillButton(
                label = stringResource(R.string.dayline_start_day),
                onClick = onStart,
                style = DaylinePillStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OnboardingHowItWorksStep(
    onContinue: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DayFramesTheme.spacing.space20)
            .padding(top = DayFramesTheme.spacing.space24, bottom = DayFramesTheme.spacing.space24),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
    ) {
        OnboardingPhotoFan(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
        )

        Text(
            text = stringResource(R.string.dayline_how_title),
            style = typography.displayTitle1,
            color = colors.textPrimary,
        )

        HowItWorksFeatureCard(
            icon = R.drawable.ic_dl_camera,
            title = stringResource(R.string.dayline_feature_capture_title),
            body = stringResource(R.string.dayline_feature_capture_body),
        )
        HowItWorksFeatureCard(
            icon = R.drawable.ic_dl_pin,
            title = stringResource(R.string.dayline_feature_details_title),
            body = stringResource(R.string.dayline_feature_details_body),
        )
        HowItWorksFeatureCard(
            icon = R.drawable.ic_dl_calendar,
            title = stringResource(R.string.dayline_feature_timeline_title),
            body = stringResource(R.string.dayline_feature_timeline_body),
        )

        Spacer(Modifier.weight(1f, fill = true))

        DaylinePageDots(totalCount = 3, activeIndex = 1)
        DaylinePillButton(
            label = stringResource(R.string.onboarding_continue),
            onClick = onContinue,
            style = DaylinePillStyle.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun OnboardingPhotoFan(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.onboarding_fan_left),
            contentDescription = null,
            modifier = Modifier
                .size(width = 150.dp, height = 210.dp)
                .graphicsLayer {
                    translationX = -68.dp.toPx()
                    translationY = (-4).dp.toPx()
                    rotationZ = -8f
                }
                .alpha(0.70f)
                .clip(RoundedCornerShape(DayFramesTheme.radii.lg)),
            contentScale = ContentScale.Crop,
        )
        Image(
            painter = painterResource(R.drawable.onboarding_fan_right),
            contentDescription = null,
            modifier = Modifier
                .size(width = 150.dp, height = 210.dp)
                .graphicsLayer {
                    translationX = 68.dp.toPx()
                    translationY = 18.dp.toPx()
                    rotationZ = 8f
                }
                .alpha(0.70f)
                .clip(RoundedCornerShape(DayFramesTheme.radii.lg)),
            contentScale = ContentScale.Crop,
        )
        Image(
            painter = painterResource(R.drawable.onboarding_fan_center),
            contentDescription = null,
            modifier = Modifier
                .size(width = 170.dp, height = 236.dp)
                .graphicsLayer {
                    translationY = (-6).dp.toPx()
                }
                .shadow(24.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(30.dp)),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun HowItWorksFeatureCard(
    @DrawableRes icon: Int,
    title: String,
    body: String,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Surface(
        shape = RoundedCornerShape(DayFramesTheme.radii.md),
        color = colors.bgRaised,
        border = BorderStroke(1.dp, colors.strokeHairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DayFramesTheme.spacing.space16),
            horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accentAmberSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = colors.accentAmber,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = typography.headline,
                    color = colors.textPrimary,
                )
                Text(
                    text = body,
                    style = typography.footnote,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun OnboardingPermissionsStep(
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    var cameraGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.CAMERA)) }
    var micGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.RECORD_AUDIO)) }
    var photosGranted by remember { mutableStateOf(hasPhotosPermission(context)) }
    var locationGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)) }

    fun refreshPermissions() {
        cameraGranted = hasPermission(context, Manifest.permission.CAMERA)
        micGranted = hasPermission(context, Manifest.permission.RECORD_AUDIO)
        photosGranted = hasPhotosPermission(context)
        locationGranted = hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraGranted = it || hasPermission(context, Manifest.permission.CAMERA)
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        micGranted = it || hasPermission(context, Manifest.permission.RECORD_AUDIO)
    }
    val photosLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        photosGranted = hasPhotosPermission(context)
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        locationGranted = it || hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DayFramesTheme.spacing.space20)
            .padding(top = DayFramesTheme.spacing.space24, bottom = DayFramesTheme.spacing.space24),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space8)) {
            Text(
                text = stringResource(R.string.dayline_permissions_title),
                style = typography.displayTitle1,
                color = colors.textPrimary,
            )
            Text(
                text = stringResource(R.string.dayline_permissions_subtitle),
                style = typography.callout,
                color = colors.textSecondary,
            )
        }

        DaylineGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DayFramesTheme.radii.lg),
            contentPadding = PaddingValues(vertical = DayFramesTheme.spacing.space4),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                PermissionRow(
                    icon = R.drawable.ic_dl_camera,
                    title = stringResource(R.string.dayline_perm_camera_title),
                    subtitle = stringResource(R.string.dayline_perm_camera_body),
                    granted = cameraGranted,
                    onAllow = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                )
                HorizontalDivider(thickness = 1.dp, color = colors.strokeHairline)
                PermissionRow(
                    icon = R.drawable.ic_dl_mic,
                    title = stringResource(R.string.dayline_perm_mic_title),
                    subtitle = stringResource(R.string.dayline_perm_mic_body),
                    granted = micGranted,
                    onAllow = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                )
                HorizontalDivider(thickness = 1.dp, color = colors.strokeHairline)
                PermissionRow(
                    icon = R.drawable.ic_dl_photo,
                    title = stringResource(R.string.dayline_perm_photos_title),
                    subtitle = stringResource(R.string.dayline_perm_photos_body),
                    granted = photosGranted,
                    onAllow = { photosLauncher.launch(photosPermissionsForSdk()) },
                )
                HorizontalDivider(thickness = 1.dp, color = colors.strokeHairline)
                PermissionRow(
                    icon = R.drawable.ic_dl_location,
                    title = stringResource(R.string.dayline_perm_location_title),
                    subtitle = stringResource(R.string.dayline_perm_location_body),
                    granted = locationGranted,
                    onAllow = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_lock),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.textSecondary,
            )
            Text(
                text = stringResource(R.string.dayline_perm_privacy_note),
                style = typography.footnote,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.weight(1f, fill = true))

        DaylinePageDots(totalCount = 3, activeIndex = 2)
        DaylinePillButton(
            label = stringResource(R.string.onboarding_continue),
            onClick = onContinue,
            style = DaylinePillStyle.Primary,
            modifier = Modifier.fillMaxWidth(),
        )
        DaylinePillButton(
            label = stringResource(R.string.dayline_not_now),
            onClick = onSkip,
            style = DaylinePillStyle.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = DayFramesTheme.spacing.space16, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.bgGlassStrong),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.textPrimary,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.headline,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = typography.timestamp,
                color = colors.textTertiary,
            )
        }
        if (granted) {
            Surface(
                shape = CircleShape,
                color = colors.accentAmberSoft,
                border = BorderStroke(1.dp, colors.accentAmber.copy(alpha = 0.35f)),
                modifier = Modifier.height(40.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_check),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.accentAmber,
                    )
                    Text(
                        text = stringResource(R.string.dayline_perm_allowed),
                        style = typography.calloutMedium,
                        color = colors.accentAmber,
                    )
                }
            }
        } else {
            DaylinePillButton(
                label = stringResource(R.string.dayline_perm_allow),
                onClick = onAllow,
                style = DaylinePillStyle.Glass,
            )
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun photosPermissionsForSdk(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

private fun hasPhotosPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 33) {
        hasPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ||
            hasPermission(context, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    val colors = DayFramesTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bgRaised,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(
                    text = stringResource(R.string.done),
                    color = colors.accentAmber,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = colors.textSecondary,
                    fontFamily = InterFont,
                )
            }
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.bgCard,
                        selectorColor = colors.accentAmber,
                        containerColor = colors.bgRaised,
                        periodSelectorSelectedContainerColor = colors.bgInverse,
                        periodSelectorSelectedContentColor = colors.textOnLight,
                        periodSelectorUnselectedContainerColor = colors.bgCard,
                        periodSelectorUnselectedContentColor = colors.textPrimary,
                        timeSelectorSelectedContainerColor = colors.bgInverse,
                        timeSelectorSelectedContentColor = colors.textOnLight,
                        timeSelectorUnselectedContainerColor = colors.bgCard,
                        timeSelectorUnselectedContentColor = colors.textPrimary,
                        clockDialSelectedContentColor = colors.textOnLight,
                        clockDialUnselectedContentColor = colors.textPrimary.copy(alpha = 0.8f),
                    ),
                )
            }
        },
    )
}
