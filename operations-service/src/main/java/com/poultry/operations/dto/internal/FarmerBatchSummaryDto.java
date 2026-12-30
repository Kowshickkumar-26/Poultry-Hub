package com.poultry.operations.dto.internal;

import com.poultry.operations.dto.FarmerResponse;
import com.poultry.operations.entity.BatchStatus;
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
