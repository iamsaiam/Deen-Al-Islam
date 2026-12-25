package com.aroet.deenalislam.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.Index;

@Entity(tableName = "habit_logs", indices = {@Index(value = {"habitId", "date"}, unique = true)})
public class HabitLog {
    @PrimaryKey(autoGenerate = true)
    private long id;
    
    private long habitId;
    private long date; // Normalized timestamp (e.g., midnight UTC)
    private int value; // Current progress value
    private boolean isCompleted;
    private long updatedAt;

    public HabitLog(long habitId, long date, int value, boolean isCompleted) {
        this.habitId = habitId;
        this.date = date;
        this.value = value;
        this.isCompleted = isCompleted;
        this.updatedAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getHabitId() { return habitId; }
    public void setHabitId(long habitId) { this.habitId = habitId; }
    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }
    public int getValue() { return value; }
    public void setValue(int value) { this.value = value; }
    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
