package com.poultry.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poultry.auth.client.OperationsServiceClient;
import com.poultry.auth.dto.LoginRequest;
import com.poultry.auth.dto.RegisterRequest;
import com.poultry.auth.dto.internal.FarmSummaryDto;
import com.poultry.auth.dto.internal.FarmerBatchSummaryDto;
import com.poultry.auth.entity.Role;
import com.poultry.auth.repository.FarmerRepository;
import com.poultry.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class AuthServiceIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FarmerRepository farmerRepository;

    @Value("${internal.api-key}")
    private String internalApiKey;

    @MockitoBean
    private OperationsServiceClient operationsServiceClient;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(operationsServiceClient.getAllFarmsMap()).thenReturn(Collections.emptyMap());
        when(operationsServiceClient.getAllFarmerBatchSummariesMap()).thenReturn(Collections.emptyMap());
        when(operationsServiceClient.getFarmerBatchSummary(anyLong(), anyBoolean()))
                .thenReturn(FarmerBatchSummaryDto.builder().build());
    }

    @Test
    void healthEndpointReturnsUpAndAuthServiceName() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("auth-service"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.database.status").value("UP"));
    }

    @Test
    void ceoCanLoginAndAccessProtectedFarmerList() throws Exception {
        LoginRequest login = new LoginRequest("ceo@poultry.local", "password123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CEO"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode node = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String jwt = node.get("token").asText();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ceo@poultry.local"))
                .andExpect(jsonPath("$.role").value("CEO"));

        mockMvc.perform(get("/api/farmers")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());
    }

    @Test
    void farmerRegistrationCreatesUserAndFarmerWithRemoteFarmId() throws Exception {
        when(operationsServiceClient.createDefaultFarm(anyString()))
                .thenReturn(FarmSummaryDto.builder()
                        .id(999L)
                        .name("Test Micro Farmer's Farm")
                        .createdAt(LocalDateTime.now())
                        .build());

        RegisterRequest req = RegisterRequest.builder()
                .name("Test Micro Farmer")
                .email("micro.farmer.test@poultry.local")
                .password("secret123")
                .phone("9876543210")
                .role(Role.FARMER)
                .build();

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("micro.farmer.test@poultry.local"))
                .andExpect(jsonPath("$.role").value("FARMER"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        String farmerJwt = node.get("token").asText();
        Long userId = node.get("userId").asLong();

        assertThat(userRepository.findByEmail("micro.farmer.test@poultry.local")).isPresent();
        assertThat(farmerRepository.findByUserId(userId))
                .isPresent()
                .get()
                .extracting(f -> f.getFarmId())
                .isEqualTo(999L);

        // Farmer cannot access CEO-only /api/farmers endpoint
        mockMvc.perform(get("/api/farmers")
                        .header("Authorization", "Bearer " + farmerJwt))
                .andExpect(status().isForbidden());
    }

    @Test
    void ceoSelfRegistrationIsRejectedWithForbidden() throws Exception {
        RegisterRequest req = RegisterRequest.builder()
                .name("Rogue CEO")
                .email("rogue.ceo@poultry.local")
                .password("secret123")
                .role(Role.CEO)
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidCredentialsReturnUnauthorized() throws Exception {
        LoginRequest login = new LoginRequest("ceo@poultry.local", "wrongpassword");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void internalEndpointRequiresInternalKey() throws Exception {
        mockMvc.perform(get("/api/internal/farmers"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/internal/farmers")
                        .header("X-Internal-Key", internalApiKey))
                .andExpect(status().isOk());
    }
}
