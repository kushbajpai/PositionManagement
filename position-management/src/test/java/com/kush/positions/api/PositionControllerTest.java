package com.kush.positions.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.kush.positions.domain.InvalidInstructionException;
import com.kush.positions.domain.Outcome;
import com.kush.positions.persistence.Position;
import com.kush.positions.service.PositionService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP contract: status codes, validation and problem-detail errors. */
@WebMvcTest(PositionController.class)
class PositionControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean PositionService service;

    private static final String VALID = """
            {"tradeId":1,"version":1,"securityCode":"REL","quantity":50,"action":"INSERT","side":"BUY"}""";

    @Test
    void appliedTransactionReturns201() throws Exception {
        given(service.process(any())).willReturn(Outcome.APPLIED);
        mvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.outcome").value("APPLIED"));
    }

    @Test
    void duplicateReturns200() throws Exception {
        given(service.process(any())).willReturn(Outcome.DUPLICATE);
        mvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("DUPLICATE"));
    }

    @Test
    void malformedRequestReturnsProblemDetailWithFieldErrors() throws Exception {
        String body = """
                {"tradeId":-1,"version":1,"securityCode":"","quantity":0,"action":"INSERT"}""";
        mvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.tradeId").exists())
                .andExpect(jsonPath("$.errors.securityCode").exists())
                .andExpect(jsonPath("$.errors.quantity").exists())
                .andExpect(jsonPath("$.errors.side").exists());
    }

    @Test
    void businessRuleViolationReturns422() throws Exception {
        given(service.process(any())).willThrow(new InvalidInstructionException("INSERT must be version 1"));
        mvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("INSERT must be version 1"));
    }

    @Test
    void unknownEnumValueIsABadRequest() throws Exception {
        String body = VALID.replace("\"BUY\"", "\"HOLD\"");
        mvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void positionsAreListedBySecurity() throws Exception {
        Position rel = new Position("REL");
        rel.add(60);
        given(service.positions()).willReturn(List.of(rel));
        mvc.perform(get("/api/positions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].securityCode").value("REL"))
                .andExpect(jsonPath("$[0].quantity").value(60));
    }
}
