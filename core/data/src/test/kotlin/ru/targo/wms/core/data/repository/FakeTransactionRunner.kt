package ru.targo.wms.core.data.repository

import ru.targo.wms.core.database.TransactionRunner

/** Без реальной атомарности — в тестах Fake-DAO и так однопоточные, важно лишь исполнить блок. */
class FakeTransactionRunner : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}
