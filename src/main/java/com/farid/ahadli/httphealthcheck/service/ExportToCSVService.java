package com.farid.ahadli.httphealthcheck.service;

import com.farid.ahadli.httphealthcheck.dto.response.HealthRecordSummaryDTO;
import com.farid.ahadli.httphealthcheck.entity.HealthRecord;
import com.farid.ahadli.httphealthcheck.repository.HealthRecordRepository;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import java.io.File;
import java.io.IOException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ExportToCSVService {
  public final HealthRecordRepository healthRecordRepository;
  public final CsvMapper csvMapper = (CsvMapper) new CsvMapper().findAndRegisterModules();

  public ExportToCSVService(HealthRecordRepository healthRecordRepository) {
    this.healthRecordRepository = healthRecordRepository;
  }

  public File downloadDatabase() throws IOException {
    List<HealthRecord> allRecords = healthRecordRepository.findAll();
    CsvSchema schema = csvMapper.schemaFor(HealthRecord.class).withHeader();
    File temp = File.createTempFile("download-db", ".csv");
    csvMapper.writer(schema).writeValue(temp, allRecords);
    return temp;
  }

  public File downloadSummaryStats() throws IOException {
    List<HealthRecordSummaryDTO> summaryStats = healthRecordRepository.getSummaryStats();
    CsvSchema schema = csvMapper.schemaFor(HealthRecordSummaryDTO.class).withHeader();
    File temp = File.createTempFile("download-summary", ".csv");
    csvMapper.writer(schema).writeValue(temp, summaryStats);
    return temp;
  }
}
