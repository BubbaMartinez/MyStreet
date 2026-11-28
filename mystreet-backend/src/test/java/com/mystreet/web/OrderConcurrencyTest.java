package com.mystreet.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 10 pedidos simultáneos de 1 unidad sobre un producto con 5 en stock:
 * deben aceptarse exactamente 5 (201), rechazarse 5 (409) y el stock final debe ser 0.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderConcurrencyTest {

    private static final int THREADS = 10;
    private static final int STOCK = 5;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    private String tokenOf(String path, Map<String, String> credentials) throws Exception {
        String body = mvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(credentials)))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("token").asText();
    }

    @Test
    void concurrentOrders_neverSellMoreThanAvailableStock() throws Exception {
        String adminToken = tokenOf("/api/auth/login",
                Map.of("email", "admin@mystreet.com", "password", "Admin123!"));
        String userToken = tokenOf("/api/auth/register", Map.of(
                "fullName", "Concurrent User",
                "email", "concurrent-" + UUID.randomUUID() + "@test.com",
                "password", "password123"));

        String productBody = mvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Limited Drop\",\"brand\":\"Nike\",\"price\":150.00,"
                                + "\"sizes\":[\"9\"],\"stockQty\":" + STOCK + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String productId = mapper.readTree(productBody).get("id").asText();

        String orderBody = mapper.writeValueAsString(Map.of(
                "paymentMethod", "MOCK_UPI",
                "items", List.of(Map.of("productId", productId, "size", "9", "quantity", 1))));

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            results.add(pool.submit(() -> {
                startGate.await();
                return mvc.perform(post("/api/orders")
                                .header("Authorization", "Bearer " + userToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(orderBody))
                        .andReturn().getResponse().getStatus();
            }));
        }
        startGate.countDown();

        int created = 0;
        int conflicts = 0;
        for (Future<Integer> result : results) {
            int httpStatus = result.get(30, TimeUnit.SECONDS);
            if (httpStatus == 201) {
                created++;
            } else if (httpStatus == 409) {
                conflicts++;
            }
        }
        pool.shutdown();

        assertThat(created).as("pedidos aceptados").isEqualTo(STOCK);
        assertThat(conflicts).as("pedidos rechazados por stock").isEqualTo(THREADS - STOCK);

        String finalProduct = mvc.perform(get("/api/products/" + productId))
                .andReturn().getResponse().getContentAsString();
        assertThat(mapper.readTree(finalProduct).get("stockQty").asInt()).isZero();
    }
}
