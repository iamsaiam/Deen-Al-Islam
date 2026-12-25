package com.aroet.deenalislam;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.aroet.deenalislam.managers.PreferenceManager;
import androidx.annotation.NonNull;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

public class OnboardingActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private LinearLayout dotsContainer;
    private FrameLayout btnNext;
    private ImageView btnNextIcon;
    private LinearLayout btnBack;
    private TextView btnSkip;
    private TextView tvGetStarted;

    private static final int PAGE_COUNT = 3;

    // Onboarding data
    private final int[] icons = {
        R.drawable.dashboard_daripalla,
        R.drawable.ic_quran,
        R.drawable.ic_prayer_moon
    };
    private final int[] backgrounds = {
        R.drawable.bg_onboard_page1,
        R.drawable.bg_onboard_page2,
        R.drawable.bg_onboard_page3
    };
    private final String[] arabicTexts = {
        "بِسْمِ اللّٰهِ الرَّحْمَنِ الرَّحِيمِ",
        "اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ",
        "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا"
    };
    private final String[] titles = {
        "A calmer way to practice",
        "Read the Qur'an with clarity",
        "Stay in rhythm with prayer"
    };
    private final String[] subtitles = {
        "Qur'an, hadith, duas, prayer tools and more — beautifully in one place.",
        "Explore 114 surahs with Arabic, English meaning, pronunciation and bookmarks.",
        "Location-aware prayer times, Qibla and guidance for every salah."
    };
    private final int[] iconTints = {
        R.color.brand_accent,
        R.color.colorLightMint,
        R.color.brand_primary
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Fullscreen
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );

        setContentView(R.layout.activity_onboarding);

        viewPager     = findViewById(R.id.viewPager);
        dotsContainer = findViewById(R.id.dotsContainer);
        btnNext       = findViewById(R.id.btnNext);
        btnNextIcon   = findViewById(R.id.btnNextIcon);
        btnBack       = findViewById(R.id.btnBack);
        btnSkip       = findViewById(R.id.btnSkip);
        tvGetStarted  = findViewById(R.id.tvGetStarted);

        viewPager.setAdapter(new OnboardAdapter());
        viewPager.setPageTransformer(new DepthTransformer());

        setupDots(0);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                setupDots(position);
                updateNavButtons(position);
            }
        });

        btnNext.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current < PAGE_COUNT - 1) {
                viewPager.setCurrentItem(current + 1, true);
            } else {
                goToMain();
            }
        });

        btnBack.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current > 0) viewPager.setCurrentItem(current - 1, true);
        });

        btnSkip.setOnClickListener(v -> goToMain());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                int current = viewPager.getCurrentItem();
                if (current > 0) {
                    viewPager.setCurrentItem(current - 1, true);
                } else {
                    finishAffinity();
                }
            }
        });
    }

    private void setupDots(int activePage) {
        dotsContainer.removeAllViews();
        for (int i = 0; i < PAGE_COUNT; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp;
            if (i == activePage) {
                lp = new LinearLayout.LayoutParams(
                    dpToPx(24), dpToPx(8));
                dot.setBackground(getDrawable(R.drawable.bg_dot_active_onboard));
            } else {
                lp = new LinearLayout.LayoutParams(
                    dpToPx(8), dpToPx(8));
                dot.setBackground(getDrawable(R.drawable.bg_dot_inactive_onboard));
            }
            lp.setMarginEnd(dpToPx(6));
            dot.setLayoutParams(lp);
            dotsContainer.addView(dot);
        }
    }

    private void updateNavButtons(int position) {
        // Back button
        btnBack.setVisibility(position > 0 ? View.VISIBLE : View.INVISIBLE);
        btnBack.setAlpha(position > 0 ? 1f : 0f);

        if (position == PAGE_COUNT - 1) {
            // Transition to "Get Started"
            if (btnNextIcon.getVisibility() == View.VISIBLE) {
                btnNextIcon.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                    btnNextIcon.setVisibility(View.GONE);
                    tvGetStarted.setVisibility(View.VISIBLE);
                    tvGetStarted.setAlpha(0f);
                    tvGetStarted.animate().alpha(1f).setDuration(200).start();
                }).start();
                
                // Expand button
                ValueAnimator animator = ValueAnimator.ofInt(btnNext.getWidth(), dpToPx(180));
                animator.addUpdateListener(animation -> {
                    ViewGroup.LayoutParams p = btnNext.getLayoutParams();
                    p.width = (int) animation.getAnimatedValue();
                    btnNext.setLayoutParams(p);
                });
                animator.setDuration(400);
                animator.setInterpolator(new AccelerateDecelerateInterpolator());
                animator.start();
            }
        } else {
            // Transition back to arrow icon
            if (tvGetStarted.getVisibility() == View.VISIBLE) {
                tvGetStarted.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                    tvGetStarted.setVisibility(View.GONE);
                    btnNextIcon.setVisibility(View.VISIBLE);
                    btnNextIcon.setAlpha(0f);
                    btnNextIcon.animate().alpha(1f).setDuration(200).start();
                }).start();

                // Shrink button
                ValueAnimator animator = ValueAnimator.ofInt(btnNext.getWidth(), dpToPx(64));
                animator.addUpdateListener(animation -> {
                    ViewGroup.LayoutParams p = btnNext.getLayoutParams();
                    p.width = (int) animation.getAnimatedValue();
                    btnNext.setLayoutParams(p);
                });
                animator.setDuration(400);
                animator.setInterpolator(new AccelerateDecelerateInterpolator());
                animator.start();
            }
        }
    }

    private void goToMain() {
        // Request Permissions before finishing
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
                }, 100);
            } else {
                ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                }, 100);
            }
            return;
        }
        proceedToMain();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            // Even if denied, we proceed, but we tried.
            proceedToMain();
        }
    }

    private void proceedToMain() {
        // Mark onboarding as shown using centralized PreferenceManager
        PreferenceManager.getInstance(this).setOnboardingShown(true);

        // Fade out and go to main
        getWindow().getDecorView().animate()
            .alpha(0f)
            .setDuration(350)
            .withEndAction(() -> {
                startActivity(new Intent(this, MainActivity.class));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }).start();
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    // =========== ADAPTER ===========
    private class OnboardAdapter extends RecyclerView.Adapter<OnboardVH> {

        @NonNull
        @Override
        public OnboardVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_onboard_page, parent, false);
            return new OnboardVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull OnboardVH h, int position) {
            h.bg.setBackground(getDrawable(backgrounds[position]));
            
            h.largeArabic.setVisibility(View.GONE);
            h.iconContainer.setVisibility(View.VISIBLE);
            h.icon.setImageResource(icons[position]);
            h.icon.setColorFilter(ContextCompat.getColor(h.itemView.getContext(), iconTints[position]));
            
            h.arabicText.setText(arabicTexts[position]);
            h.title.setText(titles[position]);
            h.subtitle.setText(subtitles[position]);
        }

        @Override
        public int getItemCount() { return PAGE_COUNT; }
    }

    static class OnboardVH extends RecyclerView.ViewHolder {
        View bg, iconContainer;
        ImageView icon;
        TextView arabicText, title, subtitle, largeArabic;

        OnboardVH(@NonNull View itemView) {
            super(itemView);
            bg            = itemView.findViewById(R.id.onboardBg);
            iconContainer = itemView.findViewById(R.id.onboardIconContainer);
            icon          = itemView.findViewById(R.id.onboardIcon);
            arabicText    = itemView.findViewById(R.id.onboardArabicText);
            title         = itemView.findViewById(R.id.onboardTitle);
            subtitle      = itemView.findViewById(R.id.onboardSubtitle);
            largeArabic   = itemView.findViewById(R.id.tvLargeArabic);
        }
    }

    // =========== PAGE TRANSFORMER ===========
    static class DepthTransformer implements ViewPager2.PageTransformer {
        private static final float MIN_SCALE = 0.9f;

        @Override
        public void transformPage(@NonNull View page, float position) {
            int pageWidth = page.getWidth();
            View icon = page.findViewById(R.id.onboardIconContainer);
            View largeArabic = page.findViewById(R.id.tvLargeArabic);
            View title = page.findViewById(R.id.onboardTitle);
            View subtitle = page.findViewById(R.id.onboardSubtitle);
            View arabic = page.findViewById(R.id.onboardArabicText);

            if (position < -1) {
                page.setAlpha(0f);
            } else if (position <= 0) { // [-1, 0]
                page.setAlpha(1f);
                page.setTranslationX(0f);
                page.setScaleX(1f);
                page.setScaleY(1f);

                // Parallax effect
                if (icon != null) icon.setTranslationX(position * (pageWidth / 1.5f));
                if (largeArabic != null) largeArabic.setTranslationX(position * (pageWidth / 1.5f));
                if (title != null) title.setTranslationX(position * (pageWidth / 2f));
                if (subtitle != null) subtitle.setTranslationX(position * (pageWidth / 2.5f));
                if (arabic != null) arabic.setTranslationX(position * (pageWidth / 3f));

            } else if (position <= 1) { // (0, 1]
                page.setAlpha(1 - position);
                page.setTranslationX(pageWidth * -position);

                float scaleFactor = MIN_SCALE + (1 - MIN_SCALE) * (1 - Math.abs(position));
                page.setScaleX(scaleFactor);
                page.setScaleY(scaleFactor);

                // Parallax effect
                if (icon != null) icon.setTranslationX(position * (pageWidth / 1.5f));
                if (largeArabic != null) largeArabic.setTranslationX(position * (pageWidth / 1.5f));
                if (title != null) title.setTranslationX(position * (pageWidth / 2f));
                if (subtitle != null) subtitle.setTranslationX(position * (pageWidth / 2.5f));
                if (arabic != null) arabic.setTranslationX(position * (pageWidth / 3f));

            } else {
                page.setAlpha(0f);
            }
        }
    }
}
