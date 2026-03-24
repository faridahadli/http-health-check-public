package com.farid.ahadli.httphealthcheck.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;

@Component
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class ApiMap {
  Map<String, Integer> api = new HashMap<>();

  public void parseApiList(BufferedReader br, Boolean ifEmpty) throws IOException {
    String line;
    if (ifEmpty) api.clear();
    while ((line = br.readLine()) != null) {
      String[] apiArr = line.strip().split("\\s+");
      api.put(apiArr[0], Integer.valueOf(apiArr[1]));
    }
  }

  public Map<String, Integer> getApiMap() {
    return api;
  }
}
