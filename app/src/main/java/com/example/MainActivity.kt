package com.example

import kotlin.math.max
import kotlin.math.min
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import java.io.InputStream
import java.util.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(dynamicColor = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F172A) // Sleek Premium Slate Indigo Background
                ) {
                    ToonCraftWorkspace()
                }
            }
        }
    }
}

// Converts a chosen photo Gallery URI into a usable Android Bitmap safely
fun uriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToonCraftWorkspace(viewModel: ToonEditorViewModel = viewModel()) {
    val context = LocalContext.current
    
    // Core VM state mappings
    val filteredBitmap by viewModel.filteredBitmap.collectAsStateWithLifecycle()
    val currentFilter by viewModel.currentFilter.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val isAnimated by viewModel.isAnimated.collectAsStateWithLifecycle()
    
    // Brush State mapping
    val brushColor by viewModel.brushColor.collectAsStateWithLifecycle()
    val brushSize by viewModel.brushSize.collectAsStateWithLifecycle()
    val brushOpacity by viewModel.brushOpacity.collectAsStateWithLifecycle()
    val selectedBrushStyle by viewModel.selectedBrushStyle.collectAsStateWithLifecycle()
    val drawingPaths by viewModel.drawingPaths.collectAsStateWithLifecycle()
    val activeSpeechOverlay by viewModel.activeOverlaySpeechBubble.collectAsStateWithLifecycle()

    var showBrushSettings by remember { mutableStateOf(false) }
    var showPresetSelector by remember { mutableStateOf(false) }
    var currentSpeechInput by remember { mutableStateOf("POW!") }

    // Launcher for Custom device image selection
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bmp = uriToBitmap(context, uri)
            if (bmp != null) {
                viewModel.setImage(bmp)
                Toast.makeText(context, "Image Loaded Successfully!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to parse image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color(0xFF0F172A),
        topBar = {
            Column {
                // Top Custom Header logo and high-end styling
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFF43F5E), Color(0xFFD946EF))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "T",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ToonCraft",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Undo Redo Reset Panel action toolbar
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.undo() },
                            modifier = Modifier.testTag("undo_button")
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = "Undo stroke", tint = Color.White)
                        }
                        IconButton(
                            onClick = { viewModel.redo() },
                            modifier = Modifier.testTag("redo_button")
                        ) {
                            Icon(Icons.Default.Redo, contentDescription = "Redo stroke", tint = Color.White)
                        }
                        IconButton(
                            onClick = { viewModel.clearCanvas() },
                            modifier = Modifier.testTag("clear_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear brush draws", tint = Color.White)
                        }
                    }
                }

                // Sub action selection toolbar: Gallery Import / Load Presets / Toggle Live Animation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF38BDF8))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery", fontSize = 13.sp, color = Color.White)
                    }

                    Button(
                        onClick = { showPresetSelector = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("presets_button")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFBBF24))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Art Templates", fontSize = 13.sp, color = Color.White)
                    }

                    Button(
                        onClick = { viewModel.toggleAnimation() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAnimated) Color(0xFF10B981) else Color(0xFF334155)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("animate_toggle")
                    ) {
                        Icon(
                            if (isAnimated) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAnimated) "Animated" else "Static toons", fontSize = 13.sp, color = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF0F172A))
        ) {
            // Main Creative Layout: Editor canvas in middle, controls at bottom
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                
                // 1. Interactive Drawing & Comic Canvas Frame container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ComicCanvasFrame(
                        bitmap = filteredBitmap,
                        paths = drawingPaths,
                        onAddPath = { viewModel.addPath(it) },
                        brushColor = brushColor,
                        brushSize = brushSize,
                        brushOpacity = brushOpacity,
                        brushStyle = selectedBrushStyle,
                        isAnimated = isAnimated,
                        activeSpeechBubble = activeSpeechOverlay,
                        modifier = Modifier
                            .fillMaxSize(0.95f)
                            .aspectRatio(1f)
                    )

                    // Spinner loading when filter is processing asynchronously
                    if (isProcessing) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xE60F1728)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = Color(0xFFF43F5E),
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Inking magical pixels...",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // 2. Animated Sticker Speech Bubble quick typist strip
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Comic Speech Bubble Overlay",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (activeSpeechOverlay != null) {
                                TextButton(
                                    onClick = { viewModel.setOverlaySpeechBubble(null) },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Remove Bubble", color = Color(0xFFF43F5E), fontSize = 11.sp)
                                }
                            }
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val presetSpells = listOf("POW!", "KAPOW!", "BANG!", "BOOM!", "WOW!", "LOVE IT!")
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(presetSpells) { spell ->
                                    FilterChip(
                                        selected = activeSpeechOverlay == spell,
                                        onClick = { 
                                            currentSpeechInput = spell
                                            viewModel.setOverlaySpeechBubble(spell)
                                        },
                                        label = { Text(spell, fontSize = 11.sp, fontWeight = FontWeight.Black) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFFFBBF24),
                                            selectedLabelColor = Color(0xFF1E1B4B),
                                            containerColor = Color(0xFF334155),
                                            labelColor = Color.White
                                        ),
                                        border = null
                                    )
                                }
                            }

                            // Custom bubble typist textfield
                            TextField(
                                value = currentSpeechInput,
                                onValueChange = {
                                    currentSpeechInput = it
                                    viewModel.setOverlaySpeechBubble(it)
                                },
                                modifier = Modifier
                                    .width(90.dp)
                                    .height(40.dp)
                                    .testTag("speech_bubble_input"),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFF334155),
                                    unfocusedContainerColor = Color(0xFF334155),
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                placeholder = { Text("TEXT", fontSize = 11.sp, color = Color.Gray) },
                                shape = RoundedCornerShape(8.dp),
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // 3. Quick Float trigger customized paint brush configuration tray
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clickable { showBrushSettings = !showBrushSettings },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Tiny custom preview circle showing current selected brush paint settings
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(brushColor.copy(alpha = brushOpacity))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Brush Settings [Tap to configure]",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${selectedBrushStyle.displayName} • Size ${brushSize.toInt()}dp • Opacity ${(brushOpacity * 100).toInt()}%",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showBrushSettings) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Expand/Collapse brush panel",
                            tint = Color.White
                        )
                    }
                }

                // Animated brush setting expansion drawer
                AnimatedVisibility(
                    visible = showBrushSettings,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF131D31)),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF3B82F6))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Color selection row
                            Text("PIGMENT COLOR", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            val brushColors = listOf(
                                Color(0xFFEC4899), // Hot Pink
                                Color(0xFF06B6D4), // Cyan
                                Color(0xFF10B981), // Neon Green
                                Color(0xFFFBBF24), // Comic Yellow
                                Color(0xFF8B5CF6), // Magic Purple
                                Color(0xFFFFFFFF), // Chalk White
                                Color(0xFF1E1B4B)  // Dark Ink Deep Blue
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                brushColors.forEach { color ->
                                    val isSelected = brushColor == color
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.setBrushColor(color) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Custom brush styles row selector
                            Text("BRUSH STYLE", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BrushStyle.values().forEach { style ->
                                    val isSelected = selectedBrushStyle == style
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF2563EB) else Color(0xFF1E293B))
                                            .border(1.dp, if (isSelected) Color(0xFF60A5FA) else Color(0xFF334155), RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setBrushStyle(style) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            style.displayName,
                                            fontSize = 11.sp,
                                            color = if (isSelected) Color.White else Color.Gray,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Size Slider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("BRUSH SIZE", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${brushSize.toInt()} px", color = Color.White, fontSize = 11.sp)
                            }
                            Slider(
                                value = brushSize,
                                onValueChange = { viewModel.setBrushSize(it) },
                                valueRange = 4f..60f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF3B82F6),
                                    activeTrackColor = Color(0xFF2563EB),
                                    inactiveTrackColor = Color(0xFF1E293B)
                                )
                            )

                            // Opacity Slider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("BRUSH OPACITY", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${(brushOpacity * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                            }
                            Slider(
                                value = brushOpacity,
                                onValueChange = { viewModel.setBrushOpacity(it) },
                                valueRange = 0.1f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF3B82F6),
                                    activeTrackColor = Color(0xFF2563EB),
                                    inactiveTrackColor = Color(0xFF1E293B)
                                )
                            )
                        }
                    }
                }

                // 4. Instant Filter Toolbar Dock selector row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Text(
                        text = "INSTANT MAGIC TOON FILTER",
                        color = Color.Gray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ToonFilters.FilterType.values()) { filter ->
                            val isSelected = currentFilter == filter
                            Card(
                                modifier = Modifier
                                    .width(96.dp)
                                    .clickable { viewModel.selectFilter(filter) }
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) Color(0xFFF43F5E) else Color(0xFF334155),
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Color(0xFF1E1B4B) else Color(0xFF1E293B)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Simulated colorful micro lens preview filter icon
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = when (filter) {
                                                        ToonFilters.FilterType.NORMAL -> listOf(Color(0xFF38BDF8), Color(0xFF0369A1))
                                                        ToonFilters.FilterType.CLASSIC_TOON -> listOf(Color(0xFFF43F5E), Color(0xFF9F1239))
                                                        ToonFilters.FilterType.ANIME_GLOW -> listOf(Color(0xFFFBBF24), Color(0xFFB45309))
                                                        ToonFilters.FilterType.漫画_INK -> listOf(Color(0xFFECECEC), Color(0xFF111111))
                                                        ToonFilters.FilterType.POP_ART -> listOf(Color(0xFFD946EF), Color(0xFF701A75))
                                                        ToonFilters.FilterType.CYBERPUNK -> listOf(Color(0xFF06B6D4), Color(0xFF6366F1))
                                                        ToonFilters.FilterType.SKETCH -> listOf(Color(0xFF9CA3AF), Color(0xFF374151))
                                                    }
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (filter) {
                                                ToonFilters.FilterType.NORMAL -> Icons.Default.FilterFrames
                                                ToonFilters.FilterType.CLASSIC_TOON -> Icons.Default.Palette
                                                ToonFilters.FilterType.ANIME_GLOW -> Icons.FontAwesomeAutoBubble()
                                                ToonFilters.FilterType.漫画_INK -> Icons.FontAwesomeBubbleBook()
                                                ToonFilters.FilterType.POP_ART -> Icons.Default.ArtTrack
                                                ToonFilters.FilterType.CYBERPUNK -> Icons.Default.FlashOn
                                                ToonFilters.FilterType.SKETCH -> Icons.Default.Create
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = filter.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Artist custom dynamic local templates dialog
    if (showPresetSelector) {
        Dialog(onDismissRequest = { showPresetSelector = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                border = BorderStroke(1.5.dp, Color(0xFFFBBF24))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🎨 Choose Artist Canvas",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Instant outline templates to paint on!",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val templates = listOf(
                        Triple(0, "Cyber Sunset Peak", "Neon mountain peak landscape"),
                        Triple(1, "Manga Comic Cat", "Polka dot cat cartoon outline"),
                        Triple(2, "Stylized Punk Avatar", "Futuristic high-contrast avatar silhouette")
                    )

                    templates.forEach { (id, title, desc) ->
                        Button(
                            onClick = {
                                viewModel.loadPresetTemplate(id)
                                showPresetSelector = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                Text(desc, color = Color.Gray, fontSize = 10.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = { showPresetSelector = false }) {
                        Text("Cancel", color = Color(0xFFF43F5E))
                    }
                }
            }
        }
    }
}

// Special custom graphic draw-helper to mimic speech balloon overlay icons and others
private fun Icons.FontAwesomeAutoBubble(): ImageVector = Icons.Default.AutoAwesome
private fun Icons.FontAwesomeBubbleBook(): ImageVector = Icons.Default.Book

@Composable
fun ComicCanvasFrame(
    bitmap: Bitmap?,
    paths: List<ToonPath>,
    onAddPath: (ToonPath) -> Unit,
    brushColor: Color,
    brushSize: Float,
    brushOpacity: Float,
    brushStyle: BrushStyle,
    isAnimated: Boolean,
    activeSpeechBubble: String?,
    modifier: Modifier = Modifier
) {
    // Canvas finger points builder
    var currentPoints = remember { mutableStateListOf<Offset>() }

    // Double frame cell-animation wiggle animation values
    val infiniteTransition = rememberInfiniteTransition(label = "RubberHoseJitter")
    
    val wiggleX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(120, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jitterX"
    )

    val wiggleY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(140, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jitterY"
    )

    val frameRotation by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(180, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    val soundPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Speed lines angle animation
    val speedLinesPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "speed_lines"
    )

    // Applied responsive physical wiggling effect mimicking vintage hand-traced animation
    val activeJitter = if (isAnimated) Offset(wiggleX, wiggleY) else Offset.Zero
    val activeRotation = if (isAnimated) frameRotation else 0f

    // Standard high-contrast thick asymmetric outline frame representing real comic page
    Box(
        modifier = modifier
            .rotate(activeRotation)
            .shadow(
                elevation = 16.dp, 
                shape = RoundedCornerShape(24.dp), 
                ambientColor = Color(0xFFF43F5E), 
                spotColor = Color(0xFF38BDF8)
            )
            .background(Color.White, RoundedCornerShape(24.dp))
            .border(5.dp, Color(0xFF1E1B4B), RoundedCornerShape(24.dp))
            .padding(5.dp) // Comic inner gutter border
            .clip(RoundedCornerShape(19.dp))
            .clipToBounds()
    ) {
        // Base Content Layer: Render Cartoonifed processed Image
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1E1B4B))
                .pointerInput(brushColor, brushSize, brushOpacity, brushStyle) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            currentPoints.clear()
                            currentPoints.add(offset)
                        },
                        onDrag = { change, _ ->
                            currentPoints.add(change.position)
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                onAddPath(
                                    ToonPath(
                                        points = currentPoints.toList(),
                                        color = brushColor,
                                        size = brushSize,
                                        opacity = brushOpacity,
                                        brushStyle = brushStyle
                                    )
                                )
                                currentPoints.clear()
                            }
                        }
                    )
                }
        ) {
            // Actual Filtered Image
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Cartoonified Image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Tap below to choose a filter or load template!",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // High priority speed action lines for classic anime feel!
            if (isAnimated) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clipToBounds()
                ) {
                    val halfW = size.width / 2f
                    val halfH = size.height / 2f
                    val lineCount = 30
                    val randomValue = Random(42)
                    
                    // Radially draw speed lines outwards from center gutter
                    for (i in 0 until lineCount) {
                        val angleDeg = (i * 360f / lineCount) + speedLinesPhase
                        val angleRad = Math.toRadians(angleDeg.toDouble())
                        
                        val startLength = max(size.width, size.height) * 0.35f
                        val endLength = max(size.width, size.height) * 0.7f
                        
                        val cos = Math.cos(angleRad).toFloat()
                        val sin = Math.sin(angleRad).toFloat()
                        
                        val x1 = halfW + cos * startLength
                        val y1 = halfH + sin * startLength
                        val x2 = halfW + cos * endLength
                        val y2 = halfH + sin * endLength

                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 3f + (randomValue.nextFloat() * 4f)
                        )
                    }
                }
            }

            // Overlaid user's custom brush paths canvas layer
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .offset(activeJitter.x.dp, activeJitter.y.dp)
            ) {
                // Completed strokes
                paths.forEach { pathObj ->
                    drawComicPath(this, pathObj)
                }

                // Currently active line stroke in gesture build
                if (currentPoints.isNotEmpty()) {
                    val activePath = ToonPath(
                        points = currentPoints.toList(),
                        color = brushColor,
                        size = brushSize,
                        opacity = brushOpacity,
                        brushStyle = brushStyle
                    )
                    drawComicPath(this, activePath)
                }
            }

            // Beautiful Anime star/particles drift overlay
            if (isAnimated) {
                Canvas(
                    modifier = Modifier.matchParentSize()
                ) {
                    val r = Random(99)
                    for (i in 0..6) {
                        val px = r.nextFloat() * size.width
                        // Drift upwards based on system time frame offset
                        val timeOffset = (System.currentTimeMillis() / 20) % size.height.toInt()
                        val py = (size.height - (r.nextFloat() * size.height + timeOffset)) % size.height
                        
                        // Drawn neat neon shining stars
                        val starSize = 8f + (r.nextFloat() * 12f)
                        val points = listOf(
                            Offset(px, py - starSize),
                            Offset(px + starSize * 0.3f, py - starSize * 0.3f),
                            Offset(px + starSize, py),
                            Offset(px + starSize * 0.3f, py + starSize * 0.3f),
                            Offset(px, py + starSize),
                            Offset(px - starSize * 0.3f, py + starSize * 0.3f),
                            Offset(px - starSize, py),
                            Offset(px - starSize * 0.3f, py - starSize * 0.3f)
                        )
                        val starPath = Path().apply {
                            moveTo(points[0].x, points[0].y)
                            for (p in 1 until points.size) {
                                lineTo(points[p].x, points[p].y)
                            }
                            close()
                        }
                        drawPath(
                            path = starPath,
                            color = Color(0xFFFBBF24).copy(alpha = 0.45f) // Glowing warm yellow star sparkles
                        )
                    }
                }
            }

            // Pulsing speech bubble overlay floating in top corner
            if (activeSpeechBubble != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .scale(soundPulseScale)
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .background(Color(0xFFFBBF24), RoundedCornerShape(16.dp))
                        .border(3.dp, Color(0xFF1E1B4B), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = activeSpeechBubble,
                        color = Color(0xFF1E1B4B),
                        fontSize = 16.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

// Complex customized vector calculation drawing each style of comic brushes
fun drawComicPath(
    drawScope: DrawScope,
    toonPath: ToonPath
) {
    if (toonPath.points.size < 2) return
    val path = Path().apply {
        val first = toonPath.points.first()
        moveTo(first.x, first.y)
        for (i in 1 until toonPath.points.size) {
            val p = toonPath.points[i]
            lineTo(p.x, p.y)
        }
    }

    when (toonPath.brushStyle) {
        BrushStyle.MARKER -> {
            drawScope.drawPath(
                path = path,
                color = toonPath.color.copy(alpha = toonPath.opacity),
                style = Stroke(
                    width = toonPath.size,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        BrushStyle.NEON -> {
            // Neon Glow aura overlay effect
            drawScope.drawPath(
                path = path,
                color = toonPath.color.copy(alpha = 0.22f * toonPath.opacity),
                style = Stroke(
                    width = toonPath.size * 2.4f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawScope.drawPath(
                path = path,
                color = toonPath.color.copy(alpha = 0.55f * toonPath.opacity),
                style = Stroke(
                    width = toonPath.size * 1.6f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawScope.drawPath(
                path = path,
                color = Color.White.copy(alpha = toonPath.opacity),
                style = Stroke(
                    width = toonPath.size * 0.45f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        BrushStyle.INKED -> {
            // Inked double stroke contour outline layout
            drawScope.drawPath(
                path = path,
                color = Color(0xFF1E1B4B),
                style = Stroke(
                    width = toonPath.size * 1.5f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawScope.drawPath(
                path = path,
                color = toonPath.color.copy(alpha = toonPath.opacity),
                style = Stroke(
                    width = toonPath.size * 0.7f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        BrushStyle.SPRAY -> {
            // Spray custom pixel disperse dots
            val dotRadius = max(2.5f, toonPath.size * 0.08f)
            val random = Random(42)
            toonPath.points.forEach { pt ->
                // Scatter multiple dots around path coordinates
                for (i in 0..4) {
                    val radius = toonPath.size * 1.4f * random.nextFloat()
                    val theta = random.nextFloat() * 2 * Math.PI
                    val rx = pt.x + (radius * kotlin.math.cos(theta)).toFloat()
                    val ry = pt.y + (radius * kotlin.math.sin(theta)).toFloat()
                    drawScope.drawCircle(
                        color = toonPath.color.copy(alpha = toonPath.opacity),
                        radius = dotRadius,
                        center = Offset(rx, ry)
                    )
                }
            }
        }
    }
}
