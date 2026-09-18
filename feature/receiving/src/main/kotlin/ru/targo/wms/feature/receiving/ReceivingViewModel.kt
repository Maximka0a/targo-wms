package ru.targo.wms.feature.receiving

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
class ReceivingViewModel @Inject constructor(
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

    /** Некритичное предупреждение (излишек / превышение плана) — не блокирует учёт скана. */
    private val scanWarning = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ReceivingUiState> = combine(
        documentRepository.observeDocument(documentId),
        scanError,
        scanWarning
    ) { document, error, warning ->
        if (document == null) {
            ReceivingUiState.Loading
        } else {
            ReceivingUiState.Loaded(document = document, scanError = error, scanWarning = warning)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ReceivingUiState.Loading
    )

    init {
        barcodeScanner.startScanning()
        viewModelScope.launch {
            barcodeScanner.events.collect { event ->
                when (event) {
                    is ScannerEvent.Success -> onBarcodeSubmitted(event.result.rawValue)
                    is ScannerEvent.Error -> {
                        scanError.value = "Не удалось распознать штрихкод, попробуйте ещё раз"
                        scanWarning.value = null
                        feedbackPlayer.play(FeedbackType.ERROR)
                    }
                    ScannerEvent.EngineUnavailable -> scanError.value = "Сканер недоступен"
                }
            }
        }
    }

    /**
     * Точка входа для результата скана — вызывается и вручную (поле ввода на экране, для
     * теста без камеры), и из событий реального BarcodeScanner. Логика резолва и учёта факта
     * от источника не зависит.
     */
    fun onBarcodeSubmitted(rawValue: String) {
        viewModelScope.launch {
            val document = (uiState.value as? ReceivingUiState.Loaded)?.document ?: return@launch
            val product = productRepository.findByBarcode(rawValue)

            if (product == null) {
                scanError.value = "Штрихкод не распознан: $rawValue"
                scanWarning.value = null
                feedbackPlayer.play(FeedbackType.ERROR)
                return@launch
            }

            scanError.value = null

            val line = document.lines.find { it.sku == product.sku }
            if (line == null) {
                // Товар не входит в план накладной — регистрируем как незапланированный излишек
                // (UNPLANNED), а не отклоняем скан: тот же recordFreeScan, что и у свободной
                // инвентаризации, — создание строки без предустановленного плана не завязано
                // на конкретный сценарий. Финальную классификацию (UNPLANNED) при закрытии
                // всё равно проставит GenerateDiscrepancyActUseCase.
                documentRepository.recordFreeScan(documentId, sku = product.sku, delta = 1)
                scanWarning.value = "«${product.name}» не входит в план — зарегистрирован как излишек"
                feedbackPlayer.play(FeedbackType.WARNING)
                return@launch
            }

            documentRepository.updateLineFactQty(line.id, delta = 1)

            // Soft-warn при превышении плана: жёсткого стопа с настраиваемым допуском (см.
            // TECHNICAL_SPEC.md §4.1 п.4) не делаем — блокировать скан без экрана настроек
            // и способа переопределить политику склада было бы хуже, чем просто предупредить.
            // Итоговая классификация SURPLUS всё равно считается один раз при закрытии.
            val updatedFactQty = line.factQty + 1
            val planQty = line.planQty
            scanWarning.value = if (planQty != null && updatedFactQty > planQty) {
                "«${product.name}»: факт ($updatedFactQty) превышает план ($planQty)"
            } else {
                null
            }

            feedbackPlayer.play(FeedbackType.SUCCESS)
        }
    }

    fun onCompleteReceiving() {
        val document = (uiState.value as? ReceivingUiState.Loaded)?.document ?: return

        viewModelScope.launch {
            // planned и actual — один и тот же список: DocumentLine уже хранит и planQty,
            // и factQty в одной строке (в отличие от инвентаризации, где это два разных
            // источника). Use case сам возьмёт из него нужное поле для каждой роли.
            val act = generateDiscrepancyAct(
                documentId = documentId,
                planned = document.lines,
                actual = document.lines
            )
            val status = if (act.hasDiscrepancies) {
                DocumentStatus.COMPLETED_WITH_DISCREPANCY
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

sealed interface ReceivingUiState {
    data object Loading : ReceivingUiState
    data class Loaded(
        val document: Document,
        val scanError: String?,
        val scanWarning: String?
    ) : ReceivingUiState
}
