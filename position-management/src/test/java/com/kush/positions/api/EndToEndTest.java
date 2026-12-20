package com.kush.positions.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Full stack: HTTP → service → Flyway-managed H2 schema → HTTP. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class EndToEndTest {

    @Autowired MockMvc mvc;

    private void submit(String json) throws Exception {
        mvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    @Test
    void transactionsFlowThroughToPositionsAndTheAuditLog() throws Exception {
        submit("""
                {"tradeId":101,"version":1,"securityCode":"sbin","quantity":25,"action":"INSERT","side":"BUY"}""");
        submit("""
                {"tradeId":101,"version":2,"securityCode":"SBIN","quantity":10,"action":"UPDATE","side":"SELL"}""");

        mvc.perform(get("/api/positions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.securityCode == 'SBIN')].quantity").value(-10));

        mvc.perform(get("/api/transactions"))
                .andExpect(jsonPath("$[?(@.tradeId == 101)].outcome").value(org.hamcrest.Matchers.contains("APPLIED", "APPLIED")));
    }

    @Test
    void healthAndApiDocsAreExposed() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
