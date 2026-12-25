package com.draxilmotion.liftarm.data

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<Project>> = projectDao.getAllProjects()

    suspend fun insertProject(project: Project): Long = projectDao.insertProject(project)
    suspend fun deleteProject(project: Project) = projectDao.deleteProject(project)
    suspend fun updateProject(project: Project) = projectDao.updateProject(project)
    suspend fun setAiRender(projectId: Long, url: String?) = projectDao.setAiRender(projectId, url)
    suspend fun getProject(projectId: Long): Project? = projectDao.getProject(projectId)
    suspend fun getProjectsWithWebAiRender(): List<Project> = projectDao.getProjectsWithWebAiRender()
    suspend fun countFileUses(path: String): Int = projectDao.countFileUses(path)

    fun getChecklistItems(projectId: Long): Flow<List<ChecklistItem>> = projectDao.getChecklistItems(projectId)
    suspend fun insertChecklistItem(item: ChecklistItem) = projectDao.insertChecklistItem(item)
    suspend fun insertChecklistItems(items: List<ChecklistItem>) = projectDao.insertChecklistItems(items)
    suspend fun updateChecklistItem(item: ChecklistItem) = projectDao.updateChecklistItem(item)
    suspend fun deleteChecklistItem(item: ChecklistItem) = projectDao.deleteChecklistItem(item)

    fun getProjectNotes(projectId: Long): Flow<List<ProjectNote>> = projectDao.getProjectNotes(projectId)
    suspend fun insertNote(note: ProjectNote) = projectDao.insertNote(note)
    suspend fun insertNotes(notes: List<ProjectNote>) = projectDao.insertNotes(notes)
    suspend fun updateNote(note: ProjectNote) = projectDao.updateNote(note)
    suspend fun deleteNote(note: ProjectNote) = projectDao.deleteNote(note)

    fun getProjectMedia(projectId: Long): Flow<List<ProjectMedia>> = projectDao.getProjectMedia(projectId)
    suspend fun insertMedia(media: ProjectMedia) = projectDao.insertMedia(media)
    suspend fun insertMediaBatch(media: List<ProjectMedia>) = projectDao.insertMediaBatch(media)
    suspend fun deleteMedia(media: ProjectMedia) = projectDao.deleteMedia(media)

    val allUserParts: Flow<List<UserPart>> = projectDao.getAllUserParts()
    suspend fun insertUserPart(part: UserPart) = projectDao.insertUserPart(part)
    suspend fun insertUserParts(parts: List<UserPart>) = projectDao.insertUserParts(parts)
    suspend fun deleteUserPart(part: UserPart) = projectDao.deleteUserPart(part)
    suspend fun clearUserParts() = projectDao.clearAllUserParts()
    suspend fun clearOwnedSets() = projectDao.clearAllOwnedSets()
    suspend fun getOwnedSetParts(): List<SetPart> = projectDao.getOwnedSetParts()

    val allOwnedSets: Flow<List<OwnedLegoSet>> = projectDao.getAllOwnedSets()
    suspend fun insertOwnedSet(set: OwnedLegoSet) = projectDao.insertOwnedSet(set)
    suspend fun insertOwnedSets(sets: List<OwnedLegoSet>) = projectDao.insertOwnedSets(sets)
    suspend fun deleteOwnedSet(set: OwnedLegoSet) = projectDao.deleteOwnedSet(set)
    suspend fun updateOwnedSetQuantity(setNum: String, quantity: Int) = projectDao.updateOwnedSetQuantity(setNum, quantity)

    val totalPartsCount: Flow<Int> = projectDao.getTotalPartsCount()
    val uniqueLotsCount: Flow<Int> = projectDao.getUniqueLotsCount()
    val totalSetsCount: Flow<Int> = projectDao.getTotalSetsCount()
    val topColors: Flow<List<ColorStat>> = projectDao.getTopColors()

    suspend fun insertSetParts(parts: List<SetPart>) = projectDao.insertSetParts(parts)
    suspend fun getSetPartCount(setNum: String): Int = projectDao.getSetPartCount(setNum)
}
