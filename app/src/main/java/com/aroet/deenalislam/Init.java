package com.aroet.deenalislam;

import android.app.Application;
import android.os.Bundle;
import com.aroet.deenalislam.managers.PreferenceManager;
import com.aroet.deenalislam.utils.NotificationHelper;
import com.google.android.gms.ads.MobileAds;
import com.google.firebase.analytics.FirebaseAnalytics;

public class Init extends Application {
   private FirebaseAnalytics mFirebaseAnalytics;

   public void onCreate() {
      super.onCreate();
      NotificationHelper.createNotificationChannels(this);
      this.mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
      this.mFirebaseAnalytics.logEvent("app_open", (Bundle)null);
      PreferenceManager.getInstance(this).applyTheme();
      // Initialize the SDK asynchronously at process startup; all ad requests
      // remain gated by UMP consent in AdManager.
      MobileAds.initialize(this, initializationStatus -> { });
   }
}
