package ru.targo.wms.core.scanner.api

import java.time.Instant

enum class BarcodeSymbology {
    EAN_13,
    EAN_8,
    CODE_128,
    CODE_39,
    QR,
    DATA_MATRIX,
    GS1_128,
    UNKNOWN
}

enum class ScanSource {
    HARDWARE_ENGINE,
    CAMERA_ML_KIT
}

data class ScanResult(
    val rawValue: String,
    val symbology: BarcodeSymbology,
    val scannedAt: Instant,
    val source: ScanSource
)
