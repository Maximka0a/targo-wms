package ru.targo.wms.core.database.document

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentLineDao {

    @Query("SELECT * FROM document_lines WHERE documentId = :documentId")
    fun observeByDocument(documentId: String): Flow<List<DocumentLineEntity>>

    @Query("SELECT * FROM document_lines WHERE documentId = :documentId")
    suspend fun getByDocument(documentId: String): List<DocumentLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(line: DocumentLineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lines: List<DocumentLineEntity>)

    @Update
    suspend fun update(line: DocumentLineEntity)

    /**
     * Атомарный инкремент на уровне SQL — на случай, если один и тот же товар в документе
     * сканируют "быстрее, чем успевает прийти предыдущий update" (двойное срабатывание
     * триггера, см. core:scanner-hw), чтобы не потерять прибавку при гонке.
     */
    @Query("UPDATE document_lines SET factQty = factQty + :delta WHERE id = :lineId")
    suspend fun incrementFactQty(lineId: Long, delta: Int)
}
