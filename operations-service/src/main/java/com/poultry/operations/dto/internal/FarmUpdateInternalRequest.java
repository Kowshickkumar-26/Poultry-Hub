package com.poultry.operations.dto.internal;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmUpdateInternalRequest {
    private String name;
    private String location;
    private String description;
}
