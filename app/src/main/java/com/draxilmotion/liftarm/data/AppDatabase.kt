package com.draxilmotion.liftarm.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

const val LIFTARM_DB_VERSION = 12

@Database(entities = [Project::class, ChecklistItem::class, ProjectNote::class, ProjectMedia::class, UserPart::class, OwnedLegoSet::class, SetPart::class], version = LIFTARM_DB_VERSION, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE owned_sets ADD COLUMN quantity INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_parts ADD COLUMN imageColored INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN aiRenderUrl TEXT")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE projects SET aiRenderUrl = previewImageUrl WHERE aiRenderUrl IS NULL AND previewImageUrl LIKE '%pollinations.ai/%'")
                db.execSQL("UPDATE projects SET previewImageUrl = NULL WHERE previewImageUrl LIKE '%pollinations.ai/%'")
                db.execSQL("UPDATE projects SET aiRenderUrl = (SELECT url FROM project_media WHERE project_media.projectId = projects.id AND url LIKE '%pollinations.ai/%' ORDER BY id DESC LIMIT 1) WHERE aiRenderUrl IS NULL")
                db.execSQL("DELETE FROM project_media WHERE url LIKE '%pollinations.ai/%'")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE projects SET aiRenderUrl = NULL WHERE aiRenderUrl IS NOT NULL AND aiRenderUrl NOT LIKE 'http%'")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mocai_database"
                )
                .addMigrations(MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4, 5, 6)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
