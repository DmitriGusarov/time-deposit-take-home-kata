package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class StudentInterestPolicyTest {

    private final StudentInterestPolicy policy = new StudentInterestPolicy();

    @Test
    void paysThreePercentPerYearUpToDay365() {
        TimeDeposit deposit = new TimeDeposit(1, "student", 1200.00, 365);

        assertThat(policy.monthlyInterest(deposit)).isEqualTo(3.0);
    }

    @ParameterizedTest(name = "days {0}")
    @ValueSource(ints = {366, 367})
    void paysNothingFromDay366(int days) {
        TimeDeposit deposit = new TimeDeposit(1, "student", 1200.00, days);

        assertThat(policy.monthlyInterest(deposit)).isEqualTo(0.0);
    }
}
