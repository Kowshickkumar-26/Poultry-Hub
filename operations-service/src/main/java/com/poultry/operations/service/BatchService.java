package com.poultry.operations.service;

import com.poultry.operations.client.AuthServiceClient;
import com.poultry.operations.dto.BatchRequest;
import com.poultry.operations.dto.BatchResponse;
import com.poultry.operations.dto.internal.FarmerSummaryDto;
import com.poultry.operations.entity.*;
import com.poultry.operations.exception.BatchCompletedException;
import com.poultry.operations.exception.BatchEndingRemainingBirdsException;
import com.poultry.operations.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BatchService {

    private final BatchRepository batchRepository;
    private final FarmRepository farmRepository;
    private final FeedStockRepository feedStockRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final SaleRepository saleRepository;
    private final AuthServiceClient authServiceClient;

    @Transactional
    public BatchResponse createBatch(BatchRequest request, Long loggedInUserId) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);

        Farm farm = farmRepository.findById(request.getFarmId())
                .orElseThrow(() -> new EntityNotFoundException("Farm not found: " + request.getFarmId()));

        if (!farmer.getFarmId().equals(farm.getId())) {
            throw new AccessDeniedException("Cannot create batch for a farm that does not belong to this farmer");
        }

        boolean hasActiveBatch = batchRepository.findByFarmerIdAndStatus(farmer.getId(), BatchStatus.ACTIVE)
                .stream().findAny().isPresent();
        if (hasActiveBatch) {
            throw new IllegalStateException("Farmer already has an active batch. End it before creating a new one.");
        }

        LocalDate today = LocalDate.now();
        Batch batch = Batch.builder()
                .batchCode(generateBatchCode())
                .farm(farm)
                .farmerId(farmer.getId())
                .startDate(today)
                .initialBirds(request.getInitialBirds())
                .status(BatchStatus.ACTIVE)
                .build();
        Batch saved = batchRepository.save(batch);

        FeedStock stock = FeedStock.builder()
                .batch(saved)
                .currentBags(BigDecimal.ZERO)
                .currentStockKg(BigDecimal.ZERO)
                .build();
        feedStockRepository.save(stock);

        return toResponse(saved, farmer.getName());
    }

    @Transactional
    public BatchResponse endBatch(Long batchId, Long loggedInUserId) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);
        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch not found: " + batchId));

        if (!batch.getFarmerId().equals(farmer.getId())) {
            throw new AccessDeniedException("This batch does not belong to the logged-in farmer");
        }

        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new BatchCompletedException("Cannot end batch. This batch is already completed.");
        }

        if (batch.getStatus() != BatchStatus.ACTIVE) {
            throw new IllegalStateException("Only ACTIVE batches can be ended. Current status: " + batch.getStatus());
        }

        LocalDate today = LocalDate.now();
        if (batch.getStartDate() == null) {
            throw new IllegalStateException("Batch start date is missing");
        }
        if (today.isBefore(batch.getStartDate())) {
            throw new IllegalStateException(
                    "Cannot end batch before its start date. Start date: " + batch.getStartDate() + ", current date: " + today
            );
        }

        int initialBirds = batch.getInitialBirds() != null ? batch.getInitialBirds() : 0;
        int totalMortality = dailyRecordRepository.sumMortalityByBatchId(batchId);
        int totalBirdsSold = saleRepository.sumBirdsSoldByBatchId(batchId);

        int remainingBirds = Math.max(0, initialBirds - totalMortality - totalBirdsSold);
        if (remainingBirds > 0) {
            throw new BatchEndingRemainingBirdsException(
                    String.format("Cannot end batch. There are still %d birds remaining. Sell or record mortality for all remaining birds before ending the batch.", remainingBirds)
            );
        }

        batch.setEndDate(today);
        batch.setStatus(BatchStatus.COMPLETED);

        return toResponse(batchRepository.save(batch), farmer.getName());
    }

    @Transactional(readOnly = true)
    public BatchResponse getActiveBatch(Long loggedInUserId) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);

        return batchRepository.findByFarmerIdAndStatus(farmer.getId(), BatchStatus.ACTIVE).stream()
                .sorted((a, b) -> b.getStartDate().compareTo(a.getStartDate()))
                .findFirst()
                .map(b -> toResponse(b, farmer.getName()))
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getBatchHistory(Long loggedInUserId) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);

        return batchRepository.findByFarmerIdOrderByStartDateDesc(farmer.getId()).stream()
                .map(b -> toResponse(b, farmer.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getAllActiveBatches() {
        Map<Long, FarmerSummaryDto> farmersById = authServiceClient.getAllFarmersByIdMap();
        return batchRepository.findByStatus(BatchStatus.ACTIVE).stream()
                .map(b -> toResponse(b, resolveFarmerName(b.getFarmerId(), farmersById)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getAllCompletedBatches() {
        Map<Long, FarmerSummaryDto> farmersById = authServiceClient.getAllFarmersByIdMap();
        return batchRepository.findByStatus(BatchStatus.COMPLETED).stream()
                .map(b -> toResponse(b, resolveFarmerName(b.getFarmerId(), farmersById)))
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchResponse getBatchById(Long id, Long loggedInUserId, Role role) {
        Batch batch = getAccessibleBatch(id, loggedInUserId, role);
        String farmerName = authServiceClient.findFarmerByIdOptional(batch.getFarmerId())
                .map(FarmerSummaryDto::getName)
                .orElse("Farmer");
        return toResponse(batch, farmerName);
    }

    @Transactional(readOnly = true)
    public Batch getAccessibleBatch(Long batchId, Long loggedInUserId, Role role) {
        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch not found: " + batchId));

        if (role == Role.FARMER) {
            FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);
            if (!batch.getFarmerId().equals(farmer.getId())) {
                throw new AccessDeniedException("This batch does not belong to the logged-in farmer");
            }
        }
        return batch;
    }

    @Transactional(readOnly = true)
    public Batch getOwnedBatchOrThrow(Long batchId, Long loggedInUserId) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);
        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch not found: " + batchId));

        if (!batch.getFarmerId().equals(farmer.getId())) {
            throw new AccessDeniedException("This batch does not belong to the logged-in farmer");
        }
        return batch;
    }

    private String resolveFarmerName(Long farmerId, Map<Long, FarmerSummaryDto> farmersById) {
        FarmerSummaryDto dto = farmersById.get(farmerId);
        return dto != null && dto.getName() != null ? dto.getName() : "Farmer";
    }

    private synchronized String generateBatchCode() {
        long count = batchRepository.count();
        long nextNum = count + 1;
        String code;
        do {
            code = String.format("BATCH-%02d", nextNum);
            nextNum++;
        } while (batchRepository.findByBatchCode(code).isPresent());
        return code;
    }

    public BatchResponse toResponse(Batch batch, String farmerName) {
        return BatchResponse.builder()
                .id(batch.getId())
                .batchCode(batch.getBatchCode())
                .farmId(batch.getFarm().getId())
                .farmName(batch.getFarm().getName())
                .farmerId(batch.getFarmerId())
                .farmerName(farmerName)
                .startDate(batch.getStartDate())
                .endDate(batch.getEndDate())
                .initialBirds(batch.getInitialBirds())
                .status(batch.getStatus())
                .build();
    }
}
