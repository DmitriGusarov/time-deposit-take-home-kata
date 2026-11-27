package org.ikigaidigital.adapters.inbound.rest;

import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.application.port.inbound.GetTimeDepositsQuery;
import org.ikigaidigital.application.port.inbound.UpdateBalancesUseCase;
import org.ikigaidigital.domain.TimeDepositDetails;
import org.ikigaidigital.domain.Withdrawal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The REST adapter's wire format, with the inbound ports replaced by fixed stubs (no database).
 * What the endpoints do to the data is covered end to end by {@code TimeDepositApiIT}.
 */
@WebMvcTest(TimeDepositController.class)
class TimeDepositControllerTest {

    @TestConfiguration
    static class StubPorts {

        @Bean
        GetTimeDepositsQuery getTimeDepositsQuery() {
            return () -> List.of(
                    new TimeDepositDetails(new TimeDeposit(1, "basic", 1000.83, 45),
                            List.of(new Withdrawal(7, new BigDecimal("100.00"), LocalDate.of(2026, 9, 15)))),
                    new TimeDepositDetails(new TimeDeposit(2, "basic", 2500.0, 30), List.of()));
        }

        @Bean
        UpdateBalancesUseCase updateBalancesUseCase() {
            return () -> { };
        }
    }

    @Autowired
    MockMvc mockMvc;

    @Test
    void getReturnsTheContractShapeWithTwoDecimalAmounts() throws Exception {
        // The raw body is compared, not jsonPath values: jsonPath reads numbers as doubles and
        // would accept 2500.0 where the contract promises 2500.00.
        mockMvc.perform(get("/time-deposits"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(content().string(
                        "[{\"id\":1,\"planType\":\"basic\",\"balance\":1000.83,\"days\":45,"
                                + "\"withdrawals\":[{\"id\":7,\"amount\":100.00,\"date\":\"2026-09-15\"}]},"
                                + "{\"id\":2,\"planType\":\"basic\",\"balance\":2500.00,\"days\":30,"
                                + "\"withdrawals\":[]}]"));
    }

    @Test
    void postRespondsNoContentWithAnEmptyBody() throws Exception {
        mockMvc.perform(post("/time-deposits/balances"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }
}
