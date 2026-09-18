package ru.targo.wms.core.database.discrepancy

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiscrepancyActLineDao {

    @Insert
    suspend fun insertAll(lines: List<DiscrepancyActLineEntity>)

    @Query("SELECT * FROM discrepancy_act_lines WHERE documentId = :documentId")
    suspend fun getByDocument(documentId: String): List<DiscrepancyActLineEntity>

    @Query("SELECT * FROM discrepancy_act_lines WHERE documentId = :documentId")
    fun observeByDocument(documentId: String): Flow<List<DiscrepancyActLineEntity>>
}
