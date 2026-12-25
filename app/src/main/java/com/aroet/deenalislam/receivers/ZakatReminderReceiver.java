package com.aroet.deenalislam.receivers;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.aroet.deenalislam.managers.ZakatReminderManager;

/**
 * ╔════════════════════════════════════════════════════════════════╗
 * ║         ZAKAT REMINDER RECEIVER                               ║
 * ║  Handles alarm broadcasts and triggers notifications         ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class ZakatReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();

        if ("com.aroet.deenalislam.zakat.REMINDER".equals(action)) {
            handleReminderAlarm(context, intent);
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            // Reschedule reminders after device restart
            handleBootCompleted(context);
        }
    }

    /**
     * Handle reminder alarm
     */
    private void handleReminderAlarm(Context context, Intent intent) {
        String title = intent.getStringExtra("title");
        if (title == null) {
            title = "Zakat Reminder";
        }

        String message = "Time to calculate your Zakat obligation";

        ZakatReminderManager reminderManager = new ZakatReminderManager(context);
        reminderManager.showNotification(title, message);
    }

    /**
     * Handle device boot - reschedule reminders
     */
    private void handleBootCompleted(Context context) {
        // Reschedule all reminders after device restart
        ZakatReminderManager reminderManager = new ZakatReminderManager(context);
        reminderManager.setWeeklyReminder();
    }
}