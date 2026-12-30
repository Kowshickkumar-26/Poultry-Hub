package com.poultry.ai.service.ai;

import com.poultry.ai.client.OperationsTelemetryClient;
import com.poultry.ai.dto.internal.AiBatchTelemetryDto;
import com.poultry.ai.dto.internal.AiBatchTelemetryDto.*;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class FlockDataTools {

    private final OperationsTelemetryClient telemetryClient;

    @Tool("Get live flock overview including age, initial birds, cumulative mortality, remaining live birds, latest weight, FCR, and feed stock.")
    public Map<String, Object> getFlockOverview(@P("The ID of the batch/flock") Long batchId) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        Optional<AiBatchTelemetryDto> telemetry = telemetryClient.getBatchTelemetry(batchId);
        return telemetry.map(this::buildFlockOverview)
                .orElseGet(() -> Map.of("error", "Batch not found for ID: " + batchId));
    }

    public Map<String, Object> buildFlockOverview(AiBatchTelemetryDto telemetry) {
        BatchSummary batch = telemetry.getBatch();
        List<DailyRecordItem> records = telemetry.getDailyRecords() != null ? telemetry.getDailyRecords() : Collections.emptyList();
        List<FeedLoadItem> loads = telemetry.getFeedLoads() != null ? telemetry.getFeedLoads() : Collections.emptyList();
        List<SaleItem> sales = telemetry.getSales() != null ? telemetry.getSales() : Collections.emptyList();
        List<ExpenseItem> expenses = telemetry.getExpenses() != null ? telemetry.getExpenses() : Collections.emptyList();

        int initialBirds = batch.getInitialBirds() != null ? batch.getInitialBirds() : 0;
        int totalMortality = records.stream().mapToInt(r -> r.getMortality() != null ? r.getMortality() : 0).sum();
        int totalBirdsSold = sales.stream().mapToInt(s -> s.getBirdsSold() != null ? s.getBirdsSold() : 0).sum();
        int remainingBirds = Math.max(0, initialBirds - totalMortality - totalBirdsSold);
        int ageDays = calculateDurationOrAge(batch.getStartDate(), batch.getEndDate(), batch.getStatus());

        DailyRecordItem latest = records.isEmpty() ? null : records.get(records.size() - 1);
        BigDecimal avgWeight = records.stream()
                .map(DailyRecordItem::getAvgWeightG)
                .filter(w -> w != null && w.compareTo(BigDecimal.ZERO) > 0)
                .reduce((first, second) -> second)
                .orElse(null);
        BigDecimal fcr = latest != null ? latest.getFcr() : null;

        BigDecimal totalLoadedKg = loads.stream()
                .map(l -> l.getTotalWeightKg() != null ? l.getTotalWeightKg() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalConsumedKg = records.stream()
                .map(r -> r.getFeedConsumedKg() != null ? r.getFeedConsumedKg() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalSalesRevenue = sales.stream()
                .map(s -> s.getRevenue() != null ? s.getRevenue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = expenses.stream()
                .map(e -> e.getAmount() != null ? e.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal stockKg = totalLoadedKg.subtract(totalConsumedKg);
        if (stockKg.compareTo(BigDecimal.ZERO) < 0) stockKg = BigDecimal.ZERO;
        BigDecimal stockBags = stockKg.divide(BigDecimal.valueOf(50), 1, RoundingMode.HALF_UP);

        // Accurate live weight gain & ADG from recorded weights
        List<DailyRecordItem> weighted = records.stream()
                .filter(r -> r.getAvgWeightG() != null && r.getAvgWeightG().compareTo(BigDecimal.ZERO) > 0 && r.getRecordDate() != null)
                .toList();
        BigDecimal avgDailyGainG = null;
        if (weighted.size() >= 2) {
            DailyRecordItem firstW = weighted.get(0);
            DailyRecordItem lastW = weighted.get(weighted.size() - 1);
            long daysSpan = Math.max(1, ChronoUnit.DAYS.between(firstW.getRecordDate(), lastW.getRecordDate()));
            avgDailyGainG = lastW.getAvgWeightG()
                    .subtract(firstW.getAvgWeightG())
                    .divide(BigDecimal.valueOf(daysSpan), 1, RoundingMode.HALF_UP);
        }

        // Fallback FCR calculation only when valid positive weight gain exists
        if (fcr == null && avgWeight != null && avgWeight.compareTo(BigDecimal.ZERO) > 0 && totalConsumedKg.compareTo(BigDecimal.ZERO) > 0) {
            int biomassBirds = Math.max(remainingBirds + totalBirdsSold, 0);
            BigDecimal totalLiveWeightKg = avgWeight.multiply(BigDecimal.valueOf(biomassBirds))
                    .divide(BigDecimal.valueOf(1000), 3, RoundingMode.HALF_UP);
            if (totalLiveWeightKg.compareTo(BigDecimal.ZERO) > 0) {
                fcr = totalConsumedKg.divide(totalLiveWeightKg, 3, RoundingMode.HALF_UP);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batch.getId());
        result.put("batchCode", batch.getBatchCode());
        result.put("status", batch.getStatus().name());
        result.put("startDate", batch.getStartDate() != null ? batch.getStartDate().toString() : "N/A");
        result.put("endDate", batch.getEndDate() != null ? batch.getEndDate().toString() : "Ongoing");
        result.put("ageInDays", ageDays);
        result.put("initialBirds", initialBirds);
        result.put("totalBirdsSold", totalBirdsSold);
        result.put("cumulativeMortality", totalMortality);
        result.put("mortalityPercentage", initialBirds > 0 ? ((double) totalMortality / initialBirds * 100.0) : 0.0);
        result.put("remainingLiveBirds", remainingBirds);
        result.put("latestAverageWeightG", avgWeight != null ? avgWeight : "Not yet recorded");
        result.put("averageDailyGainG", avgDailyGainG != null ? avgDailyGainG : "Insufficient weight records");
        result.put("cumulativeFCR", fcr != null ? fcr : "Not yet computed");
        result.put("totalFeedConsumedKg", totalConsumedKg);
        result.put("currentFeedStockKg", stockKg);
        result.put("currentFeedStockBags", stockBags);
        result.put("totalSalesRevenue", totalSalesRevenue);
        result.put("totalExpenses", totalExpenses);
        result.put("netMargin", totalSalesRevenue.subtract(totalExpenses));
        result.put("totalDailyRecordsLogged", records.size());
        return result;
    }

    @Tool("Get exact daily record for a specific flock day (e.g. Day 1, Day 8, Day 25).")
    public Map<String, Object> getDayRecord(
            @P("The ID of the batch/flock") Long batchId,
            @P("The day number/age of the flock (e.g. 1, 8, 25)") int dayNumber
    ) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        if (dayNumber < 1) return Map.of("error", "Day number must be positive");
        Optional<AiBatchTelemetryDto> telemetry = telemetryClient.getBatchTelemetry(batchId);
        return telemetry.map(t -> buildDayRecord(t, dayNumber))
                .orElseGet(() -> Map.of("error", "Batch not found for ID: " + batchId));
    }

    public Map<String, Object> buildDayRecord(AiBatchTelemetryDto telemetry, int dayNumber) {
        BatchSummary batch = telemetry.getBatch();
        if (batch.getStartDate() == null) {
            return Map.of("error", "Batch start date is missing");
        }

        List<DailyRecordItem> allRecords = telemetry.getDailyRecords() != null ? telemetry.getDailyRecords() : Collections.emptyList();
        LocalDate targetDate = batch.getStartDate().plusDays(dayNumber - 1);

        Optional<DailyRecordItem> recordOpt = allRecords.stream()
                .filter(r -> targetDate.equals(r.getRecordDate()))
                .findFirst();

        if (recordOpt.isEmpty()) {
            recordOpt = allRecords.stream()
                    .filter(r -> r.getRecordDate() != null && (int) ChronoUnit.DAYS.between(batch.getStartDate(), r.getRecordDate()) + 1 == dayNumber)
                    .findFirst();
        }

        if (recordOpt.isEmpty()) {
            return Map.of(
                    "found", false,
                    "batchCode", batch.getBatchCode(),
                    "requestedDay", dayNumber,
                    "message", "I couldn't find that record in the current batch."
            );
        }

        DailyRecordItem r = recordOpt.get();
        int mortality = r.getMortality() != null ? r.getMortality() : 0;
        int morningMortality = r.getMorningMortality() != null ? r.getMorningMortality() : 0;

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("found", true);
        map.put("batchId", batch.getId());
        map.put("batchCode", batch.getBatchCode());
        map.put("dayNumber", dayNumber);
        map.put("recordDate", r.getRecordDate().toString());
        map.put("mortality", mortality);
        map.put("morningMortality", morningMortality);
        map.put("afternoonMortality", Math.max(0, mortality - morningMortality));
        map.put("cumulativeMortality", r.getCumulativeMortality() != null ? r.getCumulativeMortality() : 0);
        map.put("cumulativeMortalityPercentage", r.getCumulativeMortalityPct() != null ? r.getCumulativeMortalityPct() : 0.0);
        map.put("remainingBirds", r.getRemainingBirds() != null ? r.getRemainingBirds() : 0);
        map.put("feedConsumedKg", r.getFeedConsumedKg() != null ? r.getFeedConsumedKg() : BigDecimal.ZERO);
        map.put("feedBagsConsumed", r.getFeedBagsConsumed() != null ? r.getFeedBagsConsumed() : BigDecimal.ZERO);
        map.put("feedType", r.getFeedType() != null ? r.getFeedType() : "Standard");
        map.put("averageWeightG", r.getAvgWeightG() != null ? r.getAvgWeightG() : "Not recorded");
        map.put("minBodyWeightG", r.getMinBodyWeightG() != null ? r.getMinBodyWeightG() : "Not recorded");
        map.put("fcr", r.getFcr() != null ? r.getFcr() : "Not calculated");
        map.put("standardFcr", r.getStandardFcr() != null ? r.getStandardFcr() : "N/A");
        map.put("closingFeedStockBags", r.getFeedBagsClosingStock() != null ? r.getFeedBagsClosingStock() : "N/A");
        map.put("signature", r.getSignature() != null ? r.getSignature() : "");
        map.put("notes", r.getNotes() != null ? r.getNotes() : "");
        return map;
    }

    @Tool("Get recent daily mortality records and trend analysis over the past N days.")
    public Map<String, Object> getMortalityTrend(
            @P("The ID of the batch/flock") Long batchId,
            @P("Number of recent days to inspect (e.g. 3, 7, 14)") int days
    ) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        int queryDays = Math.max(1, Math.min(days, 30));

        List<DailyRecordItem> records = telemetryClient.getBatchTelemetry(batchId)
                .map(AiBatchTelemetryDto::getDailyRecords)
                .orElse(Collections.emptyList());

        if (records.isEmpty()) {
            return Map.of("message", "No daily records have been logged for this batch yet.");
        }

        int fromIndex = Math.max(0, records.size() - queryDays);
        List<DailyRecordItem> recent = records.subList(fromIndex, records.size());

        List<Map<String, Object>> dailyList = new ArrayList<>();
        int totalRecentMortality = 0;
        for (DailyRecordItem r : recent) {
            int mort = r.getMortality() != null ? r.getMortality() : 0;
            dailyList.add(Map.of(
                    "date", r.getRecordDate().toString(),
                    "dayMortality", mort,
                    "morningMortality", r.getMorningMortality() != null ? r.getMorningMortality() : 0,
                    "cumulativeMortality", r.getCumulativeMortality() != null ? r.getCumulativeMortality() : 0,
                    "remainingBirds", r.getRemainingBirds() != null ? r.getRemainingBirds() : 0
            ));
            totalRecentMortality += mort;
        }

        String trend = "STABLE";
        if (recent.size() >= 3) {
            int m1 = recent.get(recent.size() - 3).getMortality() != null ? recent.get(recent.size() - 3).getMortality() : 0;
            int m2 = recent.get(recent.size() - 2).getMortality() != null ? recent.get(recent.size() - 2).getMortality() : 0;
            int m3 = recent.get(recent.size() - 1).getMortality() != null ? recent.get(recent.size() - 1).getMortality() : 0;
            if (m3 > m2 && m2 > m1 && m3 > 5) {
                trend = "RISING_ALARM";
            } else if (m3 < m2 && m2 < m1) {
                trend = "FALLING";
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batchId);
        result.put("daysInspected", recent.size());
        result.put("totalMortalityInWindow", totalRecentMortality);
        result.put("mortalityTrend", trend);
        result.put("dailyHistory", dailyList);
        return result;
    }

    @Tool("Get growth trajectory, weight gains, and FCR efficiency metrics for the flock.")
    public Map<String, Object> getGrowthAndFcrMetrics(@P("The ID of the batch/flock") Long batchId) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        return telemetryClient.getBatchTelemetry(batchId)
                .map(this::buildGrowthAndFcrMetrics)
                .orElseGet(() -> Map.of("message", "No bird weight samples have been recorded yet for this flock."));
    }

    public Map<String, Object> buildGrowthAndFcrMetrics(AiBatchTelemetryDto telemetry) {
        List<DailyRecordItem> records = telemetry.getDailyRecords() != null ? telemetry.getDailyRecords() : Collections.emptyList();
        List<DailyRecordItem> weighted = records.stream()
                .filter(r -> r.getAvgWeightG() != null && r.getAvgWeightG().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        if (weighted.isEmpty()) {
            return Map.of("message", "No bird weight samples have been recorded yet for this flock.");
        }

        DailyRecordItem latest = weighted.get(weighted.size() - 1);
        DailyRecordItem previous = weighted.size() >= 2 ? weighted.get(weighted.size() - 2) : null;

        BigDecimal latestWeight = latest.getAvgWeightG();
        BigDecimal gain = previous != null ? latestWeight.subtract(previous.getAvgWeightG()) : BigDecimal.ZERO;
        long daysBetween = previous != null ? Math.max(1, ChronoUnit.DAYS.between(previous.getRecordDate(), latest.getRecordDate())) : 1;
        double dailyGain = previous != null ? gain.doubleValue() / daysBetween : 0.0;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("latestWeightG", latestWeight);
        result.put("recordedDate", latest.getRecordDate().toString());
        result.put("previousWeightG", previous != null ? previous.getAvgWeightG() : "None");
        result.put("weightGainG", gain);
        result.put("approxDailyGainGrams", Math.round(dailyGain * 10.0) / 10.0);
        result.put("latestFcr", latest.getFcr() != null ? latest.getFcr() : "Not calculated");
        result.put("standardCobb500BenchmarkFcr", "1.45 - 1.65");
        return result;
    }

    @Tool("Get feed deliveries, latest delivery record, daily feed consumption, and exact feed stock inventory.")
    public Map<String, Object> getFeedStockAndConsumption(@P("The ID of the batch/flock") Long batchId) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        return telemetryClient.getBatchTelemetry(batchId)
                .map(this::buildFeedStockAndConsumption)
                .orElseGet(() -> Map.of("error", "Batch not found for ID: " + batchId));
    }

    public Map<String, Object> buildFeedStockAndConsumption(AiBatchTelemetryDto telemetry) {
        Long batchId = telemetry.getBatch().getId();
        List<FeedLoadItem> loads = telemetry.getFeedLoads() != null ? telemetry.getFeedLoads() : Collections.emptyList();
        List<DailyRecordItem> records = telemetry.getDailyRecords() != null ? telemetry.getDailyRecords() : Collections.emptyList();

        BigDecimal totalLoadedKg = loads.stream()
                .map(l -> l.getTotalWeightKg() != null ? l.getTotalWeightKg() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalLoadedBags = loads.stream()
                .map(l -> l.getBags() != null ? l.getBags() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalConsumedKg = records.stream()
                .map(r -> r.getFeedConsumedKg() != null ? r.getFeedConsumedKg() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalConsumedBags = totalConsumedKg.divide(BigDecimal.valueOf(50), 1, RoundingMode.HALF_UP);
        BigDecimal stockKg = totalLoadedKg.subtract(totalConsumedKg);
        if (stockKg.compareTo(BigDecimal.ZERO) < 0) stockKg = BigDecimal.ZERO;
        BigDecimal stockBags = stockKg.divide(BigDecimal.valueOf(50), 1, RoundingMode.HALF_UP);

        DailyRecordItem latestRecord = records.isEmpty() ? null : records.get(records.size() - 1);
        BigDecimal latestDailyFeedKg = latestRecord != null && latestRecord.getFeedConsumedKg() != null
                ? latestRecord.getFeedConsumedKg() : BigDecimal.ZERO;

        int daysRemaining = 0;
        if (latestDailyFeedKg.compareTo(BigDecimal.ZERO) > 0 && stockKg.compareTo(BigDecimal.ZERO) > 0) {
            daysRemaining = stockKg.divide(latestDailyFeedKg, 0, RoundingMode.FLOOR).intValue();
        }

        List<Map<String, Object>> deliveryHistory = new ArrayList<>();
        DateTimeFormatter humanDateFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);
        for (FeedLoadItem l : loads) {
            BigDecimal bagWeight = l.getWeightPerBagKg() != null ? l.getWeightPerBagKg() : BigDecimal.valueOf(50);
            BigDecimal totalWt = l.getBags() != null ? l.getBags().multiply(bagWeight) : BigDecimal.ZERO;
            Map<String, Object> dm = new LinkedHashMap<>();
            dm.put("id", l.getId());
            dm.put("date", l.getLoadDate().toString());
            dm.put("formattedDate", humanDateFmt.format(l.getLoadDate()));
            dm.put("feedType", l.getFeedType());
            dm.put("bags", l.getBags());
            dm.put("weightPerBagKg", bagWeight);
            dm.put("totalWeightKg", totalWt);
            deliveryHistory.add(dm);
        }

        Map<String, Object> latestDelivery = deliveryHistory.isEmpty() ? null : deliveryHistory.get(deliveryHistory.size() - 1);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batchId);
        result.put("totalLoadedKg", totalLoadedKg);
        result.put("totalLoadedBags", totalLoadedBags);
        result.put("totalConsumedKg", totalConsumedKg);
        result.put("totalConsumedBags", totalConsumedBags);
        result.put("currentStockKg", stockKg);
        result.put("currentStockBags", stockBags);
        result.put("latestDailyIntakeKg", latestDailyFeedKg);
        result.put("estimatedDaysOfFeedRemaining", daysRemaining);
        result.put("isStockLow", stockKg.compareTo(BigDecimal.valueOf(200)) <= 0);
        result.put("latestDelivery", latestDelivery);
        result.put("deliveries", deliveryHistory);
        result.put("totalDeliveriesCount", deliveryHistory.size());
        return result;
    }

    @Tool("Get vaccination schedule and completed vaccination records for the flock.")
    public Map<String, Object> getVaccinationHistory(@P("The ID of the batch/flock") Long batchId) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        return telemetryClient.getBatchTelemetry(batchId)
                .map(this::buildVaccinationHistory)
                .orElseGet(() -> Map.of("batchId", batchId, "recordedVaccinationsCount", 0, "vaccinationRecords", Collections.emptyList()));
    }

    public Map<String, Object> buildVaccinationHistory(AiBatchTelemetryDto telemetry) {
        Long batchId = telemetry.getBatch().getId();
        List<VaccineItem> vaccines = telemetry.getVaccines() != null ? telemetry.getVaccines() : Collections.emptyList();
        List<Map<String, Object>> list = vaccines.stream().map(v -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("vaccineName", v.getVaccineName());
            m.put("givenDate", v.getGivenDate().toString());
            m.put("ageDays", v.getAgeDays() != null ? v.getAgeDays() : 0);
            m.put("remarks", v.getRemarks() != null ? v.getRemarks() : "");
            return m;
        }).collect(Collectors.toList());

        return Map.of(
                "batchId", batchId,
                "recordedVaccinationsCount", vaccines.size(),
                "vaccinationRecords", list
        );
    }

    @Tool("Get recent farmer observation logs, clinical notes, and shed remarks.")
    public Map<String, Object> getRecentObservationsAndRemarks(@P("The ID of the batch/flock") Long batchId) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        return telemetryClient.getBatchTelemetry(batchId)
                .map(this::buildRecentObservationsAndRemarks)
                .orElseGet(() -> Map.of("batchId", batchId, "recentRemarksCount", 0, "remarks", Collections.emptyList()));
    }

    public Map<String, Object> buildRecentObservationsAndRemarks(AiBatchTelemetryDto telemetry) {
        Long batchId = telemetry.getBatch().getId();
        List<RemarkItem> remarks = telemetry.getRemarks() != null ? telemetry.getRemarks() : Collections.emptyList();
        List<Map<String, Object>> list = remarks.stream().limit(10).map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", r.getRemarkDate().toString());
            m.put("note", r.getNote());
            m.put("author", r.getCreatedByName() != null ? r.getCreatedByName() : "Farmer");
            return m;
        }).collect(Collectors.toList());

        return Map.of(
                "batchId", batchId,
                "recentRemarksCount", remarks.size(),
                "remarks", list
        );
    }

    @Tool("Get financial sales, bird lifting numbers, operational expenses, and net profit margin.")
    public Map<String, Object> getFinancialSummary(@P("The ID of the batch/flock") Long batchId) {
        if (batchId == null) return Map.of("error", "Batch ID cannot be null");
        return telemetryClient.getBatchTelemetry(batchId)
                .map(this::buildFinancialSummary)
                .orElseGet(() -> Map.of("error", "Batch not found for ID: " + batchId));
    }

    public Map<String, Object> buildFinancialSummary(AiBatchTelemetryDto telemetry) {
        List<SaleItem> sales = telemetry.getSales() != null ? telemetry.getSales() : Collections.emptyList();
        List<ExpenseItem> expenses = telemetry.getExpenses() != null ? telemetry.getExpenses() : Collections.emptyList();

        int birdsSold = sales.stream().mapToInt(s -> s.getBirdsSold() != null ? s.getBirdsSold() : 0).sum();
        BigDecimal totalSalesRevenue = sales.stream()
                .map(s -> s.getRevenue() != null ? s.getRevenue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = expenses.stream()
                .map(e -> e.getAmount() != null ? e.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netMargin = totalSalesRevenue.subtract(totalExpenses);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalBirdsSold", birdsSold);
        result.put("totalSalesRevenue", totalSalesRevenue);
        result.put("totalExpenses", totalExpenses);
        result.put("netOperationalMargin", netMargin);
        result.put("salesEntriesCount", sales.size());
        result.put("expenseEntriesCount", expenses.size());
        return result;
    }

    private int calculateDurationOrAge(LocalDate startDate, LocalDate endDate, com.poultry.ai.entity.BatchStatus status) {
        if (startDate == null) return 1;
        LocalDate end = (status == com.poultry.ai.entity.BatchStatus.COMPLETED && endDate != null)
                ? endDate
                : LocalDate.now();
        return (int) Math.max(1, ChronoUnit.DAYS.between(startDate, end) + 1);
    }
}
