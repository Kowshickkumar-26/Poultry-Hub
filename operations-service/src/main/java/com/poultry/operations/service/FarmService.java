package com.poultry.operations.service;

import com.poultry.operations.client.AuthServiceClient;
import com.poultry.operations.dto.FarmRequest;
import com.poultry.operations.dto.FarmResponse;
import com.poultry.operations.dto.internal.FarmerSummaryDto;
import com.poultry.operations.entity.Farm;
import com.poultry.operations.entity.Role;
import com.poultry.operations.repository.FarmRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FarmService {

    private final FarmRepository farmRepository;
    private final AuthServiceClient authServiceClient;

    @Transactional
    public FarmResponse createFarm(FarmRequest request) {
        Farm farm = Farm.builder()
                .name(request.getName().trim())
                .location(request.getLocation() != null ? request.getLocation().trim() : null)
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .build();
        return toResponse(farmRepository.save(farm), null);
    }

    @Transactional
    public FarmResponse createFarmAndLinkFarmer(FarmRequest request, Long loggedInUserId) {
        if (authServiceClient.findFarmerByUserIdOptional(loggedInUserId).isPresent()) {
            throw new IllegalStateException("This user already has a farmer profile linked to a farm");
        }

        Farm farm = Farm.builder()
                .name(request.getName().trim())
                .location(request.getLocation() != null ? request.getLocation().trim() : null)
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .build();
        Farm savedFarm = farmRepository.save(farm);

        FarmerSummaryDto linkedFarmer = authServiceClient.linkFarmerToFarm(loggedInUserId, savedFarm.getId());
        return toResponse(savedFarm, linkedFarmer != null ? linkedFarmer.getName() : null);
    }

    @Transactional(readOnly = true)
    public List<FarmResponse> getAllFarms() {
        Map<Long, FarmerSummaryDto> farmersById = authServiceClient.getAllFarmersByIdMap();
        Map<Long, String> ownerByFarmId = new HashMap<>();
        for (FarmerSummaryDto f : farmersById.values()) {
            if (f.getFarmId() != null) {
                ownerByFarmId.putIfAbsent(f.getFarmId(), f.getName());
            }
        }
        return farmRepository.findAll().stream()
                .map(farm -> toResponse(farm, ownerByFarmId.get(farm.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public FarmResponse getFarmById(Long id, Long loggedInUserId, Role role) {
        Farm farm = farmRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Farm not found: " + id));

        if (role == Role.FARMER) {
            FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);
            if (!farm.getId().equals(farmer.getFarmId())) {
                throw new AccessDeniedException("This farm does not belong to the logged-in farmer");
            }
            return toResponse(farm, farmer.getName());
        }

        String ownerName = authServiceClient.getFarmersByFarm(farm.getId()).stream()
                .findFirst()
                .map(FarmerSummaryDto::getName)
                .orElse(null);
        return toResponse(farm, ownerName);
    }

    @Transactional(readOnly = true)
    public FarmResponse getMyFarm(Long loggedInUserId) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);
        Farm farm = farmRepository.findById(farmer.getFarmId())
                .orElseThrow(() -> new EntityNotFoundException("No farm associated with this farmer profile"));
        return toResponse(farm, farmer.getName());
    }

    @Transactional
    public FarmResponse updateMyFarm(Long loggedInUserId, FarmRequest request) {
        FarmerSummaryDto farmer = authServiceClient.getFarmerByUserId(loggedInUserId);
        Farm farm = farmRepository.findById(farmer.getFarmId())
                .orElseThrow(() -> new EntityNotFoundException("No farm associated with this farmer profile"));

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

        return toResponse(farmRepository.save(farm), farmer.getName());
    }

    public FarmResponse toResponse(Farm farm, String ownerName) {
        return FarmResponse.builder()
                .id(farm.getId())
                .name(farm.getName())
                .location(farm.getLocation())
                .description(farm.getDescription())
                .ownerName(ownerName)
                .createdAt(farm.getCreatedAt())
                .build();
    }
}
