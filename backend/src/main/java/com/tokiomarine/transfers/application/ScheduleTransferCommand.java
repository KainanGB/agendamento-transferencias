package com.tokiomarine.transfers.application;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ScheduleTransferCommand {

    private final String sourceAccount;
    private final String destinationAccount;
    private final BigDecimal amount;
    private final LocalDate transferDate;

    public ScheduleTransferCommand(String sourceAccount, String destinationAccount,
                                   BigDecimal amount, LocalDate transferDate) {
        this.sourceAccount = sourceAccount;
        this.destinationAccount = destinationAccount;
        this.amount = amount;
        this.transferDate = transferDate;
    }

    public String getSourceAccount() {
        return sourceAccount;
    }

    public String getDestinationAccount() {
        return destinationAccount;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getTransferDate() {
        return transferDate;
    }
}
