package com.poultry.operations.dto.internal;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LinkFarmerRequest {
    private Long userId;
    private Long farmId;
}
