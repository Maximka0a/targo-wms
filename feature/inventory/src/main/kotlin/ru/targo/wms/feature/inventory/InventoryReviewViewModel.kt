package ru.targo.wms.feature.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DiscrepancyAct
import ru.targo.wms.core.domain.repository.DocumentRepository
import javax.inject.Inject

/**
 * Отдельная ViewModel, а не переиспользование InventoryViewModel: у экрана согласования
 * принципиально другой набор зависимостей (ни сканера, ни ProductRepository) и другой жизненный
 * цикл — сюда попадают только документы в PENDING_REVIEW, где сам подсчёт уже закончен.
 */
@HiltViewModel
class InventoryReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val documentRepository: DocumentRepository
) : ViewModel() {

    private val documentId: String = checkNotNull(savedStateHandle[ARG_DOCUMENT_ID])

    val uiState: StateFlow<InventoryReviewUiState> = combine(
        documentRepository.observeDocument(documentId),
        documentRepository.observeDiscrepancyAct(documentId)
    ) { document, act ->
        if (document == null || act == null) {
            InventoryReviewUiState.Loading
        } else {
            InventoryReviewUiState.Loaded(document = document, act = act)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = InventoryReviewUiState.Loading
    )

    fun onApprove() {
        viewModelScope.launch { documentRepository.reviewInventoryDocument(documentId, approved = true) }
    }

    fun onReject() {
        viewModelScope.launch { documentRepository.reviewInventoryDocument(documentId, approved = false) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val ARG_DOCUMENT_ID = "documentId"
    }
}

sealed interface InventoryReviewUiState {
    data object Loading : InventoryReviewUiState
    data class Loaded(val document: Document, val act: DiscrepancyAct) : InventoryReviewUiState
}
