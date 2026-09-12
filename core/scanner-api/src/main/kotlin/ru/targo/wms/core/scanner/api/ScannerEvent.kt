package ru.targo.wms.core.scanner.api

enum class ScanErrorReason {
    DECODE_FAILED,
    TIMEOUT,
    PERMISSION_DENIED,
    HARDWARE_NOT_FOUND
}

sealed interface ScannerEvent {
    data class Success(val result: ScanResult) : ScannerEvent
    data class Error(val reason: ScanErrorReason) : ScannerEvent
    data object EngineUnavailable : ScannerEvent
}
