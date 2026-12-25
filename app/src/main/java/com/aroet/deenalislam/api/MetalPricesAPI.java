package com.aroet.deenalislam.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.aroet.deenalislam.AdManager;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ╔════════════════════════════════════════════════════════════════╗
 * ║     METAL PRICES API - FIXED FOR PRODUCTION                     ║
 * ║  - Optimized for Gold and Silver prices                         ║
 * ║  - Reliable free API sources                                   ║
 * ║  - Local caching (30 minutes)                                 ║
 * ║  - Default values as final fallback                            ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class MetalPricesAPI {

    private static final String TAG = "MetalPricesAPI";
    private static final String CACHE_PREFS = "metal_prices_cache";
    private static final String CACHE_GOLD_KEY = "gold_price";
    private static final String CACHE_SILVER_KEY = "silver_price";
    private static final String CACHE_TIME_KEY = "cache_time";
    private static final long CACHE_DURATION = 30 * 60 * 1000; // 30 minutes

    // Default prices (fallback in USD per gram)
    private static final double DEFAULT_GOLD_PRICE = 65.00;
    private static final double DEFAULT_SILVER_PRICE = 0.80;

    private Context context;
    private SharedPreferences cache;
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    public interface OnPriceCallback {
        void onSuccess(double price, String source);
        void onError(String error);
    }

    public MetalPricesAPI(Context context) {
        this.context = context;
        this.cache = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE);
    }

    public void getGoldPrice(OnPriceCallback callback) {
        if (!AdManager.isNetworkAvailable(context)) {
            double cachedPrice = getCachedPrice(CACHE_GOLD_KEY);
            if (cachedPrice > 0) {
                mainHandler.post(() -> callback.onSuccess(cachedPrice, "CACHE"));
            } else {
                mainHandler.post(() -> callback.onSuccess(DEFAULT_GOLD_PRICE, "FALLBACK"));
            }
            return;
        }

        executor.execute(() -> {
            try {
                double cachedPrice = getCachedPrice(CACHE_GOLD_KEY);
                if (cachedPrice > 0) {
                    mainHandler.post(() -> callback.onSuccess(cachedPrice, "CACHE"));
                    return;
                }

                // Primary API: gold-api.com
                double price = fetchPriceFromGoldAPI("XAU");
                if (price > 0) {
                    cachePrice(CACHE_GOLD_KEY, price);
                    double finalPrice = price;
                    mainHandler.post(() -> callback.onSuccess(finalPrice, "API"));
                    return;
                }

                // Fallback API: metals.live
                price = fetchPriceFromMetalsLive("gold");
                if (price > 0) {
                    cachePrice(CACHE_GOLD_KEY, price);
                    double finalPrice1 = price;
                    mainHandler.post(() -> callback.onSuccess(finalPrice1, "API"));
                    return;
                }

                mainHandler.post(() -> callback.onSuccess(DEFAULT_GOLD_PRICE, "FALLBACK"));
            } catch (Exception e) {
                Log.e(TAG, "Gold price error", e);
                mainHandler.post(() -> callback.onSuccess(DEFAULT_GOLD_PRICE, "FALLBACK"));
            }
        });
    }

    public void getSilverPrice(OnPriceCallback callback) {
        if (!AdManager.isNetworkAvailable(context)) {
            double cachedPrice = getCachedPrice(CACHE_SILVER_KEY);
            if (cachedPrice > 0) {
                mainHandler.post(() -> callback.onSuccess(cachedPrice, "CACHE"));
            } else {
                mainHandler.post(() -> callback.onSuccess(DEFAULT_SILVER_PRICE, "FALLBACK"));
            }
            return;
        }

        executor.execute(() -> {
            try {
                double cachedPrice = getCachedPrice(CACHE_SILVER_KEY);
                if (cachedPrice > 0) {
                    mainHandler.post(() -> callback.onSuccess(cachedPrice, "CACHE"));
                    return;
                }

                // Primary API: gold-api.com
                double price = fetchPriceFromGoldAPI("XAG");
                if (price > 0) {
                    cachePrice(CACHE_SILVER_KEY, price);
                    double finalPrice = price;
                    mainHandler.post(() -> callback.onSuccess(finalPrice, "API"));
                    return;
                }

                // Fallback API: metals.live
                price = fetchPriceFromMetalsLive("silver");
                if (price > 0) {
                    cachePrice(CACHE_SILVER_KEY, price);
                    double finalPrice1 = price;
                    mainHandler.post(() -> callback.onSuccess(finalPrice1, "API"));
                    return;
                }

                mainHandler.post(() -> callback.onSuccess(DEFAULT_SILVER_PRICE, "FALLBACK"));
            } catch (Exception e) {
                Log.e(TAG, "Silver price error", e);
                mainHandler.post(() -> callback.onSuccess(DEFAULT_SILVER_PRICE, "FALLBACK"));
            }
        });
    }

    private double fetchPriceFromGoldAPI(String symbol) {
        try {
            // Fix: gold-api.com returns 404 for 'XAG', but works for 'SILVER'
            String apiSymbol = symbol.equalsIgnoreCase("XAG") ? "SILVER" : symbol;
            String response = makeHTTPRequest("https://api.gold-api.com/price/" + apiSymbol);
            if (response != null) {
                JSONObject json = new JSONObject(response);
                // Price is per troy ounce (31.1035 grams)
                double pricePerOz = json.getDouble("price");
                return pricePerOz / 31.1035;
            }
        } catch (Exception e) {
            Log.e(TAG, "GoldAPI error for " + symbol, e);
        }
        return -1;
    }

    private double fetchPriceFromMetalsLive(String metal) {
        try {
            String response = makeHTTPRequest("https://api.metals.live/v1/spot/" + metal);
            if (response != null) {
                JSONObject json = new JSONObject(response);
                double pricePerOz = json.getDouble("price");
                return pricePerOz / 31.1035;
            }
        } catch (Exception e) {
            Log.e(TAG, "MetalsLive error for " + metal, e);
        }
        return -1;
    }

    private String makeHTTPRequest(String urlString) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android)");

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                return sb.toString();
            } else {
                Log.e(TAG, "HTTP error code: " + responseCode + " for " + urlString);
            }
        } catch (Exception e) {
            Log.e(TAG, "HTTP error: " + e.getMessage() + " for " + urlString);
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
        return null;
    }

    private void cachePrice(String key, double price) {
        cache.edit()
                .putFloat(key, (float) price)
                .putLong(CACHE_TIME_KEY, System.currentTimeMillis())
                .apply();
        Log.d(TAG, "Cached " + key + ": " + price);
    }

    private double getCachedPrice(String key) {
        long cacheTime = cache.getLong(CACHE_TIME_KEY, 0);
        if (System.currentTimeMillis() - cacheTime < CACHE_DURATION) {
            float price = cache.getFloat(key, -1);
            if (price > 0) return price;
        }
        return -1;
    }

    public long getCacheTime() {
        return cache.getLong(CACHE_TIME_KEY, 0);
    }

    public void shutdown() {
        if (executor != null) executor.shutdown();
    }
}
