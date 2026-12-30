package com.poultry.operations.client;

import com.poultry.operations.dto.internal.FarmerSummaryDto;
import com.poultry.operations.dto.internal.LinkFarmerRequest;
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
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class AuthServiceClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public AuthServiceClient(
            @Value("${auth.service.url}") String authServiceUrl,
            @Value("${internal.api-key}") String internalApiKey
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(20));

        this.restClient = RestClient.builder()
                .baseUrl(authServiceUrl)
                .requestFactory(requestFactory)
                .build();
        this.internalApiKey = internalApiKey;
    }

    public FarmerSummaryDto getFarmerByUserId(Long userId) {
        try {
            return restClient.get()
                    .uri("/api/internal/farmers/by-user/{userId}", userId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        if (res.getStatusCode().value() == 404) {
                            throw new EntityNotFoundException("No farmer profile linked to this account");
                        }
                    })
                    .body(FarmerSummaryDto.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new EntityNotFoundException("No farmer profile linked to this account");
        }
    }

    public Optional<FarmerSummaryDto> findFarmerByUserIdOptional(Long userId) {
        try {
            return Optional.ofNullable(getFarmerByUserId(userId));
        } catch (EntityNotFoundException ex) {
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("Unable to resolve farmer for user {}: {}", userId, ex.getMessage());
            return Optional.empty();
        }
    }

    public Optional<FarmerSummaryDto> findFarmerByIdOptional(Long farmerId) {
        try {
            FarmerSummaryDto dto = restClient.get()
                    .uri("/api/internal/farmers/{farmerId}", farmerId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(FarmerSummaryDto.class);
            return Optional.ofNullable(dto);
        } catch (Exception ex) {
            log.warn("Unable to resolve farmer {}: {}", farmerId, ex.getMessage());
            return Optional.empty();
        }
    }

    public List<FarmerSummaryDto> getFarmersByFarm(Long farmId) {
        try {
            List<FarmerSummaryDto> list = restClient.get()
                    .uri("/api/internal/farmers/by-farm/{farmId}", farmId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return list != null ? list : Collections.emptyList();
        } catch (Exception ex) {
            log.warn("Unable to resolve farmers for farm {}: {}", farmId, ex.getMessage());
            return Collections.emptyList();
        }
    }

    public Map<Long, FarmerSummaryDto> getAllFarmersByIdMap() {
        try {
            List<FarmerSummaryDto> list = restClient.get()
                    .uri("/api/internal/farmers")
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (list == null) return Collections.emptyMap();
            return list.stream().collect(Collectors.toMap(FarmerSummaryDto::getId, Function.identity(), (a, b) -> a));
        } catch (Exception ex) {
            log.warn("Unable to resolve all farmers from auth-service: {}", ex.getMessage());
            return Collections.emptyMap();
        }
    }

    public FarmerSummaryDto linkFarmerToFarm(Long userId, Long farmId) {
        return restClient.post()
                .uri("/api/internal/farmers/link")
                .header("X-Internal-Key", internalApiKey)
                .body(LinkFarmerRequest.builder().userId(userId).farmId(farmId).build())
                .retrieve()
                .body(FarmerSummaryDto.class);
    }
}
