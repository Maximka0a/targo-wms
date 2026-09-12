package ru.targo.wms.core.scanner.api

sealed interface ScannerState {
    data object Idle : ScannerState
    data object Scanning : ScannerState
    data object Disabled : ScannerState
}
