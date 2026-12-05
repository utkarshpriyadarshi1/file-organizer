package in.updev.fileorganizer.services;

import in.updev.fileorganizer.config.AppPaths;
import in.updev.fileorganizer.repositories.BackgroundTaskRepository;
import in.updev.fileorganizer.repositories.DbFileRepository;
import in.updev.fileorganizer.repositories.ErrorLogRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TelemetryServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void computesHealthMatrixAcrossAllSubsystems() {
        BackgroundTaskRepository taskRepo = Mockito.mock(BackgroundTaskRepository.class);
        DbFileRepository fileRepo = Mockito.mock(DbFileRepository.class);
        ErrorLogRepository errorRepo = Mockito.mock(ErrorLogRepository.class);
        SqliteWriteQueueService writeQueue = Mockito.mock(SqliteWriteQueueService.class);
        RedisCacheService cacheService = Mockito.mock(RedisCacheService.class);
        BackgroundTaskManager taskManager = Mockito.mock(BackgroundTaskManager.class);
        SystemResourceMonitorService monitorService = Mockito.mock(SystemResourceMonitorService.class);
        JdbcTemplate jdbcTemplate = Mockito.mock(JdbcTemplate.class);
        AppPaths appPaths = new AppPaths("", "");

        Mockito.when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        Mockito.when(jdbcTemplate.queryForObject("PRAGMA journal_mode", String.class)).thenReturn("wal");
        Mockito.when(fileRepo.count()).thenReturn(250L);
        Mockito.when(writeQueue.isConsumerAlive()).thenReturn(true);
        Mockito.when(writeQueue.getQueueSize()).thenReturn(0);
        Mockito.when(cacheService.getFileCacheSize()).thenReturn(100);
        Mockito.when(cacheService.getMaxFileCacheEntries()).thenReturn(50000);
        Mockito.when(cacheService.getHashCacheSize()).thenReturn(20);
        Mockito.when(cacheService.getTagCacheSize()).thenReturn(5);
        Mockito.when(taskManager.getMaxConcurrentTasks()).thenReturn(4);
        Mockito.when(taskManager.getActiveWorkerCount()).thenReturn(1);
        Mockito.when(taskManager.getQueuedTaskCount()).thenReturn(0);
        Mockito.when(monitorService.isCurrentlyThrottling()).thenReturn(false);

        TelemetryService service = new TelemetryService(
                taskRepo, fileRepo, errorRepo, writeQueue, cacheService, taskManager, monitorService, jdbcTemplate, appPaths);

        Map<String, Object> matrix = service.getHealthMatrix();
        assertEquals("HEALTHY", matrix.get("overallStatus"));
        List<Map<String, Object>> entries = (List<Map<String, Object>>) matrix.get("matrix");
        assertNotNull(entries);
        assertEquals(6, entries.size());
    }

    @Test
    void marksOverallStatusCriticalWhenWriteConsumerIsStopped() {
        BackgroundTaskRepository taskRepo = Mockito.mock(BackgroundTaskRepository.class);
        DbFileRepository fileRepo = Mockito.mock(DbFileRepository.class);
        ErrorLogRepository errorRepo = Mockito.mock(ErrorLogRepository.class);
        SqliteWriteQueueService writeQueue = Mockito.mock(SqliteWriteQueueService.class);
        RedisCacheService cacheService = Mockito.mock(RedisCacheService.class);
        BackgroundTaskManager taskManager = Mockito.mock(BackgroundTaskManager.class);
        SystemResourceMonitorService monitorService = Mockito.mock(SystemResourceMonitorService.class);
        JdbcTemplate jdbcTemplate = Mockito.mock(JdbcTemplate.class);
        AppPaths appPaths = new AppPaths("", "");

        Mockito.when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        Mockito.when(jdbcTemplate.queryForObject("PRAGMA journal_mode", String.class)).thenReturn("wal");
        Mockito.when(writeQueue.isConsumerAlive()).thenReturn(false);
        Mockito.when(cacheService.getMaxFileCacheEntries()).thenReturn(50000);
        Mockito.when(taskManager.getMaxConcurrentTasks()).thenReturn(2);

        TelemetryService service = new TelemetryService(
                taskRepo, fileRepo, errorRepo, writeQueue, cacheService, taskManager, monitorService, jdbcTemplate, appPaths);

        Map<String, Object> matrix = service.getHealthMatrix();
        assertEquals("CRITICAL", matrix.get("overallStatus"));
    }
}
