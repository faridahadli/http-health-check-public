package com.farid.ahadli.httphealthcheck.service;

import com.farid.ahadli.httphealthcheck.ExtendedHttpStatus;
import com.farid.ahadli.httphealthcheck.entity.HealthRecord;
import com.farid.ahadli.httphealthcheck.repository.HealthRecordRepository;
import com.farid.ahadli.httphealthcheck.utility.RestUtil;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class SchedulerJob {

  HealthRecordRepository healthRecordRepository;
  RestUtil restUtil;

  @Transactional
  public void job(String url, Long interval) {
    Instant sentTime = Instant.now();
    ExtendedHttpStatus statusCode = restUtil.getStatusCode(url);
    Instant responseTime = Instant.now();
    HealthRecord healthRecord = new HealthRecord();
    healthRecord.setApiName(url);
    healthRecord.setExtendedHttpStatus(statusCode);
    healthRecord.setResponseTime(responseTime);
    healthRecord.setExecutionTime(sentTime);
    healthRecord.setPeriodMinutes(interval);
    healthRecord.setMillis(Duration.between(sentTime, responseTime).toMillis());
    healthRecordRepository.save(healthRecord);
  }

  @Transactional
  public void cleanDb(Long ago) {
    Instant weekAgo = Instant.now().minus(ago, ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS);
    healthRecordRepository.DeleteOlderThan(weekAgo);
  }

  @Transactional
  public void purgeDb() {
    healthRecordRepository.deleteAll();
  }
}
