package com.tokiomarine.transfers.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

@Component
public class FeeCalculator {

    /**
     * @throws NoApplicableFeeException quando a distância em dias não cai em nenhuma faixa
     */
    public BigDecimal calculate(BigDecimal amount, LocalDate schedulingDate, LocalDate transferDate) {
        long days = ChronoUnit.DAYS.between(schedulingDate, transferDate);
        return FeeRange.forDays(days)
                .orElseThrow(() -> new NoApplicableFeeException(days))
                .feeFor(amount);
    }
}
