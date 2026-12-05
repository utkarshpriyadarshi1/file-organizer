package `in`.updev.fileorganizer.android.model

/**
 * Navigation tabs for the offline Android client.
 */
enum class AppScreen(val label: String) {
    WELCOME("Welcome"),
    OVERVIEW("Overview"),
    ORGANIZER("Organize"),
    DUPLICATES("Duplicates"),
    HEALTH("Health & Plans")
}

/**
 * Supported subscription & capability tiers mirrored across desktop, server, and mobile.
 */
enum class PlanTier(
    val code: String,
    val displayName: String,
    val monthlyPriceUsd: Int,
    val annualPriceUsd: Int,
    val maxFilesPerScan: Int,
    val maxWorkers: Int,
    val tagline: String,
    val features: List<String>
) {
    FREEMIUM(
        code = "FREEMIUM",
        displayName = "Freemium",
        monthlyPriceUsd = 0,
        annualPriceUsd = 0,
        maxFilesPerScan = 5_000,
        maxWorkers = 1,
        tagline = "Essential offline organization on your device",
        features = listOf(
            "Core rule-based file sorting",
            "Basic duplicate finder",
            "Local disk breakdown",
            "Up to 5,000 files per scan"
        )
    ),
    BASIC(
        code = "BASIC",
        displayName = "Basic",
        monthlyPriceUsd = 9,
        annualPriceUsd = 90,
        maxFilesPerScan = 50_000,
        maxWorkers = 2,
        tagline = "Higher scan limits and custom folder layout presets",
        features = listOf(
            "Everything in Freemium",
            "Up to 50,000 files per scan",
            "Custom layout rules",
            "SAF folder tree persistence"
        )
    ),
    PRO(
        code = "PRO",
        displayName = "Pro",
        monthlyPriceUsd = 24,
        annualPriceUsd = 240,
        maxFilesPerScan = 500_000,
        maxWorkers = 4,
        tagline = "Parallel duplicate hashing and live Health Matrix diagnostics",
        features = listOf(
            "Everything in Basic",
            "Up to 500,000 files per scan",
            "4 concurrent worker coroutines",
            "Device Health Matrix diagnostics"
        )
    ),
    MAX(
        code = "MAX",
        displayName = "Max",
        monthlyPriceUsd = 59,
        annualPriceUsd = 590,
        maxFilesPerScan = -1,
        maxWorkers = 8,
        tagline = "Unlimited local scale and full multi-platform deployment access",
        features = listOf(
            "Everything in Pro",
            "Unlimited files per scan",
            "Full task & reversal audit logs",
            "Cross-platform Docker/K8s/Cloud/Mobile sync ready"
        )
    );

    companion object {
        fun fromCode(code: String?): PlanTier {
            val normalized = code?.trim()?.uppercase()
            return entries.firstOrNull { it.code == normalized } ?: FREEMIUM
        }
    }
}

/**
 * Metadata descriptor for an indexed local file (path or SAF document URI).
 */
data class LocalFileEntry(
    val id: String,
    val name: String,
    val relativePath: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val absolutePath: String? = null,
    val contentUri: String? = null
)

data class OrganizePreviewItem(
    val file: LocalFileEntry,
    val category: String,
    val targetSubfolder: String,
    val targetRelativePath: String
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<LocalFileEntry>
)

data class DiskCategoryStat(
    val category: String,
    val fileCount: Int,
    val totalBytes: Long,
    val percentage: Float
)

data class TaskHistoryRecord(
    val id: Long = 0L,
    val taskType: String,
    val status: String,
    val summary: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class HealthState {
    HEALTHY,
    DEGRADED,
    CRITICAL
}

data class HealthSubsystemCheck(
    val id: String,
    val name: String,
    val category: String,
    val status: HealthState,
    val utilizationPercent: Float,
    val summary: String
)
