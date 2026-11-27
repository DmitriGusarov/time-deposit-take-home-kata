package org.ikigaidigital.domain.interest;

import org.ikigaidigital.TimeDeposit;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoInterestPolicyTest {

    private final NoInterestPolicy policy = new NoInterestPolicy();

    @Test
    void alwaysPaysNothing() {
        TimeDeposit deposit = new TimeDeposit(1, "gold", 1000.00, 400);

        assertThat(policy.monthlyInterest(deposit)).isEqualTo(0.0);
    }
}
