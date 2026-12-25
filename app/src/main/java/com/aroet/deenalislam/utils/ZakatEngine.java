package com.aroet.deenalislam.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ZakatEngine {
    private static final BigDecimal ZAKAT_RATE = new BigDecimal("0.025");

    public static BigDecimal calculateZakat(BigDecimal netWealth, BigDecimal nisab) {
        if (netWealth == null || nisab == null) return BigDecimal.ZERO;
        if (netWealth.compareTo(nisab) < 0) return BigDecimal.ZERO;
        return netWealth.multiply(ZAKAT_RATE).setScale(2, RoundingMode.HALF_UP);
    }
}
