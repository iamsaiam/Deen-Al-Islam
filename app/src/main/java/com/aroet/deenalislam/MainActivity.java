package com.aroet.deenalislam;

import android.content.DialogInterface;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.aroet.deenalislam.R.id;
import com.aroet.deenalislam.R.layout;
import com.aroet.deenalislam.managers.BillingManager;
import com.aroet.deenalislam.managers.PreferenceManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.messaging.FirebaseMessaging;
import java.util.List;

public class MainActivity extends AppCompatActivity {
   BottomNavigationView bottomNav;
   private FirebaseAnalytics mFirebaseAnalytics;
   private Fragment homeFragment;
   private Fragment quranFragment;
   private Fragment hadithFragment;
   private Fragment learningFragment;
   private Fragment settingsFragment;
   private Fragment activeFragment;
   private final ActivityResultLauncher<String[]> locationPermissionLauncher = this.registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), (result) -> {
      Boolean fineLocationGranted = (Boolean)result.getOrDefault("android.permission.ACCESS_FINE_LOCATION", false);
      if (fineLocationGranted != null && fineLocationGranted) {
         Toast.makeText(this, "Location permission granted", Toast.LENGTH_SHORT).show();
      }

   });

   protected void onCreate(Bundle savedInstanceState) {
      PreferenceManager.getInstance(this).applyTheme();
      super.onCreate(savedInstanceState);
      EdgeToEdge.enable(this);
      this.setContentView(layout.activity_main);
      this.mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
      FirebaseMessaging.getInstance().subscribeToTopic("updates");
      BillingManager.getInstance(this).startConnection((Runnable)null);
      if (savedInstanceState != null) {
         this.homeFragment = this.getSupportFragmentManager().findFragmentByTag("HomeFragment");
         this.quranFragment = this.getSupportFragmentManager().findFragmentByTag("QuranFragment");
         this.hadithFragment = this.getSupportFragmentManager().findFragmentByTag("HadithFragment");
         this.learningFragment = this.getSupportFragmentManager().findFragmentByTag("NamazLearningFragment");
         this.settingsFragment = this.getSupportFragmentManager().findFragmentByTag("SettingsFragment");

         for(Fragment f : this.getSupportFragmentManager().getFragments()) {
            if (f.isVisible()) {
               this.activeFragment = f;
               break;
            }
         }
      }

      if (this.homeFragment == null) {
         this.homeFragment = new HomeFragment();
      }

      if (this.quranFragment == null) {
         this.quranFragment = new QuranFragment();
      }

      if (this.hadithFragment == null) {
         this.hadithFragment = new HadithFragment();
      }

      if (this.learningFragment == null) {
         this.learningFragment = new NamazLearningFragment();
      }

      if (this.settingsFragment == null) {
         this.settingsFragment = new SettingsFragment();
      }

      WindowCompat.setDecorFitsSystemWindows(this.getWindow(), false);
      this.bottomNav = (BottomNavigationView)this.findViewById(id.bottomNav);
      this.bottomNav.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
      this.bottomNav.setItemHorizontalTranslationEnabled(false);
      if (savedInstanceState == null) {
         this.getSupportFragmentManager().beginTransaction().add(id.frameLayout, this.settingsFragment, "SettingsFragment").hide(this.settingsFragment).add(id.frameLayout, this.hadithFragment, "HadithFragment").hide(this.hadithFragment).add(id.frameLayout, this.quranFragment, "QuranFragment").hide(this.quranFragment).add(id.frameLayout, this.learningFragment, "NamazLearningFragment").hide(this.learningFragment).add(id.frameLayout, this.homeFragment, "HomeFragment").commit();
         this.activeFragment = this.homeFragment;
         this.bottomNav.setSelectedItemId(id.nav_home);
      }

      this.checkLocationPermission();
      this.bottomNav.setOnItemSelectedListener((item) -> {
         int itemId = item.getItemId();
         if (itemId == id.nav_home) {
            this.switchFragment(this.homeFragment);
         } else if (itemId == id.nav_quran) {
            this.switchFragment(this.quranFragment);
            this.setLightStatusBar(false);
         } else if (itemId == id.nav_hadith) {
            this.switchFragment(this.hadithFragment);
            this.setLightStatusBar(false);
         } else if (itemId == id.nav_learn) {
            this.switchFragment(this.learningFragment);
            this.setLightStatusBar(false);
         }

         return true;
      });
      this.getSupportFragmentManager().addOnBackStackChangedListener(() -> {
         Fragment currentVisible = null;
         List<Fragment> fragments = this.getSupportFragmentManager().getFragments();

         for(int i = fragments.size() - 1; i >= 0; --i) {
            Fragment f = (Fragment)fragments.get(i);
            if (f != null && f.isVisible()) {
               currentVisible = f;
               break;
            }
         }

         if (currentVisible != null) {
            this.activeFragment = currentVisible;
         }

      });
      this.getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
         public void handleOnBackPressed() {
            int backStackCount = MainActivity.this.getSupportFragmentManager().getBackStackEntryCount();
            if (backStackCount > 0) {
               MainActivity.this.getSupportFragmentManager().popBackStackImmediate();
            } else {
               if (MainActivity.this.activeFragment != null && MainActivity.this.activeFragment != MainActivity.this.homeFragment) {
                  MainActivity.this.bottomNav.setSelectedItemId(id.nav_home);
                  MainActivity.this.switchFragment(MainActivity.this.homeFragment);
               } else {
                  MainActivity.this.showExitDialog();
               }

            }
         }
      });
      AdManager.loadInterstitialAd(this);
   }

   public void openSettings() {
      this.switchFragment(this.settingsFragment);
   }

   private void switchFragment(Fragment fragment) {
      if (fragment != null && fragment != this.activeFragment) {
         this.getSupportFragmentManager().popBackStack((String)null, 1);
         String tag = fragment.getClass().getSimpleName();
         Bundle bundle = new Bundle();
         bundle.putString("screen_name", tag);
         bundle.putString("screen_class", tag);
         this.mFirebaseAnalytics.logEvent("screen_view", bundle);
         FragmentTransaction ft = this.getSupportFragmentManager().beginTransaction();
         ft.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
         if (this.activeFragment != null) {
            ft.hide(this.activeFragment);
         }

         ft.show(fragment).commit();
         this.activeFragment = fragment;
      }
   }

   public void setLightStatusBar(boolean isLight) {
      WindowInsetsControllerCompat windowInsetsController = WindowCompat.getInsetsController(this.getWindow(), this.getWindow().getDecorView());
      windowInsetsController.setAppearanceLightStatusBars(isLight);
   }

   private void checkLocationPermission() {
      if (ContextCompat.checkSelfPermission(this, "android.permission.ACCESS_FINE_LOCATION") != 0) {
         this.locationPermissionLauncher.launch(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"});
      }

   }

   private void showExitDialog() {
      (new MaterialAlertDialogBuilder(this)).setTitle("Exit App").setMessage("Are you sure you want to exit?").setPositiveButton("Yes", (dialog, which) -> this.finishAffinity()).setNegativeButton("No", (DialogInterface.OnClickListener)null).show();
   }
}
