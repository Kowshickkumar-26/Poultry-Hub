package com.poultry.operations.controller;

import com.poultry.operations.dto.*;
import com.poultry.operations.dto.internal.*;
import com.poultry.operations.entity.*;
import com.poultry.operations.repository.*;
import com.poultry.operations.service.FeedLoadService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalOperationsController {

    private final FarmRepository farmRepository;
    private final BatchRepository batchRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final FeedLoadRepository feedLoadRepository;
    private final FeedStockRepository feedStockRepository;
    private final VaccineRepository vaccineRepository;
    private final RemarkRepository remarkRepository;
    private final SaleRepository saleRepository;
    private final ExpenseRepository expenseRepository;

    @PostMapping("/farms/default")
    @Transactional
    public FarmSummaryDto createDefaultFarm(@RequestBody Map<String, String> payload) {
        String name = payload != null && payload.get("name") != null && !payload.get("name").isBlank()
                ? payload.get("name").trim()
                : "New Poultry Farm";
        Farm saved = farmRepository.save(Farm.builder().name(name).build());
        return toFarmSummary(saved);
    }

    @DeleteMapping("/farms/{farmId}")
    @Transactional
    public void deleteFarmCompensation(@PathVariable Long farmId) {
        farmRepository.findById(farmId).ifPresent(farmRepository::delete);
    }

    @GetMapping("/farms")
    @Transactional(readOnly = true)
    public List<FarmSummaryDto> getAllFarms() {
        return farmRepository.findAll().stream().map(this::toFarmSummary).toList();
    }

    @GetMapping("/farms/{farmId}")
    @Transactional(readOnly = true)
    public FarmSummaryDto getFarmById(@PathVariable Long farmId) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new EntityNotFoundException("Farm not found: " + farmId));
        return toFarmSummary(farm);
    }

    @PutMapping("/farms/{farmId}")
    @Transactional
    public FarmSummaryDto updateFarm(@PathVariable Long farmId, @RequestBody FarmUpdateInternalRequest request) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new EntityNotFoundException("Farm not found: " + farmId));
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            farm.setName(request.getName().trim());
        }
        if (request.getLocation() != null) {
            String trimmedLoc = request.getLocation().trim();
            farm.setLocation(trimmedLoc.isEmpty() ? null : trimmedLoc);
        }
        if (request.getDescription() != null) {
            String trimmedDesc = request.getDescription().trim();
            farm.setDescription(trimmedDesc.isEmpty() ? null : trimmedDesc);
        }
        return toFarmSummary(farmRepository.save(farm));
    }

    @GetMapping("/batches/farmer/{farmerId}/summary")
    @Transactional(readOnly = true)
    public FarmerBatchSummaryDto getFarmerBatchSummary(
            @PathVariable Long farmerId,
            @RequestParam(defaultValue = "false") boolean includeHistory
    ) {
        List<Batch> allBatches = batchRepository.findByFarmerIdOrderByStartDateDesc(farmerId);
        return buildFarmerSummary(farmerId, allBatches, includeHistory);
    }

    @GetMapping("/batches/farmer-summaries")
    @Transactional(readOnly = true)
    public List<FarmerBatchSummaryDto> getAllFarmerBatchSummaries() {
        List<Batch> allBatches = batchRepository.findAll();
        if (allBatches.isEmpty()) {
            return Collections.emptyList();
        }

        // Batch-load active batch telemetry in 3 queries instead of N+1 per farmer
        List<Long> activeBatchIds = allBatches.stream()
                .filter(b -> b.getStatus() == BatchStatus.ACTIVE)
                .map(Batch::getId)
                .toList();

        Map<Long, List<DailyRecord>> recordsByBatchId = activeBatchIds.isEmpty()
                ? Collections.emptyMap()
                : dailyRecordRepository.findByBatchIdInOrderByBatchIdAscRecordDateAsc(activeBatchIds).stream()
                        .collect(java.util.stream.Collectors.groupingBy(r -> r.getBatch().getId()));
        Map<Long, List<Sale>> salesByBatchId = activeBatchIds.isEmpty()
                ? Collections.emptyMap()
                : saleRepository.findByBatchIdInOrderByBatchIdAscSaleDateAsc(activeBatchIds).stream()
                        .collect(java.util.stream.Collectors.groupingBy(s -> s.getBatch().getId()));
        Map<Long, FeedStock> feedStockByBatchId = activeBatchIds.isEmpty()
                ? Collections.emptyMap()
                : feedStockRepository.findByBatchIdIn(activeBatchIds).stream()
                        .collect(java.util.stream.Collectors.toMap(fs -> fs.getBatch().getId(), fs -> fs, (a, b) -> a));

        Map<Long, List<Batch>> byFarmer = new HashMap<>();
        for (Batch b : allBatches) {
            byFarmer.computeIfAbsent(b.getFarmerId(), k -> new ArrayList<>()).add(b);
        }
        return byFarmer.entrySet().stream()
                .map(e -> {
                    e.getValue().sort((a, b) -> {
                        if (a.getStartDate() != null && b.getStartDate() != null) {
                            return b.getStartDate().compareTo(a.getStartDate());
                        }
                        return b.getId().compareTo(a.getId());
                    });
                    return buildFarmerSummaryFromMaps(e.getKey(), e.getValue(), recordsByBatchId, salesByBatchId, feedStockByBatchId);
                })
                .toList();
    }

    // AI Telemetry endpoints for ai-service
    @GetMapping("/ai/batches/{batchId}/telemetry")
    @Transactional(readOnly = true)
    public AiBatchTelemetryDto getBatchTelemetry(@PathVariable Long batchId) {
        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch not found: " + batchId));

        BigDecimal feedStockKg = feedStockRepository.findByBatchId(batchId)
                .map(FeedStock::getCurrentStockKg)
                .orElse(BigDecimal.ZERO);

        List<DailyRecordResponse> dailyRecords = dailyRecordRepository.findByBatchIdOrderByRecordDateAsc(batchId)
                .stream()
                .map(r -> toDailyRecordResponse(batch, r))
                .toList();

        List<FeedLoadResponse> feedLoads = feedLoadRepository.findByBatchIdOrderByLoadDateAsc(batchId)
                .stream()
                .map(l -> {
                    BigDecimal wpb = l.getWeightPerBagKg() != null ? l.getWeightPerBagKg() : FeedLoadService.DEFAULT_WEIGHT_PER_BAG_KG;
                    return FeedLoadResponse.builder()
                            .id(l.getId())
                            .batchId(batchId)
                            .loadDate(l.getLoadDate())
                            .feedType(l.getFeedType())
                            .bags(l.getBags())
                            .weightPerBagKg(wpb)
                            .totalWeightKg(l.getBags() != null ? l.getBags().multiply(wpb) : BigDecimal.ZERO)
                            .createdAt(l.getCreatedAt())
                            .build();
                })
                .toList();

        List<VaccineResponse> vaccines = vaccineRepository.findByBatchIdOrderByGivenDateAsc(batchId)
                .stream()
                .map(v -> VaccineResponse.builder()
                        .id(v.getId())
                        .batchId(batchId)
                        .givenDate(v.getGivenDate())
                        .vaccineName(v.getVaccineName())
                        .ageDays(v.getAgeDays())
                        .remarks(v.getRemarks())
                        .build())
                .toList();

        List<RemarkResponse> remarks = remarkRepository.findByBatchIdOrderByRemarkDateDesc(batchId)
                .stream()
                .map(r -> RemarkResponse.builder()
                        .id(r.getId())
                        .batchId(batchId)
                        .remarkDate(r.getRemarkDate())
                        .note(r.getNote())
                        .createdByUserId(r.getCreatedByUserId())
                        .createdByName(r.getCreatedByName() != null ? r.getCreatedByName() : "Farmer")
                        .createdByRole(r.getCreatedByRole() != null ? r.getCreatedByRole() : Role.FARMER.name())
                        .build())
                .toList();

        List<SaleResponse> sales = saleRepository.findByBatchIdOrderBySaleDateAsc(batchId)
                .stream()
                .map(s -> SaleResponse.builder()
                        .id(s.getId())
                        .batchId(batchId)
                        .saleDate(s.getSaleDate())
                        .traderName(s.getTraderName())
                        .birdsSold(s.getBirdsSold())
                        .totalWeightKg(s.getTotalWeightKg())
                        .avgWeightPerBirdKg(s.getAvgWeightPerBirdKg())
                        .ratePerKg(s.getRatePerKg())
                        .liftingSignature(s.getLiftingSignature())
                        .revenue(s.getRevenue())
                        .createdAt(s.getCreatedAt())
                        .build())
                .toList();

        List<ExpenseResponse> expenses = expenseRepository.findByBatchIdOrderByExpenseDateAsc(batchId)
                .stream()
                .map(e -> ExpenseResponse.builder()
                        .id(e.getId())
                        .batchId(batchId)
                        .expenseDate(e.getExpenseDate())
                        .category(e.getCategory())
                        .amount(e.getAmount())
                        .description(e.getDescription())
                        .build())
                .toList();

        return AiBatchTelemetryDto.builder()
                .batch(toBatchSummary(batch))
                .feedStockKg(feedStockKg)
                .dailyRecords(dailyRecords)
                .feedLoads(feedLoads)
                .vaccines(vaccines)
                .remarks(remarks)
                .sales(sales)
                .expenses(expenses)
                .build();
    }

    @GetMapping("/ai/batches/by-farmer/{farmerId}")
    @Transactional(readOnly = true)
    public List<AiBatchTelemetryDto.BatchSummary> getBatchesByFarmerForAi(@PathVariable Long farmerId) {
        return batchRepository.findByFarmerIdOrderByStartDateDesc(farmerId).stream()
                .map(this::toBatchSummary)
                .toList();
    }

    @GetMapping("/ai/batches/all")
    @Transactional(readOnly = true)
    public List<AiBatchTelemetryDto.BatchSummary> getAllBatchesForAi() {
        return batchRepository.findAll().stream()
                .map(this::toBatchSummary)
                .toList();
    }

    private AiBatchTelemetryDto.BatchSummary toBatchSummary(Batch b) {
        return AiBatchTelemetryDto.BatchSummary.builder()
                .id(b.getId())
                .batchCode(b.getBatchCode())
                .farmId(b.getFarm() != null ? b.getFarm().getId() : null)
                .farmName(b.getFarm() != null ? b.getFarm().getName() : null)
                .farmerId(b.getFarmerId())
                .startDate(b.getStartDate())
                .endDate(b.getEndDate())
                .initialBirds(b.getInitialBirds())
                .status(b.getStatus())
                .build();
    }

    private DailyRecordResponse toDailyRecordResponse(Batch batch, DailyRecord r) {
        int ageDays = 0;
        if (batch.getStartDate() != null && r.getRecordDate() != null) {
            ageDays = (int) ChronoUnit.DAYS.between(batch.getStartDate(), r.getRecordDate()) + 1;
            if (ageDays < 1) ageDays = 1;
        }
        return DailyRecordResponse.builder()
                .id(r.getId())
                .batchId(batch.getId())
                .recordDate(r.getRecordDate())
                .ageDays(ageDays)
                .morningMortality(r.getMorningMortality())
                .mortality(r.getMortality())
                .cumulativeMortality(r.getCumulativeMortality())
                .cumulativeMortalityPct(r.getCumulativeMortalityPct())
                .remainingBirds(r.getRemainingBirds())
                .feedType(r.getFeedType())
                .bagCapacityKg(r.getBagCapacityKg())
                .minFeedIntakeG(r.getMinFeedIntakeG())
                .cumulativeFeedMinKg(r.getCumulativeFeedMinKg())
                .cumulativeFeedActualKg(r.getCumulativeFeedActualKg())
                .feedBagsConsumed(r.getFeedBagsConsumed())
                .feedConsumedKg(r.getFeedConsumedKg())
                .minBodyWeightG(r.getMinBodyWeightG())
                .avgWeightG(r.getAvgWeightG())
                .standardFcr(r.getStandardFcr())
                .fcr(r.getFcr())
                .feedBagsTotal(r.getFeedBagsTotal())
                .feedBagsClosingStock(r.getFeedBagsClosingStock())
                .signature(r.getSignature())
                .notes(r.getNotes())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private FarmerBatchSummaryDto buildFarmerSummary(Long farmerId, List<Batch> allBatches, boolean includeHistory) {
        List<Batch> activeBatches = allBatches.stream().filter(b -> b.getStatus() == BatchStatus.ACTIVE).toList();
        List<Batch> completedBatches = allBatches.stream().filter(b -> b.getStatus() == BatchStatus.COMPLETED).toList();
        Batch activeBatch = activeBatches.isEmpty() ? null : activeBatches.get(0);

        Integer initialBirds = null;
        Integer remainingBirds = null;
        Integer totalMortality = null;
        BigDecimal feedStockKg = BigDecimal.ZERO;

        if (activeBatch != null) {
            initialBirds = activeBatch.getInitialBirds();
            Optional<DailyRecord> latestRecord = dailyRecordRepository.findTopByBatchIdOrderByRecordDateDesc(activeBatch.getId());
            int totalMort = latestRecord.map(DailyRecord::getCumulativeMortality).orElse(0);
            int totalSold = saleRepository.findByBatchIdOrderBySaleDateAsc(activeBatch.getId()).stream()
                    .mapToInt(s -> s.getBirdsSold() != null ? s.getBirdsSold() : 0)
                    .sum();
            remainingBirds = Math.max(0, (initialBirds != null ? initialBirds : 0) - totalMort - totalSold);
            totalMortality = totalMort;
            feedStockKg = feedStockRepository.findByBatchId(activeBatch.getId())
                    .map(FeedStock::getCurrentStockKg)
                    .orElse(BigDecimal.ZERO);
        }

        List<FarmerResponse.BatchHistoryItem> batchHistory = Collections.emptyList();
        if (includeHistory) {
            batchHistory = allBatches.stream().map(batch -> {
                Optional<DailyRecord> lastRec = dailyRecordRepository.findTopByBatchIdOrderByRecordDateDesc(batch.getId());
                int totMort = lastRec.map(DailyRecord::getCumulativeMortality).orElse(0);
                int totSold = saleRepository.findByBatchIdOrderBySaleDateAsc(batch.getId()).stream()
                        .mapToInt(s -> s.getBirdsSold() != null ? s.getBirdsSold() : 0)
                        .sum();
                int finalRemaining = Math.max(0, (batch.getInitialBirds() != null ? batch.getInitialBirds() : 0) - totMort - totSold);
                return FarmerResponse.BatchHistoryItem.builder()
                        .id(batch.getId())
                        .batchCode(batch.getBatchCode())
                        .startDate(batch.getStartDate())
                        .endDate(batch.getEndDate())
                        .initialBirds(batch.getInitialBirds())
                        .finalRemainingBirds(finalRemaining)
                        .totalMortality(totMort)
                        .status(batch.getStatus())
                        .build();
            }).toList();
        }

        return FarmerBatchSummaryDto.builder()
                .farmerId(farmerId)
                .activeBatchId(activeBatch != null ? activeBatch.getId() : null)
                .activeBatchCode(activeBatch != null ? activeBatch.getBatchCode() : null)
                .activeBatchStatus(activeBatch != null ? activeBatch.getStatus() : null)
                .activeBatchStartDate(activeBatch != null ? activeBatch.getStartDate() : null)
                .initialBirds(initialBirds)
                .remainingBirds(remainingBirds)
                .totalMortality(totalMortality)
                .feedStockKg(feedStockKg)
                .totalBatchesCount(allBatches.size())
                .completedBatchesCount(completedBatches.size())
                .batchHistory(batchHistory)
                .build();
    }

    private FarmerBatchSummaryDto buildFarmerSummaryFromMaps(
            Long farmerId,
            List<Batch> allBatches,
            Map<Long, List<DailyRecord>> recordsByBatchId,
            Map<Long, List<Sale>> salesByBatchId,
            Map<Long, FeedStock> feedStockByBatchId
    ) {
        Batch activeBatch = allBatches.stream()
                .filter(b -> b.getStatus() == BatchStatus.ACTIVE)
                .findFirst()
                .orElse(null);
        long completedCount = allBatches.stream().filter(b -> b.getStatus() == BatchStatus.COMPLETED).count();

        Integer initialBirds = null;
        Integer remainingBirds = null;
        Integer totalMortality = null;
        BigDecimal feedStockKg = BigDecimal.ZERO;

        if (activeBatch != null) {
            initialBirds = activeBatch.getInitialBirds();
            List<DailyRecord> recs = recordsByBatchId.getOrDefault(activeBatch.getId(), Collections.emptyList());
            int totalMort = recs.isEmpty() ? 0 : Optional.ofNullable(recs.get(recs.size() - 1).getCumulativeMortality()).orElse(0);
            int totalSold = salesByBatchId.getOrDefault(activeBatch.getId(), Collections.emptyList()).stream()
                    .mapToInt(s -> s.getBirdsSold() != null ? s.getBirdsSold() : 0)
                    .sum();
            remainingBirds = Math.max(0, (initialBirds != null ? initialBirds : 0) - totalMort - totalSold);
            totalMortality = totalMort;
            FeedStock fs = feedStockByBatchId.get(activeBatch.getId());
            feedStockKg = fs != null && fs.getCurrentStockKg() != null ? fs.getCurrentStockKg() : BigDecimal.ZERO;
        }

        return FarmerBatchSummaryDto.builder()
                .farmerId(farmerId)
                .activeBatchId(activeBatch != null ? activeBatch.getId() : null)
                .activeBatchCode(activeBatch != null ? activeBatch.getBatchCode() : null)
                .activeBatchStatus(activeBatch != null ? activeBatch.getStatus() : null)
                .activeBatchStartDate(activeBatch != null ? activeBatch.getStartDate() : null)
                .initialBirds(initialBirds)
                .remainingBirds(remainingBirds)
                .totalMortality(totalMortality)
                .feedStockKg(feedStockKg)
                .totalBatchesCount(allBatches.size())
                .completedBatchesCount((int) completedCount)
                .batchHistory(Collections.emptyList())
                .build();
    }

    private FarmSummaryDto toFarmSummary(Farm farm) {
        return FarmSummaryDto.builder()
                .id(farm.getId())
                .name(farm.getName())
                .location(farm.getLocation())
                .description(farm.getDescription())
                .createdAt(farm.getCreatedAt())
                .build();
    }
}
