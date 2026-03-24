package com.farid.ahadli.httphealthcheck.config;

import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public class HealthCheckConfig {

  @Bean
  public RestClient restClient(
      RestClient.Builder builder,
      @Value("${http-health-check.response-timeout}") Long responseTimeout,
      @Value("${http-health-check.connect-timeout}") Long connectTimeout) {

    RequestConfig requestConfig =
        RequestConfig.custom()
            .setConnectTimeout(Timeout.ofSeconds(connectTimeout)) // connect timeout
            .setResponseTimeout(Timeout.ofSeconds(responseTimeout)) // respnse timeout
            .build();

    CloseableHttpClient httpClient =
        HttpClients.custom().setDefaultRequestConfig(requestConfig).build();

    HttpComponentsClientHttpRequestFactory factory =
        new HttpComponentsClientHttpRequestFactory(httpClient);

    return builder.requestFactory(factory).build();
  }
}
