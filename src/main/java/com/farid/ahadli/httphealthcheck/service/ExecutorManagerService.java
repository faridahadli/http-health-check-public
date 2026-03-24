package com.farid.ahadli.httphealthcheck.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Getter
public class ExecutorManagerService {

  ScheduledExecutorService scheduledExecutorService;

  AtomicBoolean ifExecutorExists = new AtomicBoolean(false);

  Integer nThread;

  public ExecutorManagerService(@Value("${http-health-check.n-threads}") Integer nThread) {
    this.nThread = nThread;
  }

  public void createExecutor() {
    if (ifExecutorExists.get()) return;
    ThreadFactory threadFactory = Thread.ofVirtual().name("health-check-thread-", 1).factory();
    scheduledExecutorService = Executors.newScheduledThreadPool(nThread, threadFactory);
    ifExecutorExists.set(true);
  }

  public void stopExecutor() {
    if (!ifExecutorExists.get()) return;
    scheduledExecutorService.shutdown();
    try {
      if (!scheduledExecutorService.awaitTermination(1, TimeUnit.MINUTES)) {
        scheduledExecutorService.shutdownNow();
      }
    } catch (InterruptedException e) {
      scheduledExecutorService.shutdownNow();
    }
    ifExecutorExists.set(false);
  }

  @PostConstruct
  void initialize() {
    createExecutor();
  }

  @PreDestroy
  void cleanUp() {
    stopExecutor();
  }
}
