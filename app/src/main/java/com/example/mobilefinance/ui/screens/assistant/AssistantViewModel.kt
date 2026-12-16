package com.example.mobilefinance.ui.screens.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mobilefinance.agent.AgentLoop
import com.example.mobilefinance.agent.AgentPrompt
import com.example.mobilefinance.agent.AgentStep
import com.example.mobilefinance.agent.model.ChatMessage
import com.example.mobilefinance.agent.model.PendingAction
import com.example.mobilefinance.agent.tools.ToolRegistry
import com.example.mobilefinance.agent.tools.goalTools
import com.example.mobilefinance.agent.tools.transactionTools
import com.example.mobilefinance.data.remote.SupabaseGoalRepository
import com.example.mobilefinance.data.remote.SupabaseTransactionRepository
import com.example.mobilefinance.data.remote.ai.GeminiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isThinking: Boolean = false,
    val pendingAction: PendingAction? = null,
    val canRetry: Boolean = false
) {
    val canSend: Boolean
        get() = input.isNotBlank() && !isThinking && pendingAction == null
}

class AssistantViewModel(private val agent: AgentLoop) : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private var nextId = 0L

    fun onInputChange(value: String) = _uiState.update { it.copy(input = value) }

    fun send(text: String = _uiState.value.input) {
        val message = text.trim()
        val state = _uiState.value
        if (message.isEmpty() || state.isThinking || state.pendingAction != null) return
        _uiState.update { it.copy(input = "", canRetry = false) }
        addMessage(ChatMessage.Role.USER, message)
        launchAgent { agent.send(message) }
    }

    fun confirm() = resolve(confirmed = true)

    fun cancel() = resolve(confirmed = false)

    fun retry() {
        if (_uiState.value.isThinking || !agent.canRetry) return
        _uiState.update { it.copy(canRetry = false) }
        launchAgent { agent.retry() }
    }

    fun newChat() {
        if (_uiState.value.isThinking) return
        agent.reset()
        _uiState.value = AssistantUiState()
    }

    private fun resolve(confirmed: Boolean) {
        val action = _uiState.value.pendingAction ?: return
        if (_uiState.value.isThinking) return
        _uiState.update { it.copy(pendingAction = null) }
        addMessage(
            ChatMessage.Role.ACTION,
            (if (confirmed) "Confirmed: " else "Cancelled: ") + action.summary
        )
        launchAgent { agent.resolve(confirmed) }
    }

    private fun launchAgent(block: suspend () -> AgentStep) {
        _uiState.update { it.copy(isThinking = true) }
        viewModelScope.launch {
            val step = try {
                block()
            } catch (e: Exception) {
                AgentStep.Failed("Something went wrong: ${e.message ?: e::class.simpleName}")
            }
            when (step) {
                is AgentStep.Reply -> addMessage(ChatMessage.Role.ASSISTANT, step.text)
                is AgentStep.NeedsConfirmation -> _uiState.update { it.copy(pendingAction = step.action) }
                is AgentStep.Failed -> addMessage(ChatMessage.Role.ERROR, step.message)
            }
            _uiState.update { it.copy(isThinking = false, canRetry = agent.canRetry) }
        }
    }

    private fun addMessage(role: ChatMessage.Role, text: String) {
        _uiState.update { it.copy(messages = it.messages + ChatMessage(nextId++, role, text)) }
    }

    companion object {
        fun provideFactory(
            transactionRepository: SupabaseTransactionRepository,
            goalRepository: SupabaseGoalRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val agent = AgentLoop(
                    llm = GeminiClient(),
                    tools = ToolRegistry(transactionTools(transactionRepository) + goalTools(goalRepository)),
                    systemPrompt = { AgentPrompt.build() }
                )
                return AssistantViewModel(agent) as T
            }
        }
    }
}
