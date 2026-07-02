package com.example.data

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjects()

    fun getProjectById(id: Int): Flow<ProjectEntity?> = projectDao.getProjectById(id)
    
    suspend fun getProjectByIdSync(id: Int): ProjectEntity? = projectDao.getProjectByIdSync(id)

    suspend fun insertProject(project: ProjectEntity): Long = projectDao.insertProject(project)

    suspend fun updateProject(project: ProjectEntity) = projectDao.updateProject(project)

    suspend fun deleteProject(project: ProjectEntity) {
        projectDao.deleteResourceFilesByProject(project.id)
        projectDao.deleteProject(project)
    }

    fun getResourceFiles(projectId: Int): Flow<List<ResourceFileEntity>> =
        projectDao.getResourceFiles(projectId)

    suspend fun getResourceFilesSync(projectId: Int): List<ResourceFileEntity> =
        projectDao.getResourceFilesSync(projectId)

    suspend fun insertResourceFile(file: ResourceFileEntity): Long =
        projectDao.insertResourceFile(file)

    suspend fun updateResourceFile(file: ResourceFileEntity) =
        projectDao.updateResourceFile(file)

    suspend fun deleteResourceFile(projectId: Int, fileName: String) =
        projectDao.deleteResourceFile(projectId, fileName)
}
