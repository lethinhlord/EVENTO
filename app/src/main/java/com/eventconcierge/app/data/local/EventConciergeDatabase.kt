package com.eventconcierge.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.eventconcierge.app.data.local.dao.PlannerDao
import com.eventconcierge.app.data.local.dao.SyncDao
import com.eventconcierge.app.data.local.dao.UserDao
import com.eventconcierge.app.data.local.dao.VendorDraftDao
import com.eventconcierge.app.data.local.entity.ConflictLogEntity
import com.eventconcierge.app.data.local.entity.EventEntity
import com.eventconcierge.app.data.local.entity.GuestEntity
import com.eventconcierge.app.data.local.entity.NotificationEntity
import com.eventconcierge.app.data.local.entity.PendingActionEntity
import com.eventconcierge.app.data.local.entity.SyncMetadataEntity
import com.eventconcierge.app.data.local.entity.UserEntity
import com.eventconcierge.app.data.local.entity.VendorDraftEntity
import com.eventconcierge.app.data.local.entity.VendorEntity

@Database(
    entities = [
        UserEntity::class,
        EventEntity::class,
        GuestEntity::class,
        VendorEntity::class,
        NotificationEntity::class,
        SyncMetadataEntity::class,
        PendingActionEntity::class,
        ConflictLogEntity::class,
        VendorDraftEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
abstract class EventConciergeDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    abstract fun plannerDao(): PlannerDao

    abstract fun syncDao(): SyncDao

    abstract fun vendorDraftDao(): VendorDraftDao

    companion object {
        const val DATABASE_NAME: String = "event-concierge.db"

        @Volatile
        private var instance: EventConciergeDatabase? = null

        fun getInstance(context: Context): EventConciergeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EventConciergeDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
