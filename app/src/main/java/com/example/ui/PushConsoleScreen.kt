package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProjectEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PushConsoleScreen(
    viewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val activeProjectState by viewModel.activeProject.collectAsState()
    val allProjects by viewModel.allProjects.collectAsState()
    val pushHistory by viewModel.simulatedNotificationHistory.collectAsState()

    // Authentication Gate state
    var isAuthPassed by remember { mutableStateOf(false) }
    var selectedProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var isManualEntry by remember { mutableStateOf(false) }
    
    // Auth form fields
    var manualAppName by remember { mutableStateOf("") }
    var manualPackageName by remember { mutableStateOf("") }
    var loginUsername by remember { mutableStateOf("admin") }
    var loginPassword by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf("") }

    // Dashboard navigation & state
    var selectedTab by remember { mutableStateOf(0) }
    val tabTitles = listOf("Composer", "Audience", "Logs")

    // Dynamic state resolved upon successful connection
    val connectedAppName = remember(selectedProject, isManualEntry, manualAppName, activeProjectState) {
        if (isManualEntry) manualAppName.ifBlank { "External App" }
        else selectedProject?.appName ?: activeProjectState?.appName ?: "My Application"
    }
    
    val connectedPackageName = remember(selectedProject, isManualEntry, manualPackageName, activeProjectState) {
        if (isManualEntry) manualPackageName.ifBlank { "com.external.app" }
        else selectedProject?.packageName ?: activeProjectState?.packageName ?: "com.example.app"
    }

    // Initialize default project to connect
    LaunchedEffect(allProjects, activeProjectState) {
        if (selectedProject == null) {
            selectedProject = activeProjectState ?: allProjects.firstOrNull()
        }
    }

    // Dynamic Audience generation based on package name
    val dynamicAudienceList = remember(connectedPackageName) {
        val shortPkg = connectedPackageName.substringAfterLast(".")
        listOf(
            DeviceItem("James Logan", "Samsung Galaxy S24 Ultra", "Android 14", "${shortPkg}_tok_39fj9s2", "Active", true),
            DeviceItem("Elena Petrova", "Google Pixel 8 Pro", "Android 15", "${shortPkg}_tok_k82d7as", "Active", true),
            DeviceItem("Zahir Al-Islam", "Xiaomi 13 Ultra", "Android 14", "${shortPkg}_tok_p19a8q2", "Active", true),
            DeviceItem("Emily Watson", "OnePlus 12", "Android 14", "${shortPkg}_tok_012skas", "Offline", false),
            DeviceItem("Akihiro Sato", "Sony Xperia 1 VI", "Android 13", "${shortPkg}_tok_9s2d1la", "Offline", false)
        )
    }

    // Selected devices tracking state
    val selectedDeviceTokens = remember(dynamicAudienceList) {
        mutableStateMapOf<String, Boolean>().apply {
            dynamicAudienceList.forEach { put(it.token, true) } // default all selected
        }
    }

    // Composer inputs
    var pushTitle by remember { mutableStateOf("") }
    var pushMessage by remember { mutableStateOf("") }
    var pushImageUrl by remember { mutableStateOf("") }
    var pushActionType by remember { mutableStateOf("app") } // app, url
    var pushRedirectUrl by remember { mutableStateOf("") }
    var targetScope by remember { mutableStateOf("all") } // all, custom

    // Presets for fast creation
    val imagePresets = listOf(
        PresetItem("⚡ Flash Sale", "https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=600&auto=format&fit=crop", "https://example.com/shop/sale"),
        PresetItem("🎉 New Update", "https://images.unsplash.com/photo-1460925895917-afdab827c52f?w=600&auto=format&fit=crop", "https://example.com/release-notes"),
        PresetItem("🎁 Special Reward", "https://images.unsplash.com/photo-1549465220-1a8b9238cd48?w=600&auto=format&fit=crop", "https://example.com/gifts"),
        PresetItem("📢 Headline News", "https://images.unsplash.com/photo-1504711434969-e33886168f5c?w=600&auto=format&fit=crop", "https://example.com/news")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isAuthPassed) "Push Center: $connectedAppName" else "Secure Push Gate",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        if (isAuthPassed) {
                            Text(
                                text = connectedPackageName,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAuthPassed) {
                        IconButton(onClick = { isAuthPassed = false }) {
                            Icon(Icons.Default.Logout, contentDescription = "Disconnect")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!isAuthPassed) {
            // AUTHENTICATION GATE
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Establish Remote App Connection", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Connect to a WebView application build using its Package Name and security credentials.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Connection Mode Switcher
                        TabRow(
                            selectedTabIndex = if (isManualEntry) 1 else 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Tab(
                                selected = !isManualEntry,
                                onClick = { isManualEntry = false },
                                text = { Text("Select Project", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                            )
                            Tab(
                                selected = isManualEntry,
                                onClick = { isManualEntry = true },
                                text = { Text("Manual Package", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                            )
                        }

                        if (!isManualEntry) {
                            // Select from Workspace Projects
                            Text("Target Local Workspace App", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            
                            var dropdownExpanded by remember { mutableStateOf(false) }
                            
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedCard(
                                    onClick = { dropdownExpanded = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                selectedProject?.appName ?: "No project selected",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                selectedProject?.packageName ?: "Select an app",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }

                                DropdownMenu(
                                    expanded = dropdownExpanded,
                                    onDismissRequest = { dropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.8f)
                                ) {
                                    allProjects.forEach { proj ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(proj.appName, fontWeight = FontWeight.Bold)
                                                    Text(proj.packageName, fontSize = 11.sp, color = Color.Gray)
                                                }
                                            },
                                            onClick = {
                                                selectedProject = proj
                                                dropdownExpanded = false
                                                authError = ""
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            // Manual Input Fields
                            Text("Manual Application Parameters", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            
                            OutlinedTextField(
                                value = manualAppName,
                                onValueChange = { manualAppName = it },
                                label = { Text("Application Name") },
                                placeholder = { Text("e.g. My Custom E-Shop") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = manualPackageName,
                                onValueChange = { manualPackageName = it },
                                label = { Text("Package Name ID") },
                                placeholder = { Text("e.g. com.shop.store") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Shared Credentials
                        Divider(modifier = Modifier.padding(vertical = 4.dp))
                        
                        OutlinedTextField(
                            value = loginUsername,
                            onValueChange = { loginUsername = it },
                            label = { Text("Console Admin Login") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            label = { Text("Console Secure Password") },
                            placeholder = { Text("Default: admin123") },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            isError = authError.isNotEmpty()
                        )

                        if (authError.isNotEmpty()) {
                            Text(
                                text = authError,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                val expectedUser = if (isManualEntry) "admin" else (selectedProject?.pushAdminLogin ?: "admin")
                                val expectedPass = if (isManualEntry) "admin123" else (selectedProject?.pushPassword ?: "admin123")

                                if (isManualEntry && (manualAppName.isBlank() || manualPackageName.isBlank())) {
                                    authError = "Please enter application name and package name."
                                    return@Button
                                }

                                if (loginUsername == expectedUser && loginPassword == expectedPass) {
                                    isAuthPassed = true
                                    authError = ""
                                } else {
                                    authError = "Incorrect credentials. Connection refused."
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Establish Connection Link")
                        }
                    }
                }
            }
        } else {
            // UNLOCKED PUSH DASHBOARD
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Statistical Summary Header
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        val activeCount = dynamicAudienceList.count { it.status == "Active" }
                        val totalCount = dynamicAudienceList.size
                        PushStatItem("Audience Subscribers", "$totalCount")
                        PushStatItem("Live & Online", "$activeCount")
                        PushStatItem("Package Base", connectedPackageName.substringBeforeLast(".").substringAfterLast("."))
                    }
                }

                // Control Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                            modifier = Modifier.testTag("push_tab_$title")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    when (selectedTab) {
                        0 -> { // Tab 0: Rich Composer
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text("Compose Notification Payload", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                                OutlinedTextField(
                                    value = pushTitle,
                                    onValueChange = { pushTitle = it },
                                    label = { Text("Notification Header Title") },
                                    placeholder = { Text("e.g. Flash Deal Alert! ⚡") },
                                    modifier = Modifier.fillMaxWidth().testTag("push_field_title"),
                                    leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) }
                                )

                                OutlinedTextField(
                                    value = pushMessage,
                                    onValueChange = { pushMessage = it },
                                    label = { Text("Notification Body Message") },
                                    placeholder = { Text("Enter the core message announcement...") },
                                    modifier = Modifier.fillMaxWidth().testTag("push_field_message"),
                                    leadingIcon = { Icon(Icons.Default.Message, contentDescription = null) }
                                )

                                // Image Attachment URL Field
                                OutlinedTextField(
                                    value = pushImageUrl,
                                    onValueChange = { pushImageUrl = it },
                                    label = { Text("Large Attachment Image URL (Optional)") },
                                    placeholder = { Text("https://url.com/image.jpg") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                                    trailingIcon = {
                                        if (pushImageUrl.isNotEmpty()) {
                                            IconButton(onClick = { pushImageUrl = "" }) {
                                                Icon(Icons.Default.Clear, contentDescription = null)
                                            }
                                        }
                                    }
                                )

                                // Quick Presets for Image Attachment
                                Column {
                                    Text("Quick Visual Presets", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        imagePresets.forEach { preset ->
                                            OutlinedCard(
                                                onClick = {
                                                    pushImageUrl = preset.url
                                                    pushRedirectUrl = preset.redirectUrl
                                                    pushActionType = "url"
                                                    if (pushTitle.isBlank()) {
                                                        pushTitle = "${preset.label} Promo!"
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = preset.label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier
                                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                                        .fillMaxWidth(),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }

                                // Interactive On-Click Event Action Behavior
                                Text("On-Click Navigation Behavior", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = pushActionType == "app",
                                        onClick = { pushActionType = "app" },
                                        label = { Text("Launch Home App", fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = pushActionType == "url",
                                        onClick = { pushActionType = "url" },
                                        label = { Text("Deep-Link to URL", fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                AnimatedVisibility(visible = pushActionType == "url") {
                                    OutlinedTextField(
                                        value = pushRedirectUrl,
                                        onValueChange = { pushRedirectUrl = it },
                                        label = { Text("Destination Redirect URL Link") },
                                        placeholder = { Text("https://my-website.com/promotion-landing") },
                                        modifier = Modifier.fillMaxWidth(),
                                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) }
                                    )
                                }

                                // Target audience choice
                                Text("Audience Target Selection", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = targetScope == "all",
                                        onClick = { targetScope = "all" },
                                        label = { Text("Broadcast (All Devices)", fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = targetScope == "custom",
                                        onClick = { targetScope = "custom" },
                                        label = { Text("Select Device Segment", fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // If segment selection is active, show the targeted list
                                AnimatedVisibility(visible = targetScope == "custom") {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Select Recipients", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                TextButton(onClick = {
                                                    val allSelected = selectedDeviceTokens.values.all { it }
                                                    dynamicAudienceList.forEach { selectedDeviceTokens[it.token] = !allSelected }
                                                }) {
                                                    val allSelected = selectedDeviceTokens.values.all { it }
                                                    Text(if (allSelected) "Deselect All" else "Select All", fontSize = 11.sp)
                                                }
                                            }
                                            
                                            dynamicAudienceList.forEach { device ->
                                                val isChecked = selectedDeviceTokens[device.token] ?: false
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { selectedDeviceTokens[device.token] = !isChecked }
                                                        .padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = isChecked,
                                                        onCheckedChange = { selectedDeviceTokens[device.token] = it }
                                                    )
                                                    Column {
                                                        Text(device.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                        Text("Token: ${device.token.take(15)}...", fontSize = 10.sp, color = Color.Gray)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Notification Real-time visual Mockup/Preview
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1B1F)),
                                    border = BorderStroke(1.dp, Color(0xFF49454F)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Outlined.NotificationsActive,
                                                    contentDescription = null,
                                                    tint = Color(0xFFD0BCFF),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("SYSTEM PUSH PREVIEW", color = Color(0xFFE6E1E5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Text("now", color = Color(0xFFCAC4D0), fontSize = 10.sp)
                                        }
                                        
                                        Spacer(modifier = Modifier.height(12.dp))
                                        
                                        Text(
                                            text = pushTitle.ifBlank { "Notification Title Heading" },
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = pushMessage.ifBlank { "Attach promotional, news, or core update alerts here." },
                                            color = Color(0xFFE6E1E5),
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )

                                        // Render Image Attachment Mockup
                                        if (pushImageUrl.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(130.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        brush = Brush.linearGradient(
                                                            colors = listOf(
                                                                Color(0xFF6750A4),
                                                                Color(0xFF381E72)
                                                            )
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(Icons.Outlined.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        "Rich Image Attachment Active",
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        pushImageUrl.take(35) + "...",
                                                        color = Color(0xFFE6E1E5),
                                                        fontSize = 9.sp,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }

                                        if (pushActionType == "url" && pushRedirectUrl.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .background(Color(0xFF313033), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Launch, contentDescription = null, tint = Color(0xFFD0BCFF), modifier = Modifier.size(10.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    "Will open browser link: ${pushRedirectUrl.take(25)}...",
                                                    color = Color(0xFFD0BCFF),
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                // DISPATCH ACTION BUTTON
                                val activeTargetCount = remember(targetScope, selectedDeviceTokens) {
                                    if (targetScope == "all") dynamicAudienceList.size
                                    else selectedDeviceTokens.values.count { it }
                                }

                                Button(
                                    onClick = {
                                        if (pushTitle.isNotBlank() && pushMessage.isNotBlank()) {
                                            viewModel.sendSimulatedPush(
                                                title = pushTitle,
                                                message = pushMessage,
                                                actionUrl = if (pushActionType == "url") pushRedirectUrl else "",
                                                imageUrl = pushImageUrl,
                                                actionType = pushActionType,
                                                targetScope = if (targetScope == "all") "All Devices" else "$activeTargetCount Recipients",
                                                deliveredCount = activeTargetCount
                                            )
                                            // Reset inputs
                                            pushTitle = ""
                                            pushMessage = ""
                                            pushImageUrl = ""
                                            pushRedirectUrl = ""
                                        }
                                    },
                                    enabled = pushTitle.isNotBlank() && pushMessage.isNotBlank() && activeTargetCount > 0,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 24.dp)
                                        .testTag("send_push_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Dispatch to $activeTargetCount Target Subscribed Devices")
                                }
                            }
                        }

                        1 -> { // Tab 1: Subscribed Audience List
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Registered Client Subscriptions", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = "Below is the real-time active registry of user tokens, installation models, and OS environments subscribed for $connectedPackageName:",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                dynamicAudienceList.forEach { client ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PhoneAndroid,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(client.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    Text(
                                                        text = "${client.os} • ${client.model}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "Token: ${client.token}",
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                                    )
                                                }
                                            }
                                            Badge(
                                                containerColor = if (client.status == "Active") Color(0xFF4CAF50) else Color.Gray,
                                                contentColor = Color.White,
                                                modifier = Modifier.padding(start = 8.dp)
                                            ) {
                                                Text(client.status, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> { // Tab 2: Logs and Dispatch History
                            if (pushHistory.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QueryStats,
                                        contentDescription = null,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("No notifications dispatched yet.", fontWeight = FontWeight.Medium, color = Color.Gray)
                                    Text("Establish connections and send payloads to trace logs here.", fontSize = 11.sp, color = Color.Gray)
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Historical Log Stream", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                                    pushHistory.forEach { log ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(log.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    Text(
                                                        text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.sentAt)),
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = log.message,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )

                                                if (log.imageUrl.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Outlined.Image, contentDescription = null, size = 12.dp, tint = MaterialTheme.colorScheme.primary)
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Attached Image: ${log.imageUrl.take(45)}...", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(8.dp))
                                                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Spacer(modifier = Modifier.height(6.dp))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Scope: ${log.targetScope} (${log.actionType.uppercase()})",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Badge(containerColor = Color(0xFF4CAF50), contentColor = Color.White) {
                                                        Text("Delivered: ${log.deliveredCount}", fontSize = 9.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Inline Helper Data Classes and Composable
data class DeviceItem(
    val name: String,
    val model: String,
    val os: String,
    val token: String,
    val status: String,
    val isOnline: Boolean
)

data class PresetItem(
    val label: String,
    val url: String,
    val redirectUrl: String
)

@Composable
fun PushStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Icon(imageVector: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String?, size: androidx.compose.ui.unit.Dp, tint: Color) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size)
    )
}
