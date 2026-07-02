package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun getProjectById(id: Int): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectByIdSync(id: Int): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    // Resource files
    @Query("SELECT * FROM resource_files WHERE projectId = :projectId")
    fun getResourceFiles(projectId: Int): Flow<List<ResourceFileEntity>>

    @Query("SELECT * FROM resource_files WHERE projectId = :projectId")
    suspend fun getResourceFilesSync(projectId: Int): List<ResourceFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResourceFile(file: ResourceFileEntity): Long

    @Update
    suspend fun updateResourceFile(file: ResourceFileEntity)

    @Query("DELETE FROM resource_files WHERE projectId = :projectId AND fileName = :fileName")
    suspend fun deleteResourceFile(projectId: Int, fileName: String)
    
    @Query("DELETE FROM resource_files WHERE projectId = :projectId")
    suspend fun deleteResourceFilesByProject(projectId: Int)
}
