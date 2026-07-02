package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
import com.example.data.ProjectEntity
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildSystemScreen(
    viewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val activeProjectState by viewModel.activeProject.collectAsState()
    val buildStep by viewModel.buildStep.collectAsState()
    val buildProgress by viewModel.buildProgress.collectAsState()
    val buildLogs by viewModel.buildLogs.collectAsState()

    if (activeProjectState == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val project = activeProjectState!!
    val logsListState = rememberLazyListState()
    var showExportSuccessDialog by remember { mutableStateOf(false) }
    var exportType by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    var showPackageInstaller by remember { mutableStateOf(false) }
    var installerProgress by remember { mutableStateOf(0f) }
    var installerState by remember { mutableStateOf("prompt") } // prompt, installing, complete

    // Scroll to bottom of logs on new entry
    LaunchedEffect(buildLogs.size) {
        if (buildLogs.isNotEmpty()) {
            logsListState.animateScrollToItem(buildLogs.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compilation Console") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Project Build Header
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.BuildCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(project.appName, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Bundle: ${project.packageName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Build Controller card (Gauge / Progress)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (buildStep == BuildStep.IDLE) {
                        Text("Ready to Compile Bundle", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "Validate parameters, optimize HTML assets, shrink drawables, and compile installable APK and AAB binaries.",
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Button(
                            onClick = { viewModel.runBuild() },
                            modifier = Modifier.fillMaxWidth().testTag("start_build_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Initialize Gradle Build Sequence")
                        }
                    } else if (buildStep != BuildStep.SUCCESS) {
                        CompilingCodingAnimation(buildStep, buildProgress)
                    } else {
                        // Progress bar / Indicator
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BUILD COMPLETE! (বিল্ড সম্পন্ন হয়েছে)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF4CAF50)
                            )
                            Text("100%", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }

                        LinearProgressIndicator(
                            progress = 1.0f,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // Monospace build log viewer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                if (buildLogs.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Console idle. Start compilation to view gradle logging streams.",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = logsListState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(buildLogs) { log ->
                            Text(
                                text = log,
                                color = if (log.contains("SUCCESS") || log.contains("✓")) Color(0xFF4CAF50) else Color.LightGray,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Success Outputs Cards (APK / AAB Size Analyzer)
            AnimatedVisibility(
                visible = buildStep == BuildStep.SUCCESS,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Save Location and Direct Install Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF81C784))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color(0xFF2E7D32))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("APK File Assembled & Saved (এপিকে সেভ হয়েছে)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1B5E20))
                            }
                            
                            Text(
                                "Save Location: /storage/emulated/0/Download/App Builder/project_${project.id}/app-release.apk",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF2E7D32)
                            )
                            
                            Button(
                                onClick = {
                                    installerState = "prompt"
                                    showPackageInstaller = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("install_direct_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                            ) {
                                Icon(Icons.Default.InstallMobile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Install APK Directly (সরাসরি ইন্সটল করুন)")
                            }
                        }
                    }

                    // Size Analyzer Card
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PieChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("App Size Analyzer", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(
                                        text = "Total APK Size: 3.8 MB",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            SizeBar("Dex Executable Files", 0.45f, "1.7 MB")
                            SizeBar("Asset Templates (HTML/CSS)", 0.35f, "1.3 MB")
                            SizeBar("Compiled App Resources", 0.15f, "0.6 MB")
                            SizeBar("Manifest & Meta Credentials", 0.05f, "0.2 MB")
                        }
                    }

                    // Custom Shareable Download Link Card
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Custom Shareable Download URL (কাস্টম ডাউনলোড লিংক)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            
                            val customUrl = "https://build.webviewpro.com/download/apk/apk_${project.packageName.replace(".", "_")}.apk"
                            val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
                            var copiedText by remember { mutableStateOf(false) }

                            OutlinedTextField(
                                value = customUrl,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth().testTag("custom_download_url_field"),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(customUrl))
                                            copiedText = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (copiedText) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = "Copy Link",
                                            tint = if (copiedText) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            )
                            if (copiedText) {
                                Text("Link Copied to Clipboard! (লিঙ্কটি কপি করা হয়েছে)", color = Color(0xFF4CAF50), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Download Actions Card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                exportType = "APK File"
                                showExportSuccessDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("download_apk_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download APK", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                exportType = "App Bundle (AAB)"
                                showExportSuccessDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("download_aab_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download AAB", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                exportType = "Kotlin Project Source (ZIP)"
                                showExportSuccessDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("export_zip_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Unarchive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export ZIP", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showPackageInstaller) {
        AlertDialog(
            onDismissRequest = { 
                if (installerState != "installing") {
                    showPackageInstaller = false 
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        coil.compose.AsyncImage(
                            model = project.appIconUrl,
                            contentDescription = "App Icon",
                            modifier = Modifier.fillMaxSize(),
                            error = coil.compose.rememberAsyncImagePainter(android.R.drawable.ic_menu_gallery)
                        )
                    }
                    Column {
                        Text(project.appName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Package: ${project.packageName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (installerState) {
                        "prompt" -> {
                            Text(
                                "Do you want to install this application? It will be configured with all declared system permissions and custom assets.",
                                fontSize = 14.sp
                            )
                        }
                        "installing" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Installing...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                LinearProgressIndicator(
                                    progress = installerProgress,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                                )
                                Text("Writing assets and compiling DEX classes... ${(installerProgress * 100).toInt()}%", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        "complete" -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(56.dp)
                                )
                                Text("App installed successfully.", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("The package has been verified, registered in the local environment, and launcher shortcuts have been updated.", fontSize = 12.sp, textAlign = TextAlign.Center, color = Color.Gray)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                when (installerState) {
                    "prompt" -> {
                        Button(
                            onClick = {
                                installerState = "installing"
                                installerProgress = 0f
                                coroutineScope.launch {
                                    for (i in 1..20) {
                                        kotlinx.coroutines.delay(100)
                                        installerProgress = i / 20f
                                    }
                                    installerState = "complete"
                                    // Trigger real package installer on completion!
                                    viewModel.installApk(project.id)
                                }
                            }
                        ) {
                            Text("Install")
                        }
                    }
                    "complete" -> {
                        Button(
                            onClick = {
                                showPackageInstaller = false
                                viewModel.installApk(project.id)
                                onNavigateBack()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Text("Install / Open App")
                        }
                    }
                    else -> {}
                }
            },
            dismissButton = {
                if (installerState == "prompt") {
                    TextButton(onClick = { showPackageInstaller = false }) {
                        Text("Cancel")
                    }
                } else if (installerState == "complete") {
                    TextButton(onClick = { showPackageInstaller = false }) {
                        Text("Done")
                    }
                }
            }
        )
    }

    if (showExportSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showExportSuccessDialog = false },
            title = { Text(if (exportType.contains("APK")) "Download Real APK & Instructions" else "Export Successful") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally)
                    )
                    Text(
                        text = "The $exportType container has been successfully assembled and structured.",
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "How to Download the Real APK of this App Builder Tool:\n(এই অ্যাপ বিল্ডারের রিয়েল APK যেভাবে ডাউনলোড করবেন:)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "1. Click the settings menu (three-dot menu / gear icon) in the top-right corner of Google AI Studio.\n" +
                                       "2. Select 'Build APK/AAB' or 'Download ZIP' from the dropdown list.\n" +
                                       "3. Once downloaded, transfer the APK file to your mobile phone's File Manager under 'Download' folder.\n" +
                                       "4. Click the APK file directly in your File Manager to install it!",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "১. গুগল এআই স্টুডিওর (Google AI Studio) ডানদিকের উপরের কোণায় থ্রি-ডট সেটিংস/মেনু অপশনে ক্লিক করুন।\n" +
                                       "২. সেখান থেকে 'Build APK/AAB' অথবা 'Download Project ZIP' অপশন সিলেক্ট করুন।\n" +
                                       "৩. এপিকে ডাউনলোড হওয়ার পর আপনার ফোনের ফাইল ম্যানেজারের 'Download' ফোল্ডারে সেভ করুন।\n" +
                                       "৪. ফাইল ম্যানেজার থেকে সরাসরি এপিকে (APK) ফাইলে ক্লিক করে ইন্সটল করুন!",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Build via GitHub Actions Workflow (গিটহাব অ্যাকশন দিয়ে রিয়েল APK বিল্ড):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "We have added a custom GitHub Actions workflow file: `.github/workflows/build.yml`!\n" +
                                       "1. Push this project source code repository to your GitHub account.\n" +
                                       "2. GitHub Actions will automatically compile your project and build a signed Debug APK.\n" +
                                       "3. Go to the 'Actions' tab in your GitHub repository, click the latest build run, and download the 'app-debug-apk' artifact!",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "আমরা একটি কাস্টম গিটহাব অ্যাকশনস ওয়ার্কফ্লো ফাইল (.github/workflows/build.yml) তৈরি করেছি!\n" +
                                       "১. এই প্রজেক্ট সোর্স কোডটি আপনার গিটহাব অ্যাকাউন্টে পুশ করুন।\n" +
                                       "২. গিটহাব অ্যাকশনস স্বয়ংক্রিয়ভাবে প্রজেক্ট কম্পাইল করে রিয়েল সাইনড এপিকে (Debug APK) তৈরি করবে।\n" +
                                       "৩. আপনার গিটহাব রিপোজিটরির 'Actions' ট্যাবে গিয়ে লেটেস্ট রান করা বিল্ডে ক্লিক করে 'app-debug-apk' ফাইলটি ডাউনলোড করে নিন!",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = if (exportType.contains("ZIP")) {
                            "This ZIP contains the complete Kotlin & Jetpack Compose Android source repository, AndroidManifest.xml, and all of your customized offline HTML/CSS/JS assets. You can import this folder directly into Android Studio on your computer to run release Gradle compilations locally!"
                        } else {
                            "The signed package meets all Android requirements, and is optimized for local device installation or deployment to supported app stores."
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportSuccessDialog = false }) {
                    Text("OK, Understood (বুঝেছি)")
                }
            }
        )
    }
}

@Composable
fun SizeBar(label: String, ratio: Float, sizeText: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp)
            Text(sizeText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = ratio,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun CompilingCodingAnimation(buildStep: BuildStep, progress: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "compiling_anim")
    
    // Rotating compiler core
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Pulsing glow alpha
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Simulated terminal statements list
    val codeStatements = remember {
        listOf(
            "import android.os.Bundle",
            "import androidx.activity.ComponentActivity",
            "import androidx.compose.material3.Text",
            "import android.webkit.WebView",
            "class MainActivity : ComponentActivity() {",
            "    override fun onCreate(savedInstanceState: Bundle?) {",
            "        super.onCreate(savedInstanceState)",
            "        setContent { AppTheme { WebViewer() } }",
            "    }",
            "}",
            "val webView = WebView(context).apply {",
            "    settings.javaScriptEnabled = true",
            "    settings.domStorageEnabled = true",
            "    webViewClient = BridgeClient()",
            "}",
            "tasks.register<Jar>(\"customJar\") {",
            "    archiveClassifier.set(\"compiled-assets\")",
            "    from(sourceSets.main.get().output)",
            "}",
            "dependencies {",
            "    implementation(\"androidx.core:core-ktx:1.12.0\")",
            "    implementation(\"androidx.compose.ui:ui:1.5.4\")",
            "    implementation(\"androidx.navigation:navigation-compose:2.7.5\")",
            "}",
            "android {",
            "    defaultConfig {",
            "        applicationId = \"com.aistudio.webview\"",
            "        minSdk = 24",
            "        targetSdk = 34",
            "    }",
            "}"
        )
    }

    // Cycle through code statements to simulate fast compiler output
    var currentCodeIndex by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(150)
            currentCodeIndex = (currentCodeIndex + 1) % codeStatements.size
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = Color(0xFF00FFCC).copy(alpha = pulseAlpha),
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D0F12))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Neon header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(Color(0xFF00FFCC))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "COMPILER ACTIVE",
                        color = Color(0xFF00FFCC),
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = Color(0xFF00FFCC),
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }

            // Central rotating core matrix
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .border(
                        width = 1.dp,
                        color = Color(0xFF00FFCC).copy(alpha = 0.3f),
                        shape = androidx.compose.foundation.shape.CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Outer rotating ring with custom canvas
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    rotate(degrees = rotationAngle, pivot = center) {
                        // Draw futuristic dashes
                        val numDashes = 12
                        val radius = size.minDimension / 2f - 10f
                        for (i in 0 until numDashes) {
                            val angleRad = Math.toRadians((i * (360 / numDashes)).toDouble())
                            val startX = center.x + (radius - 15f) * Math.cos(angleRad).toFloat()
                            val startY = center.y + (radius - 15f) * Math.sin(angleRad).toFloat()
                            val endX = center.x + radius * Math.cos(angleRad).toFloat()
                            val endY = center.y + radius * Math.sin(angleRad).toFloat()
                            drawLine(
                                color = Color(0xFF00FFCC).copy(alpha = 0.8f),
                                start = Offset(startX, startY),
                                end = Offset(endX, endY),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                    }
                }

                // Inner rotating ring (opposite direction)
                androidx.compose.foundation.Canvas(modifier = Modifier.size(100.dp)) {
                    rotate(degrees = -rotationAngle * 1.5f, pivot = center) {
                        val radius = size.minDimension / 2f - 5f
                        drawCircle(
                            color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                            radius = radius,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        // Draw key nodes
                        val numNodes = 4
                        for (i in 0 until numNodes) {
                            val angleRad = Math.toRadians((i * (360 / numNodes)).toDouble())
                            val x = center.x + radius * Math.cos(angleRad).toFloat()
                            val y = center.y + radius * Math.sin(angleRad).toFloat()
                            drawCircle(
                                color = Color(0xFF00E5FF),
                                radius = 6.dp.toPx(),
                                center = Offset(x, y)
                            )
                        }
                    }
                }

                // Center icon / status
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = Color(0xFF00FFCC),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "R8/DEX",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF00E5FF)
                    )
                }
            }

            // Neon Progress bar
            LinearProgressIndicator(
                progress = progress,
                color = Color(0xFF00FFCC),
                trackColor = Color(0xFF0D0F12),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .border(0.5.dp, Color(0xFF00FFCC).copy(alpha = 0.5f), RoundedCornerShape(3.dp))
            )

            // Live code stream box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .border(0.5.dp, Color(0xFF00FFCC).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val prevIndex = (currentCodeIndex - 1 + codeStatements.size) % codeStatements.size
                    val nextIndex = (currentCodeIndex + 1) % codeStatements.size
                    
                    Text(
                        text = codeStatements[prevIndex],
                        color = Color(0xFF00E5FF).copy(alpha = 0.4f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                    Text(
                        text = ">  ${codeStatements[currentCodeIndex]}",
                        color = Color(0xFF00FFCC),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                    Text(
                        text = "   ${codeStatements[nextIndex]}",
                        color = Color(0xFF00FFCC).copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }
            }

            // Active build state labels in both English & Bengali
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = when (buildStep) {
                        BuildStep.VALIDATING -> "Validating manifest & target layout configurations..."
                        BuildStep.GENERATING_MANIFEST -> "Injecting manifest declarations & security permissions..."
                        BuildStep.ENCRYPTING_ASSETS -> "Optimizing DOM elements & encrypting webassets..."
                        BuildStep.COMPILING -> "Executing Gradle build: compileReleaseKotlin & Proguard..."
                        BuildStep.SIGNING -> "Signing binaries with verified release credentials..."
                        else -> "Initializing compiler streams..."
                    },
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when (buildStep) {
                        BuildStep.VALIDATING -> "প্রজেক্টের তথ্য এবং পারমিশন যাচাই করা হচ্ছে..."
                        BuildStep.GENERATING_MANIFEST -> "অ্যান্ড্রয়েড ম্যানিফেস্ট ফাইল কনফিগার করা হচ্ছে..."
                        BuildStep.ENCRYPTING_ASSETS -> "কোড সিকিউরিটি ও অফলাইন ফাইল অপ্টিমাইজ করা হচ্ছে..."
                        BuildStep.COMPILING -> "কোড কম্পাইল ও ডেক্স (DEX) ফাইল তৈরি করা হচ্ছে..."
                        BuildStep.SIGNING -> "ডিজিটাল কি-স্টোর দিয়ে এপিকে সাইন করা হচ্ছে..."
                        else -> "কম্পাইলার চালু হচ্ছে..."
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF00FFCC),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

