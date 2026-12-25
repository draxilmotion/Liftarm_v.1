package com.draxilmotion.liftarm.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.draxilmotion.liftarm.data.*
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.util.ProjectExportManager
import com.draxilmotion.liftarm.util.StorageUtils
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.draxilmotion.liftarm.ui.design.LiftNotice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val AI_RENDER_PREFIX = "ai_render_"

class ProjectViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ProjectRepository
    val allProjects: StateFlow<List<Project>>
    val userParts: StateFlow<List<UserPart>>
    var importing by mutableStateOf(false)
        private set
    var importFailed by mutableStateOf(false)
    var addingMedia by mutableIntStateOf(0)
        private set
    private val aiRenderLock = Mutex()

    init {
        val dao = AppDatabase.getDatabase(application).projectDao()
        repository = ProjectRepository(dao)
        allProjects = repository.allProjects.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        userParts = repository.allUserParts.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList(),
        )
        syncAiRenders()
    }

    private fun syncAiRenders() {
        viewModelScope.launch {
            aiRenderLock.withLock {
                val app = getApplication<Application>()
                for (project in repository.getProjectsWithWebAiRender()) {
                    val web = project.aiRenderUrl ?: continue
                    var local: String? = null
                    var tries = 0
                    while (local == null && tries < 3) {
                        if (tries > 0) delay(10_000)
                        local = withContext(Dispatchers.IO) { StorageUtils.downloadImage(app, web, "project_media", AI_RENDER_PREFIX) }
                        tries++
                    }
                    if (local == null) continue
                    val current = repository.getProject(project.id)
                    if (current == null || current.aiRenderUrl != web) {
                        deleteFileIfUnused(local)
                        continue
                    }
                    val cover = current.previewImageUrl
                    val replaceCover = cover == null || java.io.File(cover).name.startsWith(AI_RENDER_PREFIX) || !StorageUtils.isInternal(app, cover)
                    repository.updateProject(current.copy(aiRenderUrl = null, previewImageUrl = if (replaceCover) local else cover))
                    repository.insertMedia(ProjectMedia(projectId = current.id, url = local, type = "photo"))
                }
            }
        }
    }

    private suspend fun deleteFileIfUnused(path: String?) {
        if (path == null) return
        val app = getApplication<Application>()
        if (!StorageUtils.isInternal(app, path)) return
        if (repository.countFileUses(path) == 0) withContext(Dispatchers.IO) { StorageUtils.deleteIfInternal(app, path) }
    }

    private val imageRegex = Regex("!\\[.*?\\]\\((.*?)\\)")

    private fun aiRenderOf(idea: String): String? = imageRegex.findAll(idea).lastOrNull()?.groupValues?.get(1)
        ?.trim()?.replace("https://pollinations.ai/", "https://image.pollinations.ai/")?.replace(" ", "%20")
        ?.let { ProjectExportManager.webLink(it) }

    private fun ideaText(idea: String): String = idea.replace(imageRegex, "").trim()

    fun addProject(name: String, aiIdea: String? = null, mechanismId: String? = null) {
        viewModelScope.launch {
            val projectId = repository.insertProject(Project(name = name, aiRenderUrl = aiIdea?.let { aiRenderOf(it) }))
            aiIdea?.let { repository.insertNote(ProjectNote(projectId = projectId, content = ideaText(it))) }
            mechanismId?.let { repository.insertNote(ProjectNote(projectId = projectId, content = com.draxilmotion.liftarm.ui.tools.mechanismNote(it))) }
            if (aiIdea != null) syncAiRenders()
        }
    }

    fun addAiIdea(projectId: Long, idea: String) {
        viewModelScope.launch {
            repository.insertNote(ProjectNote(projectId = projectId, content = ideaText(idea)))
            aiRenderOf(idea)?.let {
                repository.setAiRender(projectId, it)
                syncAiRenders()
            }
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            val media = repository.getProjectMedia(project.id).first()
            repository.deleteProject(project)
            (media.map { it.url } + listOfNotNull(project.previewImageUrl, project.aiRenderUrl)).distinct().forEach { deleteFileIfUnused(it) }
        }
    }

    fun setPreviewFromUri(project: Project, uri: android.net.Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val path = withContext(Dispatchers.IO) { StorageUtils.copyUriToInternalStorage(app, uri, "previews") } ?: return@launch
            repository.updateProject(project.copy(previewImageUrl = path))
            deleteFileIfUnused(project.previewImageUrl)
        }
    }

    fun updateProject(project: Project) {
        viewModelScope.launch {
            repository.updateProject(project)
        }
    }

    fun getChecklist(projectId: Long): Flow<List<ChecklistItem>> = repository.getChecklistItems(projectId)

    fun addTask(projectId: Long, text: String) {
        viewModelScope.launch {
            repository.insertChecklistItem(ChecklistItem(projectId = projectId, text = text))
        }
    }

    fun toggleTask(item: ChecklistItem) {
        viewModelScope.launch {
            repository.updateChecklistItem(item.copy(isCompleted = !item.isCompleted))
        }
    }

    fun deleteTask(item: ChecklistItem) {
        viewModelScope.launch {
            repository.deleteChecklistItem(item)
        }
    }

    fun getNotes(projectId: Long): Flow<List<ProjectNote>> = repository.getProjectNotes(projectId)

    fun addMechanism(projectId: Long, mechanismId: String) {
        viewModelScope.launch {
            repository.insertNote(ProjectNote(projectId = projectId, content = com.draxilmotion.liftarm.ui.tools.mechanismNote(mechanismId)))
        }
    }

    fun addNote(projectId: Long, content: String) {
        viewModelScope.launch {
            repository.insertNote(ProjectNote(projectId = projectId, content = content.trim()))
        }
    }


    fun updateNote(note: ProjectNote) {
        viewModelScope.launch {
            repository.updateNote(note)
        }
    }

    fun deleteNote(note: ProjectNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun getMedia(projectId: Long): Flow<List<ProjectMedia>> = repository.getProjectMedia(projectId)

    fun addMedia(projectId: Long, url: String, type: String) {
        viewModelScope.launch {
            repository.insertMedia(ProjectMedia(projectId = projectId, url = url, type = type))
        }
    }

    fun addMediaFromUris(projectId: Long, uris: List<android.net.Uri>, forcedType: String? = null, deleteSource: java.io.File? = null) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            addingMedia += uris.size
            try {
                val items = withContext(Dispatchers.IO) {
                    val copied = uris.mapNotNull { uri ->
                        val type = forcedType ?: if (app.contentResolver.getType(uri)?.startsWith("video") == true) "video" else "photo"
                        StorageUtils.copyUriToInternalStorage(app, uri, "project_media")?.let { ProjectMedia(projectId = projectId, url = it, type = type) }
                    }
                    deleteSource?.delete()
                    copied
                }
                if (items.isNotEmpty()) repository.insertMediaBatch(items)
                if (items.size < uris.size) LiftNotice.show(app.getString(R.string.projects_media_failed, uris.size - items.size), LiftNotice.Kind.WARNING)
            } finally {
                addingMedia -= uris.size
            }
        }
    }

    fun deleteMedia(media: ProjectMedia) {
        viewModelScope.launch {
            repository.deleteMedia(media)
            deleteFileIfUnused(media.url)
        }
    }

    fun addUserPart(part: UserPart) {
        viewModelScope.launch {
            repository.insertUserPart(part)
        }
    }

    fun deleteUserParts(parts: List<UserPart>) {
        viewModelScope.launch {
            parts.forEach { repository.deleteUserPart(it) }
        }
    }

    fun deleteUserPart(part: UserPart) {
        viewModelScope.launch {
            repository.deleteUserPart(part)
        }
    }

    fun exportProject(uri: android.net.Uri, project: Project, checklist: List<ChecklistItem>, notes: List<ProjectNote>, media: List<ProjectMedia>, onFinished: () -> Unit) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val error = withContext(Dispatchers.IO) {
                try {
                    val stream = app.contentResolver.openOutputStream(uri) ?: throw java.io.IOException(app.getString(R.string.projects_export_no_file))
                    stream.use { ProjectExportManager.exportProject(app, project, checklist, notes, media, it) }
                    null
                } catch (e: Exception) {
                    e.message ?: ""
                }
            }
            onFinished()
            if (error == null) LiftNotice.show(app.getString(R.string.export_done), LiftNotice.Kind.SUCCESS)
            else LiftNotice.show(app.getString(R.string.projects_export_error, error), LiftNotice.Kind.ERROR)
        }
    }

    fun importProject(uri: android.net.Uri) {
        if (importing) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            importing = true
            val bundle = try {
                withContext(Dispatchers.IO) {
                    try {
                        app.contentResolver.openInputStream(uri)?.use { ProjectExportManager.importProject(app, it) }
                    } catch (e: Exception) {
                        null
                    }
                }
            } finally {
                importing = false
            }
            if (bundle == null) {
                importFailed = true
                return@launch
            }
            val newProjectId = repository.insertProject(bundle.project.copy(id = 0))
            repository.insertChecklistItems(bundle.checklist.map { it.copy(id = 0, projectId = newProjectId) })
            repository.insertNotes(bundle.notes.map { it.copy(id = 0, projectId = newProjectId) })
            repository.insertMediaBatch(bundle.media.map { it.copy(id = 0, projectId = newProjectId) })
            LiftNotice.show(app.getString(R.string.projects_import_done, bundle.project.name), LiftNotice.Kind.SUCCESS)
            if (bundle.project.aiRenderUrl?.startsWith("http") == true) syncAiRenders()
        }
    }
}
