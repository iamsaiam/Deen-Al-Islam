package com.aroet.deenalislam.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.aroet.deenalislam.managers.PrayerAlarmManager;
import com.aroet.deenalislam.utils.NotificationHelper;

public class PrayerReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        
        String action = intent.getAction();
        Log.d("PrayerReminderReceiver", "Received action: " + action);

        if ("com.aroet.deenalislam.PRAYER_ALARM".equals(action)) {
            String prayerName = intent.getStringExtra("prayer_name");
            long scheduledTime = intent.getLongExtra("scheduled_time", 0);
            
            if (isAlarmValid(prayerName, scheduledTime)) {
                NotificationHelper.sendPrayerNotification(context, prayerName);
            } else {
                Log.w("PrayerReminderReceiver", "Skipping stale alarm for " + prayerName);
            }
            
            // Schedule next set of alarms
            new PrayerAlarmManager(context).scheduleNextAlarm();
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action) || 
                   Intent.ACTION_TIMEZONE_CHANGED.equals(action) ||
                   Intent.ACTION_TIME_CHANGED.equals(action) ||
                   Intent.ACTION_DATE_CHANGED.equals(action) ||
                   Intent.ACTION_LOCALE_CHANGED.equals(action)) {
            
            Log.i("PrayerReminderReceiver", "System event triggered reschedule.");
            new PrayerAlarmManager(context).scheduleNextAlarm();
        }
    }

    /** Validates the fired alarm timestamp while allowing Doze delivery delays. */
    private boolean isAlarmValid(String prayerName, long scheduledTime) {
        if (prayerName == null || scheduledTime <= 0) return false;
        long now = System.currentTimeMillis();
        // Alarms may be delayed by Doze. Validate against the actual scheduled
        // instant rather than recomputing with the device timezone, which can
        // differ from the prayer location's timezone.
        return scheduledTime <= now + 2 * 60 * 1000L
                && now - scheduledTime <= 30 * 60 * 1000L;
    }
}
