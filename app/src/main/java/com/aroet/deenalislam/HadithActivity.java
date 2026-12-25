package com.aroet.deenalislam;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HadithActivity extends AppCompatActivity {

    ImageView btnBack, btnToggle;
    ListView listView;
    GridView gridView;
    DatabaseHelper dbHelper;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    // String এর বদলে Object ব্যবহার করছি যাতে ID (Integer) রাখা যায়
    ArrayList<HashMap<String, Object>> hadithList = new ArrayList<>();

    boolean isList = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hadith);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);

        // views
        btnBack = findViewById(R.id.btnBack);
        btnToggle = findViewById(R.id.btnToggle);
        listView = findViewById(R.id.listHadith);
        gridView = findViewById(R.id.gridHadith);

        btnBack.setOnClickListener(v -> finish());

        // ডাটাবেস থেকে ডাটা লোড করা
        loadHadithData();
        AdManager.loadInterstitialAd(this);

        HadithAdapter adapter = new HadithAdapter();
        listView.setAdapter(adapter);
        gridView.setAdapter(adapter);

        // ক্লিকের মাধ্যমে ChapterActivity তে যাওয়া
        AdapterView.OnItemClickListener itemClickListener = (adapterView, view, i, l) -> {
            HashMap<String, Object> item = hadithList.get(i);

            AdManager.showInterstitial(HadithActivity.this, () -> {
                Intent intent = new Intent(HadithActivity.this, HadithChapterActivity.class);
                intent.putExtra("book_id", (Integer) item.get("id")); // Book ID পাস করা
                intent.putExtra("book_name", (String) item.get("name")); // Book Name পাস করা
                startActivity(intent);
            });
        };

        listView.setOnItemClickListener(itemClickListener);
        gridView.setOnItemClickListener(itemClickListener);

        setListView();

        btnToggle.setOnClickListener(v -> {
            if (isList) setGridView();
            else setListView();
        });
    }

    // ডাটাবেস থেকে ডাইনামিকভাবে বইয়ের লিস্ট এবং কাউন্ট আনা
    private void loadHadithData() {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            Cursor cursor = dbHelper.getHadithBooksSummary(); 
            ArrayList<HashMap<String, Object>> tempList = new ArrayList<>();

            if (cursor != null) {
                int idIdx = cursor.getColumnIndex("book_id");
                int nameIdx = cursor.getColumnIndex("book_name");
                int countIdx = cursor.getColumnIndex("total_hadith");

                if (cursor.moveToFirst()) {
                    do {
                        HashMap<String, Object> map = new HashMap<>();
                        map.put("id", idIdx != -1 ? cursor.getInt(idIdx) : 0);
                        map.put("name", nameIdx != -1 ? cursor.getString(nameIdx) : "Unknown Book");
                        map.put("count", (countIdx != -1 ? cursor.getInt(countIdx) : 0) + " Hadith");
                        tempList.add(map);
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }

            mainHandler.post(() -> {
                if (!isFinishing()) {
                    hadithList.clear();
                    hadithList.addAll(tempList);
                    if (listView.getAdapter() != null) ((HadithAdapter) listView.getAdapter()).notifyDataSetChanged();
                }
            });
        });
    }

    private void setListView() {
        listView.setVisibility(View.VISIBLE);
        gridView.setVisibility(View.GONE);
        btnToggle.setImageResource(R.drawable.ic_grid);
        isList = true;
    }

    private void setGridView() {
        listView.setVisibility(View.GONE);
        gridView.setVisibility(View.VISIBLE);
        btnToggle.setImageResource(R.drawable.ic_list);
        isList = false;
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    public class HadithAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return hadithList.size();
        }

        @Override
        public Object getItem(int i) {
            return hadithList.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int i, View view, ViewGroup parent) {
            ViewHolder holder;

            // parent অনুযায়ী সঠিক লেআউট সিলেক্ট করা
            int layoutResource = (parent instanceof ListView) ? R.layout.item_hadith_list : R.layout.item_hadith_grid;

            if (view == null) {
                view = getLayoutInflater().inflate(layoutResource, parent, false);
                holder = new ViewHolder();
                holder.img = view.findViewById(R.id.imgHadith);
                holder.name = view.findViewById(R.id.tvHadithName);
                holder.count = view.findViewById(R.id.tvHadithCount);
                view.setTag(holder);
            } else {
                holder = (ViewHolder) view.getTag();
            }

            // ডাটা সেট করা
            HashMap<String, Object> item = hadithList.get(i);
            if (item != null) {
                holder.name.setText((String) item.get("name"));
                holder.count.setText((String) item.get("count"));
                holder.img.setImageResource(R.drawable.ic_hadith_v2); 
            }

            return view;
        }

        // ViewHolder ক্লাসটি অ্যাডাপ্টারের ভেতর রাখাই ভালো
        class ViewHolder {
            ImageView img;
            TextView name, count;
        }
    }
}