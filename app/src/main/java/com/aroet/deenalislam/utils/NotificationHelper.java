package com.aroet.deenalislam.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.aroet.deenalislam.MainActivity;
import com.aroet.deenalislam.R;

/**
 * Centralized Notification Helper for Deen Al Islam.
 * Manages notification channels and deterministic IDs.
 */
public class NotificationHelper {

    public static final String CHANNEL_PRAYER = "prayer_reminders";
    public static final String CHANNEL_GENERAL = "general_notifications";

    public static final int ID_FAJR = 1001;
    public static final int ID_DHUHR = 1002;
    public static final int ID_ASR = 1003;
    public static final int ID_MAGHRIB = 1004;
    public static final int ID_ISHA = 1005;
    public static final int ID_FCM = 2001;

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            // 1. Prayer Reminders Channel
            NotificationChannel prayerChannel = new NotificationChannel(
                    CHANNEL_PRAYER,
                    "Prayer Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            prayerChannel.setDescription("Notifications for daily prayer times.");
            prayerChannel.enableVibration(true);
            
            // 2. General Notifications Channel
            NotificationChannel generalChannel = new NotificationChannel(
                    CHANNEL_GENERAL,
                    "General Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            generalChannel.setDescription("Updates and general information.");

            nm.createNotificationChannel(prayerChannel);
            nm.createNotificationChannel(generalChannel);
        }
    }

    public static void sendPrayerNotification(Context context, String prayerName) {
        createNotificationChannels(context);
        
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, getPrayerId(prayerName), intent, 
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_PRAYER)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setLargeIcon(BitmapFactory.decodeResource(context.getResources(), R.mipmap.ic_launcher))
                .setContentTitle("Prayer Time: " + prayerName)
                .setContentText("It's time for " + prayerName + ". Let's perform Salah.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        nm.notify(getPrayerId(prayerName), builder.build());
    }

    public static void sendFCMNotification(Context context, String title, String body) {
        createNotificationChannels(context);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, ID_FCM, intent, 
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_GENERAL)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setLargeIcon(BitmapFactory.decodeResource(context.getResources(), R.mipmap.ic_launcher))
                .setContentTitle(title != null ? title : "Deen Al Islam")
                .setContentText(body != null ? body : "New update available")
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        nm.notify(ID_FCM, builder.build());
    }

    public static int getPrayerId(String name) {
        if (name == null) return 1000;
        switch (name) {
            case "Fajr": return ID_FAJR;
            case "Dhuhr": return ID_DHUHR;
            case "Asr": return ID_ASR;
            case "Maghrib": return ID_MAGHRIB;
            case "Isha": return ID_ISHA;
            default: return 1000;
        }
    }
}
