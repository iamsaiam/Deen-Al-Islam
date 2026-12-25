package com.aroet.deenalislam.managers;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import com.aroet.deenalislam.receivers.ZakatReminderReceiver;

import java.util.Calendar;

/**
 * ╔════════════════════════════════════════════════════════════════╗
 * ║         ZAKAT REMINDER MANAGER                                ║
 * ║  Manages reminders and notifications for Zakat obligations    ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class ZakatReminderManager {

    private final Context context;
    private final AlarmManager alarmManager;
    private final NotificationManager notificationManager;

    private static final String CHANNEL_ID = "zakat_reminders";
    private static final String CHANNEL_NAME = "Zakat Reminders";
    private static final int NOTIFICATION_ID = 1001;
    private static final int ALARM_REQUEST_CODE = 2001;

    /**
     * Constructor
     */
    public ZakatReminderManager(Context context) {
        this.context = context;
        this.alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        this.notificationManager = (NotificationManager) context.getSystemService(
                Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    // ═════════════════════════════════════════════════════════════
    // NOTIFICATION CHANNEL
    // ═════════════════════════════════════════════════════════════

    /**
     * Create notification channel for Android 8.0+
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Reminders for Zakat calculations and payments");
            channel.enableVibration(true);
            channel.enableLights(true);
            notificationManager.createNotificationChannel(channel);
        }
    }

    // ═════════════════════════════════════════════════════════════
    // REMINDER SCHEDULING
    // ═════════════════════════════════════════════════════════════

    /**
     * Schedule daily reminder at specific time
     */
    public void scheduleDailyReminder(int hourOfDay, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        // If time has passed today, schedule for tomorrow
        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        scheduleReminder(calendar.getTimeInMillis(), "Daily Zakat Reminder");
    }

    /**
     * Schedule weekly reminder
     */
    public void scheduleWeeklyReminder(int dayOfWeek, int hourOfDay, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek);
        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        // If time has passed this week, schedule for next week
        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.WEEK_OF_YEAR, 1);
        }

        scheduleReminder(calendar.getTimeInMillis(), "Weekly Zakat Reminder");
    }

    /**
     * Schedule reminder for specific date
     */
    public void scheduleReminderForDate(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(year, month - 1, day, hour, minute, 0);

        scheduleReminder(calendar.getTimeInMillis(), "Zakat Reminder");
    }

    /**
     * Schedule lunar year reminder (354 days)
     */
    public void scheduleLunarYearReminder(long startDate) {
        long lunarYearMs = (long) (354.36 * 24 * 60 * 60 * 1000);
        long reminderTime = startDate + lunarYearMs;

        scheduleReminder(reminderTime, "Your Zakat Year is Complete - Calculate Now!");
    }

    /**
     * Schedule reminder for X days from now
     */
    public void scheduleReminderInDays(int days, String title) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        calendar.set(Calendar.HOUR_OF_DAY, 9);
        calendar.set(Calendar.MINUTE, 0);

        scheduleReminder(calendar.getTimeInMillis(), title);
    }

    /**
     * Internal method to schedule reminder
     */
    private void scheduleReminder(long triggerAtMillis, String title) {
        Intent intent = new Intent(context, ZakatReminderReceiver.class);
        intent.setAction("com.aroet.deenalislam.zakat.REMINDER");
        intent.putExtra("title", title);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                    );
                } else {
                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                    );
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                );
            }
        }
    }

    // ═════════════════════════════════════════════════════════════
    // NOTIFICATIONS
    // ═════════════════════════════════════════════════════════════

    /**
     * Show immediate notification
     */
    public void showNotification(String title, String message) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(com.aroet.deenalislam.R.drawable.ic_notification_logo)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 500, 250, 500})
                .setLights(0xFF1A6B3C, 500, 500);

        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }

    /**
     * Show notification with action buttons
     */
    public void showNotificationWithActions(String title, String message,
                                            String action1Text, String action1Intent,
                                            String action2Text, String action2Intent) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(com.aroet.deenalislam.R.drawable.ic_notification_logo)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        // Add action buttons
        if (action1Text != null && !action1Text.isEmpty()) {
            Intent intent1 = new Intent(action1Intent);
            PendingIntent pendingIntent1 = PendingIntent.getActivity(
                    context, 0, intent1,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            builder.addAction(0, action1Text, pendingIntent1);
        }

        if (action2Text != null && !action2Text.isEmpty()) {
            Intent intent2 = new Intent(action2Intent);
            PendingIntent pendingIntent2 = PendingIntent.getActivity(
                    context, 1, intent2,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            builder.addAction(0, action2Text, pendingIntent2);
        }

        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }

    /**
     * Show big text notification
     */
    public void showBigTextNotification(String title, String message, String bigText) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(com.aroet.deenalislam.R.drawable.ic_notification_logo)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(bigText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }

    // ═════════════════════════════════════════════════════════════
    // CANCEL REMINDERS
    // ═════════════════════════════════════════════════════════════

    /**
     * Cancel all scheduled reminders
     */
    public void cancelAllReminders() {
        Intent intent = new Intent(context, ZakatReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    /**
     * Dismiss notification
     */
    public void dismissNotification() {
        notificationManager.cancel(NOTIFICATION_ID);
    }

    // ═════════════════════════════════════════════════════════════
    // PRESET REMINDERS
    // ═════════════════════════════════════════════════════════════

    /**
     * Set reminder for Ramadan (Islamic month)
     */
    public void setRamadanReminder() {
        scheduleReminderInDays(30, "Ramadan Zakat Reminder - Calculate your Zakat");
    }

    /**
     * Set reminder for Eid
     */
    public void setEidReminder() {
        scheduleReminderInDays(30, "Eid is coming - Ensure your Zakat is paid");
    }

    /**
     * Set reminder for Islamic New Year
     */
    public void setNewYearReminder() {
        scheduleReminderInDays(365, "Islamic New Year - Review your Zakat obligations");
    }

    /**
     * Set monthly reminder
     */
    public void setMonthlyReminder() {
        scheduleDailyReminder(9, 0); // 9:00 AM daily
    }

    /**
     * Set weekly reminder (Friday)
     */
    public void setWeeklyReminder() {
        scheduleWeeklyReminder(Calendar.FRIDAY, 9, 0); // Friday 9:00 AM
    }
}
