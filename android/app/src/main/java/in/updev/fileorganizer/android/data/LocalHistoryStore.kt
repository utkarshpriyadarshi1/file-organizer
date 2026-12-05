package `in`.updev.fileorganizer.android.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import `in`.updev.fileorganizer.android.model.PlanTier
import `in`.updev.fileorganizer.android.model.TaskHistoryRecord

/**
 * Local SQLite (WAL) store for offline preferences, active pricing tier, and task history on Android.
 */
class LocalHistoryStore(context: Context) : SQLiteOpenHelper(
    context,
    DB_NAME,
    null,
    DB_VERSION
) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS app_settings (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS task_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                task_type TEXT NOT NULL,
                status TEXT NOT NULL,
                summary TEXT NOT NULL,
                timestamp_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun getSetting(key: String, defaultValue: String = ""): String {
        val db = readableDatabase
        db.rawQuery("SELECT setting_value FROM app_settings WHERE setting_key = ?", arrayOf(key)).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else defaultValue
        }
    }

    fun putSetting(key: String, value: String) {
        val values = ContentValues().apply {
            put("setting_key", key)
            put("setting_value", value)
        }
        writableDatabase.insertWithOnConflict("app_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getActivePlan(): PlanTier = PlanTier.fromCode(getSetting("pricing_tier", PlanTier.FREEMIUM.code))

    fun setActivePlan(tier: PlanTier, billingCycle: String) {
        putSetting("pricing_tier", tier.code)
        putSetting("pricing_billing_cycle", billingCycle)
    }

    fun recordTask(taskType: String, status: String, summary: String) {
        val values = ContentValues().apply {
            put("task_type", taskType)
            put("status", status)
            put("summary", summary)
            put("timestamp_millis", System.currentTimeMillis())
        }
        writableDatabase.insert("task_history", null, values)
    }

    fun getRecentTasks(limit: Int = 20): List<TaskHistoryRecord> {
        val items = mutableListOf<TaskHistoryRecord>()
        readableDatabase.rawQuery(
            "SELECT id, task_type, status, summary, timestamp_millis FROM task_history ORDER BY id DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items += TaskHistoryRecord(
                    id = cursor.getLong(0),
                    taskType = cursor.getString(1),
                    status = cursor.getString(2),
                    summary = cursor.getString(3),
                    timestampMillis = cursor.getLong(4)
                )
            }
        }
        return items
    }

    fun pingDatabase(): Pair<Boolean, String> {
        return try {
            readableDatabase.rawQuery("PRAGMA journal_mode", null).use { cursor ->
                val mode = if (cursor.moveToFirst()) cursor.getString(0) else "unknown"
                true to mode
            }
        } catch (e: Exception) {
            false to (e.message ?: "error")
        }
    }

    companion object {
        private const val DB_NAME = "file_organizer_android.db"
        private const val DB_VERSION = 1
    }
}
