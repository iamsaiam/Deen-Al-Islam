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
 * ║    CURRENCY EXCHANGE API - FIXED WITH FALLBACKS & CACHING    ║
 * ║  - Multiple free API sources                                  ║
 * ║  - Automatic fallback if primary fails                        ║
 * ║  - Local caching (1 hour)                                     ║
 * ║  - Hardcoded rates if all APIs fail                           ║
 * ║  - No authentication required                                 ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class CurrencyExchangeAPI {

    private static final String TAG = "CurrencyExchangeAPI";
    private static final String CACHE_PREFS = "currency_rates_cache";
    private static final String CACHE_RATES_KEY = "exchange_rates";
    private static final String CACHE_TIME_KEY = "cache_time";
    private static final long CACHE_DURATION = 60 * 60 * 1000; // 1 hour

    private Context context;
    private SharedPreferences cache;
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private String lastSource = "UNKNOWN";

    public interface OnRatesCallback {
        void onSuccess(java.util.Map<String, Double> rates, String source);
        void onError(String error);
    }

    public CurrencyExchangeAPI(Context context) {
        this.context = context;
        this.cache = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE);
    }

    // ═══════════════════════════════════════════════════════════════
    // GET ALL EXCHANGE RATES (Base: USD)
    // ═══════════════════════════════════════════════════════════════
    public void getExchangeRates(OnRatesCallback callback) {
        if (!AdManager.isNetworkAvailable(context)) {
            String cachedRates = cache.getString(CACHE_RATES_KEY, null);
            if (cachedRates != null) {
                java.util.Map<String, Double> rates = parseRates(cachedRates);
                mainHandler.post(() -> callback.onSuccess(rates, "CACHE"));
            } else {
                mainHandler.post(() -> callback.onSuccess(getHardcodedRates(), "FALLBACK"));
            }
            return;
        }

        executor.execute(() -> {
            try {
                // Check cache first
                String cachedRates = cache.getString(CACHE_RATES_KEY, null);
                long cacheTime = cache.getLong(CACHE_TIME_KEY, 0);
                long currentTime = System.currentTimeMillis();

                if (cachedRates != null && (currentTime - cacheTime) < CACHE_DURATION) {
                    Log.d(TAG, "Using cached exchange rates");
                    java.util.Map<String, Double> rates = parseRates(cachedRates);
                    mainHandler.post(() -> callback.onSuccess(rates, "CACHE"));
                    return;
                }

                // Try primary API (ExchangeRate-API)
                String ratesStr = fetchRatesFromExchangeRateAPI();
                if (ratesStr != null && !ratesStr.isEmpty()) {
                    cacheRates(ratesStr);
                    java.util.Map<String, Double> parsed = parseRates(ratesStr);
                    mainHandler.post(() -> callback.onSuccess(parsed, "API"));
                    return;
                }

                // Try fallback API (Open Exchange Rates)
                ratesStr = fetchRatesFromOpenExchangeRates();
                if (ratesStr != null && !ratesStr.isEmpty()) {
                    cacheRates(ratesStr);
                    java.util.Map<String, Double> parsed = parseRates(ratesStr);
                    mainHandler.post(() -> callback.onSuccess(parsed, "API"));
                    return;
                }

                // Try fallback API (Fixer.io)
                ratesStr = fetchRatesFromFixer();
                if (ratesStr != null && !ratesStr.isEmpty()) {
                    cacheRates(ratesStr);
                    java.util.Map<String, Double> parsed = parseRates(ratesStr);
                    mainHandler.post(() -> callback.onSuccess(parsed, "API"));
                    return;
                }

                // Use hardcoded rates
                Log.w(TAG, "All APIs failed, using hardcoded rates");
                java.util.Map<String, Double> defaultRates = getHardcodedRates();
                mainHandler.post(() -> callback.onSuccess(defaultRates, "FALLBACK"));

            } catch (Exception e) {
                Log.e(TAG, "Error fetching exchange rates: " + e.getMessage(), e);
                java.util.Map<String, Double> hardcoded = getHardcodedRates();
                mainHandler.post(() -> callback.onSuccess(hardcoded, "FALLBACK"));
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // PRIMARY API: EXCHANGERATE-API (Free tier, no key needed)
    // ═══════════════════════════════════════════════════════════════
    private String fetchRatesFromExchangeRateAPI() {
        try {
            String url = "https://api.exchangerate-api.com/v4/latest/USD";
            String response = makeHTTPRequest(url);

            if (response != null && !response.isEmpty()) {
                JSONObject json = new JSONObject(response);
                JSONObject rates = json.getJSONObject("rates");
                Log.d(TAG, "Exchange rates from ExchangeRate-API: " + rates.toString());
                return rates.toString();
            }
        } catch (Exception e) {
            Log.e(TAG, "ExchangeRate-API error: " + e.getMessage());
        }
        return null;
    }

    // ═══════════════════════════════════════════════════════════════
    // FALLBACK API 1: OPEN EXCHANGE RATES (Free tier)
    // ═══════════════════════════════════════════════════════════════
    private String fetchRatesFromOpenExchangeRates() {
        try {
            // Free tier endpoint (limited updates)
            String url = "https://openexchangerates.org/api/latest.json?base=USD&app_id=free";
            String response = makeHTTPRequest(url);

            if (response != null && !response.isEmpty()) {
                JSONObject json = new JSONObject(response);
                JSONObject rates = json.getJSONObject("rates");
                Log.d(TAG, "Exchange rates from Open Exchange Rates: " + rates.toString());
                return rates.toString();
            }
        } catch (Exception e) {
            Log.e(TAG, "Open Exchange Rates error: " + e.getMessage());
        }
        return null;
    }

    // ═══════════════════════════════════════════════════════════════
    // FALLBACK API 2: FIXER.IO (Free tier)
    // ═══════════════════════════════════════════════════════════════
    private String fetchRatesFromFixer() {
        try {
            String url = "https://api.fixer.io/latest?base=USD";
            String response = makeHTTPRequest(url);

            if (response != null && !response.isEmpty()) {
                JSONObject json = new JSONObject(response);
                JSONObject rates = json.getJSONObject("rates");
                Log.d(TAG, "Exchange rates from Fixer.io: " + rates.toString());
                return rates.toString();
            }
        } catch (Exception e) {
            Log.e(TAG, "Fixer.io error: " + e.getMessage());
        }
        return null;
    }

    // ═══════════════════════════════════════════════════════════════
    // HTTP REQUEST HELPER
    // ═══════════════════════════════════════════════════════════════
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
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                Log.d(TAG, "HTTP response received from: " + urlString);
                return response.toString();
            } else {
                Log.w(TAG, "HTTP response code: " + responseCode + " from: " + urlString);
            }
        } catch (Exception e) {
            Log.e(TAG, "HTTP request error for " + urlString + ": " + e.getMessage());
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

    public long getCacheTime() {
        return cache.getLong(CACHE_TIME_KEY, 0);
    }

    // ═══════════════════════════════════════════════════════════════
    // PARSE RATES FROM JSON
    // ═══════════════════════════════════════════════════════════════
    private java.util.Map<String, Double> parseRates(String ratesJson) {
        java.util.Map<String, Double> rates = new java.util.HashMap<>();
        try {
            JSONObject json = new JSONObject(ratesJson);
            java.util.Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                double value = json.getDouble(key);
                rates.put(key, value);
            }
            Log.d(TAG, "Parsed " + rates.size() + " currency rates");
        } catch (Exception e) {
            Log.e(TAG, "Error parsing rates: " + e.getMessage());
            rates = getHardcodedRates();
        }
        return rates;
    }

    // ═══════════════════════════════════════════════════════════════
    // HARDCODED RATES (Fallback - Updated regularly)
    // ═══════════════════════════════════════════════════════════════
    private java.util.Map<String, Double> getHardcodedRates() {
        java.util.Map<String, Double> rates = new java.util.HashMap<>();

        // Base: USD = 1.0
        rates.put("USD", 1.0);
        rates.put("GBP", 0.79);
        rates.put("EUR", 0.92);
        rates.put("JPY", 149.50);
        rates.put("AUD", 1.52);
        rates.put("CAD", 1.36);
        rates.put("CHF", 0.88);
        rates.put("CNY", 7.24);
        rates.put("SEK", 10.50);
        rates.put("NZD", 1.65);

        // Middle East & Islamic countries
        rates.put("SAR", 3.75);      // Saudi Riyal
        rates.put("AED", 3.67);      // UAE Dirham
        rates.put("KWD", 0.31);      // Kuwaiti Dinar
        rates.put("QAR", 3.64);      // Qatari Riyal
        rates.put("BHD", 0.38);      // Bahraini Dinar
        rates.put("OMR", 0.38);      // Omani Rial

        // South Asia
        rates.put("PKR", 278.0);     // Pakistani Rupee
        rates.put("INR", 83.0);      // Indian Rupee
        rates.put("BDT", 104.0);     // Bangladeshi Taka
        rates.put("LKR", 330.0);     // Sri Lankan Rupee
        rates.put("NPR", 132.0);     // Nepalese Rupee

        // Southeast Asia
        rates.put("MYR", 4.70);      // Malaysian Ringgit
        rates.put("SGD", 1.35);      // Singapore Dollar
        rates.put("THB", 35.0);      // Thai Baht
        rates.put("IDR", 15800.0);   // Indonesian Rupiah
        rates.put("PHP", 56.0);      // Philippine Peso
        rates.put("VND", 24500.0);   // Vietnamese Dong

        // Africa
        rates.put("ZAR", 18.5);      // South African Rand
        rates.put("EGP", 30.0);      // Egyptian Pound
        rates.put("NGN", 411.0);     // Nigerian Naira
        rates.put("KES", 131.0);     // Kenyan Shilling

        // Other
        rates.put("RUB", 91.0);      // Russian Ruble
        rates.put("TRY", 32.5);      // Turkish Lira
        rates.put("BRL", 4.97);      // Brazilian Real
        rates.put("MXN", 17.0);      // Mexican Peso

        Log.d(TAG, "Using hardcoded exchange rates (" + rates.size() + " currencies)");
        return rates;
    }

    // ═══════════════════════════════════════════════════════════════
    // CACHING METHODS
    // ═══════════════════════════════════════════════════════════════
    private void cacheRates(String ratesJson) {
        try {
            cache.edit()
                    .putString(CACHE_RATES_KEY, ratesJson)
                    .putLong(CACHE_TIME_KEY, System.currentTimeMillis())
                    .apply();
            Log.d(TAG, "Exchange rates cached");
        } catch (Exception e) {
            Log.e(TAG, "Cache error: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // CLEAR CACHE (Optional)
    // ═══════════════════════════════════════════════════════════════
    public void clearCache() {
        try {
            cache.edit().clear().apply();
            Log.d(TAG, "Cache cleared");
        } catch (Exception e) {
            Log.e(TAG, "Cache clear error: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // CONVERT CURRENCY
    // ═══════════════════════════════════════════════════════════════
    public double convertCurrency(double amount, String fromCurrency, String toCurrency,
                                  java.util.Map<String, Double> rates) {
        if (fromCurrency.equals(toCurrency)) {
            return amount;
        }

        Double fromRate = rates.get(fromCurrency);
        Double toRate = rates.get(toCurrency);

        if (fromRate == null || toRate == null) {
            Log.w(TAG, "Missing rate for " + fromCurrency + " or " + toCurrency);
            return amount;
        }

        return (amount / fromRate) * toRate;
    }

    public void shutdown() {
        if (executor != null) executor.shutdown();
    }
}