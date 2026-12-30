package com.poultry.operations.service;

import com.poultry.operations.dto.SaleRequest;
import com.poultry.operations.dto.SaleResponse;
import com.poultry.operations.entity.Batch;
import com.poultry.operations.entity.BatchStatus;
import com.poultry.operations.entity.Role;
import com.poultry.operations.entity.Sale;
import com.poultry.operations.repository.DailyRecordRepository;
import com.poultry.operations.repository.SaleRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository saleRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final BatchService batchService;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public SaleResponse addSale(Long batchId, SaleRequest request, Long loggedInUserId) {
        Batch batch = getOwnedBatchOrThrow(batchId, loggedInUserId);

        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new com.poultry.operations.exception.BatchCompletedException("Cannot add sales. This batch is already completed.");
        }

        if (batch.getStatus() != BatchStatus.ACTIVE) {
            throw new IllegalStateException("Sales can only be added to an ACTIVE batch. This batch is " + batch.getStatus());
        }

        if (request.getBirdsSold() == null || request.getBirdsSold() <= 0) {
            throw new IllegalArgumentException("Birds sold must be greater than zero");
        }

        if (request.getTotalWeightKg() == null || request.getTotalWeightKg().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total weight must be greater than zero");
        }

        if (request.getRatePerKg() == null || request.getRatePerKg().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Rate per kg must be greater than zero");
        }

        if (batch.getStartDate() != null && request.getSaleDate() != null && request.getSaleDate().isBefore(batch.getStartDate())) {
            throw new IllegalArgumentException("Sale date cannot be before the batch start date");
        }

        int initialBirds = batch.getInitialBirds() != null ? batch.getInitialBirds() : 0;
        int totalMortality = dailyRecordRepository.findByBatchIdOrderByRecordDateAsc(batchId).stream()
                .mapToInt(r -> r.getMortality() != null ? r.getMortality() : 0)
                .sum();
        int previousSales = saleRepository.findByBatchIdOrderBySaleDateAsc(batchId).stream()
                .mapToInt(s -> s.getBirdsSold() != null ? s.getBirdsSold() : 0)
                .sum();

        int remainingBirds = Math.max(0, initialBirds - totalMortality - previousSales);

        if (request.getBirdsSold() > remainingBirds) {
            throw new com.poultry.operations.exception.InvalidSaleException(
                    "Cannot sell " + request.getBirdsSold() + " birds. Only " + remainingBirds + " birds are currently available in this batch."
            );
        }

        Sale sale = Sale.builder()
                .batch(batch)
                .saleDate(request.getSaleDate())
                .traderName(request.getTraderName())
                .birdsSold(request.getBirdsSold())
                .totalWeightKg(request.getTotalWeightKg())
                .ratePerKg(request.getRatePerKg())
                .liftingSignature(request.getLiftingSignature())
                .build();

        Sale saved = saleRepository.save(sale);

        int newTotalSold = previousSales + sale.getBirdsSold();
        List<com.poultry.operations.entity.DailyRecord> records = dailyRecordRepository.findByBatchIdOrderByRecordDateAsc(batchId);
        for (com.poultry.operations.entity.DailyRecord r : records) {
            int rMortality = r.getCumulativeMortality() != null ? r.getCumulativeMortality() : 0;
            r.setRemainingBirds(Math.max(0, initialBirds - rMortality - newTotalSold));
            dailyRecordRepository.save(r);
        }

        entityManager.flush();
        entityManager.refresh(saved);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SaleResponse> getSales(Long batchId, Long loggedInUserId, Role role) {
        batchService.getAccessibleBatch(batchId, loggedInUserId, role);
        return saleRepository.findByBatchIdOrderBySaleDateAsc(batchId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Batch getOwnedBatchOrThrow(Long batchId, Long loggedInUserId) {
        return batchService.getOwnedBatchOrThrow(batchId, loggedInUserId);
    }

    private SaleResponse toResponse(Sale sale) {
        return SaleResponse.builder()
                .id(sale.getId())
                .batchId(sale.getBatch().getId())
                .saleDate(sale.getSaleDate())
                .traderName(sale.getTraderName())
                .birdsSold(sale.getBirdsSold())
                .totalWeightKg(sale.getTotalWeightKg())
                .avgWeightPerBirdKg(sale.getAvgWeightPerBirdKg())
                .ratePerKg(sale.getRatePerKg())
                .liftingSignature(sale.getLiftingSignature())
                .revenue(sale.getRevenue())
                .createdAt(sale.getCreatedAt())
                .build();
    }
}
