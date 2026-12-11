package com.example.dayframes.ui.onboarding

import android.graphics.BitmapFactory
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import com.example.dayframes.ui.theme.ambientScreenBackground
import com.example.dayframes.ui.theme.topAmbientGlow
import java.text.NumberFormat
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class OnboardingPage(@StringRes val actionRes: Int?) {
    Welcome(R.string.dayline_lets_begin),
    Audience(R.string.onboarding_continue),
    Birthday(R.string.dayline_count_my_days),
    DaysLived(R.string.onboarding_reflect_continue),
    Recall(null),
    RecallSummary(R.string.onboarding_recall_summary_continue),
    Reflection(R.string.onboarding_start_collecting),
}

private enum class PhotoAudienceOption(
    val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    ForMe(R.string.dayline_audience_me, R.drawable.ic_dl_person),
    LovedOnes(R.string.dayline_audience_loved, R.drawable.ic_dl_heart),
    World(R.string.dayline_audience_world, R.drawable.ic_dl_globe),
    Rarely(R.string.dayline_audience_rarely, R.drawable.ic_dl_camera),
}

private data class OnboardingLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String? = null,
)

private val OnboardingLanguages = listOf(
    OnboardingLanguage("en", "English"),
    OnboardingLanguage("ar", "العربية", "Arabic"),
    OnboardingLanguage("fr", "Français", "French"),
    OnboardingLanguage("de", "Deutsch", "German"),
    OnboardingLanguage("id", "Bahasa Indonesia", "Indonesian"),
    OnboardingLanguage("it", "Italiano", "Italian"),
    OnboardingLanguage("ko", "한국어", "Korean"),
    OnboardingLanguage("pl", "Polski", "Polish"),
    OnboardingLanguage("pt", "Português", "Portuguese"),
    OnboardingLanguage("es", "Español", "Spanish"),
    OnboardingLanguage("hi", "हिन्दी", "Hindi"),
    OnboardingLanguage("ja", "日本語", "Japanese"),
)

private enum class RecallDepthStep(
    @StringRes val titleRes: Int,
    @StringRes val questionRes: Int,
    @DrawableRes val photoRes: Int,
) {
    LastYear(
        R.string.onboarding_recall_year,
        R.string.onboarding_recall_year_question,
        R.drawable.onboarding_fan_center,
    ),
    LastMonth(
        R.string.onboarding_recall_month,
        R.string.onboarding_recall_month_question,
        R.drawable.onboarding_fan_right,
    ),
    LastWeek(
        R.string.onboarding_recall_week,
        R.string.onboarding_recall_week_question,
        R.drawable.onboarding_fan_left,
    );

    fun dateFrom(today: LocalDate): LocalDate = when (this) {
        LastYear -> today.minusYears(1)
        LastMonth -> today.minusMonths(1)
        LastWeek -> today.minusWeeks(1)
    }
}

private enum class RecallOption(@StringRes val labelRes: Int, val emoji: String) {
    Clearly(R.string.dayline_recall_clearly, "😄"),
    Roughly(R.string.dayline_recall_roughly, "👍"),
    NoIdea(R.string.dayline_recall_no_idea, "😔"),
}

private val OnboardingActionHeight = 52.dp
private val OnboardingBottomGap = 24.dp
private val OnboardingHeaderHeight = 60.dp
private val WheelItemHeight = 44.dp
private const val WheelVisibleItems = 5

internal fun daysInMonth(year: Int, month: Int): Int = YearMonth.of(year, month).lengthOfMonth()

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun OnboardingScreen(
    today: LocalDate,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val resources = context.resources
    val animated = motionEnabled()
    val haptic = LocalHapticFeedback.current

    var page by rememberSaveable { mutableStateOf(OnboardingPage.Welcome) }

    val minYear = today.year - 100
    val maxYear = today.year
    val defaultDate = LocalDate.of(2003, 6, 16).let { if (it.isAfter(today)) today else it }

    var year by rememberSaveable { mutableIntStateOf(defaultDate.year.coerceIn(minYear, maxYear)) }
    var month by rememberSaveable { mutableIntStateOf(defaultDate.monthValue) }
    var day by rememberSaveable { mutableIntStateOf(defaultDate.dayOfMonth) }
    var selectedAudience by rememberSaveable { mutableStateOf<PhotoAudienceOption?>(null) }
    var recallStep by rememberSaveable { mutableStateOf(RecallDepthStep.LastYear) }
    var recallAnswers by rememberSaveable {
        mutableStateOf(IntArray(RecallDepthStep.entries.size) { -1 })
    }
    var recallAnswerPending by rememberSaveable { mutableStateOf(false) }

    val art = remember(resources) { OnboardingArt(resources) }
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(art) {
        art.load(R.drawable.onboarding_welcome_hero)
        // Raise the curtain only once the hero is ready to draw.
        opened = true
        RecallDepthStep.entries.forEach { art.load(it.photoRes, sampleSize = 2) }
        art.load(R.drawable.onboarding_memory_moments)
    }

    LaunchedEffect(page, recallStep, recallAnswerPending, animated) {
        if (page == OnboardingPage.Recall && recallAnswerPending) {
            // Let the photo react to the answer before advancing.
            if (animated) delay(480L)
            if (!recallAnswerPending) return@LaunchedEffect
            val nextStep = RecallDepthStep.entries.getOrNull(recallStep.ordinal + 1)
            if (nextStep == null) {
                page = OnboardingPage.RecallSummary
            } else {
                recallStep = nextStep
            }
            recallAnswerPending = false
        }
    }

    val maxDay = daysInMonth(year, month)
    val effectiveDay = day.coerceAtMost(maxDay)
    LaunchedEffect(effectiveDay) {
        if (day != effectiveDay) {
            day = effectiveDay
        }
    }
    val birthday = minOf(LocalDate.of(year, month, effectiveDay), today)

    fun handleBack() {
        recallAnswerPending = false
        when (page) {
            OnboardingPage.Welcome -> Unit
            OnboardingPage.Recall -> when (recallStep) {
                RecallDepthStep.LastYear -> page = OnboardingPage.DaysLived
                RecallDepthStep.LastMonth -> recallStep = RecallDepthStep.LastYear
                RecallDepthStep.LastWeek -> recallStep = RecallDepthStep.LastMonth
            }
            else -> page = OnboardingPage.entries[page.ordinal - 1]
        }
    }

    fun handleAction() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (page) {
            OnboardingPage.Recall -> Unit
            OnboardingPage.Reflection -> {
                OnboardingPreferences.saveBirthday(context, birthday)
                OnboardingPreferences.saveAudience(context, (selectedAudience ?: PhotoAudienceOption.ForMe).name)
                OnboardingPreferences.markCompletedOnly(context)
                onCompleted()
            }
            else -> {
                if (page == OnboardingPage.DaysLived) recallStep = RecallDepthStep.LastYear
                page = OnboardingPage.entries[page.ordinal + 1]
            }
        }
    }

    BackHandler(enabled = page != OnboardingPage.Welcome) { handleBack() }

    val pageTransition = updateTransition(if (opened) page else null, label = "OnboardingPage")
    val forward = with(pageTransition.segment) {
        (targetState?.ordinal ?: -1) >= (initialState?.ordinal ?: -1)
    }

    CompositionLocalProvider(LocalOnboardingArt provides art) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .ambientScreenBackground(),
        ) {
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                pageTransition.AnimatedContent(
                    modifier = Modifier.fillMaxSize(),
                    // Each element animates itself with the page's transition; see Modifier.reveal.
                    transitionSpec = { (EnterTransition.None togetherWith ExitTransition.None).using(null) },
                ) { shownPage ->
                    val scene = this
                    val direction = if (forward) 1 else -1
                    val motion = remember(scene, direction) {
                        PageMotion(scene, direction, this@SharedTransitionLayout)
                    }
                    CompositionLocalProvider(LocalPageMotion provides motion) {
                        when (shownPage) {
                            null -> Unit
                            OnboardingPage.Welcome -> WelcomePage()
                            OnboardingPage.Reflection -> MemoryMilestonePage(today, birthday)
                            else -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .safeDrawingPadding()
                                    .padding(
                                        start = 20.dp,
                                        top = OnboardingHeaderHeight,
                                        end = 20.dp,
                                        bottom = if (shownPage == OnboardingPage.Recall) {
                                            OnboardingBottomGap
                                        } else {
                                            OnboardingBottomGap + OnboardingActionHeight
                                        },
                                    ),
                            ) {
                                when (shownPage) {
                                    OnboardingPage.Audience -> AudiencePageContent(
                                        selected = selectedAudience,
                                        onSelect = { selectedAudience = it },
                                    )
                                    OnboardingPage.Birthday -> BirthdayPageContent(
                                        minYear = minYear,
                                        maxYear = maxYear,
                                        year = year,
                                        month = month,
                                        day = effectiveDay,
                                        maxDay = maxDay,
                                        onYearChange = { year = it },
                                        onMonthChange = { month = it },
                                        onDayChange = { day = it },
                                    )
                                    OnboardingPage.DaysLived -> DaysLivedPageContent(
                                        daysLived = ChronoUnit.DAYS.between(birthday, today).coerceAtLeast(0L),
                                        birthday = birthday,
                                    )
                                    OnboardingPage.Recall -> {
                                        val shownStep = recallStep
                                        RecallPageContent(
                                            today = today,
                                            recallStep = shownStep,
                                            answers = recallAnswers,
                                            answersEnabled = page == OnboardingPage.Recall && !recallAnswerPending,
                                            onSelectRecall = { option ->
                                                if (page == OnboardingPage.Recall && recallStep == shownStep && !recallAnswerPending) {
                                                    recallAnswers = recallAnswers.copyOf().apply {
                                                        this[shownStep.ordinal] = option.ordinal
                                                    }
                                                    recallAnswerPending = true
                                                }
                                            },
                                        )
                                    }
                                    OnboardingPage.RecallSummary -> RecallSummaryPage(recallAnswers)
                                    OnboardingPage.Welcome, OnboardingPage.Reflection -> Unit
                                }
                            }
                        }
                    }
                }
            }

            OnboardingHeader(
                page = page,
                recallStep = recallStep,
                onBack = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    handleBack()
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )

            OnboardingCta(
                label = if (opened) page.actionRes else null,
                forward = forward,
                amber = page == OnboardingPage.RecallSummary,
                enabled = page != OnboardingPage.Audience || selectedAudience != null,
                onClick = ::handleAction,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = OnboardingBottomGap),
            )
        }
    }
}

@Composable
private fun OnboardingHeader(
    page: OnboardingPage,
    recallStep: RecallDepthStep,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    val backInteraction = remember { MutableInteractionSource() }
    val total = OnboardingPage.RecallSummary.ordinal
    val step = page.ordinal.coerceIn(1, total)
    val arrive = fadeIn(tween(520, 120, OnboardingMotion.Arrive))
    val depart = fadeOut(tween(OnboardingMotion.DepartMillis, easing = OnboardingMotion.Depart))
    val overPhoto by animateFloatAsState(
        targetValue = if (page == OnboardingPage.Reflection) 1f else 0f,
        animationSpec = OnboardingMotion.state(520),
        label = "HeaderOverPhoto",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 12.dp)
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = page != OnboardingPage.Welcome, enter = arrive, exit = depart) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .softPress(backInteraction, pressedScale = 0.9f)
                    .clip(CircleShape)
                    .drawBehind { drawRect(colors.bgScrim, alpha = overPhoto) }
                    .clickable(
                        interactionSource = backInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onBack,
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_chevron_left),
                    contentDescription = stringResource(R.string.onboarding_back),
                    tint = lerp(colors.textSecondary, colors.textPrimary, overPhoto),
                    modifier = Modifier
                        .size(20.dp)
                        // Flush with the margin on plain pages, centred in its disc over a photo.
                        .offset { IntOffset((10.dp.toPx() * overPhoto).toInt(), 0) },
                )
            }
        }
        AnimatedVisibility(
            visible = page != OnboardingPage.Welcome && page != OnboardingPage.Reflection,
            modifier = Modifier.weight(1f),
            enter = arrive,
            exit = depart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(total) { index ->
                        val fill = animateFloatAsState(
                            targetValue = when {
                                index + 1 > step -> 0f
                                page == OnboardingPage.Recall && index + 1 == step ->
                                    (recallStep.ordinal + 1f) / RecallDepthStep.entries.size
                                else -> 1f
                            },
                            animationSpec = OnboardingMotion.state(700),
                            label = "StepFill",
                        )
                        val strength = animateFloatAsState(
                            targetValue = if (index + 1 < step) 0.55f else 1f,
                            animationSpec = OnboardingMotion.state(700),
                            label = "StepStrength",
                        )
                        Spacer(
                            Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .drawBehind {
                                    drawRect(colors.strokeStrong)
                                    val width = size.width * fill.value
                                    drawRoundRect(
                                        color = colors.accentAmber,
                                        topLeft = Offset(
                                            if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width,
                                            0f,
                                        ),
                                        size = Size(width, size.height),
                                        cornerRadius = CornerRadius(size.height / 2f),
                                        alpha = strength.value,
                                    )
                                },
                        )
                    }
                }
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { rollTransition(targetState > initialState).using(null) },
                    label = "StepNumber",
                ) { number ->
                    Text(
                        text = stringResource(R.string.onboarding_step_count, number, total),
                        style = DayFramesTheme.typography.footnote,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    val context = LocalContext.current
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val haptic = LocalHapticFeedback.current
    val languageInteraction = remember { MutableInteractionSource() }

    var selectedLanguageCode by rememberSaveable {
        mutableStateOf(OnboardingPreferences.loadLanguage(context))
    }
    var languageSheetOpen by rememberSaveable { mutableStateOf(false) }
    val activeLanguage = OnboardingLanguages.firstOrNull { it.code == selectedLanguageCode }
        ?: OnboardingLanguages.first()

    val heroOffset = pageOffset(arriveMillis = 1600, departMillis = 240)
    val hero = LocalOnboardingArt.current?.get(R.drawable.onboarding_welcome_hero)

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - abs(heroOffset.value) }) {
        if (hero != null) {
            Image(
                bitmap = hero,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1f + 0.08f * abs(heroOffset.value)
                    scaleY = scaleX
                },
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.88f),
                    ),
                )
                .topAmbientGlow(strength = 0.12f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Top-right language selector pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .reveal(order = 5, distance = 8.dp)
                    .softPress(languageInteraction, pressedScale = 0.95f)
                    .clip(CircleShape)
                    .background(Color(0x99141416))
                    .border(1.dp, Color(0x33FFFFFF), CircleShape)
                    .clickable(
                        interactionSource = languageInteraction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        languageSheetOpen = true
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_language),
                    contentDescription = "Language",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(13.dp),
                )
                AnimatedContent(
                    targetState = activeLanguage.nativeName,
                    transitionSpec = {
                        rollTransition(forward = true).using(
                            SizeTransform(clip = false) { _, _ -> OnboardingMotion.state(420) },
                        )
                    },
                    label = "LanguageName",
                ) { name ->
                    Text(
                        text = name,
                        fontFamily = InterFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(bottom = 10.dp + OnboardingActionHeight + 24.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(stringResource(R.string.dayline_wordmark), style = typography.brandWordmarkLarge, color = colors.textPrimary, modifier = Modifier.reveal(order = 4, blur = 12.dp))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.dayline_welcome_headline), style = typography.displayTitle2, color = colors.textPrimary, modifier = Modifier.reveal(order = 6, blur = 12.dp))
            }
        }
    }

    if (languageSheetOpen) {
        LanguagePickerSheet(
            currentCode = selectedLanguageCode,
            onDismiss = { languageSheetOpen = false },
            onSave = { newCode ->
                selectedLanguageCode = newCode
                OnboardingPreferences.saveLanguage(context, newCode)
                languageSheetOpen = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguagePickerSheet(
    currentCode: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingCode by remember(currentCode) { mutableStateOf(currentCode) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bgRaised,
        contentColor = colors.textPrimary,
        scrimColor = colors.bgScrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 14.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.strokeStrong),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = "Select preferred language",
                style = typography.displayTitle2.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(OnboardingLanguages, key = { it.code }) { language ->
                    val isSelected = language.code == pendingCode
                    val interaction = remember { MutableInteractionSource() }
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF2B2112) else Color(0xFF141416),
                        animationSpec = OnboardingMotion.state(),
                        label = "LanguageCardBg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accentAmber else Color(0xFF232327),
                        animationSpec = OnboardingMotion.state(),
                        label = "LanguageCardBorder",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .softPress(interaction, pressedScale = 0.98f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
                            .selectable(
                                selected = isSelected,
                                interactionSource = interaction,
                                indication = null,
                                role = Role.RadioButton,
                            ) {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pendingCode = language.code
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = language.nativeName,
                                fontFamily = InterFont,
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = colors.textPrimary,
                            )
                            if (language.englishName != null) {
                                Text(
                                    text = language.englishName,
                                    style = typography.footnote,
                                    color = colors.textSecondary,
                                )
                            }
                        }

                        val dot = animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = spring(0.75f, 420f),
                            label = "LanguageDot",
                        )
                        val ringColor by animateColorAsState(
                            targetValue = if (isSelected) colors.accentAmber else colors.strokeStrong,
                            animationSpec = OnboardingMotion.state(),
                            label = "LanguageRing",
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .border(2.dp, ringColor, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .graphicsLayer {
                                        scaleX = dot.value.coerceAtLeast(0f)
                                        scaleY = scaleX
                                        alpha = dot.value.coerceIn(0f, 1f)
                                    }
                                    .background(colors.accentAmber, CircleShape),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            DaylinePillButton(
                label = "Save",
                onClick = {
                    // Let the sheet slide away before it leaves composition.
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onSave(pendingCode) }
                },
                style = DaylinePillStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun highlightTitleWord(
    rawTitle: String,
    word: String,
    accentColor: Color,
) = buildAnnotatedString {
    val idx = rawTitle.indexOf(word, ignoreCase = true)
    if (idx >= 0) {
        append(rawTitle.substring(0, idx))
        pushStyle(SpanStyle(color = accentColor))
        append(rawTitle.substring(idx, idx + word.length))
        pop()
        append(rawTitle.substring(idx + word.length))
    } else {
        append(rawTitle)
    }
}

@Composable
private fun DaysLivedPageContent(
    daysLived: Long,
    birthday: LocalDate,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val birthdayLabel = remember(birthday, locale) {
        birthday.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }
    val fullCount = remember(daysLived, locale) { NumberFormat.getIntegerInstance(locale).format(daysLived) }
    val countLabel = stringResource(R.string.dayline_days_youve_lived)
    val weeks = (daysLived / 7).toInt().coerceAtLeast(1)

    // The weeks fill in with the count, then most of them slip away as the question arrives.
    val lived = remember(daysLived) { Animatable(0f) }
    val faded = remember(daysLived) { Animatable(0f) }
    LaunchedEffect(daysLived) {
        lived.animateTo(1f, tween(1500, 250, CubicBezierEasing(0.45f, 0f, 0.2f, 1f)))
        faded.animateTo(1f, tween(1300, 350, CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val numberSize = with(LocalDensity.current) { minOf(88.sp.toPx(), maxWidth.toPx() * 0.25f).toSp() }
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 20.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .reveal(blur = 10.dp)
                    .clearAndSetSemantics { contentDescription = "$fullCount $countLabel" },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RollingNumber(
                    text = fullCount,
                    style = typography.displayFavorites.copy(
                        fontSize = numberSize,
                        lineHeight = numberSize * 1.1f,
                    ),
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.onboarding_days_lived_caption),
                    style = typography.headline,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.onboarding_days_since, birthdayLabel),
                style = typography.footnote,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.reveal(order = 1),
            )

            WeeksField(
                weeks = weeks,
                lived = { lived.value },
                faded = { faded.value },
                modifier = Modifier
                    .reveal(order = 2, distance = 12.dp)
                    .padding(top = 28.dp, bottom = 14.dp)
                    .weight(1f)
                    .fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.onboarding_days_dot_legend),
                style = typography.footnote,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.reveal(order = 4),
            )
            Text(
                text = stringResource(R.string.onboarding_days_reflection),
                style = typography.displayTitle2.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .reveal(order = 0)
                    .padding(top = 24.dp)
                    .graphicsLayer {
                        val shown = OnboardingMotion.Arrive.transform((faded.value * 1.4f).coerceAtMost(1f))
                        alpha = shown
                        translationY = 16.dp.toPx() * (1f - shown)
                        val radius = 10.dp.toPx() * (1f - shown)
                        renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Decal) else null
                    },
            )
        }
    }
}

/** A life so far: one dot for every week, the same scattered few staying lit as the rest fade. */
@Composable
private fun WeeksField(
    weeks: Int,
    lived: () -> Float,
    faded: () -> Float,
    modifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    Spacer(
        modifier.drawWithCache {
            // The largest grid whose cells still hold every week.
            var cell = minOf(16.dp.toPx(), size.width / 8f)
            while ((size.width / cell).toInt() * (size.height / cell).toInt() < weeks && cell > 2f) {
                cell -= 0.1f
            }
            val columns = (size.width / cell).toInt().coerceAtLeast(1)
            val rows = (weeks + columns - 1) / columns
            val left = (size.width - minOf(columns, weeks) * cell) / 2f + cell / 2f
            val top = ((size.height - rows * cell) / 2f).coerceAtLeast(0f) + cell / 2f
            val dot = cell * 0.5f
            fun place(week: Int): Offset {
                val column = week % columns
                val x = left + column * cell
                return Offset(
                    if (layoutDirection == LayoutDirection.Ltr) x else size.width - x,
                    top + week / columns * cell,
                )
            }
            val random = Random(weeks)
            val (kept, lost) = (0 until weeks).partition { random.nextFloat() < 0.035f }
            val keptDots = kept.map(::place)
            val lostDots = lost.map(::place)
            fun countBefore(list: List<Int>, week: Int): Int =
                list.binarySearch(week).let { if (it < 0) -it - 1 else it }
            val wave = maxOf(1, weeks / 10)

            onDrawBehind {
                val front = lived() * (weeks + wave)
                val solid = (front - wave).toInt().coerceIn(0, weeks)
                val amber = colors.accentAmber
                val lostColor = lerp(amber, colors.strokeStrong, faded())
                val lostSolid = countBefore(lost, solid)
                val keptSolid = countBefore(kept, solid)
                drawPoints(lostDots.subList(0, lostSolid), PointMode.Points, lostColor, dot, StrokeCap.Round)
                // The wave front, where dots are still growing in.
                for (week in solid until minOf(weeks, front.toInt() + 1)) {
                    val grown = ((front - week) / wave).coerceIn(0f, 1f)
                    drawCircle(amber, dot / 2f * (0.4f + 0.6f * grown), place(week), alpha = grown)
                }
                val keptSize = dot * (1f + 0.5f * faded())
                val visibleKept = keptDots.subList(0, keptSolid)
                if (faded() > 0f) {
                    drawPoints(visibleKept, PointMode.Points, amber, keptSize * 2f, StrokeCap.Round, alpha = 0.16f * faded())
                }
                drawPoints(visibleKept, PointMode.Points, amber, keptSize, StrokeCap.Round)
            }
        },
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RecallPageContent(
    today: LocalDate,
    recallStep: RecallDepthStep,
    answers: IntArray,
    answersEnabled: Boolean,
    onSelectRecall: (RecallOption) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sectionGap = (maxHeight * 0.06f).coerceIn(28.dp, 44.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            RecallPhotoTimeline(
                answers = answers,
                activeStep = recallStep,
                modifier = Modifier.reveal(unclipped = true).widthIn(max = 336.dp).fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_recall_heading),
                style = typography.displayTitle2.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.reveal(order = 1, blur = 8.dp),
            )

            Spacer(Modifier.height(sectionGap))
            val stepTransition = updateTransition(recallStep, label = "RecallQuestion")
            val direction = with(stepTransition.segment) {
                if (targetState.ordinal >= initialState.ordinal) 1 else -1
            }
            stepTransition.AnimatedContent(
                // The text animates itself with this transition; see Modifier.reveal.
                transitionSpec = {
                    (EnterTransition.None togetherWith ExitTransition.None).using(
                        SizeTransform(clip = false) { _, _ -> OnboardingMotion.state(420) },
                    )
                },
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .reveal(order = 2, unclipped = true)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) { step ->
                val scene = this
                val motion = remember(scene, direction) { PageMotion(scene, direction) }
                val locale = LocalConfiguration.current.locales[0]
                val date = step.dateFrom(today)
                val dateLabel = when (step) {
                    RecallDepthStep.LastYear, RecallDepthStep.LastMonth -> remember(date, step, locale) {
                        val skeleton = if (step == RecallDepthStep.LastYear) "yMMMd" else "MMMd"
                        val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
                        date.format(DateTimeFormatter.ofPattern(pattern, locale))
                    }
                    RecallDepthStep.LastWeek -> stringResource(
                        R.string.onboarding_recall_last_weekday,
                        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                    )
                }
                val fullQuestion = stringResource(step.questionRes)
                val timePhrase = stringResource(step.titleRes)
                val highlightedQuestion = remember(fullQuestion, timePhrase, colors.accentAmber) {
                    highlightTitleWord(fullQuestion, timePhrase, colors.accentAmber)
                }
                CompositionLocalProvider(LocalPageMotion provides motion) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .reveal(order = 0, distance = 16.dp)
                                .background(colors.bgControl, CircleShape)
                                .border(1.dp, colors.strokeStrong, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_calendar),
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = dateLabel,
                                style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = highlightedQuestion,
                            style = typography.displayTitle2.copy(fontSize = 26.sp, lineHeight = 32.sp),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .reveal(order = 1, distance = 20.dp, blur = 10.dp)
                                .padding(horizontal = 8.dp)
                                .clearAndSetSemantics { contentDescription = fullQuestion },
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RecallOption.entries.forEachIndexed { index, option ->
                    RecallOptionChip(
                        option = option,
                        selected = option.ordinal == answers[recallStep.ordinal],
                        enabled = answersEnabled,
                        modifier = Modifier.reveal(order = 3 + index).weight(1f).fillMaxHeight(),
                        onClick = { onSelectRecall(option) },
                    )
                }
            }
            Spacer(Modifier.weight(0.75f))
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RecallPhotoTimeline(
    answers: IntArray,
    activeStep: RecallDepthStep?,
    modifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val showingSummary = activeStep == null
    val steps = RecallDepthStep.entries
    val visibleCount = activeStep?.let { it.ordinal + 1 } ?: steps.size

    // Between the last question and the summary the photos themselves travel, so their pose has to
    // start from the other page's and ease into this one's.
    val arrival = LocalPageMotion.current?.visibility?.transition?.animateFloat(
        transitionSpec = { OnboardingMotion.glide() },
        label = "RecallPhotoPose",
    ) { state -> if (state == EnterExitState.PreEnter) 0f else 1f }
    val fan = { if (showingSummary) arrival?.value ?: 1f else 1f - (arrival?.value ?: 1f) }

    BoxWithConstraints(modifier.padding(top = 12.dp)) {
        val spacing = 12.dp
        val photoWidth = ((maxWidth - spacing * (steps.size - 1)) / steps.size).coerceAtLeast(0.dp)
        steps.forEach { step ->
            val answer = RecallOption.entries.getOrNull(answers[step.ordinal])
            val active = step == activeStep
            val position = step.ordinal - (visibleCount - 1) / 2f
            val horizontalOffset by animateDpAsState(
                targetValue = (photoWidth + spacing) * position,
                animationSpec = OnboardingMotion.glide(),
                label = "RecallPhotoPosition",
            )
            AnimatedVisibility(
                visible = step.ordinal < visibleCount,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(horizontalOffset.roundToPx(), 0) }
                    .width(photoWidth),
                enter = EnterTransition.None,
                exit = ExitTransition.None,
            ) {
                // Not fadeIn: its offscreen layer would crop the raised photo's corners.
                val shown = transition.animateFloat(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            tween(OnboardingMotion.ArriveMillis, 80, OnboardingMotion.Arrive)
                        } else {
                            tween(OnboardingMotion.DepartMillis, easing = OnboardingMotion.Depart)
                        }
                    },
                    label = "RecallPhotoShown",
                ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
                val focus = animateFloatAsState(
                    targetValue = if (active) 1f else 0f,
                    animationSpec = OnboardingMotion.glide(),
                    label = "RecallPhotoFocus",
                )
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = shown.value
                        scaleX = 0.86f + 0.14f * shown.value
                        scaleY = scaleX
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }.padding(
                        top = if (showingSummary && step != RecallDepthStep.LastMonth) 12.dp else 0.dp,
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RecallTimelinePhoto(
                        imageRes = step.photoRes,
                        answer = answer,
                        focus = {
                            when {
                                step != RecallDepthStep.LastWeek -> focus.value
                                showingSummary -> 1f - fan()
                                else -> focus.value * (1f - fan())
                            }
                        },
                        modifier = Modifier
                            .travelsBetweenPages(step)
                            .fillMaxWidth()
                            .graphicsLayer {
                                if (visibleCount == steps.size) rotationZ = (step.ordinal - 1) * 5f * fan()
                            },
                    )
                    Spacer(Modifier.height(if (showingSummary) 12.dp else 8.dp))
                    val titleColor by animateColorAsState(
                        targetValue = if (active) colors.accentAmber else colors.textPrimary,
                        animationSpec = OnboardingMotion.state(420),
                        label = "RecallPhotoTitle",
                    )
                    Text(
                        text = stringResource(step.titleRes),
                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = titleColor,
                        textAlign = TextAlign.Center,
                    )
                    if (showingSummary && answer != null) {
                        Spacer(Modifier.height(6.dp))
                        val remembered = answer == RecallOption.Clearly
                        Text(
                            text = stringResource(answer.labelRes),
                            style = typography.footnote.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            color = if (remembered) colors.accentAmber else colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .reveal(order = 3 + step.ordinal, distance = 8.dp)
                                .background(
                                    if (remembered) colors.accentAmber.copy(alpha = 0.13f) else colors.bgRaised,
                                    CircleShape,
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The photo's rounded outline with a bite torn from its lower corner; [tear] opens the bite. */
private class TornPhotoShape(private val tear: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = size.width
        val height = size.height
        val photo = Path().apply {
            addRoundRect(RoundRect(0f, 0f, width, height, CornerRadius(size.minDimension * 0.16f)))
        }
        val kept = Path().apply {
            moveTo(0f, 0f)
            lineTo(width, 0f)
            TornEdge.forEach { (x, y) ->
                lineTo(width * lerp(1f, x, tear), height * lerp(1f, y, tear))
            }
            lineTo(0f, height)
            close()
        }
        return Outline.Generic(Path().apply { op(photo, kept, PathOperation.Intersect) })
    }

    private companion object {
        val TornEdge = listOf(
            1f to 0.66f, 0.88f to 0.73f, 0.91f to 0.80f, 0.76f to 0.84f, 0.79f to 0.92f, 0.66f to 1f,
        )
    }
}

@Composable
private fun RecallTimelinePhoto(
    @DrawableRes imageRes: Int,
    answer: RecallOption?,
    focus: () -> Float,
    modifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    val cornerFraction = 0.16f
    val torn = answer == RecallOption.NoIdea
    val tear by animateFloatAsState(
        targetValue = if (torn) 1f else 0f,
        animationSpec = OnboardingMotion.state(520),
        label = "RecallPhotoTear",
    )
    val shape = if (tear > 0f) TornPhotoShape(tear) else RoundedCornerShape(percent = 16)
    val glow by animateFloatAsState(
        targetValue = if (answer == RecallOption.Clearly) 1f else 0f,
        animationSpec = OnboardingMotion.state(520),
        label = "RecallPhotoGlow",
    )
    val softBlurRadius = 3.5.dp
    val blurRadius by animateDpAsState(
        targetValue = if (answer == RecallOption.Roughly) softBlurRadius else 0.dp,
        animationSpec = OnboardingMotion.state(520),
        label = "RecallPhotoBlur",
    )
    val saturation by animateFloatAsState(
        targetValue = if (torn) 0f else 1f,
        animationSpec = OnboardingMotion.state(520),
        label = "RecallPhotoSaturation",
    )
    val photoFilter = if (saturation < 1f) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
    } else {
        null
    }
    val nativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .aspectRatio(0.86f)
            .graphicsLayer {
                translationY = -8.dp.toPx() * focus()
                scaleX = 1f + 0.05f * focus()
                scaleY = scaleX
            }
            .drawBehind {
                if (glow > 0f) {
                    val radius = CornerRadius(size.minDimension * cornerFraction)
                    for (width in 12 downTo 2 step 2) {
                        drawRoundRect(
                            color = colors.accentAmber.copy(alpha = glow * 0.10f),
                            cornerRadius = radius,
                            style = Stroke(width.dp.toPx()),
                        )
                    }
                }
            }
            .border(
                2.dp,
                if (glow > 0f) colors.accentAmber.copy(alpha = glow) else colors.strokeHairline,
                shape,
            )
            .clip(shape)
            .drawWithContent {
                drawContent()
                if (torn) {
                    val crease = Color.White.copy(alpha = (1f - saturation) * 0.42f)
                    drawLine(
                        color = crease,
                        start = Offset(size.width * 0.12f, size.height * 0.20f),
                        end = Offset(size.width * 0.81f, size.height * 0.74f),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawLine(
                        color = crease,
                        start = Offset(size.width * 0.06f, size.height * 0.30f),
                        end = Offset(size.width * 0.38f, size.height * 0.55f),
                        strokeWidth = 0.7.dp.toPx(),
                    )
                }
            },
    ) {
        val photo = LocalOnboardingArt.current?.get(imageRes)
        if (photo != null) Image(
            bitmap = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = photoFilter,
            modifier = Modifier
                .fillMaxSize()
                .then(if (nativeBlur) Modifier.blur(blurRadius, BlurredEdgeTreatment(shape)) else Modifier),
        )
        if (!nativeBlur && blurRadius > 0.dp) {
            // Android 8–11 lack Compose's hardware blur. Upscale a sampled copy to soften the photo.
            val resources = LocalContext.current.resources
            val softPhoto = remember(resources, imageRes) {
                val options = BitmapFactory.Options().apply { inSampleSize = 32 }
                BitmapFactory.decodeResource(resources, imageRes, options).asImageBitmap()
            }
            Image(
                bitmap = softPhoto,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = blurRadius / softBlurRadius * 0.65f },
            )
        }
    }
}

@Composable
private fun RecallSummaryPage(answers: IntArray) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val clearlyRemembered = answers.count { it == RecallOption.Clearly.ordinal }
    val allRemembered = clearlyRemembered == RecallDepthStep.entries.size
    val title = when {
        allRemembered -> R.string.onboarding_recall_summary_all_clear
        clearlyRemembered == 0 -> R.string.onboarding_recall_summary_none_clear
        answers[RecallDepthStep.LastWeek.ordinal] != RecallOption.Clearly.ordinal ->
            R.string.onboarding_recall_summary_week_faded
        else -> R.string.onboarding_recall_summary_some_clear
    }
    val body = if (allRemembered) {
        R.string.onboarding_recall_summary_all_clear_body
    } else {
        R.string.onboarding_recall_summary_body
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 382.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                RecallPhotoTimeline(
                    answers = answers,
                    activeStep = null,
                    modifier = Modifier.reveal(unclipped = true).widthIn(max = 336.dp).fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(20.dp))
            val rule = pageOffset(order = 5)
            Spacer(
                Modifier
                    .graphicsLayer { scaleX = 1f - abs(rule.value) }
                    .size(width = 28.dp, height = 3.dp)
                    .background(colors.accentAmber, CircleShape),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(title),
                style = typography.displayTitle2.copy(fontSize = 32.sp, lineHeight = 38.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.reveal(order = 6, blur = 10.dp).widthIn(max = 380.dp).padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(body),
                style = typography.headline.copy(fontSize = 16.sp, lineHeight = 24.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.reveal(order = 7).widthIn(max = 340.dp).padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun MemoryMilestonePage(today: LocalDate, birthday: LocalDate) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val configuration = LocalConfiguration.current
    val heroOffset = pageOffset(arriveMillis = 1600, departMillis = 260)
    val hero = LocalOnboardingArt.current?.get(R.drawable.onboarding_memory_moments)
    val daysUntilBirthday = ChronoUnit.DAYS.between(today, birthday.plusYears(80)).toInt()
    val locale = configuration.locales[0]

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(bottom = OnboardingBottomGap + OnboardingActionHeight),
    ) {
        val heroHeight = (configuration.screenHeightDp.dp * 0.8f).coerceAtMost(maxHeight)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .graphicsLayer { alpha = 1f - abs(heroOffset.value) }
                .clipToBounds(),
        ) {
            if (hero != null) Image(
                bitmap = hero,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize().graphicsLayer {
                    scaleX = 1f + 0.08f * abs(heroOffset.value)
                    scaleY = scaleX
                },
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.42f to Color.Transparent,
                            0.68f to colors.bgBase.copy(alpha = 0.55f),
                            0.9f to colors.bgBase.copy(alpha = 0.93f),
                            1f to colors.bgBase,
                        ),
                    )
                    .topAmbientGlow(strength = 0.12f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .reveal(distance = 0.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, colors.bgBase.copy(alpha = 0.75f), colors.bgBase),
                        ),
                    )
                    .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 18.dp),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_memory_milestone_title),
                    style = typography.displayTitle2.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    color = colors.textPrimary,
                    modifier = Modifier.reveal(order = 3, blur = 10.dp),
                )

                if (daysUntilBirthday > 0) {
                    val formatter = remember(locale) { NumberFormat.getIntegerInstance(locale) }
                    val dayCount = remember(daysUntilBirthday, formatter) { formatter.format(daysUntilBirthday) }
                    val numberStyle = typography.displayFavorites.copy(
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = "tnum",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.reveal(order = 4).semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RollingNumber(
                            text = dayCount,
                            style = numberStyle,
                            color = colors.accentAmber,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = dayCount },
                            delayMillis = 420,
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.onboarding_memory_milestone_count_label,
                                daysUntilBirthday,
                            ),
                            style = typography.headline,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.onboarding_memory_milestone_body),
                    style = typography.headline.copy(fontSize = 16.sp, lineHeight = 23.sp),
                    color = colors.textSecondary,
                    modifier = Modifier.reveal(order = 5),
                )
            }
        }
    }
}

@Composable
private fun RecallOptionChip(
    option: RecallOption,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentAmberSoft else colors.bgRaised,
        animationSpec = OnboardingMotion.state(),
        label = "RecallChipBackground",
    )
    val outline by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else colors.strokeHairline,
        animationSpec = OnboardingMotion.state(),
        label = "RecallChipOutline",
    )
    val emphasis = animateFloatAsState(
        targetValue = if (selected) 1.14f else 1f,
        animationSpec = spring(0.7f, 420f),
        label = "RecallChipEmoji",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else colors.textPrimary,
        animationSpec = OnboardingMotion.state(),
        label = "RecallChipText",
    )
    Column(
        modifier = modifier
            .heightIn(min = 74.dp)
            .softPress(interaction, pressedScale = 0.96f)
            .clip(shape)
            .background(background)
            .border(1.dp, outline, shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = option.emoji,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = emphasis.value
                    scaleY = scaleX
                }
                .clearAndSetSemantics {},
        )
        Text(
            text = stringResource(option.labelRes),
            style = DayFramesTheme.typography.footnote.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BirthdayPageContent(
    minYear: Int,
    maxYear: Int,
    year: Int,
    month: Int,
    day: Int,
    maxDay: Int,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onDayChange: (Int) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .reveal(fromScale = 0.9f)
                    .clip(CircleShape)
                    .background(Color(0x22FFFFFF))
                    .border(1.25.dp, Color(0x3DFFFFFF), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "🎉",
                        fontSize = 24.sp,
                    )
                    Text(
                        text = "🥳",
                        fontSize = 24.sp,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            val rawTitle = stringResource(R.string.dayline_birthday_title)
            val styledTitle = remember(rawTitle, colors.accentAmber) {
                highlightTitleWord(rawTitle, "birthday", colors.accentAmber)
            }
            Text(
                text = styledTitle,
                style = typography.displayTitle2.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.reveal(order = 1, blur = 10.dp),
            )

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .reveal(order = 2, fromScale = 0.97f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF131315))
                    .border(1.dp, colors.strokeHairline, RoundedCornerShape(24.dp))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WheelItemHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF333335)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmoothDateWheel(
                        count = 12,
                        selectedIndex = month - 1,
                        label = { idx ->
                            Month.of(idx + 1).getDisplayName(TextStyle.FULL, Locale.getDefault())
                        },
                        accessibilityLabel = "Month",
                        onSelected = { idx -> onMonthChange(idx + 1) },
                        modifier = Modifier.weight(1.35f),
                    )
                    SmoothDateWheel(
                        count = maxDay,
                        selectedIndex = (day - 1).coerceIn(0, maxDay - 1),
                        label = { idx -> (idx + 1).toString() },
                        accessibilityLabel = "Day",
                        onSelected = { idx -> onDayChange(idx + 1) },
                        modifier = Modifier.weight(0.65f),
                    )
                    SmoothDateWheel(
                        count = maxYear - minYear + 1,
                        selectedIndex = (year - minYear).coerceIn(0, maxYear - minYear),
                        label = { idx -> (minYear + idx).toString() },
                        accessibilityLabel = "Year",
                        onSelected = { idx -> onYearChange(minYear + idx) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AudiencePageContent(
    selected: PhotoAudienceOption?,
    onSelect: (PhotoAudienceOption) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollagePhotoTile(R.drawable.prompt_chai, order = 0)
                        CollagePhotoTile(R.drawable.sunday_gig, order = 1)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollagePhotoTile(R.drawable.prompt_flowers, order = 2)
                        CollagePhotoTile(R.drawable.park_walk, order = 3)
                    }
                }

                Spacer(Modifier.height(24.dp))

                val rawTitle = stringResource(R.string.dayline_who_photos_for)
                val styledTitle = remember(rawTitle, colors.accentAmber) {
                    highlightTitleWord(rawTitle, "photos", colors.accentAmber)
                }
                Text(
                    text = styledTitle,
                    style = typography.displayTitle2.copy(
                        fontSize = 25.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .reveal(order = 2, blur = 10.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PhotoAudienceOption.entries.forEachIndexed { index, option ->
                    AudienceOptionCard(
                        modifier = Modifier.reveal(order = 3 + index),
                        option = option,
                        selected = option == selected,
                        onClick = { onSelect(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CollagePhotoTile(@DrawableRes imageRes: Int, order: Int) {
    Image(
        painter = painterResource(imageRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .reveal(order = order, fromScale = 0.88f)
            .size(96.dp)
            .clip(RoundedCornerShape(16.dp)),
    )
}

@Composable
private fun AudienceOptionCard(
    option: PhotoAudienceOption,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF2B2112) else Color(0xFF141416),
        animationSpec = OnboardingMotion.state(),
        label = "AudienceCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else Color(0xFF232327),
        animationSpec = OnboardingMotion.state(),
        label = "AudienceCardBorder",
    )
    val badgeColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF423117) else Color(0xFF222226),
        animationSpec = OnboardingMotion.state(),
        label = "AudienceBadgeBg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else colors.textSecondary,
        animationSpec = OnboardingMotion.state(),
        label = "AudienceIconTint",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .softPress(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(option.iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            text = stringResource(option.labelRes),
            fontFamily = InterFont,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        DrawnCheck(visible = selected, color = colors.accentAmber, modifier = Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmoothDateWheel(
    count: Int,
    selectedIndex: Int,
    label: (Int) -> String,
    accessibilityLabel: String,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animate = motionEnabled()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnSelected by rememberUpdatedState(onSelected)

    val sidePadding = WheelVisibleItems / 2
    val itemCount = count + sidePadding * 2
    val initialFirstVisible = selectedIndex.coerceIn(0, count - 1)

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialFirstVisible,
    )
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val density = LocalDensity.current
    val itemHeightPx = with(density) { WheelItemHeight.toPx() }

    val centerSlotIndex by remember(listState) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            val rounded = if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2f) first + 1 else first
            rounded + sidePadding
        }
    }

    val currentValue by remember(listState, count) {
        derivedStateOf {
            (centerSlotIndex - sidePadding).coerceIn(0, count - 1)
        }
    }

    var initializedHaptics by remember { mutableStateOf(false) }
    LaunchedEffect(currentValue) {
        latestOnSelected(currentValue)
        if (initializedHaptics) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            initializedHaptics = true
        }
    }

    LaunchedEffect(listState, count, selectedIndex) {
        if (!listState.isScrollInProgress && currentValue != selectedIndex) {
            val targetFirst = selectedIndex.coerceIn(0, count - 1)
            if (animate) {
                listState.animateScrollToItem(targetFirst)
            } else {
                listState.scrollToItem(targetFirst)
            }
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(WheelItemHeight * WheelVisibleItems)
            .semantics { contentDescription = "$accessibilityLabel, ${label(currentValue)}" },
    ) {
        items(itemCount) { index ->
            val valueIndex = index - sidePadding
            val isReal = valueIndex in 0 until count
            val isCentered = index == centerSlotIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelItemHeight)
                    .graphicsLayer {
                        val currentCenter =
                            listState.firstVisibleItemIndex +
                                listState.firstVisibleItemScrollOffset / itemHeightPx
                        val offsetFromCenter = (index - sidePadding) - currentCenter
                        val dist = abs(offsetFromCenter).coerceIn(0f, 2.5f)
                        val t = (dist / 2f).coerceIn(0f, 1f)

                        val scale = lerp(1.02f, 0.86f, t)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1.0f, 0.36f, t)
                        if (animate) {
                            rotationX = (-offsetFromCenter * 16f).coerceIn(-38f, 38f)
                            cameraDistance = 14f * density.density
                        }
                    }
                    .then(
                        if (isReal && !isCentered) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                scope.launch {
                                    val target = (index - sidePadding).coerceAtLeast(0)
                                    if (animate) {
                                        listState.animateScrollToItem(target)
                                    } else {
                                        listState.scrollToItem(target)
                                    }
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isReal) {
                    Text(
                        text = label(valueIndex),
                        fontFamily = InterFont,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
