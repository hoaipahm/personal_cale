package com.moc.calendar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        EventEntity::class,
        CachedHolidayEntity::class,
        CachedHolidayYearEntity::class,
        CounterEntity::class,
        HabitEntity::class,
        HabitCheckinEntity::class,
        DailyNoteEntity::class,
        FutureLetterEntity::class,
        ComparePresetEntity::class
    ],
    version = MocDatabase.SCHEMA_VERSION,
    exportSchema = true
)
abstract class MocDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun holidayDao(): HolidayDao
    abstract fun counterDao(): CounterDao
    abstract fun habitDao(): HabitDao
    abstract fun noteDao(): NoteDao
    abstract fun futureLetterDao(): FutureLetterDao
    abstract fun comparePresetDao(): ComparePresetDao

    companion object {
        const val DB_NAME = "moc_calendar.db"
        const val SCHEMA_VERSION = 2

        /**
         * Non-destructive migration from v1 to v2 preserving all existing user events and holiday caches.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN eventType TEXT NOT NULL DEFAULT 'CUSTOM'")
                db.execSQL("ALTER TABLE events ADD COLUMN customRepeatDays INTEGER")
                db.execSQL("ALTER TABLE events ADD COLUMN remind1MonthBefore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE events ADD COLUMN customTimeMinutes INTEGER")
                db.execSQL("ALTER TABLE events ADD COLUMN attachmentUrisJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE events ADD COLUMN giftLogJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE events ADD COLUMN recipientEmailsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE events ADD COLUMN customMotifName TEXT")
                db.execSQL("ALTER TABLE events ADD COLUMN acknowledgedAtMillis INTEGER")
                db.execSQL("ALTER TABLE events ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS counters (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        anchorDateIso TEXT NOT NULL,
                        calendarType TEXT NOT NULL,
                        isCountUp INTEGER NOT NULL,
                        displayMode TEXT NOT NULL,
                        isPinnedWidget INTEGER NOT NULL,
                        customMilestonesCsv TEXT NOT NULL,
                        linkedEventId INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS habit_definitions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS habit_checkins (
                        habitId INTEGER NOT NULL,
                        dateIso TEXT NOT NULL,
                        completedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(habitId, dateIso)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_notes (
                        dateIso TEXT NOT NULL PRIMARY KEY,
                        content TEXT NOT NULL,
                        photoUri TEXT,
                        voiceNotePath TEXT,
                        linkUrl TEXT,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS letters_to_future (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        recipientName TEXT NOT NULL,
                        createdDateIso TEXT NOT NULL,
                        openOnDateIso TEXT NOT NULL,
                        openedAtMillis INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS country_compare_presets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        countryCodesCsv TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: MocDatabase? = null

        fun getInstance(context: Context): MocDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): MocDatabase {
            DatabaseBackupManager.backupBeforeMigrateIfNeeded(
                context = context,
                dbName = DB_NAME,
                targetVersion = SCHEMA_VERSION
            )
            return Room.databaseBuilder(
                context.applicationContext,
                MocDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
