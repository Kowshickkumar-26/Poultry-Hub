package com.poultry.operations;

import com.poultry.operations.client.AuthServiceClient;
import com.poultry.operations.dto.internal.FarmerSummaryDto;
import com.poultry.operations.entity.Role;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class OperationsServiceIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${internal.api-key}")
    private String internalApiKey;

    @MockitoBean
    private AuthServiceClient authServiceClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(authServiceClient.getAllFarmersByIdMap()).thenReturn(Collections.emptyMap());
        when(authServiceClient.getFarmerByUserId(1L)).thenReturn(
                FarmerSummaryDto.builder()
                        .id(1L)
                        .userId(1L)
                        .farmId(1L)
                        .name("Demo Farmer")
                        .email("farmer@poultry.local")
                        .role(Role.FARMER)
                        .joinedDate(LocalDate.now())
                        .build()
        );
    }

    private String mintJwt(Long userId, String email, Role role, String name) {
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role.name())
                .claim("name", name)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    void healthEndpointReturnsUpAndOperationsServiceName() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("operations-service"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.database.status").value("UP"));
    }

    @Test
    void ceoCanAccessFarmsBatchesAndMultiFarmReport() throws Exception {
        String ceoJwt = mintJwt(1L, "ceo@poultry.local", Role.CEO, "Poultry CEO");

        mockMvc.perform(get("/api/farms")
                        .header("Authorization", "Bearer " + ceoJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/batches/all-active")
                        .header("Authorization", "Bearer " + ceoJwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ceo/reports/overview")
                        .header("Authorization", "Bearer " + ceoJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.networkKpis").exists());
    }

    @Test
    void farmerBlockedFromCeoRoutes() throws Exception {
        String farmerJwt = mintJwt(1L, "farmer@poultry.local", Role.FARMER, "Demo Farmer");

        mockMvc.perform(get("/api/ceo/reports/overview")
                        .header("Authorization", "Bearer " + farmerJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/farms")
                        .header("Authorization", "Bearer " + farmerJwt))
                .andExpect(status().isForbidden());
    }

    @Test
    void internalAiTelemetryAndDefaultFarmCreationWorkWithInternalKey() throws Exception {
        mockMvc.perform(get("/api/internal/ai/batches/all"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/internal/ai/batches/all")
                        .header("X-Internal-Key", internalApiKey))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/internal/farms/default")
                        .header("X-Internal-Key", internalApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Internal Farm\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Internal Farm"));
    }
}
