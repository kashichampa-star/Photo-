package com.example

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.util.configureAppCheck
import com.example.viewmodel.AiUiState
import com.example.viewmodel.PhotoEditorViewModel
import com.example.viewmodel.PhotoFilter
import com.example.viewmodel.Adjustments

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // REQUIRED: Configure App Check before UI or Firebase operations
        configureAppCheck(this, intent)

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PhotoEditorApp()
                }
            }
        }
    }
}

@Composable
fun PhotoEditorApp() {
    val viewModel: PhotoEditorViewModel = viewModel()
    val currentBitmap by viewModel.currentBitmap.collectAsState()
    val aiState by viewModel.aiState.collectAsState()
    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    viewModel.setImage(bitmap)
                    viewModel.dslrOneClickPortrait()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (currentBitmap == null) {
            val sampleBitmap = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(sampleBitmap)
            val paint = android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, 1200f, 1600f,
                    intArrayOf(android.graphics.Color.parseColor("#141E30"), android.graphics.Color.parseColor("#243B55")),
                    null, android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, 1200f, 1600f, paint)
            paint.shader = null
            paint.color = android.graphics.Color.WHITE
            paint.textSize = 72f
            paint.isAntiAlias = true
            canvas.drawText("DSLR Studio Pro", 280f, 750f, paint)
            viewModel.setImage(sampleBitmap)
        }
    }

    var currentScreen by remember { mutableStateOf("home") }

    when (currentScreen) {
        "home" -> HomeScreen(
            viewModel = viewModel,
            onOpenGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onGotoEditor = { currentScreen = "editor" }
        )
        "editor" -> EditorScreen(
            viewModel = viewModel,
            onBack = { currentScreen = "home" }
        )
    }

    when (val state = aiState) {
        is AiUiState.Processing -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 4.dp)
                        Text(
                            text = "📸 DSLR AI Studio Processing...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Applying f/1.4 bokeh, skin retouch & 4K HDR...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        is AiUiState.Success -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissAiState() },
                title = { Text("📸 DSLR Masterpiece Ready") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(onClick = { viewModel.dismissAiState() }) {
                        Text("View Studio Result")
                    }
                }
            )
        }
        is AiUiState.Error -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissAiState() },
                title = { Text("Studio Notice") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(onClick = { viewModel.dismissAiState() }) {
                        Text("Dismiss")
                    }
                }
            )
        }
        else -> {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PhotoEditorViewModel,
    onOpenGallery: () -> Unit,
    onGotoEditor: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Camera, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("DSLR AI Studio Pro", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge { Text("Professional Photographer Suite") }
                        Text(
                            text = "1-Click DSLR Portrait Engine",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "f/1.4 Bokeh, Skin Retouch, HDR & 4K Lossless Export.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Giant 1-Click DSLR Portrait Button
            Button(
                onClick = {
                    viewModel.dslrOneClickPortrait()
                    onGotoEditor()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.CameraEnhance, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("📸 1-Click DSLR Photo Ready", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    onOpenGallery()
                    onGotoEditor()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Open Photo Gallery", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    val sampleBitmap = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(sampleBitmap)
                    val paint = android.graphics.Paint().apply {
                        shader = android.graphics.LinearGradient(
                            0f, 0f, 1200f, 1600f,
                            intArrayOf(android.graphics.Color.parseColor("#FF416C"), android.graphics.Color.parseColor("#FF4B2B")),
                            null, android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, 1200f, 1600f, paint)
                    paint.shader = null
                    paint.color = android.graphics.Color.WHITE
                    paint.textSize = 64f
                    paint.isAntiAlias = true
                    canvas.drawText("Studio Model Portrait", 220f, 750f, paint)
                    viewModel.setImage(sampleBitmap)
                    viewModel.dslrOneClickPortrait()
                    onGotoEditor()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Load Studio Sample & DSLR 1-Click", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Powered by Firebase AI Logic & Gemini",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: PhotoEditorViewModel,
    onBack: () -> Unit
) {
    val currentBitmap by viewModel.currentBitmap.collectAsState()
    val adjustments by viewModel.adjustments.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf("retouch") }
    var showBgDialog by remember { mutableStateOf(false) }
    var showInpaintDialog by remember { mutableStateOf(false) }
    var customBgPrompt by remember { mutableStateOf("") }
    var inpaintPrompt by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DSLR Pro Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // 1-Click DSLR Top Button
                    IconButton(onClick = { viewModel.dslrOneClickPortrait() }) {
                        Icon(Icons.Default.CameraEnhance, contentDescription = "1-Click DSLR", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.resetEdits() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                    // 4K High-Res Export Button
                    IconButton(onClick = {
                        val exportBmp = viewModel.get4KExportBitmap()
                        if (exportBmp != null) {
                            try {
                                val uri = context.contentResolver.insert(
                                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                    android.content.ContentValues().apply {
                                        put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "DSLR_4K_Studio_${System.currentTimeMillis()}.jpg")
                                        put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                    }
                                )
                                if (uri != null) {
                                    val fos = context.contentResolver.openOutputStream(uri)
                                    if (fos != null) {
                                        exportBmp.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                                        fos.close()
                                        Toast.makeText(context, "Saved 4K High-Res Masterpiece!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Failed to open output stream", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(context, "Failed to create media entry", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to export 4K image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Icon(Icons.Default.HighQuality, contentDescription = "Export 4K", tint = MaterialTheme.colorScheme.tertiary)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.CameraEnhance, contentDescription = null) },
                        label = { Text("1-Click DSLR") },
                        selected = false,
                        onClick = { viewModel.dslrOneClickPortrait() }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Face, contentDescription = null) },
                        label = { Text("Retouch") },
                        selected = activeTab == "retouch",
                        onClick = { activeTab = "retouch" }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        label = { Text("Adjust") },
                        selected = activeTab == "adjust",
                        onClick = { activeTab = "adjust" }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.FilterVintage, contentDescription = null) },
                        label = { Text("Filters") },
                        selected = activeTab == "filters",
                        onClick = { activeTab = "filters" }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text("AI Studio") },
                        selected = activeTab == "ai",
                        onClick = { activeTab = "ai" }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.DarkGray),
                contentAlignment = Alignment.Center
            ) {
                if (currentBitmap != null) {
                    Image(
                        bitmap = currentBitmap!!.asImageBitmap(),
                        contentDescription = "DSLR Studio Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    CircularProgressIndicator(color = Color.White)
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        "retouch" -> {
                            Text("Advanced DSLR Retouching", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdjustmentSlider(
                                    label = "DSLR f/1.4 Bokeh Blur",
                                    value = adjustments.dslrBokeh,
                                    range = 0f..25f,
                                    onValueChange = { viewModel.updateAdjustments(adjustments.copy(dslrBokeh = it)) }
                                )
                                AdjustmentSlider(
                                    label = "Skin Retouch Smoothing",
                                    value = adjustments.skinSmooth,
                                    range = 0f..1f,
                                    onValueChange = { viewModel.updateAdjustments(adjustments.copy(skinSmooth = it)) }
                                )
                                AdjustmentSlider(
                                    label = "HDR Tone Mapping",
                                    value = adjustments.hdrPunch,
                                    range = 0f..1f,
                                    onValueChange = { viewModel.updateAdjustments(adjustments.copy(hdrPunch = it)) }
                                )
                            }
                        }
                        "adjust" -> {
                            Text("Professional Color Grading", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdjustmentSlider(
                                    label = "Brightness",
                                    value = adjustments.brightness,
                                    range = -1f..1f,
                                    onValueChange = { viewModel.updateAdjustments(adjustments.copy(brightness = it)) }
                                )
                                AdjustmentSlider(
                                    label = "Contrast",
                                    value = adjustments.contrast,
                                    range = 0.5f..2f,
                                    onValueChange = { viewModel.updateAdjustments(adjustments.copy(contrast = it)) }
                                )
                                AdjustmentSlider(
                                    label = "Saturation",
                                    value = adjustments.saturation,
                                    range = 0f..2f,
                                    onValueChange = { viewModel.updateAdjustments(adjustments.copy(saturation = it)) }
                                )
                            }
                        }
                        "filters" -> {
                            Text("Cinematic Filters", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(PhotoFilter.values()) { filter ->
                                    FilterChip(
                                        selected = selectedFilter == filter,
                                        onClick = { viewModel.setFilter(filter) },
                                        label = { Text(filter.title) }
                                    )
                                }
                            }
                        }
                        "ai" -> {
                            Text("Photographer AI Tools", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    Button(onClick = { viewModel.dslrOneClickPortrait() }) {
                                        Icon(Icons.Default.CameraEnhance, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("1-Click DSLR")
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = { viewModel.aiMagicEnhance() }) {
                                        Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("AI Magic Enhance")
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = { showBgDialog = true }) {
                                        Icon(Icons.Default.Layers, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("AI Background Studio")
                                    }
                                }
                                item {
                                    OutlinedButton(onClick = { showInpaintDialog = true }) {
                                        Icon(Icons.Default.CleaningServices, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("AI Object Eraser")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBgDialog) {
        AlertDialog(
            onDismissRequest = { showBgDialog = false },
            title = { Text("AI Background Studio") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose background action or enter custom studio prompt:")
                    OutlinedTextField(
                        value = customBgPrompt,
                        onValueChange = { customBgPrompt = it },
                        label = { Text("Custom Background (e.g., Luxury Studio)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showBgDialog = false
                    viewModel.aiBackgroundProcess("replace", customBgPrompt)
                }) {
                    Text("Apply AI Background")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showBgDialog = false
                    viewModel.aiBackgroundProcess("remove", "")
                }) {
                    Text("Remove Background")
                }
            }
        )
    }

    if (showInpaintDialog) {
        AlertDialog(
            onDismissRequest = { showInpaintDialog = false },
            title = { Text("AI Object Eraser & Inpainting") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Describe object to remove or replace:")
                    OutlinedTextField(
                        value = inpaintPrompt,
                        onValueChange = { inpaintPrompt = it },
                        label = { Text("Object Description (e.g., stray object)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showInpaintDialog = false
                    viewModel.aiObjectInpaint(inpaintPrompt)
                }) {
                    Text("Erase with AI")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInpaintDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AdjustmentSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(String.format("%.2f", value), style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.height(24.dp)
        )
    }
}
