package com.aroet.deenalislam;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AzkarModernActivity extends AppCompatActivity {

    private RecyclerView rvAzkar;
    private DatabaseHelper dbHelper;
    private List<HashMap<String, String>> azkarList = new ArrayList<>();
    private AzkarAdapter adapter;
    private String type = "Morning";
    
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_azkar_modern);

        type = getIntent().getStringExtra("TYPE");
        if (type == null) type = "Morning";

        initUI();
        loadData();
    }

    private void initUI() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
        RelativeLayout headerBg = findViewById(R.id.headerBg);
        ImageView ivIcon = findViewById(R.id.ivHeaderIcon);
        TextView tvTitle = findViewById(R.id.tvAzkarTitle);
        TextView tvSubtitle = findViewById(R.id.tvAzkarSubtitle);

        toolbar.setNavigationOnClickListener(v -> finish());
        
        if (type.equals("Evening")) {
            headerBg.setBackgroundResource(R.drawable.bg_azkar_evening_header);
            ivIcon.setImageResource(R.drawable.ic_prayer_moon);
            tvTitle.setText("Evening Azkar");
            tvSubtitle.setText("Remembrances for the end of day");
            toolbar.setTitle("Evening Azkar");
        } else {
            headerBg.setBackgroundResource(R.drawable.bg_azkar_morning_header);
            ivIcon.setImageResource(R.drawable.ic_prayer_sun_partial);
            tvTitle.setText("Morning Azkar");
            tvSubtitle.setText("Remembrances for the beginning of day");
            toolbar.setTitle("Morning Azkar");
        }

        appBarLayout.addOnOffsetChangedListener((layout, verticalOffset) -> {
            float alpha = Math.abs(verticalOffset) / (float) layout.getTotalScrollRange();
            toolbar.setAlpha(alpha);
        });

        rvAzkar = findViewById(R.id.rvAzkar);
        rvAzkar.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AzkarAdapter(this, azkarList);
        rvAzkar.setAdapter(adapter);

        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), headerBg, true);
    }

    private void loadData() {
        executor.execute(() -> {
            dbHelper = new DatabaseHelper(this);
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            String keyword = type.equals("Morning") ? "%সকাল%" : "%সন্ধ্যা%";
            
            Cursor cursor = db.rawQuery("SELECT * FROM dua WHERE category LIKE ?", new String[]{keyword});
            
            List<HashMap<String, String>> temp = new ArrayList<>();
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    do {
                        HashMap<String, String> map = new HashMap<>();
                        map.put("title", getStringFromCursor(cursor, "title_bn"));
                        map.put("arabic", getStringFromCursor(cursor, "arabic"));
                        map.put("meaning", getStringFromCursor(cursor, "meaning_bn"));
                        map.put("ref", getStringFromCursor(cursor, "reference"));
                        temp.add(map);
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }

            mainHandler.post(() -> {
                azkarList.clear();
                azkarList.addAll(temp);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private String getStringFromCursor(Cursor cursor, String columnName) {
        int idx = cursor.getColumnIndex(columnName);
        return idx != -1 ? cursor.getString(idx) : "";
    }

    class AzkarAdapter extends RecyclerView.Adapter<AzkarAdapter.VH> {
        Context context;
        List<HashMap<String, String>> list;
        AzkarAdapter(Context c, List<HashMap<String, String>> l) { context = c; list = l; }

        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(context).inflate(R.layout.item_azkar_modern, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            HashMap<String, String> m = list.get(pos);
            h.title.setText(m.get("title"));
            h.arabic.setText(m.get("arabic"));
            h.meaning.setText(m.get("meaning"));
            h.ref.setText(m.get("ref"));

            // Parse count from title if exists (e.g. "৩ বার")
            String title = m.get("title");
            if (title.contains("বার")) {
                String count = title.split("বার")[0].trim();
                h.counter.setText(count + "x");
                h.counter.setVisibility(View.VISIBLE);
            } else {
                h.counter.setVisibility(View.GONE);
            }

            h.copy.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Azkar", m.get("arabic") + "\n\n" + m.get("meaning")));
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show();
            });
        }

        @Override public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView title, arabic, meaning, ref, counter;
            ImageButton copy, share;
            VH(View v) {
                super(v);
                title = v.findViewById(R.id.tvTitle);
                arabic = v.findViewById(R.id.tvArabic);
                meaning = v.findViewById(R.id.tvMeaning);
                ref = v.findViewById(R.id.tvRef);
                counter = v.findViewById(R.id.tvCounter);
                copy = v.findViewById(R.id.btnCopy);
                share = v.findViewById(R.id.btnShare);
            }
        }
    }
}
