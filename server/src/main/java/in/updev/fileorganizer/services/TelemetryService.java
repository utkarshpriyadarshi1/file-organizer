package in.updev.fileorganizer.services;

import in.updev.fileorganizer.config.AppPaths;
import in.updev.fileorganizer.config.WebSocketHandler;
import in.updev.fileorganizer.entities.BackgroundTask;
import in.updev.fileorganizer.entities.ErrorLog;
import in.updev.fileorganizer.enums.TaskStatus;
import in.updev.fileorganizer.repositories.BackgroundTaskRepository;
import in.updev.fileorganizer.repositories.DbFileRepository;
import in.updev.fileorganizer.repositories.ErrorLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TelemetryService {
    private static final Logger logger = LoggerFactory.getLogger(TelemetryService.class);

    private final BackgroundTaskRepository taskRepository;
    private final DbFileRepository fileRepository;
    private final ErrorLogRepository errorLogRepository;
    private final SqliteWriteQueueService sqliteWriteQueueService;
    private final RedisCacheService redisCacheService;
    private final BackgroundTaskManager backgroundTaskManager;
    private final SystemResourceMonitorService systemResourceMonitorService;
    private final JdbcTemplate jdbcTemplate;
    private final AppPaths appPaths;

    private final LocalDateTime serverStartTime = LocalDateTime.now();

    public Map<String, Object> generateUsageReport() {
        Map<String, Object> report = new LinkedHashMap<>();

        long totalTasks = taskRepository.count();
        long completedTasks = taskRepository.countByStatus(TaskStatus.COMPLETED);
        long failedTasks = taskRepository.countByStatus(TaskStatus.FAILED);
        long totalFilesManaged = fileRepository.count();
        long appCrashes = errorLogRepository.count();

        List<BackgroundTask> completed = taskRepository.findByStatusIn(List.of(TaskStatus.COMPLETED));
        long totalExecutionTime = 0;
        long tasksWithTime = 0;
        for (BackgroundTask task : completed) {
            if (task.getExecutionTimeMs() != null) {
                totalExecutionTime += task.getExecutionTimeMs();
                tasksWithTime++;
            }
        }
        long avgExecutionTimeMs = tasksWithTime > 0 ? totalExecutionTime / tasksWithTime : 0;

        report.put("total_tasks_run", totalTasks);
        report.put("tasks_completed_successfully", completedTasks);
        report.put("tasks_failed", failedTasks);
        report.put("total_files_indexed", totalFilesManaged);
        report.put("app_crashes", appCrashes);
        report.put("avg_task_execution_time_ms", avgExecutionTimeMs);
        report.put("app_version", "1.0.0");
        report.put("generated_at", LocalDateTime.now().toString());

        return report;
    }

    public void saveCrashReport(Map<String, String> payload) {
        String errorMsg = payload.getOrDefault("error", "Unknown Error");
        String stackTrace = payload.getOrDefault("stackTrace", "");

        ErrorLog errorLog = new ErrorLog("FRONTEND_UI", errorMsg + "\n\nStack:\n" + stackTrace);
        sqliteWriteQueueService.submitWrite(() -> {
            try {
                errorLogRepository.save(errorLog);
            } catch (Exception e) {
                logger.error("Failed to save frontend crash report to SQLite", e);
            }
        });
    }

    public Map<String, Object> getHeartbeat() {
        Map<String, Object> heartbeat = new LinkedHashMap<>();
        heartbeat.put("status", "UP");
        heartbeat.put("serverStartTime", serverStartTime.toString());

        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;

        heartbeat.put("memoryUsedMb", usedMemory / (1024 * 1024));
        heartbeat.put("memoryTotalMb", totalMemory / (1024 * 1024));

        long activeTasks = taskRepository.countByStatus(TaskStatus.RUNNING);
        heartbeat.put("activeTasks", activeTasks);

        return heartbeat;
    }

    /**
     * Evaluates an application-wide health matrix covering database connectivity,
     * SQLite write queue, in-memory cache, worker pool, WebSocket sessions, and host storage/JVM metrics.
     */
    public Map<String, Object> getHealthMatrix() {
        List<Map<String, Object>> matrix = new ArrayList<>();

        // 1. Database Connectivity & WAL Mode
        Map<String, Object> dbCheck = checkDatabaseHealth();
        matrix.add(dbCheck);

        // 2. Serialized SQLite Write Queue
        Map<String, Object> queueCheck = checkWriteQueueHealth();
        matrix.add(queueCheck);

        // 3. In-Memory Cache Utilization
        Map<String, Object> cacheCheck = checkCacheHealth();
        matrix.add(cacheCheck);

        // 4. Background Task Worker Pool
        Map<String, Object> workerCheck = checkWorkerPoolHealth();
        matrix.add(workerCheck);

        // 5. WebSocket Telemetry Stream
        Map<String, Object> wsCheck = checkWebSocketHealth();
        matrix.add(wsCheck);

        // 6. JVM & Host Storage Guard
        Runtime runtime = Runtime.getRuntime();
        long maxMemoryBytes = runtime.maxMemory();
        long allocatedBytes = runtime.totalMemory();
        long freeMemoryBytes = runtime.freeMemory();
        long usedHeapBytes = allocatedBytes - freeMemoryBytes;
        long totalFreeHeapBytes = freeMemoryBytes + (maxMemoryBytes - allocatedBytes);
        double heapUsagePercent = maxMemoryBytes > 0 ? round1((usedHeapBytes * 100.0) / maxMemoryBytes) : 0.0;

        File dataRoot = resolveExistingRoot(appPaths.getDataDir());
        File workspaceRoot = resolveExistingRoot(appPaths.getDefaultWorkspaceDir());
        long dataFreeMb = dataRoot.getUsableSpace() / (1024 * 1024);
        long workspaceFreeMb = workspaceRoot.getUsableSpace() / (1024 * 1024);
        long workspaceTotalMb = Math.max(1L, workspaceRoot.getTotalSpace() / (1024 * 1024));
        double workspaceFreePercent = round1((workspaceFreeMb * 100.0) / workspaceTotalMb);

        boolean throttling = systemResourceMonitorService.isCurrentlyThrottling();
        String storageStatus = throttling || heapUsagePercent >= 90.0 || workspaceFreeMb < 512
                ? "CRITICAL"
                : (heapUsagePercent >= 75.0 || workspaceFreeMb < 1024 ? "DEGRADED" : "HEALTHY");

        Map<String, Object> resourceDetails = new LinkedHashMap<>();
        resourceDetails.put("heapUsedMb", usedHeapBytes / (1024 * 1024));
        resourceDetails.put("heapMaxMb", maxMemoryBytes / (1024 * 1024));
        resourceDetails.put("heapFreeMb", totalFreeHeapBytes / (1024 * 1024));
        resourceDetails.put("workspaceFreeMb", workspaceFreeMb);
        resourceDetails.put("throttling", throttling);

        matrix.add(buildMatrixEntry(
                "resourceGuard",
                "JVM & Disk Resource Guard",
                "Compute & Storage",
                storageStatus,
                heapUsagePercent,
                String.format("Heap %.1f%% used | %d MB workspace free", heapUsagePercent, workspaceFreeMb),
                resourceDetails
        ));

        String overallStatus = computeOverallStatus(matrix);

        Map<String, Object> jvm = new LinkedHashMap<>();
        jvm.put("heapUsedMb", usedHeapBytes / (1024 * 1024));
        jvm.put("heapMaxMb", maxMemoryBytes / (1024 * 1024));
        jvm.put("heapFreeMb", totalFreeHeapBytes / (1024 * 1024));
        jvm.put("heapUsagePercent", heapUsagePercent);
        jvm.put("availableProcessors", runtime.availableProcessors());

        Map<String, Object> storage = new LinkedHashMap<>();
        storage.put("dataDir", appPaths.getDataDir());
        storage.put("workspaceDir", appPaths.getDefaultWorkspaceDir());
        storage.put("dataFreeMb", dataFreeMb);
        storage.put("workspaceFreeMb", workspaceFreeMb);
        storage.put("workspaceTotalMb", workspaceTotalMb);
        storage.put("workspaceFreePercent", workspaceFreePercent);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("overallStatus", overallStatus);
        response.put("generatedAt", LocalDateTime.now().toString());
        response.put("serverStartTime", serverStartTime.toString());
        response.put("uptimeSeconds", Math.max(0L, Duration.between(serverStartTime, LocalDateTime.now()).getSeconds()));
        response.put("jvm", jvm);
        response.put("storage", storage);
        response.put("matrix", matrix);
        return response;
    }

    private Map<String, Object> checkDatabaseHealth() {
        long startNs = System.nanoTime();
        try {
            Integer ping = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            String journalMode = "UNKNOWN";
            try {
                journalMode = jdbcTemplate.queryForObject("PRAGMA journal_mode", String.class);
            } catch (Exception ignored) {
                // Non-SQLite dialects may not support PRAGMA journal_mode
            }
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            boolean healthy = ping != null && ping == 1;

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("latencyMs", latencyMs);
            details.put("journalMode", journalMode);
            details.put("indexedFiles", fileRepository.count());

            return buildMatrixEntry(
                    "database",
                    "SQLite Persistence Engine",
                    "Storage",
                    healthy ? "HEALTHY" : "DEGRADED",
                    healthy ? 15.0 : 100.0,
                    String.format("Connected (%d ms) | Mode: %s", latencyMs, journalMode),
                    details
            );
        } catch (Exception e) {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("error", e.getMessage());
            return buildMatrixEntry(
                    "database",
                    "SQLite Persistence Engine",
                    "Storage",
                    "CRITICAL",
                    100.0,
                    "Database check failed: " + e.getMessage(),
                    details
            );
        }
    }

    private Map<String, Object> checkWriteQueueHealth() {
        boolean alive = sqliteWriteQueueService.isConsumerAlive();
        int depth = sqliteWriteQueueService.getQueueSize();
        String status = !alive ? "CRITICAL" : (depth > 500 ? "DEGRADED" : "HEALTHY");
        double util = Math.min(100.0, round1((depth * 100.0) / 1000.0));

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("consumerAlive", alive);
        details.put("queuedWrites", depth);

        return buildMatrixEntry(
                "writeQueue",
                "Serialized Write Queue",
                "Concurrency",
                status,
                util,
                alive ? String.format("Consumer active | %d queued writes", depth) : "Write consumer thread stopped",
                details
        );
    }

    private Map<String, Object> checkCacheHealth() {
        int fileEntries = redisCacheService.getFileCacheSize();
        int maxEntries = Math.max(1, redisCacheService.getMaxFileCacheEntries());
        int hashEntries = redisCacheService.getHashCacheSize();
        int tagEntries = redisCacheService.getTagCacheSize();
        double util = round1((fileEntries * 100.0) / maxEntries);
        String status = util >= 95.0 ? "DEGRADED" : "HEALTHY";

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("fileCacheEntries", fileEntries);
        details.put("maxEntries", maxEntries);
        details.put("hashEntries", hashEntries);
        details.put("tagEntries", tagEntries);

        return buildMatrixEntry(
                "cache",
                "In-Memory Metadata Cache",
                "Caching",
                status,
                util,
                String.format("%d / %d file entries (%.1f%%)", fileEntries, maxEntries, util),
                details
        );
    }

    private Map<String, Object> checkWorkerPoolHealth() {
        int maxWorkers = Math.max(1, backgroundTaskManager.getMaxConcurrentTasks());
        int activeWorkers = backgroundTaskManager.getActiveWorkerCount();
        int queuedTasks = backgroundTaskManager.getQueuedTaskCount();
        double util = Math.min(100.0, round1((activeWorkers * 100.0) / maxWorkers));
        boolean throttling = systemResourceMonitorService.isCurrentlyThrottling();
        String status = throttling ? "DEGRADED" : "HEALTHY";

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("activeWorkers", activeWorkers);
        details.put("maxWorkers", maxWorkers);
        details.put("queuedTasks", queuedTasks);
        details.put("throttled", throttling);

        return buildMatrixEntry(
                "workers",
                "Background Task Pool",
                "Execution",
                status,
                util,
                throttling
                        ? String.format("Throttled (%d/%d workers, %d queued)", activeWorkers, maxWorkers, queuedTasks)
                        : String.format("%d / %d workers busy | %d queued", activeWorkers, maxWorkers, queuedTasks),
                details
        );
    }

    private Map<String, Object> checkWebSocketHealth() {
        int sessions = WebSocketHandler.getActiveSessionCount();
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("activeSessions", sessions);
        details.put("endpoint", "/ws/progress");

        return buildMatrixEntry(
                "websocket",
                "WebSocket Progress Stream",
                "Realtime",
                "HEALTHY",
                sessions > 0 ? 25.0 : 0.0,
                sessions == 1 ? "1 active client connected" : sessions + " active clients connected",
                details
        );
    }

    private Map<String, Object> buildMatrixEntry(
            String id,
            String name,
            String category,
            String status,
            double utilizationPercent,
            String summary,
            Map<String, Object> details) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", id);
        entry.put("name", name);
        entry.put("category", category);
        entry.put("status", status);
        entry.put("utilizationPercent", utilizationPercent);
        entry.put("summary", summary);
        entry.put("details", details);
        return entry;
    }

    private String computeOverallStatus(List<Map<String, Object>> matrix) {
        boolean hasDegraded = false;
        for (Map<String, Object> item : matrix) {
            String status = String.valueOf(item.get("status"));
            if ("CRITICAL".equals(status)) {
                return "CRITICAL";
            }
            if ("DEGRADED".equals(status)) {
                hasDegraded = true;
            }
        }
        return hasDegraded ? "DEGRADED" : "HEALTHY";
    }

    private File resolveExistingRoot(String candidatePath) {
        Path p = candidatePath != null ? Path.of(candidatePath) : Path.of(".");
        File f = p.toFile();
        while (f != null && !f.exists()) {
            f = f.getParentFile();
        }
        return f != null ? f : new File(".");
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
