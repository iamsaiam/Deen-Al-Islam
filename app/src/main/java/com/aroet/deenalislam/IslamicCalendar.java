package com.aroet.deenalislam;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.aroet.deenalislam.utils.DateManager;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class IslamicCalendar extends AppCompatActivity {

    LinearLayout weekDaysRow;
    TextView tvHijriMonthYear, tvEngMonthRange, btnSwitch, tvGregorianCard, tvIslamicCard;
    TextView tvHeroDayLabel, tvHeroHijriDay;
    ImageView btnBack, btnPrevMonth, btnNextMonth, btnPrevYear, btnNextYear;
    View layoutDropdown;
    GridLayout calendarGrid;
    private FirebaseAnalytics mFirebaseAnalytics;

    boolean isGregorianMode = true;
    Calendar currentViewCalendar;
    private float swipeDownX;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_islamic_calendar);

            mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
            Bundle bundle = new Bundle();
            bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "Islamic Calendar");
            bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "IslamicCalendar");
            mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
            
            // Calendar top is dark Navy, so ensure status bar icons are LIGHT
            setLightStatusBar(false);

            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
            
            initViews();
            currentViewCalendar = Calendar.getInstance();

            MaterialToolbar toolbar = findViewById(R.id.toolbar);
            toolbar.setNavigationOnClickListener(v -> finish());
            
            setupWeekDays();
            
            setupCalendarSwipe();
            renderCalendarGrid();
            updateCalendarDisplay();
            
            btnSwitch.setOnClickListener(v -> {
                isGregorianMode = !isGregorianMode;
                btnSwitch.setText(isGregorianMode ? "⇌ Gregorian" : "⇌ Islamic");
                renderCalendarGrid();
            });
            
        layoutDropdown.setOnClickListener(v -> {
            showMonthYearPicker();
        });
            
            btnPrevMonth.setOnClickListener(v -> {
                changeMonth(-1);
            });
            
            btnNextMonth.setOnClickListener(v -> {
                changeMonth(1);
            });
            
            btnPrevYear.setOnClickListener(v -> {
                Calendar target = (Calendar) currentViewCalendar.clone();
                target.add(Calendar.YEAR, -1);
                jumpToDate(target);
            });
            
            btnNextYear.setOnClickListener(v -> {
                Calendar target = (Calendar) currentViewCalendar.clone();
                target.add(Calendar.YEAR, 1);
                jumpToDate(target);
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void jumpToDate(Calendar target) {
        currentViewCalendar = (Calendar) target.clone();
        renderCalendarGrid();
        updateCalendarDisplay();
    }

    private void changeMonth(int amount) {
        currentViewCalendar.add(Calendar.MONTH, amount);
        updateCalendarDisplay();
        renderCalendarGrid();
        calendarGrid.setAlpha(0.55f);
        calendarGrid.setTranslationX(amount > 0 ? 24f : -24f);
        calendarGrid.animate().alpha(1f).translationX(0f).setDuration(220)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void initViews() {
        calendarGrid = findViewById(R.id.calendarGrid);
        weekDaysRow = findViewById(R.id.weekDaysRow);
        tvHijriMonthYear = findViewById(R.id.tvHijriMonthYear);
        tvEngMonthRange = findViewById(R.id.tvEngMonthRange);
        tvHeroDayLabel = findViewById(R.id.tvHeroDayLabel);
        tvHeroHijriDay = findViewById(R.id.tvHeroHijriDay);
        btnSwitch = findViewById(R.id.btnSwitch);
        btnBack = findViewById(R.id.btnBack);
        layoutDropdown = findViewById(R.id.layoutDropdown);

        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
        btnPrevYear = findViewById(R.id.btnPrevYear);
        btnNextYear = findViewById(R.id.btnNextYear);

    }

    private void updateCalendarDisplay() {
        updateHeaderInfo(currentViewCalendar);
    }

    private void setupCalendarSwipe() {
        if (calendarGrid == null) return;
        calendarGrid.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    swipeDownX = event.getX();
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    float delta = event.getX() - swipeDownX;
                    if (Math.abs(delta) > dp(44)) changeMonth(delta < 0 ? 1 : -1);
                    view.performClick();
                    return true;
            }
            return true;
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void renderCalendarGrid() {
        if (calendarGrid == null) return;
        calendarGrid.removeAllViews();
        Calendar cursor = (Calendar) currentViewCalendar.clone();
        cursor.set(Calendar.DAY_OF_MONTH, 1);
        int firstDay = cursor.get(Calendar.DAY_OF_WEEK) - 1;
        cursor.add(Calendar.DAY_OF_MONTH, -firstDay);

        for (int index = 0; index < 42; index++) {
            String gregorian = String.valueOf(cursor.get(Calendar.DAY_OF_MONTH));
            String hijri = DateManager.getHijriDayOnly(cursor);
            boolean today = sameDay(cursor, Calendar.getInstance());
            boolean currentMonth = cursor.get(Calendar.MONTH) == currentViewCalendar.get(Calendar.MONTH)
                    && cursor.get(Calendar.YEAR) == currentViewCalendar.get(Calendar.YEAR);

            View day = LayoutInflater.from(this).inflate(R.layout.item_calendar_day, calendarGrid, false);
            TextView main = day.findViewById(R.id.tvMainDate);
            TextView sub = day.findViewById(R.id.tvSubDate);
            main.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD);
            sub.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.NORMAL);
            main.setText(isGregorianMode ? gregorian : hijri);
            sub.setText(isGregorianMode ? hijri : gregorian);
            day.setActivated(today);

            if (today) {
                main.setTextColor(Color.WHITE);
                sub.setTextColor(ContextCompat.getColor(this, R.color.colorLightGold));
            } else {
                main.setTextColor(currentMonth ? (isDarkMode() ? Color.WHITE
                        : ContextCompat.getColor(this, R.color.text_title))
                        : (isDarkMode() ? ContextCompat.getColor(this, R.color.colorTextSecondary)
                        : ContextCompat.getColor(this, R.color.text_body)));
                sub.setTextColor(isDarkMode() ? ContextCompat.getColor(this, R.color.colorBrightMint)
                        : ContextCompat.getColor(this, R.color.brand_primary));
                float alpha = currentMonth ? 1f : 0.72f;
                main.setAlpha(alpha);
                sub.setAlpha(alpha);
            }

            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(index / 7), GridLayout.spec(index % 7, 1f));
            params.width = 0;
            params.height = dp(64);
            calendarGrid.addView(day, params);
            cursor.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private boolean sameDay(Calendar first, Calendar second) {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }

    private void setupWeekDays() {
        if (weekDaysRow == null) return;
        weekDaysRow.removeAllViews();
        String[] names = {"SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"};
        for (String name : names) {
            TextView day = new TextView(this);
            day.setText(name);
            day.setGravity(android.view.Gravity.CENTER);
            day.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
            day.setTextSize(11);
            day.setLetterSpacing(0.08f);
            day.setTextColor(ContextCompat.getColor(this, R.color.colorIslamicGold));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1f);
            weekDaysRow.addView(day, params);
        }
    }

    private void playIntroAnimation() {
        animateIn(findViewById(R.id.layoutDropdown), 80);
        animateIn(findViewById(R.id.calendarSurface), 160);
    }

    private void animateIn(View view, long delay) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setTranslationY(18f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public void setLightStatusBar(boolean isLight) {
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        windowInsetsController.setAppearanceLightStatusBars(isLight);
    }

    private void updateHeaderInfo(Calendar calendar) {
        SimpleDateFormat sdfEng = new SimpleDateFormat("MMMM, yyyy", Locale.ENGLISH);
        tvEngMonthRange.setText(sdfEng.format(calendar.getTime()));

        String hMonth = DateManager.getHijriMonthName(calendar);
        String hYear = DateManager.getHijriYear(calendar);
        tvHijriMonthYear.setText(hMonth + ", " + hYear);
        if (tvHeroHijriDay != null) {
            String day = DateManager.getHijriDayOnly(calendar);
            try {
                tvHeroHijriDay.setText(String.format(Locale.ENGLISH, "%02d", Integer.parseInt(day)));
            } catch (NumberFormatException ignored) {
                tvHeroHijriDay.setText(day);
            }
        }
        if (tvHeroDayLabel != null) {
            SimpleDateFormat dayName = new SimpleDateFormat("EEEE", Locale.ENGLISH);
            tvHeroDayLabel.setText("MONTH FOCUS • " + dayName.format(calendar.getTime()).toUpperCase(Locale.ENGLISH));
        }

        SimpleDateFormat sdfCard = new SimpleDateFormat("MMMM dd, yyyy", Locale.ENGLISH);
        if (tvGregorianCard != null) tvGregorianCard.setText(sdfCard.format(calendar.getTime()));

        String fullHijri = hMonth + " " + DateManager.getHijriDayOnly(calendar) + ", " + hYear;
        if (tvIslamicCard != null) tvIslamicCard.setText(fullHijri);
    }

    private void showMonthYearPicker() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_month_year_picker, null);
        NumberPicker monthPicker = view.findViewById(R.id.monthPicker);
        NumberPicker yearPicker = view.findViewById(R.id.yearPicker);
        Button btnConfirm = view.findViewById(R.id.btnConfirm);

        String[] hijriMonths = {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"};
        monthPicker.setMinValue(0); monthPicker.setMaxValue(11);
        monthPicker.setDisplayedValues(hijriMonths);

        int currentHMonthIndex = 0;
        String curHMonth = DateManager.getHijriMonthName(currentViewCalendar);
        for (int i = 0; i < hijriMonths.length; i++) {
            if (hijriMonths[i].equalsIgnoreCase(curHMonth)) { currentHMonthIndex = i; break; }
        }
        monthPicker.setValue(currentHMonthIndex);

        int currentHYear = Integer.parseInt(DateManager.getHijriYear(currentViewCalendar));
        yearPicker.setMinValue(1350); yearPicker.setMaxValue(1550);
        yearPicker.setValue(currentHYear);

        btnConfirm.setOnClickListener(v -> {
            updateCalendarToSelectedMonth(monthPicker.getValue(), yearPicker.getValue());
            dialog.dismiss();
        });
        dialog.setContentView(view);
        dialog.show();
    }

    private void updateCalendarToSelectedMonth(int hijriMonthIndex, int hijriYear) {
        String[] hijriMonths = {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"};
        String targetMonth = hijriMonths[hijriMonthIndex];
        Calendar searchCal = Calendar.getInstance();
        searchCal.set(Calendar.YEAR, hijriYear + 579);
        searchCal.set(Calendar.MONTH, 0);
        searchCal.set(Calendar.DAY_OF_MONTH, 1);

        for (int i = 0; i < 450; i++) {
            if (DateManager.getHijriMonthName(searchCal).equalsIgnoreCase(targetMonth) &&
                    DateManager.getHijriYear(searchCal).equals(String.valueOf(hijriYear))) {
                jumpToDate(searchCal);
                break;
            }
            searchCal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private class WeekNameAdapter extends RecyclerView.Adapter<WeekNameAdapter.ViewHolder> {
        String[] weeks = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new ViewHolder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_week_day, p, false));
        }
        @Override public void onBindViewHolder(@NonNull ViewHolder h, int p) { 
            h.tvWeek.setText(weeks[p]); 
        }
        @Override public int getItemCount() { return 7; }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvWeek;
            ViewHolder(View v) { super(v); tvWeek = v.findViewById(R.id.tvWeekName); }
        }
    }

    private boolean isDarkMode() {
        int nightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    public static class DateModel {
        public String engDate, hijriDate;
        public boolean isToday, isCurrentMonth;
        public DateModel(String e, String h, boolean t, boolean c) { engDate=e; hijriDate=h; isToday=t; isCurrentMonth=c; }
    }
}
