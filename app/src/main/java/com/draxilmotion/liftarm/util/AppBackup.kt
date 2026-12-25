package com.draxilmotion.liftarm.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import com.draxilmotion.liftarm.BuildConfig
import com.draxilmotion.liftarm.data.AppDatabase
import com.draxilmotion.liftarm.data.LIFTARM_DB_VERSION
import com.google.gson.Gson
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object AppBackup {
    private const val MANIFEST = "liftarm_backup.json"
    private const val FORMAT = 1
    private const val DB_NAME = "mocai_database"
    private const val DB_ENTRY = "databases/$DB_NAME"
    private const val PREFS = "shared_prefs"
    private const val FILES = "files"
    private const val PENDING = "pending_import"
    private const val READY = "ready"
    private const val ERASE = "pending_erase"
    private const val MAX_MANIFEST_BYTES = 64 * 1024
    private val FILE_DIRS = listOf("project_media", "previews", "rc_previews", "rc_backgrounds")
    private val FILE_SINGLE = listOf("colors_cache.json")

    private data class Manifest(val format: Int, val appVersion: String?, val filesDir: String?)

    enum class Result { IMPORTED, ERASED }

    @Volatile
    private var result: Result? = null

    fun consumeResult(): Result? {
        val was = result
        result = null
        return was
    }

    fun requestErase(activity: Activity) {
        File(activity.noBackupFilesDir, ERASE).writeText("1")
        restart(activity)
    }

    private fun applyPendingErase(context: Context): Boolean {
        val marker = File(context.noBackupFilesDir, ERASE)
        if (!marker.exists()) return false
        try {
            val db = context.getDatabasePath(DB_NAME)
            db.parentFile?.listFiles()?.forEach { it.deleteRecursively() }
            prefsDir(context).listFiles()?.forEach { it.delete() }
            context.filesDir.listFiles()?.forEach { it.deleteRecursively() }
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            context.getExternalFilesDir(null)?.listFiles()?.forEach { it.deleteRecursively() }
            context.noBackupFilesDir.listFiles()?.forEach { it.deleteRecursively() }
            AppLanguage.reset(context)
            result = Result.ERASED
        } catch (e: Exception) {
            android.util.Log.e("LiftBackup", "Erase failed", e)
        } finally {
            marker.delete()
        }
        return true
    }

    private fun prefsDir(context: Context) = File(context.applicationInfo.dataDir, PREFS)

    fun export(context: Context, out: OutputStream) {
        AppDatabase.getDatabase(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        ZipOutputStream(BufferedOutputStream(out)).use { zip ->
            zip.setLevel(Deflater.BEST_SPEED)
            fun put(name: String, file: File) {
                if (!file.isFile) return
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(Gson().toJson(Manifest(FORMAT, BuildConfig.VERSION_NAME, context.filesDir.absolutePath)).toByteArray())
            zip.closeEntry()
            put(DB_ENTRY, context.getDatabasePath(DB_NAME))
            prefsDir(context).listFiles { f -> f.isFile && f.name.endsWith(".xml") }?.forEach { put("$PREFS/${it.name}", it) }
            FILE_DIRS.forEach { dir ->
                val root = File(context.filesDir, dir)
                root.walkTopDown().filter { it.isFile }.forEach { put("$FILES/$dir/${it.relativeTo(root).invariantSeparatorsPath}", it) }
            }
            FILE_SINGLE.forEach { put("$FILES/$it", File(context.filesDir, it)) }
        }
    }

    private fun allowed(name: String): Boolean {
        if (name.startsWith("/") || name.split('/').any { it == ".." || it.isEmpty() }) return false
        return name == DB_ENTRY ||
            (name.startsWith("$PREFS/") && name.endsWith(".xml") && name.count { it == '/' } == 1) ||
            FILE_DIRS.any { name.startsWith("$FILES/$it/") } ||
            FILE_SINGLE.any { name == "$FILES/$it" }
    }

    private fun dbVersionOk(file: File): Boolean {
        if (file.length() < 100) return false
        val header = ByteArray(100)
        file.inputStream().use { if (it.read(header) != 100) return false }
        if (String(header, 0, 15, Charsets.US_ASCII) != "SQLite format 3") return false
        val version = ((header[60].toInt() and 0xFF) shl 24) or ((header[61].toInt() and 0xFF) shl 16) or
            ((header[62].toInt() and 0xFF) shl 8) or (header[63].toInt() and 0xFF)
        return version in 1..LIFTARM_DB_VERSION
    }

    fun stageImport(context: Context, input: InputStream): Boolean {
        val stage = File(context.noBackupFilesDir, PENDING)
        stage.deleteRecursively()
        stage.mkdirs()
        var manifest: Manifest? = null
        try {
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    if (!entry.isDirectory) {
                        if (name == MANIFEST) {
                            val bytes = zip.readBytes()
                            if (bytes.size <= MAX_MANIFEST_BYTES) manifest = Gson().fromJson(String(bytes, Charsets.UTF_8), Manifest::class.java)
                        } else if (allowed(name)) {
                            val out = File(stage, name)
                            if (!out.canonicalPath.startsWith(stage.canonicalPath + File.separator)) return fail(stage)
                            out.parentFile?.mkdirs()
                            out.outputStream().use { zip.copyTo(it) }
                        }
                    }
                    entry = zip.nextEntry
                }
            }
        } catch (e: Exception) {
            return fail(stage)
        }
        val m = manifest ?: return fail(stage)
        if (m.format !in 1..FORMAT || !dbVersionOk(File(stage, DB_ENTRY))) return fail(stage)
        File(stage, READY).writeText(m.filesDir.orEmpty())
        return true
    }

    private fun fail(stage: File): Boolean {
        stage.deleteRecursively()
        return false
    }

    fun restart(activity: Activity) {
        val launch = activity.packageManager.getLaunchIntentForPackage(activity.packageName) ?: return
        activity.startActivity(Intent.makeRestartActivityTask(launch.component))
        Runtime.getRuntime().exit(0)
    }

    fun applyPending(context: Context) {
        if (applyPendingErase(context)) return
        val stage = File(context.noBackupFilesDir, PENDING)
        if (!stage.exists()) return
        val ready = File(stage, READY)
        try {
            if (!ready.isFile) return
            val oldDir = ready.readText().trim()
            val newDir = context.filesDir.absolutePath
            val rewrite = oldDir.isNotEmpty() && oldDir != newDir
            val stagedDb = File(stage, DB_ENTRY)
            if (rewrite) rewriteDbPaths(stagedDb, oldDir, newDir)
            val db = context.getDatabasePath(DB_NAME)
            listOf("", "-wal", "-shm", "-journal").forEach { File(db.path + it).delete() }
            db.parentFile?.mkdirs()
            stagedDb.copyTo(db, overwrite = true)

            val prefs = prefsDir(context)
            prefs.listFiles { f -> f.isFile && f.name.endsWith(".xml") }?.forEach { it.delete() }
            prefs.mkdirs()
            File(stage, PREFS).listFiles()?.forEach { f ->
                val text = f.readText()
                File(prefs, f.name).writeText(if (rewrite) text.replace(oldDir, newDir) else text)
            }

            FILE_DIRS.forEach { dir ->
                val target = File(context.filesDir, dir)
                target.deleteRecursively()
                val source = File(stage, "$FILES/$dir")
                if (source.isDirectory && !source.renameTo(target)) source.copyRecursively(target, overwrite = true)
            }
            FILE_SINGLE.forEach { name ->
                val target = File(context.filesDir, name)
                target.delete()
                val source = File(stage, "$FILES/$name")
                if (source.isFile && !source.renameTo(target)) source.copyTo(target, overwrite = true)
            }
            result = Result.IMPORTED
        } catch (e: Exception) {
            android.util.Log.e("LiftBackup", "Import failed", e)
        } finally {
            stage.deleteRecursively()
        }
    }

    private fun rewriteDbPaths(file: File, oldDir: String, newDir: String) {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            val tables = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name != 'room_master_table'",
                null
            ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
            tables.forEach { table ->
                val columns = db.rawQuery("PRAGMA table_info(`$table`)", null).use { c ->
                    buildList { while (c.moveToNext()) if (c.getString(2).equals("TEXT", ignoreCase = true)) add(c.getString(1)) }
                }
                columns.forEach { col ->
                    db.execSQL("UPDATE `$table` SET `$col` = REPLACE(`$col`, ?, ?) WHERE `$col` LIKE ?", arrayOf(oldDir, newDir, "%$oldDir%"))
                }
            }
        }
    }
}
