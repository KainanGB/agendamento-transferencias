package com.tokiomarine.transfers.web;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.tokiomarine.transfers.domain.Transfer;

public final class TransferResponse {

    private final Long id;
    private final String sourceAccount;
    private final String destinationAccount;
    private final BigDecimal amount;
    private final BigDecimal fee;
    private final LocalDate transferDate;
    private final LocalDate schedulingDate;

    private TransferResponse(Transfer transfer) {
        this.id = transfer.getId();
        this.sourceAccount = transfer.getSourceAccount();
        this.destinationAccount = transfer.getDestinationAccount();
        this.amount = transfer.getAmount();
        this.fee = transfer.getFee();
        this.transferDate = transfer.getTransferDate();
        this.schedulingDate = transfer.getSchedulingDate();
    }

    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(transfer);
    }

    public Long getId() {
        return id;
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

    public BigDecimal getFee() {
        return fee;
    }

    public LocalDate getTransferDate() {
        return transferDate;
    }

    public LocalDate getSchedulingDate() {
        return schedulingDate;
    }
}
