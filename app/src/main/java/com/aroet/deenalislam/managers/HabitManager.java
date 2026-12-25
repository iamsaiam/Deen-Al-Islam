package com.aroet.deenalislam.managers;

import android.content.Context;
import com.aroet.deenalislam.database.Habit;
import com.aroet.deenalislam.database.HabitDao;
import com.aroet.deenalislam.database.HabitDatabase;
import com.aroet.deenalislam.database.HabitLog;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HabitManager {
    private static HabitManager instance;
    private final HabitDao habitDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private HabitManager(Context context) {
        habitDao = HabitDatabase.getInstance(context).habitDao();
        prepopulateDefaultHabits();
    }

    public static synchronized HabitManager getInstance(Context context) {
        if (instance == null) {
            instance = new HabitManager(context);
        }
        return instance;
    }

    private void prepopulateDefaultHabits() {
        executor.execute(() -> {
            if (habitDao.getAllActiveHabits().isEmpty()) {
                habitDao.insertHabit(new Habit("5 Times Prayer", "Maintain your daily fardh salah", "Salah", "BOOLEAN", 1, "ic_namaz_v2", "00:00", "DAILY"));
                habitDao.insertHabit(new Habit("Read Quran", "Spend at least 10 minutes reading Quran", "Quran", "DURATION", 10, "ic_quran", "07:00", "DAILY"));
                habitDao.insertHabit(new Habit("Morning Azkar", "Recite authentic morning supplications", "Dhikr", "BOOLEAN", 1, "ic_dhikr_dua", "06:00", "DAILY"));
                habitDao.insertHabit(new Habit("Evening Azkar", "Recite authentic evening supplications", "Dhikr", "BOOLEAN", 1, "ic_dhikr_dua", "17:00", "DAILY"));
                habitDao.insertHabit(new Habit("Istighfar", "Recite Astaghfirullah 100 times", "Dhikr", "COUNTER", 100, "ic_tasbih", "00:00", "DAILY"));
            }
        });
    }

    public void logHabit(long habitId, int value, boolean isCompleted, Runnable onComplete) {
        executor.execute(() -> {
            long today = getTodayTimestamp();
            HabitLog log = habitDao.getLogForDate(habitId, today);
            if (log == null) {
                log = new HabitLog(habitId, today, value, isCompleted);
            } else {
                log.setValue(value);
                log.setCompleted(isCompleted);
                log.setUpdatedAt(System.currentTimeMillis());
            }
            habitDao.insertLog(log);
            if (onComplete != null) onComplete.run();
        });
    }

    public void getProgressForToday(OnProgressListener listener) {
        executor.execute(() -> {
            long today = getTodayTimestamp();
            List<Habit> activeHabits = habitDao.getAllActiveHabits();
            List<HabitLog> logs = habitDao.getLogsForDate(today);

            int total = activeHabits.size();
            int completed = 0;
            for (HabitLog log : logs) {
                if (log.isCompleted()) completed++;
            }
            
            int percentage = total > 0 ? (completed * 100 / total) : 0;
            listener.onProgress(completed, total, percentage);
        });
    }

    public void getHabitStreak(long habitId, OnStreakListener listener) {
        executor.execute(() -> {
            List<HabitLog> logs = habitDao.getLogsForHabit(habitId);
            int currentStreak = 0;
            long lastDate = getTodayTimestamp();
            
            // If today is not completed, start checking from yesterday
            boolean todayCompleted = false;
            if (!logs.isEmpty() && logs.get(0).getDate() == lastDate) {
                if (logs.get(0).isCompleted()) {
                    currentStreak++;
                    todayCompleted = true;
                }
            }
            
            long checkDate = lastDate - (24 * 60 * 60 * 1000);
            for (int i = (todayCompleted ? 1 : 0); i < logs.size(); i++) {
                HabitLog log = logs.get(i);
                if (log.getDate() == checkDate && log.isCompleted()) {
                    currentStreak++;
                    checkDate -= (24 * 60 * 60 * 1000);
                } else if (log.getDate() < checkDate) {
                    break;
                }
            }
            listener.onStreak(currentStreak);
        });
    }

    public long getTodayTimestamp() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public interface OnProgressListener {
        void onProgress(int completed, int total, int percentage);
    }

    public interface OnStreakListener {
        void onStreak(int streak);
    }
}
