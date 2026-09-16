package ru.targo.wms.feature.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.repository.DocumentRepository
import javax.inject.Inject

@HiltViewModel
class DocumentsViewModel @Inject constructor(
    documentRepository: DocumentRepository
) : ViewModel() {

    val uiState: StateFlow<DocumentsUiState> = documentRepository.observeAll()
        .map { documents ->
            if (documents.isEmpty()) DocumentsUiState.Empty else DocumentsUiState.Loaded(documents)
        }
        .stateIn(
            scope = viewModelScope,
            // WhileSubscribed: сбор из Room останавливается, когда экран уходит из композиции,
            // и не молотит впустую в фоне — а 5с задержка переживает поворот экрана без перезапроса.
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DocumentsUiState.Loading
        )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

sealed interface DocumentsUiState {
    data object Loading : DocumentsUiState
    data object Empty : DocumentsUiState
    data class Loaded(val documents: List<Document>) : DocumentsUiState
}
