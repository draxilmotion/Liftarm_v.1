package com.draxilmotion.liftarm.util

import android.content.Context
import com.draxilmotion.liftarm.data.*
import com.google.gson.Gson
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ProjectExportManager {
    private val gson = Gson()
    private const val DATA_ENTRY = "project_data.json"
    private const val FORMAT = 1
    private const val ZIP_PREFIX = "zip:"
    private const val MAX_JSON_BYTES = 8L * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 2L * 1024 * 1024 * 1024
    private const val MAX_ENTRIES = 2000
    private const val AI_RENDER = "ai_render"
    private val mediaName = Regex("^(media_\\d+|preview|ai_render)\\.([a-z0-9]{1,5})$")

    data class ProjectBundle(
        val project: Project,
        val checklist: List<ChecklistItem>,
        val notes: List<ProjectNote>,
        val media: List<ProjectMedia>,
        val format: Int = FORMAT,
        val appVersion: String? = null
    )

    fun webLink(raw: String?): String? {
        val t = raw?.trim().orEmpty()
        if (t.isEmpty() || t.any { it.isWhitespace() }) return null
        if (t.startsWith("https://", true) || t.startsWith("http://", true)) return t.takeIf { it.substringAfter("://").isNotEmpty() }
        if (t.contains("://") || t.startsWith("/") || !t.contains('.')) return null
        return "https://$t"
    }

    private fun isWeb(url: String?) = url != null && (url.startsWith("https://", true) || url.startsWith("http://", true))

    private fun extensionOf(path: String, video: Boolean): String =
        path.substringAfterLast('.', "").lowercase().takeIf { it.matches(Regex("[a-z0-9]{1,5}")) } ?: if (video) "mp4" else "jpg"

    fun exportProject(context: Context, project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>, media: List<ProjectMedia>, outputStream: OutputStream) {
        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            val files = mutableListOf<Pair<String, File>>()
            val packed = mutableMapOf<String, String>()
            fun ref(url: String?, base: String, video: Boolean = false): String? = when {
                url == null -> null
                isWeb(url) -> url
                StorageUtils.isInternal(context, url) && File(url).canRead() -> {
                    val name = packed.getOrPut(File(url).canonicalPath) {
                        "$base.${extensionOf(url, video)}".also { files += it to File(url) }
                    }
                    ZIP_PREFIX + name
                }
                else -> null
            }
            val aiRender = project.aiRenderUrl?.takeIf { isWeb(it) }
            val exportedMedia = media.mapIndexedNotNull { i, m ->
                if (m.type == "link" || isWeb(m.url)) m else ref(m.url, "media_$i", m.type == "video")?.let { m.copy(url = it) }
            }
            val preview = ref(project.previewImageUrl, "preview")
            val bundle = ProjectBundle(project.copy(previewImageUrl = preview, aiRenderUrl = aiRender, uiLayoutJson = null), checklist, notes, exportedMedia, FORMAT, com.draxilmotion.liftarm.BuildConfig.VERSION_NAME)
            zos.putNextEntry(ZipEntry(DATA_ENTRY))
            zos.write(gson.toJson(bundle).toByteArray())
            zos.closeEntry()
            files.forEach { (name, file) ->
                zos.putNextEntry(ZipEntry(name))
                FileInputStream(file).use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    fun importProject(context: Context, inputStream: InputStream): ProjectBundle? {
        val folder = File(context.filesDir, "project_media").apply { mkdirs() }
        val extracted = mutableMapOf<String, File>()
        var json: String? = null
        var total = 0L
        var count = 0
        try {
            ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (++count > MAX_ENTRIES) throw IOException("Too many entries")
                    val name = entry.name
                    if (!entry.isDirectory) {
                        if (name == DATA_ENTRY) {
                            json = String(readLimited(zis, MAX_JSON_BYTES), Charsets.UTF_8)
                        } else {
                            val match = mediaName.matchEntire(name.lowercase())
                            if (match != null) {
                                val prefix = if (match.groupValues[1] == AI_RENDER) "ai_render_" else "project_img_"
                                val out = File(folder, "$prefix${java.util.UUID.randomUUID()}.${match.groupValues[2]}")
                                extracted[name.lowercase()] = out
                                FileOutputStream(out).use { os ->
                                    val buf = ByteArray(64 * 1024)
                                    while (true) {
                                        val n = zis.read(buf)
                                        if (n < 0) break
                                        total += n
                                        if (total > MAX_TOTAL_BYTES) throw IOException("Archive too large")
                                        os.write(buf, 0, n)
                                    }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val raw = json?.let { gson.fromJson(it, ProjectBundle::class.java) } ?: throw IOException("No project data")
            val used = mutableSetOf<String>()
            fun resolve(url: String?, legacyName: String?): String? {
                if (url == null) return null
                if (isWeb(url)) return url
                val key = when {
                    url.startsWith(ZIP_PREFIX) -> url.removePrefix(ZIP_PREFIX).lowercase()
                    legacyName != null -> extracted.keys.firstOrNull { it.substringBeforeLast('.') == legacyName }
                    else -> null
                } ?: return null
                val file = extracted[key] ?: return null
                used += key
                return file.absolutePath
            }
            val project = (raw.project as Project?) ?: throw IOException("No project")
            val bundle = ProjectBundle(
                project = project.copy(
                    id = 0,
                    name = (project.name as String?) ?: "Project",
                    stage = (project.stage as String?) ?: "Planning",
                    previewImageUrl = resolve(project.previewImageUrl, null),
                    uiLayoutJson = null,
                    aiRenderUrl = project.aiRenderUrl?.takeIf { isWeb(it) }?.let { webLink(it) }
                ),
                checklist = (raw.checklist as List<ChecklistItem>?).orEmpty().filter { (it.text as String?) != null },
                notes = (raw.notes as List<ProjectNote>?).orEmpty().filter { (it.content as String?) != null },
                media = (raw.media as List<ProjectMedia>?).orEmpty().mapNotNull { m ->
                    val type = (m.type as String?) ?: return@mapNotNull null
                    val url = (m.url as String?) ?: return@mapNotNull null
                    val resolved = if (type == "link") webLink(url) else resolve(url, "media_${m.id}")
                    resolved?.let { m.copy(url = it) }
                }
            )
            extracted.filterKeys { it !in used }.values.forEach { it.delete() }
            return bundle
        } catch (e: Exception) {
            extracted.values.forEach { it.delete() }
            android.util.Log.e("ProjectExport", "Import failed", e)
            return null
        }
    }

    private fun readLimited(input: InputStream, limit: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var read = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            read += n
            if (read > limit) throw IOException("Entry too large")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
}
