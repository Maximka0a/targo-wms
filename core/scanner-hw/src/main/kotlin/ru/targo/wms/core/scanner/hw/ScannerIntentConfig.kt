package ru.targo.wms.core.scanner.hw

/**
 * Intent-контракт сканирующего сервиса ТСД. Значения по умолчанию соответствуют OEM-движку
 * Xcheng, используемому в прошивках ATOL Smart.Lite/Slim/Prime (Data Receive Method =
 * Broadcast_Event в системном приложении "Barcode Utility").
 *
 * Точные имена action/extra подтверждены не для всех ревизий устройств — конфигурация вынесена
 * наружу, чтобы её можно было переопределить под конкретную партию железа без пересборки модуля.
 */
data class ScannerIntentConfig(
    val action: String = ACTION_BARCODE_DECODING_BROADCAST,
    val extraData: String = EXTRA_BARCODE_DECODING_DATA,
    val extraSymbology: String = EXTRA_BARCODE_DECODING_SYMBOLE
) {
    companion object {
        const val ACTION_BARCODE_DECODING_BROADCAST =
            "com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST"
        const val EXTRA_BARCODE_DECODING_DATA = "EXTRA_BARCODE_DECODING_DATA"
        const val EXTRA_BARCODE_DECODING_SYMBOLE = "EXTRA_BARCODE_DECODING_SYMBOLE"
    }
}
