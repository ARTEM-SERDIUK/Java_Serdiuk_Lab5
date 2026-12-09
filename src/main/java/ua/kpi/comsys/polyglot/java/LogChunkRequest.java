package ua.kpi.comsys.polyglot.java;

import java.util.Objects;

public record LogChunkRequest(String serverId, int startChunk, int endChunk) {
    public LogChunkRequest {
        Objects.requireNonNull(serverId, "Server ID required");
        if (serverId.isBlank()) {
            throw new IllegalArgumentException("Server ID must not be blank");
        }
        if (startChunk < 0 || endChunk < startChunk) {
            throw new IllegalArgumentException("Invalid chunk boundaries");
        }
    }
}