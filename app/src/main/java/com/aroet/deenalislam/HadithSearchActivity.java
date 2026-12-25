package com.aroet.deenalislam;

import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HadithSearchActivity extends AppCompatActivity {
    private final ArrayList<HashMap<String, String>> results = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private DatabaseHelper dbHelper;
    private SearchAdapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_hadith_search);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        ImageView back = findViewById(R.id.btnBack);
        EditText search = findViewById(R.id.etSearchHadith);
        emptyView = findViewById(R.id.tvSearchEmpty);
        RecyclerView list = findViewById(R.id.rvHadithSearch);

        back.setOnClickListener(v -> finish());
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SearchAdapter();
        list.setAdapter(adapter);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadResults(s.toString().trim());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadResults(String query) {
        if (query.isEmpty()) {
            results.clear();
            adapter.notifyDataSetChanged();
            emptyView.setText("Arabic অথবা বাংলা শব্দ দিয়ে হাদিস খুঁজুন");
            emptyView.setVisibility(View.VISIBLE);
            return;
        }
        executor.execute(() -> {
            ArrayList<HashMap<String, String>> loaded = new ArrayList<>();
            Cursor cursor = dbHelper.searchHadith(query);
            if (cursor != null) {
                int no = cursor.getColumnIndex("hadith_number");
                int book = cursor.getColumnIndex("book_name");
                int ar = cursor.getColumnIndex("ar");
                int bn = cursor.getColumnIndex("bn");
                int grade = cursor.getColumnIndex("grade");
                int gradeColor = cursor.getColumnIndex("grade_color");
                int chapter = cursor.getColumnIndex("title");
                if (cursor.moveToFirst()) {
                    do {
                        HashMap<String, String> row = new HashMap<>();
                        row.put("no", value(cursor, no));
                        row.put("book", value(cursor, book));
                        row.put("arabic", value(cursor, ar));
                        row.put("bangla", value(cursor, bn));
                        row.put("grade", value(cursor, grade));
                        row.put("g_color", value(cursor, gradeColor));
                        row.put("chapter", value(cursor, chapter));
                        loaded.add(row);
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }
            mainHandler.post(() -> {
                results.clear();
                results.addAll(loaded);
                adapter.notifyDataSetChanged();
                emptyView.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
                if (results.isEmpty()) emptyView.setText("কোনো হাদিস পাওয়া যায়নি");
            });
        });
    }

    private String value(Cursor cursor, int index) {
        return index >= 0 && !cursor.isNull(index) ? cursor.getString(index) : "";
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private class SearchAdapter extends RecyclerView.Adapter<SearchHolder> {
        @NonNull @Override public SearchHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new SearchHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_hadith_card, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull SearchHolder h, int position) {
            HashMap<String, String> row = results.get(position);
            h.number.setText(row.get("book") + " • হাদিস: " + row.get("no"));
            h.arabic.setText(row.get("arabic"));
            h.bangla.setText(row.get("bangla"));
            h.chapter.setText(row.get("chapter"));
            h.grade.setText(row.get("grade"));
            try {
                String color = row.get("g_color");
                if (color != null && !color.isEmpty()) h.grade.getBackground().setTint(Color.parseColor(color));
            } catch (Exception ignored) {}
        }

        @Override public int getItemCount() { return results.size(); }
    }

    private static class SearchHolder extends RecyclerView.ViewHolder {
        TextView number, arabic, bangla, grade, chapter;
        SearchHolder(@NonNull View view) {
            super(view);
            number = view.findViewById(R.id.tvHadithNo);
            arabic = view.findViewById(R.id.tvArabicText);
            bangla = view.findViewById(R.id.tvHadithText);
            grade = view.findViewById(R.id.tvGrade);
            chapter = view.findViewById(R.id.tvChapterLabel);
        }
    }
}
