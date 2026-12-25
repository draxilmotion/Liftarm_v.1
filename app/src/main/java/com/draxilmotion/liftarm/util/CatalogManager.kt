package com.draxilmotion.liftarm.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.draxilmotion.liftarm.data.ColorInfo
import com.draxilmotion.liftarm.data.LegoColor
import com.draxilmotion.liftarm.data.LegoSet
import com.draxilmotion.liftarm.data.Part
import com.draxilmotion.liftarm.data.PartUsage
import com.draxilmotion.liftarm.data.PartUsageSearch
import com.draxilmotion.liftarm.data.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import kotlin.coroutines.coroutineContext

object CatalogManager {
    enum class Kind { LITE, FULL }
    enum class Event { INSTALLED, UPDATED, FAILED }

    data class Info(val kind: Kind, val updatedAt: Long, val bytes: Long)
    data class Progress(val kind: Kind, val percent: Int)

    const val PAGE_SIZE = 100
    const val PREF_MOBILE_DATA = "downloads_mobile_data"
    private const val PREFS = "mocai_settings"
    private const val BASE_URL = "https://cdn.rebrickable.com/media/downloads/"
    private const val UPDATE_EVERY_MS = 30L * 24 * 60 * 60 * 1000
    private val LITE_FILES = listOf("themes", "colors", "part_categories", "parts", "sets")
    private val FULL_FILES = LITE_FILES + listOf("inventories", "inventory_parts")

    private class Spec(val table: String, val columns: List<String>, val numbers: Set<String>, val flags: Set<String>)

    private val SPECS = mapOf(
        "themes" to Spec("themes", listOf("id", "name", "parent_id"), setOf("id", "parent_id"), emptySet()),
        "colors" to Spec("colors", listOf("id", "name", "rgb", "is_trans"), setOf("id"), setOf("is_trans")),
        "part_categories" to Spec("part_categories", listOf("id", "name"), setOf("id"), emptySet()),
        "parts" to Spec("parts", listOf("part_num", "name", "part_cat_id"), setOf("part_cat_id"), emptySet()),
        "sets" to Spec("sets", listOf("set_num", "name", "year", "theme_id", "num_parts", "img_url"), setOf("year", "theme_id", "num_parts"), emptySet()),
        "inventories" to Spec("inventories", listOf("id", "version", "set_num"), setOf("id", "version"), emptySet()),
        "inventory_parts" to Spec("inventory_parts", listOf("inventory_id", "part_num", "color_id", "quantity", "is_spare"), setOf("inventory_id", "color_id", "quantity"), setOf("is_spare"))
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }
    private val lock = Any()
    private var job: Job? = null
    private var db: SQLiteDatabase? = null

    private val _progress = MutableStateFlow<Progress?>(null)
    val progress: StateFlow<Progress?> = _progress
    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events: SharedFlow<Event> = _events

    private fun dir(context: Context) = File(context.noBackupFilesDir, "catalog").apply { mkdirs() }
    private fun dbFile(context: Context) = File(dir(context), "catalog.db")
    private fun metaFile(context: Context) = File(dir(context), "catalog.json")

    fun info(context: Context): Info? {
        val file = dbFile(context)
        val meta = metaFile(context)
        if (!file.exists() || !meta.exists()) return null
        return try {
            val o = JSONObject(meta.readText())
            Info(Kind.valueOf(o.getString("kind")), o.getLong("updated"), file.length())
        } catch (e: Exception) {
            null
        }
    }

    fun size(context: Context): Long = File(context.noBackupFilesDir, "catalog").listFiles()?.sumOf { it.length() } ?: 0L

    fun mobileDataAllowed(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(PREF_MOBILE_DATA, false)

    fun networkReady(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        return mobileDataAllowed(context) || !cm.isActiveNetworkMetered
    }

    fun isRunning(): Boolean = job?.isActive == true

    fun start(context: Context, kind: Kind) {
        if (isRunning()) return
        val app = context.applicationContext
        val update = info(app) != null
        _progress.value = Progress(kind, 0)
        job = scope.launch {
            try {
                build(app, kind)
                _events.tryEmit(if (update) Event.UPDATED else Event.INSTALLED)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(Event.FAILED)
            } finally {
                File(dir(app), "catalog.tmp").delete()
                File(dir(app), "catalog.tmp-journal").delete()
                _progress.value = null
            }
        }
    }

    fun cancel() {
        job?.cancel()
    }

    fun delete(context: Context) {
        cancel()
        synchronized(lock) {
            db?.close()
            db = null
            File(context.noBackupFilesDir, "catalog").deleteRecursively()
        }
    }

    fun maybeAutoUpdate(context: Context) {
        val current = info(context) ?: return
        if (isRunning()) return
        if (System.currentTimeMillis() - current.updatedAt < UPDATE_EVERY_MS) return
        if (!networkReady(context)) return
        start(context, current.kind)
    }

    suspend fun downloadSizes(): Map<Kind, Long>? = withContext(Dispatchers.IO) {
        try {
            val sizes = FULL_FILES.associateWith { remoteSize(it) }
            mapOf(Kind.LITE to LITE_FILES.sumOf { sizes[it] ?: 0L }, Kind.FULL to FULL_FILES.sumOf { sizes[it] ?: 0L })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun remoteSize(name: String): Long =
        client.newCall(Request.Builder().url("$BASE_URL$name.csv.gz").head().build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.header("Content-Length")?.toLongOrNull() ?: 0L
        }

    private suspend fun build(context: Context, kind: Kind) {
        val files = if (kind == Kind.FULL) FULL_FILES else LITE_FILES
        val sizes = files.map { name -> runCatching { remoteSize(name) }.getOrDefault(0L) }
        val total = sizes.sum().coerceAtLeast(1L)
        val tmp = File(dir(context), "catalog.tmp")
        tmp.delete()
        val out = SQLiteDatabase.openOrCreateDatabase(tmp, null)
        try {
            createTables(out)
            val partImages = HashMap<String, String>()
            var done = 0L
            files.forEachIndexed { i, name ->
                val start = done
                val request = Request.Builder().url("$BASE_URL$name.csv.gz").build()
                client.newCall(request).execute().use { response ->
                    val body = response.body
                    if (!response.isSuccessful || body == null) throw IOException("HTTP ${response.code}")
                    body.byteStream().use { raw ->
                        val counting = CountingStream(raw) { read ->
                            val percent = ((start + read) * 100 / total).toInt().coerceIn(0, 99)
                            if (percent != _progress.value?.percent) _progress.value = Progress(kind, percent)
                        }
                        val buffered = java.io.BufferedInputStream(counting)
                        buffered.mark(2)
                        val gzip = buffered.read() == 0x1f && buffered.read() == 0x8b
                        buffered.reset()
                        val stream: InputStream = if (gzip) GZIPInputStream(buffered) else buffered
                        stream.bufferedReader(Charsets.UTF_8).use { reader ->
                            importCsv(out, SPECS.getValue(name), reader, partImages)
                        }
                    }
                }
                done += sizes[i]
            }
            out.beginTransaction()
            try {
                val update = out.compileStatement("UPDATE parts SET img_url = ? WHERE part_num = ?")
                partImages.forEach { (part, url) ->
                    update.bindString(1, url)
                    update.bindString(2, part)
                    update.executeUpdateDelete()
                }
                out.setTransactionSuccessful()
            } finally {
                out.endTransaction()
            }
            out.execSQL("CREATE INDEX idx_sets_theme ON sets(theme_id)")
            out.execSQL("CREATE INDEX idx_inventories_set ON inventories(set_num)")
            out.execSQL("CREATE INDEX idx_inventory_parts_inv ON inventory_parts(inventory_id)")
        } finally {
            out.close()
        }
        coroutineContext.ensureActive()
        synchronized(lock) {
            db?.close()
            db = null
            val target = dbFile(context)
            target.delete()
            File(target.path + "-journal").delete()
            if (!tmp.renameTo(target)) throw IOException("rename failed")
            metaFile(context).writeText(JSONObject().put("kind", kind.name).put("updated", System.currentTimeMillis()).toString())
        }
    }

    private fun createTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE themes(id INTEGER PRIMARY KEY, name TEXT, parent_id INTEGER)")
        db.execSQL("CREATE TABLE colors(id INTEGER PRIMARY KEY, name TEXT, rgb TEXT, is_trans INTEGER)")
        db.execSQL("CREATE TABLE part_categories(id INTEGER PRIMARY KEY, name TEXT)")
        db.execSQL("CREATE TABLE parts(part_num TEXT PRIMARY KEY, name TEXT, part_cat_id INTEGER, img_url TEXT)")
        db.execSQL("CREATE TABLE sets(set_num TEXT PRIMARY KEY, name TEXT, year INTEGER, theme_id INTEGER, num_parts INTEGER, img_url TEXT)")
        db.execSQL("CREATE TABLE inventories(id INTEGER PRIMARY KEY, version INTEGER, set_num TEXT)")
        db.execSQL("CREATE TABLE inventory_parts(inventory_id INTEGER, part_num TEXT, color_id INTEGER, quantity INTEGER, is_spare INTEGER)")
    }

    private suspend fun importCsv(db: SQLiteDatabase, spec: Spec, reader: BufferedReader, partImages: HashMap<String, String>) {
        val row = ArrayList<String>(8)
        if (!readRecord(reader, row)) return
        val header = row.map { it.trim().lowercase() }
        val positions = spec.columns.map { header.indexOf(it) }
        val imageAt = if (spec.table == "inventory_parts") header.indexOf("img_url") else -1
        val partAt = header.indexOf("part_num")
        val sql = "INSERT OR REPLACE INTO ${spec.table}(${spec.columns.joinToString()}) VALUES(${spec.columns.joinToString { "?" }})"
        db.beginTransaction()
        try {
            val insert = db.compileStatement(sql)
            var count = 0
            while (readRecord(reader, row)) {
                if (row.size == 1 && row[0].isEmpty()) continue
                spec.columns.forEachIndexed { i, column ->
                    val value = positions[i].takeIf { it >= 0 && it < row.size }?.let { row[it] }
                    when {
                        value.isNullOrEmpty() -> insert.bindNull(i + 1)
                        column in spec.flags -> insert.bindLong(i + 1, if (value.startsWith("t", ignoreCase = true) || value == "1") 1L else 0L)
                        column in spec.numbers -> value.toLongOrNull()?.let { insert.bindLong(i + 1, it) } ?: insert.bindNull(i + 1)
                        else -> insert.bindString(i + 1, value)
                    }
                }
                insert.executeInsert()
                if (imageAt >= 0 && partAt >= 0 && imageAt < row.size && partAt < row.size) {
                    val url = row[imageAt]
                    if (url.isNotEmpty()) partImages.putIfAbsent(row[partAt], url)
                }
                if (++count % 5000 == 0) coroutineContext.ensureActive()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun readRecord(reader: BufferedReader, out: ArrayList<String>): Boolean {
        out.clear()
        val sb = StringBuilder()
        var inQuotes = false
        var started = false
        while (true) {
            val ch = reader.read()
            if (ch == -1) {
                if (!started) return false
                out.add(sb.toString())
                return true
            }
            started = true
            val c = ch.toChar()
            if (inQuotes) {
                if (c == '"') {
                    reader.mark(1)
                    val next = reader.read()
                    if (next == '"'.code) {
                        sb.append('"')
                    } else {
                        inQuotes = false
                        if (next != -1) reader.reset()
                    }
                } else {
                    sb.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        out.add(sb.toString())
                        sb.setLength(0)
                    }
                    '\n' -> {
                        out.add(sb.toString())
                        return true
                    }
                    '\r' -> Unit
                    else -> sb.append(c)
                }
            }
        }
    }

    private class CountingStream(input: InputStream, private val onRead: (Long) -> Unit) : FilterInputStream(input) {
        private var count = 0L

        override fun read(): Int {
            val b = super.read()
            if (b >= 0) {
                count++
                onRead(count)
            }
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = super.read(b, off, len)
            if (n > 0) {
                count += n
                onRead(count)
            }
            return n
        }
    }

    private fun open(context: Context): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        if (info(context) == null) return null
        return try {
            SQLiteDatabase.openDatabase(dbFile(context).path, null, SQLiteDatabase.OPEN_READONLY).also { db = it }
        } catch (e: Exception) {
            null
        }
    }

    private fun setOrder(sort: String): String = when (sort) {
        "year" -> "year ASC"
        "-year" -> "year DESC"
        "num_parts" -> "num_parts ASC"
        "-num_parts" -> "num_parts DESC"
        "set_num" -> "set_num ASC"
        "-set_num" -> "set_num DESC"
        "name" -> "name ASC"
        "-name" -> "name DESC"
        else -> "num_parts DESC"
    }

    private fun partOrder(sort: String): String = when (sort) {
        "-name" -> "name DESC"
        "part_num" -> "part_num ASC"
        "-part_num" -> "part_num DESC"
        else -> "name ASC"
    }

    fun searchSets(context: Context, query: String, themeId: Int?, year: Int?, sort: String, page: Int): List<LegoSet> = synchronized(lock) {
        val database = open(context) ?: return@synchronized emptyList()
        val like = "%${query.trim()}%"
        val where = StringBuilder("(name LIKE ? OR set_num LIKE ?)")
        val args = arrayListOf(like, like)
        if (themeId != null) {
            where.append(" AND (theme_id = ? OR theme_id IN (SELECT id FROM themes WHERE parent_id = ?))")
            args.add(themeId.toString())
            args.add(themeId.toString())
        }
        if (year != null) {
            where.append(" AND year = ?")
            args.add(year.toString())
        }
        val sql = "SELECT set_num, name, year, theme_id, num_parts, img_url FROM sets WHERE $where ORDER BY ${setOrder(sort)} LIMIT $PAGE_SIZE OFFSET ${(page - 1).coerceAtLeast(0) * PAGE_SIZE}"
        database.rawQuery(sql, args.toTypedArray()).use { c ->
            val list = ArrayList<LegoSet>()
            while (c.moveToNext()) {
                list.add(LegoSet(c.getString(0), c.getString(1) ?: "", c.getInt(2), c.getInt(3), c.getInt(4), c.getString(5)))
            }
            list
        }
    }

    fun searchParts(context: Context, query: String, categoryId: Int?, sort: String, page: Int): List<PartUsageSearch> = synchronized(lock) {
        val database = open(context) ?: return@synchronized emptyList()
        val like = "%${query.trim()}%"
        val where = StringBuilder("(name LIKE ? OR part_num LIKE ?)")
        val args = arrayListOf(like, like)
        if (categoryId != null) {
            where.append(" AND part_cat_id = ?")
            args.add(categoryId.toString())
        }
        val sql = "SELECT part_num, name, part_cat_id, img_url FROM parts WHERE $where ORDER BY ${partOrder(sort)} LIMIT $PAGE_SIZE OFFSET ${(page - 1).coerceAtLeast(0) * PAGE_SIZE}"
        database.rawQuery(sql, args.toTypedArray()).use { c ->
            val list = ArrayList<PartUsageSearch>()
            while (c.moveToNext()) {
                list.add(PartUsageSearch(c.getString(0), c.getString(1) ?: "", c.getString(3), if (c.isNull(2)) null else c.getInt(2), null, null))
            }
            list
        }
    }

    fun setParts(context: Context, setNum: String): List<PartUsage>? = synchronized(lock) {
        if (info(context)?.kind != Kind.FULL) return@synchronized null
        val database = open(context) ?: return@synchronized null
        val sql = """
            SELECT ip.part_num, p.name, ip.color_id, c.name, c.rgb, SUM(ip.quantity), ip.is_spare, p.img_url
            FROM inventory_parts ip
            JOIN inventories i ON i.id = ip.inventory_id
            LEFT JOIN parts p ON p.part_num = ip.part_num
            LEFT JOIN colors c ON c.id = ip.color_id
            WHERE i.set_num = ? AND i.version = (SELECT MIN(version) FROM inventories WHERE set_num = ?)
            GROUP BY ip.part_num, ip.color_id, ip.is_spare
        """.trimIndent()
        database.rawQuery(sql, arrayOf(setNum, setNum)).use { c ->
            val list = ArrayList<PartUsage>()
            while (c.moveToNext()) {
                val partNum = c.getString(0)
                list.add(
                    PartUsage(
                        part = Part(partNum, c.getString(1) ?: partNum, c.getString(7)),
                        color = ColorInfo(c.getInt(2), c.getString(3) ?: "", c.getString(4) ?: "000000"),
                        quantity = c.getInt(5),
                        isSpare = c.getInt(6) == 1
                    )
                )
            }
            list.takeIf { it.isNotEmpty() }
        }
    }

    fun themes(context: Context): List<Theme> = synchronized(lock) {
        val database = open(context) ?: return@synchronized emptyList()
        database.rawQuery("SELECT id, parent_id, name FROM themes", null).use { c ->
            val list = ArrayList<Theme>()
            while (c.moveToNext()) list.add(Theme(c.getInt(0), if (c.isNull(1)) null else c.getInt(1), c.getString(2) ?: ""))
            list
        }
    }

    fun partCategories(context: Context): List<Theme> = synchronized(lock) {
        val database = open(context) ?: return@synchronized emptyList()
        database.rawQuery("SELECT id, name FROM part_categories ORDER BY name", null).use { c ->
            val list = ArrayList<Theme>()
            while (c.moveToNext()) list.add(Theme(c.getInt(0), null, c.getString(1) ?: ""))
            list
        }
    }

    fun colors(context: Context): List<LegoColor> = synchronized(lock) {
        val database = open(context) ?: return@synchronized emptyList()
        database.rawQuery("SELECT id, name, rgb, is_trans FROM colors ORDER BY name", null).use { c ->
            val list = ArrayList<LegoColor>()
            while (c.moveToNext()) list.add(LegoColor(c.getInt(0), c.getString(1) ?: "", c.getString(2) ?: "000000", c.getInt(3) == 1))
            list
        }
    }

    fun theme(context: Context, id: Int): Theme? = themes(context).firstOrNull { it.id == id }
}
