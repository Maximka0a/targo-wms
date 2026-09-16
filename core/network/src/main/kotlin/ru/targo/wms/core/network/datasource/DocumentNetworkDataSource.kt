package ru.targo.wms.core.network.datasource

import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.network.dto.DocumentDto
import ru.targo.wms.core.network.dto.DocumentLineDto

interface DocumentNetworkDataSource {

    /** Документы со статусом NEW — ещё не взятые в работу ни одним устройством. */
    suspend fun fetchPlannedDocuments(): List<DocumentDto>

    suspend fun fetchDocumentLines(documentId: String): List<DocumentLineDto>

    /**
     * Отправляет итог по документу — новый статус и факт по строкам. Это только запись
     * данных, без ретраев и очереди: повторные попытки и порядок отправки при разрыве связи —
     * зона ответственности core:sync (WorkManager), не этого модуля.
     */
    suspend fun sendDocumentResult(
        documentId: String,
        status: DocumentStatus,
        lines: List<DocumentLineDto>
    )
}
