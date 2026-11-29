package com.example.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SnippetUiState {
    data object Loading : SnippetUiState
    data class Success(val snippets: List<SavedSnippet>) : SnippetUiState
    data class Error(val message: String) : SnippetUiState
}

class SnippetViewModel(
    private val repository: SnippetRepository,
    private val currentUserId: String
) : ViewModel() {

    val uiState: StateFlow<SnippetUiState> = repository.observeSnippets(currentUserId)
        .map<List<SavedSnippet>, SnippetUiState> { SnippetUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing snippets", rootError)
            handleFirestoreError(
                rootError,
                OperationType.LIST,
                "users/$currentUserId/snippets"
            )
            emit(SnippetUiState.Error(rootError.localizedMessage ?: "Failed to load saved snippets."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SnippetUiState.Loading
        )

    private val _mutationError = MutableStateFlow<String?>(null)
    val mutationError: StateFlow<String?> = _mutationError.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun saveSnippet(
        title: String,
        content: String,
        category: SnippetCategory = SnippetCategory.GENERAL,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _mutationError.value = null
            val result = repository.addSnippet(
                userId = currentUserId,
                title = title,
                content = content,
                category = category
            )
            _isSaving.value = false
            result.onSuccess {
                onSaved()
            }.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "Could not save snippet."
            }
        }
    }

    fun togglePinned(snippet: SavedSnippet) {
        viewModelScope.launch {
            _mutationError.value = null
            val result = repository.updateSnippet(
                userId = currentUserId,
                snippetId = snippet.id,
                title = snippet.title,
                content = snippet.content,
                category = SnippetCategory.fromRaw(snippet.category),
                pinned = !snippet.pinned
            )
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "Could not update snippet."
            }
        }
    }

    fun deleteSnippet(snippetId: String) {
        viewModelScope.launch {
            _mutationError.value = null
            val result = repository.deleteSnippet(currentUserId, snippetId)
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "Could not delete snippet."
            }
        }
    }

    fun clearMutationError() {
        _mutationError.value = null
    }

    private companion object {
        const val TAG = "SnippetVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
