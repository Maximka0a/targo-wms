package ru.targo.wms.core.data.repository

import ru.targo.wms.core.domain.sync.SyncScheduler

class FakeSyncScheduler : SyncScheduler {

    var immediateSyncRequestCount = 0
        private set

    override fun requestImmediateSync() {
        immediateSyncRequestCount++
    }
}
