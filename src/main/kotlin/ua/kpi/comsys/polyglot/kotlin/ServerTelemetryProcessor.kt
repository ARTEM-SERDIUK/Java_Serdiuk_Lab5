package ua.kpi.comsys.polyglot.kotlin

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository
import ua.kpi.comsys.polyglot.java.LogAnalysisReport
import ua.kpi.comsys.polyglot.java.LogChunkRequest

class ServerTelemetryProcessor(
    private val repository: JavaServerLogRepository
) : AutoCloseable {

    private val loomExecutor = Executors.newVirtualThreadPerTaskExecutor()
    private val LoomDispatcher = loomExecutor.asCoroutineDispatcher()

    suspend fun analyzeServerLogs(request: LogChunkRequest): LogAnalysisReport = coroutineScope {
        val startTime = System.currentTimeMillis()

        val chunkCounts = (request.startChunk()..request.endChunk()).map { chunkIndex ->
            async(LoomDispatcher) {
                val rawChunk: String = repository.fetchLogChunk(request.serverId(), chunkIndex) ?: ""
                val errorsCount = countOccurrences(rawChunk, "ERROR")
                val warningsCount = countOccurrences(rawChunk, "WARN")
                errorsCount to warningsCount
            }
        }.awaitAll()

        val totalErrors = chunkCounts.sumOf { it.first }
        val totalWarnings = chunkCounts.sumOf { it.second }

        LogAnalysisReport(
            request.serverId(),
            totalErrors,
            totalWarnings,
            System.currentTimeMillis() - startTime
        )
    }

    @JvmOverloads
    @Throws(IOException::class)
    fun analyzeLogsAsync(
        serverId: String,
        startChunk: Int = 0,
        endChunk: Int = 5
    ): CompletableFuture<LogAnalysisReport> {
        if (serverId.isBlank()) {
            throw IOException("Server ID must not be blank")
        }
        val request = LogChunkRequest(serverId, startChunk, endChunk)
        return CoroutineScope(LoomDispatcher).future {
            analyzeServerLogs(request)
        }
    }

    private fun countOccurrences(text: String, word: String): Int =
        text.split("\\s+".toRegex()).count {
            it.equals(word, ignoreCase = true)
        }

    override fun close() {
        loomExecutor.close()
    }

    companion object {
        @JvmStatic
        fun withDefaultRepository(): ServerTelemetryProcessor =
            ServerTelemetryProcessor(JavaServerLogRepository())
    }
}