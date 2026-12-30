package com.poultry.ai.client;

import com.poultry.ai.dto.internal.AiBatchTelemetryDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class OperationsTelemetryClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public OperationsTelemetryClient(
            @Value("${operations.service.url}") String operationsServiceUrl,
            @Value("${internal.api-key}") String internalApiKey
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(25));

        this.restClient = RestClient.builder()
                .baseUrl(operationsServiceUrl)
                .requestFactory(requestFactory)
                .build();
        this.internalApiKey = internalApiKey;
    }

    public Optional<AiBatchTelemetryDto> getBatchTelemetry(Long batchId) {
        if (batchId == null) return Optional.empty();
        try {
            AiBatchTelemetryDto dto = restClient.get()
                    .uri("/api/internal/ai/batches/{batchId}/telemetry", batchId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(AiBatchTelemetryDto.class);
            return Optional.ofNullable(dto);
        } catch (Exception ex) {
            log.warn("Unable to fetch telemetry for batch {} from operations-service: {}", batchId, ex.getMessage());
            return Optional.empty();
        }
    }

    public List<AiBatchTelemetryDto.BatchSummary> getBatchesByFarmer(Long farmerId) {
        if (farmerId == null) return Collections.emptyList();
        try {
            List<AiBatchTelemetryDto.BatchSummary> list = restClient.get()
                    .uri("/api/internal/ai/batches/by-farmer/{farmerId}", farmerId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return list != null ? list : Collections.emptyList();
        } catch (Exception ex) {
            log.warn("Unable to fetch farmer {} batches from operations-service: {}", farmerId, ex.getMessage());
            return Collections.emptyList();
        }
    }

    public List<AiBatchTelemetryDto.BatchSummary> getAllBatches() {
        try {
            List<AiBatchTelemetryDto.BatchSummary> list = restClient.get()
                    .uri("/api/internal/ai/batches/all")
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return list != null ? list : Collections.emptyList();
        } catch (Exception ex) {
            log.warn("Unable to fetch all batches from operations-service: {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    public Map<Long, AiBatchTelemetryDto.BatchSummary> getAllBatchesMap() {
        return getAllBatches().stream()
                .collect(Collectors.toMap(AiBatchTelemetryDto.BatchSummary::getId, Function.identity(), (a, b) -> a));
    }
}
