package com.poultry.auth.dto.internal;

import com.poultry.auth.entity.Role;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmerSummaryDto {
    private Long id;
    private Long userId;
    private Long farmId;
    private String name;
    private String email;
    private String phone;
    private Role role;
    private LocalDate joinedDate;
}
