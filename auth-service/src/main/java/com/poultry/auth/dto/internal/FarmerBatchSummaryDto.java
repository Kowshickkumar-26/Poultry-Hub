package com.poultry.auth.dto.internal;

import com.poultry.auth.dto.FarmerResponse;
import com.poultry.auth.entity.BatchStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmerBatchSummaryDto {
    private Long farmerId;
    private Long activeBatchId;
    private String activeBatchCode;
    private BatchStatus activeBatchStatus;
    private LocalDate activeBatchStartDate;
    private Integer initialBirds;
    private Integer remainingBirds;
    private Integer totalMortality;
    private BigDecimal feedStockKg;
    private Integer totalBatchesCount;
    private Integer completedBatchesCount;
    private List<FarmerResponse.BatchHistoryItem> batchHistory;
}
