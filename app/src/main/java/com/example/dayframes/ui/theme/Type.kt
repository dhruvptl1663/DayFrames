package com.example.dayframes.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.dayframes.R

internal val Nunito = FontFamily(
    Font(R.font.nunito_extrabold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

internal val InterFont = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold),
)

private val PatrickHand = FontFamily(Font(R.font.patrick_hand_regular))

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    height: Int,
    tracking: Double = 0.0,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = height.sp,
    letterSpacing = tracking.sp,
)

@Immutable
object DaylineTextStyles {
    val brandWordmarkLarge = style(Nunito, FontWeight.SemiBold, 48, 54, -0.96)
    val brandWordmark = style(Nunito, FontWeight.SemiBold, 22, 26, -0.44)
    val displayFavorites = style(InterFont, FontWeight.Bold, 96, 96, -3.84)
    val displayLargeTitle = style(InterFont, FontWeight.SemiBold, 34, 40, -0.68)
    val displayTitle1 = style(InterFont, FontWeight.SemiBold, 28, 34, -0.42)
    val displayTitle2 = style(InterFont, FontWeight.SemiBold, 22, 28, -0.22)
    val headline = style(InterFont, FontWeight.SemiBold, 17, 22, -0.085)
    val body = style(InterFont, FontWeight.Normal, 17, 22, 0.0)
    val callout = style(InterFont, FontWeight.Normal, 15, 20, -0.045)
    val calloutMedium = style(InterFont, FontWeight.Medium, 15, 20, -0.045)
    val footnote = style(InterFont, FontWeight.Normal, 13, 18, 0.0)
    val sectionLabel = style(InterFont, FontWeight.Medium, 13, 18, 0.0)
    val timestamp = style(InterFont, FontWeight.Normal, 12, 16, 0.0)
    val badge = style(InterFont, FontWeight.SemiBold, 11, 13, 0.0)
    val caps = style(InterFont, FontWeight.SemiBold, 12, 16, 0.96)
}

internal val JournalTypography = Typography(
    displayLarge = DaylineTextStyles.brandWordmarkLarge,
    displayMedium = DaylineTextStyles.displayLargeTitle,
    displaySmall = DaylineTextStyles.displayTitle1,
    headlineLarge = DaylineTextStyles.displayLargeTitle,
    headlineMedium = DaylineTextStyles.displayTitle1,
    headlineSmall = DaylineTextStyles.displayTitle2,
    titleLarge = DaylineTextStyles.headline,
    titleMedium = DaylineTextStyles.calloutMedium,
    titleSmall = DaylineTextStyles.sectionLabel,
    bodyLarge = DaylineTextStyles.body,
    bodyMedium = DaylineTextStyles.callout,
    bodySmall = DaylineTextStyles.footnote,
    labelLarge = DaylineTextStyles.headline,
    labelMedium = DaylineTextStyles.sectionLabel,
    labelSmall = DaylineTextStyles.timestamp,
)

internal val MemoryCaption = style(PatrickHand, FontWeight.Normal, 23, 29)
