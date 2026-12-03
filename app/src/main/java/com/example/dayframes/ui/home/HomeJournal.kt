package com.example.dayframes.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont

@Composable
internal fun EmptyHomeJournal(
    state: JournalState,
    modifier: Modifier,
    onCamera: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
        }
        return
    }

    val shape = RoundedCornerShape(26.dp)
    val cardInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 2.dp, bottom = 24.dp),
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.90f)
                .enterSoftly(index = 0)
                .pressScale(cardInteraction, pressedScale = 0.98f, enabled = !state.saving)
                .clip(shape)
                .background(colors.homeCard)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = ripple(color = Color.White),
                    enabled = !state.saving,
                    role = Role.Button,
                    onClick = onCamera,
                ),
        ) {
            Image(
                painter = painterResource(R.drawable.prompt_chai),
                contentDescription = stringResource(R.string.chai_caption),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .enterSoftly(index = 1)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(R.string.day_one_title),
                color = Color.White,
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
            Text(
                text = stringResource(R.string.timeline_empty),
                color = colors.homeSecondary,
                fontFamily = InterFont,
                fontSize = 12.sp,
            )
        }
    }
}
