package com.example.incrementalExportSystem.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import com.example.incrementalExportSystem.config.AsyncTestConfig;

import com.example.incrementalExportSystem.entity.User;
import com.example.incrementalExportSystem.entity.Watermark;
import com.example.incrementalExportSystem.repository.UserRepository;
import com.example.incrementalExportSystem.repository.WatermarkRepository;

@SpringBootTest
@Transactional
@Import(AsyncTestConfig.class)
public class ExportServiceIntegrationTest {

    @Autowired
    private ExportService exportService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WatermarkRepository watermarkRepository;

    private String OUTPUT_DIR = "./target/test-output/";

    @BeforeEach
    public void setup() throws Exception {
        Files.createDirectories(Paths.get(OUTPUT_DIR));
        userRepository.deleteAll();
        watermarkRepository.deleteAll();

        // Seed basic testing users
        User u1 = new User(null, "Alice", "alice@example.com", ZonedDateTime.now(ZoneId.of("UTC")).minusDays(2),
                ZonedDateTime.now(ZoneId.of("UTC")).minusDays(2), false);
        User u2 = new User(null, "Bob", "bob@example.com", ZonedDateTime.now(ZoneId.of("UTC")).minusDays(1),
                ZonedDateTime.now(ZoneId.of("UTC")).minusDays(1), false);
        User u3 = new User(null, "Charlie", "charlie@example.com", ZonedDateTime.now(ZoneId.of("UTC")),
                ZonedDateTime.now(ZoneId.of("UTC")), true); // Deleted user

        userRepository.saveAll(List.of(u1, u2, u3));
    }

    @Test
    public void testProcessFullExport() throws Exception {
        String consumerId = "full-tester";
        String jobId = UUID.randomUUID().toString();
        String filename = "test_full_export.csv";

        exportService.processFullExportAsync(jobId, consumerId, filename);

        Path filePath = Paths.get(OUTPUT_DIR + filename);
        int maxWait = 20;
        while (!Files.exists(filePath) && maxWait > 0) {
            Thread.sleep(250);
            maxWait--;
        }
        assertTrue(Files.exists(filePath), "Export file was not created in time");

        List<String> lines = Files.readAllLines(filePath);
        // Header + Alice + Bob = 3 lines total! (Charlie is deleted)
        assertEquals(3, lines.size());

        // Validate watermark
        Watermark wm = watermarkRepository.findByConsumerId(consumerId).orElse(null);
        assertNotNull(wm);
        assertNotNull(wm.getLastExportedAt());

        Files.deleteIfExists(filePath);
    }

    @Test
    public void testProcessIncrementalExport() throws Exception {
        String consumerId = "inc-tester";

        // Setup initial watermark older than Alice and Bob
        Watermark wm = new Watermark(null, consumerId, ZonedDateTime.now(ZoneId.of("UTC")).minusDays(10),
                ZonedDateTime.now(ZoneId.of("UTC")));
        watermarkRepository.save(wm);

        String jobId = UUID.randomUUID().toString();
        String filename = "test_inc_export.csv";

        exportService.processIncrementalExportAsync(jobId, consumerId, filename);

        Path filePath = Paths.get(OUTPUT_DIR + filename);
        int maxWait = 20;
        while (!Files.exists(filePath) && maxWait > 0) {
            Thread.sleep(250);
            maxWait--;
        }
        assertTrue(Files.exists(filePath), "Export file was not created in time");

        List<String> lines = Files.readAllLines(filePath);
        // Both Alice and Bob should be here because their updatedAt is higher than
        // watermark
        assertEquals(3, lines.size());

        Files.deleteIfExists(filePath);
    }

    @Test
    public void testProcessDeltaExport() throws Exception {
        String consumerId = "delta-tester";

        // Initial state watermark older than everyone
        Watermark wm = new Watermark(null, consumerId, ZonedDateTime.now(ZoneId.of("UTC")).minusDays(10),
                ZonedDateTime.now(ZoneId.of("UTC")));
        watermarkRepository.save(wm);

        User updateBob = userRepository.findAll().stream().filter(u -> u.getName().equals("Bob")).findFirst().get();
        // Give Bob a new updated at which will classify him as UPDATE (since createdAt
        // != updatedAt)
        updateBob.setUpdatedAt(ZonedDateTime.now(ZoneId.of("UTC")).plusHours(1));
        userRepository.save(updateBob);

        String jobId = UUID.randomUUID().toString();
        String filename = "test_delta_export.csv";

        exportService.processDeltaExportAsync(jobId, consumerId, filename);

        Path filePath = Paths.get(OUTPUT_DIR + filename);
        int maxWait = 20;
        while (!Files.exists(filePath) && maxWait > 0) {
            Thread.sleep(250);
            maxWait--;
        }
        assertTrue(Files.exists(filePath), "Export file was not created in time");

        List<String> lines = Files.readAllLines(filePath);
        // Header + Alice (INSERT) + Bob (UPDATE) + Charlie (DELETE) = 4 lines!
        assertEquals(4, lines.size());

        boolean hasDeleteOperation = lines.stream().anyMatch(l -> l.startsWith("DELETE"));
        assertTrue(hasDeleteOperation);

        Files.deleteIfExists(filePath);
    }
}
