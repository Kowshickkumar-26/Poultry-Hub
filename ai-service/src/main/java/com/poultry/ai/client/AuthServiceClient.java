package com.poultry.ai.client;

import com.poultry.ai.dto.internal.FarmerSummaryDto;
import com.poultry.ai.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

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

    public Optional<UserProfileDto> findUserById(Long userId) {
        try {
            UserProfileDto dto = restClient.get()
                    .uri("/api/internal/users/{id}", userId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(UserProfileDto.class);
            return Optional.ofNullable(dto);
        } catch (Exception ex) {
            log.warn("Unable to fetch user {} from auth-service: {}", userId, ex.getMessage());
            return Optional.empty();
        }
    }

    public Optional<FarmerSummaryDto> findFarmerByUserId(Long userId) {
        try {
            FarmerSummaryDto dto = restClient.get()
                    .uri("/api/internal/farmers/by-user/{userId}", userId)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(FarmerSummaryDto.class);
            return Optional.ofNullable(dto);
        } catch (Exception ex) {
            log.debug("No farmer profile resolved for user {}: {}", userId, ex.getMessage());
            return Optional.empty();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UserProfileDto {
        private Long id;
        private String name;
        private String email;
        private String phone;
        private Role role;
    }
}
