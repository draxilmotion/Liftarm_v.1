package com.draxilmotion.liftarm.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val previewImageUrl: String? = null,
    val comment: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val stage: String = "Planning",
    val uiLayoutJson: String? = null,
    val aiRenderUrl: String? = null
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val text: String,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "project_notes",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ProjectNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "project_media",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ProjectMedia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val url: String,
    val type: String
)

@Entity(tableName = "owned_sets")
data class OwnedLegoSet(
    @PrimaryKey val setNum: String,
    val name: String,
    val year: Int,
    val themeId: Int,
    val numParts: Int,
    val setImgUrl: String?,

    @ColumnInfo(defaultValue = "1") val quantity: Int = 1
)

@Entity(
    tableName = "user_parts",
    indices = [Index(value = ["partNum", "colorId"], unique = true)]
)
data class UserPart(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partNum: String,
    val name: String,
    val quantity: Int,
    val colorId: String,
    val colorName: String,
    val colorRgb: String,
    val imageUrl: String?,
    val categoryId: Int? = null,
    val elementId: String? = null,
    val isColorError: Boolean = false,
    @ColumnInfo(defaultValue = "1") val imageColored: Boolean = true
)

@Entity(tableName = "set_parts")
data class SetPart(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val setNum: String,
    val partNum: String,
    val colorId: Int,
    val colorName: String,
    val quantity: Int,
    val imageUrl: String?,
    val name: String
)
