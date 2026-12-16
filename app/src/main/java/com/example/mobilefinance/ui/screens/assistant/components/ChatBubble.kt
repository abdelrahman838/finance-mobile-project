package com.example.mobilefinance.ui.screens.assistant.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobilefinance.agent.model.ChatMessage
import com.example.mobilefinance.ui.theme.ErrorRed
import com.example.mobilefinance.ui.theme.ExpenseRedSoft
import com.example.mobilefinance.ui.theme.Green700
import com.example.mobilefinance.ui.theme.Ink
import com.example.mobilefinance.ui.theme.InkMuted
import com.example.mobilefinance.ui.theme.Surface

@Composable
fun ChatBubble(message: ChatMessage, modifier: Modifier = Modifier) {
    when (message.role) {
        ChatMessage.Role.USER -> Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = message.text,
                color = Surface,
                fontSize = 15.sp,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                    .background(Green700)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        ChatMessage.Role.ASSISTANT -> Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Text(
                text = message.text,
                color = Ink,
                fontSize = 15.sp,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                    .background(Surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        ChatMessage.Role.ACTION -> Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = InkMuted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.size(6.dp))
            Text(message.text, color = InkMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        ChatMessage.Role.ERROR -> Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ExpenseRedSoft)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(message.text, color = ErrorRed, fontSize = 14.sp)
        }
    }
}

@Composable
fun ThinkingIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "thinking")
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(500, delayMillis = index * 150), RepeatMode.Reverse),
                label = "dot$index"
            )
            Box(
                Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(InkMuted)
            )
        }
    }
}
