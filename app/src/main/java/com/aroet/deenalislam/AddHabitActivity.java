package com.aroet.deenalislam;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.aroet.deenalislam.database.Habit;
import com.aroet.deenalislam.database.HabitDatabase;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddHabitActivity extends AppCompatActivity {

    private EditText etName, etDesc;
    private ChipGroup chipGroup;
    private String reminderTime = "00:00";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        androidx.activity.EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_habit);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        etName = findViewById(R.id.etHabitName);
        etDesc = findViewById(R.id.etHabitDesc);
        chipGroup = findViewById(R.id.chipGroupCategory);

        findViewById(R.id.btnSetReminder).setOnClickListener(v -> showTimePicker());

        findViewById(R.id.btnSaveHabit).setOnClickListener(v -> saveHabit());
    }

    private void showTimePicker() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            reminderTime = String.format("%02d:%02d", hourOfDay, minute);
            Toast.makeText(this, "Reminder set for " + reminderTime, Toast.LENGTH_SHORT).show();
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void saveHabit() {
        String name = etName.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();
        
        if (name.isEmpty()) {
            etName.setError("Required");
            return;
        }

        int selectedId = chipGroup.getCheckedChipId();
        Chip chip = findViewById(selectedId);
        String category = chip != null ? chip.getText().toString() : "Other";

        String icon = "habit_tracker";
        if (category.equals("Salah")) icon = "ic_namaz_v2";
        else if (category.equals("Quran")) icon = "ic_quran";
        else if (category.equals("Dhikr")) icon = "ic_dhikr_dua";

        Habit habit = new Habit(name, desc, category, "BOOLEAN", 1, icon, reminderTime, "DAILY");

        executor.execute(() -> {
            HabitDatabase.getInstance(this).habitDao().insertHabit(habit);
            runOnUiThread(() -> {
                Toast.makeText(this, "Habit created!", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
