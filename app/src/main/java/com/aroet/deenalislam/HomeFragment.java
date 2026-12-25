package com.aroet.deenalislam;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.core.widget.NestedScrollView;

import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import com.google.android.material.appbar.AppBarLayout;
import com.aroet.deenalislam.utils.DateManager;
import com.aroet.deenalislam.utils.PrayerTimeHelper;
import com.aroet.deenalislam.utils.PrayerApiHelper;
import com.aroet.deenalislam.managers.PrayerAlarmManager;
import com.aroet.deenalislam.managers.AppLocationManager;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * ╔════════════════════════════════════════════════════════════════╗
 * ║         HOME FRAGMENT - PRODUCTION HARDENED                    ║
 * ║  - Thread-safe UI updates with lifecycle checks                ║
 * ║  - Robust offline behavior and error handling                  ║
 * ║  - Memory-safe receiver management                             ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class HomeFragment extends Fragment {

    private TextView tvFullDate, tvBanglaDate, tvHijriDateHome;
    private TextView tvCountdownTimer, tvLocation, tvToolbarTitle;
    private ImageView ivToolbarLogo;
    private AppBarLayout appBarLayout;
    private View rowFajr, rowDhuhr, rowAsr, rowMaghrib, rowIsha, rowTahajjud, rowSunrise, rowIshraq, rowForbidden;
    private TextView tvFajrTime, tvDhuhrTime, tvAsrTime, tvMaghribTime, tvIshaTime, tvTahajjudTime, tvSunriseTime, tvIshraqTime, tvForbiddenTime;
    private TextView tvDailyVerseArabic, tvDailyVerseTranslation, tvDailyVerseEnglish, tvDailyVerseSource;
    private RecyclerView rvMenu;
    private SwipeRefreshLayout swipeRefresh;
    private HorizontalScrollView hsvPrayers;
    private String nextPrayerName = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private Runnable countdownRunnable;
    private AdManager adManager;
    private String nextDayFajr = "";
    private TimeZone prayerTimeZone = TimeZone.getDefault();

    private final android.content.BroadcastReceiver timeChangeReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_DATE_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
                setupDate();
                getUserLocation();
            }
        }
    };

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                getUserLocation();
            });

    final String[] menuNames = {
        "Tracker", "Dua & Azkar", "Tasbih",
        "Qibla", "Kalima", "Names",
        "Zakat", "Namaz", "Saum", "Purity",
        "Asmaul Husna", "Hajj"
    };
    final int[] menuIcons = {
        R.drawable.habit_tracker, R.drawable.ic_dhikr_dua, R.drawable.ic_tasbih,
        R.drawable.ic_qibla_v2, R.drawable.ic_kalima_v2, R.drawable.ic_names_v3,
        R.drawable.ic_zakat, R.drawable.ic_prayer_mosque, R.drawable.prayer_times, R.drawable.ic_purity_v2,
        R.drawable.ic_names_v3, R.drawable.ic_hajj_v2
    };

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        initViews(view);
        EdgeToEdgeHelper.apply(requireActivity(), view, view.findViewById(R.id.appBarLayout), false, false);
        updateStatusBarTheme();
        setupDate();
        setupMenu();
        getUserLocation();

        android.content.IntentFilter filter = new android.content.IntentFilter();
        filter.addAction(Intent.ACTION_DATE_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        requireContext().registerReceiver(timeChangeReceiver, filter);

        return view;
    }

    private void initViews(View v) {
        tvFullDate = v.findViewById(R.id.tvFullDate);
        tvBanglaDate = v.findViewById(R.id.tvBanglaDate);
        tvHijriDateHome = v.findViewById(R.id.tvHijriDateHome);
        tvCountdownTimer = v.findViewById(R.id.tv_countdown_timer);
        tvLocation = v.findViewById(R.id.tv_location);
        tvToolbarTitle = v.findViewById(R.id.tvToolbarTitle);
        ivToolbarLogo = v.findViewById(R.id.ivToolbarLogo);
        appBarLayout = v.findViewById(R.id.appBarLayout);

    if (tvToolbarTitle != null) {
            SpannableString brand = new SpannableString("Deen Islam");
            int deenEnd = "Deen".length();
            brand.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.brand_primary_dark)),
                    0, deenEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            brand.setSpan(new RelativeSizeSpan(1.10f), 0, deenEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            brand.setSpan(new StyleSpan(Typeface.BOLD), 0, deenEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            brand.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.brand_accent)),
                    deenEnd + 1, brand.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            brand.setSpan(new RelativeSizeSpan(1.00f), deenEnd + 1, brand.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            brand.setSpan(new StyleSpan(Typeface.BOLD), deenEnd + 1, brand.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            tvToolbarTitle.setText(brand);
            tvToolbarTitle.setLetterSpacing(0.01f);
            tvToolbarTitle.setAlpha(1f);
        }
        if (ivToolbarLogo != null) {
            ivToolbarLogo.setAlpha(1f);
        }

        if (appBarLayout != null) {
            appBarLayout.setBackgroundColor(Color.TRANSPARENT);
            appBarLayout.setElevation(dp(4));
        }
        ImageView ivHomeCalendar = v.findViewById(R.id.ivHomeCalendar);
        ImageView ivSettings = v.findViewById(R.id.ivSettings);
        int initialToolbarColor = ContextCompat.getColor(requireContext(), R.color.brand_primary_dark);
        if (ivHomeCalendar != null) ivHomeCalendar.setColorFilter(initialToolbarColor);
        if (ivSettings != null) ivSettings.setColorFilter(initialToolbarColor);

        NestedScrollView nestedScroll = v.findViewById(R.id.nestedScroll);
        if (nestedScroll != null) {
            // Start the Home content at its true top edge so the Prayer header
            // never slips underneath the transparent toolbar after recreation.
            nestedScroll.post(() -> nestedScroll.scrollTo(0, 0));
            nestedScroll.setOnScrollChangeListener(new NestedScrollView.OnScrollChangeListener() {
                @Override
                public void onScrollChange(NestedScrollView v, int scrollX, int scrollY, int oldScrollX, int oldScrollY) {
                    // 1. Calculate when the header title disappears
                    // Keep the compact brand lockup visible in the toolbar at all times.
                    // The large header already provides the scroll transition context.
                    float titleAlpha = 1f;
                    
                    // Fade in toolbar title only after big title is gone
                    if (tvToolbarTitle != null) tvToolbarTitle.setAlpha(titleAlpha);
                    if (ivToolbarLogo != null) ivToolbarLogo.setAlpha(titleAlpha);
                    
                    if (appBarLayout != null) {
                        int toolbarHeight = dp(56);
                        boolean heroScrolledAway = scrollY > dp(300) - toolbarHeight;
                        appBarLayout.setBackgroundResource(heroScrolledAway
                                ? R.drawable.bg_home_toolbar_scrolled
                                : android.R.color.transparent);
                        appBarLayout.setElevation(dp(4));
                        int toolbarColor = ContextCompat.getColor(requireContext(), heroScrolledAway
                                ? R.color.white : R.color.brand_primary_dark);
                        if (ivHomeCalendar != null) ivHomeCalendar.setColorFilter(toolbarColor);
                        if (ivSettings != null) ivSettings.setColorFilter(toolbarColor);
                        applyToolbarBrandColors(heroScrolledAway);
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).setLightStatusBar(!heroScrolledAway);
                        }
                    }
                }
            });
        }

        View btnViewAll = v.findViewById(R.id.btnViewAll);
        if (btnViewAll != null) {
            btnViewAll.setOnClickListener(view -> {
                Intent intent = new Intent(getContext(), PrayerTimesActivity.class);
                startActivity(intent);
            });
        }

        if (ivSettings != null) {
            ivSettings.setOnClickListener(view -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openSettings();
                }
            });
        }

        if (ivHomeCalendar != null) {
            ivHomeCalendar.setOnClickListener(view ->
                    startActivity(new Intent(requireContext(), IslamicCalendar.class)));
        }
        
        rowFajr = v.findViewById(R.id.col_fajr);
        rowDhuhr = v.findViewById(R.id.col_dhuhr);
        rowAsr = v.findViewById(R.id.col_asr);
        rowMaghrib = v.findViewById(R.id.col_maghrib);
        rowIsha = v.findViewById(R.id.col_isha);
        rowTahajjud = v.findViewById(R.id.col_tahajjud);
        rowSunrise = v.findViewById(R.id.col_sunrise);
        rowIshraq = v.findViewById(R.id.col_ishraq);
        if (rowIshraq != null) rowIshraq.setVisibility(View.GONE);
        rowForbidden = v.findViewById(R.id.col_forbidden);

        tvFajrTime = rowFajr.findViewById(R.id.tvPrayerTime);
        tvDhuhrTime = rowDhuhr.findViewById(R.id.tvPrayerTime);
        tvAsrTime = rowAsr.findViewById(R.id.tvPrayerTime);
        tvMaghribTime = rowMaghrib.findViewById(R.id.tvPrayerTime);
        tvIshaTime = rowIsha.findViewById(R.id.tvPrayerTime);
        tvTahajjudTime = rowTahajjud.findViewById(R.id.tvPrayerTime);
        tvSunriseTime = rowSunrise.findViewById(R.id.tvPrayerTime);
        tvIshraqTime = rowIshraq.findViewById(R.id.tvPrayerTime);
        tvForbiddenTime = rowForbidden.findViewById(R.id.tvPrayerTime);

        ((TextView) rowTahajjud.findViewById(R.id.tvPrayerName)).setText("Tahajjud");
        ((ImageView) rowTahajjud.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_crescent);
        ((ImageView) rowTahajjud.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#5C6BC0"), PorterDuff.Mode.SRC_IN);

        ((TextView) rowFajr.findViewById(R.id.tvPrayerName)).setText("Fajr");
        ((ImageView) rowFajr.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_fajr);
        ((ImageView) rowFajr.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#2E718B"), PorterDuff.Mode.SRC_IN);
        
        ((TextView) rowSunrise.findViewById(R.id.tvPrayerName)).setText("Sunrise");
        ((ImageView) rowSunrise.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_sun_partial);
        ((ImageView) rowSunrise.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#FFB74D"), PorterDuff.Mode.SRC_IN);

        ((TextView) rowIshraq.findViewById(R.id.tvPrayerName)).setText("Ishraq");
        ((ImageView) rowIshraq.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_sun_partial);
        ((ImageView) rowIshraq.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#FFF176"), PorterDuff.Mode.SRC_IN);

        ((TextView) rowForbidden.findViewById(R.id.tvPrayerName)).setText("Forbidden");
        ((ImageView) rowForbidden.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_forbidden);
        ((ImageView) rowForbidden.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#EF5350"), PorterDuff.Mode.SRC_IN);

        ((TextView) rowDhuhr.findViewById(R.id.tvPrayerName)).setText("Dhuhr");
        ((ImageView) rowDhuhr.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_sun_full);
        ((ImageView) rowDhuhr.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#66BB6A"), PorterDuff.Mode.SRC_IN);
        
        ((TextView) rowAsr.findViewById(R.id.tvPrayerName)).setText("Asr");
        ((ImageView) rowAsr.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_sun_full);
        ((ImageView) rowAsr.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#C7782A"), PorterDuff.Mode.SRC_IN);
        
        ((TextView) rowMaghrib.findViewById(R.id.tvPrayerName)).setText("Maghrib");
        ((ImageView) rowMaghrib.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_sun_partial);
        ((ImageView) rowMaghrib.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#B86D35"), PorterDuff.Mode.SRC_IN);
        
        ((TextView) rowIsha.findViewById(R.id.tvPrayerName)).setText("Isha");
        ((ImageView) rowIsha.findViewById(R.id.ivPrayerIcon)).setImageResource(R.drawable.ic_prayer_moon);
        ((ImageView) rowIsha.findViewById(R.id.ivPrayerIcon)).setColorFilter(Color.parseColor("#3949AB"), PorterDuff.Mode.SRC_IN);

        rvMenu = v.findViewById(R.id.rvMenu);
        swipeRefresh = v.findViewById(R.id.swipeRefresh);
        hsvPrayers = v.findViewById(R.id.hsvPrayers);
        LinearLayout prayerContainer = v.findViewById(R.id.prayerContainer);
        if (hsvPrayers != null && prayerContainer != null) {
            hsvPrayers.post(() -> {
                prayerContainer.setGravity(Gravity.CENTER);
                prayerContainer.setPadding(0, 0, 0, 0);
            });
        }
        
        tvDailyVerseArabic = v.findViewById(R.id.tvDailyVerseArabic);
        tvDailyVerseTranslation = v.findViewById(R.id.tvDailyVerseTranslation);
        tvDailyVerseEnglish = v.findViewById(R.id.tvDailyVerseEnglish);
        tvDailyVerseSource = v.findViewById(R.id.tvDailyVerseSource);

        loadDailyVerse();

        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeResources(R.color.brand_primary);
            swipeRefresh.setOnRefreshListener(this::refreshAll);
            NestedScrollView reflectionScroll = v.findViewById(R.id.nestedScroll);
            swipeRefresh.setOnChildScrollUpCallback((parent, child) ->
                    reflectionScroll != null && reflectionScroll.canScrollVertically(-1));
        }

        // Initialize and load Banner Ad
        ViewGroup adContainer = v.findViewById(R.id.adContainer);
        if (adContainer != null && getActivity() != null) {
            adManager = new AdManager(getActivity(), adContainer);
            adManager.loadAdmobBannerAd();
        }
    }

    private void refreshAll() {
        if (swipeRefresh != null) swipeRefresh.setRefreshing(true);
        setupDate();
        getUserLocation();
        loadDailyVerse();
        handler.postDelayed(() -> {
            if (isAdded() && swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
        }, 8000);
    }

    private void setupDate() {
        if (getContext() == null) return;
        
        if (tvBanglaDate != null) {
            tvBanglaDate.setText(DateManager.getBanglaDate());
        }

        DateManager.getHijriDateAsync(getContext().getApplicationContext(), new DateManager.HijriCallback() {
            @Override public void onSuccess(String hijriDate) {
                FragmentActivity activity = getActivity();
                if (isAdded() && activity != null) {
                    activity.runOnUiThread(() -> {
                        if (tvFullDate != null) {
                            tvFullDate.setText(new SimpleDateFormat("MMMM dd, yyyy", Locale.ENGLISH).format(new Date()));
                        }
                        if (tvHijriDateHome != null) tvHijriDateHome.setText(hijriDate);
                    });
                }
            }
            @Override public void onError(String e) {}
        });
    }

    private void setupMenu() {
        if (rvMenu == null) return;
        int spanCount = 4;
        rvMenu.setLayoutManager(new GridLayoutManager(getContext(), spanCount));
        rvMenu.setAdapter(new MenuAdapter());
    }

    private void loadDailyVerse() {
        if (executor.isShutdown() || getContext() == null) return;
        Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            try {
                StringBuilder jsonText = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        appContext.getAssets().open("daily_verses.json"), java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) jsonText.append(line);
                }

                org.json.JSONArray verses = new org.json.JSONArray(jsonText.toString());
                if (verses.length() == 0) return;

                Calendar cal = Calendar.getInstance();
                int timeSlot = cal.get(Calendar.HOUR_OF_DAY) / 8;
                int index = (cal.get(Calendar.DAY_OF_YEAR) + (timeSlot * 31)) % verses.length();
                JSONObject verse = verses.getJSONObject(index);
                String arabic = verse.optString("arabic_ayat", "");
                String translation = verse.optString("meaning_bn", "");
                String english = verse.optString("meaning_en", "");
                String source = verse.optString("surah_name_en", "Surah") + " "
                        + verse.optInt("surah_number") + ":" + verse.optInt("ayat_number");

                handler.post(() -> {
                    if (!isAdded() || getView() == null) return;
                    if (tvDailyVerseArabic != null) {
                        tvDailyVerseArabic.setText(arabic);
                        animateVerse(tvDailyVerseArabic);
                    }
                    if (tvDailyVerseTranslation != null) tvDailyVerseTranslation.setText(translation);
                    if (tvDailyVerseEnglish != null) {
                        if (!english.isEmpty()) {
                            tvDailyVerseEnglish.setText(english);
                            tvDailyVerseEnglish.setVisibility(View.VISIBLE);
                        } else {
                            tvDailyVerseEnglish.setVisibility(View.GONE);
                        }
                    }
                    if (tvDailyVerseSource != null) tvDailyVerseSource.setText(source);
                });
            } catch (Exception e) {
                android.util.Log.e("HomeFragment", "Unable to load daily reflection asset", e);
            }
        });
    }

    private void animateVerse(View view) {
        view.setAlpha(0f);
        view.setTranslationX(-50f);
        view.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(1500)
            .setInterpolator(new AccelerateDecelerateInterpolator())
            .withEndAction(() -> {
                handler.postDelayed(() -> {
                    if (isAdded()) animateVerse(view);
                }, 10000); // Repeat every 10 seconds
            })
            .start();
    }

    private void getUserLocation() {
        if (!isAdded()) return;
        
        AppLocationManager locManager = AppLocationManager.getInstance(requireContext());
        
        if (!locManager.hasLocationPermission()) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            return;
        }

        locManager.getActiveLocation(new AppLocationManager.LocationCallbackListener() {
            @Override
            public void onLocationObtained(double lat, double lon, String name) {
                if (!isAdded()) return;
                if (tvLocation != null) tvLocation.setText(name);
                reverseGeocode(lat, lon);
                fetchPrayer(lat, lon);
            }

            @Override
            public void onLocationFailed(String error) {
                if (!isAdded()) return;
                if ("LOCATION_REQUIRED".equals(error) || "PERMISSION_DENIED".equals(error)) {
                    if (tvLocation != null) tvLocation.setText("Location Required");
                    showLocationRequiredUI();
                } else {
                    if (tvLocation != null) tvLocation.setText("Location Unavailable");
                }
                finishRefresh();
            }
        });
    }

    private void showLocationRequiredUI() {
        if (tvFajrTime != null) tvFajrTime.setText("--:--");
        if (tvDhuhrTime != null) tvDhuhrTime.setText("--:--");
        if (tvAsrTime != null) tvAsrTime.setText("--:--");
        if (tvMaghribTime != null) tvMaghribTime.setText("--:--");
        if (tvIshaTime != null) tvIshaTime.setText("--:--");
        if (tvCountdownTimer != null) tvCountdownTimer.setText("Location Needed");
    }

    private void reverseGeocode(double lat, double lon) {
        if (!isConnected()) { 
            FragmentActivity activity = getActivity();
            if (isAdded() && activity != null) {
                activity.runOnUiThread(() -> { if (tvLocation != null) tvLocation.setText("Offline"); }); 
            }
            return; 
        }
        new Thread(() -> {
            try {
                URL url = new URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=" + lat + "&lon=" + lon + "&accept-language=en");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setRequestProperty("User-Agent", "DeenAlIslam/1.0");
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = r.readLine()) != null) sb.append(line);
                JSONObject addr = new JSONObject(sb.toString()).optJSONObject("address");
                String city = "Unknown";
                if (addr != null) {
                    city = addr.optString("city", addr.optString("state_district", addr.optString("town", addr.optString("county", ""))));
                    if (city.toLowerCase().contains(" district")) city = city.replaceAll("(?i) district", "");
                    String co = addr.optString("country_code", "").toUpperCase();
                    if (!city.isEmpty() && !co.isEmpty()) city += ", " + co;
                }
                final String finalLoc = city;
                FragmentActivity activity = getActivity();
                if (isAdded() && activity != null) {
                    activity.runOnUiThread(() -> { if (tvLocation != null) tvLocation.setText(finalLoc); });
                }
            } catch (Exception e) { 
                FragmentActivity activity = getActivity();
                if (isAdded() && activity != null) {
                    activity.runOnUiThread(() -> { if (tvLocation != null) tvLocation.setText("Location Error"); });
                }
            }
        }).start();
    }

    private void fetchPrayer(double lat, double lon) {
        int method = getBestMethod(lat, lon);
        if (!isConnected()) {
            // FALLBACK: Offline Calculation if no internet
            prayerTimeZone = TimeZone.getDefault();
            JSONObject offlineData = PrayerTimeHelper.getOfflinePrayerTimes(lat, lon, method);
            FragmentActivity activity = getActivity();
            if (isAdded() && activity != null) {
                activity.runOnUiThread(() -> {
                    updatePrayerUI(offlineData);
                    finishRefresh();
                });
            }
            return;
        }

        // PRIMARY: Fetch today's and tomorrow's regional data from Aladhan.
        new Thread(() -> {
            try {
                JSONObject response = PrayerApiHelper.fetchTimings(lat, lon, method, new Date());
                JSONObject data = response.getJSONObject("data").getJSONObject("timings");
                JSONObject meta = response.getJSONObject("data").optJSONObject("meta");
                String timezone = meta == null ? "" : meta.optString("timezone", "");

                Calendar tomorrow = Calendar.getInstance();
                tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                try {
                    JSONObject nextResponse = PrayerApiHelper.fetchTimings(lat, lon, method, tomorrow.getTime());
                    JSONObject nextData = nextResponse.getJSONObject("data").getJSONObject("timings");
                    data.put("NextFajr", nextData.optString("Fajr", ""));
                } catch (Exception ignored) {
                    // Today's API result is still useful; offline fallback covers tomorrow.
                }

                FragmentActivity activity = getActivity();
                if (isAdded() && activity != null) {
                    activity.runOnUiThread(() -> {
                        if (!timezone.isEmpty()) prayerTimeZone = TimeZone.getTimeZone(timezone);
                        updatePrayerUI(data);
                        finishRefresh();
                    });
                }
            } catch (Exception e) {
                useOfflineFallback(lat, lon, method);
            }
        }).start();
    }

    private void useOfflineFallback(double lat, double lon, int method) {
        prayerTimeZone = TimeZone.getDefault();
        JSONObject offlineData = PrayerTimeHelper.getOfflinePrayerTimes(lat, lon, method);
        FragmentActivity activity = getActivity();
        if (isAdded() && activity != null) {
            activity.runOnUiThread(() -> {
                updatePrayerUI(offlineData);
                finishRefresh();
            });
        }
    }

    private void finishRefresh() { 
        FragmentActivity activity = getActivity();
        if (isAdded() && activity != null) {
            activity.runOnUiThread(() -> { if (swipeRefresh != null) swipeRefresh.setRefreshing(false); }); 
        }
    }

    private int getBestMethod(double lat, double lon) {
        int saved = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("calculation_method", -1);
        if (saved != -1) return saved;
        return PrayerTimeHelper.getHeuristicMethod(lat, lon);
    }

    private String sanitizeTime(String time) {
        if (time == null || time.isEmpty()) return "00:00";
        return time.split(" ")[0].trim();
    }

    private void updatePrayerUI(JSONObject t) {
        try {
            String f = sanitizeTime(t.getString("Fajr")), d = sanitizeTime(t.getString("Dhuhr"));
            String a = sanitizeTime(t.getString("Asr")), m = sanitizeTime(t.getString("Maghrib")), i = sanitizeTime(t.getString("Isha"));
            
            String s = sanitizeTime(t.optString("Sunrise", ""));
            String ish = sanitizeTime(t.optString("Ishraq", ""));
            String tah = sanitizeTime(t.optString("Tahajjud", t.optString("Lastthird", "")));

            // Next day Fajr for Isha range
            String nextFajr = sanitizeTime(t.optString("NextFajr", ""));
            if (nextFajr.isEmpty()) {
                try {
                    AppLocationManager locManager = AppLocationManager.getInstance(requireContext());
                    android.location.Location loc = locManager.getCachedLocation();
                    if (loc != null) {
                        Calendar tomorrow = Calendar.getInstance();
                        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
                        int method = getBestMethod(loc.getLatitude(), loc.getLongitude());
                        JSONObject nextDayTimes = PrayerTimeHelper.getOfflinePrayerTimes(loc.getLatitude(), loc.getLongitude(), method, tomorrow.getTime());
                        nextFajr = sanitizeTime(nextDayTimes.getString("Fajr"));
                    }
                } catch (Exception ignored) {}
            }
            nextDayFajr = nextFajr;

            if (tvFajrTime != null) tvFajrTime.setText(fmtRange(f, s));
            if (tvDhuhrTime != null) tvDhuhrTime.setText(fmtRange(d, a));
            if (tvAsrTime != null) tvAsrTime.setText(fmtRange(a, m));
            if (tvMaghribTime != null) tvMaghribTime.setText(fmtRange(m, i));
            if (tvIshaTime != null) tvIshaTime.setText(fmtRange(i, nextFajr));
            
            if (tvSunriseTime != null) tvSunriseTime.setText(fmt(s));
            if (tvIshraqTime != null) tvIshraqTime.setText(fmt(ish));
            
            if (tvTahajjudTime != null) tvTahajjudTime.setText(fmtRange(tah, f));

            // Forbidden Times Logic (Exact Ranges)
            if (tvForbiddenTime != null && !s.isEmpty() && !d.isEmpty() && !m.isEmpty()) {
                try {
                    long now = System.currentTimeMillis();
                    String today = prayerDateKey(new Date());
                    
                    long sT = ms(today, s), ishT = ms(today, ish);
                    long dT = ms(today, d), zawalT = dT - (10 * 60 * 1000);
                    long mT = ms(today, m), sunsetT = mT - (10 * 60 * 1000);

                    if (now >= sT && now < ishT) {
                        tvForbiddenTime.setText("Sunrise (Forbidden)");
                    } else if (now >= zawalT && now < dT) {
                        tvForbiddenTime.setText("Zawal (Forbidden)");
                    } else if (now >= sunsetT && now < mT) {
                        tvForbiddenTime.setText("Sunset (Forbidden)");
                    } else {
                        // Show next forbidden range accurately
                        if (now < sT) {
                            tvForbiddenTime.setText(fmt(s) + " - " + fmt(ish));
                        } else if (now < zawalT) {
                            SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
                            tvForbiddenTime.setText(fmt(timeFmt.format(new Date(zawalT))) + " - " + fmt(d));
                        } else if (now < sunsetT) {
                            SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
                            tvForbiddenTime.setText(fmt(timeFmt.format(new Date(sunsetT))) + " - " + fmt(m));
                        } else {
                            // After Maghrib, show tomorrow's sunrise forbidden if possible or --:--
                            tvForbiddenTime.setText("--:--");
                        }
                    }
                } catch (Exception ignored) {}
            }

            calcNext(f, d, a, m, i, s);
            
            new PrayerAlarmManager(requireContext()).scheduleNextAlarm();
        } catch (Exception e) { e.printStackTrace(); }
    }


    private String fmtRange(String t1, String t2) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
            SimpleDateFormat out = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
            Date d1 = in.parse(t1), d2 = in.parse(t2);
            if (d1 != null && d2 != null) return out.format(d1) + " - " + out.format(d2);
        } catch (Exception e) {}
        return t1 + " - " + t2;
    }

    private void calcNext(String fajr, String dhuhr, String asr, String mag, String isha, String sunrise) throws Exception {
        long now = System.currentTimeMillis();
        String todayStr = prayerDateKey(new Date());
        long fT = ms(todayStr, fajr), sT = ms(todayStr, sunrise);
        long dT = ms(todayStr, dhuhr), zawalT = dT - (10 * 60 * 1000);
        long aT = ms(todayStr, asr), mT = ms(todayStr, mag), sunsetT = mT - (10 * 60 * 1000);
        long iT = ms(todayStr, isha);
        
        String nextName, curName;
        long nextMs, prevMs;

        if (now < fT) {
            nextName = "Fajr"; curName = "Isha"; nextMs = fT;
            Calendar cal = Calendar.getInstance(prayerTimeZone); cal.add(Calendar.DAY_OF_YEAR, -1);
            String yesterday = prayerDateKey(cal.getTime());
            prevMs = ms(yesterday, isha);
        }
        else if (now < sT) { nextName = "Sunrise"; curName = "Fajr"; nextMs = sT; prevMs = fT; }
        else if (now < zawalT) { nextName = "Dhuhr"; curName = "None"; nextMs = dT; prevMs = sT; }
        else if (now < dT) { nextName = "Dhuhr"; curName = "None"; nextMs = dT; prevMs = zawalT; }
        else if (now < aT) { nextName = "Asr"; curName = "Dhuhr"; nextMs = aT; prevMs = dT; }
        else if (now < sunsetT) { nextName = "Maghrib"; curName = "Asr"; nextMs = mT; prevMs = aT; }
        else if (now < mT) { nextName = "Maghrib"; curName = "None"; nextMs = mT; prevMs = sunsetT; }
        else if (now < iT) { nextName = "Isha"; curName = "Maghrib"; nextMs = iT; prevMs = mT; }
        else {
            nextName = "Fajr"; curName = "Isha"; prevMs = iT;
            Calendar tomorrow = Calendar.getInstance(prayerTimeZone);
            tomorrow.add(Calendar.DAY_OF_YEAR, 1);
            
            AppLocationManager locManager = AppLocationManager.getInstance(requireContext());
            android.location.Location loc = locManager.getCachedLocation();
            String nextRaw = nextDayFajr;
            if (nextRaw.isEmpty() && loc != null) {
                int method = getBestMethod(loc.getLatitude(), loc.getLongitude());
                JSONObject nextDayTimes = PrayerTimeHelper.getOfflinePrayerTimes(loc.getLatitude(), loc.getLongitude(), method, tomorrow.getTime());
                nextRaw = sanitizeTime(nextDayTimes.getString("Fajr"));
            }
            
            String tomorrowStr = prayerDateKey(tomorrow.getTime());
            nextMs = ms(tomorrowStr, nextRaw);
        }

        nextPrayerName = nextName;
        highlightActivePrayer(curName);
        startCountdown(nextMs, prevMs);
    }

    private void highlightActivePrayer(String p) {
        View[] allCols = {rowTahajjud, rowFajr, rowSunrise, rowIshraq, rowForbidden, rowDhuhr, rowAsr, rowMaghrib, rowIsha};
        for (View col : allCols) {
            if (col != null) {
                ((TextView) col.findViewById(R.id.tvPrayerName)).setTextColor(Color.parseColor("#BFD2CC"));
                ((TextView) col.findViewById(R.id.tvPrayerTime)).setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            }
        }

        View target = null;
        switch (p) {
            case "Fajr": target = rowFajr; break;
            case "Sunrise": target = rowSunrise; break;
            case "Ishraq": target = rowIshraq; break;
            case "Forbidden": target = rowForbidden; break;
            case "Dhuhr": target = rowDhuhr; break;
            case "Asr": target = rowAsr; break;
            case "Maghrib": target = rowMaghrib; break;
            case "Isha": target = rowIsha; break;
            case "Tahajjud": target = rowTahajjud; break;
        }

        if (target != null) {
            ((TextView) target.findViewById(R.id.tvPrayerName)).setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));
            ((TextView) target.findViewById(R.id.tvPrayerName)).setTypeface(null, android.graphics.Typeface.BOLD);
            ((TextView) target.findViewById(R.id.tvPrayerTime)).setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_primary));

        }
        
        // Reset typeface for non-active
        for (View col : allCols) {
            if (col != null && col != target) {
                ((TextView) col.findViewById(R.id.tvPrayerName)).setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
    }

    private void startCountdown(long targetMs, long prevMs) {
        if (countdownRunnable != null) handler.removeCallbacks(countdownRunnable);
        countdownRunnable = new Runnable() {
            @Override public void run() {
                if (!isAdded()) return;
                long now = System.currentTimeMillis(), diff = targetMs - now;
                if (diff > 0) {
                    long h = diff/3600000, m = (diff/60000)%60, s = (diff/1000)%60;
                    if (tvCountdownTimer != null) {
                        tvCountdownTimer.setVisibility(View.VISIBLE);
                        tvCountdownTimer.setText(String.format(Locale.ENGLISH, "%s: -%02d:%02d:%02d", nextPrayerName, h, m, s));
                    }
                    handler.postDelayed(this, 1000);
                } else getUserLocation();
            }
        };
        handler.post(countdownRunnable);
    }

    private String fmt(String t) {
        try { 
            SimpleDateFormat in = new SimpleDateFormat("HH:mm", Locale.ENGLISH);
            SimpleDateFormat out = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
            return out.format(in.parse(sanitizeTime(t))); 
        }
        catch (Exception e) { return t; }
    }
    private long ms(String d, String t) throws Exception {
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH);
        parser.setTimeZone(prayerTimeZone);
        return parser.parse(d + " " + sanitizeTime(t)).getTime();
    }

    private String prayerDateKey(Date date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        formatter.setTimeZone(prayerTimeZone);
        return formatter.format(date);
    }
    private boolean isConnected() {
        Context context = getContext();
        if (context == null) return false;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities cap = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return cap != null && cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void applyToolbarBrandColors(boolean onDarkBackground) {
        if (tvToolbarTitle == null || !isAdded()) return;
        SpannableString brand = new SpannableString("Deen Islam");
        int deenEnd = "Deen".length();
        int primaryTextColor = ContextCompat.getColor(requireContext(), onDarkBackground
                ? R.color.white : R.color.brand_primary_dark);
        brand.setSpan(new ForegroundColorSpan(primaryTextColor), 0, deenEnd,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        brand.setSpan(new RelativeSizeSpan(1.10f), 0, deenEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        brand.setSpan(new StyleSpan(Typeface.BOLD), 0, deenEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        brand.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.brand_accent)),
                deenEnd + 1, brand.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        brand.setSpan(new StyleSpan(Typeface.BOLD), deenEnd + 1, brand.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvToolbarTitle.setText(brand);
    }

    private void updateStatusBarTheme() {
        if (getActivity() instanceof MainActivity) {
            // The expanded home hero is light, so use dark status icons.
            ((MainActivity) getActivity()).setLightStatusBar(true);
        }
    }

    @Override public void onPause() { 
        super.onPause();
        if (adManager != null) adManager.onPause();
    }
    @Override public void onResume() { 
        super.onResume();
        updateStatusBarTheme();
        if (adManager != null) adManager.onResume();
        if (rvMenu != null && rvMenu.getAdapter() != null) {
            rvMenu.getAdapter().notifyItemChanged(0);
        }
    }
    @Override public void onDestroyView() {
        super.onDestroyView();
        if (adManager != null) adManager.onDestroy();
        if (countdownRunnable != null) handler.removeCallbacks(countdownRunnable);
        handler.removeCallbacksAndMessages(null);
        try {
            Context context = getContext();
            if (context != null) {
                context.unregisterReceiver(timeChangeReceiver);
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    class MenuAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_HABIT = 0;
        private static final int TYPE_NORMAL = 1;

        @Override
        public int getItemViewType(int position) {
            return (position == 0) ? TYPE_HABIT : TYPE_NORMAL;
        }

        @NonNull @Override 
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int t) { 
            if (t == TYPE_HABIT) {
                return new HabitVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_habit_menu, p, false));
            }
            return new NormalVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_menu, p, false)); 
        }

        @Override 
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            if (h instanceof HabitVH) {
                HabitVH hv = (HabitVH) h;
                hv.title.setText(menuNames[pos]);
                hv.icon.setImageResource(menuIcons[pos]);
                hv.itemView.setOnClickListener(v -> handleClick(pos));
                updateHabitStats(hv);
            } else {
                NormalVH nv = (NormalVH) h;
                nv.title.setText(menuNames[pos]);
                nv.icon.setImageResource(menuIcons[pos]);
                boolean isKalima = pos == 4;
                boolean isAsmaulHusna = pos == 10;
                boolean isArabicWordmark = isKalima || isAsmaulHusna;
                nv.icon.setVisibility(isArabicWordmark ? View.GONE : View.VISIBLE);
                if (nv.arabicIcon != null) {
                    nv.arabicIcon.setText(isAsmaulHusna
                            ? getString(R.string.asmaul_husna_wordmark)
                            : getString(R.string.allahu_wordmark));
                    nv.arabicIcon.setVisibility(isArabicWordmark ? View.VISIBLE : View.GONE);
                }
                nv.itemView.setOnClickListener(v -> handleClick(pos));
            }
        }

        private void updateHabitStats(HabitVH hv) {
            com.aroet.deenalislam.managers.HabitManager.getInstance(requireContext()).getProgressForToday(new com.aroet.deenalislam.managers.HabitManager.OnProgressListener() {
                @Override
                public void onProgress(int completed, int total, int percentage) {
                    handler.post(() -> {
                        if (hv.progressRing != null) hv.progressRing.setProgress(percentage);
                        if (hv.summary != null) {
                            if (total > 0) hv.summary.setText(completed + " of " + total + " completed");
                            else hv.summary.setText("Set your goals");
                        }
                    });
                }
            });
            
            // We could also update streak here if we want to show it on the card
            // For now let's keep it simple as per the summary request
        }

        @Override public int getItemCount() { return menuNames.length; }

        class NormalVH extends RecyclerView.ViewHolder {
            TextView title, arabicIcon; ImageView icon;
            NormalVH(View v) {
                super(v);
                title = v.findViewById(R.id.menuTitle);
                icon = v.findViewById(R.id.menuIcon);
                arabicIcon = v.findViewById(R.id.menuArabicIcon);
            }
        }

        class HabitVH extends RecyclerView.ViewHolder {
            TextView title, summary, streak; 
            ImageView icon;
            ProgressBar progressRing;
            HabitVH(View v) { 
                super(v); 
                title = v.findViewById(R.id.menuTitle); 
                summary = v.findViewById(R.id.tvHabitSummary);
                streak = v.findViewById(R.id.tvStreakCount);
                icon = v.findViewById(R.id.menuIcon); 
                progressRing = v.findViewById(R.id.habitProgressRing);
            }
        }
    }

    private void handleClick(int pos) {
        FragmentActivity activity = getActivity(); if (activity == null) return;
        AdManager.showInterstitial(activity, () -> {
            Intent i = null;
            androidx.fragment.app.Fragment frag = null;
            MainActivity main = (activity instanceof MainActivity) ? (MainActivity) activity : null;

            switch (pos) {
                case 0: frag = new HabitTrackerFragment(); break;
                case 1: i = new Intent(getContext(), DuaActivity.class); break;
                case 2: frag = new TasbihFragment(); break;
                case 3: i = new Intent(getContext(), QiblaCompass.class); break;
                case 4: i = new Intent(getContext(), KalimaActivity.class); break;
                case 5: i = new Intent(getContext(), IslamicName.class); break;
                case 6: i = new Intent(getContext(), ZakatCalculatorActivity.class); break;
                case 7: i = new Intent(getContext(), NamazGuideActivity.class); break;
                case 8: i = new Intent(getContext(), SaumGuideActivity.class); break;
                case 9: i = new Intent(getContext(), PurityGuideActivity.class); break;
                case 10: i = new Intent(getContext(), AsmaulHusnaActivity.class); break;
                case 11: i = new Intent(getContext(), HajjGuideActivity.class); break;
            }
            
            if (frag != null) {
                activity.getSupportFragmentManager().beginTransaction()
                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out, android.R.anim.fade_in, android.R.anim.fade_out)
                    .replace(R.id.frameLayout, frag).addToBackStack(null).commit();
            } else if (i != null) {
                startActivity(i);
            }
        });
    }
}
