package com.aroet.deenalislam.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "habits")
public class Habit {
    @PrimaryKey(autoGenerate = true)
    private long id;
    
    private String name;
    private String description;
    private String category; // Salah, Quran, Dhikr, Character, etc.
    private String type;     // BOOLEAN, COUNTER, DURATION
    private int targetValue; // e.g., 1 for boolean, 100 for counter, 20 for duration (minutes)
    private String icon;     // Drawable resource name or enum
    private String reminderTime; // HH:mm format
    private boolean isActive;
    private String frequency; // DAILY, WEEKLY, CUSTOM
    private long createdAt;

    public Habit(String name, String description, String category, String type, int targetValue, String icon, String reminderTime, String frequency) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.type = type;
        this.targetValue = targetValue;
        this.icon = icon;
        this.reminderTime = reminderTime;
        this.isActive = true;
        this.frequency = frequency;
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public int getTargetValue() { return targetValue; }
    public void setTargetValue(int targetValue) { this.targetValue = targetValue; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getReminderTime() { return reminderTime; }
    public void setReminderTime(String reminderTime) { this.reminderTime = reminderTime; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
