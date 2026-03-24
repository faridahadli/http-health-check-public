package com.farid.ahadli.httphealthcheck.dto.response;

import com.farid.ahadli.httphealthcheck.ExtendedHttpStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

@JsonPropertyOrder({"apiName", "extendedHttpStatus", "count"})
public class HealthRecordSummaryDTO {
  @JsonProperty("API Name")
  public final String apiName;

  @JsonUnwrapped public final ExtendedHttpStatus extendedHttpStatus;

  public final Long count;

  public HealthRecordSummaryDTO(String apiName, ExtendedHttpStatus extendedHttpStatus, Long count) {
    this.apiName = apiName;
    this.extendedHttpStatus = extendedHttpStatus;
    this.count = count;
  }
}
