package com.aroet.deenalislam.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@Entity(tableName = "zakat_history")
public class ZakatRecord {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public double totalAssets;
    public double totalLiabilities;
    public double netWealth;
    public double zakatAmount;
    public String currency;
    public String nisabType; // GOLD or SILVER
    public double nisabValue;
    public long timestamp;

    // Detailed fields for restoration
    public double cashInHand;
    public double goldWeight;
    public double silverWeight;
    public double stocks;
    public double businessAssets;
    public double loans;
    public double bills;

    // Production Hardening: Source and Rate tracking
    public String priceSource; // API, CACHE, or FALLBACK
    public double currencyRate; // Rate used at the time of calculation

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
