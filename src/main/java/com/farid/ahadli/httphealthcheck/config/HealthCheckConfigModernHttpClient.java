package com.farid.ahadli.httphealthcheck.config;

import java.io.IOException;
import org.apache.hc.client5.http.HttpRequestRetryStrategy;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.io.HttpClientConnectionManager;
import org.apache.hc.core5.http.HttpRequest;
import org.apache.hc.core5.http.HttpResponse;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class HealthCheckConfigModernHttpClient {
  @Bean
  public RestClient restClient(
      RestClient.Builder builder,
      @Value("${http-health-check.response-timeout}") Long responseTimeout,
      @Value("${http-health-check.connect-timeout}") Long connectTimeout,
      @Value("${http-health-check.retry-interval}") Long retryInterval,
      @Value("${http-health-check.retry-count}") Integer retryCount) {

    ConnectionConfig connectionConfig =
        ConnectionConfig.custom().setConnectTimeout(Timeout.ofSeconds(connectTimeout)).build();

    HttpClientConnectionManager connectionManager =
        PoolingHttpClientConnectionManagerBuilder.create()
            .setDefaultConnectionConfig(connectionConfig)
            .setMaxConnPerRoute(100)
            .setMaxConnTotal(100)
            .build();

    HttpRequestRetryStrategy retryStrategy =
        new HttpRequestRetryStrategy() {
          @Override
          public boolean retryRequest(
              HttpRequest request, IOException exception, int execCount, HttpContext context) {
            // This catches ALL IOExceptions (Connect, Socket, etc.)
            return execCount <= retryCount;
          }

          @Override
          public boolean retryRequest(HttpResponse response, int execCount, HttpContext context) {
            // Also retry on server errors if you want
            int status = response.getCode();

            return execCount <= retryCount && (HttpStatusCode.valueOf(status).isError());
          }

          @Override
          public TimeValue getRetryInterval(
              HttpRequest request, IOException exception, int execCount, HttpContext context) {
            return TimeValue.ofSeconds(retryInterval);
          }

          @Override
          public TimeValue getRetryInterval(
              HttpResponse httpResponse, int i, HttpContext httpContext) {
            return TimeValue.ofSeconds(retryInterval);
          }
        };

    CloseableHttpClient httpClient =
        HttpClients.custom()
            .setConnectionManager(connectionManager)
            .setDefaultRequestConfig(
                RequestConfig.custom()
                    .setResponseTimeout(Timeout.ofSeconds(responseTimeout))
                    .build())
            .setRetryStrategy(retryStrategy)
            .build();

    HttpComponentsClientHttpRequestFactory factory =
        new HttpComponentsClientHttpRequestFactory(httpClient);

    return builder.requestFactory(factory).build();
  }
}
