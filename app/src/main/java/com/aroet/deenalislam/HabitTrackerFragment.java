package com.aroet.deenalislam;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.aroet.deenalislam.database.Habit;
import com.aroet.deenalislam.database.HabitDatabase;
import com.aroet.deenalislam.database.HabitLog;
import com.aroet.deenalislam.managers.HabitManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.checkbox.MaterialCheckBox;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HabitTrackerFragment extends Fragment {

    private RecyclerView rvHabits;
    private HabitAdapter adapter;
    private ProgressBar mainProgressRing;
    private TextView tvProgressPercent, tvHabitCount;
    private final List<HabitWithLog> habitList = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_habit_tracker, container, false);

        MaterialToolbar toolbar = v.findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v1 -> requireActivity().getOnBackPressedDispatcher().onBackPressed());

        EdgeToEdgeHelper.apply(requireActivity(), v, v.findViewById(R.id.appBarLayout), true);

        mainProgressRing = v.findViewById(R.id.mainProgressRing);
        tvProgressPercent = v.findViewById(R.id.tvProgressPercent);
        tvHabitCount = v.findViewById(R.id.tvHabitCount);
        rvHabits = v.findViewById(R.id.rvHabits);

        rvHabits.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new HabitAdapter(getContext(), habitList);
        rvHabits.setAdapter(adapter);

        v.findViewById(R.id.btnAddHabit).setOnClickListener(v1 -> {
            android.content.Intent intent = new Intent(getContext(), AddHabitActivity.class);
            startActivity(intent);
        });

        loadData();

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        executor.execute(() -> {
            long today = HabitManager.getInstance(requireContext()).getTodayTimestamp();
            List<Habit> activeHabits = HabitDatabase.getInstance(requireContext()).habitDao().getAllActiveHabits();
            List<HabitLog> logs = HabitDatabase.getInstance(requireContext()).habitDao().getLogsForDate(today);

            habitList.clear();
            int completed = 0;
            for (Habit h : activeHabits) {
                HabitLog log = null;
                for (HabitLog l : logs) {
                    if (l.getHabitId() == h.getId()) {
                        log = l;
                        break;
                    }
                }
                if (log != null && log.isCompleted()) completed++;
                habitList.add(new HabitWithLog(h, log));
            }

            int finalCompleted = completed;
            int total = activeHabits.size();
            int percentage = total > 0 ? (completed * 100 / total) : 0;

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    mainProgressRing.setProgress(percentage);
                    tvProgressPercent.setText(percentage + "%");
                    tvHabitCount.setText(finalCompleted + " of " + total + " habits completed");
                    adapter.notifyDataSetChanged();
                    
                    if (percentage == 100 && total > 0) {
                        checkAndShowCompletionPopup(today);
                    }
                });
            }
        });
    }

    private void checkAndShowCompletionPopup(long today) {
        String lastShown = requireContext().getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
                .getString("last_congrats_date", "");
        String todayStr = String.valueOf(today);
        
        if (!lastShown.equals(todayStr)) {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Alhamdulillah!")
                .setMessage("You have completed all your sunnah goals for today. Keep up the consistency!")
                .setPositiveButton("MashaAllah", (dialog, which) -> {
                    requireContext().getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
                        .edit().putString("last_congrats_date", todayStr).apply();
                })
                .setCancelable(false)
                .show();
        }
    }

    private void toggleHabit(Habit habit, boolean checked) {
        HabitManager.getInstance(requireContext()).logHabit(habit.getId(), checked ? 1 : 0, checked, this::loadData);
    }

    static class HabitWithLog {
        Habit habit;
        HabitLog log;
        HabitWithLog(Habit h, HabitLog l) { this.habit = h; this.log = l; }
    }

    class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.VH> {
        Context context;
        List<HabitWithLog> list;

        HabitAdapter(Context context, List<HabitWithLog> list) {
            this.context = context; this.list = list;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(context).inflate(R.layout.item_habit, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            HabitWithLog item = list.get(position);
            holder.name.setText(item.habit.getName());
            
            // Keep one consistent tracker mark for every habit, matching the
            // original 5 Times Prayer row design.
            holder.icon.setImageResource(R.drawable.habit_tracker);
            
            holder.checkbox.setOnCheckedChangeListener(null);
            holder.checkbox.setChecked(item.log != null && item.log.isCompleted());
            
            holder.checkbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                toggleHabit(item.habit, isChecked);
            });

            holder.itemView.setOnClickListener(v -> {
                android.content.Intent intent = new Intent(context, HabitDetailActivity.class);
                intent.putExtra("HABIT_ID", item.habit.getId());
                context.startActivity(intent);
            });

            HabitManager.getInstance(context).getHabitStreak(item.habit.getId(), streak -> {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        holder.streak.setText("🔥 " + streak + " day streak");
                    });
                }
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView name, streak; ImageView icon;
            MaterialCheckBox checkbox;
            VH(View v) { 
                super(v); 
                name = v.findViewById(R.id.tvHabitName);
                streak = v.findViewById(R.id.tvHabitStreak);
                icon = v.findViewById(R.id.ivHabitIcon);
                checkbox = v.findViewById(R.id.cbHabit);
            }
        }
    }
}
