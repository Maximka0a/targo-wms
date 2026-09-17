package ru.targo.wms.core.database.outbox

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Формат payload в sync_outbox для документа — то, что core:sync в итоге отправит через
 * DocumentNetworkDataSource.sendDocumentResult(). Хранится как неизменяемый JSON-снапшот на
 * момент закрытия документа, а не как ссылка на живые строки — правки документа после
 * закрытия не должны задним числом менять то, что уже поставлено в очередь на отправку.
 */
@Serializable
data class DocumentSyncPayload(
    val status: String,
    val lines: List<LineSnapshot>
) {
    @Serializable
    data class LineSnapshot(val sku: String, val factQty: Int)

    fun encode(): String = Json.encodeToString(this)

    companion object {
        fun decode(json: String): DocumentSyncPayload = Json.decodeFromString(json)
    }
}
