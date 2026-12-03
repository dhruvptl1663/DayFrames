package com.example.dayframes.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.home.MotionSpecs
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.theme.DayFramesTheme

@Composable
internal fun JournalCta(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    darkOutlined: Boolean = false,
    @androidx.annotation.DrawableRes leadingIcon: Int? = null,
) {
    val ink = Color(0xFF111111)
    val paper = Color(0xFFFAF7F3)
    val shadow = if (darkOutlined && enabled) MaterialTheme.colorScheme.primary else ink
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animated = motionEnabled()
    val pressProgress by animateFloatAsState(
        targetValue = if (enabled && pressed) 1f else 0f,
        animationSpec = if (animated) MotionSpecs.TactileSpring else snap(),
        label = "CtaPress",
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = modifier.padding(end = 3.dp, bottom = 4.dp)
            .heightIn(min = DayFramesTheme.minButtonHeight)
            .graphicsLayer {
                translationX = 2.5.dp.toPx() * pressProgress
                translationY = 3.2.dp.toPx() * pressProgress
            }
            .drawBehind {
                val remain = (1f - pressProgress).coerceIn(0f, 1f)
                drawRoundRect(
                    color = shadow,
                    topLeft = Offset(3.dp.toPx() * remain, 4.dp.toPx() * remain),
                    size = size,
                    cornerRadius = CornerRadius(size.height / 2),
                )
            },
        shape = DayFramesTheme.pillShape,
        border = BorderStroke(2.dp, if (darkOutlined) paper else ink),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (darkOutlined) colorResource(R.color.home_background) else paper,
            contentColor = if (darkOutlined) paper else ink,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(painterResource(leadingIcon), null, Modifier.size(29.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(label, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    }
}
