package com.aroet.deenalislam;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class IslamicName extends AppCompatActivity {

    RecyclerView recyclerView;
    LinearLayout readingView;
    TextView tvDetailText, readingTitle;
    ImageView btnBackFromReading;
    CardView cardBoyNames, cardGirlNames;

    String[] titles = {
            "ইসলামে নামকরণের তাৎপর্য ও গুরুত্ব",
            "মুসলিম শিশুর জন্ম পরবর্তী করণীয়",
            "আকিকার গুরুত্ব ও ফজিলত",
            "সৎ ও নেক সন্তানের জন্য করণীয়",
            "শিশুর নাম রাখার ক্ষেত্রে নির্দেশনা"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_islamic_name);

        recyclerView = findViewById(R.id.recyclerViewIslamic);
        readingView = findViewById(R.id.readingView);
        tvDetailText = findViewById(R.id.tvDetailText);
        readingTitle = findViewById(R.id.readingTitle);
        btnBackFromReading = findViewById(R.id.btnBackFromReading);
        cardBoyNames = findViewById(R.id.cardBoyNames);
        cardGirlNames = findViewById(R.id.cardGirlNames);

        // RecyclerView Setup with Animation
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        IslamicRecyclerAdapter adapter = new IslamicRecyclerAdapter();
        recyclerView.setAdapter(adapter);
        
        // Add layout animation
        LayoutAnimationController animation = AnimationUtils.loadLayoutAnimation(this, R.anim.layout_animation_fade_slide_up);
        recyclerView.setLayoutAnimation(animation);

        cardBoyNames.setOnClickListener(v -> {
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).withEndAction(() -> {
                v.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                Intent intent = new Intent(IslamicName.this, ChildrenName.class);
                intent.putExtra("CATEGORY", "BOY");
                startActivity(intent);
            }).start();
        });

        cardGirlNames.setOnClickListener(v -> {
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).withEndAction(() -> {
                v.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                Intent intent = new Intent(IslamicName.this, ChildrenName.class);
                intent.putExtra("CATEGORY", "GIRL");
                startActivity(intent);
            }).start();
        });

        btnBackFromReading.setOnClickListener(v -> {
            readingView.animate().alpha(0f).translationY(100f).setDuration(300).withEndAction(() -> {
                readingView.setVisibility(View.GONE);
            }).start();
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);
    }

    private void openReadingView(int position) {
        readingTitle.setText(titles[position]);
        if (position == 0) tvDetailText.setText(getString(R.string.importance_text));
        else if (position == 1) tvDetailText.setText(getString(R.string.after_birth_duties));
        else if (position == 2) tvDetailText.setText(getString(R.string.aqiqah_importance));
        else if (position == 3) tvDetailText.setText(getString(R.string.good_child_duties));
        else if (position == 4) tvDetailText.setText(getString(R.string.naming_guidelines));

        readingView.setAlpha(0f);
        readingView.setTranslationY(100f);
        readingView.setVisibility(View.VISIBLE);
        readingView.animate().alpha(1f).translationY(0f).setDuration(400).start();
    }

    @Override
    public void onBackPressed() {
        if (readingView.getVisibility() == View.VISIBLE) {
            btnBackFromReading.performClick();
        } else {
            super.onBackPressed();
        }
    }

    class IslamicRecyclerAdapter extends RecyclerView.Adapter<IslamicRecyclerAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_islamic_name_page, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.title.setText(titles[position]);
            holder.itemView.setOnClickListener(v -> openReadingView(position));
        }

        @Override
        public int getItemCount() { return titles.length; }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView title;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.title);
            }
        }
    }
}
