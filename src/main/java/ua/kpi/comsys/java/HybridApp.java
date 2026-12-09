package ua.kpi.comsys.java;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;
import ua.kpi.comsys.polyglot.kotlin.ServerLogExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ServerTelemetryProcessor;

public class HybridApp {

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaServerLogRepository();

        String badge = ServerLogExtensionsKt.clusterBadge(repo);
        System.out.println("Extension Result: " + badge);

        try (var service = ServerTelemetryProcessor.withDefaultRepository()) {
            CompletableFuture<LogAnalysisReport> future = service.analyzeLogsAsync("SRV-EU-01");
            var result = future.join();
            System.out.println("Processed result: " + result);

            var partialResult = service.analyzeLogsAsync("SRV-EU-02", 0, 2).join();
            System.out.println("Partial result (with missing chunk): " + partialResult);
        } catch (IOException e) {
            System.err.println("Failed to process server logs: " + e.getMessage());
        }
    }
}