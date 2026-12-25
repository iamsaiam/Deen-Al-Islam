package com.aroet.deenalislam;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class NamazLearningFragment extends Fragment {

    private static final String PDF_FOLDER = "namaz_learning/";

    private final Guide[] guides = {
            new Guide("Namaz Practical Guide", "Prayer essentials and practical learning sheets", "namaz_practical_guide.pdf", R.drawable.ic_namaz_sikkha),
            new Guide("Haraf Mashq", "Practice Arabic letters with clarity", "haraf_mashq.pdf", R.drawable.ic_namaz_sikkha),
            new Guide("Makhraj", "Learn the correct articulation points", "makhraj.pdf", R.drawable.ic_namaz_sikkha),
            new Guide("Quran Learning Sheet", "A structured companion for Quran reading", "quran_learning_sheet.pdf", R.drawable.ic_quran)
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_namaz_learning, container, false);
        View header = view.findViewById(R.id.learningHeader);
        final int headerTopPadding = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), headerTopPadding + status.top,
                    v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(header);

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setLightStatusBar(false);
        }
        RecyclerView list = view.findViewById(R.id.rvLearningGuides);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(new GuideAdapter());
        return view;
    }

    private void openGuide(Guide guide) {
        Intent intent = new Intent(requireContext(), NamazPdfReaderActivity.class);
        intent.putExtra(NamazPdfReaderActivity.EXTRA_TITLE, guide.title);
        intent.putExtra(NamazPdfReaderActivity.EXTRA_ASSET_PATH, PDF_FOLDER + guide.assetName);
        startActivity(intent);
    }

    private final class GuideAdapter extends RecyclerView.Adapter<GuideAdapter.GuideViewHolder> {
        @NonNull
        @Override
        public GuideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new GuideViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_namaz_learning, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull GuideViewHolder holder, int position) {
            Guide guide = guides[position];
            holder.title.setText(guide.title);
            holder.subtitle.setText(guide.subtitle);
            holder.icon.setImageResource(guide.iconRes);
            holder.itemView.setOnClickListener(v -> openGuide(guide));
        }

        @Override
        public int getItemCount() {
            return guides.length;
        }

        final class GuideViewHolder extends RecyclerView.ViewHolder {
            final ImageView icon;
            final TextView title;
            final TextView subtitle;

            GuideViewHolder(@NonNull View itemView) {
                super(itemView);
                icon = itemView.findViewById(R.id.ivLearningIcon);
                title = itemView.findViewById(R.id.tvLearningTitle);
                subtitle = itemView.findViewById(R.id.tvLearningSubtitle);
            }
        }
    }

    private static final class Guide {
        final String title;
        final String subtitle;
        final String assetName;
        final int iconRes;

        Guide(String title, String subtitle, String assetName, int iconRes) {
            this.title = title;
            this.subtitle = subtitle;
            this.assetName = assetName;
            this.iconRes = iconRes;
        }
    }
}
