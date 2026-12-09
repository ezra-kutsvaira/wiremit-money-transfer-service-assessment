package com.ezra.wiremit.integration;

import com.ezra.wiremit.WiremitTransfersServiceApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;


import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest(classes = WiremitTransfersServiceApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=file:./db/schema.sql"
})
class TransferApiIntegrationTest {

    // Spring Boot uses this container as the application's PostgreSQL datasource.
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetDatabaseAndInsertControlledData() {

        jdbcTemplate.execute(
                "TRUNCATE TABLE transfers, recipients, customers RESTART IDENTITY CASCADE"
        );

        jdbcTemplate.update(
                "INSERT INTO customers (full_name, email) VALUES (?, ?)",
                "Test Customer", "customer@example.test"
        );
        jdbcTemplate.update(
                "INSERT INTO customers (full_name, email) VALUES (?, ?)",
                "Other Customer", "other@example.test"
        );


        jdbcTemplate.update(
                "INSERT INTO recipients (customer_id, full_name, email) VALUES (?, ?, ?)",
                1L, "Owned Recipient", "recipient@example.test"
        );
        jdbcTemplate.update(
                "INSERT INTO recipients (customer_id, full_name, email) VALUES (?, ?, ?)",
                2L, "Other Recipient", "other-recipient@example.test"
        );
    }

    @Test
    void healthChecksDatabaseAndReturnsOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.database").doesNotExist());
    }

    @Test
    void createTransferReturns201AndPersistsCalculatedMoneyAndPendingStatus()
            throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 1,
                                  "amount": 100.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.recipientId").value(1))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.fee").value(3.00))
                .andExpect(jsonPath("$.total").value(103.00))
                .andExpect(jsonPath("$.status").value("PENDING"));

        assertDatabaseHasTransfer("PENDING", new BigDecimal("100.00"), new BigDecimal("3.00"), new BigDecimal("103.00"));
    }

    @Test
    void createTransferRejectsAmountBelowMinimum() throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 1,
                                  "amount": 9.99
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        org.junit.jupiter.api.Assertions.assertEquals(
                0,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM transfers",
                        Integer.class
                )
        );
    }

    @Test
    void createTransferRejectsRecipientOwnedByAnotherCustomer() throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 2,
                                  "amount": 50.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        org.junit.jupiter.api.Assertions.assertEquals(
                0,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM transfers",
                        Integer.class
                )
        );
    }

    @Test
    void retrieveTransferReturnsPersistedTransfer() throws Exception {
        long transferId = createTransfer("75.50");

        mockMvc.perform(get("/transfers/{id}", transferId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(transferId))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.recipientId").value(1))
                .andExpect(jsonPath("$.amount").value(75.50))
                .andExpect(jsonPath("$.fee").value(2.27))
                .andExpect(jsonPath("$.total").value(77.77))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void cancellingPendingTransferSucceedsThenRepeatReturnsConflict()
            throws Exception {
        long transferId = createTransfer("25.00");

        mockMvc.perform(patch("/transfers/{id}/cancel", transferId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(patch("/transfers/{id}/cancel", transferId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());

        org.junit.jupiter.api.Assertions.assertEquals(
                "CANCELLED",
                jdbcTemplate.queryForObject(
                        "SELECT status FROM transfers WHERE id = ?",
                        String.class,
                        transferId
                )
        );
    }

    @Test
    void customerTransferListFiltersByStatusAndOrdersNewestFirst()
            throws Exception {
        long firstId = createTransfer("50.00");
        long secondId = createTransfer("60.00");

        // Set one row to PAID so the endpoint's status filter is exercised.
        jdbcTemplate.update(
                "UPDATE transfers SET status = 'PAID' WHERE id = ?",
                firstId
        );

        mockMvc.perform(get("/customers/1/transfers")
                        .param("status", "PAID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(firstId))
                .andExpect(jsonPath("$[0].status").value("PAID"));

        mockMvc.perform(get("/customers/1/transfers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                // Both rows have close creation times; the ID is the tie-breaker.
                .andExpect(jsonPath("$[0].id").value(secondId))
                .andExpect(jsonPath("$[1].id").value(firstId));
    }

    private long createTransfer(String amount) throws Exception {
        String response = mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": 1,
                                  "recipientId": 1,
                                  "amount": %s
                                }
                                """.formatted(amount)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        // Read the generated database ID from the response for follow-up requests.
        return ((Number) com.jayway.jsonpath.JsonPath
                .read(response, "$.id")).longValue();
    }

    private void assertDatabaseHasTransfer(String expectedStatus, BigDecimal expectedAmount, BigDecimal expectedFee, BigDecimal expectedTotal) {
        org.junit.jupiter.api.Assertions.assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM transfers
                        WHERE customer_id = 1
                          AND recipient_id = 1
                          AND amount = ?
                          AND fee = ?
                          AND total = ?
                          AND status = ?
                        """,
                        Integer.class,
                        expectedAmount,
                        expectedFee,
                        expectedTotal,
                        expectedStatus
                )
        );
    }
}