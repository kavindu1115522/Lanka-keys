package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

enum class AiWritingAction(val label: String) {
    TO_SINHALA("To Sinhala"),
    POLISH_ENGLISH("Polish EN"),
    POLITE_REPLY("Polite Reply"),
    CUSTOM("Ask Gemini")
}

sealed interface GeminiUiState {
    data object Idle : GeminiUiState
    data object Loading : GeminiUiState
    data class Streaming(val text: String) : GeminiUiState
    data class Success(val text: String) : GeminiUiState
    data class Error(val message: String) : GeminiUiState
}

class GeminiAssistantViewModel : ViewModel() {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are a concise bilingual Sinhala and English writing assistant inside a mobile keyboard companion app. " +
                        "Respond directly with the ready-to-send text or translation without unnecessary preamble, markdown wrappers, or filler."
                )
            }
        )
    }

    private val _uiState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
    val uiState: StateFlow<GeminiUiState> = _uiState.asStateFlow()

    fun runWritingAction(action: AiWritingAction, inputText: String) {
        val trimmed = inputText.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = GeminiUiState.Error("Enter some text or Singlish/English phrase first.")
            return
        }

        val prompt = when (action) {
            AiWritingAction.TO_SINHALA ->
                "Translate or convert the following Singlish/English text into natural, polite, grammatically accurate Sinhala Unicode script. Output only the Sinhala text:\n\n$trimmed"
            AiWritingAction.POLISH_ENGLISH ->
                "Fix grammar, spelling, and clarity for the following message in natural English. Output only the improved message:\n\n$trimmed"
            AiWritingAction.POLITE_REPLY ->
                "Write a warm, polite, concise reply to the following message (keep the same language—Sinhala or English—as the input). Output only the reply:\n\n$trimmed"
            AiWritingAction.CUSTOM ->
                trimmed
        }

        generateStreaming(prompt)
    }

    fun reset() {
        _uiState.value = GeminiUiState.Idle
    }

    private fun generateStreaming(prompt: String) {
        viewModelScope.launch {
            _uiState.value = GeminiUiState.Loading
            val accumulated = StringBuilder()
            try {
                withTimeout(TIMEOUT_MS) {
                    model.generateContentStream(prompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        accumulated.append(chunkText)
                        if (accumulated.isNotBlank()) {
                            _uiState.value = GeminiUiState.Streaming(accumulated.toString())
                        }
                    }
                }
                val finalResult = accumulated.toString().trim()
                if (finalResult.isNotEmpty()) {
                    _uiState.value = GeminiUiState.Success(finalResult)
                } else {
                    _uiState.value = GeminiUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini streaming timed out", e)
                _uiState.value = GeminiUiState.Error(
                    "Request timed out after 60 seconds. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _uiState.value = GeminiUiState.Error(
                    e.localizedMessage ?: "Gemini generation failed."
                )
            }
        }
    }

    private companion object {
        const val TAG = "GeminiAssistantVM"
        const val MODEL_NAME = "gemini-3.8-flash"
        const val TIMEOUT_MS = 60_000L
    }
}
