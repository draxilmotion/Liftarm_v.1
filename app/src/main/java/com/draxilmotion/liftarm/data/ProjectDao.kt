package com.draxilmotion.liftarm.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Insert
    suspend fun insertProject(project: Project): Long

    @Delete
    suspend fun deleteProject(project: Project)

    @Update
    suspend fun updateProject(project: Project)

    @Query("UPDATE projects SET aiRenderUrl = :url WHERE id = :projectId")
    suspend fun setAiRender(projectId: Long, url: String?)

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProject(projectId: Long): Project?

    @Query("SELECT * FROM projects WHERE aiRenderUrl LIKE 'http%'")
    suspend fun getProjectsWithWebAiRender(): List<Project>

    @Query("SELECT (SELECT COUNT(*) FROM projects WHERE previewImageUrl = :path OR aiRenderUrl = :path) + (SELECT COUNT(*) FROM project_media WHERE url = :path)")
    suspend fun countFileUses(path: String): Int

    @Query("SELECT * FROM checklist_items WHERE projectId = :projectId")
    fun getChecklistItems(projectId: Long): Flow<List<ChecklistItem>>

    @Insert
    suspend fun insertChecklistItem(item: ChecklistItem)

    @Insert
    suspend fun insertChecklistItems(items: List<ChecklistItem>)

    @Update
    suspend fun updateChecklistItem(item: ChecklistItem)

    @Delete
    suspend fun deleteChecklistItem(item: ChecklistItem)

    @Query("SELECT * FROM project_notes WHERE projectId = :projectId ORDER BY timestamp DESC")
    fun getProjectNotes(projectId: Long): Flow<List<ProjectNote>>

    @Insert
    suspend fun insertNote(note: ProjectNote)

    @Insert
    suspend fun insertNotes(notes: List<ProjectNote>)

    @Update
    suspend fun updateNote(note: ProjectNote)

    @Delete
    suspend fun deleteNote(note: ProjectNote)

    @Query("SELECT * FROM project_media WHERE projectId = :projectId")
    fun getProjectMedia(projectId: Long): Flow<List<ProjectMedia>>

    @Insert
    suspend fun insertMedia(media: ProjectMedia)

    @Insert
    suspend fun insertMediaBatch(media: List<ProjectMedia>)

    @Delete
    suspend fun deleteMedia(media: ProjectMedia)

    @Query("SELECT * FROM user_parts")
    fun getAllUserParts(): Flow<List<UserPart>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserPart(part: UserPart)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserParts(parts: List<UserPart>)

    @Delete
    suspend fun deleteUserPart(part: UserPart)

    @Query("DELETE FROM user_parts")
    suspend fun clearAllUserParts()

    @Query("DELETE FROM owned_sets")
    suspend fun clearAllOwnedSets()

    @Query("SELECT * FROM set_parts WHERE setNum IN (SELECT setNum FROM owned_sets)")
    suspend fun getOwnedSetParts(): List<SetPart>

    @Query("SELECT * FROM owned_sets")
    fun getAllOwnedSets(): Flow<List<OwnedLegoSet>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOwnedSet(set: OwnedLegoSet)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOwnedSets(sets: List<OwnedLegoSet>)

    @Delete
    suspend fun deleteOwnedSet(set: OwnedLegoSet)

    @Query("UPDATE owned_sets SET quantity = :quantity WHERE setNum = :setNum")
    suspend fun updateOwnedSetQuantity(setNum: String, quantity: Int)

    @Query("""
        SELECT
        (SELECT COALESCE(SUM(quantity), 0) FROM user_parts) +
        (SELECT COALESCE(SUM(numParts * quantity), 0) FROM owned_sets)
    """)
    fun getTotalPartsCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM (
            SELECT partNum || '_' || colorId AS lot FROM user_parts
            UNION
            SELECT partNum || '_' || colorId AS lot FROM set_parts
            WHERE setNum IN (SELECT setNum FROM owned_sets)
        )
    """)
    fun getUniqueLotsCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM owned_sets")
    fun getTotalSetsCount(): Flow<Int>

    @Query("""
        SELECT colorName, SUM(quantity) as total
        FROM (
            SELECT colorName, quantity FROM user_parts
            UNION ALL
            SELECT sp.colorName AS colorName, sp.quantity * o.quantity AS quantity FROM set_parts sp
            JOIN owned_sets o ON sp.setNum = o.setNum
        )
        GROUP BY colorName
        ORDER BY total DESC LIMIT 5
    """)
    fun getTopColors(): Flow<List<ColorStat>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetParts(parts: List<SetPart>)

    @Query("SELECT COUNT(*) FROM set_parts WHERE setNum = :setNum")
    suspend fun getSetPartCount(setNum: String): Int
}
