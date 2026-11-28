package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedSpaceEntity::class,
        CachedTreeEntity::class,
        CachedPersonEntity::class,
        CachedPrivateContactEntity::class,
        CachedRelationshipEntity::class,
        CachedCustomTemplateEntity::class,
        CachedCallingNameEntity::class,
        CachedEventEntity::class,
        CachedMemoryEntity::class,
        PendingMutationEntity::class,
        SyncConflictEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class RelateYouDatabase : RoomDatabase() {
    abstract fun dao(): RelateYouDao

    companion object {
        @Volatile
        private var INSTANCE: RelateYouDatabase? = null

        fun getInstance(context: Context): RelateYouDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RelateYouDatabase::class.java,
                    "relate_you_cache.db"
                ).build().also { INSTANCE = it }
            }
    }
}
