package com.example.data.db

import androidx.room.*
import com.example.data.model.AppProject
import com.example.data.model.ChatMessage
import com.example.data.model.BuildHistory
import com.example.data.model.AppTemplate
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    // --- Projects ---
    @Query("SELECT * FROM app_projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<AppProject>>

    @Query("SELECT * FROM app_projects WHERE id = :id LIMIT 1")
    fun getProjectById(id: String): Flow<AppProject?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: AppProject)

    @Update
    suspend fun updateProject(project: AppProject)

    @Query("DELETE FROM app_projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    // --- Chat Messages ---
    @Query("SELECT * FROM chat_messages WHERE projectId = :projectId ORDER BY timestamp ASC")
    fun getMessagesForProject(projectId: String): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages WHERE projectId = :projectId")
    suspend fun clearChatHistory(projectId: String)

    // --- Build History ---
    @Query("SELECT * FROM build_history WHERE projectId = :projectId ORDER BY timestamp DESC")
    fun getBuildsForProject(projectId: String): Flow<List<BuildHistory>>

    @Query("SELECT * FROM build_history ORDER BY timestamp DESC")
    fun getAllBuilds(): Flow<List<BuildHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuildHistory(build: BuildHistory)

    // --- App Templates ---
    @Query("SELECT * FROM app_templates")
    fun getAllTemplates(): Flow<List<AppTemplate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<AppTemplate>)
}
