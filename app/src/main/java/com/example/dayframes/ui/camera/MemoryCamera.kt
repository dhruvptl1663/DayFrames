package com.example.dayframes.ui.camera

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.dayframes.R
import com.example.dayframes.ui.components.JournalCta
import com.example.dayframes.ui.home.animateMotionColor
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.pressScale
import com.example.dayframes.ui.theme.topRedGradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.OffsetDateTime
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private val glass = Color.Black.copy(alpha = 0.54f)
private val lilac = Color(0xFFCB9AF9)

internal enum class CameraAspectRatio(private val portraitWidth: Int, private val portraitHeight: Int) {
    Standard(3, 4),
    Square(1, 1),
    Wide(9, 16),
    Full(0, 0);

    fun next(): CameraAspectRatio = entries[(ordinal + 1) % entries.size]

    fun terms(landscape: Boolean): Pair<Int, Int> = when {
        this == Full -> 0 to 0
        landscape -> portraitHeight to portraitWidth
        else -> portraitWidth to portraitHeight
    }

    // Snap fixed ratios to exact integer multiples so CameraX ViewPort recognizes 4:3 and 16:9 directly.
    fun fitBounds(maxWidth: Int, maxHeight: Int): Pair<Int, Int> {
        val safeW = maxWidth.coerceAtLeast(1)
        val safeH = maxHeight.coerceAtLeast(1)
        if (this == Full) return safeW to safeH
        val (num, den) = terms(landscape = safeW > safeH)
        val unit = minOf(safeW / num, safeH / den)
        return if (unit > 0) (unit * num) to (unit * den) else safeW to safeH
    }
}

@Composable
internal fun MemoryCamera(
    ratio: CameraAspectRatio,
    onRatioChange: (CameraAspectRatio) -> Unit,
    onClose: () -> Unit,
    onPhoto: (File, OffsetDateTime) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(hasPermission()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    LaunchedEffect(Unit) {
        if (!allowed && !requested) {
            requested = true
            permission.launch(Manifest.permission.CAMERA)
        }
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = hasPermission()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Color.Black).topRedGradient(alpha = 0.22f).safeDrawingPadding()) {
        if (allowed) key(attempt) {
            CameraViewfinder(ratio, onRatioChange, onPhoto, onRetry = { attempt++ })
        } else {
            val settings = requested && !ActivityCompat.shouldShowRequestPermissionRationale(
                context as Activity,
                Manifest.permission.CAMERA,
            )
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.camera_permission), color = Color.White)
                Spacer(Modifier.height(12.dp))
                JournalCta(stringResource(if (settings) R.string.camera_settings else R.string.camera_allow), {
                    if (settings) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    } else {
                        permission.launch(Manifest.permission.CAMERA)
                    }
                })
            }
        }
        val closeInteraction = remember { MutableInteractionSource() }
        val closeLabel = stringResource(R.string.close)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(48.dp)
                .clickable(
                    interactionSource = closeInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = closeLabel,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .pressScale(closeInteraction, pressedScale = 0.86f)
                    .clip(CircleShape)
                    .background(glass)
                    .indication(closeInteraction, ripple(color = Color.White)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.camera_close), closeLabel, Modifier.size(18.dp), Color.White)
            }
        }
    }
}

@Composable
private fun CameraViewfinder(
    ratio: CameraAspectRatio,
    onRatioChange: (CameraAspectRatio) -> Unit,
    onPhoto: (File, OffsetDateTime) -> Unit,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val ratioSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
    }
    val controller = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            previewResolutionSelector = ratioSelector
            imageCaptureResolutionSelector = ratioSelector
        }
    }
    val preview = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var failed by remember { mutableStateOf(false) }
    var streaming by remember { mutableStateOf(false) }
    var dualLens by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var exposure by remember { mutableIntStateOf(0) }
    var adjustExposure by remember { mutableStateOf(false) }
    var timer by rememberSaveable { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var shooting by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf(false) }
    var switchTurns by remember { mutableIntStateOf(0) }
    val shutterFlash = remember { Animatable(0f) }
    val animated = motionEnabled()
    val captureRatio = remember { floatArrayOf(3f / 4f) }
    val currentOnPhoto by rememberUpdatedState(onPhoto)
    val active = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    DisposableEffect(owner, controller) {
        active.set(true)
        val streamObserver = Observer<PreviewView.StreamState> { streaming = it == PreviewView.StreamState.STREAMING }
        preview.previewStreamState.observe(owner, streamObserver)
        val zoomObserver = Observer<androidx.camera.core.ZoomState> { zoom = it.zoomRatio }
        controller.zoomState.observe(owner, zoomObserver)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) countdown = 0
        }
        owner.lifecycle.addObserver(lifecycleObserver)
        val init = controller.initializationFuture
        init.addListener({
            if (active.get()) {
                try {
                    init.get()
                    val back = controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                    val front = controller.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                    dualLens = back && front
                    controller.cameraSelector = if (back) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                    preview.controller = controller
                    controller.bindToLifecycle(owner)
                } catch (_: Exception) {
                    failed = true
                }
            }
        }, executor)
        onDispose {
            active.set(false)
            owner.lifecycle.removeObserver(lifecycleObserver)
            preview.previewStreamState.removeObserver(streamObserver)
            controller.zoomState.removeObserver(zoomObserver)
            controller.unbind()
            preview.controller = null
        }
    }

    fun capture() {
        if (!streaming || shooting || !active.get()) return
        shooting = true
        captureError = false
        if (animated) {
            scope.launch {
                shutterFlash.snapTo(0.62f)
                shutterFlash.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
            }
        }
        val capturedAt = OffsetDateTime.now()
        val targetRatio = captureRatio[0]
        var temp: File? = null
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            temp = file
            controller.takePicture(
                ImageCapture.OutputFileOptions.Builder(file).build(),
                executor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        if (!active.get()) {
                            file.delete()
                            return
                        }
                        scope.launch {
                            val cropped = withContext(Dispatchers.IO) {
                                runCatching { cropPhotoToRatio(file, targetRatio) }.isSuccess
                            }
                            if (active.get() && cropped) {
                                currentOnPhoto(file, capturedAt)
                            } else {
                                file.delete()
                                if (active.get()) {
                                    shooting = false
                                    captureError = true
                                }
                            }
                        }
                    }

                    override fun onError(error: ImageCaptureException) {
                        file.delete()
                        shooting = false
                        captureError = true
                    }
                },
            )
        } catch (_: Exception) {
            temp?.delete()
            shooting = false
            captureError = true
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            if (countdown == 1) capture()
            countdown--
        }
    }

    val ready = streaming && !failed && !shooting && countdown == 0
    val info = controller.cameraInfo
    val range = info?.exposureState?.exposureCompensationRange
    val maxZoom = controller.zoomState.value?.maxZoomRatio ?: 1f
    val intSpec = remember(animated) {
        if (animated) tween<Int>(durationMillis = 260, easing = FastOutSlowInEasing) else snap()
    }
    val floatSpec = remember(animated) {
        if (animated) tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing) else snap()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val shutterHeight = (maxHeight * 0.15f).coerceIn(88.dp, 130.dp).coerceAtMost(maxHeight)
        val landscape = maxWidth > (maxHeight - shutterHeight)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val maxW = constraints.maxWidth.coerceAtLeast(1)
                val maxH = constraints.maxHeight.coerceAtLeast(1)
                // Keep PreviewView fixed at native 3:4/4:3 so changing ratios animates smoothly without rebinding CameraX.
                val (previewW, previewH) = remember(maxW, maxH) { CameraAspectRatio.Standard.fitBounds(maxW, maxH) }
                val (targetW, targetH) = remember(ratio, maxW, maxH) { ratio.fitBounds(maxW, maxH) }
                val targetScale = maxOf(targetW.toFloat() / previewW, targetH.toFloat() / previewH)
                SideEffect { captureRatio[0] = targetW.toFloat() / targetH.toFloat() }
                val frameW by animateIntAsState(targetW, intSpec, label = "Viewfinder width")
                val frameH by animateIntAsState(targetH, intSpec, label = "Viewfinder height")
                val previewScale by animateFloatAsState(targetScale, floatSpec, label = "Viewfinder scale")

                Box(
                    modifier = Modifier
                        .layout { measurable, _ ->
                            val placeable = measurable.measure(Constraints.fixed(frameW, frameH))
                            layout(frameW, frameH) { placeable.place(0, 0) }
                        }
                        .clip(RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { preview },
                        modifier = Modifier
                            .layout { measurable, _ ->
                                val placeable = measurable.measure(Constraints.fixed(previewW, previewH))
                                layout(previewW, previewH) { placeable.place(0, 0) }
                            }
                            .graphicsLayer {
                                scaleX = previewScale
                                scaleY = previewScale
                            },
                    )
                    if (shutterFlash.value > 0f) {
                        Spacer(
                            Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = shutterFlash.value)),
                        )
                    }
                }

                if (failed) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.camera_problem), color = Color.White)
                    JournalCta(stringResource(R.string.camera_retry), onRetry)
                } else if (!streaming) CircularProgressIndicator(Modifier.align(Alignment.Center))

                Box(Modifier.align(Alignment.Center)) {
                    AnimatedContent(
                        targetState = countdown,
                        transitionSpec = {
                            if (!animated) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 1.45f) +
                                    fadeIn(tween(150))) togetherWith
                                    (scaleOut(tween(180), targetScale = 0.72f) + fadeOut(tween(140)))
                            }
                        },
                        label = "CountdownTick",
                    ) { tick ->
                        if (tick > 0) {
                            Text(
                                tick.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.displayLarge,
                            )
                        }
                    }
                }

                Column(
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = captureError,
                        enter = if (animated) fadeIn(tween(180)) + slideInVertically { it / 4 } else EnterTransition.None,
                        exit = if (animated) fadeOut(tween(140)) + slideOutVertically { it / 4 } else ExitTransition.None,
                    ) {
                        Surface(
                            color = glass,
                            shape = CircleShape,
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.camera_failed),
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = adjustExposure && range != null && range.lower < range.upper,
                        enter = if (animated) expandVertically() + fadeIn(tween(160)) else EnterTransition.None,
                        exit = if (animated) shrinkVertically() + fadeOut(tween(140)) else ExitTransition.None,
                    ) {
                        if (range != null && range.lower < range.upper) {
                            Surface(
                                color = glass,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .width(220.dp),
                            ) {
                                Slider(
                                    value = exposure.toFloat(),
                                    onValueChange = { value ->
                                        val idx = value.roundToInt().coerceIn(range.lower, range.upper)
                                        exposure = idx
                                        controller.cameraControl?.setExposureCompensationIndex(idx)
                                    },
                                    valueRange = range.lower.toFloat()..range.upper.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = lilac,
                                        activeTrackColor = lilac,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(glass)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hasFlash = info?.hasFlashUnit() == true
                        val hasExposure = range != null && range.lower < range.upper
                        if (hasFlash) {
                            CameraTool(
                                icon = R.drawable.camera_flash,
                                label = stringResource(R.string.camera_flash),
                                enabled = ready,
                                selected = flash,
                            ) {
                                flash = !flash
                                controller.imageCaptureFlashMode = if (flash) {
                                    ImageCapture.FLASH_MODE_ON
                                } else {
                                    ImageCapture.FLASH_MODE_OFF
                                }
                            }
                        }
                        if (hasExposure) {
                            if (hasFlash) ControlDivider()
                            CameraTool(
                                icon = R.drawable.camera_sun,
                                label = stringResource(R.string.camera_exposure),
                                enabled = ready,
                                selected = adjustExposure || exposure != 0,
                            ) { adjustExposure = !adjustExposure }
                        }
                        if (hasFlash || hasExposure) ControlDivider()
                        CameraTool(
                            icon = R.drawable.camera_timer,
                            label = stringResource(R.string.camera_timer),
                            enabled = ready,
                            selected = timer > 0,
                        ) {
                            timer = when (timer) {
                                0 -> 3
                                3 -> 10
                                else -> 0
                            }
                        }
                        if (timer > 0) {
                            Text(
                                text = "${timer}s",
                                color = lilac,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                        if (maxZoom > 1.05f) {
                            ControlDivider()
                            val zoomLabel = String.format(Locale.US, "%.1fx", zoom).replace(".0x", "x")
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(enabled = ready, role = Role.Button) {
                                        val nextZoom = when {
                                            zoom < 1.5f && maxZoom >= 2f -> 2f
                                            zoom < 2.5f && maxZoom >= 3f -> 3f
                                            else -> 1f
                                        }
                                        controller.setZoomRatio(nextZoom)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = zoomLabel,
                                    color = if (zoom > 1.05f) lilac else Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(shutterHeight)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (dualLens) {
                        CameraTool(
                            icon = R.drawable.camera_switch,
                            label = stringResource(R.string.camera_switch),
                            enabled = ready,
                            iconRotation = switchTurns * 180f,
                        ) {
                            switchTurns++
                            val back = controller.cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA
                            controller.cameraSelector = if (back) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            flash = false
                            controller.imageCaptureFlashMode = ImageCapture.FLASH_MODE_OFF
                        }
                    }
                }
                val shutterInteraction = remember { MutableInteractionSource() }
                val label = stringResource(R.string.camera)
                val coreColor by animateMotionColor(
                    when {
                        !ready -> Color.White.copy(alpha = 0.42f)
                        timer > 0 -> lilac
                        else -> Color.White
                    },
                    label = "ShutterCore",
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .pressScale(shutterInteraction, pressedScale = 0.88f, enabled = ready)
                        .border(3.dp, Color.White, CircleShape)
                        .clickable(
                            interactionSource = shutterInteraction,
                            indication = null,
                            enabled = ready,
                            role = Role.Button,
                        ) {
                            if (timer == 0) capture() else countdown = timer
                        }
                        .semantics { contentDescription = label }
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(coreColor)
                        .indication(shutterInteraction, ripple(color = Color.Black.copy(alpha = 0.28f))),
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    AspectRatioButton(ratio = ratio, landscape = landscape, enabled = ready) {
                        onRatioChange(ratio.next())
                    }
                }
            }
        }
    }
}

internal data class CropBounds(val left: Int, val top: Int, val width: Int, val height: Int)

internal fun centerCropBounds(width: Int, height: Int, targetRatio: Float): CropBounds {
    val currentRatio = width.toFloat() / height.toFloat()
    return if (currentRatio > targetRatio) {
        val cropW = (height * targetRatio).roundToInt().coerceIn(1, width)
        CropBounds((width - cropW) / 2, 0, cropW, height)
    } else {
        val cropH = (width / targetRatio).roundToInt().coerceIn(1, height)
        CropBounds(0, (height - cropH) / 2, width, cropH)
    }
}

private fun cropPhotoToRatio(file: File, targetRatio: Float) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Unreadable photo")
    val exif = ExifInterface(file.path)
    val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    val visualW = if (orientation in 5..8) bounds.outHeight else bounds.outWidth
    val visualH = if (orientation in 5..8) bounds.outWidth else bounds.outHeight
    if (abs(visualW.toFloat() / visualH.toFloat() - targetRatio) <= 0.005f) return

    val decoded = decodeFullBitmap(file) ?: throw IOException("Invalid image")
    var cropped: Bitmap? = null
    try {
        val box = centerCropBounds(decoded.width, decoded.height, targetRatio)
        cropped = Bitmap.createBitmap(decoded, box.left, box.top, box.width, box.height)
        val temp = File.createTempFile(".crop-", ".jpg", file.parentFile)
        try {
            temp.outputStream().use { output ->
                if (!cropped.compress(Bitmap.CompressFormat.JPEG, 95, output)) {
                    throw IOException("Failed to write cropped image")
                }
            }
            copyExifMetadata(exif, temp)
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temp.delete()
        }
    } finally {
        if (cropped !== null && cropped !== decoded) cropped.recycle()
        decoded.recycle()
    }
}

private fun decodeFullBitmap(file: File): Bitmap? {
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val bitmap = BitmapFactory.decodeFile(file.path) ?: return null
    val orientation = runCatching {
        ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val transform = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(-90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
            else -> return bitmap
        }
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        .also { if (it !== bitmap) bitmap.recycle() }
}

private fun copyExifMetadata(source: ExifInterface, destination: File) {
    val target = ExifInterface(destination.path)
    val tags = arrayOf(
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_ISO_SPEED_RATINGS,
        ExifInterface.TAG_FLASH,
        ExifInterface.TAG_WHITE_BALANCE,
    )
    for (tag in tags) {
        source.getAttribute(tag)?.let { target.setAttribute(tag, it) }
    }
    target.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
    target.saveAttributes()
}

@Composable
private fun AspectRatioButton(
    ratio: CameraAspectRatio,
    landscape: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = if (ratio == CameraAspectRatio.Full) {
        stringResource(R.string.camera_ratio_full)
    } else {
        val (w, h) = ratio.terms(landscape)
        stringResource(R.string.camera_ratio_value, w, h)
    }
    val description = stringResource(R.string.camera_ratio) + ", " + label
    val active = ratio != CameraAspectRatio.Standard
    val animated = motionEnabled()
    val interaction = remember { MutableInteractionSource() }
    val contentColor by animateMotionColor(
        when {
            !enabled -> Color.LightGray.copy(alpha = 0.6f)
            active -> lilac
            else -> Color.White
        },
        label = "AspectRatioTint",
    )
    val bgColor by animateMotionColor(
        if (enabled) Color(0xFF252229) else Color(0xFF1A181C),
        label = "AspectRatioBg",
    )
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
            .pressScale(interaction, pressedScale = 0.90f, enabled = enabled)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = Color.White),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                if (!animated) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(160))) togetherWith
                        (slideOutVertically(tween(140)) { -it / 3 } + fadeOut(tween(120)))
                }
            },
            label = "AspectRatioLabel",
        ) { textValue ->
            Text(
                text = textValue,
                color = contentColor,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ControlDivider() = Spacer(Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.28f)))

@Composable
private fun CameraTool(
    icon: Int,
    label: String,
    enabled: Boolean,
    selected: Boolean = false,
    iconRotation: Float = 0f,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val tint by animateMotionColor(
        when {
            !enabled -> Color.LightGray.copy(alpha = 0.6f)
            selected -> lilac
            else -> Color.White
        },
        label = "CameraToolTint",
    )
    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            painterResource(icon),
            label,
            Modifier
                .size(22.dp)
                .pressScale(interaction, pressedScale = 0.84f, enabled = enabled)
                .graphicsLayer { rotationZ = iconRotation },
            tint = tint,
        )
    }
}
