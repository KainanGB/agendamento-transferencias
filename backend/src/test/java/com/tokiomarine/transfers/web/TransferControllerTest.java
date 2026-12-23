package com.tokiomarine.transfers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;

import com.tokiomarine.transfers.domain.TransferScheduledEvent;
import com.tokiomarine.transfers.infrastructure.TransferRepository;

@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class TransferControllerTest {

    /** "Hoje" fixo nos testes: 10/01/2026. */
    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-01-10T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TransferRepository repository;

    @Autowired
    private ApplicationEvents events;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void schedulesTransferWithCalculatedFee() throws Exception {
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content(body("1234567890", "0987654321", "1000.00", "2026-01-25")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.fee").value(82.00))
                .andExpect(jsonPath("$.schedulingDate").value("2026-01-10"))
                .andExpect(jsonPath("$.transferDate").value("2026-01-25"));

        assertThat(events.stream(TransferScheduledEvent.class))
                .singleElement()
                .satisfies(event -> assertThat(event.getFee()).isEqualByComparingTo("82.00"));
    }

    @Test
    void refusesTransferWithoutApplicableFee() throws Exception {
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content(body("1234567890", "0987654321", "1000.00", "2026-03-15")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("Não há taxa aplicável")));

        mvc.perform(get("/api/transfers")).andExpect(jsonPath("$", hasSize(0)));
        assertThat(events.stream(TransferScheduledEvent.class)).isEmpty();
    }

    @Test
    void refusesInvalidAccounts() throws Exception {
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content(body("12345", "0987654321", "10.00", "2026-01-10")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sourceAccount").value("deve ter exatamente 10 dígitos"));
    }

    @Test
    void refusesSameSourceAndDestination() throws Exception {
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content(body("1234567890", "1234567890", "10.00", "2026-01-10")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void listsAllScheduledTransfers() throws Exception {
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                .content(body("1234567890", "0987654321", "100.00", "2026-01-10")));
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                .content(body("1111111111", "2222222222", "200.00", "2026-01-15")));

        mvc.perform(get("/api/transfers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].sourceAccount").value("1111111111"))
                .andExpect(jsonPath("$[1].fee").value(5.50));
    }

    @Test
    void previewsFee() throws Exception {
        mvc.perform(get("/api/transfers/fee").param("amount", "1000").param("transferDate", "2026-02-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fee").value(47.00));
    }

    @Test
    void previewValidatesAmountLikeScheduling() throws Exception {
        mvc.perform(get("/api/transfers/fee").param("amount", "100.999").param("transferDate", "2026-01-15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount", containsString("2 casas decimais")));
        mvc.perform(get("/api/transfers/fee").param("amount", "0").param("transferDate", "2026-01-15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").value("deve ser maior que zero"));
    }

    @Test
    void pointsToTheMalformedField() throws Exception {
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content(body("1234567890", "0987654321", "10.00", "25/01/2026")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.transferDate").value("formato inválido"));
        mvc.perform(get("/api/transfers/fee").param("amount", "abc").param("transferDate", "2026-01-15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").value("formato inválido"));
        mvc.perform(get("/api/transfers/fee").param("amount", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.transferDate").value("é obrigatório"));
        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void usesTheSameErrorFormatForHttpErrors() throws Exception {
        mvc.perform(put("/api/transfers"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(post("/api/transfers").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    private static String body(String source, String destination, String amount, String date) {
        return String.format(
                "{\"sourceAccount\":\"%s\",\"destinationAccount\":\"%s\",\"amount\":%s,\"transferDate\":\"%s\"}",
                source, destination, amount, date);
    }
}
