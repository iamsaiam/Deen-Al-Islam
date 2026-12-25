package com.aroet.deenalislam.managers;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import com.google.android.ump.ConsentForm;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

/**
 * ╔════════════════════════════════════════════════════════════════╗
 * ║         CONSENT MANAGER (UMP) - PRODUCTION READY               ║
 * ║  - Handles GDPR/CCPA compliance for AdMob                      ║
 * ║  - Centralized logic for gathering user consent                ║
 * ║  - Required for Play Store release in EEA/UK                   ║
 * ╚════════════════════════════════════════════════════════════════╝
 */
public class ConsentManager {

    private static final String TAG = "ConsentManager";
    private final ConsentInformation consentInformation;

    public interface OnConsentListener {
        void onConsentFinished();
    }

    public ConsentManager(Activity activity) {
        this.consentInformation = UserMessagingPlatform.getConsentInformation(activity);
    }

    /**
     * Helper variable to determine if the app can request ads.
     */
    public boolean canRequestAds() {
        return consentInformation.canRequestAds();
    }

    /** Safe application-wide check used by every ad format before requesting. */
    public static boolean canRequestAds(Context context) {
        if (context == null) return false;
        return UserMessagingPlatform.getConsentInformation(context.getApplicationContext())
                .canRequestAds();
    }

    /**
     * Request consent information and show form if required.
     */
    public void gatherConsent(Activity activity, OnConsentListener listener) {
        // Set tag for under age of consent. false means users are not under age.
        ConsentRequestParameters params = new ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build();

        consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                () -> {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                            activity,
                            formError -> {
                                if (formError != null) {
                                    Log.w(TAG, String.format("%s: %s", formError.getErrorCode(), formError.getMessage()));
                                }
                                if (listener != null) listener.onConsentFinished();
                            }
                    );
                },
                requestConsentError -> {
                    if (requestConsentError != null) {
                        Log.w(TAG, String.format("%s: %s", requestConsentError.getErrorCode(), requestConsentError.getMessage()));
                    }
                    if (listener != null) listener.onConsentFinished();
                }
        );
    }

    /**
     * Check if privacy options (consent reset) are required for the current user.
     */
    public boolean isPrivacyOptionsRequired() {
        return consentInformation.getPrivacyOptionsRequirementStatus() ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    /**
     * Show the privacy options form (usually triggered from Settings).
     */
    public void showPrivacyOptionsForm(Activity activity, ConsentForm.OnConsentFormDismissedListener listener) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity, listener);
    }
}
