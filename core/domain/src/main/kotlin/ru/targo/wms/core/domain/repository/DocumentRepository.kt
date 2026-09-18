package ru.targo.wms.core.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.targo.wms.core.domain.model.Document
import ru.targo.wms.core.domain.model.DiscrepancyAct
import ru.targo.wms.core.domain.model.DocumentStatus

interface DocumentRepository {

    fun observeDocument(documentId: String): Flow<Document?>

    fun observeAll(): Flow<List<Document>>

    /** Атомарный дельта-инкремент факта по строке — не перезапись абсолютного значения. */
    suspend fun updateLineFactQty(lineId: Long, delta: Int)

    /**
     * Учёт скана без предустановленного плана (свободная инвентаризация): если строка для
     * этого SKU в документе уже есть — обычный дельта-инкремент факта, если нет — создаёт
     * новую строку на лету с planQty = null.
     */
    suspend fun recordFreeScan(documentId: String, sku: String, delta: Int)

    /**
     * Закрытие документа и сам акт расхождений — одна операция: акт считается один раз, в
     * момент закрытия, и сохраняется как неизменяемый снапшот, а не пересчитывается по запросу
     * при каждом открытии экрана просмотра.
     */
    suspend fun closeDocument(documentId: String, status: DocumentStatus, discrepancyAct: DiscrepancyAct)

    /** null — документ ещё не закрывался, акта пока не существует. */
    fun observeDiscrepancyAct(documentId: String): Flow<DiscrepancyAct?>

    /**
     * Решение супервайзера по акту инвентаризации: APPROVED/REJECTED. У приёмки такого шага
     * нет — там акт фиксирующий, а не корректирующий (см. TECHNICAL_SPEC.md, §4.2 п.6).
     */
    suspend fun reviewInventoryDocument(documentId: String, approved: Boolean)
}
