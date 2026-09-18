package ru.targo.wms.feature.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.domain.repository.DocumentRepository
import ru.targo.wms.core.domain.repository.ProductRepository
import ru.targo.wms.core.domain.usecase.GenerateDiscrepancyActUseCase
import ru.targo.wms.core.feedback.api.FeedbackPlayer
import ru.targo.wms.core.feedback.api.FeedbackType
import ru.targo.wms.core.scanner.api.BarcodeScanner
import ru.targo.wms.core.scanner.api.ScannerEvent
import javax.inject.Inject

@HiltViewModel
class InventoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val documentRepository: DocumentRepository,
    private val productRepository: ProductRepository,
    private val feedbackPlayer: FeedbackPlayer,
    private val generateDiscrepancyAct: GenerateDiscrepancyActUseCase,
    // Публичный val, а не private: экран должен сам решить, как показывать конкретный
    // источник (например, привязать CameraX-превью) — это UI-специфика, не забота ViewModel.
    val barcodeScanner: BarcodeScanner
) : ViewModel() {

    private val documentId: String = checkNotNull(savedStateHandle[ARG_DOCUMENT_ID])

    private val scanError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InventoryUiState> = combine(
        documentRepository.observeDocument(documentId),
        scanError
    ) { document, error ->
        if (document == null) {
            InventoryUiState.Loading
        } else {
            InventoryUiState.Loaded(document = document, scanError = error)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = InventoryUiState.Loading
    )

    init {
        barcodeScanner.startScanning()
        viewModelScope.launch {
            barcodeScanner.events.collect { event ->
                when (event) {
                    is ScannerEvent.Success -> onBarcodeSubmitted(event.result.rawValue)
                    is ScannerEvent.Error -> {
                        scanError.value = "Не удалось распознать штрихкод, попробуйте ещё раз"
                        feedbackPlayer.play(FeedbackType.ERROR)
                    }
                    ScannerEvent.EngineUnavailable -> scanError.value = "Сканер недоступен"
                }
            }
        }
    }

    /**
     * В отличие от приёмки, здесь нет заранее заданного плана: любой распознанный товар
     * принимается в счёт — либо инкрементом уже существующей в документе строки, либо
     * созданием новой на лету (см. DocumentRepository.recordFreeScan).
     */
    fun onBarcodeSubmitted(rawValue: String) {
        viewModelScope.launch {
            val product = productRepository.findByBarcode(rawValue)

            if (product == null) {
                scanError.value = "Штрихкод не распознан: $rawValue"
                feedbackPlayer.play(FeedbackType.ERROR)
                return@launch
            }

            scanError.value = null
            documentRepository.recordFreeScan(documentId, sku = product.sku, delta = 1)
            feedbackPlayer.play(FeedbackType.SUCCESS)
        }
    }

    fun onCompleteInventory() {
        viewModelScope.launch {
            val document = (uiState.value as? InventoryUiState.Loaded)?.document ?: return@launch

            // planned пуст: у свободной инвентаризации нет предустановленного плана, поэтому
            // каждая посчитанная строка классифицируется как UNPLANNED — это здесь означает
            // "найдено без заранее заданного плана", а не ошибку. Use case тот же, что и в
            // приёмке — сама логика диффа не знает и не должна знать, из какого сценария вызвана.
            val act = generateDiscrepancyAct(
                documentId = documentId,
                planned = emptyList(),
                actual = document.lines
            )
            // В отличие от приёмки (акт фиксирующий), акт инвентаризации требует явного
            // подтверждения супервайзером, прежде чем считаться окончательным — см.
            // TECHNICAL_SPEC.md §4.2 п.6. Если расхождений нет, подтверждать нечего.
            val status = if (act.hasDiscrepancies) {
                DocumentStatus.PENDING_REVIEW
            } else {
                DocumentStatus.COMPLETED
            }
            documentRepository.closeDocument(documentId, status, act)
        }
    }

    override fun onCleared() {
        barcodeScanner.stopScanning()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val ARG_DOCUMENT_ID = "documentId"
    }
}

sealed interface InventoryUiState {
    data object Loading : InventoryUiState
    data class Loaded(val document: Document, val scanError: String?) : InventoryUiState
}
