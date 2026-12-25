package com.aroet.deenalislam;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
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
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class KalimaActivity extends AppCompatActivity {

    private static final String TAG = "KalimaActivity";
    private static final String[] KALIMA_NAMES = {
            "Kalima Tayyibah",
            "Kalima Shahadah",
            "Kalima Tamjeed",
            "Kalima Tawheed",
            "Kalima Astaghfar",
            "Kalima Radde Kufr"
    };

    //===================== ADS =====================
    private ViewGroup adContainer;
    private AdManager adManager;

    //===================== RECYCLER =====================
    private RecyclerView recyclerViewKalima;
    private final ArrayList<HashMap<String, String>> kalimaList = new ArrayList<>();
    private KalimaAdapter adapter;
    private DatabaseHelper dbHelper;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_kalima);

        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        //===================== TOOLBAR =====================
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        //===================== VIEW INIT =====================
        adContainer = findViewById(R.id.adContainer);
        recyclerViewKalima = findViewById(R.id.recyclerViewKalima);
        recyclerViewKalima.setLayoutManager(new LinearLayoutManager(this));

        //===================== LOAD DATA =====================
        dbHelper = new DatabaseHelper(this);
        loadKalimaData();
        adapter = new KalimaAdapter();
        recyclerViewKalima.setAdapter(adapter);

        //===================== LOAD ADS =====================
        adManager = new AdManager(this, adContainer);
        adManager.loadAdmobBannerAd();
        AdManager.loadInterstitialAd(this);
    }

    //===================== ADAPTER ==========================
    public class KalimaAdapter extends RecyclerView.Adapter<KalimaAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_kalima, parent, false);
            return new VH(view);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            HashMap<String, String> item = kalimaList.get(position);

            String englishName = position < KALIMA_NAMES.length
                    ? KALIMA_NAMES[position] : item.get("title");
            holder.title.setText(englishName);
            holder.arabic.setText(item.get("arabic"));
            holder.pronunciation.setText(item.get("bn_pronunciation"));
            holder.meaning.setText(item.get("bn_meaning"));
            holder.enPronunciation.setText(item.get("en_pronunciation"));
            holder.enMeaning.setText(item.get("en_meaning"));

            boolean expanded = Boolean.parseBoolean(item.get("expanded"));
            holder.expandLayout.setVisibility(expanded ? View.VISIBLE : View.GONE);
            holder.vDivider.setVisibility(expanded ? View.VISIBLE : View.GONE);
            holder.expandLabel.setText(expanded ? "TAP TO CLOSE" : "TAP TO READ DETAILS");
            holder.arrow.setRotation(expanded ? 180 : 0);

            // Share Click
            holder.btnShare.setOnClickListener(v -> {
                String shareText = englishName + "\n\n"
                        + item.get("arabic") + "\n\n"
                        + "উচ্চারণ: " + item.get("bn_pronunciation") + "\n\n"
                        + "অর্থ: " + item.get("bn_meaning");

                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/plain");
                intent.putExtra(Intent.EXTRA_TEXT, shareText);
                holder.itemView.getContext().startActivity(Intent.createChooser(intent, "Share via"));
            });

            // Item Click
            holder.headerLayout.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;

                HashMap<String, String> data = kalimaList.get(pos);
                boolean isExpanded = Boolean.parseBoolean(data.get("expanded"));

                // Expanding a kalima is a reading interaction, not a
                // navigation break. Keep the content immediately available.
                data.put("expanded", String.valueOf(!isExpanded));
                notifyItemChanged(pos);
            });
        }

        @Override
        public int getItemCount() {
            return kalimaList.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView title, expandLabel, arabic, pronunciation, meaning, enPronunciation, enMeaning;
            View expandLayout, headerLayout, vDivider;
            ImageView arrow, ivIcon;
            View btnShare;

            public VH(@NonNull View itemView) {
                super(itemView);
                headerLayout = itemView.findViewById(R.id.headerLayout);
                title = itemView.findViewById(R.id.tvKalimaName);
                expandLabel = itemView.findViewById(R.id.tvExpandLabel);
                arabic = itemView.findViewById(R.id.tvArabic);
                pronunciation = itemView.findViewById(R.id.tvPronunciation);
                meaning = itemView.findViewById(R.id.tvMeaning);
                enPronunciation = itemView.findViewById(R.id.tvEnPronunciation);
                enMeaning = itemView.findViewById(R.id.tvEnMeaning);
                expandLayout = itemView.findViewById(R.id.expandableLayout);
                arrow = itemView.findViewById(R.id.ivArrow);
                vDivider = itemView.findViewById(R.id.vDivider);
                ivIcon = itemView.findViewById(R.id.ivIcon);
                btnShare = itemView.findViewById(R.id.btnShare);
            }
        }
    }

    private void loadKalimaData() {
        executor.execute(() -> {
            try {
                ArrayList<HashMap<String, String>> tempList = new ArrayList<>();
                Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                        "SELECT title, arabic, pronunciation_bn, pronunciation_en, meaning_bn, meaning_en " +
                                "FROM kalima ORDER BY id ASC", null);
                while (cursor.moveToNext()) {
                    HashMap<String, String> map = new HashMap<>();
                    map.put("title", cursor.getString(0));
                    map.put("arabic", cursor.getString(1));
                    map.put("bn_pronunciation", cursor.getString(2));
                    map.put("en_pronunciation", cursor.getString(3));
                    map.put("bn_meaning", cursor.getString(4));
                    map.put("en_meaning", cursor.getString(5));
                    map.put("expanded", "false");
                    tempList.add(map);
                }
                cursor.close();

                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        kalimaList.clear();
                        kalimaList.addAll(tempList);
                        if (adapter != null) adapter.notifyDataSetChanged();
                    }
                });
            } catch (Exception e) {
                Log.e("JSON", "JSON Load Error", e);
            }
        });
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
        if (dbHelper != null) dbHelper.close();
        if (adManager != null) {
            adManager.onDestroy();
            adManager = null;
        }
        super.onDestroy();
    }
}
