package com.aroet.deenalislam;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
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
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DuaCategoryActivity extends AppCompatActivity {

    private RecyclerView rvCategories;
    private DatabaseHelper dbHelper;
    private List<CategoryItem> categoryList = new ArrayList<>();
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dua_category);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            androidx.core.graphics.Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //===================== TOOLBAR =====================
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        rvCategories = findViewById(R.id.rvDuaCategories);
        dbHelper = new DatabaseHelper(this);

        loadCategories();

        rvCategories.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new CategoryAdapter(this, categoryList);
        rvCategories.setAdapter(adapter);
    }

    private void loadCategories() {
        categoryList.clear();
        categoryList.add(new CategoryItem("All", "সব দোয়া", getIconForCategory()));
        categoryList.add(new CategoryItem("Daily", "দৈনন্দিন দোয়া", getIconForCategory()));
        categoryList.add(new CategoryItem("Worship", "ইবাদত ও সালাত", getIconForCategory()));
        categoryList.add(new CategoryItem("Protection", "সুরক্ষা ও জিকির", getIconForCategory()));
        categoryList.add(new CategoryItem("Nature", "প্রকৃতি ও আবহাওয়া", getIconForCategory()));
        categoryList.add(new CategoryItem("Travel", "ভ্রমণ ও সফর", getIconForCategory()));
        categoryList.add(new CategoryItem("Hajj", "হজ ও উমরাহ", getIconForCategory()));
        categoryList.add(new CategoryItem("Others", "অন্যান্য দোয়া", getIconForCategory()));
    }

    private int getIconForCategory() {
        return R.drawable.ic_dua;
    }

    static class CategoryItem {
        String id, title, titleBn;
        int iconRes;
        CategoryItem(String id, String titleBn, int iconRes) {
            this.id = id; this.titleBn = titleBn; this.iconRes = iconRes;
        }
    }

    class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
        Context context;
        List<CategoryItem> list;

        CategoryAdapter(Context context, List<CategoryItem> list) {
            this.context = context; this.list = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(context).inflate(R.layout.item_menu, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            CategoryItem item = list.get(position);
            holder.title.setText(item.titleBn);
            holder.icon.setImageResource(item.iconRes);
            holder.itemView.setOnClickListener(v -> {
                AdManager.showInterstitial(DuaCategoryActivity.this, () -> {
                    Intent intent = new Intent(context, DuaActivity.class);
                    intent.putExtra("GROUP", item.id);
                    intent.putExtra("GROUP_NAME", item.titleBn);
                    context.startActivity(intent);
                });
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView title; ImageView icon;
            VH(View v) { super(v); title = v.findViewById(R.id.menuTitle); icon = v.findViewById(R.id.menuIcon); }
        }
    }
}
