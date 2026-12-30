package com.poultry.operations.service;

import com.poultry.operations.dto.VaccineRequest;
import com.poultry.operations.dto.VaccineResponse;
import com.poultry.operations.entity.Batch;
import com.poultry.operations.entity.BatchStatus;
import com.poultry.operations.entity.Role;
import com.poultry.operations.entity.Vaccine;
import com.poultry.operations.repository.VaccineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VaccineService {

    private final VaccineRepository vaccineRepository;
    private final BatchService batchService;

    @Transactional
    public VaccineResponse addVaccine(Long batchId, VaccineRequest request, Long loggedInUserId) {
        Batch batch = getOwnedBatchOrThrow(batchId, loggedInUserId);

        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new com.poultry.operations.exception.BatchCompletedException("Cannot add vaccines. This batch is already completed.");
        }

        if (batch.getStatus() != BatchStatus.ACTIVE) {
            throw new IllegalStateException("Vaccines can only be added to an ACTIVE batch");
        }

        if (request.getVaccineName() == null || request.getVaccineName().trim().isEmpty()) {
            throw new IllegalArgumentException("Vaccine name is required");
        }

        LocalDate givenDate = request.getGivenDate() != null ? request.getGivenDate() : LocalDate.now();

        if (batch.getStartDate() != null && givenDate.isBefore(batch.getStartDate())) {
            throw new IllegalArgumentException("Vaccine date cannot be before the batch start date (" + batch.getStartDate() + ")");
        }

        int ageDays = 0;
        if (batch.getStartDate() != null) {
            ageDays = (int) ChronoUnit.DAYS.between(batch.getStartDate(), givenDate) + 1;
            if (ageDays < 1) ageDays = 1;
        }

        Vaccine vaccine = Vaccine.builder()
                .batch(batch)
                .givenDate(givenDate)
                .vaccineName(request.getVaccineName().trim())
                .ageDays(ageDays)
                .remarks(request.getRemarks() != null && !request.getRemarks().trim().isEmpty() ? request.getRemarks().trim() : null)
                .build();

        return toResponse(vaccineRepository.save(vaccine));
    }

    @Transactional(readOnly = true)
    public List<VaccineResponse> getVaccines(Long batchId, Long loggedInUserId, Role role) {
        batchService.getAccessibleBatch(batchId, loggedInUserId, role);
        return vaccineRepository.findByBatchIdOrderByGivenDateAsc(batchId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Batch getOwnedBatchOrThrow(Long batchId, Long loggedInUserId) {
        return batchService.getOwnedBatchOrThrow(batchId, loggedInUserId);
    }

    private VaccineResponse toResponse(Vaccine vaccine) {
        return VaccineResponse.builder()
                .id(vaccine.getId())
                .batchId(vaccine.getBatch().getId())
                .givenDate(vaccine.getGivenDate())
                .vaccineName(vaccine.getVaccineName())
                .ageDays(vaccine.getAgeDays())
                .remarks(vaccine.getRemarks())
                .build();
    }
}
