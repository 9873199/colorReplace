package com.colorreplace.repository;

import com.colorreplace.entity.HistoryRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistoryRecordRepository extends JpaRepository<HistoryRecord, Long> {

    List<HistoryRecord> findTop10ByOrderByCreatedAtDesc();

    @Query("SELECT h FROM HistoryRecord h ORDER BY h.createdAt DESC")
    Page<HistoryRecord> findAllOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT COUNT(h) FROM HistoryRecord h")
    long countAll();
}
