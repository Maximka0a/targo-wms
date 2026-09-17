package ru.targo.wms.core.database

/**
 * Абстракция над Room.withTransaction — чтобы репозитории в core:data можно было тестировать
 * рукописными Fake-DAO без поднятия настоящей Room-базы (withTransaction — это extension на
 * конкретный RoomDatabase, его нельзя подменить фейком напрямую).
 */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}
