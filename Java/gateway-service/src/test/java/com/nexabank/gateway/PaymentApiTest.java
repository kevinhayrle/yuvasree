package com.nexabank.gateway;

import com.nexabank.gateway.client.VaultUnavailableException;
import com.nexabank.gateway.client.VaultClient;
import com.nexabank.gateway.dto.PaymentResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests Gateway's validation and routing. Vault is replaced by a mock. */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentApiTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    VaultClient vault;

    private ResultActions send(String json) throws Exception {
        return mvc.perform(post("/transaction").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void missingPinIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"amount\":10,\"type\":\"topup\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("DECLINED"));
        verifyNoInteractions(vault);
    }

    @Test
    void missingCardNumberIsRejected() throws Exception {
        send("{\"pin\":\"1234\",\"amount\":10,\"type\":\"topup\"}").andExpect(status().isBadRequest());
        verifyNoInteractions(vault);
    }

    @Test
    void missingAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"type\":\"topup\"}").andExpect(status().isBadRequest());
        verifyNoInteractions(vault);
    }

    @Test
    void missingTypeIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":10}").andExpect(status().isBadRequest());
        verifyNoInteractions(vault);
    }

    @Test
    void zeroAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":0,\"type\":\"withdraw\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Amount must be greater than 0"));
        verifyNoInteractions(vault);
    }

    @Test
    void negativeAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":-5,\"type\":\"withdraw\"}")
                .andExpect(status().isBadRequest());
        verifyNoInteractions(vault);
    }

    @Test
    void unknownTypeIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":10,\"type\":\"refund\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Type must be either 'withdraw' or 'topup'"));
        verifyNoInteractions(vault);
    }

    @Test
    void nonNumericAmountIsRejected() throws Exception {
        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":\"abc\",\"type\":\"topup\"}")
                .andExpect(status().isBadRequest());
        verifyNoInteractions(vault);
    }

    @Test
    void cardNotStartingWithFourIsDeclinedWithoutCallingVault() throws Exception {
        send("{\"card_number\":\"5111111111111111\",\"pin\":\"1234\",\"amount\":10,\"type\":\"withdraw\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Card range not supported"));
        verifyNoInteractions(vault);
    }

    @Test
    void visaCardIsRoutedToVaultAndSuccessIsRelayed() throws Exception {
        when(vault.process(any())).thenReturn(PaymentResult.success("Top-up successful", 1L, new BigDecimal("150.00")));

        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":50,\"type\":\"topup\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Top-up successful"));

        verify(vault, times(1)).process(any());
    }

    @Test
    void declineFromVaultIsRelayed() throws Exception {
        when(vault.process(any())).thenReturn(PaymentResult.declined("Invalid PIN"));

        send("{\"card_number\":\"4111111111111111\",\"pin\":\"0000\",\"amount\":50,\"type\":\"withdraw\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.message").value("Invalid PIN"));
    }

    @Test
    void vaultDownGivesServiceUnavailable() throws Exception {
        when(vault.process(any())).thenThrow(new VaultUnavailableException("down", null));

        send("{\"card_number\":\"4111111111111111\",\"pin\":\"1234\",\"amount\":50,\"type\":\"topup\"}")
                .andExpect(status().isServiceUnavailable());
    }
}
