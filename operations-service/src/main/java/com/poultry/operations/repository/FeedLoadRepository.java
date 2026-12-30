package com.poultry.operations.repository;

import com.poultry.operations.entity.FeedLoad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedLoadRepository extends JpaRepository<FeedLoad, Long> {

    List<FeedLoad> findByBatchIdOrderByLoadDateAsc(Long batchId);
}
