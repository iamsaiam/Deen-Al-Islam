package com.aroet.deenalislam;

import android.Manifest;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.aroet.deenalislam.managers.AppLocationManager;
import com.aroet.deenalislam.utils.DateManager;
import com.aroet.deenalislam.utils.PrayerTimeHelper;
import com.aroet.deenalislam.utils.PrayerApiHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

public class PrayerTimesActivity extends AppCompatActivity {
    private TextView ptLocation, ptDate, ptHijriDate, ptFajr, ptSunrise, ptDhuhr, ptAsr, ptMaghrib, ptIsha, ptTahajjud, ptIshraq, ptForbidden;
    private TextView ptNextPrayerName, ptNextPrayerTime, ptNextPrayerCountdown;
    private LinearLayout ptRowFajr, ptRowSunrise, ptRowDhuhr, ptRowAsr, ptRowMaghrib, ptRowIsha, ptRowTahajjud, ptRowIshraq, ptRowForbidden;
    private ImageView ivTahajjud, ivFajr, ivSunrise, ivIshraq, ivForbidden, ivDhuhr, ivAsr, ivMaghrib, ivIsha;
    private AdManager adManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable countdownRunnable;
    private TimeZone prayerTimeZone = TimeZone.getDefault();
    private final Runnable liveRefreshRunnable = new Runnable() {
        @Override public void run() {
            if (isFinishing() || isDestroyed()) return;
            setupDate();
            fetchLocation();
            handler.postDelayed(this, 15 * 60 * 1000L);
        }
    };
    private long lastFetchAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        setContentView(R.layout.activity_prayer_times_full);
        View root = findViewById(R.id.ptRoot);
        View toolbarOverlay = findViewById(R.id.ptToolbarOverlay);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sys.left, 0, sys.right, sys.bottom);
            if (toolbarOverlay != null) {
                int toolbarBaseHeight = (int) (64 * getResources().getDisplayMetrics().density + 0.5f);
                ViewGroup.LayoutParams params = toolbarOverlay.getLayoutParams();
                params.height = toolbarBaseHeight + sys.top;
                toolbarOverlay.setLayoutParams(params);
                toolbarOverlay.setPadding(0, sys.top, 0, 0);
            }
            WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                    getWindow(), getWindow().getDecorView());
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(true);
            return insets;
        });
        ptLocation = findViewById(R.id.ptLocation);
        ptDate     = findViewById(R.id.ptDate);
        ptHijriDate = findViewById(R.id.ptHijriDate);
        ptNextPrayerName = findViewById(R.id.ptNextPrayerName);
        ptNextPrayerTime = findViewById(R.id.ptNextPrayerTime);
        ptNextPrayerCountdown = findViewById(R.id.ptNextPrayerCountdown);
        ptFajr     = findViewById(R.id.ptFajrTime);
        ptSunrise  = findViewById(R.id.ptSunriseTime);
        ptDhuhr    = findViewById(R.id.ptDhuhrTime);
        ptAsr      = findViewById(R.id.ptAsrTime);
        ptMaghrib  = findViewById(R.id.ptMaghribTime);
        ptIsha     = findViewById(R.id.ptIshaTime);
        ptTahajjud = findViewById(R.id.ptTahajjudTime);
        ptIshraq   = findViewById(R.id.ptIshraqTime);
        ptForbidden = findViewById(R.id.ptForbiddenTime);
        
        ptRowFajr    = findViewById(R.id.ptRowFajr);
        ptRowSunrise = findViewById(R.id.ptRowSunrise);
        ptRowDhuhr   = findViewById(R.id.ptRowDhuhr);
        ptRowAsr     = findViewById(R.id.ptRowAsr);
        ptRowMaghrib = findViewById(R.id.ptRowMaghrib);
        ptRowIsha    = findViewById(R.id.ptRowIsha);
        ptRowTahajjud = findViewById(R.id.ptRowTahajjud);
        ptRowIshraq   = findViewById(R.id.ptRowIshraq);
        if (ptRowIshraq != null) ptRowIshraq.setVisibility(View.GONE);
        ptRowForbidden = findViewById(R.id.ptRowForbidden);

        ivTahajjud = findViewById(R.id.ivTahajjud);
        ivFajr = findViewById(R.id.ivFajr);
        ivSunrise = findViewById(R.id.ivSunrise);
        ivIshraq = findViewById(R.id.ivIshraq);
        ivForbidden = findViewById(R.id.ivForbidden);
        ivDhuhr = findViewById(R.id.ivDhuhr);
        ivAsr = findViewById(R.id.ivAsr);
        ivMaghrib = findViewById(R.id.ivMaghrib);
        ivIsha = findViewById(R.id.ivIsha);

        setupIcons();
        View back = findViewById(R.id.ptBtnBack);
        if (back != null) back.setOnClickListener(v -> finish());
        ImageView refresh = findViewById(R.id.ptRefresh);
        if (refresh != null) refresh.setOnClickListener(v -> {
            setupDate();
            fetchLocation();
        });
        setupDate();
        fetchLocation();
        handler.postDelayed(liveRefreshRunnable, 15 * 60 * 1000L);

        // Load Ads
        LinearLayout adContainer = findViewById(R.id.AdlayoutBannerContainer);
        adManager = new AdManager(this, adContainer);
        adManager.loadAdmobBannerAd();
    }

    @Override
    protected void onPause() {
        if (adManager != null) adManager.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adManager != null) adManager.onResume();
        setupDate();
        if (lastFetchAt == 0 || System.currentTimeMillis() - lastFetchAt > 5 * 60 * 1000L) {
            fetchLocation();
        }
    }

    @Override
    protected void onDestroy() {
        if (countdownRunnable != null) handler.removeCallbacks(countdownRunnable);
        handler.removeCallbacks(liveRefreshRunnable);
        if (adManager != null) adManager.onDestroy();
        super.onDestroy();
    }

    private void setupDate() {
        if (ptDate != null) ptDate.setText(DateManager.getEnglishDate());
        if (ptHijriDate != null) ptHijriDate.setText("Hijri date...");
        DateManager.getHijriDateAsync(this, new DateManager.HijriCallback() {
            @Override public void onSuccess(String date) {
                if (!isFinishing() && ptHijriDate != null) ptHijriDate.setText(date);
            }
            @Override public void onError(String error) {
                if (!isFinishing() && ptHijriDate != null) ptHijriDate.setText("Hijri");
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 103) {
            if (AppLocationManager.getInstance(this).hasLocationPermission()) {
                fetchLocation();
            } else {
                lastFetchAt = 0L;
                updateUIWithPlaceholder();
            }
        }
    }

    private void setupIcons() {
        if (ivTahajjud != null) {
            ivTahajjud.setImageResource(R.drawable.ic_crescent);
            ivTahajjud.setColorFilter(android.graphics.Color.parseColor("#5C6BC0"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivFajr != null) {
            ivFajr.setImageResource(R.drawable.ic_prayer_fajr);
            ivFajr.setColorFilter(android.graphics.Color.parseColor("#2E718B"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivSunrise != null) {
            ivSunrise.setImageResource(R.drawable.ic_prayer_sun_partial);
            ivSunrise.setColorFilter(android.graphics.Color.parseColor("#FFB74D"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivIshraq != null) {
            ivIshraq.setImageResource(R.drawable.ic_prayer_sun_partial);
            ivIshraq.setColorFilter(android.graphics.Color.parseColor("#FFF176"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivForbidden != null) {
            ivForbidden.setImageResource(R.drawable.ic_prayer_forbidden);
            ivForbidden.setColorFilter(android.graphics.Color.parseColor("#B95750"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivDhuhr != null) {
            ivDhuhr.setImageResource(R.drawable.ic_prayer_sun_full);
            ivDhuhr.setColorFilter(android.graphics.Color.parseColor("#D2942F"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivAsr != null) {
            ivAsr.setImageResource(R.drawable.ic_prayer_sun_full);
            ivAsr.setColorFilter(android.graphics.Color.parseColor("#C7782A"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivMaghrib != null) {
            ivMaghrib.setImageResource(R.drawable.ic_prayer_sun_partial);
            ivMaghrib.setColorFilter(android.graphics.Color.parseColor("#B86D35"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
        if (ivIsha != null) {
            ivIsha.setImageResource(R.drawable.ic_prayer_moon);
            ivIsha.setColorFilter(android.graphics.Color.parseColor("#3949AB"), android.graphics.PorterDuff.Mode.SRC_IN);
        }
    }

    private void fetchLocation() {
        lastFetchAt = System.currentTimeMillis();
        AppLocationManager locManager = AppLocationManager.getInstance(this);

        if (!locManager.hasLocationPermission()) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, 103);
            return;
        }

        locManager.getActiveLocation(new AppLocationManager.LocationCallbackListener() {
            @Override
            public void onLocationObtained(double lat, double lon, String name) {
                if (ptLocation != null) ptLocation.setText(name);
                reverseGeocode(lat, lon);
                fetchPrayer(lat, lon);
            }

            @Override
            public void onLocationFailed(String error) {
                if (ptLocation != null) ptLocation.setText("Location unavailable");
                updateUIWithPlaceholder();
            }
        });
    }

    private void updateUIWithPlaceholder() {
        if (ptFajr != null) ptFajr.setText("--:--");
        if (ptSunrise != null) ptSunrise.setText("--:--");
        if (ptDhuhr != null) ptDhuhr.setText("--:--");
        if (ptAsr != null) ptAsr.setText("--:--");
        if (ptMaghrib != null) ptMaghrib.setText("--:--");
        if (ptIsha != null) ptIsha.setText("--:--");
    }

    private void reverseGeocode(double lat, double lon) {
        new Thread(() -> {
            try {
                URL url = new URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=" + lat + "&lon=" + lon + "&accept-language=en");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setRequestProperty("User-Agent", "Deenova/1.0");
                JSONObject json = new JSONObject(new BufferedReader(new InputStreamReader(c.getInputStream())).readLine());
                JSONObject addr = json.optJSONObject("address");
                String city = addr.optString("city", addr.optString("town", "London"));
                String country = addr.optString("country", "United Kingdom");
                runOnUiThread(() -> { if (ptLocation != null) ptLocation.setText(city + ", " + country); });
            } catch (Exception ignored) {}
        }).start();
    }

    private void fetchPrayer(double lat, double lon) {
        int method = getBestMethod(lat, lon);
        if (!isConnected()) {
            // Offline fallback
            prayerTimeZone = TimeZone.getDefault();
            JSONObject offlineData = PrayerTimeHelper.getOfflinePrayerTimes(lat, lon, method);
            updateUI(offlineData);
            return;
        }

        new Thread(() -> {
            try {
                JSONObject response = PrayerApiHelper.fetchTimings(lat, lon, method, new Date());
                JSONObject t = response.getJSONObject("data").getJSONObject("timings");
                JSONObject meta = response.getJSONObject("data").optJSONObject("meta");
                String timezone = meta == null ? "" : meta.optString("timezone", "");

                Calendar tomorrow = Calendar.getInstance();
                tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                try {
                    JSONObject nextResponse = PrayerApiHelper.fetchTimings(lat, lon, method, tomorrow.getTime());
                    JSONObject nextTimings = nextResponse.getJSONObject("data").getJSONObject("timings");
                    t.put("NextFajr", nextTimings.optString("Fajr", ""));
                } catch (Exception ignored) { }

                runOnUiThread(() -> {
                    if (!timezone.isEmpty()) prayerTimeZone = TimeZone.getTimeZone(timezone);
                    updateUI(t);
                });
            } catch (Exception e) {
                prayerTimeZone = TimeZone.getDefault();
                runOnUiThread(() -> updateUI(PrayerTimeHelper.getOfflinePrayerTimes(lat, lon, method)));
            }
        }).start();
    }

    private int getBestMethod(double lat, double lon) {
        int savedMethod = getSharedPreferences("settings", MODE_PRIVATE)
                .getInt("calculation_method", -1);
        return savedMethod != -1 ? savedMethod : PrayerTimeHelper.getHeuristicMethod(lat, lon);
    }

    private boolean isConnected() {
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        android.net.NetworkCapabilities cap = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return cap != null && cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void updateUI(JSONObject t) {
        try {
            String f = t.getString("Fajr"), d = t.getString("Dhuhr"), a = t.getString("Asr"), m = t.getString("Maghrib"), i = t.getString("Isha");
            String s = t.optString("Sunrise", "");
            String tah = t.optString("Tahajjud", t.optString("Lastthird", ""));
            String ish = t.optString("Ishraq", "");

            // Next day Fajr for Isha range
            String nextFajr = t.optString("NextFajr", "");
            if (nextFajr.isEmpty()) {
                nextFajr = f;
                try {
                    AppLocationManager locManager = AppLocationManager.getInstance(this);
                    android.location.Location loc = locManager.getCachedLocation();
                    if (loc != null) {
                        Calendar tomorrow = Calendar.getInstance();
                        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                        int method = PrayerTimeHelper.getHeuristicMethod(loc.getLatitude(), loc.getLongitude());
                        JSONObject nextDayTimes = PrayerTimeHelper.getOfflinePrayerTimes(loc.getLatitude(), loc.getLongitude(), method, tomorrow.getTime());
                        nextFajr = nextDayTimes.getString("Fajr");
                    }
                } catch (Exception ignored) {}
            }
            if (ptFajr    != null) ptFajr.setText(fmt(f));
            if (ptSunrise != null) ptSunrise.setText(fmt(s));
            if (ptDhuhr   != null) ptDhuhr.setText(fmt(d));
            if (ptAsr     != null) ptAsr.setText(fmt(a));
            if (ptMaghrib != null) ptMaghrib.setText(fmt(m));
            if (ptIsha    != null) ptIsha.setText(fmt(i));

            if (ptIshraq   != null) ptIshraq.setText(fmt(ish));
            if (ptTahajjud != null) ptTahajjud.setText(fmtRange(tah, f));

            // Forbidden Logic for Activity (Exact Ranges)
            if (ptForbidden != null && !s.isEmpty() && !d.isEmpty() && !m.isEmpty()) {
                try {
                    long now = System.currentTimeMillis();
                    String today = prayerDateKey(new Date());
                    long sT = ms(today, s), ishT = ms(today, ish), dT = ms(today, d);
                    long zawalT = dT - (10 * 60 * 1000);
                    long mT = ms(today, m), sunsetT = mT - (10 * 60 * 1000);

                    if (now >= sT && now < ishT) ptForbidden.setText("Sunrise (Forbidden)");
                    else if (now >= zawalT && now < dT) ptForbidden.setText("Zawal (Forbidden)");
                    else if (now >= sunsetT && now < mT) ptForbidden.setText("Sunset (Forbidden)");
                    else {
                        // Show next forbidden period accurately
                        if (now < sT) ptForbidden.setText(fmt(s) + " - " + fmt(ish));
                        else if (now < zawalT) {
                            String zS = new SimpleDateFormat("HH:mm", Locale.ENGLISH).format(new Date(zawalT));
                            ptForbidden.setText(fmt(zS) + " - " + fmt(d));
                        }
                        else if (now < sunsetT) {
                            String ssS = new SimpleDateFormat("HH:mm", Locale.ENGLISH).format(new Date(sunsetT));
                            ptForbidden.setText(fmt(ssS) + " - " + fmt(m));
                        }
                        else ptForbidden.setText("--:--");
                    }
                } catch (Exception ignored) {}
            }

            highlightActive(f, d, a, m, i, s, nextFajr);
        } catch (Exception ignored) {}
    }

    private void highlightActive(String fajr, String dhuhr, String asr, String mag, String isha, String sunrise, String nextFajr) {
        try {
            long now = System.currentTimeMillis();
            String today = prayerDateKey(new Date());
            long fT = ms(today,fajr), sT = ms(today, sunrise);
            long dT = ms(today,dhuhr);
            long aT = ms(today,asr), mT = ms(today,mag), sunsetT = mT - (10 * 60 * 1000);
            long iT = ms(today,isha);
            
            reset();
            
            String nextName;
            String nextTime;
            long nextMs;

            if (now < fT) {
                setActive(ptRowIsha);
                nextName = "Fajr"; nextTime = fajr; nextMs = fT;
            } else if (now < dT) {
                setActive(ptRowFajr);
                nextName = "Dhuhr"; nextTime = dhuhr; nextMs = dT;
            } else if (now < aT) {
                setActive(ptRowDhuhr);
                nextName = "Asr"; nextTime = asr; nextMs = aT;
            } else if (now < mT) {
                setActive(ptRowAsr);
                nextName = "Maghrib"; nextTime = mag; nextMs = mT;
            } else if (now < iT) {
                setActive(ptRowMaghrib);
                nextName = "Isha"; nextTime = isha; nextMs = iT;
            } else {
                setActive(ptRowIsha);
                nextName = "Fajr"; nextTime = nextFajr;
                Calendar tomorrow = Calendar.getInstance();
                tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                String tomorrowDate = prayerDateKey(tomorrow.getTime());
                nextMs = ms(tomorrowDate, nextFajr);
            }

            if (ptNextPrayerName != null) ptNextPrayerName.setText(nextName);
            if (ptNextPrayerTime != null) ptNextPrayerTime.setText(fmt(nextTime));
            startCountdown(nextMs);
        } catch (Exception ignored) {}
    }

    private void reset() {
        LinearLayout[] rows = {ptRowFajr, ptRowSunrise, ptRowDhuhr, ptRowAsr, ptRowMaghrib, ptRowIsha, ptRowTahajjud, ptRowIshraq, ptRowForbidden};
        for (LinearLayout r : rows) {
            if (r != null) r.setBackgroundResource(R.drawable.bg_prayer_row_edge);
        }
    }
    private void setActive(LinearLayout r) { if(r!=null) r.setBackgroundResource(R.drawable.bg_active_prayer_row_edge); }

    private void startCountdown(long targetMs) {
        if (countdownRunnable != null) handler.removeCallbacks(countdownRunnable);
        countdownRunnable = new Runnable() {
            @Override public void run() {
                if (isFinishing() || isDestroyed()) return;
                long diff = targetMs - System.currentTimeMillis();
                if (diff > 0) {
                    long hours = diff / 3600000;
                    long minutes = (diff / 60000) % 60;
                    long seconds = (diff / 1000) % 60;
                    if (ptNextPrayerCountdown != null) {
                        ptNextPrayerCountdown.setText(String.format(Locale.ENGLISH,
                                "Next prayer in %02d:%02d:%02d", hours, minutes, seconds));
                    }
                    handler.postDelayed(this, 1000);
                } else {
                    handler.postDelayed(() -> fetchLocation(), 1000);
                }
            }
        };
        handler.post(countdownRunnable);
    }

    private long ms(String date, String time) throws Exception {
        if (time.contains(" ")) time = time.split(" ")[0];
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH);
        parser.setTimeZone(prayerTimeZone);
        return parser.parse(date + " " + time).getTime();
    }

    private String prayerDateKey(Date date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        formatter.setTimeZone(prayerTimeZone);
        return formatter.format(date);
    }
    private String fmt(String t) { 
        try { 
            if (t.contains(" ")) t = t.split(" ")[0];
            return new SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(new SimpleDateFormat("HH:mm", Locale.ENGLISH).parse(t)); 
        } catch(Exception e){return t;} 
    }
    private String fmtRange(String t1, String t2) {
        try {
            return fmt(t1) + " - " + fmt(t2);
        } catch (Exception e) {
            return t1 + " - " + t2;
        }
    }
}
