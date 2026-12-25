package com.draxilmotion.liftarm.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream

object StorageUtils {
    fun copyUriToInternalStorage(context: Context, uri: Uri, folderName: String = "project_media"): String? {
        val folder = File(context.filesDir, folderName)
        if (!folder.exists()) folder.mkdirs()
        val destFile = File(folder, "project_img_${java.util.UUID.randomUUID()}.${getFileExtension(context, uri)}")
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { inputStream ->
                FileOutputStream(destFile).use { outputStream -> inputStream.copyTo(outputStream) }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            destFile.delete()
            null
        }
    }

    fun isInternal(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank() || !path.startsWith("/")) return false
        return try {
            File(path).canonicalPath.startsWith(context.filesDir.canonicalPath + File.separator)
        } catch (e: Exception) {
            false
        }
    }

    private val downloadClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    fun downloadImage(context: Context, url: String, folderName: String, prefix: String, maxBytes: Long = 25L * 1024 * 1024): String? {
        val folder = File(context.filesDir, folderName).apply { mkdirs() }
        return try {
            downloadClient.newCall(okhttp3.Request.Builder().url(url).build()).execute().use { response ->
                val type = response.header("Content-Type").orEmpty().lowercase()
                val body = response.body
                if (!response.isSuccessful || body == null || !type.startsWith("image/")) return null
                val ext = when {
                    "png" in type -> "png"
                    "webp" in type -> "webp"
                    "gif" in type -> "gif"
                    else -> "jpg"
                }
                val file = File(folder, "${prefix}${java.util.UUID.randomUUID()}.$ext")
                var total = 0L
                body.byteStream().use { input ->
                    FileOutputStream(file).use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > maxBytes) {
                                output.close()
                                file.delete()
                                return null
                            }
                            output.write(buf, 0, n)
                        }
                    }
                }
                if (total > 0) file.absolutePath else { file.delete(); null }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun deleteIfInternal(context: Context, path: String?) {
        if (isInternal(context, path)) File(path!!).delete()
    }

    fun decodeSampled(path: String, maxSide: Int = 2048): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (e: Throwable) {
        null
    }

    data class StorageReport(val images: Long, val projectMedia: Long, val rc: Long, val database: Long, val catalog: Long, val other: Long) {
        val total: Long get() = images + projectMedia + rc + database + catalog + other
    }

    private fun sizeOf(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { sizeOf(it) } ?: 0L
    }

    fun storageReport(context: Context): StorageReport {
        val files = context.filesDir
        val dataDir = files.parentFile
        val images = sizeOf(File(files, "image_cache"))
        val external = sizeOf(context.getExternalFilesDir(null))
        val projectMedia = sizeOf(File(files, "project_media")) + sizeOf(File(files, "previews")) + external
        val rc = sizeOf(File(files, "rc_previews")) + sizeOf(File(files, "rc_backgrounds"))
        val database = sizeOf(dataDir?.let { File(it, "databases") })
        val all = sizeOf(files) + database + sizeOf(dataDir?.let { File(it, "shared_prefs") }) + sizeOf(dataDir?.let { File(it, "no_backup") }) + external
        val catalog = CatalogManager.size(context)
        val other = (all - images - projectMedia - rc - database - catalog).coerceAtLeast(0L)
        return StorageReport(images, projectMedia, rc, database, catalog, other)
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearPartImages(context: Context) {
        val loader = coil.Coil.imageLoader(context)
        loader.memoryCache?.clear()
        loader.diskCache?.clear()
    }

    private fun getFileExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri)
        val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?: uri.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.length in 1..5 }
        return ext?.lowercase()?.filter { it.isLetterOrDigit() }?.ifBlank { null } ?: if (mime?.startsWith("video") == true) "mp4" else "jpg"
    }
}
