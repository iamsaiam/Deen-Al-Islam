package com.aroet.deenalislam.utils;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Small shared client for Aladhan timings. Keeping the request in one place
 * prevents Home, Prayer Times and notifications from silently using different
 * dates or request parameters.
 */
public final class PrayerApiHelper {

    private PrayerApiHelper() { }

    public static JSONObject fetchTimings(double latitude, double longitude,
                                          int method, Date date) throws Exception {
        String apiDate = new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(date);
        String endpoint = "https://api.aladhan.com/v1/timings/" + apiDate
                + "?latitude=" + latitude
                + "&longitude=" + longitude
                + "&method=" + method
                + "&school=1";

        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(7000);
        connection.setRequestProperty("Accept", "application/json");

        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("Aladhan HTTP " + connection.getResponseCode());
            }

            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
            }

            JSONObject response = new JSONObject(body.toString());
            if (response.optInt("code", 0) != 200) {
                throw new IllegalStateException("Aladhan returned an invalid response");
            }
            return response;
        } finally {
            connection.disconnect();
        }
    }
}
