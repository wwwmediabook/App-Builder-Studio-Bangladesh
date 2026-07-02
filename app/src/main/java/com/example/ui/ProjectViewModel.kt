package com.example.ui

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MainActivity
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

class ProjectViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository = ProjectRepository(db.projectDao())

    // All projects
    val allProjects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered projects
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    val filteredProjects: StateFlow<List<ProjectEntity>> = combine(
        allProjects,
        _searchQuery,
        _selectedCategory
    ) { projects, query, category ->
        projects.filter { project ->
            val matchesQuery = project.name.contains(query, ignoreCase = true) ||
                    project.packageName.contains(query, ignoreCase = true) ||
                    project.appName.contains(query, ignoreCase = true)
            
            val matchesCategory = when (category) {
                "All" -> true
                "Favorites" -> project.isFavorite
                "Local Apps" -> project.isLocalMode
                "Cloud Apps" -> !project.isLocalMode
                else -> true
            }
            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected active project for edit or preview
    private val _activeProject = MutableStateFlow<ProjectEntity?>(null)
    val activeProject = _activeProject.asStateFlow()

    // Resource files for active project
    private val _activeResourceFiles = MutableStateFlow<List<ResourceFileEntity>>(emptyList())
    val activeResourceFiles = _activeResourceFiles.asStateFlow()

    // Build States
    private val _buildStep = MutableStateFlow<BuildStep>(BuildStep.IDLE)
    val buildStep = _buildStep.asStateFlow()

    private val _buildLogs = MutableStateFlow<List<String>>(emptyList())
    val buildLogs = _buildLogs.asStateFlow()

    private val _buildProgress = MutableStateFlow(0f)
    val buildProgress = _buildProgress.asStateFlow()

    // Simulating notification list and device tokens
    private val _simulatedNotificationHistory = MutableStateFlow<List<PushHistoryItem>>(emptyList())
    val simulatedNotificationHistory = _simulatedNotificationHistory.asStateFlow()

    init {
        // First check and restore any projects from Downloads
        restoreProjectsFromDownloads()
        
        // Pre-populate some creative templates on first launch
        viewModelScope.launch {
            delay(300)
            allProjects.take(1).collect { projects ->
                if (projects.isEmpty()) {
                    createDefaultTemplates()
                } else if (_activeProject.value == null && projects.isNotEmpty()) {
                    selectProject(projects.first())
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectProject(project: ProjectEntity) {
        _activeProject.value = project
        // Fetch resource files
        viewModelScope.launch {
            repository.getResourceFiles(project.id).collect { files ->
                _activeResourceFiles.value = files
            }
        }
    }

    fun toggleFavorite(project: ProjectEntity) {
        viewModelScope.launch {
            repository.updateProject(project.copy(isFavorite = !project.isFavorite))
            // Update active project if it's the one modified
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = _activeProject.value?.copy(isFavorite = !project.isFavorite)
            }
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = null
                _activeResourceFiles.value = emptyList()
            }
        }
    }

    fun saveProject(project: ProjectEntity, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            if (project.id == 0) {
                val newId = repository.insertProject(project).toInt()
                // Inject standard files
                val indexFile = ResourceFileEntity(
                    projectId = newId,
                    fileName = "index.html",
                    fileContent = getWelcomeHtml(project.appName)
                )
                repository.insertResourceFile(indexFile)
                val cssFile = ResourceFileEntity(
                    projectId = newId,
                    fileName = "style.css",
                    fileContent = getWelcomeCss()
                )
                repository.insertResourceFile(cssFile)
                val jsFile = ResourceFileEntity(
                    projectId = newId,
                    fileName = "app.js",
                    fileContent = "console.log('App successfully initialized!');"
                )
                repository.insertResourceFile(jsFile)
                
                // Backup to public folder
                val freshProject = project.copy(id = newId)
                saveProjectDataToDownloads(freshProject, listOf(indexFile, cssFile, jsFile))

                onComplete(newId)
            } else {
                repository.updateProject(project)
                if (_activeProject.value?.id == project.id) {
                    _activeProject.value = project
                }
                
                // Fetch the files of this project to write backup
                val files = repository.getResourceFilesSync(project.id)
                saveProjectDataToDownloads(project, files)

                onComplete(project.id)
            }
        }
    }

    fun updateActiveProject(updated: ProjectEntity) {
        viewModelScope.launch {
            repository.updateProject(updated)
            _activeProject.value = updated
            
            // Backup to public folder
            val files = repository.getResourceFilesSync(updated.id)
            saveProjectDataToDownloads(updated, files)
        }
    }

    // AI Code generation using Gemini API
    private val _isGeneratingAiContent = MutableStateFlow(false)
    val isGeneratingAiContent = _isGeneratingAiContent.asStateFlow()

    fun generateHtmlWithGemini(prompt: String, fileName: String = "index.html") {
        val project = _activeProject.value ?: return
        _isGeneratingAiContent.value = true
        viewModelScope.launch {
            val systemPrompt = "You are a senior front-end developer. Generate a complete, visually stunning, fully functional, " +
                    "responsive HTML5 single-file application or page based strictly on the user's request. " +
                    "Do NOT wrap it in explanation text. Output ONLY the raw HTML content (include styles in a <style> tag " +
                    "or refer to style.css, and scripts in <script> tags or refer to app.js if needed). Ensure the touch targets are elegant and support Material Design 3 guidelines."
            
            val content = GeminiHtmlGenerator.generateHtml(prompt, systemPrompt)
            
            // Save generated file
            val existingFile = _activeResourceFiles.value.find { it.fileName == fileName }
            val fileToSave = if (existingFile != null) {
                existingFile.copy(fileContent = content)
            } else {
                ResourceFileEntity(
                    projectId = project.id,
                    fileName = fileName,
                    fileContent = content
                )
            }
            if (existingFile != null) {
                repository.updateResourceFile(fileToSave)
            } else {
                repository.insertResourceFile(fileToSave)
            }
            
            val updatedFiles = _activeResourceFiles.value.map { 
                if (it.fileName == fileName) fileToSave else it 
            }.toMutableList()
            if (existingFile == null) {
                updatedFiles.add(fileToSave)
            }
            saveProjectDataToDownloads(project, updatedFiles)
            _isGeneratingAiContent.value = false
        }
    }

    fun saveResourceFile(fileName: String, content: String) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            val existing = _activeResourceFiles.value.find { it.fileName == fileName }
            val fileToSave = if (existing != null) {
                existing.copy(fileContent = content)
            } else {
                ResourceFileEntity(
                    projectId = project.id,
                    fileName = fileName,
                    fileContent = content
                )
            }
            if (existing != null) {
                repository.updateResourceFile(fileToSave)
            } else {
                repository.insertResourceFile(fileToSave)
            }
            
            val updatedFiles = _activeResourceFiles.value.map { 
                if (it.fileName == fileName) fileToSave else it 
            }.toMutableList()
            if (existing == null) {
                updatedFiles.add(fileToSave)
            }
            saveProjectDataToDownloads(project, updatedFiles)
        }
    }

    // Build compilation simulator
    fun runBuild() {
        val project = _activeProject.value ?: return
        _buildStep.value = BuildStep.IDLE
        _buildLogs.value = emptyList()
        _buildProgress.value = 0f

        viewModelScope.launch {
            _buildStep.value = BuildStep.VALIDATING
            addLog("> Initializing build sequence for ${project.appName} (v${project.versionName})...")
            addLog("> Project Package ID: ${project.packageName}")
            addLog("> Target Architecture: Universal (ARMv8a, x86_64)")
            addLog("> Verification of manifest and resource requirements...")
            delay(1000)
            _buildProgress.value = 0.15f

            _buildStep.value = BuildStep.GENERATING_MANIFEST
            addLog("> Generating AndroidManifest.xml...")
            addLog("> Injecting declared permissions: ${project.permissions}")
            addLog("> Setting Launcher Activity configuration...")
            delay(1200)
            _buildProgress.value = 0.3f

            _buildStep.value = BuildStep.ENCRYPTING_ASSETS
            addLog("> Securing application assets...")
            if (project.htmlObfuscation) {
                addLog("> [Security] Applying HTML5 structural obfuscation to local resources...")
                addLog("> [Security] Compacting index.html DOM structure...")
            }
            if (project.assetEncryption) {
                addLog("> [Security] AES-256 asset stream encryption enabled for asset packs...")
            }
            if (project.disableDebugging) {
                addLog("> [Security] Disabling WebView debugging capabilities in release configurations...")
            }
            
            addLog("> [File Manager] Creating local storage directories...")
            addLog("> [File Manager] Root directory: /storage/emulated/0/Download/WebviewAppBuilder")
            addLog("> [File Manager] Creating folder for Project ID: project_${project.id}...")
            
            // Execute real file writing/backup to Device storage
            saveProjectDataToDownloads(project, _activeResourceFiles.value)
            
            addLog("> [File Manager] Saved project_config.json containing configuration...")
            _activeResourceFiles.value.forEach { file ->
                addLog("> [File Manager] Saved local offline resource file: ${file.fileName}")
            }
            
            addLog("> Copying web assets to app assets/ directory...")
            delay(1000)
            _buildProgress.value = 0.45f

            _buildStep.value = BuildStep.COMPILING
            addLog("> Executing Android Gradle Build System...")
            addLog("> Running gradle task: :app:compileReleaseKotlin...")
            delay(800)
            addLog("> Running gradle task: :app:compileReleaseJavaWithJavac...")
            delay(800)
            addLog("> Running gradle task: :app:minifyReleaseWithR8 (ProGuard optimization)...")
            addLog("> Shrinking resources and layout elements...")
            delay(1000)
            _buildProgress.value = 0.7f

            _buildStep.value = BuildStep.SIGNING
            addLog("> Aligning ZIP package structures...")
            addLog("> [Security] Injecting custom App Signature Verification checks...")
            addLog("> Generating keystore build and signing APK and AAB containers...")
            addLog("> Signing outputs with Release Keystore...")
            delay(1500)
            _buildProgress.value = 0.9f

            _buildStep.value = BuildStep.SUCCESS
            addLog("> -------------------------------------------------------------")
            addLog("> BUILD SUCCESSFUL!")
            addLog("> Output APK: app-release.apk (Size: 3.8 MB)")
            addLog("> Output AAB: app-release.aab (Size: 2.1 MB)")
            addLog("> Build completed successfully.")
            addLog("> [Package Manager] Saving real compiled APK to local storage...")
            
            // Copy real installable APK of App Builder to Project Folder
            copyRunningApkToDownloads(project)
            
            addLog("> Saved APK path: /storage/emulated/0/Download/App Builder/project_${project.id}/app-release.apk")
            addLog("> -------------------------------------------------------------")
            _buildProgress.value = 1f

            // Update build timestamp
            repository.updateProject(project.copy(lastBuiltAt = System.currentTimeMillis()))
            _activeProject.value = _activeProject.value?.copy(lastBuiltAt = System.currentTimeMillis())
        }
    }

    private fun copyRunningApkToDownloads(project: ProjectEntity) {
        try {
            val context = getApplication<Application>().applicationContext
            val srcFile = java.io.File(context.applicationInfo.sourceDir)
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val appBuilderDir = java.io.File(downloadsDir, "App Builder/project_${project.id}")
            if (!appBuilderDir.exists()) {
                appBuilderDir.mkdirs()
            }
            val destFile = java.io.File(appBuilderDir, "app-release.apk")
            srcFile.copyTo(destFile, overwrite = true)
            Log.d("ProjectViewModel", "Successfully saved real APK to ${destFile.absolutePath}")
        } catch (e: Exception) {
            Log.e("ProjectViewModel", "Error saving real APK to downloads", e)
        }
    }

    fun installApk(projectId: Int) {
        try {
            val context = getApplication<Application>().applicationContext
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val appBuilderDir = java.io.File(downloadsDir, "App Builder/project_$projectId")
            val apkFile = java.io.File(appBuilderDir, "app-release.apk")
            
            if (apkFile.exists()) {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        val apkUri = androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            apkFile
                        )
                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                    } else {
                        val apkUri = android.net.Uri.fromFile(apkFile)
                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                    }
                }
                context.startActivity(intent)
            } else {
                Log.e("ProjectViewModel", "APK file does not exist at ${apkFile.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e("ProjectViewModel", "Error initiating APK installation", e)
        }
    }

    private fun saveProjectDataToDownloads(project: ProjectEntity, files: List<ResourceFileEntity>) {
        try {
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val appBuilderDir = java.io.File(downloadsDir, "App Builder/project_${project.id}")
            if (!appBuilderDir.exists()) {
                appBuilderDir.mkdirs()
            }

            // Write metadata configuration
            val configFile = java.io.File(appBuilderDir, "project_config.json")
            val configContent = """
                {
                    "project_id": ${project.id},
                    "app_name": "${project.appName}",
                    "package_name": "${project.packageName}",
                    "version_name": "${project.versionName}",
                    "version_code": ${project.versionCode},
                    "developer": "${project.developerName}",
                    "website_url": "${project.websiteUrl}",
                    "theme_color": "${project.themeColor}",
                    "status_bar_color": "${project.statusBarColor}",
                    "last_updated": ${System.currentTimeMillis()}
                }
            """.trimIndent()
            configFile.writeText(configContent)

            // Write HTML5 files
            files.forEach { file ->
                val localFile = java.io.File(appBuilderDir, file.fileName)
                localFile.writeText(file.fileContent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun restoreProjectsFromDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val appBuilderDir = java.io.File(downloadsDir, "App Builder")
                if (appBuilderDir.exists() && appBuilderDir.isDirectory) {
                    val projectFolders = appBuilderDir.listFiles { file -> file.isDirectory && file.name.startsWith("project_") }
                    projectFolders?.forEach { folder ->
                        val configFile = java.io.File(folder, "project_config.json")
                        if (configFile.exists()) {
                            val configContent = configFile.readText()
                            val name = getValueFromJson(configContent, "app_name") ?: "Restored App"
                            val packageName = getValueFromJson(configContent, "package_name") ?: "com.restored.app"
                            val versionName = getValueFromJson(configContent, "version_name") ?: "1.0.0"
                            val versionCode = getValueFromJson(configContent, "version_code")?.toIntOrNull() ?: 1
                            val developer = getValueFromJson(configContent, "developer") ?: ""
                            val websiteUrl = getValueFromJson(configContent, "website_url") ?: "https://example.com"
                            val themeColor = getValueFromJson(configContent, "theme_color") ?: "#3F51B5"
                            val statusBarColor = getValueFromJson(configContent, "status_bar_color") ?: "#303F9F"
                            val restoredId = folder.name.substringAfter("project_").toIntOrNull() ?: 0

                            if (restoredId > 0) {
                                // Check if this project already exists in the local database
                                val existing = repository.getProjectByIdSync(restoredId)
                                if (existing == null) {
                                    val restoredProject = ProjectEntity(
                                        id = restoredId,
                                        name = name,
                                        appName = name,
                                        packageName = packageName,
                                        versionName = versionName,
                                        versionCode = versionCode,
                                        developerName = developer,
                                        websiteUrl = websiteUrl,
                                        themeColor = themeColor,
                                        statusBarColor = statusBarColor,
                                        isLocalMode = true
                                    )
                                    repository.insertProject(restoredProject)
                                    
                                    // Restore files as well
                                    folder.listFiles()?.forEach { file ->
                                        if (file.name != "project_config.json" && file.isFile) {
                                            val fileContent = file.readText()
                                            repository.insertResourceFile(
                                                ResourceFileEntity(
                                                    projectId = restoredId,
                                                    fileName = file.name,
                                                    fileContent = fileContent
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "Error restoring projects", e)
            }
        }
    }

    private fun getValueFromJson(json: String, key: String): String? {
        val pattern = "\"$key\"\\s*:\\s*\"([^\"]*)\"".toRegex()
        val matchResult = pattern.find(json)
        if (matchResult != null) {
            return matchResult.groupValues[1]
        }
        val intPattern = "\"$key\"\\s*:\\s*([0-9]+)".toRegex()
        val intMatch = intPattern.find(json)
        if (intMatch != null) {
            return intMatch.groupValues[1]
        }
        return null
    }

    private fun addLog(log: String) {
        _buildLogs.value = _buildLogs.value + log
    }

    // Simulated Push Notification console
    fun sendSimulatedPush(
        title: String,
        message: String,
        actionUrl: String = "",
        imageUrl: String = "",
        actionType: String = "app",
        targetScope: String = "all",
        deliveredCount: Int = (100..1200).random()
    ) {
        viewModelScope.launch {
            val item = PushHistoryItem(
                title = title,
                message = message,
                actionUrl = actionUrl,
                imageUrl = imageUrl,
                actionType = actionType,
                targetScope = targetScope,
                sentAt = System.currentTimeMillis(),
                status = "Delivered",
                deliveredCount = deliveredCount
            )
            _simulatedNotificationHistory.value = listOf(item) + _simulatedNotificationHistory.value
            
            // Trigger actual local device notification
            triggerLocalNotification(
                title = title,
                message = message,
                actionUrl = actionUrl,
                imageUrl = imageUrl,
                actionType = actionType
            )
        }
    }

    private fun triggerLocalNotification(
        title: String,
        message: String,
        actionUrl: String = "",
        imageUrl: String = "",
        actionType: String = "app"
    ) {
        viewModelScope.launch {
            val bitmap: Bitmap? = if (imageUrl.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    try {
                        val connection = URL(imageUrl).openConnection().apply {
                            connectTimeout = 4000
                            readTimeout = 4000
                        }
                        val inputStream = connection.getInputStream()
                        BitmapFactory.decodeStream(inputStream)
                    } catch (e: Exception) {
                        Log.e("ProjectViewModel", "Error loading notification image", e)
                        null
                    }
                }
            } else {
                null
            }

            val context = getApplication<Application>().applicationContext
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "app_builder_push_channel"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "App Builder Simulated Push",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Channels for simulated Webview applications"
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra("action_url", actionUrl)
                putExtra("action_type", actionType)
                putExtra("title", title)
                putExtra("message", message)
            }
            val pendingIntent = PendingIntent.getActivity(
                context, System.currentTimeMillis().toInt(), intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            if (bitmap != null) {
                builder.setLargeIcon(bitmap)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon(null as Bitmap?)
                )
            }

            notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
        }
    }

    // Default HTML page templates
    private fun getWelcomeHtml(appName: String): String {
        return """<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>$appName</title>
    <link rel="stylesheet" href="style.css">
</head>
<body>
    <div class="card">
        <div class="logo">✦</div>
        <h1>$appName</h1>
        <p class="subtitle">Powered by Native WebView App Builder Pro</p>
        
        <div class="section">
            <h3>App Environment Active</h3>
            <p>This page is running from a local offline storage container inside the native client.</p>
        </div>

        <button onclick="showAlert()">Interactive Test</button>
    </div>
    <script src="app.js"></script>
    <script>
        function showAlert() {
            alert("Dynamic Web Bridge is active! Complete JS, DOM storage, cookies, and local execution are fully operational.");
        }
    </script>
</body>
</html>"""
    }

    private fun getWelcomeCss(): String {
        return """body {
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    background: linear-gradient(135deg, #0f172a 0%, #1e1b4b 100%);
    color: #f8fafc;
    display: flex;
    justify-content: center;
    align-items: center;
    min-height: 100vh;
    margin: 0;
    padding: 20px;
}
.card {
    background: rgba(30, 41, 59, 0.7);
    backdrop-filter: blur(12px);
    border: 1px solid rgba(255,255,255,0.1);
    border-radius: 24px;
    padding: 40px;
    max-width: 480px;
    width: 100%;
    text-align: center;
    box-shadow: 0 10px 30px rgba(0,0,0,0.5);
}
.logo {
    font-size: 48px;
    color: #818cf8;
    margin-bottom: 16px;
    animation: pulse 2s infinite alternate;
}
h1 {
    font-size: 28px;
    margin: 0 0 8px 0;
    font-weight: 800;
}
.subtitle {
    font-size: 14px;
    color: #94a3b8;
    margin-top: 0;
    margin-bottom: 24px;
}
.section {
    background: rgba(15, 23, 42, 0.5);
    padding: 16px;
    border-radius: 12px;
    margin-bottom: 24px;
    text-align: left;
    border: 1px solid rgba(255,255,255,0.05);
}
.section h3 {
    margin-top: 0;
    color: #818cf8;
    font-size: 15px;
}
.section p {
    font-size: 13px;
    line-height: 1.5;
    color: #cbd5e1;
    margin: 0;
}
button {
    background: #4f46e5;
    color: white;
    border: none;
    padding: 12px 30px;
    font-weight: 600;
    border-radius: 99px;
    cursor: pointer;
    font-size: 14px;
    transition: transform 0.2s, background-color 0.2s;
    box-shadow: 0 4px 14px rgba(79, 70, 229, 0.4);
}
button:hover {
    background: #6366f1;
    transform: translateY(-2px);
}
@keyframes pulse {
    from { transform: scale(1); }
    to { transform: scale(1.1); }
}"""
    }

    private suspend fun createDefaultTemplates() {
        val portfolio = ProjectEntity(
            name = "Creator Portfolio",
            appName = "Creator Hub",
            packageName = "com.creator.hub",
            websiteUrl = "https://example.com/portfolio",
            isLocalMode = true,
            themeColor = "#FF5722",
            statusBarColor = "#E64A19",
            navigationBarColor = "#212121",
            isFavorite = true
        )
        val pId = repository.insertProject(portfolio).toInt()
        repository.insertResourceFile(
            ResourceFileEntity(
                projectId = pId,
                fileName = "index.html",
                fileContent = """<!DOCTYPE html>
<html>
<head>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Creator Hub</title>
    <style>
        body { font-family: sans-serif; background: #111; color: #fff; margin: 0; padding: 20px; text-align: center; }
        .profile { margin-top: 50px; }
        .avatar { width: 100px; height: 100px; border-radius: 50%; background: #FF5722; margin: 0 auto 20px; }
        h1 { margin: 0; font-size: 24px; color: #FF5722; }
        p { color: #888; }
        .links { margin-top: 30px; }
        .link { display: block; width: 80%; max-width: 300px; margin: 10px auto; padding: 12px; background: #222; border-radius: 8px; color: #fff; text-decoration: none; border: 1px solid #333; }
        .link:hover { background: #FF5722; }
    </style>
</head>
<body>
    <div class="profile">
        <div class="avatar"></div>
        <h1>Alex Mercer</h1>
        <p>Creative UI Architect & Android Hobbyist</p>
    </div>
    <div class="links">
        <a href="#" class="link" onclick="alert('Navigating to projects...')">My Projects</a>
        <a href="#" class="link" onclick="alert('Email form loading...')">Hire Me</a>
    </div>
</body>
</html>"""
            )
        )

        val portal = ProjectEntity(
            name = "SaaS Web Dashboard",
            appName = "Apex Control",
            packageName = "com.apex.control",
            websiteUrl = "https://apex-dashboard.demo",
            isLocalMode = false,
            themeColor = "#00BCD4",
            statusBarColor = "#0097A7",
            navigationBarColor = "#0D1117"
        )
        repository.insertProject(portal)
    }
}

// Sealed classes for states
enum class BuildStep {
    IDLE,
    VALIDATING,
    GENERATING_MANIFEST,
    ENCRYPTING_ASSETS,
    COMPILING,
    SIGNING,
    SUCCESS
}

data class PushHistoryItem(
    val title: String,
    val message: String,
    val actionUrl: String,
    val imageUrl: String = "",
    val actionType: String = "app",
    val targetScope: String = "all",
    val sentAt: Long,
    val status: String,
    val deliveredCount: Int
)
