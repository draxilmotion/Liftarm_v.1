package com.draxilmotion.liftarm.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.OutputStreamWriter

private const val MAX_PROFILE_BYTES = 40 * 1024 * 1024

class RcMocViewModel(application: Application) : AndroidViewModel(application) {
    private val _profiles = MutableStateFlow<List<RcProfile>>(emptyList())
    val profiles: StateFlow<List<RcProfile>> = _profiles.asStateFlow()

    private val gson = Gson()
    private val prefs = application.getSharedPreferences("RCMocPrefs", Context.MODE_PRIVATE)

    init {
        loadProfiles()
    }

    private fun loadProfiles() {
        val json = prefs.getString("profiles_list", null)
        if (!json.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<RcProfile>>() {}.type
                val loadedProfiles: List<RcProfile> = gson.fromJson(json, type)
                _profiles.value = loadedProfiles.sortedByDescending { it.isPinned }
                removeOrphanData(loadedProfiles.map { it.id.toString() }.toSet())
            } catch (e: Exception) {
                android.util.Log.e("RcMocViewModel", "Error parsing profiles list", e)
            }
        } else {
            _profiles.value = emptyList()
            removeOrphanData(emptySet())
        }
    }

    private fun removeOrphanData(ids: Set<String>) {
        val app = getApplication<Application>()
        val moc = app.getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
        val pattern = Regex("^(layout|rails|offsets|gp_configs)_(\\d+)$")
        val stale = moc.all.keys.filter { key -> pattern.matchEntire(key)?.let { it.groupValues[2] !in ids } == true }
        if (stale.isNotEmpty()) moc.edit().apply { stale.forEach { remove(it) } }.apply()
        val look = app.getSharedPreferences("rc_panel_look", Context.MODE_PRIVATE)
        val lookPattern = Regex("^(\\d+)_(theme|photo|dots)$")
        val staleLook = look.all.keys.filter { key -> lookPattern.matchEntire(key)?.let { it.groupValues[1] !in ids } == true }
        if (staleLook.isNotEmpty()) look.edit().apply { staleLook.forEach { remove(it) } }.apply()
    }

    private fun saveProfiles(list: List<RcProfile>) {
        val sortedList = list.sortedByDescending { it.isPinned }
        val json = gson.toJson(sortedList)
        prefs.edit().putString("profiles_list", json).apply()
        _profiles.value = sortedList
    }

    fun addProfile(name: String, comment: String, image: String?, tags: List<RcTag> = emptyList()) {
        val newProfile = RcProfile(nextProfileId(), name, comment, image, tags)
        com.draxilmotion.liftarm.util.LiftDiag.log("rc", "profile created ${newProfile.id}")
        val updatedList = _profiles.value + newProfile
        saveProfiles(updatedList)
    }

    private fun nextProfileId(): Long {
        val used = maxOf(_profiles.value.maxOfOrNull { it.id } ?: 0L, prefs.getLong("last_profile_id", 0L))
        val id = used + 1
        prefs.edit().putLong("last_profile_id", id).apply()
        return id
    }

    fun deleteProfile(profile: RcProfile) {
        val app = getApplication<Application>()
        val id = profile.id
        if (id > prefs.getLong("last_profile_id", 0L)) prefs.edit().putLong("last_profile_id", id).apply()
        app.getSharedPreferences("moc_prefs", Context.MODE_PRIVATE).edit()
            .remove("layout_$id").remove("rails_$id").remove("offsets_$id").remove("gp_configs_$id").apply()
        val look = RcPanelLookStore.load(app, id.toString())
        RcPanelLookStore.clear(app, id.toString())
        com.draxilmotion.liftarm.util.StorageUtils.deleteIfInternal(app, look.photoPath)
        com.draxilmotion.liftarm.util.StorageUtils.deleteIfInternal(app, profile.previewImage)
        saveProfiles(_profiles.value.filter { it.id != id })
        com.draxilmotion.liftarm.util.LiftDiag.log("rc", "profile deleted $id")
    }

    fun togglePin(profile: RcProfile) {
        val updatedList = _profiles.value.map {
            if (it.id == profile.id) it.copy(isPinned = !it.isPinned) else it
        }
        saveProfiles(updatedList)
    }

    fun updateProfile(profile: RcProfile, name: String, comment: String, image: String?, tags: List<RcTag>) {
        val old = _profiles.value.find { it.id == profile.id }?.previewImage
        if (old != image) com.draxilmotion.liftarm.util.StorageUtils.deleteIfInternal(getApplication<Application>(), old)
        val updatedList = _profiles.value.map {
            if (it.id == profile.id) it.copy(name = name, comment = comment, previewImage = image, tags = tags) else it
        }
        saveProfiles(updatedList)
    }

    fun clearSavedHub(profileId: Long, mac: String) {
        val updatedList = _profiles.value.map {
            if (it.id == profileId && it.savedHubMac == mac) it.copy(savedHubMac = null, savedHubName = null) else it
        }
        saveProfiles(updatedList)
    }

    fun saveHubToProfile(profileId: Long, mac: String, name: String) {
        val updatedList = _profiles.value.map {
            if (it.id == profileId) it.copy(savedHubMac = mac, savedHubName = name) else it
        }
        saveProfiles(updatedList)
    }

    fun exportProfile(context: Context, profile: RcProfile, uri: Uri) {
        try {
            val mocPrefs = context.getSharedPreferences("moc_prefs", Context.MODE_PRIVATE)
            val layoutJson = mocPrefs.getString("layout_${profile.id}", null)
            val railsJson = mocPrefs.getString("rails_${profile.id}", null)
            val offsetsJson = mocPrefs.getString("offsets_${profile.id}", null)
            val gpJson = mocPrefs.getString("gp_configs_${profile.id}", null)
            val look = RcPanelLookStore.load(context, profile.id.toString())

            val exportData = FullProfileExport(
                name = profile.name,
                comment = profile.comment,
                tags = profile.tags,
                layoutJson = layoutJson,
                railsJson = railsJson,
                offsetsJson = offsetsJson,
                gamepadConfigsJson = gpJson,
                imageBase64 = profile.previewImage?.let { encodePicture(context, it, 1024) },
                theme = look.theme,
                dots = look.dots,
                backgroundBase64 = look.photoPath?.let { encodePicture(context, it, 2048) }
            )

            val json = gson.toJson(exportData)
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    writer.write(json)
                }
            }
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(com.draxilmotion.liftarm.R.string.rc_export_done, profile.name), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
        } catch (e: Exception) {
            android.util.Log.e("RcMocViewModel", "Export failed", e)
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(com.draxilmotion.liftarm.R.string.rc_export_failed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR, long = true)
        }
    }

    private fun encodePicture(context: Context, source: String, maxSide: Int): String? {
        return try {
            val original = if (source.startsWith("/")) com.draxilmotion.liftarm.util.StorageUtils.decodeSampled(source, maxSide)
            else context.contentResolver.openInputStream(Uri.parse(source))?.use { android.graphics.BitmapFactory.decodeStream(it) }
            if (original == null) return null
            val scale = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height))
            val bitmap = if (scale < 1f) android.graphics.Bitmap.createScaledBitmap(original, (original.width * scale).toInt(), (original.height * scale).toInt(), true) else original
            val out = java.io.ByteArrayOutputStream()
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
            android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
        } catch (e: Exception) {
            android.util.Log.e("RcMocViewModel", "Picture not exported", e)
            null
        }
    }

    private fun decodePicture(context: Context, base64: String, profileId: Long, folder: String = "rc_previews"): String? = try {
        val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalArgumentException("Not an image")
        val dir = java.io.File(context.filesDir, folder).apply { mkdirs() }
        val file = java.io.File(dir, "profile_${profileId}_${System.currentTimeMillis()}.jpg")
        file.writeBytes(bytes)
        file.absolutePath
    } catch (e: Exception) {
        android.util.Log.e("RcMocViewModel", "Picture not imported", e)
        null
    }

    fun importProfile(context: Context, uri: Uri) {
        try {
            val fileName = getFileNameFromUri(context, uri)
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readNBytesCompat(MAX_PROFILE_BYTES + 1)
                if (bytes.size > MAX_PROFILE_BYTES) throw IllegalArgumentException("File too large")
                String(bytes, Charsets.UTF_8)
            } ?: throw IllegalArgumentException("Empty file")
            val importData: FullProfileExport = gson.fromJson(json, FullProfileExport::class.java)
                ?: throw IllegalArgumentException("Not a profile")
            checkJson(importData.layoutJson, object : TypeToken<List<RcWidget>>() {}.type)
            checkJson(importData.railsJson, object : TypeToken<List<LogicRail>>() {}.type)
            checkJson(importData.offsetsJson, object : TypeToken<Map<String, Int>>() {}.type)
            checkJson(importData.gamepadConfigsJson, object : TypeToken<Map<String, AxisConfig>>() {}.type)

            val newId = nextProfileId()
            val newProfile = RcProfile(
                id = newId,
                name = fileName ?: (importData.name as String?) ?: "RC",
                comment = (importData.comment as String?) ?: "",
                previewImage = importData.imageBase64?.let { decodePicture(context, it, newId) },
                tags = (importData.tags as List<RcTag>?).orEmpty().filter { (it.text as String?) != null }
            )
            saveProfiles(_profiles.value + newProfile)

            val editor = context.getSharedPreferences("moc_prefs", Context.MODE_PRIVATE).edit()
            importData.layoutJson?.let { editor.putString("layout_$newId", it) }
            importData.railsJson?.let { editor.putString("rails_$newId", it) }
            importData.offsetsJson?.let { editor.putString("offsets_$newId", it) }
            importData.gamepadConfigsJson?.let { editor.putString("gp_configs_$newId", it) }
            editor.apply()

            RcPanelLookStore.save(
                context, newId.toString(),
                RcPanelLook(
                    theme = importData.theme ?: "standard",
                    photoPath = importData.backgroundBase64?.let { decodePicture(context, it, newId, "rc_backgrounds") },
                    dots = importData.dots ?: true
                )
            )
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(com.draxilmotion.liftarm.R.string.rc_import_done, newProfile.name), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
        } catch (e: Exception) {
            android.util.Log.e("RcMocViewModel", "Import failed", e)
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(com.draxilmotion.liftarm.R.string.rc_import_failed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR, long = true)
        }
    }

    private fun checkJson(json: String?, type: java.lang.reflect.Type) {
        if (json != null) gson.fromJson<Any>(json, type)
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (out.size() < limit) {
            val n = read(buf, 0, minOf(buf.size, limit - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var fileName: String? = null
        try {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("RcMocViewModel", "Failed to get filename", e)
        }
        return fileName?.substringBeforeLast(".")
    }
}
