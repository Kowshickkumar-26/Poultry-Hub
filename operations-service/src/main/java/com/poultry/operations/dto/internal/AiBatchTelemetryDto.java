package com.poultry.operations.dto.internal;

import com.poultry.operations.dto.*;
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
public class AiBatchTelemetryDto {

    private BatchSummary batch;
    private BigDecimal feedStockKg;
    private List<DailyRecordResponse> dailyRecords;
    private List<FeedLoadResponse> feedLoads;
    private List<VaccineResponse> vaccines;
    private List<RemarkResponse> remarks;
    private List<SaleResponse> sales;
    private List<ExpenseResponse> expenses;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BatchSummary {
        private Long id;
        private String batchCode;
        private Long farmId;
        private String farmName;
        private Long farmerId;
        private LocalDate startDate;
        private LocalDate endDate;
        private Integer initialBirds;
        private BatchStatus status;
    }
}
