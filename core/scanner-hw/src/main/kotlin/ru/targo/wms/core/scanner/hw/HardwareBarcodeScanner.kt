package ru.targo.wms.core.scanner.hw

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import ru.targo.wms.core.scanner.api.BarcodeScanner
import ru.targo.wms.core.scanner.api.BarcodeSymbology
import ru.targo.wms.core.scanner.api.ScanErrorReason
import ru.targo.wms.core.scanner.api.ScanResult
import ru.targo.wms.core.scanner.api.ScanSource
import ru.targo.wms.core.scanner.api.ScannerEvent
import ru.targo.wms.core.scanner.api.ScannerState
import java.time.Instant

/**
 * Реализация [BarcodeScanner] поверх аппаратного сканирующего движка ТСД.
 *
 * [BroadcastReceiver] регистрируется внутри [callbackFlow]: время его жизни становится равным
 * времени жизни подписки на поток, а не требует ручной синхронизации с lifecycle компонента.
 * Отмена [externalScope] или остановка сканирования гарантированно вызывает
 * `unregisterReceiver` через `awaitClose`, что исключает утечку контекста.
 */
class HardwareBarcodeScanner(
    context: Context,
    private val config: ScannerIntentConfig = ScannerIntentConfig(),
    private val externalScope: CoroutineScope
) : BarcodeScanner {

    private val appContext = context.applicationContext

    private val _events = MutableSharedFlow<ScannerEvent>(
        replay = 0,
        extraBufferCapacity = EVENTS_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: SharedFlow<ScannerEvent> = _events.asSharedFlow()

    private val _state = MutableStateFlow<ScannerState>(ScannerState.Idle)
    override val state: StateFlow<ScannerState> = _state.asStateFlow()

    private var receiverJob: Job? = null

    override fun startScanning() {
        if (receiverJob != null) return
        _state.value = ScannerState.Scanning
        receiverJob = registerReceiverFlow()
            .onEach { _events.emit(it) }
            .launchIn(externalScope)
    }

    override fun stopScanning() {
        receiverJob?.cancel()
        receiverJob = null
        _state.value = ScannerState.Idle
    }

    override fun triggerSoftScan() {
        // Аппаратный движок сам инициирует decode по нажатию курка — программный триггер
        // применим только в CameraX fallback-реализации, здесь не имеет смысла.
    }

    override fun release() {
        stopScanning()
    }

    private fun registerReceiverFlow(): Flow<ScannerEvent> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receivedContext: Context, intent: Intent) {
                val rawValue = intent.getStringExtra(config.extraData)
                if (rawValue.isNullOrEmpty()) {
                    trySend(ScannerEvent.Error(ScanErrorReason.DECODE_FAILED))
                    return
                }
                trySend(
                    ScannerEvent.Success(
                        ScanResult(
                            rawValue = rawValue,
                            symbology = resolveSymbology(intent.getStringExtra(config.extraSymbology)),
                            scannedAt = Instant.now(),
                            source = ScanSource.HARDWARE_ENGINE
                        )
                    )
                )
            }
        }

        val filter = IntentFilter(config.action)
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        awaitClose { appContext.unregisterReceiver(receiver) }
    }

    private fun resolveSymbology(rawSymbology: String?): BarcodeSymbology {
        // Маппинг кодов символик Xcheng не документирован публично — требует сверки на
        // реальном устройстве при bring-up (см. TECHNICAL_SPEC.md, раздел "Открытые риски").
        return BarcodeSymbology.UNKNOWN
    }

    private companion object {
        const val EVENTS_BUFFER_CAPACITY = 8
    }
}
