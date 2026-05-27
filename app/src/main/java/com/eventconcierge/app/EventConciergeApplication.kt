package com.eventconcierge.app

import android.app.Application
import com.eventconcierge.app.data.local.EventConciergeDatabase
import com.eventconcierge.app.data.local.dao.UserDao
import com.eventconcierge.app.data.repository.EventPlannerRepository
import com.eventconcierge.app.data.repository.RepositoryProvider

class EventConciergeApplication : Application() {
    val database: EventConciergeDatabase by lazy {
        EventConciergeDatabase.getInstance(this)
    }

    val userDao: UserDao by lazy {
        database.userDao()
    }

    val repository: EventPlannerRepository by lazy {
        RepositoryProvider.provide(applicationContext)
    }
}
