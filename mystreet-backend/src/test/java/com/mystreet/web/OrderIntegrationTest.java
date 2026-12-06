package com.mystreet.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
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
class OrderIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    // ---------- helpers ----------

    private JsonNode findProduct(String name) throws Exception {
        String body = mvc.perform(get("/api/products")).andReturn().getResponse().getContentAsString();
        for (JsonNode node : mapper.readTree(body)) {
            if (node.get("name").asText().equals(name)) {
                return node;
            }
        }
        throw new AssertionError("Producto no encontrado en el seed: " + name);
    }

    private String registerUserToken() throws Exception {
        String body = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Test User",
                                "email", "user-" + UUID.randomUUID() + "@test.com",
                                "password", "password123"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("token").asText();
    }

    private String orderJson(String productId, String size, int quantity) throws Exception {
        return mapper.writeValueAsString(Map.of(
                "paymentMethod", "CASH_ON_DELIVERY",
                "items", List.of(Map.of("productId", productId, "size", size, "quantity", quantity))));
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    // ---------- pruebas ----------

    @Test
    void createOrder_withoutToken_returns401() throws Exception {
        String productId = findProduct("Chuck 70 High").get("id").asText();

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(productId, "7", 1)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createOrder_decrementsStockAndChargesServerPrice() throws Exception {
        JsonNode product = findProduct("Chuck 70 High");
        String productId = product.get("id").asText();
        int stockBefore = product.get("stockQty").asInt();
        BigDecimal price = new BigDecimal(product.get("price").asText());

        String body = mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(productId, "7", 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andReturn().getResponse().getContentAsString();

        BigDecimal total = new BigDecimal(mapper.readTree(body).get("total").asText());
        assertThat(total).isEqualByComparingTo(price.multiply(BigDecimal.valueOf(2)));
        assertThat(findProduct("Chuck 70 High").get("stockQty").asInt()).isEqualTo(stockBefore - 2);
    }

    @Test
    void orders_areVisibleOnlyToTheirOwner() throws Exception {
        String tokenA = registerUserToken();
        String tokenB = registerUserToken();
        String productId = findProduct("Samba OG").get("id").asText();

        String created = mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(productId, "8", 1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String orderId = mapper.readTree(created).get("id").asText();

        mvc.perform(get("/api/orders/mine").header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(orderId)));

        mvc.perform(get("/api/orders/mine").header("Authorization", bearer(tokenB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", not(hasItem(orderId))));

        mvc.perform(get("/api/orders/" + orderId).header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productName").value("Samba OG"));

        mvc.perform(get("/api/orders/" + orderId).header("Authorization", bearer(tokenB)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createOrder_withEmptyItems_returns400() throws Exception {
        mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"MOCK_UPI\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrder_withUnknownProduct_returns404() throws Exception {
        mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(UUID.randomUUID().toString(), "9", 1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createOrder_withSizeNotOffered_returns400() throws Exception {
        String productId = findProduct("Chuck 70 High").get("id").asText();

        mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(productId, "13", 1)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrder_withZeroQuantity_returns400() throws Exception {
        String productId = findProduct("Chuck 70 High").get("id").asText();

        mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(productId, "7", 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrder_withUnknownPaymentMethod_returns400() throws Exception {
        String productId = findProduct("Chuck 70 High").get("id").asText();
        String body = "{\"paymentMethod\":\"BITCOIN\",\"items\":[{\"productId\":\"" + productId
                + "\",\"size\":\"7\",\"quantity\":1}]}";

        mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createOrder_aboveAvailableStock_returns409() throws Exception {
        JsonNode product = findProduct("990v6");
        int stock = product.get("stockQty").asInt();

        mvc.perform(post("/api/orders")
                        .header("Authorization", bearer(registerUserToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(product.get("id").asText(), "9", stock + 1)))
                .andExpect(status().isConflict());
    }
}
