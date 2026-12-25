package com.aroet.deenalislam;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import com.aroet.deenalislam.managers.ConsentManager;
import com.aroet.deenalislam.managers.PreferenceManager;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

public class AdManager {

    private Activity activity;
    private ViewGroup container;
    
    // Ads
    private com.google.android.gms.ads.AdView admobAdView;

    private int retryCount = 0;
    private static final int MAX_RETRY = 2;

    private static InterstitialAd mInterstitialAd;
    
    private static int clickCount = 0;
    private static final int INTERSTITIAL_THRESHOLD = 5; // Balanced for income & UX
    private static long lastAdShownTime = 0;
    private static final long MIN_AD_INTERVAL = 30000; // 30 seconds minimum between ads

    private static boolean isPreloading = false;


    // ================= CONSTRUCTOR =================
    public AdManager(Activity activity, ViewGroup container) {
        this.activity = activity;
        this.container = container;
    }

    // ================= ADMOB BANNER =================
    public void loadAdmobBannerAd() {
        // Wait until the banner host has its final width so adaptive ads never
        // render with an artificial 40dp inset or overflow the parent.
        if (activity == null || isActivityFinished()) return;
        if (container != null) {
            ViewGroup host = container;
            host.post(() -> {
                if (activity == null || isActivityFinished() || container != host) return;
                loadAdmobBannerAd(getAdSize());
            });
        } else {
            loadAdmobBannerAd(getAdSize());
        }
    }

    public void loadAdmobBannerAd(AdSize adSize) {
        if (activity == null || isActivityFinished() || !shouldShowAds(activity)) {
            if (container != null) container.setVisibility(View.GONE);
            return;
        }

        if (admobAdView == null) {
            admobAdView = new com.google.android.gms.ads.AdView(activity);
            admobAdView.setAdUnitId(activity.getString(R.string.admob_BANNER_UNIT_ID));
            admobAdView.setAdSize(adSize);
        }

        if (container != null) {
            container.removeAllViews();
            container.addView(admobAdView);
        }

        AdRequest adRequest = new AdRequest.Builder().build();
        admobAdView.setAdListener(new com.google.android.gms.ads.AdListener() {
            @Override
            public void onAdLoaded() {
                retryCount = 0;
                if (container != null) container.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAdFailedToLoad(@NonNull com.google.android.gms.ads.LoadAdError error) {
                Log.e("AdManager", "AdMob Banner Failed: " + error.getMessage());
                if (isActivityFinished()) return;
                
                retryCount++;
                if (retryCount <= MAX_RETRY && isNetworkAvailable(activity)) {
                    admobAdView.postDelayed(() -> {
                        if (!isActivityFinished()) loadAdmobBannerAd(adSize);
                    }, 8000); // Slightly longer retry for better battery
                } else {
                    if (container != null) container.setVisibility(View.GONE);
                }
            }
        });
        // Register callbacks before requesting the ad so a fast response cannot
        // arrive before visibility/fallback handling is attached.
        admobAdView.loadAd(adRequest);
    }

    private boolean isActivityFinished() {
        return activity == null || activity.isFinishing() || activity.isDestroyed();
    }

    // ================= LIFECYCLE =================
    public void onPause() {
        if (admobAdView != null) admobAdView.pause();
    }

    public void onResume() {
        if (admobAdView != null) admobAdView.resume();
    }

    public void onDestroy() {
        if (admobAdView != null) {
            if (container != null) container.removeView(admobAdView);
            admobAdView.destroy();
            admobAdView = null;
        }
        activity = null;
        container = null;
    }

    // ================= INTERSTITIAL LOAD =================
    public static void loadInterstitialAd(Context context) {
        if (context == null || !shouldShowAds(context) || mInterstitialAd != null || isPreloading) return;

        final Context appContext = context.getApplicationContext();
        isPreloading = true;
        // Try AdMob first
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(appContext, appContext.getString(R.string.admob_INTERSTITIAL_UNIT_ID), adRequest,
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull InterstitialAd interstitialAd) {
                        mInterstitialAd = interstitialAd;
                        isPreloading = false;
                        Log.i("AdManager", "AdMob Interstitial Loaded");
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        mInterstitialAd = null;
                        isPreloading = false;
                        Log.e("AdManager", "AdMob Interstitial Failed: " + loadAdError.getMessage());
                    }
                });
    }

    // ================= SHOW INTERSTITIAL WITH COUNTER =================
    public static void showInterstitial(Activity activity) {
        showInterstitial(activity, null);
    }

    public static void showInterstitial(Activity activity, Runnable onAdDismissed) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onAdDismissed != null) onAdDismissed.run();
            return;
        }

        if (!shouldShowAds(activity)) {
            if (onAdDismissed != null) onAdDismissed.run();
            return;
        }

        clickCount++;
        long currentTime = System.currentTimeMillis();
        boolean canShowAd = (clickCount >= INTERSTITIAL_THRESHOLD) && (currentTime - lastAdShownTime > MIN_AD_INTERVAL);

        if (canShowAd && mInterstitialAd != null) {
            mInterstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    mInterstitialAd = null;
                    clickCount = 0;
                    lastAdShownTime = System.currentTimeMillis();
                    if (onAdDismissed != null) onAdDismissed.run();
                    loadInterstitialAd(activity.getApplicationContext());
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                    mInterstitialAd = null;
                    clickCount = 0;
                    if (onAdDismissed != null) onAdDismissed.run();
                    loadInterstitialAd(activity.getApplicationContext());
                }
            });
            mInterstitialAd.show(activity);
        } else {
            if (onAdDismissed != null) onAdDismissed.run();
            // Try preloading if null
            if (mInterstitialAd == null && shouldShowAds(activity)) {
                loadInterstitialAd(activity.getApplicationContext());
            }
        }
    }

    public static void showInterstitialSync(Activity activity, Runnable onAdDismissed) {
        if (!shouldShowAds(activity)) {
            if (onAdDismissed != null) onAdDismissed.run();
            return;
        }
        
        if (mInterstitialAd != null) {
            showInterstitial(activity, onAdDismissed);
        } else {
            if (onAdDismissed != null) onAdDismissed.run();
            loadInterstitialAd(activity);
        }
    }


    // ================= AD SIZE =================
    private AdSize getAdSize() {
        android.util.DisplayMetrics displayMetrics = activity.getResources().getDisplayMetrics();
        int adWidthPixels = container != null && container.getWidth() > 0
                ? container.getWidth() : displayMetrics.widthPixels;
        float density = displayMetrics.density;

        int adWidth = Math.max(1, (int) (adWidthPixels / density));
        
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidth);
    }

    // ================= INTERNET CHECK =================
    public static boolean isNetworkAvailable(Context context) {
        if (context == null) return false;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        android.net.Network network = cm.getActiveNetwork();
        if (network == null) return false;
        android.net.NetworkCapabilities cap = cm.getNetworkCapabilities(network);
        return cap != null && cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    public static boolean shouldShowAds(Context context) {
        return context != null
                && "ON".equals(context.getString(R.string.show_admob_ad))
                && isNetworkAvailable(context)
                && ConsentManager.canRequestAds(context)
                && !PreferenceManager.getInstance(context).isPremium();
    }
}
