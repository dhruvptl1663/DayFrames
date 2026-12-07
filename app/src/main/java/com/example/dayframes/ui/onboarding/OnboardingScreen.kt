package com.example.dayframes.ui.onboarding

import android.graphics.BitmapFactory
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.home.enterSoftly
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.pressScale
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.ambientScreenBackground
import com.example.dayframes.ui.theme.topAmbientGlow
import com.example.dayframes.ui.theme.InterFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

private enum class OnboardingScreenStage {
    Welcome,
    Questions,
}

private enum class OnboardingQuestionPage {
    Audience,
    Birthday,
    DaysLived,
    Recall,
    RecallSummary,
    Reflection,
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
private val WheelItemHeight = 44.dp
private const val WheelVisibleItems = 5

internal fun daysInMonth(year: Int, month: Int): Int = YearMonth.of(year, month).lengthOfMonth()

@Composable
internal fun OnboardingScreen(
    today: LocalDate,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val animated = motionEnabled()
    var screenStage by rememberSaveable { mutableStateOf(OnboardingScreenStage.Welcome) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .ambientScreenBackground(),
    ) {
        AnimatedContent(
            targetState = screenStage,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                if (!animated) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) {
                        if (forward) it / 8 else -it / 8
                    } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                            if (forward) -it / 10 else it / 10
                        } + fadeOut(tween(180)))
                }
            },
            label = "OnboardingScreenStageTransition",
        ) { currentStage ->
            when (currentStage) {
                OnboardingScreenStage.Welcome -> WelcomeStage(
                    onBegin = { screenStage = OnboardingScreenStage.Questions },
                )
                OnboardingScreenStage.Questions -> OnboardingQuestionsScreen(
                    today = today,
                    onBackToWelcome = { screenStage = OnboardingScreenStage.Welcome },
                    onFinish = { birthday, audience ->
                        OnboardingPreferences.saveBirthday(context, birthday)
                        OnboardingPreferences.saveAudience(context, audience.name)
                        OnboardingPreferences.markCompletedOnly(context)
                        onCompleted()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WelcomeStage(onBegin: () -> Unit) {
    val context = LocalContext.current
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val haptic = LocalHapticFeedback.current
    val animated = motionEnabled()
    val languageInteraction = remember { MutableInteractionSource() }

    var selectedLanguageCode by rememberSaveable {
        mutableStateOf(OnboardingPreferences.loadLanguage(context))
    }
    var languageSheetOpen by rememberSaveable { mutableStateOf(false) }
    val activeLanguage = OnboardingLanguages.firstOrNull { it.code == selectedLanguageCode }
        ?: OnboardingLanguages.first()

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.onboarding_welcome_hero),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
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
                    .pressScale(languageInteraction, enabled = animated)
                    .clip(CircleShape)
                    .background(Color(0x99141416))
                    .border(1.dp, Color(0x33FFFFFF), CircleShape)
                    .clickable(
                        interactionSource = languageInteraction,
                        indication = ripple(bounded = true),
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
                Text(
                    text = activeLanguage.nativeName,
                    fontFamily = InterFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .enterSoftly(offsetDp = 12.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(stringResource(R.string.dayline_wordmark), style = typography.brandWordmarkLarge, color = colors.textPrimary)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.dayline_welcome_headline), style = typography.displayTitle2, color = colors.textPrimary)
                Spacer(Modifier.height(24.dp))
                DaylinePillButton(
                    label = stringResource(R.string.dayline_lets_begin),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBegin()
                    },
                    style = DaylinePillStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )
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
    val animated = motionEnabled()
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
                        animationSpec = if (animated) tween(180) else snap(),
                        label = "LanguageCardBg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accentAmber else Color(0xFF232327),
                        animationSpec = if (animated) tween(180) else snap(),
                        label = "LanguageCardBorder",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale(interaction, enabled = animated)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
                            .selectable(
                                selected = isSelected,
                                interactionSource = interaction,
                                indication = ripple(bounded = true),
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

                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.dp else 1.5.dp,
                                    color = if (isSelected) colors.accentAmber else colors.strokeStrong,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentAmber),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            DaylinePillButton(
                label = "Save",
                onClick = { onSave(pendingCode) },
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun OnboardingQuestionsScreen(
    today: LocalDate,
    onBackToWelcome: () -> Unit,
    onFinish: (LocalDate, PhotoAudienceOption) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val animated = motionEnabled()
    val haptic = LocalHapticFeedback.current
    val layoutDirectionSign = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val backInteraction = remember { MutableInteractionSource() }

    var page by rememberSaveable { mutableStateOf(OnboardingQuestionPage.Audience) }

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

    LaunchedEffect(page, recallStep, recallAnswerPending, animated) {
        if (page == OnboardingQuestionPage.Recall && recallAnswerPending) {
            // Let the selected answer register before advancing.
            if (animated) delay(180L)
            if (!recallAnswerPending) return@LaunchedEffect
            val nextStep = RecallDepthStep.entries.getOrNull(recallStep.ordinal + 1)
            if (nextStep == null) {
                page = OnboardingQuestionPage.RecallSummary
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

    fun handleBack() {
        recallAnswerPending = false
        when (page) {
            OnboardingQuestionPage.Audience -> onBackToWelcome()
            OnboardingQuestionPage.Birthday -> page = OnboardingQuestionPage.Audience
            OnboardingQuestionPage.DaysLived -> page = OnboardingQuestionPage.Birthday
            OnboardingQuestionPage.Recall -> when (recallStep) {
                RecallDepthStep.LastYear -> page = OnboardingQuestionPage.DaysLived
                RecallDepthStep.LastMonth -> recallStep = RecallDepthStep.LastYear
                RecallDepthStep.LastWeek -> recallStep = RecallDepthStep.LastMonth
            }
            OnboardingQuestionPage.RecallSummary -> page = OnboardingQuestionPage.Recall
            OnboardingQuestionPage.Reflection -> page = OnboardingQuestionPage.RecallSummary
        }
    }

    BackHandler { handleBack() }

    val morphBoundsTransform = remember {
        BoundsTransform { _, _ ->
            spring(dampingRatio = 0.86f, stiffness = 300f)
        }
    }

    val showMilestone = page == OnboardingQuestionPage.Reflection
    val questionPage = if (showMilestone) OnboardingQuestionPage.RecallSummary else page

    AnimatedContent(
        targetState = showMilestone,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (animated) {
                val direction = if (targetState) 1 else -1
                val enter = fadeIn(tween(270, delayMillis = 35)) +
                    slideInVertically(tween(320, easing = FastOutSlowInEasing)) { direction * it / 18 }
                val exit = fadeOut(tween(180)) +
                    slideOutVertically(tween(230, easing = FastOutSlowInEasing)) { -direction * it / 24 }
                (enter togetherWith exit).using(null)
            } else {
                (EnterTransition.None togetherWith ExitTransition.None).using(null)
            }
        },
        label = "OnboardingFinishTransition",
    ) { finishing ->
        if (finishing) {
            val birthday = minOf(LocalDate.of(year, month, effectiveDay), today)
            MemoryMilestoneScreen(
                today = today,
                birthday = birthday,
                onBack = ::handleBack,
                onStart = {
                    val audience = selectedAudience ?: PhotoAudienceOption.ForMe
                    onFinish(birthday, audience)
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                // Shared top bar stays anchored while components transform
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pressScale(backInteraction, enabled = animated)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = backInteraction,
                                indication = ripple(bounded = true),
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    handleBack()
                                },
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_chevron_left),
                            contentDescription = stringResource(R.string.onboarding_back),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    val step = questionPage.ordinal + 1
                    val total = OnboardingQuestionPage.RecallSummary.ordinal + 1
                    Row(
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(total) { index ->
                            val tint by animateColorAsState(
                                targetValue = when {
                                    index + 1 == step -> colors.accentAmber
                                    index + 1 < step -> colors.accentAmber.copy(alpha = 0.55f)
                                    else -> colors.strokeStrong
                                },
                                animationSpec = if (animated) tween(200) else snap(),
                                label = "StepColor",
                            )
                            Spacer(Modifier.weight(1f).height(4.dp).background(tint, CircleShape))
                        }
                    }
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            if (animated) {
                                val direction = if (targetState > initialState) 1 else -1
                                val enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { direction * it / 3 }
                                val exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { -direction * it / 3 }
                                (enter togetherWith exit).using(null)
                            } else {
                                (EnterTransition.None togetherWith ExitTransition.None).using(null)
                            }
                        },
                        label = "OnboardingStepNumber",
                    ) { number ->
                        Text(
                            text = stringResource(R.string.onboarding_step_count, number, total),
                            style = DayFramesTheme.typography.footnote,
                            color = colors.textSecondary,
                        )
                    }
                }

                // Size each question for its own footer so button transitions do not resize the content.
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    // SharedTransitionLayout morphs matching components smoothly between pages
                    SharedTransitionLayout(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        AnimatedContent(
                            targetState = questionPage,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                if (!animated) {
                                    (EnterTransition.None togetherWith ExitTransition.None).using(null)
                                } else if (
                                    initialState == OnboardingQuestionPage.Birthday ||
                                    targetState == OnboardingQuestionPage.Birthday
                                ) {
                                    (fadeIn(tween(220, delayMillis = 35)) togetherWith fadeOut(tween(160)))
                                        .using(null)
                                } else {
                                    val direction = if (targetState.ordinal > initialState.ordinal) {
                                        layoutDirectionSign
                                    } else {
                                        -layoutDirectionSign
                                    }
                                    val enter = fadeIn(tween(260, delayMillis = 30)) +
                                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { direction * it / 16 }
                                    val exit = fadeOut(tween(170)) +
                                        slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { -direction * it / 20 }
                                    (enter togetherWith exit).using(null)
                                }
                            },
                            label = "QuestionPageMorph",
                        ) questionScene@ { currentPage ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = 20.dp,
                                        end = 20.dp,
                                        bottom = if (currentPage == OnboardingQuestionPage.Recall) {
                                            0.dp
                                        } else {
                                            OnboardingActionHeight
                                        },
                                    ),
                            ) {
                                when (currentPage) {
                                    OnboardingQuestionPage.Audience -> AudiencePageContent(
                                        selected = selectedAudience,
                                        onSelect = { selectedAudience = it },
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@questionScene,
                                        boundsTransform = morphBoundsTransform,
                                    )
                                    OnboardingQuestionPage.Birthday -> BirthdayPageContent(
                                        minYear = minYear,
                                        maxYear = maxYear,
                                        year = year,
                                        month = month,
                                        day = effectiveDay,
                                        maxDay = maxDay,
                                        onYearChange = { year = it },
                                        onMonthChange = { month = it },
                                        onDayChange = { day = it },
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@questionScene,
                                        boundsTransform = morphBoundsTransform,
                                    )
                                    OnboardingQuestionPage.DaysLived -> {
                                        val safeDay = effectiveDay.coerceAtMost(daysInMonth(year, month))
                                        val picked = LocalDate.of(year, month, safeDay)
                                        val safeDate = if (picked.isAfter(today)) today else picked
                                        val totalDays = ChronoUnit.DAYS.between(safeDate, today).coerceAtLeast(0L)
                                        DaysLivedPageContent(
                                            daysLived = totalDays,
                                            birthday = safeDate,
                                            cardModifier = Modifier.morphBounds(
                                                "primaryCard",
                                                animated,
                                                this@SharedTransitionLayout,
                                                this@questionScene,
                                                morphBoundsTransform,
                                            ),
                                        )
                                    }
                                    OnboardingQuestionPage.Recall -> {
                                        val shownStep = recallStep
                                        RecallPageContent(
                                            today = today,
                                            recallStep = shownStep,
                                            answers = recallAnswers,
                                            answersEnabled = page == OnboardingQuestionPage.Recall && !recallAnswerPending,
                                            onSelectRecall = { option ->
                                                if (page == OnboardingQuestionPage.Recall && recallStep == shownStep && !recallAnswerPending) {
                                                    recallAnswers = recallAnswers.copyOf().apply {
                                                        this[shownStep.ordinal] = option.ordinal
                                                    }
                                                    recallAnswerPending = true
                                                }
                                            },
                                        )
                                    }
                                    OnboardingQuestionPage.RecallSummary -> RecallSummaryPage(recallAnswers)
                                    OnboardingQuestionPage.Reflection -> Unit
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = questionPage,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        transitionSpec = {
                            if (animated) {
                                (fadeIn(tween(200, delayMillis = 45)) togetherWith fadeOut(tween(130)))
                                    .using(null)
                            } else {
                                (EnterTransition.None togetherWith ExitTransition.None).using(null)
                            }
                        },
                        label = "OnboardingAction",
                    ) { shownPage ->
                        val ctaLabel = when (shownPage) {
                            OnboardingQuestionPage.Audience -> R.string.onboarding_continue
                            OnboardingQuestionPage.Birthday -> R.string.dayline_count_my_days
                            OnboardingQuestionPage.DaysLived -> R.string.onboarding_reflect_continue
                            OnboardingQuestionPage.RecallSummary -> R.string.onboarding_recall_summary_continue
                            OnboardingQuestionPage.Recall, OnboardingQuestionPage.Reflection -> null
                        }
                        if (ctaLabel != null) {
                            DaylinePillButton(
                                label = stringResource(ctaLabel),
                                onClick = action@ {
                                    if (page != shownPage) return@action
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (page) {
                                        OnboardingQuestionPage.Audience -> page = OnboardingQuestionPage.Birthday
                                        OnboardingQuestionPage.Birthday -> page = OnboardingQuestionPage.DaysLived
                                        OnboardingQuestionPage.DaysLived -> {
                                            recallStep = RecallDepthStep.LastYear
                                            page = OnboardingQuestionPage.Recall
                                        }
                                        OnboardingQuestionPage.RecallSummary -> page = OnboardingQuestionPage.Reflection
                                        OnboardingQuestionPage.Recall, OnboardingQuestionPage.Reflection -> Unit
                                    }
                                },
                                enabled = page == shownPage &&
                                    (shownPage != OnboardingQuestionPage.Audience || selectedAudience != null),
                                style = if (shownPage == OnboardingQuestionPage.RecallSummary) {
                                    DaylinePillStyle.Amber
                                } else {
                                    DaylinePillStyle.Primary
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(OnboardingActionHeight),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DaysLivedPageContent(
    daysLived: Long,
    birthday: LocalDate,
    cardModifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val animated = motionEnabled()
    val counter = remember(daysLived) { Animatable(if (animated) 0f else daysLived.toFloat()) }
    var countFinished by remember(daysLived) { mutableStateOf(false) }
    LaunchedEffect(daysLived, animated) {
        if (animated) {
            counter.animateTo(
                targetValue = daysLived.toFloat(),
                animationSpec = tween(720, delayMillis = 180, easing = FastOutSlowInEasing),
            )
        } else {
            counter.snapTo(daysLived.toFloat())
        }
        countFinished = true
    }
    val locale = Locale.getDefault()
    val birthdayLabel = remember(birthday, locale) {
        birthday.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }
    val formatter = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val fullCount = remember(daysLived, formatter) { formatter.format(daysLived) }
    val countLabel = stringResource(R.string.dayline_days_youve_lived)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val cardShape = RoundedCornerShape(24.dp)
            Column(
                modifier = cardModifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.accentAmber.copy(alpha = 0.14f), Color.Transparent),
                        ),
                    )
                    .border(1.dp, colors.accentAmber.copy(alpha = 0.28f), cardShape)
                    .padding(horizontal = 16.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.accentAmber.copy(alpha = 0.13f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_calendar),
                        contentDescription = null,
                        tint = colors.accentAmber,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.onboarding_days_since, birthdayLabel),
                    style = typography.footnote,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.clearAndSetSemantics { contentDescription = "$fullCount $countLabel" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = formatter.format(counter.value.toLong()),
                        style = typography.displayFavorites.copy(
                            fontSize = 56.sp,
                            lineHeight = 62.sp,
                            letterSpacing = (-1).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.accentAmber,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = countLabel,
                        style = typography.footnote,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            val showPrompt = countFinished || !animated
            val promptProgress by animateFloatAsState(
                targetValue = if (showPrompt) 1f else 0f,
                animationSpec = if (animated) tween(260, easing = FastOutSlowInEasing) else snap(),
                label = "DaysLivedPrompt",
            )
            Box(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .graphicsLayer {
                        alpha = promptProgress
                        translationY = 8.dp.toPx() * (1f - promptProgress)
                    }
                    .then(if (!showPrompt) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                val promptShape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.bgRaised, promptShape)
                        .border(1.dp, colors.strokeHairline, promptShape)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(colors.accentAmber.copy(alpha = 0.14f), CircleShape)
                            .clearAndSetSemantics {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "🤔", fontSize = 19.sp, lineHeight = 24.sp)
                    }
                    Text(
                        text = stringResource(R.string.onboarding_days_reflection),
                        style = typography.headline,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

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
    val animated = motionEnabled()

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
                modifier = Modifier.widthIn(max = 336.dp).fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_recall_heading),
                style = typography.displayTitle2.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(sectionGap))
            AnimatedContent(
                targetState = recallStep,
                transitionSpec = {
                    if (animated) {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        val enter = fadeIn(tween(260, delayMillis = 45)) +
                            slideInVertically(tween(320, easing = FastOutSlowInEasing)) { height ->
                                direction * height / 5
                            }
                        val exit = fadeOut(tween(170)) +
                            slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { height ->
                                -direction * height / 5
                            }
                        (enter togetherWith exit).using(
                            SizeTransform(clip = false) { _, _ -> tween(320, easing = FastOutSlowInEasing) },
                        )
                    } else {
                        (EnterTransition.None togetherWith ExitTransition.None).using(null)
                    }
                },
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                label = "RecallQuestion",
            ) { step ->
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
                val shouldType = remember(step) { transition.currentState == EnterExitState.PreEnter }
                val typing = remember(step, fullQuestion) { Animatable(if (animated && shouldType) 0f else 1f) }
                LaunchedEffect(typing, animated) {
                    if (animated && shouldType) {
                        typing.animateTo(1f, tween(560, delayMillis = 85, easing = LinearEasing))
                    } else {
                        typing.snapTo(1f)
                    }
                }
                val characterCount = fullQuestion.codePointCount(0, fullQuestion.length)
                val visibleLength = fullQuestion.offsetByCodePoints(0, (typing.value * characterCount).toInt())
                val displayQuestion = if (visibleLength == fullQuestion.length) {
                    highlightedQuestion
                } else {
                    // Keep the full question laid out so the answer row stays still while the text types in.
                    buildAnnotatedString {
                        append(highlightedQuestion)
                        addStyle(SpanStyle(color = Color.Transparent), visibleLength, fullQuestion.length)
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier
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
                        text = displayQuestion,
                        style = typography.displayTitle2.copy(fontSize = 26.sp, lineHeight = 32.sp),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clearAndSetSemantics { contentDescription = fullQuestion },
                    )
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
                RecallOption.entries.forEach { option ->
                    RecallOptionChip(
                        option = option,
                        selected = option.ordinal == answers[recallStep.ordinal],
                        enabled = answersEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onSelectRecall(option) },
                    )
                }
            }
            Spacer(Modifier.weight(0.75f))
        }
    }
}

@Composable
private fun RecallPhotoTimeline(
    answers: IntArray,
    activeStep: RecallDepthStep?,
    modifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val animated = motionEnabled()
    val showingSummary = activeStep == null
    val steps = RecallDepthStep.entries
    val visibleCount = activeStep?.let { it.ordinal + 1 } ?: steps.size

    BoxWithConstraints(modifier.padding(top = 12.dp)) {
        val spacing = 12.dp
        val photoWidth = ((maxWidth - spacing * (steps.size - 1)) / steps.size).coerceAtLeast(0.dp)
        steps.forEach { step ->
            val answer = RecallOption.entries.getOrNull(answers[step.ordinal])
            val active = step == activeStep
            val position = step.ordinal - (visibleCount - 1) / 2f
            val horizontalOffset by animateDpAsState(
                targetValue = (photoWidth + spacing) * position,
                animationSpec = if (animated) tween(320, easing = FastOutSlowInEasing) else snap(),
                label = "RecallPhotoPosition",
            )
            AnimatedVisibility(
                visible = step.ordinal < visibleCount,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(horizontalOffset.roundToPx(), 0) }
                    .width(photoWidth),
                enter = if (animated) {
                    fadeIn(tween(280, delayMillis = 40)) +
                        scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.9f)
                } else {
                    EnterTransition.None
                },
                exit = if (animated) fadeOut(tween(150)) else ExitTransition.None,
            ) {
                val printRotation = if (showingSummary) (step.ordinal - 1) * 5f else 0f
                Column(
                    modifier = Modifier.padding(
                        top = if (showingSummary && step != RecallDepthStep.LastMonth) 12.dp else 0.dp,
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RecallTimelinePhoto(
                        imageRes = step.photoRes,
                        answer = answer,
                        active = active,
                        modifier = Modifier.fillMaxWidth().graphicsLayer { rotationZ = printRotation },
                    )
                    Spacer(Modifier.height(if (showingSummary) 12.dp else 8.dp))
                    Text(
                        text = stringResource(step.titleRes),
                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = if (active) colors.accentAmber else colors.textPrimary,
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

private val TornRecallPhotoShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    moveTo(0f, height * 0.08f)
    lineTo(width * 0.08f, 0f)
    lineTo(width * 0.92f, 0f)
    lineTo(width, height * 0.08f)
    lineTo(width, height * 0.66f)
    lineTo(width * 0.88f, height * 0.73f)
    lineTo(width * 0.91f, height * 0.80f)
    lineTo(width * 0.76f, height * 0.84f)
    lineTo(width * 0.79f, height * 0.92f)
    lineTo(width * 0.66f, height)
    lineTo(width * 0.08f, height)
    lineTo(0f, height * 0.92f)
    close()
}

@Composable
private fun RecallTimelinePhoto(
    @DrawableRes imageRes: Int,
    answer: RecallOption?,
    active: Boolean,
    modifier: Modifier,
) {
    val colors = DayFramesTheme.colors
    val animated = motionEnabled()
    val cornerFraction = 0.16f
    val torn = answer == RecallOption.NoIdea
    val shape = if (torn) TornRecallPhotoShape else RoundedCornerShape(percent = 16)
    val focus by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = if (animated) tween(320, easing = FastOutSlowInEasing) else snap(),
        label = "RecallPhotoFocus",
    )
    val glow by animateFloatAsState(
        targetValue = if (answer == RecallOption.Clearly) 1f else 0f,
        animationSpec = if (animated) tween(200) else snap(),
        label = "RecallPhotoGlow",
    )
    val softBlurRadius = 3.5.dp
    val blurRadius by animateDpAsState(
        targetValue = if (answer == RecallOption.Roughly) softBlurRadius else 0.dp,
        animationSpec = if (animated) tween(200) else snap(),
        label = "RecallPhotoBlur",
    )
    val saturation by animateFloatAsState(
        targetValue = if (torn) 0f else 1f,
        animationSpec = if (animated) tween(200) else snap(),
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
                if (animated) {
                    translationY = -8.dp.toPx() * focus
                    scaleX = 1f + 0.05f * focus
                    scaleY = scaleX
                }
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
        Image(
            painter = painterResource(imageRes),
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
                    modifier = Modifier.widthIn(max = 336.dp).fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(20.dp))
            Spacer(
                Modifier.size(width = 28.dp, height = 3.dp)
                    .background(colors.accentAmber, CircleShape),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(title),
                style = typography.displayTitle2.copy(fontSize = 32.sp, lineHeight = 38.sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 380.dp).padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(body),
                style = typography.headline.copy(fontSize = 16.sp, lineHeight = 24.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 340.dp).padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun MemoryMilestoneScreen(
    today: LocalDate,
    birthday: LocalDate,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val haptic = LocalHapticFeedback.current
    val animated = motionEnabled()
    val backInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                MemoryMilestonePage(today, birthday)
            }
            DaylinePillButton(
                label = stringResource(R.string.onboarding_start_collecting),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStart()
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(44.dp)
                .pressScale(backInteraction, enabled = animated)
                .clip(CircleShape)
                .background(colors.bgScrim)
                .clickable(
                    interactionSource = backInteraction,
                    indication = ripple(bounded = true),
                    role = Role.Button,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBack()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_chevron_left),
                contentDescription = stringResource(R.string.onboarding_back),
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MemoryMilestonePage(today: LocalDate, birthday: LocalDate) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val configuration = LocalConfiguration.current
    val animated = motionEnabled()
    var entered by remember { mutableStateOf(!animated) }
    LaunchedEffect(Unit) { entered = true }

    val heroScale by animateFloatAsState(
        targetValue = if (entered) 1f else 1.06f,
        animationSpec = if (animated) tween(850, easing = FastOutSlowInEasing) else snap(),
        label = "MemoryCollageSettle",
    )
    val messageProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (animated) tween(460, delayMillis = 90, easing = FastOutSlowInEasing) else snap(),
        label = "MemoryMessageEntrance",
    )
    val daysUntilBirthday = ChronoUnit.DAYS.between(today, birthday.plusYears(80)).toInt()
    val locale = configuration.locales[0]

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroHeight = (configuration.screenHeightDp.dp * 0.8f).coerceAtMost(maxHeight)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .clipToBounds(),
        ) {
            Image(
                painter = painterResource(R.drawable.onboarding_memory_moments),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize().graphicsLayer {
                    scaleX = heroScale
                    scaleY = heroScale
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
                    .graphicsLayer {
                        alpha = messageProgress
                        translationY = 14.dp.toPx() * (1f - messageProgress)
                    }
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
                )

                if (daysUntilBirthday > 0) {
                    val formatter = remember(locale) { NumberFormat.getIntegerInstance(locale) }
                    val dayCount = remember(daysUntilBirthday, formatter) { formatter.format(daysUntilBirthday) }
                    val count by animateFloatAsState(
                        targetValue = if (entered) {
                            daysUntilBirthday.toFloat()
                        } else {
                            daysUntilBirthday.coerceAtMost(1_000).toFloat()
                        },
                        animationSpec = if (animated) {
                            tween(680, delayMillis = 190, easing = FastOutSlowInEasing)
                        } else {
                            snap()
                        },
                        label = "MemoryMilestoneCount",
                    )
                    val numberStyle = typography.displayFavorites.copy(
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = "tnum",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            // Measure the final count so the label stays in place as the digits change.
                            Text(
                                text = dayCount,
                                style = numberStyle,
                                color = Color.Transparent,
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                            Text(
                                text = formatter.format(count.toInt()),
                                style = numberStyle,
                                color = colors.accentAmber,
                                modifier = Modifier.clearAndSetSemantics { contentDescription = dayCount },
                            )
                        }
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
    val animated = motionEnabled()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentAmberSoft else colors.bgRaised,
        animationSpec = if (animated) tween(160) else snap(),
        label = "RecallChipBackground",
    )
    val outline by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else colors.strokeHairline,
        animationSpec = if (animated) tween(160) else snap(),
        label = "RecallChipOutline",
    )
    Column(
        modifier = modifier
            .heightIn(min = 74.dp)
            .pressScale(interaction, pressedScale = 0.97f, enabled = animated && enabled)
            .clip(shape)
            .background(background)
            .border(1.dp, outline, shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = ripple(bounded = true),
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
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = stringResource(option.labelRes),
            style = DayFramesTheme.typography.footnote.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.accentAmber else colors.textPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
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
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    boundsTransform: BoundsTransform,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val animated = motionEnabled()

    with(sharedTransitionScope) {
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
                        .morphBounds("heroVisual", animated, sharedTransitionScope, animatedVisibilityScope, boundsTransform)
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
                    modifier = Modifier.morphBounds("questionTitle", animated, sharedTransitionScope, animatedVisibilityScope, boundsTransform),
                )

                Spacer(Modifier.height(28.dp))

                Box(
                    modifier = Modifier
                        .morphBounds("primaryCard", animated, sharedTransitionScope, animatedVisibilityScope, boundsTransform)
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
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AudiencePageContent(
    selected: PhotoAudienceOption?,
    onSelect: (PhotoAudienceOption) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    boundsTransform: BoundsTransform,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val animated = motionEnabled()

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
                // 2x2 rounded photo collage morphs into the calendar badge on next step
                Column(
                    modifier = Modifier.morphBounds("heroVisual", animated, sharedTransitionScope, animatedVisibilityScope, boundsTransform),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollagePhotoTile(R.drawable.prompt_chai)
                        CollagePhotoTile(R.drawable.sunday_gig)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollagePhotoTile(R.drawable.prompt_flowers)
                        CollagePhotoTile(R.drawable.park_walk)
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
                        .morphBounds("questionTitle", animated, sharedTransitionScope, animatedVisibilityScope, boundsTransform),
                )
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .morphBounds("primaryCard", animated, sharedTransitionScope, animatedVisibilityScope, boundsTransform),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PhotoAudienceOption.entries.forEach { option ->
                    AudienceOptionCard(
                        option = option,
                        selected = option == selected,
                        onClick = { onSelect(option) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.morphBounds(
    key: String,
    animated: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    boundsTransform: BoundsTransform,
): Modifier {
    if (!animated) return this
    return with(sharedTransitionScope) {
        this@morphBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = boundsTransform,
        )
    }
}

@Composable
private fun CollagePhotoTile(@DrawableRes imageRes: Int) {
    Image(
        painter = painterResource(imageRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(16.dp)),
    )
}

@Composable
private fun AudienceOptionCard(
    option: PhotoAudienceOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val animated = motionEnabled()
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF2B2112) else Color(0xFF141416),
        animationSpec = if (animated) tween(200) else snap(),
        label = "AudienceCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else Color(0xFF232327),
        animationSpec = if (animated) tween(200) else snap(),
        label = "AudienceCardBorder",
    )
    val badgeColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF423117) else Color(0xFF222226),
        animationSpec = if (animated) tween(200) else snap(),
        label = "AudienceBadgeBg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.accentAmber else colors.textSecondary,
        animationSpec = if (animated) tween(200) else snap(),
        label = "AudienceIconTint",
    )

    val checkProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (animated) tween(180, easing = FastOutSlowInEasing) else snap(),
        label = "AudienceCheck",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f, enabled = animated)
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(bounded = true),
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
        Icon(
            painter = painterResource(R.drawable.ic_dl_check),
            contentDescription = null,
            tint = colors.accentAmber,
            modifier = Modifier.size(18.dp).graphicsLayer {
                alpha = checkProgress
                scaleX = 0.82f + 0.18f * checkProgress
                scaleY = scaleX
            },
        )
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
    val colors = DayFramesTheme.colors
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
            val textColor by animateColorAsState(
                targetValue = if (isCentered) Color.White else Color(0xFFCECED2),
                animationSpec = if (animate) tween(140) else snap(),
                label = "WheelItemColor",
            )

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
                        fontWeight = if (isCentered) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
