package ru.targo.wms.scanner

import android.os.Build

/**
 * Определяет, стоит ли на устройстве аппаратный сканирующий модуль ТСД, или это обычный
 * смартфон (fallback на CameraX). Список моделей — заглушка: точные строки Build.MODEL для
 * серии ATOL Smart нужно подтвердить на реальном железе при bring-up (см. TECHNICAL_SPEC.md,
 * раздел "Открытые риски") и актуализировать здесь.
 */
object DeviceCapabilities {

    private val hardwareScannerModels = setOf(
        "Smart.Lite",
        "Smart.Slim",
        "Smart.Prime",
        "Smart.Droid"
    )

    fun hasHardwareScanner(): Boolean = Build.MODEL in hardwareScannerModels
}
