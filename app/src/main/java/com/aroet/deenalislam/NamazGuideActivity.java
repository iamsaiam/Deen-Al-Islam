package com.aroet.deenalislam;

import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

public class NamazGuideActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LinearLayout tabLayout;
    private List<GuideItem> currentList = new ArrayList<>();
    private GuideAdapter adapter;
    private String selectedTab = "Steps";
    private AdManager adManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_namaz_guide);
        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        findViewById(R.id.toolbar).setOnClickListener(null); // Just in case
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerViewGuide);
        tabLayout = findViewById(R.id.tabLayout);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GuideAdapter(currentList);
        recyclerView.setAdapter(adapter);

        setupTabs();
        loadCategory("Steps");

        // Load Ads
        LinearLayout adContainer = findViewById(R.id.AdlayoutBannerContainer);
        adManager = new AdManager(this, adContainer);
        adManager.loadAdmobBannerAd();
    }

    @Override protected void onPause() { super.onPause(); if (adManager != null) adManager.onPause(); }
    @Override protected void onResume() { super.onResume(); if (adManager != null) adManager.onResume(); }
    @Override protected void onDestroy() { super.onDestroy(); if (adManager != null) adManager.onDestroy(); }

    private void setupTabs() {
        String[] categories = {"Steps", "Rakat Table", "Wudu", "Duas"};
        for (String cat : categories) {
            TextView tv = new TextView(this);
            tv.setText(cat);
            int d = (int) getResources().getDisplayMetrics().density;
            tv.setPadding(16 * d, 9 * d, 16 * d, 9 * d);
            tv.setTextSize(14f);
            tv.setAllCaps(true);
            tv.setLetterSpacing(0.05f);
            tv.setOnClickListener(v -> {
                selectedTab = cat;
                updateTabUI();
                loadCategory(cat);
            });
            tabLayout.addView(tv);
        }
        updateTabUI();
    }

    private void updateTabUI() {
        int activeColor = ContextCompat.getColor(this, R.color.colorPrimary);
        int activeBg = ContextCompat.getColor(this, R.color.tab_active_bg);
        int inactiveColor = ContextCompat.getColor(this, R.color.tab_inactive_text);

        for (int i = 0; i < tabLayout.getChildCount(); i++) {
            TextView tv = (TextView) tabLayout.getChildAt(i);
            if (tv.getText().toString().equalsIgnoreCase(selectedTab)) {
                tv.setTextColor(activeColor);
                tv.setBackgroundResource(R.drawable.bg_hijri_pill);
                if (tv.getBackground() != null) tv.getBackground().setTint(activeBg);
                tv.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tv.setTextColor(inactiveColor);
                tv.setBackground(null);
                tv.setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
    }

    private void loadCategory(String category) {
        currentList.clear();
        if (category.equals("Steps")) {
            currentList.add(new GuideItem(0, "1", "Niyyah (Intention)", "", "Silently intend to pray for the sake of Allah."));
            currentList.add(new GuideItem(0, "2", "Takbiratul Ihram", "الله أكبر", "Raise hands to ears and say 'Allahu Akbar' to begin."));
            currentList.add(new GuideItem(0, "3", "Qiyam (Standing)", "سُبْحَانَكَ اللَّهُمَّ...", "Place right hand over left on chest. Recite Sana, Surah Al-Fatiha, and another Surah."));
            currentList.add(new GuideItem(0, "4", "Ruku (Bowing)", "سُبْحَان   رَبِّيَ الْعَظِيمِ", "Bow down with hands on knees. Say 'Subhana Rabbiyal Azeem' 3 times."));
            currentList.add(new GuideItem(0, "5", "Sujud (Prostration)", "سُبْحَانَ رَبِّيَ الْأَعْلَى", "Prostrate with forehead, nose, palms, knees and toes touching the ground. Say 'Subhana Rabbiyal A'la' 3 times."));
            currentList.add(new GuideItem(0, "6", "Tashahhud", "التَّحِيَّاتُ لِلَّهِ...", "Sit after the second or final prostration. Recite Attahiyat, Durood, and Dua Masura."));
            currentList.add(new GuideItem(0, "7", "Salam", "السلام عليكم ورحمة الله", "Turn head to the right then left, saying 'Assalamu Alaikum wa Rahmatullah'."));
        } else if (category.equals("Rakat Table")) {
            // Summary List (Previous content)
            currentList.add(new GuideItem(0, "☀", "Fajr (Dawn)", "", "2 Sunnah + 2 Fard (Total 4)"));
            currentList.add(new GuideItem(0, "🕛", "Dhuhr (Noon)", "", "4 Sunnah + 4 Fard + 2 Sunnah + 2 Nafl (Total 12)"));
            currentList.add(new GuideItem(0, "🕒", "Asr (Afternoon)", "", "4 Sunnah + 4 Fard (Total 8)"));
            currentList.add(new GuideItem(0, "🌅", "Maghrib (Evening)", "", "3 Fard + 2 Sunnah + 2 Nafl (Total 7)"));
            currentList.add(new GuideItem(0, "🌙", "Isha (Night)", "", "4 Sunnah + 4 Fard + 2 Sunnah + 2 Nafl + 3 Witr + 2 Nafl (Total 17)"));
            
            // Visual Rakat Table (New content)
            currentList.add(new GuideItem(1, "", "", "", ""));
        } else if (category.equals("Wudu")) {
            currentList.add(new GuideItem(0, "1", "Niyyah & Bismillah", "", "Start by intending to perform Wudu for Allah and say Bismillah."));
            currentList.add(new GuideItem(0, "2", "Hands", "", "Wash both hands up to the wrists three times."));
            currentList.add(new GuideItem(0, "3", "Mouth & Nose", "", "Rinse mouth 3 times. Sniff water into nostrils and blow it out 3 times."));
            currentList.add(new GuideItem(0, "4", "Face", "", "Wash the whole face 3 times, from forehead to chin and ear to ear."));
            currentList.add(new GuideItem(0, "5", "Arms", "", "Wash right arm then left arm up to and including the elbows 3 times."));
            currentList.add(new GuideItem(0, "6", "Head & Ears", "", "Wipe wet hands over the head once. Use index fingers for inside ears and thumbs for behind ears."));
            currentList.add(new GuideItem(0, "7", "Feet", "", "Wash right foot then left foot up to and including the ankles 3 times, ensuring water reaches between toes."));
        } else if (category.equals("Duas")) {
            currentList.add(new GuideItem(0, "★", "Sana", "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ...", "Recited at the very beginning of Salah."));
            currentList.add(new GuideItem(0, "★", "Tashahhud (Attahiyat)", "التَّحِيَّاتُ لِلَّهِ وَالصَّلَوَاتُ...", "Recited while sitting in the second/final Rakat."));
            currentList.add(new GuideItem(0, "★", "Durood Ibrahim", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ...", "Recited after Tashahhud in the final Rakat."));
            currentList.add(new GuideItem(0, "★", "Dua Qunut", "اللَّهُمَّ إِنَّا نَسْتَعِينُكَ...", "Recited in the 3rd Rakat of Witr prayer."));
        }
        adapter.notifyDataSetChanged();
    }

    // --- Model ---
    static class GuideItem {
        int type; // 0 = Standard, 1 = Rakat Visual
        String num, title, arabic, desc;
        GuideItem(int type, String num, String title, String arabic, String desc) {
            this.type = type; this.num = num; this.title = title; this.arabic = arabic; this.desc = desc;
        }
    }

    // --- Adapter ---
    class GuideAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        List<GuideItem> list;
        GuideAdapter(List<GuideItem> list) { this.list = list; }

        @Override public int getItemViewType(int position) {
            return list.get(position).type;
        }

        @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int viewType) {
            if (viewType == 1) {
                return new VisualVH(LayoutInflater.from(p.getContext()).inflate(R.layout.rakat_page, p, false));
            }
            return new StandardVH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_namaz_guide, p, false));
        }

        @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            if (h instanceof StandardVH) {
                GuideItem item = list.get(pos);
                StandardVH sh = (StandardVH) h;
                sh.num.setText(item.num);
                sh.title.setText(item.title);
                sh.desc.setText(item.desc);
                if (item.arabic != null && !item.arabic.isEmpty()) {
                    sh.arabic.setVisibility(View.VISIBLE);
                    sh.arabic.setText(item.arabic);
                } else {
                    sh.arabic.setVisibility(View.GONE);
                }
            }
        }

        @Override public int getItemCount() { return list.size(); }

        class StandardVH extends RecyclerView.ViewHolder {
            TextView num, title, arabic, desc;
            StandardVH(View v) {
                super(v);
                num = v.findViewById(R.id.tvStepNumber);
                title = v.findViewById(R.id.tvStepTitle);
                arabic = v.findViewById(R.id.tvArabic);
                desc = v.findViewById(R.id.tvDescription);
            }
        }

        class VisualVH extends RecyclerView.ViewHolder {
            VisualVH(View v) { super(v); }
        }
    }
}
