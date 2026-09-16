package ru.targo.wms.core.network.datasource

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import ru.targo.wms.core.domain.model.DocumentStatus
import ru.targo.wms.core.network.dto.DocumentDto
import ru.targo.wms.core.network.dto.DocumentLineDto
import ru.targo.wms.core.network.mapper.toWireValue

class FirestoreDocumentDataSource(
    private val firestore: FirebaseFirestore
) : DocumentNetworkDataSource {

    override suspend fun fetchPlannedDocuments(): List<DocumentDto> {
        val snapshot = firestore.collection(DOCUMENTS_COLLECTION)
            .whereEqualTo(FIELD_STATUS, DocumentStatus.NEW.toWireValue())
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(DocumentDto::class.java)?.copy(id = document.id)
        }
    }

    override suspend fun fetchDocumentLines(documentId: String): List<DocumentLineDto> {
        val snapshot = firestore.collection(DOCUMENTS_COLLECTION)
            .document(documentId)
            .collection(LINES_SUBCOLLECTION)
            .get()
            .await()

        return snapshot.documents.mapNotNull { it.toObject(DocumentLineDto::class.java) }
    }

    override suspend fun sendDocumentResult(
        documentId: String,
        status: DocumentStatus,
        lines: List<DocumentLineDto>
    ) {
        val documentRef = firestore.collection(DOCUMENTS_COLLECTION).document(documentId)
        val batch = firestore.batch()

        batch.update(
            documentRef,
            mapOf(
                FIELD_STATUS to status.toWireValue(),
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            )
        )

        lines.forEach { line ->
            // Id строки в Firestore — sku: повторная отправка того же результата (ретрай
            // из core:sync) перезаписывает ту же строку, а не плодит дубликаты.
            batch.set(documentRef.collection(LINES_SUBCOLLECTION).document(line.sku), line)
        }

        batch.commit().await()
    }

    private companion object {
        const val DOCUMENTS_COLLECTION = "documents"
        const val LINES_SUBCOLLECTION = "lines"
        const val FIELD_STATUS = "status"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}
