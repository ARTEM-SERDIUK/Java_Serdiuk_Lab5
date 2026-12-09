package ua.kpi.comsys.polyglot;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;
import ua.kpi.comsys.polyglot.java.LogChunkRequest;
import ua.kpi.comsys.polyglot.kotlin.ServerLogExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ServerTelemetryProcessor;

import static org.junit.jupiter.api.Assertions.*;

class PolyglotInteropTest {

    @Test
    void shouldValidateLogChunkRequestBoundaries() {
        assertThrows(NullPointerException.class, () -> new LogChunkRequest(null, 0, 2));
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("   ", 0, 2));
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("SRV-01", -1, 2));
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("SRV-01", 3, 2));
    }

    @Test
    void shouldInvokeKotlinExtensionFromJava() {
        var repo = new JavaServerLogRepository();
        assertEquals("=== CLUSTER: EU-WEST-COMSYS ===", ServerLogExtensionsKt.clusterBadge(repo));
    }

    @Test
    @Timeout(value = 3, unit = TimeUnit.SECONDS)
    void shouldAnalyzeServerLogsInParallelAndHandleNullChunks() throws IOException {
        var repo = new JavaServerLogRepository();
        try (var processor = new ServerTelemetryProcessor(repo)) {
            LogAnalysisReport fullReport = processor.analyzeLogsAsync("SRV-EU-01").join();
            assertEquals("SRV-EU-01", fullReport.serverId());
            assertEquals(4, fullReport.totalErrors());
            assertEquals(5, fullReport.totalWarnings());
            assertTrue(fullReport.durationMs() < 600, "Expected parallel execution, took: " + fullReport.durationMs());

            LogAnalysisReport sparseReport = processor.analyzeLogsAsync("SRV-EU-02").join();
            assertEquals(1, sparseReport.totalErrors());
            assertEquals(1, sparseReport.totalWarnings());

            LogAnalysisReport unknownReport = processor.analyzeLogsAsync("SRV-UNKNOWN", 0, 2).join();
            assertEquals(0, unknownReport.totalErrors());
            assertEquals(0, unknownReport.totalWarnings());
        }
    }

    @Test
    void shouldThrowCheckedIOExceptionForBlankServerId() {
        var repo = new JavaServerLogRepository();
        try (var processor = new ServerTelemetryProcessor(repo)) {
            assertThrows(IOException.class, () -> processor.analyzeLogsAsync("  "));
        }
    }
}