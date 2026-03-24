package com.farid.ahadli.httphealthcheck.entity;

import com.farid.ahadli.httphealthcheck.ExtendedHttpStatus;
import com.fasterxml.jackson.annotation.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Entity
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Setter
@Getter
@ToString
@JsonPropertyOrder({
  "id",
  "apiName",
  "executionTime",
  "responseTime",
  "extendedHttpStatus",
  "millis",
  "periodMinutes"
})
public class HealthRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @JsonIgnore
  Long id;

  @JsonProperty("API Name")
  String apiName;

  @JsonProperty("Executed at")
  Instant executionTime;

  @JsonProperty("Responded at")
  Instant responseTime;

  @Embedded @JsonUnwrapped ExtendedHttpStatus extendedHttpStatus;

  @JsonProperty("Time Elapsed")
  Long millis;

  @JsonProperty("Ping Period in Minutes")
  Long periodMinutes;
}
