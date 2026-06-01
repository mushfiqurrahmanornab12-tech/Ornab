package com.example.data.repository

import com.example.data.db.ProjectDao
import com.example.data.model.AppProject
import com.example.data.model.ChatMessage
import com.example.data.model.BuildHistory
import com.example.data.model.AppTemplate
import kotlinx.coroutines.flow.Flow

class AppProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<AppProject>> = projectDao.getAllProjects()
    val allBuilds: Flow<List<BuildHistory>> = projectDao.getAllBuilds()
    val allTemplates: Flow<List<AppTemplate>> = projectDao.getAllTemplates()

    fun getProject(id: String): Flow<AppProject?> = projectDao.getProjectById(id)
    
    fun getMessagesForProject(projectId: String): Flow<List<ChatMessage>> = 
        projectDao.getMessagesForProject(projectId)
        
    fun getBuildsForProject(projectId: String): Flow<List<BuildHistory>> = 
        projectDao.getBuildsForProject(projectId)

    suspend fun insertProject(project: AppProject) = 
        projectDao.insertProject(project)

    suspend fun updateProject(project: AppProject) = 
        projectDao.updateProject(project)

    suspend fun deleteProject(id: String) = 
        projectDao.deleteProjectById(id)

    suspend fun insertChatMessage(message: ChatMessage) = 
        projectDao.insertChatMessage(message)

    suspend fun clearChatHistory(projectId: String) = 
        projectDao.clearChatHistory(projectId)

    suspend fun insertBuildHistory(build: BuildHistory) = 
        projectDao.insertBuildHistory(build)

    suspend fun insertTemplates(templates: List<AppTemplate>) = 
        projectDao.insertTemplates(templates)
}
