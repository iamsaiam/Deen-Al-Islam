package com.aroet.deenalislam;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.aroet.deenalislam.managers.PreferenceManager;
import com.airbnb.lottie.LottieAnimationView;

public class TasbihFragment extends Fragment {

    private TextView tvCount, tvTarget, tvDhikr, tvArabic, tvRounds, tvTotal;
    private ProgressBar tbProgress;
    private LottieAnimationView lottieCount;
    private LinearLayout dhikrRow;
    private SharedPreferences prefs;
    private ToneGenerator toneGenerator;
    private Vibrator vibrator;

    private int count = 0, target = 33, rounds = 0, total = 0, selectedDhikr = 0;

    private final String[] dhikrNames = {
        "SubhanAllah", "Alhamdulillah", "Allahu Akbar", "Astaghfirullah", "La ilaha illAllah",
        "La hawla wa la quwwata", "Subhanallahi wa bihamdihi", "Salawat",
        "Hasbunallahu wa ni'mal wakil", "Dua Yunus"
    };

    private final String[] dhikrArabic = {
        "سُبْحَانَ اللَّهِ",
        "الْحَمْدُ لِلَّهِ",
        "اللَّهُ أَكْبَرُ",
        "أَسْتَغْفِرُ اللَّهَ",
        "لَا إِلَٰهَ إِلَّا اللَّهُ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
        "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
        "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ"
    };

    private final int[] dhikrTargets = {33, 33, 34, 100, 100, 100, 100, 100, 100, 100};

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tasbih, container, false);

        if (getContext() != null) {
            prefs = getContext().getSharedPreferences("tasbih_v2", Context.MODE_PRIVATE);
            vibrator = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
        }
        
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
        } catch (Exception e) {
            toneGenerator = null;
        }

        tvCount    = view.findViewById(R.id.tvTasbihCount);
        tvTarget   = view.findViewById(R.id.tvTasbihTarget);
        tvDhikr    = view.findViewById(R.id.tvTasbihDhikr);
        tvArabic   = view.findViewById(R.id.tvTasbihArabic);
        tvRounds   = view.findViewById(R.id.tvRounds);
        tvTotal    = view.findViewById(R.id.tvTotal);
        tbProgress = view.findViewById(R.id.tbProgress);
        dhikrRow   = view.findViewById(R.id.dhikrRow);
        lottieCount= view.findViewById(R.id.btnTasbihLottie);

        View header = view.findViewById(R.id.tasbihHeader);
        if (header != null) {
            EdgeToEdgeHelper.apply(requireActivity(), view, header, true);
        }

        loadData();
        buildDhikrChips(view);
        updateUI();

        if (lottieCount != null) {
            lottieCount.setOnClickListener(v -> {
                lottieCount.playAnimation();
                onTap();
            });
        }

        view.findViewById(R.id.btnTasbihReset).setOnClickListener(v -> confirmReset());
        view.findViewById(R.id.btnTasbihTarget).setOnClickListener(v -> showTargetDialog());

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            requireActivity().getOnBackPressedDispatcher().onBackPressed();
        });

        // Interstitial Ad
        if (getActivity() != null) {
            AdManager.loadInterstitialAd(getActivity());
        }

        return view;
    }

    private void buildDhikrChips(View root) {
        dhikrRow.removeAllViews();
        for (int i = 0; i < dhikrNames.length; i++) {
            final int idx = i;
            TextView chip = new TextView(requireContext());
            chip.setText(dhikrNames[i]);
            chip.setTextSize(12f);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(dp(42));
            chip.setPadding(dp(16), 0, dp(16), 0);
            chip.setTypeface(null, Typeface.BOLD);
            
            if (idx == selectedDhikr) {
                chip.setTextColor(Color.WHITE);
                chip.setBackgroundResource(R.drawable.bg_tasbih_chip_active);
            } else {
                chip.setTextColor(requireContext().getColor(R.color.colorPrimary));
                chip.setBackgroundResource(R.drawable.bg_tasbih_chip);
            }

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), 0);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                selectedDhikr = idx;
                count = 0; rounds = 0; total = 0;
                target = dhikrTargets[idx];
                buildDhikrChips(root);
                updateUI();
                saveData();
            });
            dhikrRow.addView(chip);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void onTap() {
        if (count < Integer.MAX_VALUE) count++;
        if (total < Integer.MAX_VALUE) total++;
        
        feedback();
        if (count >= target) {
            if (rounds < Integer.MAX_VALUE) rounds++;
            count = 0;
            updateUI();
            saveData();
            
            final int currentRounds = rounds;
            // Use callback to show ad then toast
            if (getActivity() != null) {
                AdManager.showInterstitial(getActivity(), () -> {
                    if (isAdded() && getContext() != null) {
                        Toast.makeText(getContext(), "مَاشَاءَ اللَّهُ! Round " + currentRounds + " complete!", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            return;
        }
        animateCount();
        updateUI();
        saveData();
    }

    private void updateUI() {
        tvCount.setText(String.valueOf(count));
        tvTarget.setText("of " + target);
        tvDhikr.setText(dhikrNames[selectedDhikr]);
        if (tvArabic != null) tvArabic.setText(dhikrArabic[selectedDhikr]);
        tvRounds.setText(String.valueOf(rounds));
        tvTotal.setText(String.valueOf(total));
        tbProgress.setMax(target);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            tbProgress.setProgress(count, true);
        else tbProgress.setProgress(count);
    }

    private void animateCount() {
        tvCount.animate().scaleX(1.25f).scaleY(1.25f).setDuration(80).withEndAction(
            () -> tvCount.animate().scaleX(1f).scaleY(1f).setDuration(80).start()
        ).start();
    }

    private void feedback() {
        if (PreferenceManager.getInstance(requireContext()).isTasbihVibrateEnabled()) {
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE));
                else vibrator.vibrate(30);
            }
        }
        if (toneGenerator != null) toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 60);
    }

    private void confirmReset() {
        new AlertDialog.Builder(requireContext())
            .setTitle("Reset Tasbih")
            .setMessage("Are you sure you want to reset all counts, rounds, and total?")
            .setPositiveButton("Reset Everything", (d, w) -> {
                count = 0;
                rounds = 0;
                total = 0;
                updateUI();
                saveData();
                Toast.makeText(requireContext(), "All counts reset", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null).show();
    }

    private void showTargetDialog() {
        String[] opts = {"33", "70", "99", "100", "Custom"};
        new AlertDialog.Builder(requireContext())
            .setTitle("Set Target Count")
            .setItems(opts, (d, which) -> {
                if (which == 4) {
                    EditText et = new EditText(requireContext());
                    et.setInputType(InputType.TYPE_CLASS_NUMBER);
                    new AlertDialog.Builder(requireContext())
                        .setTitle("Custom Target").setView(et)
                        .setPositiveButton("Set", (dd, ww) -> {
                            String v = et.getText().toString();
                            if (!v.isEmpty()) { target = Integer.parseInt(v); count = 0; updateUI(); saveData(); }
                        }).setNegativeButton("Cancel", null).show();
                } else {
                    target = Integer.parseInt(opts[which]);
                    count = 0; updateUI(); saveData();
                }
            }).show();
    }

    private void saveData() {
        prefs.edit().putInt("count", count).putInt("target", target).putInt("rounds", rounds)
             .putInt("total", total).putInt("dhikr", selectedDhikr).apply();
    }

    private void loadData() {
        count        = prefs.getInt("count", 0);
        target       = prefs.getInt("target", 33);
        rounds       = prefs.getInt("rounds", 0);
        total        = prefs.getInt("total", 0);
        selectedDhikr= prefs.getInt("dhikr", 0);
        if (selectedDhikr < 0 || selectedDhikr >= dhikrNames.length) selectedDhikr = 0;
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (toneGenerator != null) toneGenerator.release();
    }
}
