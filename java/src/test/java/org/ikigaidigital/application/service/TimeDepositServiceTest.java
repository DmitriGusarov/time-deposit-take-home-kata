package org.ikigaidigital.application.service;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.port.outbound.TimeDepositRepository;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Pure unit test of the orchestration: in-memory port, real calculator, no Spring. */
class TimeDepositServiceTest {

    private final InMemoryTimeDepositRepository repository = new InMemoryTimeDepositRepository();
    private final TimeDepositService service = new TimeDepositService(repository, new TimeDepositCalculator());

    @Test
    void updateAllBalancesLoadsAppliesInterestAndSavesBack() {
        repository.deposits.add(new TimeDeposit(1, "basic", 1000.00, 45));
        repository.deposits.add(new TimeDeposit(2, "premium", 1200.00, 10));

        service.updateAllBalances();

        assertThat(repository.saved).hasSize(2);
        assertThat(repository.saved.get(0).getBalance()).isEqualTo(1000.83);
        assertThat(repository.saved.get(1).getBalance()).isEqualTo(1200.00);
    }

    @Test
    void getAllTimeDepositsDelegatesToTheRepository() {
        repository.details = List.of(new TimeDepositDetails(new TimeDeposit(7, "student", 500.00, 100),
                List.of(new Withdrawal(1, new BigDecimal("50.00"), LocalDate.of(2026, 9, 15)))));

        List<TimeDepositDetails> result = service.getAllTimeDeposits();

        assertThat(result).containsExactlyElementsOf(repository.details);
    }

    /** Minimal fake of the outbound port – enough to observe what the service does. */
    private static class InMemoryTimeDepositRepository implements TimeDepositRepository {
        final List<TimeDeposit> deposits = new ArrayList<>();
        List<TimeDepositDetails> details = List.of();
        List<TimeDeposit> saved = List.of();

        @Override
        public List<TimeDepositDetails> findAll() {
            return details;
        }

        @Override
        public List<TimeDeposit> findAllDeposits() {
            return deposits;
        }

        @Override
        public void saveBalances(List<TimeDeposit> toSave) {
            saved = List.copyOf(toSave);
        }
    }
}
