package com.aroet.deenalislam;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.aroet.deenalislam.api.CurrencyExchangeAPI;
import com.aroet.deenalislam.api.MetalPricesAPI;
import com.aroet.deenalislam.database.ZakatRecord;
import com.aroet.deenalislam.managers.ZakatHistoryManager;
import com.aroet.deenalislam.utils.PDFExporter;
import com.aroet.deenalislam.utils.ZakatEngine;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.analytics.FirebaseAnalytics;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Currency;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ZakatCalculatorActivity extends AppCompatActivity {

    private static final String TAG = "ZakatCalculator";
    private static final BigDecimal NISAB_GOLD_GRAMS = new BigDecimal("87.48");
    private static final BigDecimal NISAB_SILVER_GRAMS = new BigDecimal("612.36");

    private RadioGroup rgNisabType;
    private RadioButton rbGold, rbSilver;
    private TextInputEditText etGoldPrice, etSilverPrice;
    private TextInputEditText etCashInHand, etGoldWeight, etSilverWeight, etStocks, etBusiness;
    private TextInputEditText etLoans, etBills;
    private TextView tvNisabValue, tvZakatStatus, tvZakatAmount, tvSelectedCurrency;
    private TextView tvTotalAssets, tvTotalLiabilities, tvNetWealth;
    private MaterialCardView cardResult;
    private androidx.appcompat.widget.Toolbar toolbar;
    private LinearLayout layoutCurrencyCorner, adBannerLayout;
    private View btnRefreshPrices;
    private Button btnCalculate, btnReset, btnExportPDF;
    private AdManager adManager;
    private FirebaseAnalytics mFirebaseAnalytics;

    private MetalPricesAPI metalAPI;
    private CurrencyExchangeAPI currencyAPI;
    private ZakatHistoryManager historyManager;
    private PDFExporter pdfExporter;
    private ZakatRecord currentCalculation;

    private final Map<String, Double> exchangeRates = new HashMap<>();
    private String selectedCurrency = "USD";
    private String goldPriceSource = "UNKNOWN", silverPriceSource = "UNKNOWN", currencySource = "UNKNOWN";
    private final DecimalFormat df = new DecimalFormat("#,##0.00");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.zakat_calculator_activity);

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "Zakat Calculator");
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "ZakatCalculatorActivity");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
        
        // Zakat header is dark Navy, so ensure status bar icons are LIGHT
        setLightStatusBar(false);

        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        initUI();
        initLogic();
        setupEvents();
        loadPrices();

        int loadId = getIntent().getIntExtra("load_id", -1);
        if (loadId != -1) loadFromHistory(loadId);
    }

    private void initUI() {
        rgNisabType = findViewById(R.id.rgNisabType); rbGold = findViewById(R.id.rbGold); rbSilver = findViewById(R.id.rbSilver);
        etGoldPrice = findViewById(R.id.etGoldPrice); etSilverPrice = findViewById(R.id.etSilverPrice);
        etCashInHand = findViewById(R.id.etCashInHand); etGoldWeight = findViewById(R.id.etGoldWeight); etSilverWeight = findViewById(R.id.etSilverWeight);
        etStocks = findViewById(R.id.etStocks); etBusiness = findViewById(R.id.etBusiness);
        etLoans = findViewById(R.id.etLoans); etBills = findViewById(R.id.etBills);
        tvNisabValue = findViewById(R.id.tvNisabValue); tvZakatStatus = findViewById(R.id.tvZakatStatus); tvZakatAmount = findViewById(R.id.tvZakatAmount);
        tvSelectedCurrency = findViewById(R.id.tvSelectedCurrency); tvTotalAssets = findViewById(R.id.tvTotalAssets);
        tvTotalLiabilities = findViewById(R.id.tvTotalLiabilities); tvNetWealth = findViewById(R.id.tvNetWealth);
        cardResult = findViewById(R.id.cardResult);
        toolbar = findViewById(R.id.toolbar);
        layoutCurrencyCorner = findViewById(R.id.layoutCurrencyCorner); btnRefreshPrices = findViewById(R.id.btnRefreshPrices);
        btnCalculate = findViewById(R.id.btnCalculate); btnReset = findViewById(R.id.btnReset); btnExportPDF = findViewById(R.id.btnExportPDF);
        adBannerLayout = findViewById(R.id.adBannerLayout);
    }

    private void initLogic() {
        metalAPI = new MetalPricesAPI(this); currencyAPI = new CurrencyExchangeAPI(this);
        historyManager = new ZakatHistoryManager(this); pdfExporter = new PDFExporter(this);
        adManager = new AdManager(this, adBannerLayout);
        adManager.loadAdmobBannerAd();

        exchangeRates.put("USD", 1.0); exchangeRates.put("BDT", 115.0);
        currencyAPI.getExchangeRates(new CurrencyExchangeAPI.OnRatesCallback() {
            @Override public void onSuccess(Map<String, Double> rates, String source) {
                if (rates != null && !isFinishing()) {
                    exchangeRates.putAll(rates);
                    currencySource = source;
                    updateNisab();
                }
            }
            @Override public void onError(String error) { Log.e(TAG, "Currency Error: " + error); }
        });
    }

    private void setupEvents() {
        toolbar.setNavigationOnClickListener(v -> finish());
        layoutCurrencyCorner.setOnClickListener(v -> showCurrencyPicker());
        btnRefreshPrices.setOnClickListener(v -> loadPrices());
        btnCalculate.setOnClickListener(v -> {
            // Calculation is a primary utility action; never interrupt a user
            // while entering or validating financial information.
            calculate();
        });
        btnReset.setOnClickListener(v -> reset());
        btnExportPDF.setOnClickListener(v -> export());
        rgNisabType.setOnCheckedChangeListener((g, id) -> updateNisab());
        TextWatcher w = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { updateNisab(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        etGoldPrice.addTextChangedListener(w); etSilverPrice.addTextChangedListener(w);
    }

    private void loadPrices() {
        if (btnRefreshPrices != null) {
            ObjectAnimator.ofFloat(btnRefreshPrices, "rotation", 0f, 360f).setDuration(1000).start();
        }
        metalAPI.getGoldPrice(new MetalPricesAPI.OnPriceCallback() {
            @Override public void onSuccess(double p, String source) {
                if (!isFinishing()) {
                    etGoldPrice.setText(String.valueOf(p));
                    goldPriceSource = source;
                    updateNisab();
                }
            }
            @Override public void onError(String e) {
                if (!isFinishing()) Toast.makeText(ZakatCalculatorActivity.this, "Gold Price Error: " + e, Toast.LENGTH_SHORT).show();
            }
        });
        metalAPI.getSilverPrice(new MetalPricesAPI.OnPriceCallback() {
            @Override public void onSuccess(double p, String source) {
                if (!isFinishing()) {
                    etSilverPrice.setText(String.valueOf(p));
                    silverPriceSource = source;
                    updateNisab();
                }
            }
            @Override public void onError(String e) {
                if (!isFinishing()) Toast.makeText(ZakatCalculatorActivity.this, "Silver Price Error: " + e, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateNisab() {
        BigDecimal goldP = getBD(etGoldPrice), silverP = getBD(etSilverPrice);
        BigDecimal threshold = (rgNisabType.getCheckedRadioButtonId() == R.id.rbGold) ?
                NISAB_GOLD_GRAMS.multiply(goldP) : NISAB_SILVER_GRAMS.multiply(silverP);
        double conv = convert(threshold.doubleValue(), "USD", selectedCurrency);

        long cacheTime = Math.max(metalAPI.getCacheTime(), currencyAPI.getCacheTime());
        String freshness = "";
        if (cacheTime > 0) {
            long diff = System.currentTimeMillis() - cacheTime;
            if (diff < 60000) freshness = " (Just now)";
            else freshness = " (" + (diff / 60000) + "m ago)";
        }

        String sourceText = (rgNisabType.getCheckedRadioButtonId() == R.id.rbGold ? goldPriceSource : silverPriceSource);
        tvNisabValue.setText("Nisab: " + getSym(selectedCurrency) + df.format(conv) + freshness + " [" + sourceText + "]");
    }

    public void setLightStatusBar(boolean isLight) {
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        windowInsetsController.setAppearanceLightStatusBars(isLight);
    }

    private void calculate() {
        if (!validateInputs()) return;

        BigDecimal goldP = getBD(etGoldPrice), silverP = getBD(etSilverPrice);
        
        // Convert monetary inputs from selected currency to USD for base calculation
        double cashUSD = convert(getBD(etCashInHand).doubleValue(), selectedCurrency, "USD");
        double stocksUSD = convert(getBD(etStocks).doubleValue(), selectedCurrency, "USD");
        double businessUSD = convert(getBD(etBusiness).doubleValue(), selectedCurrency, "USD");
        double loansUSD = convert(getBD(etLoans).doubleValue(), selectedCurrency, "USD");
        double billsUSD = convert(getBD(etBills).doubleValue(), selectedCurrency, "USD");

        BigDecimal assets = BigDecimal.valueOf(cashUSD)
                .add(getBD(etGoldWeight).multiply(goldP))
                .add(getBD(etSilverWeight).multiply(silverP))
                .add(BigDecimal.valueOf(stocksUSD))
                .add(BigDecimal.valueOf(businessUSD));
        
        BigDecimal liabilities = BigDecimal.valueOf(loansUSD).add(BigDecimal.valueOf(billsUSD));
        BigDecimal net = assets.subtract(liabilities);
        if (net.compareTo(BigDecimal.ZERO) < 0) net = BigDecimal.ZERO;

        BigDecimal nisab = (rgNisabType.getCheckedRadioButtonId() == R.id.rbGold) ?
                NISAB_GOLD_GRAMS.multiply(goldP) : NISAB_SILVER_GRAMS.multiply(silverP);

        BigDecimal zakat = ZakatEngine.calculateZakat(net, nisab);
        displayResult(assets.doubleValue(), liabilities.doubleValue(), net.doubleValue(), zakat.doubleValue(), net.compareTo(nisab) >= 0);

        ZakatRecord r = new ZakatRecord();
        r.totalAssets = assets.doubleValue();
        r.totalLiabilities = liabilities.doubleValue();
        r.netWealth = net.doubleValue();
        r.zakatAmount = zakat.doubleValue();
        r.currency = selectedCurrency;
        r.nisabType = (rgNisabType.getCheckedRadioButtonId() == R.id.rbGold ? "gold" : "silver");
        r.nisabValue = nisab.doubleValue();
        r.timestamp = System.currentTimeMillis();

        r.cashInHand = getBD(etCashInHand).doubleValue();
        r.goldWeight = getBD(etGoldWeight).doubleValue();
        r.silverWeight = getBD(etSilverWeight).doubleValue();
        r.stocks = getBD(etStocks).doubleValue();
        r.businessAssets = getBD(etBusiness).doubleValue();
        r.loans = getBD(etLoans).doubleValue();
        r.bills = getBD(etBills).doubleValue();

        // Hardening: Store source and rate
        r.priceSource = (rgNisabType.getCheckedRadioButtonId() == R.id.rbGold ? goldPriceSource : silverPriceSource);
        Double rate = exchangeRates.get(selectedCurrency);
        r.currencyRate = (rate != null) ? rate : 1.0;
        currentCalculation = r;

        historyManager.saveCalculation(r, null);
    }

    private boolean validateInputs() {
        // Basic check for extreme values to prevent overflow concerns
        BigDecimal limit = new BigDecimal("1000000000000"); // 1 Trillion
        TextInputEditText[] fields = {etCashInHand, etGoldWeight, etSilverWeight, etStocks, etBusiness, etLoans, etBills};
        for (TextInputEditText f : fields) {
            BigDecimal val = getBD(f);
            if (val.compareTo(limit) > 0) {
                f.setError("Value too large");
                return false;
            }
        }
        return true;
    }

    private void displayResult(double a, double l, double n, double z, boolean due) {
        cardResult.setVisibility(View.VISIBLE); btnExportPDF.setVisibility(View.VISIBLE);
        String s = getSym(selectedCurrency);
        tvZakatAmount.setText(s + df.format(convert(z, "USD", selectedCurrency)));
        tvTotalAssets.setText(s + df.format(convert(a, "USD", selectedCurrency)));
        tvTotalLiabilities.setText(s + df.format(convert(l, "USD", selectedCurrency)));
        tvNetWealth.setText(s + df.format(convert(n, "USD", selectedCurrency)));
        tvZakatStatus.setText(due ? "ZAKAT IS DUE" : "BELOW NISAB");
        tvZakatStatus.setBackgroundResource(due ? R.drawable.bg_status_badge : R.drawable.bg_section_card);

        cardResult.setAlpha(0f); cardResult.setTranslationY(40f);
        AnimatorSet anim = new AnimatorSet();
        anim.playTogether(ObjectAnimator.ofFloat(cardResult, "alpha", 0f, 1f), ObjectAnimator.ofFloat(cardResult, "translationY", 40f, 0f));
        anim.setDuration(500).start();
    }

    private void loadFromHistory(int id) {
        historyManager.getRecordById(id, new ZakatHistoryManager.OnSingleRecordCallback() {
            @Override public void onSuccess(ZakatRecord r) {
                if (r == null) return;
                
                etCashInHand.setText(String.valueOf(r.cashInHand));
                etGoldWeight.setText(String.valueOf(r.goldWeight));
                etSilverWeight.setText(String.valueOf(r.silverWeight));
                etStocks.setText(String.valueOf(r.stocks));
                etBusiness.setText(String.valueOf(r.businessAssets));
                etLoans.setText(String.valueOf(r.loans));
                etBills.setText(String.valueOf(r.bills));
                
                selectedCurrency = r.currency;
                tvSelectedCurrency.setText(selectedCurrency);
                
                if (r.nisabType.equalsIgnoreCase("gold")) rbGold.setChecked(true);
                else rbSilver.setChecked(true);

                currentCalculation = r;
                displayResult(r.totalAssets, r.totalLiabilities, r.netWealth, r.zakatAmount, r.netWealth >= r.nisabValue);
            }
            @Override public void onError(String e) {}
        });
    }

    @Override
    protected void onDestroy() {
        if (adManager != null) adManager.onDestroy();
        if (historyManager != null) historyManager.shutdown();
        if (metalAPI != null) metalAPI.shutdown();
        if (currencyAPI != null) currencyAPI.shutdown();
        super.onDestroy();
    }

    private void showCurrencyPicker() {
        String[] codes = {"USD", "BDT", "SAR", "PKR", "INR", "AED", "GBP", "EUR"};
        new MaterialAlertDialogBuilder(this).setTitle("Select Currency").setItems(codes, (d, w) -> {
            selectedCurrency = codes[w]; tvSelectedCurrency.setText(selectedCurrency); updateNisab();
            if (cardResult.getVisibility() == View.VISIBLE) calculate();
        }).show();
    }

    private BigDecimal getBD(TextInputEditText et) {
        if (et == null || et.getText() == null) return BigDecimal.ZERO;
        String s = et.getText().toString().trim().replace(",", ""); // Handle comma formatting if present
        if (s.isEmpty()) return BigDecimal.ZERO;
        try {
            BigDecimal val = new BigDecimal(s);
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                et.setError("Must be positive");
                return BigDecimal.ZERO;
            }
            return val;
        } catch (Exception e) {
            et.setError("Invalid number");
            return BigDecimal.ZERO;
        }
    }

    private double convert(double v, String f, String t) {
        Double rateF = exchangeRates.get(f), rateT = exchangeRates.get(t);
        return (rateF == null || rateT == null) ? v : (v / rateF) * rateT;
    }

    private String getSym(String c) { try { return Currency.getInstance(c).getSymbol(); } catch (Exception e) { return c; } }

    private void reset() {
        etCashInHand.setText(""); etGoldWeight.setText(""); etSilverWeight.setText("");
        etStocks.setText(""); etBusiness.setText(""); etLoans.setText(""); etBills.setText("");
        cardResult.setVisibility(View.GONE); btnExportPDF.setVisibility(View.GONE);
        currentCalculation = null;
    }

    private void export() {
        if (cardResult.getVisibility() != View.VISIBLE || currentCalculation == null) {
            Toast.makeText(this, "Please calculate Zakat first", Toast.LENGTH_SHORT).show();
            return;
        }
        pdfExporter.exportAndShare(currentCalculation);
    }

    @Override
    protected void onPause() {
        if (adManager != null) adManager.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adManager != null) adManager.onResume();
    }
}
