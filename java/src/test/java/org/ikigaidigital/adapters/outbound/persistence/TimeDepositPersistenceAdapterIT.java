package org.ikigaidigital.adapters.outbound.persistence;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The persistence adapter against a real PostgreSQL (Flyway schema), without the web layer.
 * Each test runs in a rolled-back transaction on top of the test's own fixture
 * ({@code fixtures/time-deposit-persistence-it.sql}); the demo seed is truncated first.
 * <p>
 * Requires Docker. Runs in the {@code verify} phase (failsafe), not in {@code test}.
 */
@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TimeDepositPersistenceAdapter.class)
@Sql(statements = "TRUNCATE TABLE withdrawals, time_deposits")
@Sql("classpath:fixtures/time-deposit-persistence-it.sql")
class TimeDepositPersistenceAdapterIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TimeDepositPersistenceAdapter adapter;

    @Autowired
    TestEntityManager entityManager;

    @Test
    void findAllReturnsDepositsOrderedById() {
        assertThat(adapter.findAll())
                .extracting(d -> d.deposit().getId(), d -> d.deposit().getPlanType(),
                        d -> d.deposit().getBalance(), d -> d.deposit().getDays())
                .containsExactly(
                        tuple(1, "basic", 1000.00, 45),
                        tuple(2, "student", 2000.00, 31),
                        tuple(3, "premium", 3000.00, 46));
        assertThat(adapter.findAllDeposits()).extracting(TimeDeposit::getId).containsExactly(1, 2, 3);
    }

    @Test
    void findAllGroupsWithdrawalsUnderTheirDepositOrderedById() {
        List<TimeDepositDetails> details = adapter.findAll();

        assertThat(details.get(0).withdrawals())
                .extracting(Withdrawal::id, Withdrawal::amount)
                .containsExactly(tuple(10, new BigDecimal("10.00")), tuple(12, new BigDecimal("20.00")));
        assertThat(details.get(2).withdrawals()).extracting(Withdrawal::id).containsExactly(11);
    }

    @Test
    void findAllGivesADepositWithoutWithdrawalsAnEmptyList() {
        assertThat(adapter.findAll().get(1).withdrawals()).isEmpty();
    }

    @Test
    void saveBalancesPersistsTheGivenBalancesOnly() {
        List<TimeDeposit> deposits = adapter.findAllDeposits();
        deposits.get(0).setBalance(1001.6600000000001); // binary noise as left by the calculator

        adapter.saveBalances(List.of(deposits.get(0)));
        entityManager.flush();
        entityManager.clear();

        assertThat(adapter.findAllDeposits())
                .extracting(TimeDeposit::getBalance)
                .containsExactly(1001.66, 2000.00, 3000.00);
    }
}
