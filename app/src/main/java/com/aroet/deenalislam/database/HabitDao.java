package com.aroet.deenalislam.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface HabitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertHabit(Habit habit);

    @Update
    void updateHabit(Habit habit);

    @Delete
    void deleteHabit(Habit habit);

    @Query("SELECT * FROM habits WHERE isActive = 1")
    List<Habit> getAllActiveHabits();

    @Query("SELECT * FROM habits WHERE id = :id")
    Habit getHabitById(long id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertLog(HabitLog log);

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date LIMIT 1")
    HabitLog getLogForDate(long habitId, long date);

    @Query("SELECT * FROM habit_logs WHERE date = :date")
    List<HabitLog> getLogsForDate(long date);

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY date DESC")
    List<HabitLog> getLogsForHabit(long habitId);
}
