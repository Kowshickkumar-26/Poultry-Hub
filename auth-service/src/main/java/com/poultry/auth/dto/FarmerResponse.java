package com.poultry.auth.dto;

import com.poultry.auth.entity.BatchStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FarmerResponse {
    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private String userPhone;
    private LocalDate joinedDate;

    private Long farmId;
    private String farmName;
    private String farmLocation;
    private String farmDescription;
    private LocalDateTime farmCreatedAt;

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
    private List<BatchHistoryItem> batchHistory;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BatchHistoryItem {
        private Long id;
        private String batchCode;
        private LocalDate startDate;
        private LocalDate endDate;
        private Integer initialBirds;
        private Integer finalRemainingBirds;
        private Integer totalMortality;
        private BatchStatus status;
    }
}
