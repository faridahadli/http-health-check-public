package com.farid.ahadli.httphealthcheck.service;

import com.farid.ahadli.httphealthcheck.model.ApiMap;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileUploadService {

  ApiMap apiMap;

  public FileUploadService(ApiMap apiMap) {
    this.apiMap = apiMap;
  }

  public void parseApiList(MultipartFile file, Boolean ifEmpty) throws IOException {
    BufferedReader bufferedReader =
        new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
    apiMap.parseApiList(bufferedReader, ifEmpty);
  }
}
