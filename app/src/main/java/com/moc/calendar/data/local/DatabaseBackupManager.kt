package com.moc.calendar.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Automatically snapshots existing SQLite database & JSON rows before any
 * Room schema version upgrade so user data can never be lost on migration.
 */
object DatabaseBackupManager {

    private const val BACKUP_DIR_NAME = "moc_backups"

    fun backupBeforeMigrateIfNeeded(
        context: Context,
        dbName: String,
        targetVersion: Int
    ): File? {
        val dbFile = context.getDatabasePath(dbName)
        if (!dbFile.exists()) return null

        val currentVersion = readSqliteUserVersion(dbFile)
        if (currentVersion <= 0 || currentVersion >= targetVersion) return null

        return createSnapshot(
            context = context,
            dbFile = dbFile,
            tag = "pre_migrate_v${currentVersion}_to_v${targetVersion}"
        )
    }

    fun createSnapshot(
        context: Context,
        dbFile: File,
        tag: String
    ): File? {
        if (!dbFile.exists()) return null
        val backupDir = File(context.filesDir, BACKUP_DIR_NAME).apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val rawCopy = File(backupDir, "${tag}_${stamp}.db")
        val jsonCopy = File(backupDir, "${tag}_${stamp}.json")

        return runCatching {
            dbFile.copyTo(rawCopy, overwrite = true)
            val wal = File(dbFile.path + "-wal")
            if (wal.exists()) wal.copyTo(File(rawCopy.path + "-wal"), overwrite = true)
            val shm = File(dbFile.path + "-shm")
            if (shm.exists()) shm.copyTo(File(rawCopy.path + "-shm"), overwrite = true)

            val json = dumpSqliteTablesToJson(dbFile)
            jsonCopy.writeText(json.toString(2), Charsets.UTF_8)
            jsonCopy
        }.getOrNull()
    }

    internal fun dumpSqliteTablesToJson(dbFile: File): JSONObject {
        val root = JSONObject()
        val db = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        db.use { sqlite ->
            root.put("schemaVersion", sqlite.version)
            root.put("exportedAtMillis", System.currentTimeMillis())

            val tables = JSONObject()
            val tableCursor = sqlite.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name != 'room_master_table'",
                null
            )
            tableCursor.use { tc ->
                while (tc.moveToNext()) {
                    val tableName = tc.getString(0)
                    val rows = JSONArray()
                    val rowCursor = sqlite.rawQuery("SELECT * FROM \"$tableName\"", null)
                    rowCursor.use { rc ->
                        val cols = rc.columnNames
                        while (rc.moveToNext()) {
                            val obj = JSONObject()
                            for (i in cols.indices) {
                                obj.put(cols[i], rc.getString(i))
                            }
                            rows.put(obj)
                        }
                    }
                    tables.put(tableName, rows)
                }
            }
            root.put("tables", tables)
        }
        return root
    }

    private fun readSqliteUserVersion(dbFile: File): Int {
        return runCatching {
            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use {
                it.version
            }
        }.getOrDefault(0)
    }
}
