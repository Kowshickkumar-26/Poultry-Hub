package com.poultry.auth.client;

import com.poultry.auth.dto.internal.FarmSummaryDto;
import com.poultry.auth.dto.internal.FarmUpdateInternalRequest;
import com.poultry.auth.dto.internal.FarmerBatchSummaryDto;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class OperationsServiceClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public OperationsServiceClient(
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

    public FarmSummaryDto createDefaultFarm(String farmName) {
        return restClient.post()
                .uri("/api/internal/farms/default")
                .header("X-Internal-Key", internalApiKey)
                .body(Map.of("name", farmName))
                .retrieve()
                .body(FarmSummaryDto.class);
    }

    public void deleteFarmCompensation(Long farmId) {
        try {
            restClient.delete()
                    .uri("/api/internal/farms/{farmId}", farmId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Compensation delete for farm {} failed: {}", farmId, ex.getMessage());
        }
    }

    public FarmSummaryDto getFarmById(Long farmId) {
        try {
            return restClient.get()
                    .uri("/api/internal/farms/{farmId}", farmId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        if (res.getStatusCode().value() == 404) {
                            throw new EntityNotFoundException("Farm not found: " + farmId);
                        }
                    })
                    .body(FarmSummaryDto.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new EntityNotFoundException("Farm not found: " + farmId);
        }
    }

    public Map<Long, FarmSummaryDto> getAllFarmsMap() {
        try {
            List<FarmSummaryDto> farms = restClient.get()
                    .uri("/api/internal/farms")
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (farms == null) return Collections.emptyMap();
            return farms.stream().collect(Collectors.toMap(FarmSummaryDto::getId, Function.identity(), (a, b) -> a));
        } catch (Exception ex) {
            log.warn("Unable to fetch farms from operations-service: {}", ex.getMessage());
            return Collections.emptyMap();
        }
    }

    public FarmSummaryDto updateFarm(Long farmId, FarmUpdateInternalRequest request) {
        return restClient.put()
                .uri("/api/internal/farms/{farmId}", farmId)
                .header("X-Internal-Key", internalApiKey)
                .body(request)
                .retrieve()
                .body(FarmSummaryDto.class);
    }

    public FarmerBatchSummaryDto getFarmerBatchSummary(Long farmerId, boolean includeHistory) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/internal/batches/farmer/{farmerId}/summary")
                            .queryParam("includeHistory", includeHistory)
                            .build(farmerId))
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(FarmerBatchSummaryDto.class);
        } catch (Exception ex) {
            log.warn("Unable to fetch batch summary for farmer {} from operations-service: {}", farmerId, ex.getMessage());
            return null;
        }
    }

    public Map<Long, FarmerBatchSummaryDto> getAllFarmerBatchSummariesMap() {
        try {
            List<FarmerBatchSummaryDto> list = restClient.get()
                    .uri("/api/internal/batches/farmer-summaries")
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (list == null) return Collections.emptyMap();
            return list.stream().collect(Collectors.toMap(FarmerBatchSummaryDto::getFarmerId, Function.identity(), (a, b) -> a));
        } catch (Exception ex) {
            log.warn("Unable to fetch farmer batch summaries from operations-service: {}", ex.getMessage());
            return Collections.emptyMap();
        }
    }
}
