package com.myschedule.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ScheduleDao {
    @Query("SELECT * FROM lessons ORDER BY dayOfWeek, startMinutes, id")
    abstract fun observeLessons(): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons ORDER BY dayOfWeek, startMinutes, id")
    abstract suspend fun getLessons(): List<Lesson>

    @Insert abstract suspend fun insert(lesson: Lesson): Long
    @Insert abstract suspend fun insertAll(lessons: List<Lesson>)
    @Update abstract suspend fun update(lesson: Lesson)
    @Update abstract suspend fun updateAll(lessons: List<Lesson>)
    @Delete abstract suspend fun delete(lesson: Lesson)

    @Query("DELETE FROM lessons WHERE dayOfWeek = :day")
    abstract suspend fun clearDay(day: Int)

    @Query("DELETE FROM lessons")
    abstract suspend fun clearLessons()

    @Query("SELECT * FROM bells ORDER BY number")
    abstract fun observeBells(): Flow<List<BellSlot>>

    @Query("SELECT * FROM bells ORDER BY number")
    abstract suspend fun getBells(): List<BellSlot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertBells(bells: List<BellSlot>)

    @Query("DELETE FROM bells")
    abstract suspend fun clearBells()

    @Transaction
    open suspend fun replaceBells(bells: List<BellSlot>) {
        clearBells()
        insertBells(bells)
    }

    @Transaction
    open suspend fun replaceDay(day: Int, lessons: List<Lesson>) {
        clearDay(day)
        insertAll(lessons)
    }

    @Transaction
    open suspend fun replaceAll(lessons: List<Lesson>, bells: List<BellSlot>) {
        clearLessons()
        clearBells()
        insertAll(lessons)
        insertBells(bells)
    }
}
