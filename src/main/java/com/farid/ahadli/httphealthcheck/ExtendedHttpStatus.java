package com.farid.ahadli.httphealthcheck;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;

@Embeddable
@Getter
@Setter
public class ExtendedHttpStatus {

  @JsonProperty("Status")
  String source;

  @Override
  public String toString() {
    return "ExtendedHttpStatus{" + "source='" + source + '\'' + '}';
  }

  public ExtendedHttpStatus(HttpStatusCode httpStatusCode) {
    source = httpStatusCode.toString();
  }

  public ExtendedHttpStatus(ResourceAccessException exception) {
    source = exception.getCause().getClass().getSimpleName();
  }

  public ExtendedHttpStatus() {}
}
