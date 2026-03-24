package com.farid.ahadli.httphealthcheck.utility;

import com.farid.ahadli.httphealthcheck.ExtendedHttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RestUtil {

  RestClient restClient;
  String baseUrl;

  public RestUtil(
      @Autowired RestClient restClient, @Value("${http-health-check.base-url}") String baseUrl) {
    this.restClient = restClient;
    this.baseUrl = baseUrl;
  }

  public ExtendedHttpStatus getStatusCode(String uri) {
    uri = baseUrl + uri;
    System.out.println(uri);
    HttpStatusCode statusCode =
        restClient.get().uri(uri).exchange((request, response) -> response.getStatusCode());
    return new ExtendedHttpStatus(statusCode);
  }
}
