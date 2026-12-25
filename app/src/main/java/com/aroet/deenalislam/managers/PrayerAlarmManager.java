package com.aroet.deenalislam.managers;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import com.aroet.deenalislam.receivers.PrayerReminderReceiver;
import com.aroet.deenalislam.utils.PrayerApiHelper;
import com.aroet.deenalislam.utils.PrayerTimeHelper;
import org.json.JSONObject;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class PrayerAlarmManager {
    private final Context context;
    private final SharedPreferences prefs;

    private static final int ID_FAJR = 1001;
    private static final int ID_DHUHR = 1002;
    private static final int ID_ASR = 1003;
    private static final int ID_MAGHRIB = 1004;
    private static final int ID_ISHA = 1005;

    public PrayerAlarmManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    public void scheduleNextAlarm() {
        if (!prefs.getBoolean("prayer_reminder", true)) {
            cancelAllAlarms();
            return;
        }

        AppLocationManager locManager = AppLocationManager.getInstance(context);
        android.location.Location location = locManager.getCachedLocation();
        
        if (location == null) {
            Log.w("PrayerAlarmManager", "No cached location found. Cannot schedule prayer alarms.");
            return;
        }

        double lat = location.getLatitude();
        double lon = location.getLongitude();
        int method = prefs.getInt("calculation_method", -1);
        if (method == -1) method = PrayerTimeHelper.getHeuristicMethod(lat, lon);
        final int selectedMethod = method;

        // Create alarms immediately from the local calculation. This is
        // synchronous and keeps reboot/time-change broadcasts from returning
        // before any alarms exist; online timings can refine them afterward.
        scheduleOffline(lat, lon, selectedMethod);

        if (isNetworkAvailable()) {
            new Thread(() -> {
                try {
                    JSONObject todayResponse = PrayerApiHelper.fetchTimings(lat, lon, selectedMethod, new Date());
                    JSONObject times = todayResponse.getJSONObject("data").getJSONObject("timings");
                    JSONObject meta = todayResponse.getJSONObject("data").optJSONObject("meta");
                    String timezone = meta == null ? "" : meta.optString("timezone", "");

                    Calendar tomorrow = Calendar.getInstance();
                    tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                    JSONObject nextResponse = PrayerApiHelper.fetchTimings(lat, lon, selectedMethod, tomorrow.getTime());
                    JSONObject nextDayTimes = nextResponse.getJSONObject("data").getJSONObject("timings");
                    scheduleAlarms(times, nextDayTimes, timezone);
                } catch (Exception e) {
                    Log.w("PrayerAlarmManager", "Online timing unavailable; using offline calculation", e);
                    scheduleOffline(lat, lon, selectedMethod);
                }
            }).start();
        } else {
            scheduleOffline(lat, lon, method);
        }
    }

    private void scheduleOffline(double lat, double lon, int method) {
        try {
            JSONObject times = PrayerTimeHelper.getOfflinePrayerTimes(lat, lon, method);
            Calendar tomorrow = Calendar.getInstance();
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            JSONObject nextDayTimes = PrayerTimeHelper.getOfflinePrayerTimes(lat, lon, method, tomorrow.getTime());
            scheduleAlarms(times, nextDayTimes, "");
        } catch (Exception e) {
            Log.e("PrayerAlarmManager", "Error scheduling offline alarms", e);
        }
    }

    private void scheduleAlarms(JSONObject times, JSONObject nextDayTimes, String timezone) throws Exception {
        if (times == null || nextDayTimes == null) return;

        String[] prayerNames = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
        long now = System.currentTimeMillis();
        String todayStr = dateKey(new Date(), timezone);

        for (String name : prayerNames) {
            String timeStr = times.getString(name);
            long timeMs = ms(todayStr, timeStr, timezone);
            if (timeMs > now + 1000) setAlarm(timeMs, name);
            else cancelAlarm(name);
        }

        Calendar tomorrow = timezone == null || timezone.isEmpty()
                ? Calendar.getInstance()
                : Calendar.getInstance(java.util.TimeZone.getTimeZone(timezone));
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        String tomorrowStr = dateKey(tomorrow.getTime(), timezone);
        long fajrMsTomorrow = ms(tomorrowStr, nextDayTimes.getString("Fajr"), timezone);
        setAlarm(fajrMsTomorrow, "Fajr");
    }

    private long ms(String date, String timeStr, String timezone) throws Exception {
        String cleanTime = timeStr.contains(" ") ? timeStr.split(" ")[0] : timeStr;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH);
        if (timezone != null && !timezone.isEmpty()) {
            sdf.setTimeZone(java.util.TimeZone.getTimeZone(timezone));
        }
        return sdf.parse(date + " " + cleanTime).getTime();
    }

    private String dateKey(Date date, String timezone) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        if (timezone != null && !timezone.isEmpty()) {
            formatter.setTimeZone(java.util.TimeZone.getTimeZone(timezone));
        }
        return formatter.format(date);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private int getRequestCode(String prayerName) {
        switch (prayerName) {
            case "Fajr": return ID_FAJR;
            case "Dhuhr": return ID_DHUHR;
            case "Asr": return ID_ASR;
            case "Maghrib": return ID_MAGHRIB;
            case "Isha": return ID_ISHA;
            default: return 1000;
        }
    }

    private void cancelAlarm(String prayerName) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        
        Intent intent = new Intent(context, PrayerReminderReceiver.class);
        intent.setAction("com.aroet.deenalislam.PRAYER_ALARM");
        int requestCode = getRequestCode(prayerName);
        PendingIntent pi = PendingIntent.getBroadcast(context, requestCode, intent, 
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    private void setAlarm(long timeMs, String prayerName) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        // Check exact alarm permission for Android 12+
        boolean canScheduleExact = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            canScheduleExact = am.canScheduleExactAlarms();
        }

        Intent intent = new Intent(context, PrayerReminderReceiver.class);
        intent.setAction("com.aroet.deenalislam.PRAYER_ALARM");
        intent.putExtra("prayer_name", prayerName);
        intent.putExtra("scheduled_time", timeMs); // For stale alarm detection

        int requestCode = getRequestCode(prayerName);
        
        // Cancel any existing alarm for this specific prayer to avoid stacking
        PendingIntent existingPi = PendingIntent.getBroadcast(context, requestCode, intent, 
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (existingPi != null) {
            am.cancel(existingPi);
            existingPi.cancel();
        }

        PendingIntent pi = PendingIntent.getBroadcast(context, requestCode, intent, 
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        try {
            if (canScheduleExact) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, timeMs, pi);
                }
            } else {
                // Fallback to inexact if permission not granted
                am.set(AlarmManager.RTC_WAKEUP, timeMs, pi);
                Log.w("PrayerAlarmManager", "Exact alarm permission not granted, using inexact alarm.");
            }
        } catch (SecurityException e) {
            Log.e("PrayerAlarmManager", "SecurityException setting alarm", e);
            // Fallback to inexact
            am.set(AlarmManager.RTC_WAKEUP, timeMs, pi);
        }
    }

    public void cancelAllAlarms() {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        String[] prayerNames = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
        for (String name : prayerNames) {
            Intent intent = new Intent(context, PrayerReminderReceiver.class);
            intent.setAction("com.aroet.deenalislam.PRAYER_ALARM");
            int requestCode = getRequestCode(name);
            PendingIntent pi = PendingIntent.getBroadcast(context, requestCode, intent, 
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }
}
