package ru.targo.wms.core.database.outbox

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {

    @Query("SELECT * FROM sync_outbox WHERE status = :status ORDER BY createdAt ASC")
    suspend fun getByStatus(status: OutboxStatus): List<OutboxEntity>

    /** FAILED — не терминальный статус, а "не получилось в прошлый раз", тоже забираем. */
    @Query("SELECT * FROM sync_outbox WHERE status IN (:statuses) ORDER BY createdAt ASC")
    suspend fun getByStatuses(statuses: List<OutboxStatus>): List<OutboxEntity>

    @Query("SELECT * FROM sync_outbox ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<OutboxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: OutboxEntity)

    @Update
    suspend fun update(entity: OutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE operationId = :operationId")
    suspend fun delete(operationId: String)
}
