package com.aroet.deenalislam.managers;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public class PreferenceManager {
   private static final String PREF_NAME = "settings";
   public static final String KEY_LANGUAGE = "app_language";
   public static final String KEY_PRAYER_REMINDER = "prayer_reminder";
   public static final String KEY_TASBIH_VIBRATE = "tasbih_vibrate";
   public static final String KEY_CALC_METHOD = "calculation_method";
   public static final String KEY_ONBOARDING_SHOWN = "onboarding_shown";
   public static final String KEY_IS_PREMIUM = "is_premium";
   private static PreferenceManager instance;
   private final SharedPreferences prefs;

   private PreferenceManager(Context context) {
      this.prefs = context.getApplicationContext().getSharedPreferences("settings", 0);
      this.migrateIfNeeded(context);
   }

   public static synchronized PreferenceManager getInstance(Context context) {
      if (instance == null) {
         instance = new PreferenceManager(context);
      }

      return instance;
   }

   private void migrateIfNeeded(Context context) {
      if (!this.prefs.contains("onboarding_shown")) {
         SharedPreferences oldPrefs = context.getSharedPreferences("app_prefs", 0);
         if (oldPrefs.contains("onboarding_shown")) {
            boolean shown = oldPrefs.getBoolean("onboarding_shown", false);
            this.prefs.edit().putBoolean("onboarding_shown", shown).apply();
         }
      }

   }

   public boolean isOnboardingShown() {
      return this.prefs.getBoolean("onboarding_shown", false);
   }

   public void setOnboardingShown(boolean shown) {
      this.prefs.edit().putBoolean("onboarding_shown", shown).apply();
   }

   public boolean isFirstLaunch() {
      return !this.prefs.contains("onboarding_shown");
   }

   public void applyTheme() {
      AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
   }

   public void setLanguage(String langCode) {
      this.prefs.edit().putString("app_language", langCode).apply();
   }

   public String getLanguage() {
      return this.prefs.getString("app_language", "en");
   }

   public void setPrayerReminderEnabled(boolean enabled) {
      this.prefs.edit().putBoolean("prayer_reminder", enabled).apply();
   }

   public boolean isPrayerReminderEnabled() {
      return this.prefs.getBoolean("prayer_reminder", true);
   }

   public void setTasbihVibrateEnabled(boolean enabled) {
      this.prefs.edit().putBoolean("tasbih_vibrate", enabled).apply();
   }

   public boolean isTasbihVibrateEnabled() {
      return this.prefs.getBoolean("tasbih_vibrate", true);
   }

   public int getCalculationMethod() {
      return this.prefs.getInt("calculation_method", 1);
   }

   public void setCalculationMethod(int method) {
      this.prefs.edit().putInt("calculation_method", method).apply();
   }

   public boolean isPremium() {
      return this.prefs.getBoolean("is_premium", false);
   }

   public void setPremium(boolean premium) {
      this.prefs.edit().putBoolean("is_premium", premium).apply();
   }
}
