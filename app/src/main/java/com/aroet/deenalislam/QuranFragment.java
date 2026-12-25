package com.aroet.deenalislam;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class QuranFragment extends Fragment {

    private InterstitialAd mInterstitialAd;
    private static final String TAG = "QuranFragment";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    private int interstitialCounter = 0;

    // Show one native ad after each ten real Surah rows. This keeps ads
    // predictable without creating an ad-only trailing slot.
    private static final int CONTENT_ROWS_PER_NATIVE_AD = 10;
    private static final int INTERSTITIAL_AD_INTERVAL = 7;

    RecyclerView recyclerViewSurah;
    EditText etSearch;
    DatabaseHelper dbHelper;
    ArrayList<HashMap<String, String>> arrayList;
    ArrayList<HashMap<String, String>> filteredList;
    SurahListRecyclerAdapter adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_quran, container, false);
        
        View header = view.findViewById(R.id.quranHeader);
        if (header != null) {
            ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            });
            ViewCompat.requestApplyInsets(header);
        }
        
        // Dashboard, Quran, and Settings have dark Navy headers, so ensure status bar icons are LIGHT (white)
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setLightStatusBar(false);
        }

        recyclerViewSurah = view.findViewById(R.id.recyclerViewSurah);
        etSearch = view.findViewById(R.id.etSearch);
        recyclerViewSurah.setLayoutManager(new LinearLayoutManager(requireContext()));

        arrayList    = new ArrayList<>();
        filteredList = new ArrayList<>();
        dbHelper     = new DatabaseHelper(requireContext());

        loadData();
        loadAdmobInterstitialAd();

        adapter = new SurahListRecyclerAdapter(requireContext(), filteredList, map -> {
            AdManager.showInterstitial(getActivity(), () -> goToReadingPage(map));
        });

        recyclerViewSurah.setAdapter(adapter);

        // Search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                filterSurah(s.toString());
            }
        });

        return view;
    }

    private void filterSurah(String query) {
        filteredList.clear();
        String normalizedQuery = query.toLowerCase().trim();
        if (normalizedQuery.isEmpty()) {
            filteredList.addAll(arrayList);
        } else {
            String q = normalizedQuery;
            for (HashMap<String, String> map : arrayList) {
                String name = map.get("name_en");
                String nameAr = map.get("name_ar");
                String meaning = map.get("name_translation_en");
                String num = map.get("surah_number");
                if ((name != null && name.toLowerCase().contains(q))
                        || (nameAr != null && nameAr.contains(q))
                        || (meaning != null && meaning.toLowerCase().contains(q))
                        || (num != null && num.contains(q))) {
                    filteredList.add(map);
                }
            }
        }
        adapter.notifyDataSetChanged();

        // Also search ayah text/meaning through the offline FTS index. Matching
        // surahs are merged into the existing chapter search results.
        if (!normalizedQuery.isEmpty() && !executor.isShutdown()) {
            executor.execute(() -> {
                Set<Integer> matchedSurahs = new HashSet<>();
                Cursor cursor = dbHelper.searchQuran(query.trim());
                if (cursor != null) {
                    int surahIdx = cursor.getColumnIndex("surah_number");
                    if (surahIdx != -1 && cursor.moveToFirst()) {
                        do { matchedSurahs.add(cursor.getInt(surahIdx)); } while (cursor.moveToNext());
                    }
                    cursor.close();
                }
                mainHandler.post(() -> {
                    if (!isAdded() || !etSearch.getText().toString().trim().equals(query.trim())) return;
                    filteredList.clear();
                    for (HashMap<String, String> map : arrayList) {
                        String number = map.get("surah_number");
                        try {
                            if (matchedSurahs.contains(Integer.parseInt(number))) filteredList.add(map);
                        } catch (Exception ignored) {}
                    }
                    // Preserve direct name/number matches even when FTS has no
                    // numeric token for the query.
                    if (filteredList.isEmpty()) {
                        for (HashMap<String, String> map : arrayList) {
                            String name = map.get("name_en");
                            String nameAr = map.get("name_ar");
                            String meaning = map.get("name_translation_en");
                            String num = map.get("surah_number");
                            if ((name != null && name.toLowerCase().contains(normalizedQuery))
                                    || (nameAr != null && nameAr.contains(query.trim()))
                                    || (meaning != null && meaning.toLowerCase().contains(normalizedQuery))
                                    || (num != null && num.contains(query.trim()))) filteredList.add(map);
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
            });
        }
    }

    // ================= LOAD DATA =================
    private void loadData() {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            try {
                Cursor cursor = dbHelper.getSurahList();
                ArrayList<HashMap<String, String>> tempList = new ArrayList<>();

                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        int sNumIdx = cursor.getColumnIndex("surah_number");
                        int arIdx = cursor.getColumnIndex("surah_name_ar");
                        int enIdx = cursor.getColumnIndex("surah_name_en");
                        int meaningIdx = cursor.getColumnIndex("surah_meaning_en");
                        int originIdx = cursor.getColumnIndex("origin");
                        int verseIdx = cursor.getColumnIndex("total_verses");

                        do {
                            HashMap<String, String> map = new HashMap<>();
                            map.put("surah_number", String.valueOf(sNumIdx != -1 ? cursor.getInt(sNumIdx) : 0));
                            map.put("name_ar", arIdx != -1 ? cursor.getString(arIdx) : "");
                            map.put("name_en", enIdx != -1 ? cursor.getString(enIdx) : "");
                            map.put("name_translation_en", meaningIdx != -1 ? cursor.getString(meaningIdx) : "");
                            map.put("origin", originIdx != -1 ? cursor.getString(originIdx) : "");
                            map.put("verses_number", String.valueOf(verseIdx != -1 ? cursor.getInt(verseIdx) : 0));
                            tempList.add(map);
                        } while (cursor.moveToNext());
                    }
                    cursor.close();
                }

                mainHandler.post(() -> {
                    if (isAdded()) {
                        arrayList.clear();
                        arrayList.addAll(tempList);
                        filteredList.clear();
                        filteredList.addAll(arrayList);
                        if (adapter != null) adapter.notifyDataSetChanged();
                        showLastRead();
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error loading Quran data", e);
            }
        });
    }

    // =========================================================
    // ADAPTER
    // =========================================================
    public static class SurahListRecyclerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private final Context context;
        ArrayList<HashMap<String, String>> list;
        OnItemClickListener listener;

        private static final int TYPE_ITEM = 0;
        private static final int TYPE_AD = 1;

        public interface OnItemClickListener {
            void onClick(HashMap<String, String> map);
        }

        public SurahListRecyclerAdapter(Context context, ArrayList<HashMap<String, String>> list,
                                        OnItemClickListener listener) {
            this.context = context;
            this.list = list;
            this.listener = listener;
        }

        @Override
        public int getItemViewType(int position) {
            return AdManager.shouldShowAds(context) && isAdPosition(position)
                    ? TYPE_AD : TYPE_ITEM;
        }

        private boolean isAdPosition(int position) {
            return position >= CONTENT_ROWS_PER_NATIVE_AD
                    && (position + 1) % (CONTENT_ROWS_PER_NATIVE_AD + 1) == 0;
        }

        private int getContentPosition(int adapterPosition) {
            if (!AdManager.shouldShowAds(context)) return adapterPosition;
            return adapterPosition - ((adapterPosition + 1) / (CONTENT_ROWS_PER_NATIVE_AD + 1));
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_AD) {
                View view = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_native_ad, parent, false);
                return new AdVH(view);
            } else {
                View view = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_surah_list, parent, false);
                return new VH(view);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

            if (holder instanceof AdVH) {
                ((AdVH) holder).loadAd();
                return;
            }

            // Smooth Entrance Animation
            holder.itemView.setAlpha(0f);
            holder.itemView.setTranslationY(40f);
            holder.itemView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(450)
                .setStartDelay(Math.min(position * 40L, 600L))
                .start();

            int realPosition = getContentPosition(position);

            if (realPosition < 0 || realPosition >= list.size()) return;

            HashMap<String, String> map = list.get(realPosition);
            VH h = (VH) holder;

            h.tv_surah_number.setText(map.get("surah_number"));
            h.tv_surah_Name.setText(map.get("name_en"));
            h.tv_sura_verses.setText(map.get("verses_number") + " Ayats");
            h.tv_surah_name_arabic.setText(map.get("name_ar"));

            // Meaning
            String meaning = map.get("name_translation_en");
            if (meaning != null && !meaning.isEmpty()) {
                h.tv_surah_meaning.setText(meaning);
                h.tv_surah_meaning.setVisibility(View.VISIBLE);
            } else {
                h.tv_surah_meaning.setVisibility(View.GONE);
            }

            // Origin badge (Meccan / Medinan)
            String origin = map.get("origin");
            if (origin != null) {
                // Keep metadata inline and flat instead of restoring pill backgrounds.
                h.tv_origin.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                if (origin.equalsIgnoreCase("Meccan") || origin.equalsIgnoreCase("Makkah") || origin.equalsIgnoreCase("Makki")) {
                    h.tv_origin.setText("Meccan");
                    h.tv_origin.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.brand_accent));
                } else {
                    h.tv_origin.setText("Medinan");
                    h.tv_origin.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.brand_primary));
                }
            }

            h.itemView.setOnClickListener(v -> listener.onClick(map));
        }

        @Override
        public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
            if (holder instanceof AdVH) {
                AdVH adHolder = (AdVH) holder;
                adHolder.templateView.destroyNativeAd();
                adHolder.templateView.setVisibility(View.GONE);
                adHolder.isAdLoaded = false;
            }
            super.onViewRecycled(holder);
        }

        @Override
        public int getItemCount() {
            if (list.isEmpty()) return 0;
            if (!AdManager.shouldShowAds(context)) return list.size();
            int adCount = Math.max(0, (list.size() - 1) / CONTENT_ROWS_PER_NATIVE_AD);
            return list.size() + adCount;
        }

        public static class VH extends RecyclerView.ViewHolder {
            TextView tv_surah_number, tv_surah_Name, tv_sura_verses, tv_surah_name_arabic,
                     tv_surah_meaning, tv_origin;

            public VH(@NonNull View itemView) {
                super(itemView);
                tv_surah_number    = itemView.findViewById(R.id.tv_surah_number);
                tv_surah_Name      = itemView.findViewById(R.id.tv_surah_Name);
                tv_sura_verses     = itemView.findViewById(R.id.tv_sura_verses);
                tv_surah_name_arabic = itemView.findViewById(R.id.tv_surah_name_arabic);
                tv_surah_meaning   = itemView.findViewById(R.id.tv_surah_meaning);
                tv_origin          = itemView.findViewById(R.id.tv_origin);
            }
        }

        public static class AdVH extends RecyclerView.ViewHolder {
            TemplateView templateView;
            boolean isAdLoaded = false;

            public AdVH(@NonNull View itemView) {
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
                            public void onAdFailedToLoad(@NonNull LoadAdError adError) {
                                templateView.setVisibility(View.GONE);
                            }
                        })
                        .build();
                adLoader.loadAd(new AdRequest.Builder().build());
            }
        }
    }

    // ================= INTERSTITIAL LOAD =================
    public void loadAdmobInterstitialAd() {
        // Now handled by AdManager
    }

    public void showInterstitialAd(int limit, HashMap<String, String> map) {
        // Now handled by AdManager
    }

    private void goToReadingPage(HashMap<String, String> map) {
        if (!isAdded()) return;
        Intent intent = new Intent(getContext(), Reading_surah_Activity.class);
        intent.putExtra("surah_number", map.get("surah_number"));
        intent.putExtra("name_ar", map.get("name_ar"));
        intent.putExtra("name_en", map.get("name_en"));
        intent.putExtra("verses_number", map.get("verses_number"));
        intent.putExtra("origin", map.get("origin"));
        
        startActivity(intent);
    }

    private void showLastRead() {
        int lastSurah = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getInt("last_read_surah", -1);
        if (lastSurah != -1) {
            // Find surah in arrayList and highlight or show a widget
            // For now, we just log it or we could add a "Continue Reading" button in the future.
            Log.d(TAG, "Last read surah: " + lastSurah);
        }
    }



    private boolean isConnected() {
        Context context = getContext();
        if (context == null) return false;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        android.net.Network network = cm.getActiveNetwork();
        if (network == null) return false;
        android.net.NetworkCapabilities cap = cm.getNetworkCapabilities(network);
        return cap != null
            && cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            && cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    @Override
    public void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
