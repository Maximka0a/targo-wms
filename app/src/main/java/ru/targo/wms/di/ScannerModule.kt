package ru.targo.wms.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import ru.targo.wms.core.scanner.api.BarcodeScanner
import ru.targo.wms.core.scanner.camerax.CameraXBarcodeScanner
import ru.targo.wms.core.scanner.hw.HardwareBarcodeScanner
import ru.targo.wms.scanner.DeviceCapabilities
import javax.inject.Singleton

/**
 * Выбор реализации — рантайм-детект устройства, а не build-флейвор: один и тот же APK ставится
 * и на ТСД, и на обычный смартфон (см. TECHNICAL_SPEC.md, раздел 3).
 */
@Module
@InstallIn(SingletonComponent::class)
object ScannerModule {

    @Provides
    @Singleton
    fun provideBarcodeScanner(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope
    ): BarcodeScanner = if (DeviceCapabilities.hasHardwareScanner()) {
        HardwareBarcodeScanner(context, externalScope = scope)
    } else {
        CameraXBarcodeScanner(context)
    }
}
