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
import java.util.ArrayList;
import java.util.List;

public class PurityGuideActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LinearLayout tabLayout;
    private List<GuideItem> currentList = new ArrayList<>();
    private GuideAdapter adapter;
    private String selectedTab = "Wudu";
    private AdManager adManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_purity_guide);
        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerViewGuide);
        tabLayout = findViewById(R.id.tabLayout);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GuideAdapter(currentList);
        recyclerView.setAdapter(adapter);

        setupTabs();
        loadCategory("Wudu");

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
        String[] categories = {"Wudu", "Ghusl", "Tayammum", "Nullifiers", "Sunnahs"};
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
        if (category.equals("Wudu")) {
            currentList.add(new GuideItem("1", "Intention & Bismillah", "", "Start with the heart's intention for purity and say 'Bismillah'."));
            currentList.add(new GuideItem("2", "Hands & Mouth", "", "Wash hands to wrists 3 times. Use Miswak if available. Rinse mouth 3 times."));
            currentList.add(new GuideItem("3", "Nose & Face", "", "Sniff water into nostrils and blow out 3 times. Wash face 3 times (hairline to chin, ear to ear)."));
            currentList.add(new GuideItem("4", "Arms & Head", "", "Wash right then left arm to elbows 3 times. Wipe wet hands over head once (Masah)."));
            currentList.add(new GuideItem("5", "Ears & Feet", "", "Wipe inside and back of ears. Wash right then left foot to ankles 3 times, washing between toes."));
        } else if (category.equals("Ghusl")) {
            currentList.add(new GuideItem("1", "Intention & Washing", "", "Make Niyyah. Wash both hands and private parts thoroughly."));
            currentList.add(new GuideItem("2", "Complete Wudu", "", "Perform Wudu as for prayer. You can delay washing feet if water collects."));
            currentList.add(new GuideItem("3", "Head", "", "Pour water over head 3 times, ensuring it reaches the roots of the hair."));
            currentList.add(new GuideItem("4", "Right & Left Sides", "", "Pour water over the right shoulder then the left shoulder."));
            currentList.add(new GuideItem("5", "Whole Body", "", "Rub the body with hands to ensure no spot is left dry."));
        } else if (category.equals("Tayammum")) {
            currentList.add(new GuideItem("1", "When to perform", "", "When water is unavailable, insufficient, or its use is harmful due to illness."));
            currentList.add(new GuideItem("2", "Niyyah & Strike", "", "Make intention. Strike clean earth, sand, or stone with palms once."));
            currentList.add(new GuideItem("3", "Face", "", "Blow off excess dust. Wipe the entire face once."));
            currentList.add(new GuideItem("4", "Hands", "", "Wipe the back of the right hand with left palm, and back of left hand with right palm."));
        } else if (category.equals("Nullifiers")) {
            currentList.add(new GuideItem("!", "Exit of anything", "", "Anything exiting from the two private parts (urine, stool, gas)."));
            currentList.add(new GuideItem("!", "Deep Sleep", "", "Losing consciousness through deep sleep, fainting, or intoxication."));
            currentList.add(new GuideItem("!", "Bleeding", "", "Flowing blood or pus from any part of the body (according to some schools)."));
            currentList.add(new GuideItem("!", "Vomiting", "", "Mouthful vomiting breaks Wudu in many Madhabs."));
        } else if (category.equals("Sunnahs")) {
            currentList.add(new GuideItem("✨", "Miswak", "", "Using Miswak before Wudu is highly recommended."));
            currentList.add(new GuideItem("✨", "Order (Tartib)", "", "Maintaining the correct order of steps."));
            currentList.add(new GuideItem("✨", "Continuity", "", "Washing the next part before the previous one dries."));
            currentList.add(new GuideItem("✨", "Dua after Wudu", "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ...", "Ash-hadu alla ilaha illallah... Reciting this opens the 8 gates of Jannah."));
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
