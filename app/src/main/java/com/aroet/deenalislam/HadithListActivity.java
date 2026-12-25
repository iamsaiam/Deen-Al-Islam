package com.aroet.deenalislam;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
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
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.ads.nativetemplates.TemplateView;
import android.content.Context;
import android.view.LayoutInflater;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HadithListActivity extends AppCompatActivity {

    RecyclerView rvHadithList;
    TextView tvHeaderTitle;
    ImageView btnBack;

    DatabaseHelper dbHelper;
    ArrayList<HashMap<String, String>> hadithArrayList = new ArrayList<>();
    HadithListAdapter adapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    int bookId;
    String chapterTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hadith_list);
        View root = findViewById(R.id.main);
        View header = findViewById(R.id.hadithReadingHeader);
        final int headerTopPadding = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(header.getPaddingLeft(), headerTopPadding + systemBars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            v.setPadding(v.getPaddingLeft(), 0, v.getPaddingRight(), systemBars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);

        // Intent থেকে চ্যাপ্টার ডাটা রিসিভ
        bookId = getIntent().getIntExtra("book_id", 1);
        chapterTitle = getIntent().getStringExtra("chapter_title");

        initViews();
        dbHelper = new DatabaseHelper(this);
        loadHadithsByChapter();
        setupRecyclerView();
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
        executor.shutdown();
        super.onDestroy();
    }

    private void initViews() {
        rvHadithList = findViewById(R.id.rvHadithList);
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        btnBack = findViewById(R.id.btnBack);

        tvHeaderTitle.setText(chapterTitle);
        btnBack.setOnClickListener(v -> finish());
    }

    private void loadHadithsByChapter() {
        executor.execute(() -> {
            ArrayList<HashMap<String, String>> tempList = new ArrayList<>();
            Cursor cursor = dbHelper.getHadithsByChapter(bookId, chapterTitle);

            if (cursor != null) {
                int noIdx = cursor.getColumnIndex("hadith_number");
                int arIdx = cursor.getColumnIndex("ar");
                int bnIdx = cursor.getColumnIndex("bn");
                int gradeIdx = cursor.getColumnIndex("grade");
                int colorIdx = cursor.getColumnIndex("grade_color");
                int titleIdx = cursor.getColumnIndex("title");

                if (cursor.moveToFirst()) {
                    do {
                        HashMap<String, String> map = new HashMap<>();
                        map.put("no", noIdx != -1 ? cursor.getString(noIdx) : "");
                        map.put("arabic", arIdx != -1 ? cursor.getString(arIdx) : "");
                        map.put("bangla", bnIdx != -1 ? cursor.getString(bnIdx) : "");
                        map.put("grade", gradeIdx != -1 ? cursor.getString(gradeIdx) : "");
                        map.put("g_color", colorIdx != -1 ? cursor.getString(colorIdx) : "");
                        map.put("chapter", titleIdx != -1 ? cursor.getString(titleIdx) : "");

                        tempList.add(map);
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }

            mainHandler.post(() -> {
                if (!isFinishing()) {
                    hadithArrayList.clear();
                    hadithArrayList.addAll(tempList);
                    if (adapter != null) adapter.notifyDataSetChanged();
                }
            });
        });
    }

    private void setupRecyclerView() {
        rvHadithList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HadithListAdapter();
        rvHadithList.setAdapter(adapter);
    }

    // --- প্রিমিয়াম অ্যাডাপ্টার ক্লাস ---
    private class HadithListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private static final int TYPE_ITEM = 0;
        private static final int TYPE_AD = 1;
        private static final int CONTENT_ROWS_PER_NATIVE_AD = 10;

        @Override
        public int getItemViewType(int position) {
            return AdManager.shouldShowAds(HadithListActivity.this) && isAdPosition(position)
                    ? TYPE_AD : TYPE_ITEM;
        }

        private boolean isAdPosition(int position) {
            return position >= CONTENT_ROWS_PER_NATIVE_AD
                    && (position + 1) % (CONTENT_ROWS_PER_NATIVE_AD + 1) == 0;
        }

        private int getContentPosition(int adapterPosition) {
            if (!AdManager.shouldShowAds(HadithListActivity.this)) return adapterPosition;
            return adapterPosition - ((adapterPosition + 1) / (CONTENT_ROWS_PER_NATIVE_AD + 1));
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_AD) {
                View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_native_ad, parent, false);
                return new AdViewHolder(view);
            } else {
                View view = getLayoutInflater().inflate(R.layout.item_hadith_card, parent, false);
                return new HadithViewHolder(view);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder instanceof AdViewHolder) {
                ((AdViewHolder) holder).loadAd();
                return;
            }

            int realPosition = getContentPosition(position);

            if (realPosition >= hadithArrayList.size()) return;

            HashMap<String, String> item = hadithArrayList.get(realPosition);
            HadithViewHolder h = (HadithViewHolder) holder;

            // ডাটা সেট করা
            h.tvHadithNo.setText("হাদিস: " + item.get("no"));
            h.tvArabicText.setText(item.get("arabic"));
            h.tvBanglaText.setText(item.get("bangla"));
            h.tvChapterLabel.setText(item.get("chapter"));
            h.tvGrade.setText(item.get("grade"));

            // সরাসরি ডাটাবেসের কালার আইডি ব্যবহার
            String colorCode = item.get("g_color");
            if (colorCode != null && !colorCode.isEmpty()) {
                try {
                    h.tvGrade.getBackground().setTint(Color.parseColor(colorCode));
                } catch (Exception e) {
                    try {
                        h.tvGrade.getBackground().setTint(Color.parseColor("#4CAF50"));
                    } catch (Exception ignored) {}
                }
            }

            // Share button setup
            h.itemView.setOnLongClickListener(v -> {
                shareHadith(item);
                return true;
            });
        }

        private void shareHadith(HashMap<String, String> item) {
            String shareText = "হাদিস নম্বর: " + item.get("no") + "\n\n" +
                    item.get("arabic") + "\n\n" +
                    item.get("bangla") + "\n\n" +
                    "মান: " + item.get("grade") + "\n" +
                    "বই: " + chapterTitle + "\n\n" +
                    "শেয়ারড বাই: Deen Al Islam অ্যাপ";
            
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(intent, "শেয়ার করুন"));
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
            if (hadithArrayList.isEmpty()) return 0;
            if (!AdManager.shouldShowAds(HadithListActivity.this)) return hadithArrayList.size();
            int adCount = Math.max(0, (hadithArrayList.size() - 1) / CONTENT_ROWS_PER_NATIVE_AD);
            return hadithArrayList.size() + adCount;
        }

        class HadithViewHolder extends RecyclerView.ViewHolder {
            TextView tvHadithNo, tvArabicText, tvBanglaText, tvGrade, tvChapterLabel;

            public HadithViewHolder(@NonNull View v) {
                super(v);
                tvHadithNo = v.findViewById(R.id.tvHadithNo);
                tvArabicText = v.findViewById(R.id.tvArabicText);
                tvBanglaText = v.findViewById(R.id.tvHadithText);
                tvGrade = v.findViewById(R.id.tvGrade);
                tvChapterLabel = v.findViewById(R.id.tvChapterLabel);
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
