package com.example.mobilefinance.ui.screens.assistant.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobilefinance.agent.model.PendingAction
import com.example.mobilefinance.ui.theme.ErrorRed
import com.example.mobilefinance.ui.theme.Green700
import com.example.mobilefinance.ui.theme.Ink
import com.example.mobilefinance.ui.theme.InkMuted
import com.example.mobilefinance.ui.theme.Outline
import com.example.mobilefinance.ui.theme.Surface

private val DESTRUCTIVE_TOOLS = setOf("delete_transaction", "delete_goal")

@Composable
fun ConfirmActionCard(
    action: PendingAction,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val destructive = action.toolName in DESTRUCTIVE_TOOLS
    val accent = if (destructive) ErrorRed else Green700

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .border(1.dp, if (destructive) ErrorRed.copy(alpha = 0.4f) else Outline, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (destructive) Icons.Outlined.WarningAmber else Icons.Outlined.EditNote,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = "Confirm this change",
                color = InkMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = action.summary, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCancel,
                enabled = enabled,
                modifier = Modifier.weight(1f)
            ) { Text("Cancel") }
            Button(
                onClick = onConfirm,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.weight(1f)
            ) { Text(if (destructive) "Delete" else "Confirm") }
        }
    }
}
