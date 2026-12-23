package com.tokiomarine.transfers.domain;

public class NoApplicableFeeException extends RuntimeException {

    public NoApplicableFeeException(long days) {
        super(String.format("Não há taxa aplicável para uma transferência %s. "
                + "Escolha uma data entre hoje e %d dias à frente.", describe(days), FeeRange.maxDays()));
    }

    private static String describe(long days) {
        return days < 0 ? "em data passada" : String.format("daqui a %d dias", days);
    }
}
