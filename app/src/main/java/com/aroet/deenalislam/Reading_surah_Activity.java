package com.aroet.deenalislam;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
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
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Reading_surah_Activity extends AppCompatActivity {


    ImageView btnBack;
    TextView tvSurahName, tvSurahMeta;
    LinearLayout surahSelectorLayout;

    RecyclerView recyclerAyatList;

    DatabaseHelper dbHelper;
    ArrayList<HashMap<String, String>> ayatArrayList;
    ArrayList<HashMap<String, String>> fullSurahList;
    AyatRecyclerAdapter ayatAdapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    String surahNumber;
    Dialog dialog;
    TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_reading_surah);
        View root = findViewById(R.id.mainLayout);
        View header = findViewById(R.id.topAppBarCard);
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


        // ================= INIT =================
        dbHelper = new DatabaseHelper(this);
        ayatArrayList = new ArrayList<>();
        fullSurahList = new ArrayList<>();

        btnBack = findViewById(R.id.btnBack);
        tvSurahName = findViewById(R.id.tvSurahName);
        tvSurahMeta = findViewById(R.id.tvSurahMeta);
        surahSelectorLayout = findViewById(R.id.surahSelectorLayout);
        recyclerAyatList = findViewById(R.id.recyclerAyatList);

        recyclerAyatList.setLayoutManager(new LinearLayoutManager(this));

        // ================= TTS INIT =================
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                tts.setSpeechRate(0.9f);
            }
        });

        // ================= INTENT =================
        Intent intent = getIntent();
        if (intent != null) {
            surahNumber = intent.getStringExtra("surah_number");
            String nameEn = intent.getStringExtra("name_en");
            String nameAr = intent.getStringExtra("name_ar");
            String verses = intent.getStringExtra("verses_number");
            String origin = intent.getStringExtra("origin");

            if (nameEn != null) tvSurahName.setText(nameEn);
            updateSurahMeta(origin, verses);
        }

        // ================= LOAD =================
        if (surahNumber != null) {
            loadAyats(Integer.parseInt(surahNumber));
        }
        loadFullSurahList();

        // ================= CLICK =================
        btnBack.setOnClickListener(v -> finish());
        surahSelectorLayout.setOnClickListener(v -> showSurahSelectionDialog());
    }

    //=========================On Create Ends =============================================





    // ================= LOAD AYAT =================
    public void loadAyats(int surahNo) {
        saveLastRead(surahNo);
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            try {
                ArrayList<HashMap<String, String>> tempList = new ArrayList<>();
                Cursor cursor = dbHelper.getAyatsBySurah(surahNo);

                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        int arIdx = getColumnIndex(cursor, "arabic_ayat", "ayat_ar", "verse_ar", "text_ar", "ar", "surah_name_ar");
                        int pronIdx = getColumnIndex(cursor, "pronunciation_en", "transliteration_en", "pronunciation");
                        int pronBnIdx = getColumnIndex(cursor, "pronunciation_bn", "transliteration_bn", "pronunciation_bangla");
                        int bnIdx = getColumnIndex(cursor, "bangla_meaning", "meaning_bn", "verse_bn", "bn", "translation_bn");
                        int enIdx = getColumnIndex(cursor, "english_meaning", "meaning_en", "verse_en", "en", "translation_en");
                        int idIdx = getColumnIndex(cursor, "id", "_id");

                        do {
                            HashMap<String, String> map = new HashMap<>();
                            map.put("id", String.valueOf(idIdx != -1 ? cursor.getInt(idIdx) : 0));
                            map.put("name_ar", arIdx != -1 ? cursor.getString(arIdx) : "");
                            map.put("pronunciation_en", pronIdx != -1 ? cursor.getString(pronIdx) : "");
                            map.put("pronunciation_bn", pronBnIdx != -1 ? cursor.getString(pronBnIdx) : "");
                            map.put("bangla_meaning", bnIdx != -1 ? cursor.getString(bnIdx) : "");
                            map.put("english_meaning", enIdx != -1 ? cursor.getString(enIdx) : "");
                            tempList.add(map);
                        } while (cursor.moveToNext());
                    }
                    cursor.close();
                }

                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        ayatArrayList.clear();
                        ayatArrayList.addAll(tempList);
                        if (ayatAdapter == null) {
                            ayatAdapter = new AyatRecyclerAdapter(ayatArrayList);
                            recyclerAyatList.setAdapter(ayatAdapter);
                        } else {
                            ayatAdapter.notifyDataSetChanged();
                        }
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void saveLastRead(int surahNo) {
        getSharedPreferences("app_prefs", MODE_PRIVATE).edit()
                .putInt("last_read_surah", surahNo)
                .putLong("last_read_timestamp", System.currentTimeMillis())
                .apply();
    }

    private int getColumnIndex(Cursor cursor, String... names) {
        for (String name : names) {
            int idx = cursor.getColumnIndex(name);
            if (idx != -1) return idx;
        }
        return -1;
    }

    // ================= SURAH LIST =================
    private void loadFullSurahList() {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            try {
                ArrayList<HashMap<String, String>> tempList = new ArrayList<>();
                Cursor cursor = dbHelper.getSurahList();
                if (cursor != null) {
                    if (cursor.moveToFirst()) {
                        int sNumIdx = cursor.getColumnIndex("surah_number");
                        int arIdx = cursor.getColumnIndex("surah_name_ar");
                        int enIdx = cursor.getColumnIndex("surah_name_en");
                        int originIdx = cursor.getColumnIndex("origin");
                        int verseIdx = cursor.getColumnIndex("total_verses");

                        do {
                            HashMap<String, String> map = new HashMap<>();
                            map.put("surah_number", String.valueOf(sNumIdx != -1 ? cursor.getInt(sNumIdx) : 0));
                            map.put("name_ar", arIdx != -1 ? cursor.getString(arIdx) : "");
                            map.put("name_en", enIdx != -1 ? cursor.getString(enIdx) : "");
                            map.put("origin", originIdx != -1 ? cursor.getString(originIdx) : "");
                            map.put("verses_number", String.valueOf(verseIdx != -1 ? cursor.getInt(verseIdx) : 0));
                            tempList.add(map);
                        } while (cursor.moveToNext());
                    }
                    cursor.close();
                }

                mainHandler.post(() -> {
                    if (!isFinishing()) {
                        fullSurahList.clear();
                        fullSurahList.addAll(tempList);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void updateSurahMeta(String origin, String verses) {
        String originText = origin == null ? "" : origin.trim();
        String versesText = verses == null ? "" : verses.trim();

        StringBuilder meta = new StringBuilder();
        if (!originText.isEmpty()) {
            meta.append(originText.toUpperCase(Locale.ROOT));
        }
        if (!versesText.isEmpty()) {
            if (meta.length() > 0) meta.append("  •  ");
            meta.append(versesText).append(" AYATS");
        }

        tvSurahMeta.setText(meta.length() > 0 ? meta.toString() : "SELECT SURAH");
    }

    // ================= DIALOG SELECTOR =================
    private void showSurahSelectionDialog() {
        // A bottom sheet is easier to scan and use than a centered popup on mobile.
        dialog = new BottomSheetDialog(this);
        dialog.setContentView(R.layout.surah_selector_dialogue);

        TextView countLabel = dialog.findViewById(R.id.tvSurahCount);
        if (countLabel != null) {
            countLabel.setText(fullSurahList.size() + " Surahs");
        }

        TextView closeButton = dialog.findViewById(R.id.btnCloseSurahSelector);
        if (closeButton != null) {
            closeButton.setOnClickListener(v -> dialog.dismiss());
        }

        RecyclerView rv = dialog.findViewById(R.id.surahRecyclerView);
        rv.setLayoutManager(new LinearLayoutManager(this));
        SurahSelectionAdapter adapter = new SurahSelectionAdapter(fullSurahList);
        rv.setAdapter(adapter);

        EditText searchSurah = dialog.findViewById(R.id.searchSurah);
        if (searchSurah != null) {
            searchSurah.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    adapter.filter(s.toString());
                }
                @Override public void afterTextChanged(android.text.Editable s) {}
            });
        }

        dialog.setOnShowListener(shown -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }

            BottomSheetDialog sheetDialog = (BottomSheetDialog) dialog;
            android.widget.FrameLayout sheet = sheetDialog.findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                int screenHeight = getResources().getDisplayMetrics().heightPixels;
                android.view.ViewGroup.LayoutParams params = sheet.getLayoutParams();
                params.height = (int) (screenHeight * 0.82f);
                sheet.setLayoutParams(params);

                BottomSheetBehavior<android.widget.FrameLayout> behavior =
                        BottomSheetBehavior.from(sheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });

        dialog.show();
    }
    public void onSurahSelected(String sNo, String ar, String en, String verses, String origin) {
        if (dialog != null) dialog.dismiss();

        this.surahNumber = sNo;

        // ১. উপরের ড্রপডাউনের নাম আপডেট
        tvSurahName.setText(en);

        // ২. Toolbar metadata আপডেট
        updateSurahMeta(origin, verses);

        // ৪. নতুন সূরার আয়াতগুলো লোড করা
        if (sNo != null) {
            loadAyats(Integer.parseInt(sNo));
        }
    }

    // এটি আপনার অ্যাক্টিভিটির ভেতরে একটি ইনার ক্লাস হিসেবে লিখুন
    // এটি আপনার Reading_surah_Activity এর ভেতরে একদম নিচে বসিয়ে দিন
    private class SurahSelectionAdapter extends RecyclerView.Adapter<SurahSelectionAdapter.SVH> {
        ArrayList<HashMap<String, String>> sList;
        ArrayList<HashMap<String, String>> originalList;

        public SurahSelectionAdapter(ArrayList<HashMap<String, String>> sList) {
            this.sList = new ArrayList<>(sList);
            this.originalList = new ArrayList<>(sList);
        }

        public void filter(String query) {
            sList.clear();
            if (query.isEmpty()) {
                sList.addAll(originalList);
            } else {
                String q = query.toLowerCase().trim();
                for (HashMap<String, String> map : originalList) {
                    String nameEn = map.get("name_en");
                    String nameAr = map.get("name_ar");
                    String surahNum = map.get("surah_number");
                    
                    if ((nameEn != null && nameEn.toLowerCase().contains(q)) ||
                        (nameAr != null && nameAr.contains(q)) ||
                        (surahNum != null && surahNum.contains(q))) {
                        sList.add(map);
                    }
                }
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public SVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_surah_selector, parent, false);
            return new SVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull SVH h, int pos) {
            HashMap<String, String> map = sList.get(pos);

            // ডেটা সেট করা হচ্ছে আপনার XML এর ID অনুযায়ী
            h.nameEn.setText(map.get("name_en")); // ইংরেজি/বাংলা নাম
            h.nameAr.setText(map.get("name_ar")); // আরবী নাম
            h.verses.setText(map.get("verses_number") + " Ayats");
            h.number.setText(map.get("surah_number"));

            String origin = map.get("origin");
            if (origin != null) {
                h.origin.setBackgroundColor(Color.TRANSPARENT);
                if (origin.equalsIgnoreCase("Meccan") || origin.equalsIgnoreCase("Makkah") || origin.equalsIgnoreCase("Makki")) {
                    h.origin.setText("Meccan");
                    h.origin.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.brand_accent));
                } else {
                    h.origin.setText("Medinan");
                    h.origin.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.brand_primary));
                }
            }

            // আইটেমে ক্লিক করলে যা হবে
            h.itemView.setOnClickListener(v -> {
                onSurahSelected(
                        map.get("surah_number"),
                        map.get("name_ar"),
                        map.get("name_en"),
                        map.get("verses_number"),
                        map.get("origin")
                );
            });
        }

        @Override
        public int getItemCount() { return sList.size(); }

        class SVH extends RecyclerView.ViewHolder {
            TextView nameEn, nameAr, verses, number, origin;

            public SVH(View itemView) {
                super(itemView);
                // আপনার দেওয়া XML এর ID গুলোর সাথে হুবহু মিল রেখে আপডেট করা হলো
                nameEn = itemView.findViewById(R.id.tv_surah_Name);
                nameAr = itemView.findViewById(R.id.tv_surah_name_arabic);
                verses = itemView.findViewById(R.id.tv_sura_verses);
                number = itemView.findViewById(R.id.tv_surah_number);
                origin = itemView.findViewById(R.id.tv_origin);
            }
        }
    }

    // ================= ADAPTER =================
    public class AyatRecyclerAdapter extends RecyclerView.Adapter<AyatRecyclerAdapter.VH> {
        ArrayList<HashMap<String, String>> list;

        public AyatRecyclerAdapter(ArrayList<HashMap<String, String>> list) {
            this.list = list;
        }

        public class VH extends RecyclerView.ViewHolder {
            TextView tvAyatLabel, tvArabic, tvPronunciation, tvBanglaPronunciation, tvBangla, tvEnglish;
            ImageButton btnPlay, btnCopy;
            View meaningSeparator, englishPronunciationSection, banglaPronunciationSection;

            public VH(View itemView) {
                super(itemView);
                tvAyatLabel = itemView.findViewById(R.id.tvAyatLabel);
                tvArabic = itemView.findViewById(R.id.tvArabic);
                tvPronunciation = itemView.findViewById(R.id.tvEnglishPronunciation);
                tvBanglaPronunciation = itemView.findViewById(R.id.tvBanglaPronunciation);
                tvBangla = itemView.findViewById(R.id.tvBanglaMeaning);
                tvEnglish = itemView.findViewById(R.id.tvEnglishMeaning);
                btnPlay = itemView.findViewById(R.id.btnPlay);
                btnCopy = itemView.findViewById(R.id.btnCopy);
                meaningSeparator = itemView.findViewById(R.id.meaningSeparator);
                englishPronunciationSection = itemView.findViewById(R.id.englishPronunciationSection);
                banglaPronunciationSection = itemView.findViewById(R.id.banglaPronunciationSection);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ayat, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            HashMap<String, String> map = list.get(pos);

            h.tvAyatLabel.setText("AYAT " + (pos + 1));
            h.tvArabic.setText(map.get("name_ar"));

            String englishPronunciation = map.get("pronunciation_en");
            if (englishPronunciation != null && !englishPronunciation.isEmpty()) {
                h.tvPronunciation.setText(englishPronunciation);
                h.englishPronunciationSection.setVisibility(View.VISIBLE);
            } else {
                h.englishPronunciationSection.setVisibility(View.GONE);
            }

            String banglaPronunciation = map.get("pronunciation_bn");
            if (banglaPronunciation != null && !banglaPronunciation.isEmpty()) {
                h.tvBanglaPronunciation.setText(banglaPronunciation);
                h.banglaPronunciationSection.setVisibility(View.VISIBLE);
            } else {
                h.banglaPronunciationSection.setVisibility(View.GONE);
            }

            String bn = map.get("bangla_meaning");
            String en = map.get("english_meaning");

            // Bangla Meaning
            if (bn != null && !bn.isEmpty()) {
                h.tvBangla.setText(bn);
                ((View) h.tvBangla.getParent()).setVisibility(View.VISIBLE);
            } else {
                ((View) h.tvBangla.getParent()).setVisibility(View.GONE);
            }

            // English Meaning
            if (en != null && !en.isEmpty()) {
                h.tvEnglish.setText(en);
                ((View) h.tvEnglish.getParent()).setVisibility(View.VISIBLE);
            } else {
                ((View) h.tvEnglish.getParent()).setVisibility(View.GONE);
            }

            // Separator visibility
            if ((bn == null || bn.isEmpty()) && (en == null || en.isEmpty())) {
                h.meaningSeparator.setVisibility(View.GONE);
            } else {
                h.meaningSeparator.setVisibility(View.VISIBLE);
            }

            // PLAY (TTS: Bangla then English)
            h.btnPlay.setOnClickListener(v -> {
                String bangla = map.get("bangla_meaning");
                String english = map.get("english_meaning");
                tts.stop();
                if (bangla != null && !bangla.isEmpty()) {
                    tts.speak(bangla, TextToSpeech.QUEUE_FLUSH, null, "ID_BN");
                    if (english != null && !english.isEmpty()) {
                        tts.speak(english, TextToSpeech.QUEUE_ADD, null, "ID_EN");
                    }
                } else if (english != null && !english.isEmpty()) {
                    tts.speak(english, TextToSpeech.QUEUE_FLUSH, null, "ID_EN");
                }
            });

            // COPY ACTION
            h.btnCopy.setOnClickListener(v -> {
                String copyText = "Ayat " + (pos + 1) + "\n" +
                        map.get("name_ar") + "\n" +
                        "Pronunciation: " + map.get("pronunciation_en") + "\n" +
                        "Bangla Pronunciation: " + map.get("pronunciation_bn") + "\n" +
                        "Bangla: " + map.get("bangla_meaning") + "\n" +
                        "English: " + map.get("english_meaning");

                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Ayat Copy", copyText);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(Reading_surah_Activity.this, "Copied to clipboard", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }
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
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        
        executor.shutdown();
        
        super.onDestroy();
    }


}
