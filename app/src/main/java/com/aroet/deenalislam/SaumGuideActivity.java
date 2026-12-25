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
import java.util.ArrayList;
import java.util.List;

public class SaumGuideActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LinearLayout tabLayout;
    private List<GuideItem> currentList = new ArrayList<>();
    private GuideAdapter adapter;
    private String selectedTab = "Basics";
    private AdManager adManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_saum_guide);
        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerViewGuide);
        tabLayout = findViewById(R.id.tabLayout);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GuideAdapter(currentList);
        recyclerView.setAdapter(adapter);

        setupTabs();
        loadCategory("Basics");

        // Initialize and load AdMob Banner Ad
        LinearLayout adContainer = findViewById(R.id.AdlayoutBannerContainer);
        adManager = new AdManager(this, adContainer);
        adManager.loadAdmobBannerAd();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (adManager != null) adManager.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adManager != null) adManager.onResume();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adManager != null) adManager.onDestroy();
    }

    private void setupTabs() {
        String[] categories = {"Basics", "Duas", "Rules", "Sunnah Fasts", "Etiquette", "Special"};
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
        if (category.equals("Basics")) {
            currentList.add(new GuideItem("1", "Definition of Saum", "", "Fasting (Saum) is to abstain from food, drink, and intimate relations from dawn (Fajr) until sunset (Maghrib)."));
            currentList.add(new GuideItem("2", "The Niyyah (Intention)", "", "Intention must be made before dawn for obligatory fasts. It can be made in the heart."));
            currentList.add(new GuideItem("3", "Who Must Fast", "", "Every healthy, adult (pubescent) Muslim who is not traveling or menstruating."));
            currentList.add(new GuideItem("4", "Exemptions", "", "Children, the sick, the elderly, travelers, and pregnant or nursing women (if it harms them)."));
        } else if (category.equals("Duas")) {
            currentList.add(new GuideItem("★", "Sehri Dua (Intention)", "وَبِصَوْمِ غَدٍ نَّوَيْتُ مِنْ شَهْرِ رَمَضَانَ", "I intend to keep the fast for tomorrow in the month of Ramadan."));
            currentList.add(new GuideItem("★", "Iftar Dua", "اللَّهُمَّ اِنِّى لَكَ صُمْتُ وَبِكَ امنْتُ [وَعَلَيْكَ تَوَكَّلْتُ] وَعَلَى رِزْقِكَ اَفْطَرْتُ", "O Allah! I fasted for You and I believe in You and I put my trust in You and I break my fast with Your sustenance."));
            currentList.add(new GuideItem("★", "Alternative Iftar Dua", "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الأَجْرُ إِنْ شَاءَ اللَّهُ", "The thirst has gone, the veins are moistened, and the reward is confirmed, if Allah wills."));
        } else if (category.equals("Rules")) {
            currentList.add(new GuideItem("✔", "Recommended Acts (Sunnah)", "", "Eating Suhoor (Sehri), breaking fast quickly at Maghrib, giving charity, and reciting Quran."));
            currentList.add(new GuideItem("✖", "What Breaks the Fast", "", "Eating or drinking intentionally, vomiting intentionally, or intimate relations."));
            currentList.add(new GuideItem("❕", "What Does NOT Break Fast", "", "Eating/drinking out of forgetfulness, using Miswak, applying perfume, or swallowing saliva."));
            currentList.add(new GuideItem("⚠", "Kaffarah (Expiation)", "", "Severe penalty for intentionally breaking a fast without a valid reason, such as fasting for 60 consecutive days."));
            currentList.add(new GuideItem("💸", "Fidyah (Compensation)", "", "For those who cannot fast due to old age or permanent illness. Feed one poor person for each day missed."));
        } else if (category.equals("Sunnah Fasts")) {
            currentList.add(new GuideItem("◈", "Mondays & Thursdays", "", "The Prophet (ﷺ) used to fast on these days as deeds are presented to Allah."));
            currentList.add(new GuideItem("◈", "White Days (Ayam al-Beed)", "", "Fasting on the 13th, 14th, and 15th of every lunar month."));
            currentList.add(new GuideItem("◈", "Day of Arafah", "", "9th of Dhul-Hijjah (for non-pilgrims). Expels sins of the previous and coming year."));
            currentList.add(new GuideItem("◈", "Day of Ashura", "", "10th of Muharram. Expels sins of the previous year."));
            currentList.add(new GuideItem("◈", "Six Days of Shawwal", "", "Fasting six days in Shawwal after Ramadan is like fasting the whole year."));
        } else if (category.equals("Etiquette")) {
            currentList.add(new GuideItem("🌙", "Spirit of Saum", "", "Fasting is not just about hunger. It is about self-control, patience, and Taqwa (God-consciousness)."));
            currentList.add(new GuideItem("👅", "Guarding the Tongue", "", "Avoid lying, backbiting, gossiping, and arguing. The Prophet (ﷺ) said: 'Fasting is a shield, so let him not use foul language.'"));
            currentList.add(new GuideItem("🥗", "Suhoor (Sehri)", "", "Eat something even if it is a sip of water. There is 'Barakah' (blessing) in Suhoor."));
            currentList.add(new GuideItem("🌴", "Breaking the Fast", "", "Hasten to break the fast at sunset. It is Sunnah to break with fresh or dry dates, or water."));
            currentList.add(new GuideItem("🤲", "Increased Worship", "", "Increase in charity, recitation of the Quran, and Dhikr during the days of fasting."));
        } else if (category.equals("Special")) {
            currentList.add(new GuideItem("✨", "Laylatul Qadr", "", "The Night of Power in the last 10 days of Ramadan. Better than 1,000 months of worship."));
            currentList.add(new GuideItem("🕌", "I'tikaf", "", "Spiritual retreat in the Masjid during the last 10 days of Ramadan to focus purely on worship."));
            currentList.add(new GuideItem("💰", "Zakat al-Fitr (Fitrana)", "", "Compulsory charity paid before Eid prayer to help the poor celebrate Eid."));
            currentList.add(new GuideItem("🕌", "Tarawih Prayer", "", "Special congregational prayers performed every night during Ramadan."));
        }
        adapter.notifyDataSetChanged();
    }

    // --- Model ---
    static class GuideItem {
        String num, title, arabic, desc;
        GuideItem(String num, String title, String arabic, String desc) {
            this.num = num; this.title = title; this.arabic = arabic; this.desc = desc;
        }
    }

    // --- Adapter ---
    class GuideAdapter extends RecyclerView.Adapter<GuideAdapter.VH> {
        List<GuideItem> list;
        GuideAdapter(List<GuideItem> list) { this.list = list; }
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_namaz_guide, p, false));
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            GuideItem item = list.get(pos);
            h.num.setText(item.num);
            h.title.setText(item.title);
            h.desc.setText(item.desc);
            if (item.arabic != null && !item.arabic.isEmpty()) {
                h.arabic.setVisibility(View.VISIBLE);
                h.arabic.setText(item.arabic);
            } else {
                h.arabic.setVisibility(View.GONE);
            }
        }
        @Override public int getItemCount() { return list.size(); }
        class VH extends RecyclerView.ViewHolder {
            TextView num, title, arabic, desc;
            VH(View v) {
                super(v);
                num = v.findViewById(R.id.tvStepNumber);
                title = v.findViewById(R.id.tvStepTitle);
                arabic = v.findViewById(R.id.tvArabic);
                desc = v.findViewById(R.id.tvDescription);
            }
        }
    }
}
