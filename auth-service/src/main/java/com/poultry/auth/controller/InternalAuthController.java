package com.poultry.auth.controller;

import com.poultry.auth.dto.UserProfileResponse;
import com.poultry.auth.dto.internal.FarmerSummaryDto;
import com.poultry.auth.dto.internal.LinkFarmerRequest;
import com.poultry.auth.entity.Farmer;
import com.poultry.auth.entity.Role;
import com.poultry.auth.entity.User;
import com.poultry.auth.repository.FarmerRepository;
import com.poultry.auth.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalAuthController {

    private final UserRepository userRepository;
    private final FarmerRepository farmerRepository;

    @GetMapping("/users/{id}")
    @Transactional(readOnly = true)
    public UserProfileResponse getUserById(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + id));
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @GetMapping("/farmers")
    @Transactional(readOnly = true)
    public List<FarmerSummaryDto> getAllFarmerSummaries() {
        return farmerRepository.findAll().stream()
                .map(this::toSummary)
                .toList();
    }

    @GetMapping("/farmers/{farmerId}")
    @Transactional(readOnly = true)
    public FarmerSummaryDto getFarmerById(@PathVariable Long farmerId) {
        Farmer farmer = farmerRepository.findById(farmerId)
                .orElseThrow(() -> new EntityNotFoundException("Farmer not found: " + farmerId));
        return toSummary(farmer);
    }

    @GetMapping("/farmers/by-user/{userId}")
    @Transactional(readOnly = true)
    public FarmerSummaryDto getFarmerByUserId(@PathVariable Long userId) {
        Farmer farmer = farmerRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("No farmer profile linked to user: " + userId));
        return toSummary(farmer);
    }

    @GetMapping("/farmers/by-farm/{farmId}")
    @Transactional(readOnly = true)
    public List<FarmerSummaryDto> getFarmersByFarm(@PathVariable Long farmId) {
        return farmerRepository.findByFarmId(farmId).stream()
                .map(this::toSummary)
                .toList();
    }

    @PostMapping("/farmers/link")
    @Transactional
    public FarmerSummaryDto linkFarmerToFarm(@RequestBody LinkFarmerRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getUserId()));

        if (user.getRole() != Role.FARMER) {
            throw new IllegalArgumentException("Only FARMER role can be linked to a farm");
        }
        if (farmerRepository.findByUserId(user.getId()).isPresent()) {
            throw new IllegalStateException("This user already has a farmer profile linked to a farm");
        }

        Farmer farmer = Farmer.builder()
                .user(user)
                .farmId(request.getFarmId())
                .joinedDate(LocalDate.now())
                .build();
        return toSummary(farmerRepository.save(farmer));
    }

    private FarmerSummaryDto toSummary(Farmer farmer) {
        User u = farmer.getUser();
        return FarmerSummaryDto.builder()
                .id(farmer.getId())
                .userId(u.getId())
                .farmId(farmer.getFarmId())
                .name(u.getName())
                .email(u.getEmail())
                .phone(u.getPhone())
                .role(u.getRole())
                .joinedDate(farmer.getJoinedDate())
                .build();
    }
}
