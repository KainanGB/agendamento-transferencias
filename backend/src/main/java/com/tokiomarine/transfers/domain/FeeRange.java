package com.tokiomarine.transfers.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Optional;

/**
 * Tabela de taxas por faixa de dias entre o agendamento e a transferência.
 * Taxa = valor fixo + percentual sobre o valor transferido.
 */
public enum FeeRange {

    SAME_DAY(0, 0, "3.00", "2.5"),
    UP_TO_10_DAYS(1, 10, "12.00", "0.0"),
    UP_TO_20_DAYS(11, 20, "0.00", "8.2"),
    UP_TO_30_DAYS(21, 30, "0.00", "6.9"),
    UP_TO_40_DAYS(31, 40, "0.00", "4.7"),
    UP_TO_50_DAYS(41, 50, "0.00", "1.7");

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private final long fromDay;
    private final long toDay;
    private final BigDecimal fixedFee;
    private final BigDecimal percentage;

    FeeRange(long fromDay, long toDay, String fixedFee, String percentage) {
        this.fromDay = fromDay;
        this.toDay = toDay;
        this.fixedFee = new BigDecimal(fixedFee);
        this.percentage = new BigDecimal(percentage);
    }

    public static Optional<FeeRange> forDays(long days) {
        return Arrays.stream(values())
                .filter(range -> days >= range.fromDay && days <= range.toDay)
                .findFirst();
    }

    /** Maior distância em dias que ainda tem taxa. */
    public static long maxDays() {
        return Arrays.stream(values()).mapToLong(FeeRange::getToDay).max().getAsLong();
    }

    public BigDecimal feeFor(BigDecimal amount) {
        BigDecimal variable = amount.multiply(percentage).divide(ONE_HUNDRED);
        return fixedFee.add(variable).setScale(2, RoundingMode.HALF_EVEN);
    }

    public long getFromDay() {
        return fromDay;
    }

    public long getToDay() {
        return toDay;
    }

    public BigDecimal getFixedFee() {
        return fixedFee;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }
}
