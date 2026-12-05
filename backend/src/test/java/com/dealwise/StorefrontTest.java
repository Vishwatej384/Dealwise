package com.dealwise;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:dealwise-tests;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class StorefrontTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;

    @Test
    void servesStorefrontAndCatalog() throws Exception {
        http.perform(get("/index.html")).andExpect(status().isOk());
        http.perform(get("/api/deals")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        http.perform(get("/api/deals/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Wireless Headphones"));
        http.perform(get("/api/deals/5000")).andExpect(status().isNotFound());
    }

    @Test
    void registersAuthenticatesAndUpdatesProfile() throws Exception {
        String signup = """
                {"username":"Portfolio Tester","email":"TESTER@example.com","password":"sample-password-1"}
                """;
        http.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(signup))
                .andExpect(status().isCreated());
        http.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(signup))
                .andExpect(status().isConflict());
        http.perform(get("/api/profile").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());

        String response = http.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"tester@example.com","password":"sample-password-1"}
                                """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String authorization = "Bearer " + json.readTree(response).get("token").asText();
        http.perform(put("/api/profile").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"Updated Tester","email":"new@example.com"}
                                """))
                .andExpect(status().isOk());
        http.perform(get("/api/profile").header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("Updated Tester"))
                .andExpect(jsonPath("$.email").value("new@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void persistsServerPricedOrdersForTheirOwner() throws Exception {
        String owner = registerAndSignIn("order-owner@example.com");
        String other = registerAndSignIn("order-other@example.com");
        http.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"dealId\":1,\"quantity\":2}]"))
                .andExpect(status().isUnauthorized());
        http.perform(post("/api/orders").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"dealId\":1,\"quantity\":2,\"price\":1}]"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.totalPaise").value(499800));
        http.perform(get("/api/orders").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].items[0].quantity").value(2));
        http.perform(get("/api/orders").header("Authorization", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void retriesSameCheckoutWithoutCreatingAnotherOrder() throws Exception {
        String owner = registerAndSignIn("order-retry@example.com");
        String key = java.util.UUID.randomUUID().toString();
        String items = """
                [{"dealId":1,"quantity":1}]
                """;
        for (int attempt = 0; attempt < 2; attempt++) {
            http.perform(post("/api/orders").header("Authorization", owner)
                            .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(items))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(key));
        }
        http.perform(post("/api/orders").header("Authorization", owner)
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"dealId":1,"quantity":2}]
                                """))
                .andExpect(status().isConflict());
        http.perform(get("/api/orders").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    private String registerAndSignIn(String email) throws Exception {
        String credentials = json.writeValueAsString(java.util.Map.of(
                "email", email, "password", "order-test-password", "username", "Order tester"));
        http.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isCreated());
        String response = http.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).get("token").asText();
    }
}
