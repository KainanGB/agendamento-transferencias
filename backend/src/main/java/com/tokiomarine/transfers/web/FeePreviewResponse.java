package com.tokiomarine.transfers.web;

import java.math.BigDecimal;

public final class FeePreviewResponse {

    private final BigDecimal fee;

    public FeePreviewResponse(BigDecimal fee) {
        this.fee = fee;
    }

    public BigDecimal getFee() {
        return fee;
    }
}
