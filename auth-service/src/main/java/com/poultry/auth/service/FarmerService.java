package com.poultry.auth.service;

import com.poultry.auth.client.OperationsServiceClient;
import com.poultry.auth.dto.FarmerProfileUpdateRequest;
import com.poultry.auth.dto.FarmerRequest;
import com.poultry.auth.dto.FarmerResponse;
import com.poultry.auth.dto.internal.FarmSummaryDto;
import com.poultry.auth.dto.internal.FarmUpdateInternalRequest;
import com.poultry.auth.dto.internal.FarmerBatchSummaryDto;
import com.poultry.auth.entity.Farmer;
import com.poultry.auth.entity.Role;
import com.poultry.auth.entity.User;
import com.poultry.auth.repository.FarmerRepository;
import com.poultry.auth.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class FarmerService {

    private final FarmerRepository farmerRepository;
    private final UserRepository userRepository;
    private final OperationsServiceClient operationsServiceClient;

    @Transactional
    public FarmerResponse createFarmerProfile(FarmerRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getUserId()));

        if (user.getRole() != Role.FARMER) {
            throw new IllegalArgumentException("User " + user.getId() + " does not have role FARMER");
        }

        if (farmerRepository.findByUserId(user.getId()).isPresent()) {
            throw new IllegalStateException("This user already has a farmer profile");
        }

        FarmSummaryDto farm = operationsServiceClient.getFarmById(request.getFarmId());
        if (farm == null) {
            throw new EntityNotFoundException("Farm not found: " + request.getFarmId());
        }

        Farmer farmer = Farmer.builder()
                .user(user)
                .farmId(farm.getId())
                .joinedDate(LocalDate.now())
                .build();

        Farmer saved = farmerRepository.save(farmer);
        FarmerBatchSummaryDto summary = operationsServiceClient.getFarmerBatchSummary(saved.getId(), false);
        return buildResponse(saved, farm, summary);
    }

    @Transactional
    public Farmer createFarmerForNewUser(User user, Long farmId) {
        return farmerRepository.findByUserId(user.getId())
                .orElseGet(() -> farmerRepository.save(Farmer.builder()
                        .user(user)
                        .farmId(farmId)
                        .joinedDate(LocalDate.now())
                        .build()));
    }

    @Transactional(readOnly = true)
    public List<FarmerResponse> getAllFarmers() {
        List<Farmer> farmers = farmerRepository.findAll();
        Map<Long, FarmSummaryDto> farmsMap = operationsServiceClient.getAllFarmsMap();
        Map<Long, FarmerBatchSummaryDto> batchSummaries = operationsServiceClient.getAllFarmerBatchSummariesMap();

        return farmers.stream()
                .map(farmer -> buildResponse(
                        farmer,
                        farmsMap.get(farmer.getFarmId()),
                        batchSummaries.get(farmer.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FarmerResponse> getFarmersByFarm(Long farmId) {
        FarmSummaryDto farm = operationsServiceClient.getFarmById(farmId);
        if (farm == null) {
            throw new EntityNotFoundException("Farm not found: " + farmId);
        }

        Map<Long, FarmerBatchSummaryDto> batchSummaries = operationsServiceClient.getAllFarmerBatchSummariesMap();
        return farmerRepository.findByFarmId(farmId).stream()
                .map(farmer -> buildResponse(farmer, farm, batchSummaries.get(farmer.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public FarmerResponse getFarmerByUserId(Long userId) {
        Farmer farmer = farmerRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("No farmer profile linked to this account"));
        FarmSummaryDto farm = safeGetFarm(farmer.getFarmId());
        FarmerBatchSummaryDto summary = operationsServiceClient.getFarmerBatchSummary(farmer.getId(), false);
        return buildResponse(farmer, farm, summary);
    }

    @Transactional(readOnly = true)
    public FarmerResponse getFarmerDetailsById(Long farmerId) {
        Farmer farmer = farmerRepository.findById(farmerId)
                .orElseThrow(() -> new EntityNotFoundException("Farmer not found with ID: " + farmerId));
        FarmSummaryDto farm = safeGetFarm(farmer.getFarmId());
        FarmerBatchSummaryDto summary = operationsServiceClient.getFarmerBatchSummary(farmer.getId(), true);
        return buildResponse(farmer, farm, summary);
    }

    @Transactional
    public FarmerResponse updateFarmerProfile(Long loggedInUserId, FarmerProfileUpdateRequest request) {
        Farmer farmer = farmerRepository.findByUserId(loggedInUserId)
                .orElseThrow(() -> new EntityNotFoundException("No farmer profile linked to this account"));

        User user = farmer.getUser();
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            user.setName(request.getName().trim());
        }
        if (request.getPhone() != null) {
            String trimmedPhone = request.getPhone().trim();
            user.setPhone(trimmedPhone.isEmpty() ? null : trimmedPhone);
        }
        userRepository.save(user);

        FarmSummaryDto updatedFarm = operationsServiceClient.updateFarm(
                farmer.getFarmId(),
                FarmUpdateInternalRequest.builder()
                        .name(request.getFarmName() != null ? request.getFarmName().trim() : null)
                        .location(request.getFarmLocation())
                        .description(request.getFarmDescription())
                        .build()
        );

        FarmerBatchSummaryDto summary = operationsServiceClient.getFarmerBatchSummary(farmer.getId(), false);
        return buildResponse(farmer, updatedFarm, summary);
    }

    private FarmSummaryDto safeGetFarm(Long farmId) {
        try {
            return operationsServiceClient.getFarmById(farmId);
        } catch (Exception ex) {
            log.warn("Could not fetch farm {} for farmer response: {}", farmId, ex.getMessage());
            return null;
        }
    }

    private FarmerResponse buildResponse(
            Farmer farmer,
            FarmSummaryDto farm,
            FarmerBatchSummaryDto summary
    ) {
        return FarmerResponse.builder()
                .id(farmer.getId())
                .userId(farmer.getUser().getId())
                .userName(farmer.getUser().getName())
                .userEmail(farmer.getUser().getEmail())
                .userPhone(farmer.getUser().getPhone())
                .joinedDate(farmer.getJoinedDate())
                .farmId(farmer.getFarmId())
                .farmName(farm != null ? farm.getName() : null)
                .farmLocation(farm != null ? farm.getLocation() : null)
                .farmDescription(farm != null ? farm.getDescription() : null)
                .farmCreatedAt(farm != null ? farm.getCreatedAt() : null)
                .activeBatchId(summary != null ? summary.getActiveBatchId() : null)
                .activeBatchCode(summary != null ? summary.getActiveBatchCode() : null)
                .activeBatchStatus(summary != null ? summary.getActiveBatchStatus() : null)
                .activeBatchStartDate(summary != null ? summary.getActiveBatchStartDate() : null)
                .initialBirds(summary != null ? summary.getInitialBirds() : null)
                .remainingBirds(summary != null ? summary.getRemainingBirds() : null)
                .totalMortality(summary != null ? summary.getTotalMortality() : null)
                .feedStockKg(summary != null && summary.getFeedStockKg() != null ? summary.getFeedStockKg() : BigDecimal.ZERO)
                .totalBatchesCount(summary != null && summary.getTotalBatchesCount() != null ? summary.getTotalBatchesCount() : 0)
                .completedBatchesCount(summary != null && summary.getCompletedBatchesCount() != null ? summary.getCompletedBatchesCount() : 0)
                .batchHistory(summary != null && summary.getBatchHistory() != null ? summary.getBatchHistory() : Collections.emptyList())
                .build();
    }
}
