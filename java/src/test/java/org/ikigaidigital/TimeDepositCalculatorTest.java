package org.ikigaidigital;

import org.ikigaidigital.domain.interest.InterestPolicyRegistry;
import org.ikigaidigital.domain.interest.PlanType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The registry constructor is the calculator's extension seam (README, "Extension seam").
 * Legacy behaviour with the default policies is pinned by {@link TimeDepositCalculatorCharacterizationTest}.
 */
class TimeDepositCalculatorTest {

    private final TimeDepositCalculator calculator = new TimeDepositCalculator(
            new InterestPolicyRegistry(Map.of(PlanType.BASIC, deposit -> 42.0)));

    @Test
    void usesThePoliciesOfTheSuppliedRegistry() {
        TimeDeposit deposit = new TimeDeposit(1, "basic", 1000.00, 31);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(1042.00);
    }

    @Test
    void keepsTheGracePeriodWhateverPolicyIsRegistered() {
        TimeDeposit deposit = new TimeDeposit(1, "basic", 1000.00, 30);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(1000.00);
    }
}
