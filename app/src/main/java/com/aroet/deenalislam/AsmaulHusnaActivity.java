package com.aroet.deenalislam;

import android.os.Bundle;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AsmaulHusnaActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    List<HashMap<String, String>> list = new ArrayList<>();
    AsmaulHusnaAdapter adapter;
    DatabaseHelper dbHelper;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    // Ads
    private ViewGroup adContainer;
    private AdManager adManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_asmaul_husna);

        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBar), true);

        recyclerView = findViewById(R.id.recyclerAsmaulHusna);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle("");
        CollapsingToolbarLayout collapsingToolbar = findViewById(R.id.collapsingToolbar);
        collapsingToolbar.setTitle("");

        dbHelper = new DatabaseHelper(this);
        loadFromDatabase();

        adapter = new AsmaulHusnaAdapter(list);
        recyclerView.setAdapter(adapter);
        recyclerView.scheduleLayoutAnimation();

        // Load Ads
        adContainer = findViewById(R.id.AdlayoutBannerContainer);
        adManager = new AdManager(this, adContainer);
        adManager.loadAdmobBannerAd();
    }

    @Override
    protected void onPause() {
        if (adManager != null) adManager.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adManager != null) adManager.onResume();
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        if (adManager != null) {
            adManager.onDestroy();
            adManager = null;
        }
        if (dbHelper != null) dbHelper.close();
        super.onDestroy();
    }

    private void loadFromDatabase() {
        executor.execute(() -> {
            try {
                ArrayList<HashMap<String, String>> tempList = new ArrayList<>();
                Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                        "SELECT id, name_ar, name_bn, name_en, meaning_bn, meaning_en " +
                                "FROM asmaul_husna ORDER BY id ASC", null);
                while (cursor.moveToNext()) {
                    HashMap<String, String> map = new HashMap<>();
                    map.put("id", cursor.getString(0));
                    map.put("name_ar", cursor.getString(1));
                    map.put("name_bn", cursor.getString(2));
                    map.put("name_en", cursor.getString(3));
                    map.put("meaning_bn", cursor.getString(4));
                    map.put("meaning_en", cursor.getString(5));
                    tempList.add(map);
                }
                cursor.close();

                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        list.clear();
                        list.addAll(tempList);
                        if (adapter != null) adapter.notifyDataSetChanged();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    // =========================
    // 🔥 ADAPTER (INSIDE SAME FILE)
    // =========================
    public class AsmaulHusnaAdapter extends RecyclerView.Adapter<AsmaulHusnaAdapter.ViewHolder> {

        List<HashMap<String, String>> list;

        public AsmaulHusnaAdapter(List<HashMap<String, String>> list) {
            this.list = list;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_asmaul_husna, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            HashMap<String, String> map = list.get(position);
            if (map == null) return;

            holder.tvNumber.setText(map.get("id"));
            holder.tvArabic.setText(map.get("name_ar"));
            holder.tvEn.setText(map.get("name_en"));
            holder.tvBn.setText(map.get("name_bn"));
            holder.tvMeaningBn.setText(map.get("meaning_bn"));
            holder.tvMeaningEn.setText(map.get("meaning_en"));

            // Dynamic Animation
            holder.itemView.setAlpha(0f);
            holder.itemView.setScaleX(0.9f);
            holder.itemView.setScaleY(0.9f);
            holder.itemView.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(400)
                    .setStartDelay(position % 2 * 100)
                    .start();
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {

            TextView tvNumber, tvArabic, tvBn, tvEn, tvMeaningBn, tvMeaningEn;

            public ViewHolder(View itemView) {
                super(itemView);

                tvNumber = itemView.findViewById(R.id.tvAhNumber);
                tvArabic = itemView.findViewById(R.id.tvAhArabic);
                tvBn = itemView.findViewById(R.id.tvAhPronounceBn);
                tvEn = itemView.findViewById(R.id.tvAhPronounceEn);
                tvMeaningBn = itemView.findViewById(R.id.tvAhMeaningBn);
                tvMeaningEn = itemView.findViewById(R.id.tvAhMeaningEn);
            }
        }
    }
}
