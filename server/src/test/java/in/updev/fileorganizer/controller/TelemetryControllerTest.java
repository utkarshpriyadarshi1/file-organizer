package in.updev.fileorganizer.controller;

import in.updev.fileorganizer.services.TelemetryService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TelemetryControllerTest {

    @Test
    void returnsHealthMatrixPayload() throws Exception {
        TelemetryService telemetryService = Mockito.mock(TelemetryService.class);
        Mockito.when(telemetryService.getHealthMatrix()).thenReturn(Map.of(
                "overallStatus", "HEALTHY",
                "uptimeSeconds", 42,
                "jvm", Map.of("heapUsedMb", 128, "heapMaxMb", 1024, "heapUsagePercent", 12.5, "availableProcessors", 8),
                "matrix", List.of(
                        Map.of("id", "database", "name", "SQLite Persistence Engine", "status", "HEALTHY"),
                        Map.of("id", "writeQueue", "name", "Serialized Write Queue", "status", "HEALTHY")
                )
        ));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new TelemetryController(telemetryService))
                .build();

        mockMvc.perform(get("/api/telemetry/health-matrix").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.overallStatus").value("HEALTHY"))
                .andExpect(jsonPath("$.uptimeSeconds").value(42))
                .andExpect(jsonPath("$.matrix.length()").value(2))
                .andExpect(jsonPath("$.matrix[0].id").value("database"));
    }
}
