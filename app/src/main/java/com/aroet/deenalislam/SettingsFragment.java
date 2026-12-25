package com.aroet.deenalislam;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build.VERSION;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat.Type;
import androidx.fragment.app.Fragment;
import com.aroet.deenalislam.R.id;
import com.aroet.deenalislam.R.layout;
import com.aroet.deenalislam.R.string;
import com.aroet.deenalislam.managers.BillingManager;
import com.aroet.deenalislam.managers.ConsentManager;
import com.aroet.deenalislam.managers.PrayerAlarmManager;
import com.aroet.deenalislam.managers.PreferenceManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class SettingsFragment extends Fragment implements BillingManager.BillingListener {
   private PreferenceManager prefManager;
   private Switch prayerSwitch;
   private final ActivityResultLauncher<String> requestNotificationLauncher = this.registerForActivityResult(new ActivityResultContracts.RequestPermission(), (isGranted) -> {
      if (isGranted) {
         this.checkExactAlarmAndEnable();
      } else {
         if (this.prayerSwitch != null) {
            this.prayerSwitch.setChecked(false);
         }

         Toast.makeText(this.requireContext(), "Notification permission is required for prayer alerts", Toast.LENGTH_SHORT).show();
      }

   });

   public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
      View v = inflater.inflate(layout.fragment_settings, container, false);
      View header = v.findViewById(id.settingsHeader);
      if (header != null) {
         ViewCompat.setOnApplyWindowInsetsListener(header, (view, insets) -> {
            Insets systemBars = insets.getInsets(Type.systemBars());
            view.setPadding(view.getPaddingLeft(), systemBars.top + (int)(16.0F * this.getResources().getDisplayMetrics().density), view.getPaddingRight(), view.getPaddingBottom());
            return insets;
         });
      }

      this.prefManager = PreferenceManager.getInstance(this.requireContext());
      if (this.getActivity() instanceof MainActivity) {
         ((MainActivity)this.getActivity()).setLightStatusBar(false);
      }

      this.initUI(v);
      this.setupListeners(v);
      this.updateUIStates();
      BillingManager.getInstance(this.requireContext()).setListener(this);
      return v;
   }

   public void onPremiumPurchased() {
      if (this.isAdded()) {
         this.requireActivity().runOnUiThread(() -> {
            this.updateUIStates();
            Toast.makeText(this.getContext(), "Premium Activated! Ads Removed.", Toast.LENGTH_LONG).show();
         });
      }

   }

   public void onDestroyView() {
      super.onDestroyView();
      BillingManager.getInstance(this.requireContext()).setListener(null);
   }

   private void initUI(View v) {
      this.prayerSwitch = v.findViewById(id.switchPrayerAlert);
      TextView appVersion = v.findViewById(R.id.tvAppVersion);
      if (appVersion != null) {
         appVersion.setText("Version " + getAppVersionName());
      }
   }

   @SuppressWarnings("deprecation")
   private String getAppVersionName() {
      try {
         PackageInfo packageInfo = this.requireContext().getPackageManager()
               .getPackageInfo(this.requireContext().getPackageName(), 0);
         return packageInfo.versionName == null ? "Unknown" : packageInfo.versionName;
      } catch (PackageManager.NameNotFoundException e) {
         return "Unknown";
      }
   }

   private void setupListeners(View v) {
      v.findViewById(id.itemPremium).setOnClickListener((view) -> {
         String message = this.prefManager.isPremium() ? this.getString(string.premium_active) : this.getString(string.premium_coming_soon);
         Toast.makeText(this.requireContext(), message, Toast.LENGTH_SHORT).show();
      });
      if (this.prayerSwitch != null) {
         this.prayerSwitch.setOnCheckedChangeListener((btn, checked) -> {
            if (checked) {
               this.checkNotificationPermissionAndEnable();
            } else {
               this.prefManager.setPrayerReminderEnabled(false);
               (new PrayerAlarmManager(this.requireContext())).cancelAllAlarms();
            }

         });
      }

      Switch tasbihSwitch = v.findViewById(id.switchTasbihVibrate);
      if (tasbihSwitch != null) {
         tasbihSwitch.setChecked(this.prefManager.isTasbihVibrateEnabled());
         tasbihSwitch.setOnCheckedChangeListener((btn, checked) -> this.prefManager.setTasbihVibrateEnabled(checked));
      }

      v.findViewById(id.itemPrivacy).setOnClickListener((view) -> this.openUrl("https://iamsaiam.github.io/privacy-policy/"));
      ConsentManager consentManager = new ConsentManager(this.requireActivity());
      View privacyItem = v.findViewById(id.itemPrivacySettings);
      View privacyDivider = v.findViewById(id.viewPrivacyDivider);
      if (consentManager.isPrivacyOptionsRequired()) {
         privacyItem.setVisibility(View.VISIBLE);
         privacyDivider.setVisibility(View.VISIBLE);
         privacyItem.setOnClickListener((view) -> consentManager.showPrivacyOptionsForm(this.requireActivity(), (formError) -> {
               if (formError != null) {
                  Toast.makeText(this.getContext(), "Error: " + formError.getMessage(), Toast.LENGTH_SHORT).show();
               }

            }));
      }

   }

   private void updateUIStates() {
      if (this.getView() != null) {
         if (this.prefManager.isPremium()) {
            TextView tvPremiumTitle = this.getView().findViewById(id.tvPremiumTitle);
            TextView tvPremiumDesc = this.getView().findViewById(id.tvPremiumDesc);
            View ivArrow = this.getView().findViewById(id.ivPremiumArrow);
            if (tvPremiumTitle != null) {
               tvPremiumTitle.setText("Premium Active");
            }

            if (tvPremiumDesc != null) {
               tvPremiumDesc.setText("Thank you for your support!");
            }

            if (ivArrow != null) {
               ivArrow.setVisibility(View.GONE);
            }
         }

         if (this.prayerSwitch != null) {
            this.prayerSwitch.setChecked(this.prefManager.isPrayerReminderEnabled());
         }


      }
   }

   private void checkNotificationPermissionAndEnable() {
      if (VERSION.SDK_INT >= 33) {
         if (ContextCompat.checkSelfPermission(this.requireContext(), "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            this.requestNotificationLauncher.launch("android.permission.POST_NOTIFICATIONS");
         } else {
            this.checkExactAlarmAndEnable();
         }
      } else {
         this.checkExactAlarmAndEnable();
      }

   }

   private void checkExactAlarmAndEnable() {
      if (VERSION.SDK_INT >= 31) {
         AlarmManager am = (AlarmManager)this.requireContext().getSystemService(Context.ALARM_SERVICE);
         if (am != null && !am.canScheduleExactAlarms()) {
            (new MaterialAlertDialogBuilder(this.requireContext())).setTitle(string.exact_alarm_title).setMessage(string.exact_alarm_desc).setPositiveButton("Settings", (dialog, which) -> {
               Intent intent = new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM");
               this.startActivity(intent);
            }).setNegativeButton("Not Now", (dialog, which) -> this.enableReminders()).show();
         } else {
            this.enableReminders();
         }
      } else {
         this.enableReminders();
      }

   }

   private void enableReminders() {
      this.prefManager.setPrayerReminderEnabled(true);
      (new PrayerAlarmManager(this.requireContext())).scheduleNextAlarm();
   }

   private void openUrl(String url) {
      try {
         Intent intent = new Intent("android.intent.action.VIEW", Uri.parse(url));
         this.startActivity(intent);
      } catch (Exception var3) {
         Toast.makeText(this.getContext(), "Cannot open link", Toast.LENGTH_SHORT).show();
      }

   }
}
