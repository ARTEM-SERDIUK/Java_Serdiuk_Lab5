package ua.kpi.comsys.polyglot.java;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

public class JavaServerLogRepository {

    private final Map<String, Map<Integer, String>> serverLogs;

    public JavaServerLogRepository() {
        this.serverLogs = Map.of(
                "SRV-EU-01", Map.of(
                        0, "INFO Service booted\nWARN Cache miss on node-1\nERROR Connection timeout to DB",
                        1, "INFO Healthcheck OK\nWARN High memory usage 84%\nWARN Slow query detected",
                        2, "ERROR OutOfMemoryError in worker-3\nERROR Failed to commit transaction\nINFO Recovery started",
                        3, "INFO Sync completed\nWARN Retry attempt 1",
                        4, "INFO Metrics flushed\nERROR Socket closed unexpectedly",
                        5, "INFO Shutdown hook registered\nWARN Unclosed stream detected"
                ),
                "SRV-EU-02", Map.of(
                        0, "INFO Node initialized\nWARN Latency spike 310ms",
                        1, "INFO Replication active\nERROR Checksum mismatch on block 42",
                        2, "INFO Backup finished"
                )
        );
    }

    public @Nullable String fetchLogChunk(String serverId, int chunkIndex) {
        Objects.requireNonNull(serverId, "Server ID must not be null");
        if (chunkIndex < 0) {
            throw new IllegalArgumentException("Chunk index must be non-negative");
        }

        try {
            long delayMs = ThreadLocalRandom.current().nextLong(150L, 251L);
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while fetching log chunk", e);
        }

        Map<Integer, String> chunks = serverLogs.get(serverId);
        if (chunks == null) {
            return null;
        }
        return chunks.get(chunkIndex);
    }

    public String getClusterRegion() {
        return "EU-WEST-COMSYS";
    }
}