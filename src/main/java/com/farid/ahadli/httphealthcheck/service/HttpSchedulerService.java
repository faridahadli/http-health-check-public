package com.farid.ahadli.httphealthcheck.service;

import com.farid.ahadli.httphealthcheck.model.ApiMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Getter
public class HttpSchedulerService {

  ApiMap apiMap;
  SchedulerJob schedulerJob;
  ExecutorManagerService executorManagerService;
  ScheduledExecutorService scheduler;
  Long dbCleanupInterval;

  public HttpSchedulerService(
      ApiMap apiMap,
      SchedulerJob schedulerJob,
      ExecutorManagerService executorManagerService,
      @Value("${http-health-check.database-cleanup}") Long dbCleanupInterval) {
    this.apiMap = apiMap;
    this.schedulerJob = schedulerJob;
    this.executorManagerService = executorManagerService;
    this.scheduler = executorManagerService.getScheduledExecutorService();
    this.dbCleanupInterval = dbCleanupInterval;
  }

  public void runCheck() {
    checkIfExecutorExists();
    apiMap.getApiMap().entrySet().stream()
        .forEach(
            entry -> {
              String url = entry.getKey();
              Integer interval = entry.getValue();

              scheduler.scheduleAtFixedRate(
                  () -> {
                    schedulerJob.job(url, (long) interval);
                  },
                  0,
                  (long) interval,
                  TimeUnit.MINUTES);
            });
  }

  public void stopExecutor() {
    executorManagerService.stopExecutor();
  }

  private void checkIfExecutorExists() {
    if (!executorManagerService.getIfExecutorExists().get()) {
      executorManagerService.createExecutor();
      this.scheduler = executorManagerService.getScheduledExecutorService();
    }
  }

  public void runDbCleanUp() {
    scheduler.scheduleAtFixedRate(
        () -> schedulerJob.cleanDb(dbCleanupInterval),
        dbCleanupInterval,
        dbCleanupInterval,
        TimeUnit.DAYS);
  }
}
