package com.poultry.operations.repository;

import com.poultry.operations.entity.FeedStock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FeedStockRepository extends JpaRepository<FeedStock, Long> {

    // One row per batch -- this is the lookup you'll call constantly
    Optional<FeedStock> findByBatchId(Long batchId);

    List<FeedStock> findByBatchIdIn(Collection<Long> batchIds);
}
