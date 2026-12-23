package com.tokiomarine.transfers.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FeeCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 10);
    private final FeeCalculator calculator = new FeeCalculator();

    @ParameterizedTest(name = "{0} dia(s) sobre R$ 1000,00 = R$ {1}")
    @CsvSource({
            "0, 28.00",   // 3,00 + 2,5%
            "1, 12.00",
            "10, 12.00",
            "11, 82.00",  // 8,2%
            "20, 82.00",
            "21, 69.00",  // 6,9%
            "30, 69.00",
            "31, 47.00",  // 4,7%
            "40, 47.00",
            "41, 17.00",  // 1,7%
            "50, 17.00"
    })
    void appliesTheRangeOfTheTable(long days, String expectedFee) {
        BigDecimal fee = calculator.calculate(new BigDecimal("1000.00"), TODAY, TODAY.plusDays(days));

        assertThat(fee).isEqualByComparingTo(expectedFee);
    }

    @Test
    void roundsToCents() {
        BigDecimal fee = calculator.calculate(new BigDecimal("123.45"), TODAY, TODAY.plusDays(15));

        // 123,45 * 8,2% = 10,1229
        assertThat(fee).isEqualTo(new BigDecimal("10.12"));
    }

    @Test
    void roundsTiesToTheEvenCent() {
        BigDecimal fee = calculator.calculate(new BigDecimal("0.20"), TODAY, TODAY);

        // 3,00 + 0,20 * 2,5% = 3,005: HALF_UP daria 3,01
        assertThat(fee).isEqualTo(new BigDecimal("3.00"));
    }

    @Test
    void explainsWhyThereIsNoFee() {
        assertThatThrownBy(() -> calculator.calculate(BigDecimal.TEN, TODAY, TODAY.minusDays(3)))
                .hasMessageContaining("em data passada");
        assertThatThrownBy(() -> calculator.calculate(BigDecimal.TEN, TODAY, TODAY.plusDays(51)))
                .hasMessageContaining("daqui a 51 dias")
                .hasMessageContaining("entre hoje e 50 dias");
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 51, 365})
    void rejectsDatesOutsideTheTable(long days) {
        assertThatThrownBy(() -> calculator.calculate(BigDecimal.TEN, TODAY, TODAY.plusDays(days)))
                .isInstanceOf(NoApplicableFeeException.class);
    }
}
