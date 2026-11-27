package org.ikigaidigital.adapters.inbound.rest;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** BigDecimal assertions use {@code isEqualTo}, which also compares the scale. */
class TimeDepositRestMapperTest {

    @Test
    void mapsEveryFieldOfTheDepositAndItsWithdrawals() {
        var details = new TimeDepositDetails(
                new TimeDeposit(1, "basic", 1000.83, 45),
                List.of(new Withdrawal(1, new BigDecimal("100.00"), LocalDate.of(2026, 9, 15)),
                        new Withdrawal(2, new BigDecimal("50.00"), LocalDate.of(2026, 10, 1))));

        var dto = TimeDepositRestMapper.toDto(details);

        assertThat(dto.getId()).isEqualTo(1);
        assertThat(dto.getPlanType()).isEqualTo("basic");
        assertThat(dto.getBalance()).isEqualTo(new BigDecimal("1000.83"));
        assertThat(dto.getDays()).isEqualTo(45);
        assertThat(dto.getWithdrawals())
                .extracting(w -> w.getId(), w -> w.getAmount(), w -> w.getDate())
                .containsExactly(
                        tuple(1, new BigDecimal("100.00"), LocalDate.of(2026, 9, 15)),
                        tuple(2, new BigDecimal("50.00"), LocalDate.of(2026, 10, 1)));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "2500.0,             2500.00",  // a whole amount read from NUMERIC(19,2)
            "1001.6600000000001, 1001.66",  // binary noise left by repeated double additions
    })
    void presentsTheBalanceWithExactlyTwoDecimals(double balance, String expected) {
        var details = new TimeDepositDetails(new TimeDeposit(1, "basic", balance, 45), List.of());

        assertThat(TimeDepositRestMapper.toDto(details).getBalance()).isEqualTo(new BigDecimal(expected));
    }
}
