package com.example.incrementalExportSystem.service;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.incrementalExportSystem.entity.User;
import com.example.incrementalExportSystem.entity.Watermark;
import com.example.incrementalExportSystem.repository.UserRepository;
import com.example.incrementalExportSystem.repository.WatermarkRepository;

@Service
public class ExportService {

    private static final Logger logger = LoggerFactory.getLogger(ExportService.class);
    private final String outputDir;

    private final UserRepository userRepository;
    private final WatermarkRepository watermarkRepository;

    public ExportService(UserRepository userRepository, WatermarkRepository watermarkRepository,
            @org.springframework.beans.factory.annotation.Value("${export.output.dir:./output/}") String outputDir) {
        this.userRepository = userRepository;
        this.watermarkRepository = watermarkRepository;
        this.outputDir = outputDir;
        try {
            Files.createDirectories(Paths.get(this.outputDir));
        } catch (Exception e) {
            logger.error("Failed to create output directory!", e);
        }
    }

    // Resolves fileName safely within outputDir; throws if path escapes the directory
    private Path resolveOutputPath(String fileName) throws Exception {
        Path base = Paths.get(this.outputDir).toAbsolutePath().normalize();
        Path resolved = base.resolve(fileName).normalize();
        if (!resolved.startsWith(base)) {
            throw new SecurityException("Path traversal detected in fileName: " + fileName);
        }
        return resolved;
    }

    // Strip newlines/carriage-returns to neutralise log injection
    private String sanitizeForLog(String value) {
        if (value == null) return "";
        return value.replaceAll("[\\r\\n]", "_");
    }

    @Async
    @Transactional
    public void processFullExportAsync(String jobId, String consumerId, String fileName) {
        logger.info(
                "{\"event\": \"Export job started\", \"jobId\": \"{}\", \"consumerId\": \"{}\", \"exportType\": \"full\"}",
                sanitizeForLog(jobId), sanitizeForLog(consumerId));
        long startTime = System.currentTimeMillis();

        try {
            Path filePath = resolveOutputPath(fileName);
            int rowsExported = 0;
            ZonedDateTime maxUpdatedAt = null;

            try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(filePath))) {
                writer.println("id,name,email,created_at,updated_at,is_deleted");

                try (Stream<User> users = userRepository.streamAllNonDeletedUsers()) {
                    for (User user : (Iterable<User>) users::iterator) {
                        writer.printf("%d,%s,%s,%s,%s,%b\n",
                                user.getId(), escapeCsv(user.getName()), escapeCsv(user.getEmail()),
                                formatZdt(user.getCreatedAt()), formatZdt(user.getUpdatedAt()), user.isDeleted());

                        rowsExported++;
                        if (maxUpdatedAt == null || user.getUpdatedAt().isAfter(maxUpdatedAt)) {
                            maxUpdatedAt = user.getUpdatedAt();
                        }
                    }
                }
            }

            if (maxUpdatedAt != null) {
                updateWatermark(consumerId, maxUpdatedAt);
            }

            long duration = System.currentTimeMillis() - startTime;
            logger.info(
                    "{\"event\": \"Export job completed\", \"jobId\": \"{}\", \"rowsExported\": {}, \"durationMs\": {}}",
                    sanitizeForLog(jobId), rowsExported, duration);
        } catch (Exception e) {
            logger.error("{\"event\": \"Export job failed\", \"jobId\": \"{}\", \"error\": \"{}\"}", sanitizeForLog(jobId),
                    e.getMessage(), e);
        }
    }

    @Async
    @Transactional
    public void processIncrementalExportAsync(String jobId, String consumerId, String fileName) {
        logger.info(
                "{\"event\": \"Export job started\", \"jobId\": \"{}\", \"consumerId\": \"{}\", \"exportType\": \"incremental\"}",
                sanitizeForLog(jobId), sanitizeForLog(consumerId));
        long startTime = System.currentTimeMillis();

        try {
            Watermark wm = getOrCreateWatermark(consumerId);
            ZonedDateTime lastExportedAt = wm.getLastExportedAt();

            Path filePath = resolveOutputPath(fileName);
            int rowsExported = 0;
            ZonedDateTime maxUpdatedAt = lastExportedAt;

            try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(filePath))) {
                writer.println("id,name,email,created_at,updated_at,is_deleted");

                try (Stream<User> users = userRepository.streamIncrementalUsers(lastExportedAt)) {
                    for (User user : (Iterable<User>) users::iterator) {
                        writer.printf("%d,%s,%s,%s,%s,%b\n",
                                user.getId(), escapeCsv(user.getName()), escapeCsv(user.getEmail()),
                                formatZdt(user.getCreatedAt()), formatZdt(user.getUpdatedAt()), user.isDeleted());

                        rowsExported++;
                        if (user.getUpdatedAt().isAfter(maxUpdatedAt)) {
                            maxUpdatedAt = user.getUpdatedAt();
                        }
                    }
                }
            }

            if (rowsExported > 0) {
                updateWatermark(consumerId, maxUpdatedAt);
            }

            long duration = System.currentTimeMillis() - startTime;
            logger.info(
                    "{\"event\": \"Export job completed\", \"jobId\": \"{}\", \"rowsExported\": {}, \"durationMs\": {}}",
                    sanitizeForLog(jobId), rowsExported, duration);
        } catch (Exception e) {
            logger.error("{\"event\": \"Export job failed\", \"jobId\": \"{}\", \"error\": \"{}\"}", sanitizeForLog(jobId),
                    e.getMessage(), e);
        }
    }

    @Async
    @Transactional
    public void processDeltaExportAsync(String jobId, String consumerId, String fileName) {
        logger.info(
                "{\"event\": \"Export job started\", \"jobId\": \"{}\", \"consumerId\": \"{}\", \"exportType\": \"delta\"}",
                sanitizeForLog(jobId), sanitizeForLog(consumerId));
        long startTime = System.currentTimeMillis();

        try {
            Watermark wm = getOrCreateWatermark(consumerId);
            ZonedDateTime lastExportedAt = wm.getLastExportedAt();

            Path filePath = resolveOutputPath(fileName);
            int rowsExported = 0;
            ZonedDateTime maxUpdatedAt = lastExportedAt;

            try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(filePath))) {
                writer.println("operation,id,name,email,created_at,updated_at,is_deleted");

                try (Stream<User> users = userRepository.streamDeltaUsers(lastExportedAt)) {
                    for (User user : (Iterable<User>) users::iterator) {
                        String operation;
                        if (user.isDeleted()) {
                            operation = "DELETE";
                        } else if (user.getCreatedAt().isEqual(user.getUpdatedAt())) {
                            operation = "INSERT";
                        } else {
                            operation = "UPDATE";
                        }

                        writer.printf("%s,%d,%s,%s,%s,%s,%b\n",
                                operation, user.getId(), escapeCsv(user.getName()), escapeCsv(user.getEmail()),
                                formatZdt(user.getCreatedAt()), formatZdt(user.getUpdatedAt()), user.isDeleted());

                        rowsExported++;
                        if (user.getUpdatedAt().isAfter(maxUpdatedAt)) {
                            maxUpdatedAt = user.getUpdatedAt();
                        }
                    }
                }
            }

            if (rowsExported > 0) {
                updateWatermark(consumerId, maxUpdatedAt);
            }

            long duration = System.currentTimeMillis() - startTime;
            logger.info(
                    "{\"event\": \"Export job completed\", \"jobId\": \"{}\", \"rowsExported\": {}, \"durationMs\": {}}",
                    sanitizeForLog(jobId), rowsExported, duration);
        } catch (Exception e) {
            logger.error("{\"event\": \"Export job failed\", \"jobId\": \"{}\", \"error\": \"{}\"}", sanitizeForLog(jobId),
                    e.getMessage(), e);
        }
    }

    private String formatZdt(ZonedDateTime zdt) {
        if (zdt == null)
            return "";
        return zdt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    private String escapeCsv(String value) {
        if (value == null)
            return "";
        // Neutralise CSV formula injection: prefix dangerous leading characters
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        value = value.replaceAll("\"", "\"\"");
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value + "\"";
        }
        return value;
    }

    private void updateWatermark(String consumerId, ZonedDateTime newWatermarkTime) {
        Watermark wm = watermarkRepository.findByConsumerId(consumerId).orElse(new Watermark());
        if (wm.getId() == null) {
            wm.setConsumerId(consumerId);
        }
        wm.setLastExportedAt(newWatermarkTime);
        wm.setUpdatedAt(ZonedDateTime.now(ZoneId.of("UTC")));
        watermarkRepository.save(wm);
    }

    private Watermark getOrCreateWatermark(String consumerId) {
        return watermarkRepository.findByConsumerId(consumerId).orElseGet(() -> {
            Watermark newWm = new Watermark();
            newWm.setConsumerId(consumerId);
            // Default to start of epoch for the first ever run
            newWm.setLastExportedAt(ZonedDateTime.of(1970, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC")));
            newWm.setUpdatedAt(ZonedDateTime.now(ZoneId.of("UTC")));
            return watermarkRepository.save(newWm);
        });
    }
}
