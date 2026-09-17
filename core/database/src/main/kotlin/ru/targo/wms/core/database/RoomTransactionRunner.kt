package ru.targo.wms.core.database

import androidx.room.withTransaction

class RoomTransactionRunner(
    private val database: TargoDatabase
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction(block)
}
