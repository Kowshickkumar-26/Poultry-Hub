package com.poultry.operations.repository;

import com.poultry.operations.entity.DailyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DailyRecordRepository extends JpaRepository<DailyRecord, Long> {

    List<DailyRecord> findByBatchIdOrderByRecordDateAsc(Long batchId);

    List<DailyRecord> findByBatchIdInOrderByBatchIdAscRecordDateAsc(Collection<Long> batchIds);

    Optional<DailyRecord> findByBatchIdAndRecordDate(Long batchId, LocalDate recordDate);

    // Most recent entry for a batch -- useful for computing the next day's
    // cumulative mortality / remaining birds without re-summing history.
    Optional<DailyRecord> findTopByBatchIdOrderByRecordDateDesc(Long batchId);

    @Query("SELECT COALESCE(SUM(r.mortality), 0) FROM DailyRecord r WHERE r.batch.id = :batchId")
    int sumMortalityByBatchId(@Param("batchId") Long batchId);
}
