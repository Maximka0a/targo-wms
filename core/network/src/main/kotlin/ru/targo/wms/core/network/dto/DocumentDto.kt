package ru.targo.wms.core.network.dto

import com.google.firebase.Timestamp

/**
 * Прямое отражение документа в Firestore. Firestore десериализует POJO рефлексией через
 * toObject() — всем полям нужны значения по умолчанию, без кастомных конструкторов.
 *
 * id не хранится внутри самого документа Firestore — его нужно проставлять вручную из
 * DocumentSnapshot.id после чтения (см. FirestoreDocumentDataSource).
 */
data class DocumentDto(
    val id: String = "",
    val type: String = "",
    val status: String = "",
    val title: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
