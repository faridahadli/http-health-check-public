package com.farid.ahadli.httphealthcheck.config;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class ExecutorConfig {

  @Bean
  public ScheduledExecutorService getExecutor(
      @Value("${http-health-check.n-threads}") int nThread) {
    ThreadFactory threadFactory = Thread.ofVirtual().name("health-check-thread-", 1).factory();
    return Executors.newScheduledThreadPool(nThread, threadFactory);
  }
}
