package com.mystreet.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductDeletionIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    private String token(String path, Map<String, String> body) throws Exception {
        String response = mvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(response).get("token").asText();
    }

    @Test
    void deletingAProductThatHasOrders_returns409AndKeepsTheProduct() throws Exception {
        String adminToken = token("/api/auth/login",
                Map.of("email", "admin@mystreet.com", "password", "Admin123!"));
        String userToken = token("/api/auth/register", Map.of(
                "fullName", "Buyer",
                "email", "buyer-" + UUID.randomUUID() + "@test.com",
                "password", "password123"));

        String created = mvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sold Item\",\"brand\":\"Nike\",\"price\":80.00,"
                                + "\"sizes\":[\"9\"],\"stockQty\":3}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String productId = mapper.readTree(created).get("id").asText();

        mvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "paymentMethod", "MOCK_UPI",
                                "items", List.of(Map.of("productId", productId, "size", "9", "quantity", 1))))))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/products/" + productId).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Product is part of existing orders and cannot be deleted"));

        mvc.perform(get("/api/products/" + productId)).andExpect(status().isOk());
    }
}
