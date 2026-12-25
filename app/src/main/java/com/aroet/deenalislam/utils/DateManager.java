package com.aroet.deenalislam.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateManager {

    // হিজরি মাসের নামগুলো (নতুন যোগ করা হয়েছে ক্যালেন্ডারের জন্য)
    private static final String[] hijriMonthsEn = {
            "Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani",
            "Jumada al-ula", "Jumada al-akhira", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    };

    // ================= CALLBACK =================
    public interface HijriCallback {
        void onSuccess(String date);

        void onError(String error);
    }

    // ================= ASYNC HIJRI (NEW FIX) =================
    public static void getHijriDateAsync(Context context, HijriCallback callback) {
        if (context == null || callback == null) return;
        final Context appContext = context.getApplicationContext();
        final String today = new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(new Date());
        new Thread(() -> {
            try {
                String cache = getCache(appContext, "hijri");
                String cacheDate = getCache(appContext, "hijri_date");

                if (!TextUtils.isEmpty(cache) && today.equals(cacheDate)) {
                    postSuccess(callback, cache);
                    return;
                }

                String api = fetchHijriFromApi();

                if (!TextUtils.isEmpty(api) && !api.equals("Loading...")) {
                    saveCache(appContext, "hijri", api);
                    saveCache(appContext, "hijri_date", today);
                    postSuccess(callback, api);
                } else {
                    postError(callback, "Failed to load Hijri date");
                }

            } catch (Exception e) {
                postError(callback, e.getMessage());
            }
        }).start();
    }

    private static void postSuccess(HijriCallback callback, String data) {
        new Handler(Looper.getMainLooper()).post(() ->
                callback.onSuccess(data)
        );
    }

    private static void postError(HijriCallback callback, String error) {
        new Handler(Looper.getMainLooper()).post(() ->
                callback.onError(error)
        );
    }

    // ================= ENGLISH DATE =================
    public static String getEnglishDate() {
        return new SimpleDateFormat(
                "EEEE, MMMM d, yyyy",
                Locale.ENGLISH
        ).format(new Date());
    }

    // ================= BANGLA DATE =================
    public static String getBanglaDate() {

        Date date = new Date();

        String weekDay = new SimpleDateFormat("EEEE", Locale.ENGLISH).format(date);
        String engMonth = new SimpleDateFormat("MMMM", Locale.ENGLISH).format(date);
        String day = new SimpleDateFormat("d", Locale.ENGLISH).format(date);
        String year = new SimpleDateFormat("yyyy", Locale.ENGLISH).format(date);

        int currentDay = Integer.parseInt(day);
        int banglaYear = Integer.parseInt(year) - 593;

        if (engMonth.equals("January") || engMonth.equals("February") || engMonth.equals("March") ||
                (engMonth.equals("April") && currentDay < 14)) {
            banglaYear--;
        }

        return getBanglaWeekDay(weekDay) + ", " +
                getGregorianMonthInBangla(engMonth) + " " +
                convertNumber(day) + " • " +
                convertNumber(calculateBanglaDay(currentDay)) + " " +
                getBanglaMonth(engMonth) + ", " +
                convertNumber(String.valueOf(banglaYear));
    }

    // ================= HIJRI API =================
    private static String fetchHijriFromApi() {

        HttpURLConnection conn = null;

        try {
            String today = new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)
                    .format(new Date());

            URL url = new URL("https://api.aladhan.com/v1/gToH?date=" + today);

            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream())
            );

            StringBuilder sb = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }

            JSONObject root = new JSONObject(sb.toString());
            JSONObject hijri = root.getJSONObject("data").getJSONObject("hijri");

            String day = hijri.optString("day", "1");
            String month = hijri.getJSONObject("month").optString("en", "Shawwal");
            String year = hijri.optString("year", "1447");

            return day + " " + month + ", " + year + " AH";

        } catch (Exception e) {
            e.printStackTrace();
            return "Loading...";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    // ================= NUMBER CONVERTER =================
    public static String convertNumber(String num) {
        return num.replace("0", "০")
                .replace("1", "১")
                .replace("2", "২")
                .replace("3", "৩")
                .replace("4", "৪")
                .replace("5", "৫")
                .replace("6", "৬")
                .replace("7", "৭")
                .replace("8", "৮")
                .replace("9", "৯");
    }

    // ================= CACHE =================
    private static void saveCache(Context context, String key, String value) {
        SharedPreferences pref = context.getSharedPreferences("date_cache", Context.MODE_PRIVATE);
        pref.edit().putString(key, value).apply();
    }

    private static String getCache(Context context, String key) {
        SharedPreferences pref = context.getSharedPreferences("date_cache", Context.MODE_PRIVATE);
        return pref.getString(key, "");
    }

    // ================= WEEKDAY =================
    private static String getBanglaWeekDay(String day) {
        switch (day) {
            case "Sunday":
                return "রবিবার";
            case "Monday":
                return "সোমবার";
            case "Tuesday":
                return "মঙ্গলবার";
            case "Wednesday":
                return "বুধবার";
            case "Thursday":
                return "বৃহস্পতিবার";
            case "Friday":
                return "শুক্রবার";
            case "Saturday":
                return "শনিবার";
            default:
                return day;
        }
    }

    // ================= MONTH =================
    private static String getGregorianMonthInBangla(String month) {
        switch (month) {
            case "January":
                return "জানুয়ারি";
            case "February":
                return "ফেব্রুয়ারি";
            case "March":
                return "মার্চ";
            case "April":
                return "এপ্রিল";
            case "May":
                return "মে";
            case "June":
                return "জুন";
            case "July":
                return "জুলাই";
            case "August":
                return "আগস্ট";
            case "September":
                return "সেপ্টেম্বর";
            case "October":
                return "অক্টোবর";
            case "November":
                return "নভেম্বর";
            case "December":
                return "ডিসেম্বর";
            default:
                return month;
        }
    }

    private static String calculateBanglaDay(int day) {
        return String.valueOf((day >= 14) ? (day - 13) : (day + 17));
    }

    private static String getBanglaMonth(String engMonth) {
        switch (engMonth) {
            case "January":
                return "পৌষ";
            case "February":
                return "মাঘ";
            case "March":
                return "ফাল্গুন";
            case "April":
                return "বৈশাখ";
            case "May":
                return "জ্যৈষ্ঠ";
            case "June":
                return "আষাঢ়";
            case "July":
                return "শ্রাবণ";
            case "August":
                return "ভাদ্র";
            case "September":
                return "আশ্বিন";
            case "October":
                return "কার্তিক";
            case "November":
                return "অগ্রহায়ণ";
            case "December":
                return "পৌষ";
            default:
                return engMonth;
        }
    }

    // =============================================================
    // ============= NEW CODE ADDED FOR CALENDAR ACTIVITY ==========
    // =============================================================
    // ============= NEW CODE ADDED FOR CALENDAR ACTIVITY ==========
    // =============================================================

    // অফলাইন হিজরি তারিখ ক্যালকুলেশন (বড় গ্রিডের জন্য শুধু দিন)
    public static String getHijriDayOnly(Calendar cal) {
        return String.valueOf(calculateHijri(cal)[0]);
    }

    // অফলাইন হিজরি মাসের নাম বের করা
    public static String getHijriMonthName(Calendar cal) {
        int monthIndex = (int) calculateHijri(cal)[1] - 1;
        if (monthIndex < 0) monthIndex = 0;
        if (monthIndex > 11) monthIndex = 11;
        return hijriMonthsEn[monthIndex];
    }

    // অফলাইন হিজরি বছর বের করা (এটি নতুন যোগ করা হয়েছে)
    public static String getHijriYear(Calendar cal) {
        return String.valueOf(calculateHijri(cal)[2]);
    }

    // কোর ক্যালকুলেশন মেথড (একসাথে দিন, মাস, বছর বের করার জন্য)
    private static long[] calculateHijri(Calendar cal) {
        long jd = getJulianDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
        long l = jd - 1948440 + 10632;
        long n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        long j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;

        long month = ((24 * l) / 709);
        long day = (l - (709 * month) / 24);
        long year = 30 * n + j - 30;

        return new long[]{day, month, year};
    }

    // জুলিয়ান ডে ক্যালকুলেশন লজিক
    private static long getJulianDay(int year, int month, int day) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        double a = Math.floor(year / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return (long) (Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + day + b - 1524.5);
    }
}