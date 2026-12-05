package `in`.updev.fileorganizer.android.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.updev.fileorganizer.android.data.LocalHistoryStore
import `in`.updev.fileorganizer.android.engine.FileOrganizerEngine
import `in`.updev.fileorganizer.android.model.AppScreen
import `in`.updev.fileorganizer.android.model.DiskCategoryStat
import `in`.updev.fileorganizer.android.model.DuplicateGroup
import `in`.updev.fileorganizer.android.model.HealthState
import `in`.updev.fileorganizer.android.model.HealthSubsystemCheck
import `in`.updev.fileorganizer.android.model.LocalFileEntry
import `in`.updev.fileorganizer.android.model.OrganizePreviewItem
import `in`.updev.fileorganizer.android.model.PlanTier
import `in`.updev.fileorganizer.android.model.TaskHistoryRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val activeScreen: AppScreen = AppScreen.WELCOME,
    val selectedFolderLabel: String = "App Local Workspace",
    val selectedTreeUri: String? = null,
    val layoutPattern: String = "{fileType}/{yearMonth}",
    val dryRun: Boolean = true,
    val isBusy: Boolean = false,
    val statusMessage: String = "Ready (100% Offline)",
    val scannedFiles: List<LocalFileEntry> = emptyList(),
    val organizePreview: List<OrganizePreviewItem> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val selectedDuplicateIds: Set<String> = emptySet(),
    val diskBreakdown: List<DiskCategoryStat> = emptyList(),
    val recentTasks: List<TaskHistoryRecord> = emptyList(),
    val healthChecks: List<HealthSubsystemCheck> = emptyList(),
    val overallHealth: HealthState = HealthState.HEALTHY,
    val activePlan: PlanTier = PlanTier.FREEMIUM,
    val billingCycle: String = "MONTHLY",
    val showWelcomeOnStartup: Boolean = true
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = LocalHistoryStore(application)
    private val defaultLocalWorkspace = File(application.filesDir, "workspace").apply { mkdirs() }

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        viewModelScope.launch(Dispatchers.IO) {
            val showWelcome = store.getSetting("show_welcome", "true") != "false"
            val welcomeSeen = store.getSetting("welcome_seen", "false") == "true"
            val savedUri = store.getSetting("workspace_tree_uri", "").ifBlank { null }
            val savedLabel = store.getSetting("workspace_label", "App Local Workspace")
            val activePlan = store.getActivePlan()
            val cycle = store.getSetting("pricing_billing_cycle", "MONTHLY")
            val recent = store.getRecentTasks()

            val initialScreen = if (!welcomeSeen || showWelcome) AppScreen.WELCOME else AppScreen.OVERVIEW

            _uiState.update {
                it.copy(
                    activeScreen = initialScreen,
                    selectedTreeUri = savedUri,
                    selectedFolderLabel = savedLabel,
                    activePlan = activePlan,
                    billingCycle = cycle,
                    recentTasks = recent,
                    showWelcomeOnStartup = showWelcome
                )
            }
            refreshHealthMatrix()
            scanWorkspace()
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.WELCOME) {
            viewModelScope.launch(Dispatchers.IO) {
                store.putSetting("welcome_seen", "true")
            }
        }
        _uiState.update { it.copy(activeScreen = screen) }
        if (screen == AppScreen.HEALTH) {
            refreshHealthMatrix()
        }
    }

    fun setShowWelcomeOnStartup(enabled: Boolean) {
        _uiState.update { it.copy(showWelcomeOnStartup = enabled) }
        viewModelScope.launch(Dispatchers.IO) {
            store.putSetting("show_welcome", if (enabled) "true" else "false")
        }
    }

    fun onTreeFolderPicked(uri: Uri?) {
        if (uri == null) return
        val app = getApplication<Application>()
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Best effort for SAF providers that disallow persistable grants
        }
        val doc = DocumentFile.fromTreeUri(app, uri)
        val label = doc?.name ?: uri.lastPathSegment ?: "Selected Folder"

        viewModelScope.launch(Dispatchers.IO) {
            store.putSetting("workspace_tree_uri", uri.toString())
            store.putSetting("workspace_label", label)
            _uiState.update {
                it.copy(
                    selectedTreeUri = uri.toString(),
                    selectedFolderLabel = label,
                    statusMessage = "Workspace set to $label"
                )
            }
            scanWorkspace()
        }
    }

    fun resetToAppWorkspace() {
        viewModelScope.launch(Dispatchers.IO) {
            store.putSetting("workspace_tree_uri", "")
            store.putSetting("workspace_label", "App Local Workspace")
            _uiState.update {
                it.copy(
                    selectedTreeUri = null,
                    selectedFolderLabel = "App Local Workspace",
                    statusMessage = "Using offline app workspace"
                )
            }
            scanWorkspace()
        }
    }

    fun setLayoutPattern(pattern: String) {
        _uiState.update { state ->
            state.copy(
                layoutPattern = pattern,
                organizePreview = FileOrganizerEngine.previewOrganization(state.scannedFiles, pattern)
            )
        }
    }

    fun setDryRun(dryRun: Boolean) {
        _uiState.update { it.copy(dryRun = dryRun) }
    }

    fun scanWorkspace() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, statusMessage = "Scanning files locally...") }
            val state = _uiState.value
            val maxFiles = state.activePlan.maxFilesPerScan
            val entries = loadCurrentEntries(state.selectedTreeUri, maxFiles)
            val preview = FileOrganizerEngine.previewOrganization(entries, state.layoutPattern)
            val breakdown = FileOrganizerEngine.analyzeStorage(entries)

            _uiState.update {
                it.copy(
                    isBusy = false,
                    scannedFiles = entries,
                    organizePreview = preview,
                    diskBreakdown = breakdown,
                    statusMessage = "Indexed ${entries.size} files offline"
                )
            }
            refreshHealthMatrix()
        }
    }

    fun runOrganizer() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            _uiState.update {
                it.copy(
                    isBusy = true,
                    statusMessage = if (state.dryRun) "Running dry-run simulation..." else "Organizing files on device..."
                )
            }
            val app = getApplication<Application>()
            val result = try {
                val treeUri = state.selectedTreeUri
                if (treeUri != null) {
                    val tree = DocumentFile.fromTreeUri(app, Uri.parse(treeUri))
                    if (tree != null) {
                        FileOrganizerEngine.executeSafOrganize(app, tree, state.layoutPattern, state.dryRun)
                    } else {
                        emptyList()
                    }
                } else {
                    FileOrganizerEngine.executeLocalOrganize(
                        sourceDir = defaultLocalWorkspace,
                        destDir = defaultLocalWorkspace,
                        pattern = state.layoutPattern,
                        dryRun = state.dryRun
                    )
                }
            } catch (e: Exception) {
                store.recordTask("ORGANIZE", "FAILED", e.message ?: "Organize error")
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Organize failed: ${e.message}",
                        recentTasks = store.getRecentTasks()
                    )
                }
                return@launch
            }

            val summary = if (state.dryRun) {
                "Dry Run: ${result.size} files previewed using ${state.layoutPattern}"
            } else {
                "Organized ${result.size} files using ${state.layoutPattern}"
            }
            store.recordTask("ORGANIZE", "COMPLETED", summary)

            val refreshed = loadCurrentEntries(state.selectedTreeUri, state.activePlan.maxFilesPerScan)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    scannedFiles = refreshed,
                    organizePreview = FileOrganizerEngine.previewOrganization(refreshed, state.layoutPattern),
                    diskBreakdown = FileOrganizerEngine.analyzeStorage(refreshed),
                    recentTasks = store.getRecentTasks(),
                    statusMessage = summary
                )
            }
            refreshHealthMatrix()
        }
    }

    fun scanDuplicates() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val state = _uiState.value
            _uiState.update { it.copy(isBusy = true, statusMessage = "Scanning for byte-identical duplicates...") }
            val entries = loadCurrentEntries(state.selectedTreeUri, state.activePlan.maxFilesPerScan)
            val groups = FileOrganizerEngine.findDuplicates(entries) { entry ->
                when {
                    entry.absolutePath != null -> File(entry.absolutePath).takeIf(File::exists)?.inputStream()
                    entry.contentUri != null -> app.contentResolver.openInputStream(Uri.parse(entry.contentUri))
                    else -> null
                }
            }
            val summary = "Found ${groups.size} duplicate sets across ${entries.size} files"
            store.recordTask("DUPLICATE_SCAN", "COMPLETED", summary)

            _uiState.update {
                it.copy(
                    isBusy = false,
                    scannedFiles = entries,
                    duplicateGroups = groups,
                    selectedDuplicateIds = emptySet(),
                    recentTasks = store.getRecentTasks(),
                    statusMessage = summary
                )
            }
            refreshHealthMatrix()
        }
    }

    fun toggleDuplicateSelection(id: String) {
        _uiState.update { state ->
            val next = state.selectedDuplicateIds.toMutableSet()
            if (!next.add(id)) {
                next.remove(id)
            }
            state.copy(selectedDuplicateIds = next)
        }
    }

    fun autoSelectDuplicates(keepOldest: Boolean) {
        _uiState.update { state ->
            val selected = mutableSetOf<String>()
            state.duplicateGroups.forEach { group ->
                val sorted = group.files.sortedBy { it.lastModifiedMillis }
                if (sorted.size > 1) {
                    val toDelete = if (keepOldest) sorted.drop(1) else sorted.dropLast(1)
                    toDelete.forEach { selected += it.id }
                }
            }
            state.copy(selectedDuplicateIds = selected)
        }
    }

    fun deleteSelectedDuplicates() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val state = _uiState.value
            if (state.selectedDuplicateIds.isEmpty()) return@launch

            _uiState.update { it.copy(isBusy = true, statusMessage = "Deleting ${state.selectedDuplicateIds.size} duplicate files...") }
            var deletedCount = 0

            for (group in state.duplicateGroups) {
                for (entry in group.files) {
                    if (entry.id !in state.selectedDuplicateIds) continue
                    val ok = when {
                        entry.absolutePath != null -> File(entry.absolutePath).delete()
                        entry.contentUri != null -> DocumentFile.fromSingleUri(app, Uri.parse(entry.contentUri))?.delete() ?: false
                        else -> false
                    }
                    if (ok) deletedCount++
                }
            }

            val summary = "Removed $deletedCount duplicate file(s)"
            store.recordTask("DUPLICATE_CLEANUP", "COMPLETED", summary)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    selectedDuplicateIds = emptySet(),
                    recentTasks = store.getRecentTasks(),
                    statusMessage = summary
                )
            }
            scanDuplicates()
        }
    }

    fun selectPlanTier(tier: PlanTier, billingCycle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            store.setActivePlan(tier, billingCycle)
            _uiState.update {
                it.copy(
                    activePlan = tier,
                    billingCycle = billingCycle,
                    statusMessage = "Active plan updated to ${tier.displayName} ($billingCycle)"
                )
            }
            refreshHealthMatrix()
        }
    }

    fun toggleBillingCycle(annual: Boolean) {
        val cycle = if (annual) "ANNUAL" else "MONTHLY"
        _uiState.update { it.copy(billingCycle = cycle) }
    }

    fun refreshHealthMatrix() {
        viewModelScope.launch(Dispatchers.IO) {
            val (dbOk, journalMode) = store.pingDatabase()
            val runtime = Runtime.getRuntime()
            val maxHeap = runtime.maxMemory().coerceAtLeast(1L)
            val usedHeap = runtime.totalMemory() - runtime.freeMemory()
            val heapPct = (usedHeap.toFloat() * 100f) / maxHeap.toFloat()

            val dataDir: File = Environment.getDataDirectory()
            val statFs = StatFs(dataDir.path)
            val totalStorage = statFs.totalBytes.coerceAtLeast(1L)
            val freeStorage = statFs.availableBytes
            val usedStoragePct = ((totalStorage - freeStorage).toFloat() * 100f) / totalStorage.toFloat()
            val freeMb = freeStorage / (1024L * 1024L)

            val state = _uiState.value
            val quotaLimit = state.activePlan.maxFilesPerScan
            val quotaPct = if (quotaLimit > 0) ((state.scannedFiles.size.toFloat() * 100f) / quotaLimit).coerceAtMost(100f) else 10f

            val checks = listOf(
                HealthSubsystemCheck(
                    id = "sqlite",
                    name = "Offline SQLite Engine",
                    category = "Persistence",
                    status = if (dbOk) HealthState.HEALTHY else HealthState.CRITICAL,
                    utilizationPercent = if (dbOk) 15f else 100f,
                    summary = if (dbOk) "Connected | Journal: $journalMode" else "DB error: $journalMode"
                ),
                HealthSubsystemCheck(
                    id = "storage",
                    name = "Device Storage Headroom",
                    category = "Filesystem",
                    status = if (freeMb < 256) HealthState.CRITICAL else if (freeMb < 1024) HealthState.DEGRADED else HealthState.HEALTHY,
                    utilizationPercent = usedStoragePct.coerceIn(0f, 100f),
                    summary = "$freeMb MB free | Workspace: ${state.selectedFolderLabel}"
                ),
                HealthSubsystemCheck(
                    id = "memory",
                    name = "JVM / ART Heap Guard",
                    category = "Memory",
                    status = if (heapPct > 90f) HealthState.CRITICAL else if (heapPct > 75f) HealthState.DEGRADED else HealthState.HEALTHY,
                    utilizationPercent = heapPct.coerceIn(0f, 100f),
                    summary = "${usedHeap / (1024 * 1024)} MB / ${maxHeap / (1024 * 1024)} MB used (${"%.1f".format(heapPct)}%)"
                ),
                HealthSubsystemCheck(
                    id = "quota",
                    name = "Plan Quota & Workers",
                    category = "Capacity",
                    status = if (quotaLimit > 0 && state.scannedFiles.size >= quotaLimit) HealthState.DEGRADED else HealthState.HEALTHY,
                    utilizationPercent = quotaPct,
                    summary = "${state.activePlan.displayName} (${state.activePlan.maxWorkers} workers) | ${state.scannedFiles.size} indexed"
                )
            )

            val overall = when {
                checks.any { it.status == HealthState.CRITICAL } -> HealthState.CRITICAL
                checks.any { it.status == HealthState.DEGRADED } -> HealthState.DEGRADED
                else -> HealthState.HEALTHY
            }

            _uiState.update {
                it.copy(
                    healthChecks = checks,
                    overallHealth = overall
                )
            }
        }
    }

    private fun loadCurrentEntries(treeUri: String?, maxFiles: Int): List<LocalFileEntry> {
        val app = getApplication<Application>()
        if (treeUri != null) {
            val tree = DocumentFile.fromTreeUri(app, Uri.parse(treeUri)) ?: return emptyList()
            return FileOrganizerEngine.scanDocumentTree(tree, maxFiles = maxFiles)
        }
        return FileOrganizerEngine.scanLocalDirectory(defaultLocalWorkspace, maxFiles = maxFiles)
    }
}
