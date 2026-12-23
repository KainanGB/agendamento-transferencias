package com.tokiomarine.transfers.web;

import java.math.BigDecimal;
import java.time.LocalDate;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

import com.tokiomarine.transfers.application.ScheduleTransferCommand;

public class ScheduleTransferRequest {

    static final String AMOUNT_DIGITS_MESSAGE = "deve ter no máximo 13 dígitos inteiros e 2 casas decimais";

    private static final String ACCOUNT_PATTERN = "\\d{10}";
    private static final String ACCOUNT_MESSAGE = "deve ter exatamente 10 dígitos";

    @NotNull(message = "é obrigatória")
    @Pattern(regexp = ACCOUNT_PATTERN, message = ACCOUNT_MESSAGE)
    private String sourceAccount;

    @NotNull(message = "é obrigatória")
    @Pattern(regexp = ACCOUNT_PATTERN, message = ACCOUNT_MESSAGE)
    private String destinationAccount;

    @NotNull(message = "é obrigatório")
    @DecimalMin(value = "0.01", message = "deve ser maior que zero")
    @Digits(integer = 13, fraction = 2, message = AMOUNT_DIGITS_MESSAGE)
    private BigDecimal amount;

    @NotNull(message = "é obrigatória")
    private LocalDate transferDate;

    public ScheduleTransferCommand toCommand() {
        return new ScheduleTransferCommand(sourceAccount, destinationAccount, amount, transferDate);
    }

    public String getSourceAccount() {
        return sourceAccount;
    }

    public void setSourceAccount(String sourceAccount) {
        this.sourceAccount = sourceAccount;
    }

    public String getDestinationAccount() {
        return destinationAccount;
    }

    public void setDestinationAccount(String destinationAccount) {
        this.destinationAccount = destinationAccount;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getTransferDate() {
        return transferDate;
    }

    public void setTransferDate(LocalDate transferDate) {
        this.transferDate = transferDate;
    }
}
