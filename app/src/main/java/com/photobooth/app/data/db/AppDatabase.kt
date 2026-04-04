package com.photobooth.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE booth_sessions_new (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, captureMode TEXT NOT NULL, captureCount INTEGER NOT NULL, countdownSeconds INTEGER NOT NULL, layoutJson TEXT NOT NULL, frameOverlayJson TEXT, backgroundUri TEXT, canvasWidth INTEGER NOT NULL, canvasHeight INTEGER NOT NULL)")
        db.execSQL("INSERT INTO booth_sessions_new SELECT id, name, captureMode, captureCount, countdownSeconds, layoutJson, NULL, backgroundUri, canvasWidth, canvasHeight FROM booth_sessions")
        db.execSQL("DROP TABLE booth_sessions")
        db.execSQL("ALTER TABLE booth_sessions_new RENAME TO booth_sessions")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE booth_sessions ADD COLUMN frameOnTop INTEGER NOT NULL DEFAULT 1")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Buat tabel template baru
        db.execSQL("""
            CREATE TABLE photo_templates (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                captureCount INTEGER NOT NULL,
                countdownSeconds INTEGER NOT NULL,
                layoutJson TEXT NOT NULL,
                frameOverlayJson TEXT,
                backgroundUri TEXT,
                canvasWidth INTEGER NOT NULL,
                canvasHeight INTEGER NOT NULL,
                frameOnTop INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent())

        // Migrate booth_sessions ke schema baru
        db.execSQL("""
            CREATE TABLE booth_sessions_v4 (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                clientName TEXT NOT NULL DEFAULT '',
                templateId TEXT,
                enableCollage INTEGER NOT NULL DEFAULT 1,
                enableGif INTEGER NOT NULL DEFAULT 0,
                enableBoomerang INTEGER NOT NULL DEFAULT 0,
                enableSinglePhoto INTEGER NOT NULL DEFAULT 0,
                captureCount INTEGER NOT NULL,
                countdownSeconds INTEGER NOT NULL,
                layoutJson TEXT NOT NULL,
                frameOverlayJson TEXT,
                backgroundUri TEXT,
                canvasWidth INTEGER NOT NULL,
                canvasHeight INTEGER NOT NULL,
                frameOnTop INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent())

        // Copy data lama
        db.execSQL("""
            INSERT INTO booth_sessions_v4 (id, name, captureCount, countdownSeconds, layoutJson, frameOverlayJson, backgroundUri, canvasWidth, canvasHeight, frameOnTop)
            SELECT id, name, captureCount, countdownSeconds, layoutJson, frameOverlayJson, backgroundUri, canvasWidth, canvasHeight, frameOnTop
            FROM booth_sessions
        """.trimIndent())

        db.execSQL("DROP TABLE booth_sessions")
        db.execSQL("ALTER TABLE booth_sessions_v4 RENAME TO booth_sessions")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE media_items ADD COLUMN groupId TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE media_items ADD COLUMN isRawCapture INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [MediaItemEntity::class, PhotoTemplateEntity::class, BoothSessionEntity::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mediaItemDao(): MediaItemDao
    abstract fun photoTemplateDao(): PhotoTemplateDao
    abstract fun boothSessionDao(): BoothSessionDao
}
