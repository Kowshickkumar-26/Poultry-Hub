package com.poultry.operations.dto.internal;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmSummaryDto {
    private Long id;
    private String name;
    private String location;
    private String description;
    private LocalDateTime createdAt;
}
