package com.moc.calendar.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE isDeleted = 0 ORDER BY updatedAtMillis DESC")
    fun observeAllEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE isDeleted = 0 ORDER BY updatedAtMillis DESC")
    suspend fun getAllEventsOnce(): List<EventEntity>

    @Query("SELECT * FROM events ORDER BY updatedAtMillis DESC")
    suspend fun getAllEventsIncludingDeletedOnce(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EventEntity?

    @Query("SELECT * FROM events WHERE syncPending = 1 AND isDeleted = 0")
    suspend fun getPendingSyncEvents(): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EventEntity): Long

    @Update
    suspend fun update(entity: EventEntity)

    @Delete
    suspend fun delete(entity: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE events SET isDeleted = 1, updatedAtMillis = :now WHERE id = :id")
    suspend fun softDeleteById(id: Long, now: Long)

    @Query("UPDATE events SET isDeleted = 0, updatedAtMillis = :now WHERE id = :id")
    suspend fun restoreById(id: Long, now: Long)

    @Query("UPDATE events SET acknowledgedAtMillis = :ackMillis WHERE id = :id")
    suspend fun markAcknowledged(id: Long, ackMillis: Long)

    @Query("UPDATE events SET syncPending = 0, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: Long, remoteId: String)

    @Query("SELECT COUNT(*) FROM events WHERE isDeleted = 0")
    suspend fun count(): Int
}

@Dao
interface HolidayDao {
    @Query("SELECT * FROM cached_holidays WHERE countryCode = :countryCode AND year = :year ORDER BY dateIso ASC")
    fun observeHolidays(countryCode: String, year: Int): Flow<List<CachedHolidayEntity>>

    @Query("SELECT * FROM cached_holidays WHERE countryCode = :countryCode AND year = :year ORDER BY dateIso ASC")
    suspend fun getHolidaysOnce(countryCode: String, year: Int): List<CachedHolidayEntity>

    @Query("SELECT * FROM cached_holiday_years WHERE countryCode = :countryCode AND year = :year LIMIT 1")
    suspend fun getYearCacheMeta(countryCode: String, year: Int): CachedHolidayYearEntity?

    @Query("SELECT DISTINCT countryCode || ':' || year FROM cached_holiday_years")
    fun observeCachedKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidays(items: List<CachedHolidayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertYearMeta(meta: CachedHolidayYearEntity)

    @Query("DELETE FROM cached_holidays WHERE countryCode = :countryCode AND year = :year")
    suspend fun deleteForCountryYear(countryCode: String, year: Int)

    @Transaction
    suspend fun replaceHolidaysForCountryYear(
        countryCode: String,
        year: Int,
        items: List<CachedHolidayEntity>,
        meta: CachedHolidayYearEntity
    ) {
        deleteForCountryYear(countryCode, year)
        if (items.isNotEmpty()) {
            insertHolidays(items)
        }
        upsertYearMeta(meta)
    }
}

@Dao
interface CounterDao {
    @Query("SELECT * FROM counters ORDER BY isPinnedWidget DESC, id DESC")
    fun observeAll(): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters ORDER BY isPinnedWidget DESC, id DESC")
    suspend fun getAllOnce(): List<CounterEntity>

    @Query("SELECT * FROM counters WHERE isPinnedWidget = 1 LIMIT 1")
    suspend fun getPinnedCounter(): CounterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CounterEntity): Long

    @Query("UPDATE counters SET isPinnedWidget = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setPinned(id: Long)

    @Query("DELETE FROM counters WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habit_definitions ORDER BY id ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_definitions ORDER BY id ASC")
    suspend fun getHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habit_checkins WHERE dateIso LIKE :monthPrefix || '%'")
    fun observeCheckinsForMonth(monthPrefix: String): Flow<List<HabitCheckinEntity>>

    @Query("SELECT * FROM habit_checkins")
    suspend fun getAllCheckinsOnce(): List<HabitCheckinEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Query("DELETE FROM habit_definitions WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckin(checkin: HabitCheckinEntity)

    @Query("DELETE FROM habit_checkins WHERE habitId = :habitId AND dateIso = :dateIso")
    suspend fun deleteCheckin(habitId: Long, dateIso: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM daily_notes ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<DailyNoteEntity>>

    @Query("SELECT * FROM daily_notes ORDER BY dateIso DESC")
    suspend fun getAllOnce(): List<DailyNoteEntity>

    @Query("SELECT * FROM daily_notes WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): DailyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: DailyNoteEntity)

    @Query("DELETE FROM daily_notes WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)
}

@Dao
interface FutureLetterDao {
    @Query("SELECT * FROM letters_to_future ORDER BY openOnDateIso ASC")
    fun observeAll(): Flow<List<FutureLetterEntity>>

    @Query("SELECT * FROM letters_to_future ORDER BY openOnDateIso ASC")
    suspend fun getAllOnce(): List<FutureLetterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(letter: FutureLetterEntity): Long

    @Query("UPDATE letters_to_future SET openedAtMillis = :now WHERE id = :id")
    suspend fun markOpened(id: Long, now: Long)

    @Query("DELETE FROM letters_to_future WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ComparePresetDao {
    @Query("SELECT * FROM country_compare_presets ORDER BY id DESC")
    fun observeAll(): Flow<List<ComparePresetEntity>>

    @Query("SELECT * FROM country_compare_presets ORDER BY id DESC")
    suspend fun getAllOnce(): List<ComparePresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: ComparePresetEntity): Long

    @Query("DELETE FROM country_compare_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
