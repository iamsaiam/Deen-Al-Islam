package com.aroet.deenalislam;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HadithFragment extends Fragment {

    ImageView btnToggle, btnBack;
    ListView listView;
    GridView gridView;
    DatabaseHelper dbHelper;
    TextView tvTitle;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    ArrayList<HashMap<String, Object>> hadithList = new ArrayList<>();
    boolean isList = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_hadith, container, false);

        // Let the green AppBar draw behind the status bar; only the toolbar content
        // receives the top inset. Bottom space belongs to the activity navigation bar.
        View appBar = view.findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(appBar, (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), status.top, v.getPaddingRight(), 0);
            return insets;
        });
        ViewCompat.requestApplyInsets(appBar);

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setLightStatusBar(false);
        }

        dbHelper = new DatabaseHelper(requireContext());

        btnToggle = view.findViewById(R.id.btnToggle);
        ImageView btnSearch = view.findViewById(R.id.btnSearchHadith);
        btnBack = view.findViewById(R.id.btnBack);
        tvTitle = view.findViewById(R.id.tvTitle);
        listView = view.findViewById(R.id.listHadith);
        gridView = view.findViewById(R.id.gridHadith);

        btnBack.setVisibility(View.VISIBLE);

        btnBack.setOnClickListener(v -> {
            if (getActivity() != null) getActivity().onBackPressed();
        });

        loadHadithData();

        HadithAdapter adapter = new HadithAdapter();
        listView.setAdapter(adapter);
        gridView.setAdapter(adapter);

        AdapterView.OnItemClickListener itemClickListener = (adapterView, v, i, l) -> {
            HashMap<String, Object> item = hadithList.get(i);
            AdManager.showInterstitial(getActivity(), () -> {
                Intent intent = new Intent(getContext(), HadithChapterActivity.class);
                intent.putExtra("book_id", (Integer) item.get("id"));
                intent.putExtra("book_name", (String) item.get("name"));
                startActivity(intent);
            });
        };

        listView.setOnItemClickListener(itemClickListener);
        gridView.setOnItemClickListener(itemClickListener);

        btnToggle.setOnClickListener(v -> {
            if (isList) setGridView();
            else setListView();
        });

        btnSearch.setOnClickListener(v -> startActivity(
                new Intent(requireContext(), HadithSearchActivity.class)));

        return view;
    }

    private void loadHadithData() {
        if (executor.isShutdown()) return;
        executor.execute(() -> {
            Cursor cursor = dbHelper.getHadithBooksSummary();
            ArrayList<HashMap<String, Object>> tempList = new ArrayList<>();

            if (cursor != null) {
                int idIdx = cursor.getColumnIndex("book_id");
                int nameIdx = cursor.getColumnIndex("book_name");
                int countIdx = cursor.getColumnIndex("total_hadith");

                if (cursor.moveToFirst()) {
                    do {
                        HashMap<String, Object> map = new HashMap<>();
                        map.put("id", idIdx != -1 ? cursor.getInt(idIdx) : 0);
                        map.put("name", nameIdx != -1 ? cursor.getString(nameIdx) : "Unknown Book");
                        map.put("count", (countIdx != -1 ? cursor.getInt(countIdx) : 0) + " Hadith");
                        tempList.add(map);
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }

            mainHandler.post(() -> {
                if (isAdded()) {
                    hadithList.clear();
                    hadithList.addAll(tempList);
                    if (listView.getAdapter() != null) ((HadithAdapter) listView.getAdapter()).notifyDataSetChanged();
                }
            });
        });
    }

    private void setListView() {
        listView.setVisibility(View.VISIBLE);
        gridView.setVisibility(View.GONE);
        btnToggle.setImageResource(R.drawable.ic_grid);
        isList = true;
    }

    private void setGridView() {
        listView.setVisibility(View.GONE);
        gridView.setVisibility(View.VISIBLE);
        btnToggle.setImageResource(R.drawable.ic_list);
        isList = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    public class HadithAdapter extends BaseAdapter {
        @Override public int getCount() { return hadithList.size(); }
        @Override public Object getItem(int i) { return hadithList.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View view, ViewGroup parent) {
            ViewHolder holder;
            int layoutResource = (parent instanceof ListView) ? R.layout.item_hadith_list : R.layout.item_hadith_grid;

            if (view == null) {
                view = getLayoutInflater().inflate(layoutResource, parent, false);
                holder = new ViewHolder();
                holder.img = view.findViewById(R.id.imgHadith);
                holder.name = view.findViewById(R.id.tvHadithName);
                holder.count = view.findViewById(R.id.tvHadithCount);
                view.setTag(holder);
            } else {
                holder = (ViewHolder) view.getTag();
            }

            HashMap<String, Object> item = hadithList.get(i);
            if (item != null) {
                holder.name.setText((String) item.get("name"));
                holder.count.setText((String) item.get("count"));
                holder.img.setImageResource(R.drawable.ic_hadith_v2);
            }
            return view;
        }

        class ViewHolder {
            ImageView img;
            TextView name, count;
        }
    }
}
