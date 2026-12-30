package com.poultry.ai;

import com.poultry.ai.client.AuthServiceClient;
import com.poultry.ai.client.OperationsTelemetryClient;
import com.poultry.ai.dto.internal.AiBatchTelemetryDto;
import com.poultry.ai.dto.internal.AiBatchTelemetryDto.*;
import com.poultry.ai.dto.internal.FarmerSummaryDto;
import com.poultry.ai.entity.BatchStatus;
import com.poultry.ai.entity.Role;
import com.poultry.ai.repository.KnowledgeDocumentRepository;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AiServiceIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private KnowledgeDocumentRepository knowledgeDocumentRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @MockitoBean
    private AuthServiceClient authServiceClient;

    @MockitoBean
    private OperationsTelemetryClient telemetryClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        BatchSummary batch = BatchSummary.builder()
                .id(10L)
                .batchCode("BATCH-10")
                .farmId(1L)
                .farmName("Demo Farm")
                .farmerId(1L)
                .startDate(LocalDate.now().minusDays(10))
                .initialBirds(5000)
                .status(BatchStatus.ACTIVE)
                .build();

        AiBatchTelemetryDto telemetry = AiBatchTelemetryDto.builder()
                .batch(batch)
                .feedStockKg(BigDecimal.valueOf(1250))
                .dailyRecords(List.of(DailyRecordItem.builder()
                        .id(1L)
                        .batchId(10L)
                        .recordDate(LocalDate.now().minusDays(1))
                        .mortality(12)
                        .cumulativeMortality(35)
                        .remainingBirds(4965)
                        .feedConsumedKg(BigDecimal.valueOf(250))
                        .avgWeightG(BigDecimal.valueOf(480))
                        .fcr(BigDecimal.valueOf(1.42))
                        .build()))
                .feedLoads(List.of(FeedLoadItem.builder()
                        .id(1L)
                        .batchId(10L)
                        .loadDate(LocalDate.now().minusDays(3))
                        .feedType("Starter")
                        .bags(BigDecimal.valueOf(30))
                        .weightPerBagKg(BigDecimal.valueOf(50))
                        .totalWeightKg(BigDecimal.valueOf(1500))
                        .build()))
                .vaccines(Collections.emptyList())
                .remarks(Collections.emptyList())
                .sales(Collections.emptyList())
                .expenses(Collections.emptyList())
                .build();

        when(authServiceClient.findFarmerByUserId(anyLong())).thenReturn(Optional.of(
                FarmerSummaryDto.builder().id(1L).userId(1L).farmId(1L).name("Demo Farmer").role(Role.FARMER).build()
        ));
        when(telemetryClient.getBatchesByFarmer(1L)).thenReturn(List.of(batch));
        when(telemetryClient.getAllBatches()).thenReturn(List.of(batch));
        when(telemetryClient.getAllBatchesMap()).thenReturn(Map.of(10L, batch));
        when(telemetryClient.getBatchTelemetry(10L)).thenReturn(Optional.of(telemetry));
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
    void healthEndpointAndKnowledgeBaseIngestionWork() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("ai-service"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.database.status").value("UP"));

        assertThat(knowledgeDocumentRepository.count()).isGreaterThanOrEqualTo(7);
    }

    @Test
    void farmerCanQueryAiAssistantAndRetrieveConversationHistory() throws Exception {
        String farmerJwt = mintJwt(1L, "farmer@poultry.local", Role.FARMER, "Demo Farmer");

        mockMvc.perform(post("/api/ai/chat")
                        .header("Authorization", "Bearer " + farmerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"What is our current feed stock remaining?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("1,250")))
                .andExpect(jsonPath("$.conversationId").isNumber());

        mockMvc.perform(get("/api/ai/conversations")
                        .header("Authorization", "Bearer " + farmerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].messages").isArray());
    }

    @Test
    void unauthenticatedRequestsReturnUnauthorizedAndFarmerBlockedFromIngest() throws Exception {
        mockMvc.perform(get("/api/ai/conversations"))
                .andExpect(status().isUnauthorized());

        String farmerJwt = mintJwt(1L, "farmer@poultry.local", Role.FARMER, "Demo Farmer");
        mockMvc.perform(post("/api/ai/knowledge/ingest")
                        .header("Authorization", "Bearer " + farmerJwt))
                .andExpect(status().isForbidden());
    }
}
