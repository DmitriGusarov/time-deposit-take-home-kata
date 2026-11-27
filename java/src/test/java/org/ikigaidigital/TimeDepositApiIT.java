package org.ikigaidigital;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test through both REST endpoints against a real PostgreSQL started by Testcontainers.
 * Flyway creates the schema once (and also inserts the demo seed, which is truncated away);
 * before every test the tables are truncated and the test's own fixture
 * ({@code fixtures/time-deposit-api-it.sql}) is loaded, so each test starts from the same data
 * regardless of order or reruns, while the container and the Spring context are still shared.
 * A method-level {@code @Sql} replaces both class-level scripts; the empty-table test uses that to
 * skip the fixture. Expected balances are the fixture plus one (or two) characterized accrual
 * periods; responses are ordered by id (repository port contract).
 * <p>
 * Requires Docker. Runs in the {@code verify} phase (failsafe), not in {@code test}.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = "TRUNCATE TABLE withdrawals, time_deposits")
@Sql("classpath:fixtures/time-deposit-api-it.sql")
class TimeDepositApiIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Test
    void getReturnsAllDepositsWithWithdrawals() throws Exception {
        mockMvc.perform(get("/time-deposits"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[*].id", contains(1, 2, 3, 4, 5, 6, 7)))
                .andExpect(jsonPath("$[*].planType",
                        contains("basic", "basic", "student", "student", "premium", "premium", "premium")))
                .andExpect(jsonPath("$[*].days", contains(45, 30, 31, 366, 45, 46, 400)))
                .andExpect(jsonPath("$[0].balance").value(1000.00))
                // jsonPath compares numbers as doubles; the raw body pins the contract's 2-decimal format
                .andExpect(content().string(containsString("\"balance\":2500.00")))
                .andExpect(jsonPath("$[0].withdrawals", hasSize(2)))
                .andExpect(jsonPath("$[0].withdrawals[0].id").value(1))
                .andExpect(jsonPath("$[0].withdrawals[0].amount").value(100.00))
                .andExpect(jsonPath("$[0].withdrawals[0].date").value("2026-09-15"))
                .andExpect(jsonPath("$[0].withdrawals[1].id").value(2))
                .andExpect(jsonPath("$[1].withdrawals", hasSize(0)))
                .andExpect(jsonPath("$[3].withdrawals[*].id", contains(3)))
                .andExpect(jsonPath("$[6].withdrawals[*].id", contains(4)))
                .andExpect(jsonPath("$[6].withdrawals[0].amount").value(250.25));
    }

    @Test
    void postUpdatesEveryBalanceAccordingToItsPlan() throws Exception {
        mockMvc.perform(post("/time-deposits/balances"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/time-deposits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].balance").value(1000.83))   // basic, 45d
                .andExpect(jsonPath("$[1].balance").value(2500.00))   // basic, 30d: no interest yet
                .andExpect(jsonPath("$[2].balance").value(1203.00))   // student, 31d
                .andExpect(jsonPath("$[3].balance").value(3000.00))   // student, 366d: stopped
                .andExpect(jsonPath("$[4].balance").value(10000.00))  // premium, 45d: not started
                .andExpect(jsonPath("$[5].balance").value(1205.00))   // premium, 46d
                .andExpect(jsonPath("$[6].balance").value(7531.75));  // premium, 400d
    }

    @Test
    void postIsNotIdempotentEachCallAccruesAnotherPeriod() throws Exception {
        mockMvc.perform(post("/time-deposits/balances")).andExpect(status().isNoContent());
        mockMvc.perform(post("/time-deposits/balances")).andExpect(status().isNoContent());

        mockMvc.perform(get("/time-deposits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].balance").value(1001.66))   // basic, 45d, two months (as the characterization test)
                .andExpect(jsonPath("$[1].balance").value(2500.00));  // still in the grace period
    }

    @Test
    @Sql(statements = "TRUNCATE TABLE withdrawals, time_deposits") // replaces the class-level fixture
    void bothEndpointsWorkOnAnEmptyTable() throws Exception {
        mockMvc.perform(post("/time-deposits/balances"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get("/time-deposits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
