package com.example.mobilefinance.ui.screens.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobilefinance.agent.model.ChatMessage
import com.example.mobilefinance.agent.model.PendingAction
import com.example.mobilefinance.ui.screens.assistant.components.ChatBubble
import com.example.mobilefinance.ui.screens.assistant.components.ConfirmActionCard
import com.example.mobilefinance.ui.screens.assistant.components.ThinkingIndicator
import com.example.mobilefinance.ui.theme.Background
import com.example.mobilefinance.ui.theme.Green100
import com.example.mobilefinance.ui.theme.Green700
import com.example.mobilefinance.ui.theme.Ink
import com.example.mobilefinance.ui.theme.InkHint
import com.example.mobilefinance.ui.theme.InkMuted
import com.example.mobilefinance.ui.theme.MobileFinanceTheme
import com.example.mobilefinance.ui.theme.Outline
import com.example.mobilefinance.ui.theme.Surface
import kotlinx.serialization.json.JsonObject

private val SUGGESTIONS = listOf(
    "I spent 50 on Uber yesterday",
    "Got my salary of 8000 today",
    "Create a goal: new laptop, 25000 by June",
    "How much did I spend on food this month?"
)

@Composable
fun AssistantRoute(viewModel: AssistantViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AssistantScreen(
        state = state,
        onBack = onNavigateBack,
        onInputChange = viewModel::onInputChange,
        onSend = { viewModel.send() },
        onSuggestion = viewModel::send,
        onConfirm = viewModel::confirm,
        onCancel = viewModel::cancel,
        onRetry = viewModel::retry,
        onNewChat = viewModel::newChat
    )
}

@Composable
fun AssistantScreen(
    state: AssistantUiState,
    onBack: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onSuggestion: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onNewChat: () -> Unit
) {
    val listState = rememberLazyListState()
    val itemCount = state.messages.size +
        (if (state.pendingAction != null) 1 else 0) +
        (if (state.isThinking) 1 else 0) +
        (if (state.canRetry) 1 else 0)

    LaunchedEffect(itemCount) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        AssistantTopBar(onBack = onBack, onNewChat = onNewChat, canReset = state.messages.isNotEmpty() && !state.isThinking)

        Box(Modifier.weight(1f)) {
            if (state.messages.isEmpty() && !state.isThinking) {
                EmptyState(onSuggestion = onSuggestion)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.messages, key = { it.id }) { ChatBubble(it) }
                    state.pendingAction?.let { action ->
                        item(key = "pending") {
                            ConfirmActionCard(
                                action = action,
                                enabled = !state.isThinking,
                                onConfirm = onConfirm,
                                onCancel = onCancel
                            )
                        }
                    }
                    if (state.isThinking) item(key = "thinking") { ThinkingIndicator() }
                    if (state.canRetry) {
                        item(key = "retry") {
                            TextButton(onClick = onRetry) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Green700)
                                Spacer(Modifier.size(6.dp))
                                Text("Try again", color = Green700)
                            }
                        }
                    }
                }
            }
        }

        InputBar(
            value = state.input,
            enabled = !state.isThinking && state.pendingAction == null,
            canSend = state.canSend,
            hint = if (state.pendingAction != null) "Confirm or cancel the change above" else "Ask or tell me what to record…",
            onValueChange = onInputChange,
            onSend = onSend
        )
    }
}

@Composable
private fun AssistantTopBar(onBack: () -> Unit, onNewChat: () -> Unit, canReset: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
        }
        Column(Modifier.weight(1f)) {
            Text("Assistant", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Powered by Gemini · confirms before changing data", color = InkMuted, fontSize = 12.sp)
        }
        IconButton(onClick = onNewChat, enabled = canReset) {
            Icon(
                Icons.Outlined.AddComment,
                contentDescription = "New chat",
                tint = if (canReset) Ink else InkHint
            )
        }
    }
}

@Composable
private fun EmptyState(onSuggestion: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Green100),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = Green700, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Tell me what you spent, earned or want to save.",
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "I'll show every change for you to confirm first.",
            color = InkMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        SUGGESTIONS.forEach { suggestion ->
            Text(
                text = suggestion,
                color = Ink,
                fontSize = 14.sp,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Surface)
                    .border(1.dp, Outline, RoundedCornerShape(12.dp))
                    .clickable { onSuggestion(suggestion) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    enabled: Boolean,
    canSend: Boolean,
    hint: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = { Text(hint, color = InkHint, fontSize = 14.sp) },
            maxLines = 4,
            shape = RoundedCornerShape(22.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Green700,
                unfocusedBorderColor = Outline
            ),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.size(8.dp))
        IconButton(
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (canSend) Green700 else Outline)
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Surface)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AssistantScreenPreview() {
    MobileFinanceTheme {
        AssistantScreen(
            state = AssistantUiState(
                messages = listOf(
                    ChatMessage(0, ChatMessage.Role.USER, "I spent 50 on Uber yesterday"),
                    ChatMessage(1, ChatMessage.Role.ACTION, "Confirmed: Add expense \"Uber\": 50.00 · transport · 2026-12-07 09:00"),
                    ChatMessage(2, ChatMessage.Role.ASSISTANT, "Done, I added the Uber expense of 50 for yesterday.")
                ),
                pendingAction = PendingAction(
                    "add_transaction",
                    "Add expense \"Lunch\": 120.00 · food · 2026-12-08 13:00",
                    JsonObject(emptyMap()),
                    null
                )
            ),
            onBack = {}, onInputChange = {}, onSend = {}, onSuggestion = {},
            onConfirm = {}, onCancel = {}, onRetry = {}, onNewChat = {}
        )
    }
}
