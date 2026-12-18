package com.example.ui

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
                    viewModel.oneClickInstantEdit()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (currentBitmap == null) {
            val sampleBitmap = Bitmap.createBitmap(800, 1000, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(sampleBitmap)
            val paint = android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, 800f, 1000f,
                    intArrayOf(android.graphics.Color.parseColor("#4A0E4E"), android.graphics.Color.parseColor("#0F2027")),
                    null, android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, 800f, 1000f, paint)
            paint.shader = null
            paint.color = android.graphics.Color.WHITE
            paint.textSize = 64f
            paint.isAntiAlias = true
            canvas.drawText("AI Photo Pro", 180f, 500f, paint)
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
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "⚡ 1-Click AI Masterclass...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Applying pro color grade & AI filters...",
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
                title = { Text("⚡ AI Pro Ready") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(onClick = { viewModel.dismissAiState() }) {
                        Text("Continue Editing")
                    }
                }
            )
        }
        is AiUiState.Error -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissAiState() },
                title = { Text("AI Notice") },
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
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("AI Photo Pro", fontWeight = FontWeight.Bold)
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
                        Badge { Text("1-Click Masterpiece") }
                        Text(
                            text = "Instant Pro AI Editor",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "One tap makes your photos studio-ready instantly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Giant 1-Click Instant Edit Button
            Button(
                onClick = {
                    viewModel.oneClickInstantEdit()
                    onGotoEditor()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("⚡ 1-Click Instant Pro Edit", fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
                    val sampleBitmap = Bitmap.createBitmap(800, 1000, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(sampleBitmap)
                    val paint = android.graphics.Paint().apply {
                        shader = android.graphics.LinearGradient(
                            0f, 0f, 800f, 1000f,
                            intArrayOf(android.graphics.Color.parseColor("#FF416C"), android.graphics.Color.parseColor("#FF4B2B")),
                            null, android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, 800f, 1000f, paint)
                    paint.shader = null
                    paint.color = android.graphics.Color.WHITE
                    paint.textSize = 56f
                    paint.isAntiAlias = true
                    canvas.drawText("Sunset Portrait", 180f, 500f, paint)
                    viewModel.setImage(sampleBitmap)
                    viewModel.oneClickInstantEdit()
                    onGotoEditor()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Load Sample & 1-Click Pro", fontSize = 16.sp, fontWeight = FontWeight.Bold)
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

    var activeTab by remember { mutableStateOf("adjust") }
    var showBgDialog by remember { mutableStateOf(false) }
    var showInpaintDialog by remember { mutableStateOf(false) }
    var customBgPrompt by remember { mutableStateOf("") }
    var inpaintPrompt by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pro Editor", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // 1-Click Instant Pro Button in Top Bar
                    IconButton(onClick = { viewModel.oneClickInstantEdit() }) {
                        Icon(Icons.Default.FlashOn, contentDescription = "1-Click Pro", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.resetEdits() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                    IconButton(onClick = {
                        currentBitmap?.let { bmp ->
                            try {
                                val fos = context.contentResolver.openOutputStream(
                                    context.contentResolver.insert(
                                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                        android.content.ContentValues().apply {
                                            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "AI_Photo_${System.currentTimeMillis()}.jpg")
                                            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                        }
                                    )!!
                                )
                                if (fos != null) {
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                                    fos.close()
                                    Toast.makeText(context, "Saved to Gallery!", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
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
                        icon = { Icon(Icons.Default.FlashOn, contentDescription = null) },
                        label = { Text("1-Click Pro") },
                        selected = false,
                        onClick = { viewModel.oneClickInstantEdit() }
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
                        contentDescription = "Edited Photo",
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
                    .height(200.dp),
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
                        "adjust" -> {
                            Text("Professional Adjustments", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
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
                            Text("Advanced AI Tools", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    Button(onClick = { viewModel.oneClickInstantEdit() }) {
                                        Icon(Icons.Default.FlashOn, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("1-Click Masterpiece")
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
                    Text("Choose background action or enter custom prompt:")
                    OutlinedTextField(
                        value = customBgPrompt,
                        onValueChange = { customBgPrompt = it },
                        label = { Text("Custom Background (e.g., Cyberpunk City)") },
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
                        label = { Text("Object Description (e.g., tourists in background)") },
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
