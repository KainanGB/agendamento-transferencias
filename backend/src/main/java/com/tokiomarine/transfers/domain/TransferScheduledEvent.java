package com.tokiomarine.transfers.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Fato de domínio: uma transferência foi agendada. Também é o corpo da mensagem no RabbitMQ. */
public final class TransferScheduledEvent {

    private final Long transferId;
    private final String sourceAccount;
    private final String destinationAccount;
    private final BigDecimal amount;
    private final BigDecimal fee;
    private final LocalDate transferDate;
    private final LocalDate schedulingDate;

    @JsonCreator
    public TransferScheduledEvent(@JsonProperty("transferId") Long transferId,
                                  @JsonProperty("sourceAccount") String sourceAccount,
                                  @JsonProperty("destinationAccount") String destinationAccount,
                                  @JsonProperty("amount") BigDecimal amount,
                                  @JsonProperty("fee") BigDecimal fee,
                                  @JsonProperty("transferDate") LocalDate transferDate,
                                  @JsonProperty("schedulingDate") LocalDate schedulingDate) {
        this.transferId = transferId;
        this.sourceAccount = sourceAccount;
        this.destinationAccount = destinationAccount;
        this.amount = amount;
        this.fee = fee;
        this.transferDate = transferDate;
        this.schedulingDate = schedulingDate;
    }

    public static TransferScheduledEvent of(Transfer transfer) {
        return new TransferScheduledEvent(transfer.getId(), transfer.getSourceAccount(),
                transfer.getDestinationAccount(), transfer.getAmount(), transfer.getFee(),
                transfer.getTransferDate(), transfer.getSchedulingDate());
    }

    public Long getTransferId() {
        return transferId;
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
