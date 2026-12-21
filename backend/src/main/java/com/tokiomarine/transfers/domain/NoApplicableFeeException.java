package com.tokiomarine.transfers.domain;

public class NoApplicableFeeException extends RuntimeException {

    public NoApplicableFeeException(long days) {
        super(String.format(
                "Não há taxa aplicável para uma transferência daqui a %d dia(s). "
                        + "Escolha uma data entre hoje e 50 dias à frente.", days));
    }
}
