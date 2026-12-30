package com.poultry.operations.repository;

import com.poultry.operations.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    List<Sale> findByBatchIdOrderBySaleDateAsc(Long batchId);

    List<Sale> findByBatchIdInOrderByBatchIdAscSaleDateAsc(Collection<Long> batchIds);

    @Query("SELECT COALESCE(SUM(s.birdsSold), 0) FROM Sale s WHERE s.batch.id = :batchId")
    int sumBirdsSoldByBatchId(@Param("batchId") Long batchId);
}
