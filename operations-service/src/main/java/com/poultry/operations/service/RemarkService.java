package com.poultry.operations.service;

import com.poultry.operations.dto.RemarkRequest;
import com.poultry.operations.dto.RemarkResponse;
import com.poultry.operations.entity.Batch;
import com.poultry.operations.entity.BatchStatus;
import com.poultry.operations.entity.Remark;
import com.poultry.operations.entity.Role;
import com.poultry.operations.exception.BatchCompletedException;
import com.poultry.operations.repository.RemarkRepository;
import com.poultry.operations.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RemarkService {

    private final RemarkRepository remarkRepository;
    private final BatchService batchService;

    @Transactional
    public RemarkResponse addRemark(Long batchId, RemarkRequest request, Long loggedInUserId) {
        Batch batch = batchService.getOwnedBatchOrThrow(batchId, loggedInUserId);

        if (batch.getStatus() == BatchStatus.COMPLETED) {
            throw new BatchCompletedException("Cannot add remarks. This batch is already completed.");
        }

        if (batch.getStatus() != BatchStatus.ACTIVE) {
            throw new IllegalStateException("Remarks can only be added to an ACTIVE batch");
        }

        String authorName = "Farmer";
        String authorRole = Role.FARMER.name();
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            authorName = principal.getName();
            authorRole = principal.getRole().name();
        }

        Remark remark = Remark.builder()
                .batch(batch)
                .remarkDate(request.getRemarkDate())
                .note(request.getNote())
                .createdByUserId(loggedInUserId)
                .createdByName(authorName)
                .createdByRole(authorRole)
                .build();

        return toResponse(remarkRepository.save(remark));
    }

    @Transactional(readOnly = true)
    public List<RemarkResponse> getRemarks(Long batchId, Long loggedInUserId, Role role) {
        batchService.getAccessibleBatch(batchId, loggedInUserId, role);
        return remarkRepository.findByBatchIdOrderByRemarkDateDesc(batchId).stream()
                .map(this::toResponse)
                .toList();
    }

    private RemarkResponse toResponse(Remark remark) {
        return RemarkResponse.builder()
                .id(remark.getId())
                .batchId(remark.getBatch().getId())
                .remarkDate(remark.getRemarkDate())
                .note(remark.getNote())
                .createdByUserId(remark.getCreatedByUserId())
                .createdByName(remark.getCreatedByName() != null ? remark.getCreatedByName() : "Farmer")
                .createdByRole(remark.getCreatedByRole() != null ? remark.getCreatedByRole() : Role.FARMER.name())
                .build();
    }
}
