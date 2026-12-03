package com.example.dayframes.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import com.example.dayframes.ui.theme.topRedGradient
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarMonthPicker(selected: YearMonth, onDismiss: () -> Unit, onPick: (YearMonth) -> Unit) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(selected.year.toString()))
    }
    val year = input.text.toIntOrNull()?.takeIf { it in 1..9999 }
    val colors = DayFramesTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = colors.homeSheet,
        contentColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.58f),
        dragHandle = { HomeSheetHandle() },
    ) {
        val focus = LocalFocusManager.current
        Column(
            Modifier
                .fillMaxWidth()
                .topRedGradient(alpha = 0.14f, radius = 200.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.calendar_jump),
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MonthArrow(R.string.previous_year, forward = false, enabled = year != null && year > 1) {
                    input = TextFieldValue((requireNotNull(year) - 1).toString())
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { next ->
                        if (next.text.length <= 4 && next.text.all { it.isDigit() }) input = next
                    },
                    singleLine = true,
                    label = {
                        Text(
                            stringResource(R.string.calendar_year),
                            color = colors.homeSecondary,
                            fontFamily = InterFont,
                        )
                    },
                    modifier = Modifier.weight(1f).onFocusChanged {
                        if (it.isFocused) input = input.copy(selection = TextRange(0, input.text.length))
                    },
                    textStyle = LocalTextStyle.current.copy(
                        color = Color.White,
                        fontFamily = InterFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = colors.homeCardBorder,
                        focusedContainerColor = colors.homeCard,
                        unfocusedContainerColor = colors.homeCard,
                        cursorColor = Color.White,
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
                MonthArrow(R.string.next_year, forward = true, enabled = year != null && year < 9999) {
                    input = TextFieldValue((requireNotNull(year) + 1).toString())
                }
            }
            Month.values().asList().chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { month ->
                        val active = year == selected.year && month == selected.month
                        val shape = RoundedCornerShape(14.dp)
                        val chipInteraction = remember { MutableInteractionSource() }
                        val chipBg by animateMotionColor(
                            if (active) Color.White else colors.homeCard,
                            label = "MonthChipBg",
                        )
                        val chipBorder by animateMotionColor(
                            if (active) Color.White else colors.homeCardBorder,
                            label = "MonthChipBorder",
                        )
                        val chipText by animateMotionColor(
                            when {
                                year == null -> colors.homeSecondary.copy(alpha = 0.4f)
                                active -> Color.Black
                                else -> Color.White
                            },
                            label = "MonthChipText",
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .pressScale(chipInteraction, pressedScale = 0.93f, enabled = year != null)
                                .clip(shape)
                                .background(chipBg)
                                .border(BorderStroke(0.75.dp, chipBorder), shape)
                                .selectable(
                                    selected = active,
                                    interactionSource = chipInteraction,
                                    indication = ripple(color = if (active) Color.Black else Color.White),
                                    enabled = year != null,
                                    role = Role.Button,
                                ) {
                                    year?.let { onPick(YearMonth.of(it, month)) }
                                }
                                .heightIn(min = 48.dp)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = month.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                                fontFamily = InterFont,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 14.sp,
                                color = chipText,
                            )
                        }
                    }
                }
            }
        }
    }
}
