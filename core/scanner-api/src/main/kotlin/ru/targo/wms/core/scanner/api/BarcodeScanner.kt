package ru.targo.wms.core.scanner.api

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Единая точка доступа к сканированию штрихкодов независимо от источника — аппаратного
 * сканирующего модуля ТСД или камеры (CameraX + ML Kit) на обычном смартфоне. Конкретная
 * реализация подбирается в DI-графе рантайм-детектом устройства, а не флейвором сборки,
 * так как один и тот же APK ставится и на ТСД, и на обычный телефон.
 */
interface BarcodeScanner {

    val events: SharedFlow<ScannerEvent>

    val state: StateFlow<ScannerState>

    fun startScanning()

    fun stopScanning()

    /** Программный триггер скана — актуален для fallback-режима без аппаратного курка. */
    fun triggerSoftScan()

    fun release()
}
