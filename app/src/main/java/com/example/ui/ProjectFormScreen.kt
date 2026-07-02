package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProjectEntity
import com.example.data.ResourceFileEntity
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectFormScreen(
    viewModel: ProjectViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPreview: () -> Unit,
    onNavigateToBuild: () -> Unit
) {
    val activeProjectState by viewModel.activeProject.collectAsState()
    val resourceFiles by viewModel.activeResourceFiles.collectAsState()
    val isGeneratingAi by viewModel.isGeneratingAiContent.collectAsState()

    // Handle initial state cleanly
    if (activeProjectState == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val project = activeProjectState!!

    var selectedTab by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    
    val tabTitles = listOf("Info", "Design", "Permissions", "Ads", "Security", "Code & AI")

    // State bindings for project fields
    var name by remember(project.id) { mutableStateOf(project.name) }
    var appName by remember(project.id) { mutableStateOf(project.appName) }
    var packageName by remember(project.id) { mutableStateOf(project.packageName) }
    var versionName by remember(project.id) { mutableStateOf(project.versionName) }
    var versionCode by remember(project.id) { mutableStateOf(project.versionCode) }
    var developerName by remember(project.id) { mutableStateOf(project.developerName) }
    var developerEmail by remember(project.id) { mutableStateOf(project.developerEmail) }
    var websiteUrl by remember(project.id) { mutableStateOf(project.websiteUrl) }
    var isLocalMode by remember(project.id) { mutableStateOf(project.isLocalMode) }
    
    // Design settings
    var themeColor by remember(project.id) { mutableStateOf(project.themeColor) }
    var statusBarColor by remember(project.id) { mutableStateOf(project.statusBarColor) }
    var navigationBarColor by remember(project.id) { mutableStateOf(project.navigationBarColor) }
    var orientation by remember(project.id) { mutableStateOf(project.orientation) }
    var fullscreenMode by remember(project.id) { mutableStateOf(project.fullscreenMode) }
    var keepScreenOn by remember(project.id) { mutableStateOf(project.keepScreenOn) }
    var pullToRefresh by remember(project.id) { mutableStateOf(project.pullToRefresh) }
    var zoomControl by remember(project.id) { mutableStateOf(project.zoomControl) }
    var loadingAnimation by remember(project.id) { mutableStateOf(project.loadingAnimation) }
    var appIconUrl by remember(project.id) { mutableStateOf(project.appIconUrl) }
    var splashLogoUrl by remember(project.id) { mutableStateOf(project.splashLogoUrl) }

    val iconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            appIconUrl = uri.toString()
        }
    }

    val splashPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            splashLogoUrl = uri.toString()
        }
    }

    // Ads
    var adsEnabled by remember(project.id) { mutableStateOf(project.adsEnabled) }
    var adBannerId by remember(project.id) { mutableStateOf(project.adBannerId) }
    var adInterstitialId by remember(project.id) { mutableStateOf(project.adInterstitialId) }
    var adRewardedId by remember(project.id) { mutableStateOf(project.adRewardedId) }
    var adFrequency by remember(project.id) { mutableStateOf(project.adFrequency) }
    var adTestMode by remember(project.id) { mutableStateOf(project.adTestMode) }

    // Security
    var htmlObfuscation by remember(project.id) { mutableStateOf(project.htmlObfuscation) }
    var assetEncryption by remember(project.id) { mutableStateOf(project.assetEncryption) }
    var disableDebugging by remember(project.id) { mutableStateOf(project.disableDebugging) }
    var disableScreenshots by remember(project.id) { mutableStateOf(project.disableScreenshots) }
    var appSignatureVerification by remember(project.id) { mutableStateOf(project.appSignatureVerification) }

    // Code Editor State
    var selectedFile by remember { mutableStateOf("index.html") }
    val activeFileContent = resourceFiles.find { it.fileName == selectedFile }?.fileContent ?: ""
    var localCodeState by remember(selectedFile, activeFileContent) { mutableStateOf(activeFileContent) }
    var aiPrompt by remember { mutableStateOf("") }

    // List of permissions to manage
    val permissionList = listOf(
        "INTERNET" to "Allows web navigation and remote fetching.",
        "ACCESS_NETWORK_STATE" to "Monitors connectivity to show custom offline alerts.",
        "CAMERA" to "Enables scanning or camera uploads inside WebViews.",
        "RECORD_AUDIO" to "Supports microphone recording and voice searches.",
        "READ_MEDIA_IMAGES" to "Allows photo picker uploads (Android 13+).",
        "POST_NOTIFICATIONS" to "Required to issue push alerts (Android 13+).",
        "WAKE_LOCK" to "Used with 'Keep Screen On' configurations.",
        "USE_BIOMETRIC" to "Enables secure sign-in triggers via local web APIs."
    )

    var enabledPermissionsSet by remember(project.permissions) {
        mutableStateOf(project.permissions.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }

    val saveCurrentChanges = {
        val finalPermissions = enabledPermissionsSet.joinToString(",")
        val updated = project.copy(
            name = name.ifEmpty { appName.ifEmpty { "My Webview App" } },
            appName = appName.ifEmpty { "Webview App" },
            packageName = packageName.ifEmpty { "com.webview.builder" },
            versionName = versionName,
            versionCode = versionCode,
            developerName = developerName,
            developerEmail = developerEmail,
            websiteUrl = websiteUrl,
            isLocalMode = isLocalMode,
            themeColor = themeColor,
            statusBarColor = statusBarColor,
            navigationBarColor = navigationBarColor,
            orientation = orientation,
            fullscreenMode = fullscreenMode,
            keepScreenOn = keepScreenOn,
            pullToRefresh = pullToRefresh,
            zoomControl = zoomControl,
            loadingAnimation = loadingAnimation,
            appIconUrl = appIconUrl,
            splashLogoUrl = splashLogoUrl,
            permissions = finalPermissions,
            adsEnabled = adsEnabled,
            adBannerId = adBannerId,
            adInterstitialId = adInterstitialId,
            adRewardedId = adRewardedId,
            adFrequency = adFrequency,
            adTestMode = adTestMode,
            htmlObfuscation = htmlObfuscation,
            assetEncryption = assetEncryption,
            disableDebugging = disableDebugging,
            disableScreenshots = disableScreenshots,
            appSignatureVerification = appSignatureVerification
        )
        viewModel.updateActiveProject(updated)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (project.name.isEmpty()) "Configure Application" else "Modify: ${project.name}") },
                navigationIcon = {
                    IconButton(onClick = {
                        saveCurrentChanges()
                        onNavigateBack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        saveCurrentChanges()
                        onNavigateToPreview()
                    }, modifier = Modifier.testTag("form_preview_button")) {
                        Icon(Icons.Default.Visibility, contentDescription = "Live Preview")
                    }
                    IconButton(onClick = {
                        saveCurrentChanges()
                        onNavigateToBuild()
                    }, modifier = Modifier.testTag("form_build_button")) {
                        Icon(Icons.Default.Build, contentDescription = "Build Suite")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Horizontal Scrollable Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 16.dp
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            saveCurrentChanges()
                            selectedTab = index
                        },
                        text = { Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        modifier = Modifier.testTag("tab_$title")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTab) {
                    0 -> { // App Info (Metadata)
                        FormSectionHeader("Package Identity")
                        OutlinedTextField(
                            value = appName,
                            onValueChange = { appName = it },
                            label = { Text("Application Name (Label)") },
                            modifier = Modifier.fillMaxWidth().testTag("field_app_name")
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Project Handle (Dashboard)") },
                            modifier = Modifier.fillMaxWidth().testTag("field_project_name")
                        )
                        OutlinedTextField(
                            value = packageName,
                            onValueChange = { packageName = it },
                            label = { Text("Android Package Name (Bundle ID)") },
                            placeholder = { Text("e.g. com.company.app") },
                            modifier = Modifier.fillMaxWidth().testTag("field_package_name")
                        )

                        FormSectionHeader("Versioning")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = versionName,
                                onValueChange = { versionName = it },
                                label = { Text("Version Name") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = versionCode.toString(),
                                onValueChange = { versionCode = it.toIntOrNull() ?: 1 },
                                label = { Text("Version Code") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FormSectionHeader("Hosting Setup")
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.OfflineBolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Offline File Assets Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Load HTML/CSS/JS directly from local storage context.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = isLocalMode,
                                        onCheckedChange = { isLocalMode = it },
                                        modifier = Modifier.testTag("switch_local_mode")
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = !isLocalMode) {
                            OutlinedTextField(
                                value = websiteUrl,
                                onValueChange = { websiteUrl = it },
                                label = { Text("Target Website URL") },
                                placeholder = { Text("https://my-website.com") },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth().testTag("field_website_url")
                            )
                        }

                        FormSectionHeader("Developer Credentials")
                        OutlinedTextField(
                            value = developerName,
                            onValueChange = { developerName = it },
                            label = { Text("Developer / Brand Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = developerEmail,
                            onValueChange = { developerEmail = it },
                            label = { Text("Support Contact Email") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    1 -> { // Interface Design
                        FormSectionHeader("Brand Theme Palette (Hex format)")
                        ColorInputRow(label = "Theme Primary", colorValue = themeColor, onValueChange = { themeColor = it })
                        ColorInputRow(label = "Status Bar Primary", colorValue = statusBarColor, onValueChange = { statusBarColor = it })
                        ColorInputRow(label = "Navigation Bar Accent", colorValue = navigationBarColor, onValueChange = { navigationBarColor = it })

                        FormSectionHeader("Visual Behaviours")
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                SwitchRow("Keep Screen Awake", keepScreenOn) { keepScreenOn = it }
                                SwitchRow("Pull to Refresh", pullToRefresh) { pullToRefresh = it }
                                SwitchRow("Allow Pinch Zoom", zoomControl) { zoomControl = it }
                                SwitchRow("Fullscreen Mode (Hide Bars)", fullscreenMode) { fullscreenMode = it }
                            }
                        }

                        FormSectionHeader("System Options")
                        Text("Screen Orientation Lock", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("unspecified" to "Auto-rotate", "portrait" to "Portrait", "landscape" to "Landscape").forEach { (key, label) ->
                                val isSelected = orientation == key
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { orientation = key },
                                    label = { Text(label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text("Activity Load Animation", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("spinner" to "Circular", "linear" to "Horizontal Bar", "none" to "No Loader").forEach { (key, label) ->
                                val isSelected = loadingAnimation == key
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { loadingAnimation = key },
                                    label = { Text(label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        FormSectionHeader("Launcher Icon & Splash Screen Logo")
                        
                        // Launcher Icon
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        coil.compose.AsyncImage(
                                            model = appIconUrl,
                                            contentDescription = "Launcher Icon Preview",
                                            modifier = Modifier.fillMaxSize(),
                                            error = coil.compose.rememberAsyncImagePainter(android.R.drawable.ic_menu_gallery)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("App Launcher Icon", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("This image represents the icon under the app list/home screen.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                
                                OutlinedTextField(
                                    value = appIconUrl,
                                    onValueChange = { appIconUrl = it },
                                    label = { Text("Launcher Icon URL") },
                                    placeholder = { Text("https://url.com/icon.png") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) }
                                )

                                var iconUploading by remember { mutableStateOf(false) }
                                var iconUploadProgress by remember { mutableStateOf(0f) }

                                if (iconUploading) {
                                    Column {
                                        LinearProgressIndicator(progress = iconUploadProgress, modifier = Modifier.fillMaxWidth())
                                        Text("Uploading icon... ${(iconUploadProgress * 100).toInt()}%", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            iconPickerLauncher.launch("image/*")
                                        },
                                        modifier = Modifier.weight(1.5f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gallery (গ্যালারি)", fontSize = 10.sp)
                                    }

                                    Button(
                                        onClick = {
                                            iconUploading = true
                                            iconUploadProgress = 0f
                                            coroutineScope.launch {
                                                for (i in 1..10) {
                                                    kotlinx.coroutines.delay(100)
                                                    iconUploadProgress = i / 10f
                                                }
                                                val randPics = listOf(
                                                    "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=200&auto=format&fit=crop",
                                                    "https://images.unsplash.com/photo-1614850523459-c2f4c699c52e?w=200&auto=format&fit=crop",
                                                    "https://images.unsplash.com/photo-1634017839464-5c339ebe3cb4?w=200&auto=format&fit=crop",
                                                    "https://images.unsplash.com/photo-1618005198143-d3663b39d2c2?w=200&auto=format&fit=crop"
                                                )
                                                appIconUrl = randPics.random()
                                                iconUploading = false
                                            }
                                        },
                                        modifier = Modifier.weight(1.2f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cloud Sim", fontSize = 10.sp)
                                    }

                                    val presetIcons = listOf(
                                        "Tech" to "https://images.unsplash.com/photo-1518770660439-4636190af475?w=200&auto=format&fit=crop",
                                        "Shop" to "https://images.unsplash.com/photo-1542838132-92c53300491e?w=200&auto=format&fit=crop",
                                        "Studio" to "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=200&auto=format&fit=crop"
                                    )
                                    presetIcons.forEach { (name, url) ->
                                        OutlinedCard(
                                            onClick = { appIconUrl = url },
                                            modifier = Modifier.weight(0.7f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = name,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(4.dp).fillMaxWidth(),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Splash Screen Logo
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        coil.compose.AsyncImage(
                                            model = splashLogoUrl,
                                            contentDescription = "Splash Screen Logo Preview",
                                            modifier = Modifier.fillMaxSize(),
                                            error = coil.compose.rememberAsyncImagePainter(android.R.drawable.ic_menu_gallery)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Splash Screen App Logo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Loaded initially during start/splash/loading screen animations.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                
                                OutlinedTextField(
                                    value = splashLogoUrl,
                                    onValueChange = { splashLogoUrl = it },
                                    label = { Text("Splash Logo URL") },
                                    placeholder = { Text("https://url.com/logo.png") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Default.OfflineBolt, contentDescription = null) }
                                )

                                var splashUploading by remember { mutableStateOf(false) }
                                var splashUploadProgress by remember { mutableStateOf(0f) }

                                if (splashUploading) {
                                    Column {
                                        LinearProgressIndicator(progress = splashUploadProgress, modifier = Modifier.fillMaxWidth())
                                        Text("Uploading logo... ${(splashUploadProgress * 100).toInt()}%", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            splashPickerLauncher.launch("image/*")
                                        },
                                        modifier = Modifier.weight(1.5f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gallery (গ্যালারি)", fontSize = 10.sp)
                                    }

                                    Button(
                                        onClick = {
                                            splashUploading = true
                                            splashUploadProgress = 0f
                                            coroutineScope.launch {
                                                for (i in 1..10) {
                                                    kotlinx.coroutines.delay(100)
                                                    splashUploadProgress = i / 10f
                                                }
                                                val randPics = listOf(
                                                    "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=200&auto=format&fit=crop",
                                                    "https://images.unsplash.com/photo-1614850523459-c2f4c699c52e?w=200&auto=format&fit=crop",
                                                    "https://images.unsplash.com/photo-1634017839464-5c339ebe3cb4?w=200&auto=format&fit=crop",
                                                    "https://images.unsplash.com/photo-1618005198143-d3663b39d2c2?w=200&auto=format&fit=crop"
                                                )
                                                splashLogoUrl = randPics.random()
                                                splashUploading = false
                                            }
                                        },
                                        modifier = Modifier.weight(1.2f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cloud Sim", fontSize = 10.sp)
                                    }

                                    val presetLogos = listOf(
                                        "Finance" to "https://images.unsplash.com/photo-1559526324-4b87b5e36e44?w=200&auto=format&fit=crop",
                                        "Creator" to "https://images.unsplash.com/photo-1618005198143-d3663b39d2c2?w=200&auto=format&fit=crop",
                                        "Sport" to "https://images.unsplash.com/photo-1517838277536-f5f99be501cd?w=200&auto=format&fit=crop"
                                    )
                                    presetLogos.forEach { (name, url) ->
                                        OutlinedCard(
                                            onClick = { splashLogoUrl = url },
                                            modifier = Modifier.weight(0.7f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = name,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(4.dp).fillMaxWidth(),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> { // Permissions
                        FormSectionHeader("Android System Permissions Suite")
                        Text(
                            "Toggle precise API requirements. Only select dependencies your website actually invokes to maintain lean builds and store compliance.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        permissionList.forEach { (permission, desc) ->
                            val isEnabled = enabledPermissionsSet.contains(permission)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(permission, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = isEnabled,
                                        onCheckedChange = { checked ->
                                            enabledPermissionsSet = if (checked) {
                                                enabledPermissionsSet + permission
                                            } else {
                                                enabledPermissionsSet - permission
                                            }
                                        },
                                        modifier = Modifier.testTag("switch_perm_$permission")
                                    )
                                }
                            }
                        }
                    }

                    3 -> { // Ads
                        FormSectionHeader("Monetization Dashboard")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Enable AdMob Advertisements", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("Inject banner, interstitial, and rewarded containers automatically.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it }, modifier = Modifier.testTag("switch_ads_enabled"))
                        }

                        AnimatedVisibility(visible = adsEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SwitchRow("Use Standard AdMob Test Keys", adTestMode) { adTestMode = it }
                                
                                OutlinedTextField(
                                    value = adBannerId,
                                    onValueChange = { adBannerId = it },
                                    label = { Text("AdMob Banner Block ID") },
                                    enabled = !adTestMode,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = adInterstitialId,
                                    onValueChange = { adInterstitialId = it },
                                    label = { Text("AdMob Interstitial Ad ID") },
                                    enabled = !adTestMode,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = adRewardedId,
                                    onValueChange = { adRewardedId = it },
                                    label = { Text("AdMob Rewarded Video Ad ID") },
                                    enabled = !adTestMode,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Interstitial Display Interval: $adFrequency Minutes", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Slider(
                                    value = adFrequency.toFloat(),
                                    onValueChange = { adFrequency = it.toInt() },
                                    valueRange = 1f..30f,
                                    steps = 29
                                )
                            }
                        }
                    }

                    4 -> { // Security
                        FormSectionHeader("Integrity & Shield suite")
                        Text("Protect local HTML5 architectures, prevent unauthorized decompilation, and secure local resources.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                SwitchRow("HTML/CSS/JS Code Obfuscation", htmlObfuscation) { htmlObfuscation = it }
                                SwitchRow("Static Asset Encryption (AES-256)", assetEncryption) { assetEncryption = it }
                                SwitchRow("Disable WebView Debugging in Release", disableDebugging) { disableDebugging = it }
                                SwitchRow("Prevent Device Screenshots & Recordings", disableScreenshots) { disableScreenshots = it }
                                SwitchRow("Enable APK Signature Tamper Detection", appSignatureVerification) { appSignatureVerification = it }
                            }
                        }
                    }

                    5 -> { // Code & AI Editor
                        FormSectionHeader("Code Workspace")
                        Text("Manage local asset pages. Select a file to edit locally, or prompt Gemini AI to generate custom responsive components instantly.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        
                        // Tab Selector for Files
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("index.html", "style.css", "app.js").forEach { fileName ->
                                FilterChip(
                                    selected = selectedFile == fileName,
                                    onClick = { selectedFile = fileName },
                                    label = { Text(fileName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Code Editor Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(selectedFile, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = localCodeState,
                                        onValueChange = {
                                            localCodeState = it
                                            viewModel.saveResourceFile(selectedFile, it)
                                        },
                                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                                        modifier = Modifier.fillMaxSize().testTag("code_editor_field"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        FormSectionHeader("✦ Generate Component with Gemini AI")
                        
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            placeholder = { Text("e.g. Build a sleek interactive BMI Calculator, styled with fully responsive Material Design cards...") },
                            trailingIcon = {
                                if (isGeneratingAi) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    IconButton(
                                        onClick = {
                                            if (aiPrompt.isNotBlank()) {
                                                viewModel.generateHtmlWithGemini(aiPrompt, selectedFile)
                                            }
                                        },
                                        enabled = aiPrompt.isNotBlank(),
                                        modifier = Modifier.testTag("ai_generate_button")
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = "Generate")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ai_prompt_field")
                        )
                        Text(
                            "Gemini 3.5 Flash will write production-grade interactive structures directly inside the active file.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FormSectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
fun ColorInputRow(
    label: String,
    colorValue: String,
    onValueChange: (String) -> Unit
) {
    var isHexValid by remember(colorValue) {
        mutableStateOf(colorValue.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$")))
    }
    
    val parsedColor = remember(colorValue) {
        try { Color(android.graphics.Color.parseColor(colorValue)) } catch (e: Exception) { Color.Gray }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(parsedColor)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
        )
        
        OutlinedTextField(
            value = colorValue,
            onValueChange = {
                onValueChange(it)
                isHexValid = it.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))
            },
            label = { Text(label) },
            isError = !isHexValid,
            placeholder = { Text("#3F51B5") },
            modifier = Modifier.weight(1f).testTag("color_field_${label.replace(" ", "_")}")
        )
    }
}

@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag("switch_${label.replace(" ", "_")}")
        )
    }
}
