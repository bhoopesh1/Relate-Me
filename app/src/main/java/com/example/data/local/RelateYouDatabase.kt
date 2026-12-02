package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 2,
    exportSchema = false
)
abstract class RelateYouDatabase : RoomDatabase() {
    abstract fun dao(): RelateYouDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cached_persons ADD COLUMN state TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cached_persons ADD COLUMN district TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: RelateYouDatabase? = null

        fun getInstance(context: Context): RelateYouDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RelateYouDatabase::class.java,
                    "relate_you_cache.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
