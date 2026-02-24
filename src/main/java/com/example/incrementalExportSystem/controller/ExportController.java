package com.example.incrementalExportSystem.controller;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.incrementalExportSystem.dto.ExportResponse;
import com.example.incrementalExportSystem.entity.Watermark;
import com.example.incrementalExportSystem.repository.WatermarkRepository;
import com.example.incrementalExportSystem.service.ExportService;

@RestController
@RequestMapping("/exports")
public class ExportController {

    private final ExportService exportService;
    private final WatermarkRepository watermarkRepository;

    public ExportController(ExportService exportService, WatermarkRepository watermarkRepository) {
        this.exportService = exportService;
        this.watermarkRepository = watermarkRepository;
    }

    @PostMapping("/full")
    public ResponseEntity<ExportResponse> triggerFullExport(
            @RequestHeader(value = "X-Consumer-ID", required = true) String consumerId) {
        String jobId = UUID.randomUUID().toString();
        String timestamp = ZonedDateTime.now(ZoneId.of("UTC")).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String filename = "full_" + consumerId + "_" + timestamp + ".csv";

        exportService.processFullExportAsync(jobId, consumerId, filename);

        ExportResponse response = new ExportResponse(jobId, "started", "full", filename);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/incremental")
    public ResponseEntity<ExportResponse> triggerIncrementalExport(
            @RequestHeader(value = "X-Consumer-ID", required = true) String consumerId) {
        String jobId = UUID.randomUUID().toString();
        String timestamp = ZonedDateTime.now(ZoneId.of("UTC")).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String filename = "incremental_" + consumerId + "_" + timestamp + ".csv";

        exportService.processIncrementalExportAsync(jobId, consumerId, filename);

        ExportResponse response = new ExportResponse(jobId, "started", "incremental", filename);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/delta")
    public ResponseEntity<ExportResponse> triggerDeltaExport(
            @RequestHeader(value = "X-Consumer-ID", required = true) String consumerId) {
        String jobId = UUID.randomUUID().toString();
        String timestamp = ZonedDateTime.now(ZoneId.of("UTC")).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String filename = "delta_" + consumerId + "_" + timestamp + ".csv";

        exportService.processDeltaExportAsync(jobId, consumerId, filename);

        ExportResponse response = new ExportResponse(jobId, "started", "delta", filename);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/watermark")
    public ResponseEntity<?> getWatermark(@RequestHeader(value = "X-Consumer-ID", required = true) String consumerId) {
        Optional<Watermark> wmOpt = watermarkRepository.findByConsumerId(consumerId);

        if (wmOpt.isPresent()) {
            return ResponseEntity.ok(Map.of(
                    "consumerId", consumerId,
                    "lastExportedAt", wmOpt.get().getLastExportedAt().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Watermark not found for the given consumer"));
        }
    }
}
