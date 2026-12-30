package com.poultry.ai.dto.internal;

import com.poultry.ai.entity.BatchStatus;
import com.poultry.ai.entity.ExpenseCategory;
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
public class AiBatchTelemetryDto {

    private BatchSummary batch;
    private BigDecimal feedStockKg;
    private List<DailyRecordItem> dailyRecords;
    private List<FeedLoadItem> feedLoads;
    private List<VaccineItem> vaccines;
    private List<RemarkItem> remarks;
    private List<SaleItem> sales;
    private List<ExpenseItem> expenses;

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

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyRecordItem {
        private Long id;
        private Long batchId;
        private LocalDate recordDate;
        private Integer ageDays;
        private Integer morningMortality;
        private Integer mortality;
        private Integer cumulativeMortality;
        private BigDecimal cumulativeMortalityPct;
        private Integer remainingBirds;
        private String feedType;
        private BigDecimal bagCapacityKg;
        private BigDecimal feedBagsConsumed;
        private BigDecimal feedConsumedKg;
        private BigDecimal minBodyWeightG;
        private BigDecimal avgWeightG;
        private BigDecimal standardFcr;
        private BigDecimal fcr;
        private BigDecimal feedBagsClosingStock;
        private String signature;
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FeedLoadItem {
        private Long id;
        private Long batchId;
        private LocalDate loadDate;
        private String feedType;
        private BigDecimal bags;
        private BigDecimal weightPerBagKg;
        private BigDecimal totalWeightKg;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class VaccineItem {
        private Long id;
        private Long batchId;
        private LocalDate givenDate;
        private String vaccineName;
        private Integer ageDays;
        private String remarks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RemarkItem {
        private Long id;
        private Long batchId;
        private LocalDate remarkDate;
        private String note;
        private Long createdByUserId;
        private String createdByName;
        private String createdByRole;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SaleItem {
        private Long id;
        private Long batchId;
        private LocalDate saleDate;
        private String traderName;
        private Integer birdsSold;
        private BigDecimal totalWeightKg;
        private BigDecimal ratePerKg;
        private BigDecimal revenue;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExpenseItem {
        private Long id;
        private Long batchId;
        private LocalDate expenseDate;
        private ExpenseCategory category;
        private BigDecimal amount;
        private String description;
    }
}
