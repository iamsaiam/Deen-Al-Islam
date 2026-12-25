package com.aroet.deenalislam;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.database.Cursor;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.nativead.NativeAd;

import java.util.ArrayList;
import java.util.List;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.content.Context;
import androidx.core.content.ContextCompat;

public class ChildrenName extends AppCompatActivity {

    RecyclerView recyclerView;
    LinearLayout sideIndex;
    String category;
    List<NameModel> nameList = new ArrayList<>();
    NameAdapter adapter;
    String selectedLetter = "";
    DatabaseHelper dbHelper;

    private List<NativeAd> nativeAds = new ArrayList<>();
    private AdLoader adLoader;
    private static final int ITEM_PER_AD = 8;
    private static final int AD_TYPE = 1;
    private static final int ITEM_TYPE = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_children_name);

        category = getIntent().getStringExtra("CATEGORY");
        if (category == null) category = "BOY";

        recyclerView = findViewById(R.id.recyclerView);
        sideIndex = findViewById(R.id.sideIndex);
        TextView tvHeader = findViewById(R.id.tvHeaderTitle);

        tvHeader.setText(category.equals("BOY") ? "মুসলিম শিশু ছেলেদের নাম" : "মুসলিম শিশু মেয়েদের নাম");

        dbHelper = new DatabaseHelper(this);
        loadDataFromDatabase();
        if (isConnected() && "ON".equals(getString(R.string.show_admob_ad))) {
            loadNativeAds();
        }

        adapter = new NameAdapter(nameList);
        int spanCount = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE ? 2 : 1;
        GridLayoutManager layoutManager = new GridLayoutManager(this, spanCount);
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.getItemViewType(position) == AD_TYPE ? spanCount : 1;
            }
        });
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        // Professional List Animation
        LayoutAnimationController animation = AnimationUtils.loadLayoutAnimation(this, R.anim.layout_animation_fade_slide_up);
        recyclerView.setLayoutAnimation(animation);

        createAlphabetIndex();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void loadDataFromDatabase() {
        String table = category.equals("BOY") ? "boys_names" : "girls_names";
        try {
            Cursor cursor = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT name_bn, name_en, name_ar, meaning_bn, meaning_en " +
                            "FROM " + table + " ORDER BY id ASC", null);
            while (cursor.moveToNext()) {
                nameList.add(new NameModel(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4)
                ));
            }
            cursor.close();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "ডেটাবেস থেকে নামের তথ্য পাওয়া যায়নি!", Toast.LENGTH_SHORT).show();
        }
    }

    private void createAlphabetIndex() {
        sideIndex.removeAllViews();
        String[] alphabet = {"A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"};

        for (String letter : alphabet) {
            TextView tv = new TextView(this);
            tv.setText(letter);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(12);
            int density = Math.round(getResources().getDisplayMetrics().density);
            tv.setPadding(8 * density, 6 * density, 8 * density, 6 * density);
            tv.setTextColor(getResources().getColor(R.color.text_sub, getTheme()));

            tv.setOnClickListener(v -> {
                selectedLetter = letter;
                for (int i = 0; i < sideIndex.getChildCount(); i++) {
                    TextView child = (TextView) sideIndex.getChildAt(i);
                    if (child.getText().toString().equals(selectedLetter)) {
                        int activeColor = ContextCompat.getColor(ChildrenName.this, 
                                category.equals("BOY") ? R.color.brand_primary : R.color.brand_accent);
                        child.setTextColor(activeColor);
                        child.setTypeface(null, Typeface.BOLD);
                        child.animate().scaleX(1.4f).scaleY(1.4f).setDuration(200).start();
                    } else {
                        child.setTextColor(getResources().getColor(R.color.text_sub, getTheme()));
                        child.setTypeface(null, Typeface.NORMAL);
                        child.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start();
                    }
                }

                for (int i = 0; i < nameList.size(); i++) {
                    if (nameList.get(i).english.toUpperCase().startsWith(letter)) {
                        LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                        if (layoutManager != null) {
                            int posWithAds = i;
                            if (isConnected() && !nativeAds.isEmpty()) {
                                posWithAds = i + (i / ITEM_PER_AD);
                            }
                            layoutManager.scrollToPositionWithOffset(posWithAds, 0);
                        }
                        break;
                    }
                }
            });
            sideIndex.addView(tv);
        }
    }

    private void loadNativeAds() {
        if (!AdManager.shouldShowAds(this)) return;
        adLoader = new AdLoader.Builder(this, getString(R.string.admob_native_unit_id))
                .forNativeAd(nativeAd -> {
                    nativeAds.add(nativeAd);
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                })
                .withAdListener(new AdListener() {
                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError adError) {
                        super.onAdFailedToLoad(adError);
                    }
                })
                .build();
        adLoader.loadAds(new AdRequest.Builder().build(), 5);
    }

    private boolean isConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities cap = cm.getNetworkCapabilities(network);
        return cap != null && cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    @Override
    protected void onDestroy() {
        for (NativeAd ad : nativeAds) {
            ad.destroy();
        }
        if (dbHelper != null) dbHelper.close();
        super.onDestroy();
    }

    static class NameModel {
        String bangla, english, arabic, meaningBn, meaningEn;
        public NameModel(String bn, String en, String ar, String mBn, String mEn) {
            this.bangla = bn; this.english = en; this.arabic = ar;
            this.meaningBn = mBn; this.meaningEn = mEn;
        }
    }

    class NameAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        List<NameModel> list;
        public NameAdapter(List<NameModel> list) { this.list = list; }

        @Override
        public int getItemViewType(int position) {
            if (AdManager.shouldShowAds(ChildrenName.this) && "ON".equals(getString(R.string.show_admob_ad))
                    && (position + 1) % (ITEM_PER_AD + 1) == 0 && !nativeAds.isEmpty()) {
                return AD_TYPE;
            }
            return ITEM_TYPE;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == AD_TYPE) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_native_ad, parent, false);
                return new AdViewHolder(v);
            } else {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_name_card, parent, false);
                return new NameViewHolder(v);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (getItemViewType(position) == AD_TYPE) {
                AdViewHolder adHolder = (AdViewHolder) holder;
                if (!nativeAds.isEmpty()) {
                    int adIndex = (position / (ITEM_PER_AD + 1)) % nativeAds.size();
                    adHolder.template.setNativeAd(nativeAds.get(adIndex));
                    adHolder.template.setVisibility(View.VISIBLE);
                } else {
                    adHolder.template.setVisibility(View.GONE);
                }
            } else {
                int actualPos = position;
                if (AdManager.shouldShowAds(ChildrenName.this) && !nativeAds.isEmpty()) {
                    actualPos = position - (position / (ITEM_PER_AD + 1));
                }
                
                NameModel m = list.get(actualPos);
                NameViewHolder nameHolder = (NameViewHolder) holder;
                nameHolder.tvBn.setText(m.bangla);
                nameHolder.tvEn.setText(m.english);
                nameHolder.tvAr.setText(m.arabic);
                nameHolder.tvMBn.setText("অর্থ: " + m.meaningBn);
                nameHolder.tvMEn.setText("Meaning: " + m.meaningEn);

                int themeColor = ContextCompat.getColor(nameHolder.itemView.getContext(), 
                        category.equals("BOY") ? R.color.brand_primary : R.color.brand_accent);
                nameHolder.sideBar.setBackgroundColor(themeColor);
                nameHolder.tvAr.setTextColor(themeColor);

                // Professional click animation
                nameHolder.itemView.setOnClickListener(v -> {
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(100).withEndAction(() -> {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                    }).start();
                });
            }
        }

        @Override
        public int getItemCount() {
            if (list.isEmpty()) return 0;
            boolean showAd = isConnected() && "ON".equals(getString(R.string.show_admob_ad));
            if (!showAd || nativeAds.isEmpty()) return list.size();
            return list.size() + (list.size() / ITEM_PER_AD);
        }

        class NameViewHolder extends RecyclerView.ViewHolder {
            TextView tvBn, tvEn, tvAr, tvMBn, tvMEn;
            View sideBar;
            public NameViewHolder(@NonNull View itemView) {
                super(itemView);
                tvBn = itemView.findViewById(R.id.tvBanglaName);
                tvEn = itemView.findViewById(R.id.tvEnglishName);
                tvAr = itemView.findViewById(R.id.tvArabicName);
                tvMBn = itemView.findViewById(R.id.tvMeaningBangla);
                tvMEn = itemView.findViewById(R.id.tvMeaningEnglish);
                sideBar = itemView.findViewById(R.id.sideBar);
            }
        }

        class AdViewHolder extends RecyclerView.ViewHolder {
            TemplateView template;
            public AdViewHolder(@NonNull View itemView) {
                super(itemView);
                template = itemView.findViewById(R.id.my_template);
            }
        }
    }
}
