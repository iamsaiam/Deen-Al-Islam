package com.aroet.deenalislam;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.aroet.deenalislam.managers.ConsentManager;
import com.aroet.deenalislam.managers.PreferenceManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Handle the splash screen transition.
        SplashScreen.installSplashScreen(this);
        
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        // Calm, lightweight entrance animation for the transparent daripalla mark.
        View logo = findViewById(R.id.ivSplashLogo);
        View eyebrow = findViewById(R.id.tvSplashEyebrow);
        View appName = findViewById(R.id.tvAppNameSplash);
        if (logo != null) {
            logo.setAlpha(0f);
            logo.setScaleX(0.88f);
            logo.setScaleY(0.88f);
            logo.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(550L).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
        if (eyebrow != null) {
            eyebrow.setAlpha(0f);
            eyebrow.animate().alpha(1f).setStartDelay(180L).setDuration(350L).start();
        }
        if (appName != null) {
            appName.setAlpha(0f);
            appName.setTranslationY(8f);
            appName.animate().alpha(1f).translationY(0f)
                    .setStartDelay(260L).setDuration(420L).start();
        }

        // --- GOOGLE UMP CONSENT FLOW ---
        ConsentManager consentManager = new ConsentManager(this);
        consentManager.gatherConsent(this, () -> {
            if (isFinishing() || isDestroyed()) return;
            // Start ad preloading without making the user wait for an ad SDK
            // initialization/load callback before entering the app.
            AdManager.loadInterstitialAd(getApplicationContext());
            new Handler(Looper.getMainLooper()).postDelayed(this::goToNext, 150);
        });
    }

    private void goToNext() {
        if (isFinishing() || isDestroyed()) return;

        PreferenceManager pref = PreferenceManager.getInstance(this);

        Intent intent;
        if (pref.isOnboardingShown()) {
            intent = new Intent(SplashActivity.this, MainActivity.class);
        } else {
            intent = new Intent(SplashActivity.this, OnboardingActivity.class);
        }
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
