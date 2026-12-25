package com.aroet.deenalislam;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.ads.nativetemplates.TemplateView;
import android.content.Context;
import android.widget.Toast;
import android.view.LayoutInflater;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HadithChapterActivity extends AppCompatActivity {

    TextView tvBookTitle;
    ImageView btnBack;
    RecyclerView rvChapters;

    DatabaseHelper dbHelper;
    ArrayList<HashMap<String, String>> chapterList = new ArrayList<>();
    ChapterAdapter adapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    int bookId;
    String bookName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hadith_chapter);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Intent থেকে ডাটা রিসিভ করা
        bookId = getIntent().getIntExtra("book_id", 1);
        bookName = getIntent().getStringExtra("book_name");

        // ভিউ ইনিশিয়ালাইজ
        tvBookTitle = findViewById(R.id.tvBookTitle);
        btnBack = findViewById(R.id.btnBack);
        rvChapters = findViewById(R.id.rvChapters);

        tvBookTitle.setText(bookName);
        btnBack.setOnClickListener(v -> finish());

        // ডাটাবেস থেকে চ্যাপ্টার লোড করা
        dbHelper = new DatabaseHelper(this);
        loadChapters();
        AdManager.loadInterstitialAd(this);

        // রিসাইক্লার ভিউ সেটআপ
        rvChapters.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChapterAdapter();
        rvChapters.setAdapter(adapter);
    }

    // ডাটাবেস থেকে চ্যাপ্টার এবং রেঞ্জ লোড করার মেথড
    private void loadChapters() {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            Cursor cursor = dbHelper.getChapterList(bookId);
            ArrayList<HashMap<String, String>> tempList = new ArrayList<>();

            if (cursor != null) {
                int titleIdx = cursor.getColumnIndex("title");
                int startIdx = cursor.getColumnIndex("start");
                int endIdx = cursor.getColumnIndex("end_no");

                if (cursor.moveToFirst()) {
                    do {
                        HashMap<String, String> map = new HashMap<>();
                        map.put("title", titleIdx != -1 ? cursor.getString(titleIdx) : "Untitled Chapter");
                        map.put("start", startIdx != -1 ? cursor.getString(startIdx) : "0");
                        map.put("end", endIdx != -1 ? cursor.getString(endIdx) : "0");
                        tempList.add(map);
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }

            mainHandler.post(() -> {
                if (!isFinishing()) {
                    chapterList.clear();
                    chapterList.addAll(tempList);
                    if (adapter != null) adapter.notifyDataSetChanged();
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    //----------------------------------------------------------------------------------------------
    // Recycler Adapter
    private class ChapterAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private static final int TYPE_ITEM = 0;
        private static final int TYPE_AD = 1;
        private static final int CONTENT_ROWS_PER_NATIVE_AD = 10;

        @Override
        public int getItemViewType(int position) {
            return AdManager.shouldShowAds(HadithChapterActivity.this) && isAdPosition(position)
                    ? TYPE_AD : TYPE_ITEM;
        }

        private boolean isAdPosition(int position) {
            return position >= CONTENT_ROWS_PER_NATIVE_AD
                    && (position + 1) % (CONTENT_ROWS_PER_NATIVE_AD + 1) == 0;
        }

        private int getContentPosition(int adapterPosition) {
            if (!AdManager.shouldShowAds(HadithChapterActivity.this)) return adapterPosition;
            return adapterPosition - ((adapterPosition + 1) / (CONTENT_ROWS_PER_NATIVE_AD + 1));
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_AD) {
                View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_native_ad, parent, false);
                return new AdViewHolder(view);
            } else {
                View view = getLayoutInflater().inflate(R.layout.item_hadith_chapter_recycler, parent, false);
                return new ChapterViewHolder(view);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder instanceof AdViewHolder) {
                ((AdViewHolder) holder).loadAd();
                return;
            }

            int realPosition = getContentPosition(position);

            if (realPosition >= chapterList.size()) return;
            
            HashMap<String, String> item = chapterList.get(realPosition);
            ChapterViewHolder h = (ChapterViewHolder) holder;

            h.tvChapterName.setText(item.get("title"));
            h.tvChapterIndex.setText(String.valueOf(realPosition + 1));

            String range = item.get("start") + " থেকে " + item.get("end");
            h.tvHadithRange.setText(range);

            // চ্যাপ্টারে ক্লিক করলে হাদিস লিস্টে যাবে
            h.itemView.setOnClickListener(v -> {
                AdManager.showInterstitial(HadithChapterActivity.this, () -> {
                    Intent intent = new Intent(HadithChapterActivity.this, HadithListActivity.class);
                    intent.putExtra("book_id", bookId); // বর্তমান বইয়ের ID
                    intent.putExtra("chapter_title", item.get("title")); // সিলেক্ট করা চ্যাপ্টার টাইটেল
                    startActivity(intent);
                });
            });
        }

        @Override
        public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
            if (holder instanceof AdViewHolder) {
                AdViewHolder adHolder = (AdViewHolder) holder;
                adHolder.templateView.destroyNativeAd();
                adHolder.templateView.setVisibility(View.GONE);
                adHolder.isAdLoaded = false;
            }
            super.onViewRecycled(holder);
        }

        @Override
        public int getItemCount() {
            if (chapterList.isEmpty()) return 0;
            if (!AdManager.shouldShowAds(HadithChapterActivity.this)) return chapterList.size();
            int adCount = Math.max(0, (chapterList.size() - 1) / CONTENT_ROWS_PER_NATIVE_AD);
            return chapterList.size() + adCount;
        }

        class ChapterViewHolder extends RecyclerView.ViewHolder {
            TextView tvChapterIndex, tvChapterName, tvHadithRange;

            public ChapterViewHolder(@NonNull View itemView) {
                super(itemView);
                tvChapterIndex = itemView.findViewById(R.id.tvChapterIndex);
                tvChapterName = itemView.findViewById(R.id.tvChapterName);
                tvHadithRange = itemView.findViewById(R.id.tvHadithRange);
            }
        }

        class AdViewHolder extends RecyclerView.ViewHolder {
            TemplateView templateView;
            boolean isAdLoaded = false;

            public AdViewHolder(@NonNull View itemView) {
                super(itemView);
                templateView = itemView.findViewById(R.id.my_template);
            }

            void loadAd() {
                if (isAdLoaded) return;
                Context context = itemView.getContext();
                if (!AdManager.shouldShowAds(context)) {
                    templateView.setVisibility(View.GONE);
                    return;
                }
                String adUnitId = context.getString(R.string.admob_native_unit_id);
                AdLoader adLoader = new AdLoader.Builder(context, adUnitId)
                        .forNativeAd(nativeAd -> {
                            templateView.setNativeAd(nativeAd);
                            templateView.setVisibility(View.VISIBLE);
                            isAdLoaded = true;
                        })
                        .withAdListener(new com.google.android.gms.ads.AdListener() {
                            @Override
                            public void onAdFailedToLoad(@NonNull com.google.android.gms.ads.LoadAdError adError) {
                                templateView.setVisibility(View.GONE);
                            }
                        })
                        .build();
                adLoader.loadAd(new AdRequest.Builder().build());
            }
        }
    }
}
