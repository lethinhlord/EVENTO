package com.eventconcierge.app.data.repository

import android.content.Context
import com.eventconcierge.app.data.MockEventPlannerRepository

enum class RepositoryMode {
    Mock,
    OfflineFirstReady,
}

object RepositoryProvider {
    fun provide(
        context: Context,
        mode: RepositoryMode = RepositoryMode.OfflineFirstReady,
    ): EventPlannerRepository = when (mode) {
        RepositoryMode.Mock -> MockEventPlannerRepository()
        RepositoryMode.OfflineFirstReady -> OfflineFirstEventPlannerRepository(context)
    }
}
