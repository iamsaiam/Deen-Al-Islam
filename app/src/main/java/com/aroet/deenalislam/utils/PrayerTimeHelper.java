package com.aroet.deenalislam.utils;

import com.batoulapps.adhan.CalculationMethod;
import com.batoulapps.adhan.CalculationParameters;
import com.batoulapps.adhan.Coordinates;
import com.batoulapps.adhan.Madhab;
import com.batoulapps.adhan.PrayerTimes;
import com.batoulapps.adhan.data.DateComponents;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class PrayerTimeHelper {

    public static JSONObject getOfflinePrayerTimes(double latitude, double longitude, int methodIndex) {
        return getOfflinePrayerTimes(latitude, longitude, methodIndex, new Date());
    }

    public static JSONObject getOfflinePrayerTimes(double latitude, double longitude, int methodIndex, Date date) {
        Coordinates coordinates = new Coordinates(latitude, longitude);
        DateComponents dateComponents = DateComponents.from(date);
        
        CalculationMethod method = getMethodFromIndex(methodIndex);
        CalculationParameters params = method.getParameters();
        
        // Default to Hanafi, but in the future we can make this a setting
        params.madhab = Madhab.HANAFI;

        PrayerTimes prayerTimes = new PrayerTimes(coordinates, dateComponents, params);
        
        JSONObject json = new JSONObject();
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
        // Use device default timezone
        sdf.setTimeZone(TimeZone.getDefault());
        
        try {
            json.put("Fajr", sdf.format(prayerTimes.fajr));
            json.put("Sunrise", sdf.format(prayerTimes.sunrise));
            json.put("Dhuhr", sdf.format(prayerTimes.dhuhr));
            json.put("Asr", sdf.format(prayerTimes.asr));
            json.put("Maghrib", sdf.format(prayerTimes.maghrib));
            json.put("Isha", sdf.format(prayerTimes.isha));

            // Calculate Sunrise Forbidden range: Sunrise to +15 mins
            Calendar sunCal = Calendar.getInstance();
            sunCal.setTime(prayerTimes.sunrise);
            String sunStart = sdf.format(sunCal.getTime());
            sunCal.add(Calendar.MINUTE, 15);
            String sunEnd = sdf.format(sunCal.getTime());
            json.put("SunriseForbidden", sunStart + " - " + sunEnd);
            
            // Ishraq is when Sunrise Forbidden ends
            json.put("Ishraq", sunEnd);

            // Zawal Forbidden: Dhuhr - 10 mins to Dhuhr
            Calendar zawalCal = Calendar.getInstance();
            zawalCal.setTime(prayerTimes.dhuhr);
            String zawalEnd = sdf.format(zawalCal.getTime());
            zawalCal.add(Calendar.MINUTE, -10);
            String zawalStart = sdf.format(zawalCal.getTime());
            json.put("ZawalForbidden", zawalStart + " - " + zawalEnd);

            // Sunset Forbidden: Maghrib - 10 mins to Maghrib
            Calendar sunsetCal = Calendar.getInstance();
            sunsetCal.setTime(prayerTimes.maghrib);
            String sunsetEnd = sdf.format(sunsetCal.getTime());
            sunsetCal.add(Calendar.MINUTE, -10);
            String sunsetStart = sdf.format(sunsetCal.getTime());
            json.put("SunsetForbidden", sunsetStart + " - " + sunsetEnd);

            // Calculate Tahajjud (Last Third of Night)
            // Night = Maghrib to next Fajr
            // For simplicity, we calculate it as duration between Maghrib and Fajr
            long maghribMs = prayerTimes.maghrib.getTime();
            long fajrMs = prayerTimes.fajr.getTime();
            if (fajrMs < maghribMs) {
                fajrMs += 24 * 60 * 60 * 1000; // Next day
            }
            long nightDuration = fajrMs - maghribMs;
            long lastThirdStart = fajrMs - (nightDuration / 3);
            json.put("Tahajjud", sdf.format(new Date(lastThirdStart)));

        } catch (JSONException e) {
            e.printStackTrace();
        }
        
        return json;
    }

    public static CalculationMethod getMethodFromIndex(int index) {
        switch (index) {
            case 1: return CalculationMethod.KARACHI;
            case 2: return CalculationMethod.NORTH_AMERICA;
            case 3: return CalculationMethod.MUSLIM_WORLD_LEAGUE;
            case 4: return CalculationMethod.UMM_AL_QURA;
            case 5: return CalculationMethod.EGYPTIAN;
            case 8: return CalculationMethod.DUBAI;
            case 9: return CalculationMethod.KUWAIT;
            case 10: return CalculationMethod.QATAR;
            case 11: return CalculationMethod.SINGAPORE;
            default: return CalculationMethod.MUSLIM_WORLD_LEAGUE;
        }
    }

    /**
     * Heuristic to guess the best calculation method based on location if not set by user.
     */
    public static int getHeuristicMethod(double lat, double lon) {
        if (lat > 5 && lat < 38 && lon > 60 && lon < 100) return 1; // South Asia
        if (lat > 12 && lat < 32 && lon > 32 && lon < 60) return 4; // Middle East (Umm Al Qura)
        if (lat > 24 && lat < 72 && lon > -170 && lon < -50) return 2; // North America
        return 3; // Default: Muslim World League
    }
}
