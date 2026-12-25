package com.aroet.deenalislam;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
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

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.nativead.NativeAd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DuaActivity extends AppCompatActivity {

    RecyclerView recyclerViewDua;
    EditText searchDua;
    LinearLayout categoryLayout;
    String selectedCategory = "All";
    String currentGroup = "All";
    TextView tvHeaderTitle;

    ArrayList<HashMap<String, String>> duaList = new ArrayList<>();
    DatabaseHelper dbHelper;
    DuaAdapter adapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    private static final int AD_INTERVAL = 6;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dua);
        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);

        dbHelper = new DatabaseHelper(this);

        currentGroup = getIntent().getStringExtra("GROUP");
        if (currentGroup == null) currentGroup = "All";
        String groupName = getIntent().getStringExtra("GROUP_NAME");
        if (groupName != null) tvHeaderTitle.setText(groupName);

        String subCat = getIntent().getStringExtra("SUB_CAT");
        if (subCat != null) selectedCategory = subCat;

        searchDua = findViewById(R.id.searchDua);
        recyclerViewDua = findViewById(R.id.recyclerViewDua);
        categoryLayout = findViewById(R.id.categoryLayout);

        recyclerViewDua.setLayoutManager(new LinearLayoutManager(this));

        setupCategories();
        loadDuaData("");

        adapter = new DuaAdapter(this, duaList);
        recyclerViewDua.setAdapter(adapter);

        searchDua.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadDuaData(s.toString());
            }

            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategories() {
        categoryLayout.removeAllViews();
        addCategoryTab("All");

        if (executor.isShutdown()) return;
        executor.execute(() -> {
            List<String> subCats = getSubCategoriesForGroup(currentGroup);
            mainHandler.post(() -> {
                if (!isFinishing()) {
                    for (String cat : subCats) {
                        addCategoryTab(cat);
                    }
                }
            });
        });
    }

    private List<String> getSubCategoriesForGroup(String group) {
        List<String> result = new ArrayList<>();
        try {
            if (group.equals("All")) {
                SQLiteDatabase db = dbHelper.getReadableDatabase();
                Cursor cursor = db.rawQuery("SELECT DISTINCT category FROM dua ORDER BY category ASC", null);
                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        do { result.add(cursor.getString(0)); } while (cursor.moveToNext());
                    }
                    cursor.close();
                }
                return result;
            }

            // Use the normalized offline taxonomy when available. This keeps
            // category navigation independent of Bengali keyword matching.
            SQLiteDatabase normalizedDb = dbHelper.getReadableDatabase();
            Cursor normalized = normalizedDb.rawQuery(
                    "SELECT DISTINCT category FROM dua WHERE group_key = ? ORDER BY category_order ASC, category ASC",
                    new String[]{group.toLowerCase()});
            if (normalized != null) {
                if (normalized.moveToFirst()) {
                    do { result.add(normalized.getString(0)); } while (normalized.moveToNext());
                }
                normalized.close();
            }
            if (!result.isEmpty()) return result;

            String[] keywords;
            switch (group) {
                case "Daily": keywords = new String[]{"%দৈনন্দিন%", "%সকাল%", "%সন্ধ্যা%", "%ঘুম%", "%আহার%", "%পোশাক%", "%ঘর%", "%ওজু%", "%বাইরে%", "%ভেতরে%", "%বাথরুম%"}; break;
                case "Worship": keywords = new String[]{"%সালাত%", "%নামাজ%", "%ইবাদত%", "%কুরআন%", "%মসজিদ%", "%আজান%", "%যাকাত%"}; break;
                case "Travel": keywords = new String[]{"%সফর%", "%ভ্রমণ%", "%যানবাহন%", "%সওয়ারী%"}; break;
                case "Protection": keywords = new String[]{"%সুরক্ষা%", "%বিপদ%", "%জিকির%", "%দুশ্চিন্তা%", "%শয়তান%", "%রোগ%"}; break;
                case "Hajj": keywords = new String[]{"%হজ%", "%উমরাহ%", "%কাবা%"}; break;
                default: return getOtherCategories();
            }

            SQLiteDatabase db = dbHelper.getReadableDatabase();
            for (String k : keywords) {
                Cursor c = db.rawQuery("SELECT DISTINCT category FROM dua WHERE category LIKE ?", new String[]{k});
                if (c != null) {
                    if (c.moveToFirst()) {
                        do {
                            String s = c.getString(0);
                            if (!result.contains(s)) result.add(s);
                        } while (c.moveToNext());
                    }
                    c.close();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    private List<String> getOtherCategories() {
        List<String> all = new ArrayList<>();
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            Cursor cursor = db.rawQuery("SELECT DISTINCT category FROM dua", null);
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    do { all.add(cursor.getString(0)); } while (cursor.moveToNext());
                }
                cursor.close();
            }

            List<String> known = new ArrayList<>();
            String[] allKeywords = {"%দৈনন্দিন%", "%সকাল%", "%সন্ধ্যা%", "%ঘুম%", "%আহার%", "%পোশাক%", "%ঘর%", "%ওজু%", "%বাইরে%", "%ভেতরে%", "%বাথরুম%", "%সালাত%", "%নামাজ%", "%ইবাদত%", "%কুরআন%", "%মসজিদ%", "%আজান%", "%যাকাত%", "%সফর%", "%ভ্রমণ%", "%যানবাহন%", "%সওয়ারী%", "%সুরক্ষা%", "%বিপদ%", "%জিকির%", "%দুশ্চিন্তা%", "%শয়তান%", "%রোগ%", "%হজ%", "%উমরাহ%", "%কাবা%"};
            for (String k : allKeywords) {
                Cursor c = db.rawQuery("SELECT DISTINCT category FROM dua WHERE category LIKE ?", new String[]{k});
                if (c != null) {
                    if (c.moveToFirst()) {
                        do { if (!known.contains(c.getString(0))) known.add(c.getString(0)); } while (c.moveToNext());
                    }
                    c.close();
                }
            }
            all.removeAll(known);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return all;
    }

    private void addCategoryTab(String catName) {
        TextView tv = new TextView(this);
        tv.setText(catName);
        int density = (int) getResources().getDisplayMetrics().density;
        tv.setPadding(16 * density, 8 * density, 16 * density, 8 * density);
        tv.setTextSize(14f);
        tv.setGravity(Gravity.CENTER);
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 12, 0);
        tv.setLayoutParams(params);

        tv.setOnClickListener(v -> {
            selectedCategory = catName;
            updateCategoryUI();
            loadDuaData(searchDua.getText().toString());
            recyclerViewDua.scheduleLayoutAnimation();
        });
        
        categoryLayout.addView(tv);
        updateCategoryUI();
    }

    private void updateCategoryUI() {
        int activeColor = ContextCompat.getColor(this, R.color.colorPrimary);
        int activeBg = ContextCompat.getColor(this, R.color.tab_active_bg);
        int inactiveColor = ContextCompat.getColor(this, R.color.tab_inactive_text);

        for (int i = 0; i < categoryLayout.getChildCount(); i++) {
            TextView tv = (TextView) categoryLayout.getChildAt(i);
            if (tv.getText().toString().equals(selectedCategory)) {
                tv.setTextColor(activeColor);
                tv.setBackgroundResource(R.drawable.bg_hijri_pill);
                if (tv.getBackground() != null) tv.getBackground().setTint(activeBg);
                tv.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tv.setTextColor(inactiveColor);
                tv.setBackgroundResource(R.drawable.bg_hijri_pill);
                if (tv.getBackground() != null) tv.getBackground().setTint(ContextCompat.getColor(this, R.color.navInactiveAlpha));
                tv.setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
    }

    private void loadDuaData(String searchText) {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            try {
                ArrayList<HashMap<String, String>> tempList = new ArrayList<>();
                SQLiteDatabase db = dbHelper.getReadableDatabase();

                StringBuilder sql = new StringBuilder("SELECT d.* FROM dua d");
                ArrayList<String> args = new ArrayList<>();
                sql.append(" WHERE 1=1");

                if (!selectedCategory.equals("All")) {
                    sql.append(" AND d.category = ?");
                    args.add(selectedCategory);
                } else if (!currentGroup.equals("All")) {
                    List<String> groupCats = getSubCategoriesForGroup(currentGroup);
                    if (!groupCats.isEmpty()) {
                        sql.append(" AND d.category IN (");
                        for (int i = 0; i < groupCats.size(); i++) {
                            sql.append("?");
                            if (i < groupCats.size() - 1) sql.append(",");
                            args.add(groupCats.get(i));
                        }
                        sql.append(")");
                    }
                }

                if (!searchText.isEmpty()) {
                    sql.append(" AND (d.category LIKE ? OR d.title_bn LIKE ? OR d.title_en LIKE ? " +
                            "OR d.arabic LIKE ? OR d.pronunciation_bn LIKE ? OR d.pronunciation_en LIKE ? " +
                            "OR d.meaning_bn LIKE ? OR d.meaning_en LIKE ? OR d.reference LIKE ?)");
                    String pattern = "%" + searchText.trim() + "%";
                    for (int i = 0; i < 9; i++) args.add(pattern);
                }

                Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]));

                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        do {
                            HashMap<String, String> map = new HashMap<>();
                            map.put("id", cursor.getString(cursor.getColumnIndexOrThrow("id")));
                            map.put("category", getStringFromCursor(cursor, "category"));
                            map.put("title_bn", getStringFromCursor(cursor, "title_bn"));
                            map.put("title_en", getStringFromCursor(cursor, "title_en"));
                            map.put("arabic", getStringFromCursor(cursor, "arabic"));
                            map.put("pronunciation_bn", getStringFromCursor(cursor, "pronunciation_bn"));
                            map.put("pronunciation_en", getStringFromCursor(cursor, "pronunciation_en"));
                            map.put("meaning_bn", getStringFromCursor(cursor, "meaning_bn"));
                            map.put("meaning_en", getStringFromCursor(cursor, "meaning_en"));
                            map.put("reference", getStringFromCursor(cursor, "reference"));
                            map.put("expanded", "false");
                            tempList.add(map);
                        } while (cursor.moveToNext());
                    }
                    cursor.close();
                }

                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        duaList.clear();
                        duaList.addAll(tempList);
                        if (adapter != null) adapter.notifyDataSetChanged();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private String getStringFromCursor(Cursor cursor, String columnName) {
        int index = cursor.getColumnIndex(columnName);
        if (index != -1) {
            String val = cursor.getString(index);
            return val != null ? val : "";
        }
        return "";
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }

    // ================= ADAPTER =================
    public static class DuaAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private final Context context;
        private final ArrayList<HashMap<String, String>> list;
        private final SharedPreferences favPrefs;
        private Set<String> favorites;

        private static final int TYPE_ITEM = 0;
        private static final int TYPE_AD = 1;

        public DuaAdapter(Context context, ArrayList<HashMap<String, String>> list) {
            this.context = context;
            this.list = list;
            this.favPrefs = context.getSharedPreferences("fav_duas", Context.MODE_PRIVATE);
            this.favorites = new HashSet<>(favPrefs.getStringSet("ids", new HashSet<>()));
        }

        @Override
        public int getItemViewType(int position) {
            return AdManager.shouldShowAds(context)
                    && (position + 1) % AD_INTERVAL == 0 ? TYPE_AD : TYPE_ITEM;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_AD) {
                View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_native_ad, parent, false);
                return new AdVH(view);
            } else {
                View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dua_recycler, parent, false);
                return new DuaVH(view);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder instanceof AdVH) {
                ((AdVH) holder).loadAd(context);
                return;
            }

            int adCountBefore = AdManager.shouldShowAds(context) ? position / AD_INTERVAL : 0;
            int realPosition = position - adCountBefore;
            if (realPosition < 0 || realPosition >= list.size()) return;

            HashMap<String, String> map = list.get(realPosition);
            DuaVH h = (DuaVH) holder;
            String id = map.get("id");

            String titlePrefix = "";
            if (((DuaActivity)context).selectedCategory.equals("All")) {
                titlePrefix = id + ". ";
            }
            h.categoryIcon.setImageResource(getCategoryIcon(map.get("category"), map.get("title_en")));
            h.title.setText(titlePrefix + map.get("title_bn"));
            h.titleEn.setText(map.get("title_en"));
            h.arabic.setText(map.get("arabic"));
            
            String pBn = map.get("pronunciation_bn");
            if (pBn != null && !pBn.isEmpty()) {
                h.pronBn.setText(pBn);
                h.layoutPronBn.setVisibility(View.VISIBLE);
            } else {
                h.layoutPronBn.setVisibility(View.GONE);
            }

            String pEn = map.get("pronunciation_en");
            if (pEn != null && !pEn.isEmpty()) {
                h.pronEn.setText(pEn);
                h.layoutPronEn.setVisibility(View.VISIBLE);
            } else {
                h.layoutPronEn.setVisibility(View.GONE);
            }

            String mBn = map.get("meaning_bn");
            if (mBn != null && !mBn.isEmpty()) {
                h.meaningBn.setText(mBn);
                h.layoutMeanBn.setVisibility(View.VISIBLE);
            } else {
                h.layoutMeanBn.setVisibility(View.GONE);
            }

            String mEn = map.get("meaning_en");
            if (mEn != null && !mEn.isEmpty()) {
                h.meaningEn.setText(mEn);
                h.layoutMeanEn.setVisibility(View.VISIBLE);
            } else {
                h.layoutMeanEn.setVisibility(View.GONE);
            }

            h.ref.setText(map.get("reference"));

            boolean expanded = Boolean.parseBoolean(map.get("expanded"));
            h.expandLayout.setVisibility(expanded ? View.VISIBLE : View.GONE);
            h.arrow.setRotation(expanded ? 180 : 0);

            if (favorites.contains(id)) {
                h.bookmarkBtn.setImageResource(R.drawable.ic_bookmark);
                h.bookmarkBtn.setColorFilter(ContextCompat.getColor(context, R.color.colorPrimary));
            } else {
                h.bookmarkBtn.setImageResource(R.drawable.ic_bookmark);
                h.bookmarkBtn.setColorFilter(ContextCompat.getColor(context, R.color.navInactive));
            }

            h.headerLayout.setOnClickListener(v -> {
                // Expanding a dua is a reading interaction, not a navigation
                // break. Keep it immediate and interruption-free.
                boolean current = Boolean.parseBoolean(map.get("expanded"));
                map.put("expanded", String.valueOf(!current));
                int adapterPosition = holder.getBindingAdapterPosition();
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    notifyItemChanged(adapterPosition);
                }
            });

            h.copyBtn.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Dua", map.get("title_bn") + "\n\n" + map.get("arabic") + "\n\n" + map.get("meaning_bn")));
                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show();
            });

            h.shareBtn.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/plain");
                intent.putExtra(Intent.EXTRA_TEXT, map.get("title_bn") + "\n\n" + map.get("arabic") + "\n\n" + map.get("meaning_bn"));
                context.startActivity(Intent.createChooser(intent, "Share via"));
            });

            h.bookmarkBtn.setOnClickListener(v -> {
                if (favorites.contains(id)) {
                    favorites.remove(id);
                    Toast.makeText(context, "Removed from bookmarks", Toast.LENGTH_SHORT).show();
                } else {
                    favorites.add(id);
                    Toast.makeText(context, "Added to bookmarks", Toast.LENGTH_SHORT).show();
                }
                favPrefs.edit().putStringSet("ids", favorites).apply();
                notifyItemChanged(holder.getAdapterPosition());
            });
        }

        @Override
        public int getItemCount() {
            return AdManager.shouldShowAds(context)
                    ? list.size() + (list.size() / AD_INTERVAL)
                    : list.size();
        }

        private int getCategoryIcon(String category, String titleEn) {
            String value = ((category == null ? "" : category) + " "
                    + (titleEn == null ? "" : titleEn)).toLowerCase();
            if (value.contains("সকাল") || value.contains("morning")) {
                return R.drawable.ic_prayer_sun_partial;
            }
            if (value.contains("সন্ধ্যা") || value.contains("evening") || value.contains("sleep")) {
                return R.drawable.ic_prayer_moon;
            }
            if (value.contains("নামাজ") || value.contains("সালাত") || value.contains("worship")
                    || value.contains("salah") || value.contains("prayer")) {
                return R.drawable.ic_prayer_mosque;
            }
            if (value.contains("সুরক্ষা") || value.contains("protection") || value.contains("safety")) {
                return R.drawable.ic_dua_protection;
            }
            if (value.contains("সফর") || value.contains("ভ্রমণ") || value.contains("travel")) {
                return R.drawable.ic_dua_travel;
            }
            if (value.contains("হজ") || value.contains("উমরাহ") || value.contains("hajj")
                    || value.contains("umrah")) {
                return R.drawable.ic_hajj_v2;
            }
            if (value.contains("আহার") || value.contains("খাবার") || value.contains("food")
                    || value.contains("gratitude")) {
                return R.drawable.ic_dua_food;
            }
            return R.drawable.ic_dua_generic;
        }

        @Override
        public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
            if (holder instanceof AdVH) {
                ((AdVH) holder).clearAd();
            }
            super.onViewRecycled(holder);
        }

        static class DuaVH extends RecyclerView.ViewHolder {
            TextView title, titleEn, arabic, pronBn, pronEn, meaningBn, meaningEn, ref;
            View headerLayout, expandLayout, layoutPronBn, layoutPronEn, layoutMeanBn, layoutMeanEn;
            ImageView arrow, categoryIcon;
            ImageButton copyBtn, shareBtn, bookmarkBtn;

            DuaVH(View itemView) {
                super(itemView);
                headerLayout = itemView.findViewById(R.id.headerLayout);
                expandLayout = itemView.findViewById(R.id.expandableLayout);
                layoutPronBn = itemView.findViewById(R.id.layoutPronBn);
                layoutPronEn = itemView.findViewById(R.id.layoutPronEn);
                layoutMeanBn = itemView.findViewById(R.id.layoutMeanBn);
                layoutMeanEn = itemView.findViewById(R.id.layoutMeanEn);
                title = itemView.findViewById(R.id.duaTitle);
                titleEn = itemView.findViewById(R.id.duaTitleEn);
                arabic = itemView.findViewById(R.id.arabicText);
                pronBn = itemView.findViewById(R.id.bnPronunciation);
                pronEn = itemView.findViewById(R.id.enPronunciation);
                meaningBn = itemView.findViewById(R.id.bnMeaning);
                meaningEn = itemView.findViewById(R.id.enMeaning);
                ref = itemView.findViewById(R.id.tvReference);
                arrow = itemView.findViewById(R.id.expandIcon);
                categoryIcon = itemView.findViewById(R.id.duaCategoryIcon);
                copyBtn = itemView.findViewById(R.id.copyBtn);
                shareBtn = itemView.findViewById(R.id.shareBtn);
                bookmarkBtn = itemView.findViewById(R.id.bookmarkBtn);
            }
        }

        static class AdVH extends RecyclerView.ViewHolder {
            com.google.android.ads.nativetemplates.TemplateView templateView;
            NativeAd nativeAd;
            AdVH(View itemView) {
                super(itemView);
                templateView = itemView.findViewById(R.id.my_template);
            }
            void loadAd(Context context) {
                if (!AdManager.shouldShowAds(context)) {
                    templateView.setVisibility(View.GONE);
                    return;
                }
                AdLoader loader = new AdLoader.Builder(context, context.getString(R.string.admob_native_unit_id))
                        .forNativeAd(ad -> {
                            nativeAd = ad;
                            templateView.setNativeAd(ad);
                            templateView.setVisibility(View.VISIBLE);
                        })
                        .withAdListener(new AdListener() {
                            @Override
                            public void onAdFailedToLoad(@NonNull LoadAdError error) {
                                templateView.setVisibility(View.GONE);
                            }
                        })
                        .build();
                loader.loadAd(new AdRequest.Builder().build());
            }

            void clearAd() {
                if (templateView != null) templateView.destroyNativeAd();
                nativeAd = null;
                if (templateView != null) templateView.setVisibility(View.GONE);
            }
        }
    }
}
