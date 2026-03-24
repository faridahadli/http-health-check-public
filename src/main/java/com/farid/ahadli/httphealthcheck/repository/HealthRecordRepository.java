package com.farid.ahadli.httphealthcheck.repository;

import com.farid.ahadli.httphealthcheck.dto.response.HealthRecordSummaryDTO;
import com.farid.ahadli.httphealthcheck.entity.HealthRecord;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface HealthRecordRepository extends JpaRepository<HealthRecord, Long> {

  @Modifying(clearAutomatically = true)
  @Query("DELETE FROM HealthRecord h WHERE h.executionTime < :time")
  void DeleteOlderThan(@Param("time") Instant time);

  @Query(
      "SELECT new com.farid.ahadli.httphealthcheck.dto.response.HealthRecordSummaryDTO(r.apiName, r.extendedHttpStatus, COUNT(r)) "
          + "FROM HealthRecord r GROUP BY r.apiName, r.extendedHttpStatus")
  List<HealthRecordSummaryDTO> getSummaryStats();

  void deleteAll();
}
