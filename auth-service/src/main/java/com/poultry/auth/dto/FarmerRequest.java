package com.poultry.auth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FarmerRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotNull(message = "farmId is required")
    private Long farmId;
}
