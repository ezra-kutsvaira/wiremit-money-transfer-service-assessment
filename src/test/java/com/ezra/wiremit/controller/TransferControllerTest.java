package com.ezra.wiremit.controller;

import com.ezra.wiremit.dto.CreateTransferRequest;
import com.ezra.wiremit.dto.TransferResponse;
import com.ezra.wiremit.enums.TransferStatus;
import com.ezra.wiremit.exception.ApiExceptionHandler;
import com.ezra.wiremit.exception.TransferNotFoundException;
import com.ezra.wiremit.service.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransferController.class)
@Import(ApiExceptionHandler.class)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    @Test
    void createTransferReturns201AndTransferResponse() throws Exception {
        when(transferService.create(any(CreateTransferRequest.class)))
                .thenReturn(new TransferResponse(
                        42L,
                        1L,
                        2L,
                        new BigDecimal("100.00"),
                        new BigDecimal("3.00"),
                        new BigDecimal("103.00"),
                        TransferStatus.PENDING,
                        Instant.parse("2026-12-09T10:00:00Z")
                ));

        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 2,
                                  "amount": 100.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.recipientId").value(2))
                .andExpect(jsonPath("$.fee").value(3.00))
                .andExpect(jsonPath("$.total").value(103.00))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(transferService).create(any(CreateTransferRequest.class));
    }

    @Test
    void createTransferRejectsAmountBelowMinimum() throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 2,
                                  "amount": 9.99
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        // DTO validation should reject the request before it reaches the service.
        verifyNoInteractions(transferService);
    }

    @Test
    void getTransferReturns404WhenTransferDoesNotExist() throws Exception {
        when(transferService.get(999L))
                .thenThrow(new TransferNotFoundException(999L));

        mockMvc.perform(get("/transfers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transfer 999 was not found"));
    }
}