package com.example.incrementalExportSystem.controller;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.incrementalExportSystem.service.ExportService;
import com.example.incrementalExportSystem.repository.WatermarkRepository;
import com.example.incrementalExportSystem.entity.Watermark;

import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

@WebMvcTest(ExportController.class)
public class ExportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExportService exportService;

    @MockBean
    private WatermarkRepository watermarkRepository;

    @Test
    public void testTriggerFullExport() throws Exception {
        mockMvc.perform(post("/exports/full").header("X-Consumer-ID", "test-consumer"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").exists())
                .andExpect(jsonPath("$.status").value("started"))
                .andExpect(jsonPath("$.exportType").value("full"))
                .andExpect(jsonPath("$.outputFilename").exists());

        Mockito.verify(exportService).processFullExportAsync(anyString(), eq("test-consumer"), anyString());
    }

    @Test
    public void testTriggerIncrementalExport() throws Exception {
        mockMvc.perform(post("/exports/incremental").header("X-Consumer-ID", "test-consumer"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").exists())
                .andExpect(jsonPath("$.status").value("started"))
                .andExpect(jsonPath("$.exportType").value("incremental"))
                .andExpect(jsonPath("$.outputFilename").exists());

        Mockito.verify(exportService).processIncrementalExportAsync(anyString(), eq("test-consumer"), anyString());
    }

    @Test
    public void testTriggerDeltaExport() throws Exception {
        mockMvc.perform(post("/exports/delta").header("X-Consumer-ID", "test-consumer"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").exists())
                .andExpect(jsonPath("$.status").value("started"))
                .andExpect(jsonPath("$.exportType").value("delta"))
                .andExpect(jsonPath("$.outputFilename").exists());

        Mockito.verify(exportService).processDeltaExportAsync(anyString(), eq("test-consumer"), anyString());
    }

    @Test
    public void testGetWatermarkFound() throws Exception {
        Watermark wm = new Watermark();
        wm.setConsumerId("test-consumer");
        wm.setLastExportedAt(ZonedDateTime.now(ZoneId.of("UTC")));
        Mockito.when(watermarkRepository.findByConsumerId("test-consumer")).thenReturn(Optional.of(wm));

        mockMvc.perform(get("/exports/watermark").header("X-Consumer-ID", "test-consumer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consumerId").value("test-consumer"))
                .andExpect(jsonPath("$.lastExportedAt").exists());
    }

    @Test
    public void testGetWatermarkNotFound() throws Exception {
        Mockito.when(watermarkRepository.findByConsumerId("unknown-consumer")).thenReturn(Optional.empty());

        mockMvc.perform(get("/exports/watermark").header("X-Consumer-ID", "unknown-consumer"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }
}
