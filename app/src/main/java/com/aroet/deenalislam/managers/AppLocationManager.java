package com.aroet.deenalislam.managers;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;
import android.os.Handler;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Centralized Location Manager for Deen Al Islam.
 * Handles permissions, FusedLocationProvider, caching, and fallback priority.
 */
public class AppLocationManager {

    private static final String TAG = "AppLocationManager";
    private static final String PREF_NAME = "settings";
    
    public static final String KEY_LAT = "last_lat";
    public static final String KEY_LON = "last_lon";
    public static final String KEY_TIMESTAMP = "loc_timestamp";
    public static final String KEY_LOCATION_NAME = "loc_name";
    public static final String KEY_IS_MANUAL = "loc_is_manual";

    private static AppLocationManager instance;
    private final Context context;
    private final SharedPreferences prefs;
    private final FusedLocationProviderClient fusedLocationClient;

    public interface LocationCallbackListener {
        void onLocationObtained(double lat, double lon, String name);
        void onLocationFailed(String error);
    }

    private AppLocationManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(this.context);
    }

    public static synchronized AppLocationManager getInstance(Context context) {
        if (instance == null) {
            instance = new AppLocationManager(context);
        }
        return instance;
    }

    // ================= PERMISSIONS =================

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
               ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    // ================= LOCATION ACQUISITION =================

    @SuppressLint("MissingPermission")
    public void getActiveLocation(LocationCallbackListener listener) {
        // Priority 1: Current GPS/Network Location
        if (hasLocationPermission()) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null && isLocationFresh(location)) {
                    saveLocation(location.getLatitude(), location.getLongitude(), false);
                    listener.onLocationObtained(location.getLatitude(), location.getLongitude(), getCachedLocationName());
                } else {
                    requestNewLocation(listener);
                }
            }).addOnFailureListener(e -> requestNewLocation(listener));
        } else {
            // Priority 2: Last Successfully Known Location (Cached)
            Location cached = getCachedLocation();
            if (cached != null) {
                listener.onLocationObtained(cached.getLatitude(), cached.getLongitude(), getCachedLocationName());
            } else {
                // Priority 3: User Manual Location (Stub for future extension)
                if (isManualLocationSet()) {
                    listener.onLocationObtained(getManualLat(), getManualLon(), getCachedLocationName());
                } else {
                    listener.onLocationFailed("LOCATION_REQUIRED");
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void requestNewLocation(LocationCallbackListener listener) {
        if (!hasLocationPermission()) {
            listener.onLocationFailed("PERMISSION_DENIED");
            return;
        }

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMaxUpdates(1)
                .build();

        AtomicBoolean completed = new AtomicBoolean(false);
        Handler handler = new Handler(Looper.getMainLooper());
        LocationCallback locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location location = locationResult.getLastLocation();
                if (location != null && completed.compareAndSet(false, true)) {
                    handler.removeCallbacksAndMessages(this);
                    fusedLocationClient.removeLocationUpdates(this);
                    saveLocation(location.getLatitude(), location.getLongitude(), false);
                    listener.onLocationObtained(location.getLatitude(), location.getLongitude(), getCachedLocationName());
                }
            }
        };
        Runnable timeout = () -> {
            if (!completed.compareAndSet(false, true)) return;
            fusedLocationClient.removeLocationUpdates(locationCallback);
            Location cached = getCachedLocation();
            if (cached != null) {
                listener.onLocationObtained(cached.getLatitude(), cached.getLongitude(), getCachedLocationName());
            } else {
                listener.onLocationFailed("UNAVAILABLE");
            }
        };
        handler.postAtTime(timeout, locationCallback, android.os.SystemClock.uptimeMillis() + TimeUnit.SECONDS.toMillis(15));
        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
                .addOnFailureListener(error -> {
                    handler.removeCallbacksAndMessages(locationCallback);
                    if (completed.compareAndSet(false, true)) {
                        Location cached = getCachedLocation();
                        if (cached != null) listener.onLocationObtained(cached.getLatitude(), cached.getLongitude(), getCachedLocationName());
                        else listener.onLocationFailed("UNAVAILABLE");
                    }
                });
    }

    // ================= CACHING =================

    public void saveLocation(double lat, double lon, boolean isManual) {
        prefs.edit()
                .putFloat(KEY_LAT, (float) lat)
                .putFloat(KEY_LON, (float) lon)
                .putLong(KEY_TIMESTAMP, System.currentTimeMillis())
                .putBoolean(KEY_IS_MANUAL, isManual)
                .apply();
        // Sanitized production logging: Coordinates removed from logs
        Log.d(TAG, "Location state updated (Manual: " + isManual + ")");
    }

    public void saveLocationName(String name) {
        prefs.edit().putString(KEY_LOCATION_NAME, name).apply();
    }

    public Location getCachedLocation() {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LON)) return null;
        
        Location loc = new Location("cached");
        loc.setLatitude(prefs.getFloat(KEY_LAT, 0f));
        loc.setLongitude(prefs.getFloat(KEY_LON, 0f));
        loc.setTime(prefs.getLong(KEY_TIMESTAMP, 0L));
        return loc;
    }

    public String getCachedLocationName() {
        return prefs.getString(KEY_LOCATION_NAME, "Current Location");
    }

    private boolean isLocationFresh(Location location) {
        long age = System.currentTimeMillis() - location.getTime();
        return age < TimeUnit.MINUTES.toMillis(30); // Consider fresh if < 30 mins
    }

    // ================= MANUAL STUBS =================

    public boolean isManualLocationSet() {
        return prefs.getBoolean(KEY_IS_MANUAL, false);
    }

    private double getManualLat() {
        return prefs.getFloat(KEY_LAT, 0f);
    }

    private double getManualLon() {
        return prefs.getFloat(KEY_LON, 0f);
    }
}
