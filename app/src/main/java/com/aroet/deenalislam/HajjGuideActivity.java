package com.aroet.deenalislam;

import androidx.activity.EdgeToEdge;
import androidx.core.content.ContextCompat;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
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

public class HajjGuideActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LinearLayout tabLayout;
    private List<GuideItem> currentList = new ArrayList<>();
    private GuideAdapter adapter;
    private String selectedTab = "Hajj Types";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hajj_guide);
        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerViewGuide);
        tabLayout = findViewById(R.id.tabLayout);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GuideAdapter(currentList);
        recyclerView.setAdapter(adapter);

        setupTabs();
        loadCategory("Hajj Types");
    }


    private void setupTabs() {
        String[] categories = {"Hajj Types", "Hajj Steps", "Umrah", "Important Duas", "Essential Tips"};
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
        if (category.equals("Hajj Types")) {
            currentList.add(new GuideItem("1", "Hajj al-Tamattu", "", "Performing Umrah first in Hajj months, then Ihram for Hajj on 8th Dhul-Hijjah. Most common and recommended for those coming from abroad."));
            currentList.add(new GuideItem("2", "Hajj al-Ifrad", "", "Performing Hajj only, without Umrah. Pilgrim remains in Ihram until Hajj ends. Usually for those living in Makkah."));
            currentList.add(new GuideItem("3", "Hajj al-Qiran", "", "Combining Hajj and Umrah in a single Ihram without break. Sacrificial animal (Hady) is mandatory."));
        } else if (category.equals("Hajj Steps")) {
            currentList.add(new GuideItem("8th", "Mina (Day of Tarwiyah)", "", "Enter Ihram, make intention. Travel to Mina after Fajr. Pray Dhuhr, Asr, Maghrib, Isha and Fajr (9th) there."));
            currentList.add(new GuideItem("9th", "Arafat (The Day of Hajj)", "", "Most important day. Arrive after sunrise. Stay until sunset. Pray Dhuhr & Asr combined. Make intense Dua."));
            currentList.add(new GuideItem("9th", "Muzdalifah", "", "Arrive after sunset. Pray Maghrib & Isha combined. Stay the night. Collect pebbles (at least 49 or 70)."));
            currentList.add(new GuideItem("10th", "Jamarat al-Aqaba (Big Pillar)", "", "Stone the big pillar with 7 pebbles. Say 'Allahu Akbar' with each throw."));
            currentList.add(new GuideItem("10th", "Sacrifice & Shaving", "", "Offer Hady (sacrifice). Then Shave (Halq) or trim (Taqsir) hair. Now partially out of Ihram."));
            currentList.add(new GuideItem("10th", "Tawaf al-Ifadah", "", "Go to Makkah. Perform Tawaf and Sa'ee of Hajj. Now fully out of Ihram."));
            currentList.add(new GuideItem("11-13", "Days of Tashreeq (Mina)", "", "Stay in Mina. Stone all 3 pillars (Small, Medium, Big) with 7 pebbles each day after Dhuhr."));
            currentList.add(new GuideItem("Final", "Tawaf al-Wada", "", "Perform Farewell Tawaf before leaving Makkah."));
        } else if (category.equals("Umrah")) {
            currentList.add(new GuideItem("1", "Ihram", "", "State of purity. Put on garments, pray 2 Rakats, make Niyyah (Labbayk Allahumma Umrah)."));
            currentList.add(new GuideItem("2", "Tawaf", "", "Circle Kaaba 7 times starting from Black Stone. Touch/point to it (Istilam). Pray 2 Rakats at Maqam Ibrahim."));
            currentList.add(new GuideItem("3", "Sa'ee", "", "Walk 7 times between Safa and Marwa. Start at Safa, end at Marwa. Walk briskly between green lights."));
            currentList.add(new GuideItem("4", "Halq/Taqsir", "", "Men shave or trim; women trim length of a fingertip. Umrah is complete."));
        } else if (category.equals("Important Duas")) {
            currentList.add(new GuideItem("★", "Talbiyah", "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لاَ شَرِيكَ لَكَ لَبَّيْكَ", "Labbayk Allahumma Labbayk, Labbayka la sharika laka labbayk..."));
            currentList.add(new GuideItem("★", "Entering Masjid al-Haram", "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "Allahumma-ftah li abwaba rahmatik (O Allah, open the doors of Your mercy)."));
            currentList.add(new GuideItem("★", "Between Rukn Yamani & Black Stone", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "Our Lord, grant us good in this world and good in the Hereafter and save us from the Fire."));
            currentList.add(new GuideItem("★", "Mount Safa/Marwa", "إِنَّ الصَّفَا وَالْمَرْوَةَ مِن شَعَائِرِ اللَّهِ", "Innas-Safa wal-Marwata min sha'airillah..."));
        } else if (category.equals("Essential Tips")) {
            currentList.add(new GuideItem("1", "Hydration", "", "Drink plenty of Zamzam water. Keep a water bottle with you at all times."));
            currentList.add(new GuideItem("2", "Footwear", "", "Wear comfortable, broken-in sandals. You will walk a lot."));
            currentList.add(new GuideItem("3", "Identification", "", "Always wear your ID badge and keep your hotel card."));
            currentList.add(new GuideItem("4", "Patience", "", "Hajj is a test of patience. Expect crowds and delays. Keep your tongue busy with Dhikr."));
        }
        adapter.notifyDataSetChanged();
    }

    static class GuideItem {
        String num, title, arabic, desc;
        GuideItem(String num, String title, String arabic, String desc) {
            this.num = num; this.title = title; this.arabic = arabic; this.desc = desc;
        }
    }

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
