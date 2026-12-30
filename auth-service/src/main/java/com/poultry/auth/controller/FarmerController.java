package com.poultry.auth.controller;

import com.poultry.auth.dto.FarmerProfileUpdateRequest;
import com.poultry.auth.dto.FarmerRequest;
import com.poultry.auth.dto.FarmerResponse;
import com.poultry.auth.security.UserPrincipal;
import com.poultry.auth.service.FarmerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/farmers")
@RequiredArgsConstructor
public class FarmerController {

    private final FarmerService farmerService;

    @PostMapping
    @PreAuthorize("hasRole('CEO')")
    public FarmerResponse createFarmerProfile(@Valid @RequestBody FarmerRequest request) {
        return farmerService.createFarmerProfile(request);
    }

    @GetMapping
    @PreAuthorize("hasRole('CEO')")
    public List<FarmerResponse> getAllFarmers() {
        return farmerService.getAllFarmers();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('CEO')")
    public FarmerResponse getFarmerById(@PathVariable Long id) {
        return farmerService.getFarmerDetailsById(id);
    }

    @GetMapping("/by-farm/{farmId}")
    @PreAuthorize("hasRole('CEO')")
    public List<FarmerResponse> getFarmersByFarm(@PathVariable Long farmId) {
        return farmerService.getFarmersByFarm(farmId);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('FARMER')")
    public FarmerResponse getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return farmerService.getFarmerByUserId(principal.getId());
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('FARMER')")
    public FarmerResponse updateMyProfile(
            @Valid @RequestBody FarmerProfileUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return farmerService.updateFarmerProfile(principal.getId(), request);
    }
}
