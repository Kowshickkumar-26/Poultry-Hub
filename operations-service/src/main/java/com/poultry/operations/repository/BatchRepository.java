package com.poultry.operations.repository;

import com.poultry.operations.entity.Batch;
import com.poultry.operations.entity.BatchStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    @EntityGraph(attributePaths = {"farm"})
    Optional<Batch> findByBatchCode(String batchCode);

    @EntityGraph(attributePaths = {"farm"})
    List<Batch> findByFarmId(Long farmId);

    @EntityGraph(attributePaths = {"farm"})
    List<Batch> findByFarmerId(Long farmerId);

    // Used for the farmer's "active batch" dashboard view.
    @EntityGraph(attributePaths = {"farm"})
    List<Batch> findByFarmerIdAndStatus(Long farmerId, BatchStatus status);

    // Used for the farmer's "historical batches" comparison view.
    @EntityGraph(attributePaths = {"farm"})
    List<Batch> findByFarmerIdOrderByStartDateDesc(Long farmerId);

    // Used for CEO to view batches by status (ACTIVE or COMPLETED)
    @EntityGraph(attributePaths = {"farm"})
    List<Batch> findByStatus(BatchStatus status);

    @Override
    @EntityGraph(attributePaths = {"farm"})
    List<Batch> findAll();
}
