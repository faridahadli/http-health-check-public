package com.farid.ahadli.httphealthcheck.controller;

import com.farid.ahadli.httphealthcheck.service.ExportToCSVService;
import com.farid.ahadli.httphealthcheck.service.FileUploadService;
import com.farid.ahadli.httphealthcheck.service.HttpSchedulerService;
import com.farid.ahadli.httphealthcheck.service.SchedulerJob;
import com.farid.ahadli.httphealthcheck.utility.EmailUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class HttpHealthCheckController {

  HttpSchedulerService httpSchedulerService;
  EmailUtil emailUtil;
  AtomicBoolean hasStarted = new AtomicBoolean(false);
  ExportToCSVService exportToCSVService;
  FileUploadService fileUploadService;
  SchedulerJob schedulerJob;

  public HttpHealthCheckController(
      HttpSchedulerService httpSchedulerService,
      EmailUtil emailUtil,
      ExportToCSVService exportToCSVService,
      FileUploadService fileUploadService,
      SchedulerJob schedulerJob) {
    this.httpSchedulerService = httpSchedulerService;
    this.emailUtil = emailUtil;
    this.exportToCSVService = exportToCSVService;
    this.fileUploadService = fileUploadService;
    this.schedulerJob = schedulerJob;
  }

  @PostMapping("/start")
  public ResponseEntity<String> start() {
    if (hasStarted.get()) {
      return ResponseEntity.badRequest()
          .body("There are scheduled tasks in progress, please stop them first");
    }
    httpSchedulerService.runCheck();
    hasStarted.set(true);
    return ResponseEntity.ok().body("Starting tasks");
  }

  @PostMapping("/stop")
  public ResponseEntity<String> stop() {
    if (!hasStarted.get()) {
      return ResponseEntity.badRequest()
          .body("There are no scheduled tasks in progress, please start them first");
    }
    httpSchedulerService.stopExecutor();
    hasStarted.set(false);
    return ResponseEntity.ok().body("Stopping tasks");
  }

  @GetMapping("/download/database")
  public ResponseEntity<?> downloadDatabase() throws IOException {
    File file = exportToCSVService.downloadDatabase();
    Path path = file.toPath().toAbsolutePath();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=\"database.csv\"")
        .body(
            new FileSystemResource(file) {
              @Override
              public InputStream getInputStream() throws IOException {
                return new FileInputStream(file) {
                  @Override
                  public void close() throws IOException {
                    super.close();
                    Files.deleteIfExists(file.toPath()); // Safe deletion
                  }
                };
              }
            });
  }

  @GetMapping("/download/summary-stats")
  public ResponseEntity<?> downloadSummaryStats() throws IOException {
    File file = exportToCSVService.downloadSummaryStats();
    Path path = file.toPath().toAbsolutePath();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=\"summary.csv\"")
        .body(
            new FileSystemResource(file) {
              @Override
              public InputStream getInputStream() throws IOException {
                return new FileInputStream(file) {
                  @Override
                  public void close() throws IOException {
                    super.close();
                    Files.deleteIfExists(file.toPath()); // Safe deletion
                  }
                };
              }
            });
  }

  @PostMapping("/upload/api-list")
  public ResponseEntity<String> uploadApiList(
      @RequestParam("file") MultipartFile file, @RequestParam("empty") Boolean ifEmpty)
      throws IOException {
    fileUploadService.parseApiList(file, ifEmpty);
    return ResponseEntity.ok().body("success");
  }

  @DeleteMapping("/delete/database")
  public ResponseEntity<String> purgeDatabase() {
    schedulerJob.purgeDb();
    return ResponseEntity.ok("Database purged");
  }
}
