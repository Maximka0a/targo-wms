package ru.targo.wms.core.scanner.camerax

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.targo.wms.core.scanner.api.BarcodeScanner
import ru.targo.wms.core.scanner.api.BarcodeSymbology
import ru.targo.wms.core.scanner.api.ScanErrorReason
import ru.targo.wms.core.scanner.api.ScanResult
import ru.targo.wms.core.scanner.api.ScanSource
import ru.targo.wms.core.scanner.api.ScannerEvent
import ru.targo.wms.core.scanner.api.ScannerState
import java.time.Instant
import java.util.concurrent.Executors

/**
 * Fallback-реализация [BarcodeScanner] поверх CameraX + ML Kit — для обычных смартфонов
 * без аппаратного сканирующего модуля ТСД.
 *
 * В отличие от HW-реализации, ей нужен реальный вьюфайндер: перед началом сканирования нужно
 * один раз вызвать [bind] с [LifecycleOwner] экрана и surfaceProvider от PreviewView.
 */
class CameraXBarcodeScanner(
    context: Context
) : BarcodeScanner {

    private val appContext = context.applicationContext
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private val mlKitScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX
            )
            .build()
    )

    private val _events = MutableSharedFlow<ScannerEvent>(
        replay = 0,
        extraBufferCapacity = EVENTS_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val events: SharedFlow<ScannerEvent> = _events.asSharedFlow()

    private val _state = MutableStateFlow<ScannerState>(ScannerState.Idle)
    override val state: StateFlow<ScannerState> = _state.asStateFlow()

    private var cameraProvider: ProcessCameraProvider? = null

    @Volatile
    private var isAnalyzing = false

    /**
     * Привязывает камеру к жизненному циклу экрана. [ImageAnalysis] настроен со
     * STRATEGY_KEEP_ONLY_LATEST — если ML Kit не успевает обработать кадр, CameraX сам
     * отбрасывает устаревшие кадры вместо накопления очереди, отдельный троттлинг не нужен.
     */
    fun bind(lifecycleOwner: LifecycleOwner, surfaceProvider: Preview.SurfaceProvider) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            _events.tryEmit(ScannerEvent.Error(ScanErrorReason.PERMISSION_DENIED))
            _state.value = ScannerState.Disabled
            return
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(appContext)
        cameraProviderFuture.addListener(
            {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply { setAnalyzer(cameraExecutor, BarcodeAnalyzer()) }

                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                    cameraProvider = provider
                    startScanning()
                } catch (e: IllegalStateException) {
                    _events.tryEmit(ScannerEvent.Error(ScanErrorReason.HARDWARE_NOT_FOUND))
                    _state.value = ScannerState.Disabled
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    override fun startScanning() {
        isAnalyzing = true
        _state.value = ScannerState.Scanning
    }

    override fun stopScanning() {
        isAnalyzing = false
        _state.value = ScannerState.Idle
    }

    override fun triggerSoftScan() {
        // Анализ кадров идёт непрерывно, пока камера привязана и isAnalyzing = true —
        // отдельный программный триггер здесь не требуется.
    }

    override fun release() {
        cameraProvider?.unbindAll()
        cameraProvider = null
        cameraExecutor.shutdown()
        mlKitScanner.close()
    }

    private inner class BarcodeAnalyzer : ImageAnalysis.Analyzer {
        @ExperimentalGetImage
        override fun analyze(imageProxy: ImageProxy) {
            if (!isAnalyzing) {
                imageProxy.close()
                return
            }

            val mediaImage = imageProxy.image
            if (mediaImage == null) {
                imageProxy.close()
                return
            }

            val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            mlKitScanner.process(inputImage)
                .addOnSuccessListener(::handleBarcodes)
                .addOnFailureListener { _events.tryEmit(ScannerEvent.Error(ScanErrorReason.DECODE_FAILED)) }
                .addOnCompleteListener { imageProxy.close() }
        }
    }

    private fun handleBarcodes(barcodes: List<Barcode>) {
        val barcode = barcodes.firstOrNull() ?: return
        val rawValue = barcode.rawValue ?: return
        _events.tryEmit(
            ScannerEvent.Success(
                ScanResult(
                    rawValue = rawValue,
                    symbology = mapSymbology(barcode.format),
                    scannedAt = Instant.now(),
                    source = ScanSource.CAMERA_ML_KIT
                )
            )
        )
    }

    private fun mapSymbology(format: Int): BarcodeSymbology = when (format) {
        Barcode.FORMAT_EAN_13 -> BarcodeSymbology.EAN_13
        Barcode.FORMAT_EAN_8 -> BarcodeSymbology.EAN_8
        Barcode.FORMAT_CODE_128 -> BarcodeSymbology.CODE_128
        Barcode.FORMAT_CODE_39 -> BarcodeSymbology.CODE_39
        Barcode.FORMAT_QR_CODE -> BarcodeSymbology.QR
        Barcode.FORMAT_DATA_MATRIX -> BarcodeSymbology.DATA_MATRIX
        else -> BarcodeSymbology.UNKNOWN
    }

    private companion object {
        const val EVENTS_BUFFER_CAPACITY = 8
    }
}
