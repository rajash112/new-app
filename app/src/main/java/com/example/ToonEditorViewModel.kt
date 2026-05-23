package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ToonPath(
    val points: List<Offset>,
    val color: Color,
    val size: Float,
    val opacity: Float,
    val brushStyle: BrushStyle
)

enum class BrushStyle(val displayName: String, val description: String) {
    MARKER("Marker", "Solid comic paint pen"),
    NEON("Magic Glow", "Radiant laser aura outline"),
    INKED("Inked", "Classic thick black outlined edge"),
    SPRAY("Ink Spray", "Retro scatter ink dots")
}

class ToonEditorViewModel : ViewModel() {

    private val _originalBitmap = MutableStateFlow<Bitmap?>(null)
    val originalBitmap: StateFlow<Bitmap?> = _originalBitmap.asStateFlow()

    private val _filteredBitmap = MutableStateFlow<Bitmap?>(null)
    val filteredBitmap: StateFlow<Bitmap?> = _filteredBitmap.asStateFlow()

    private val _currentFilter = MutableStateFlow(ToonFilters.FilterType.NORMAL)
    val currentFilter: StateFlow<ToonFilters.FilterType> = _currentFilter.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    // Brush Settings
    private val _brushColor = MutableStateFlow(Color(0xFFEC4899)) // Default Hot Pink
    val brushColor: StateFlow<Color> = _brushColor.asStateFlow()

    private val _brushSize = MutableStateFlow(16f) // DP
    val brushSize: StateFlow<Float> = _brushSize.asStateFlow()

    private val _brushOpacity = MutableStateFlow(1.0f)
    val brushOpacity: StateFlow<Float> = _brushOpacity.asStateFlow()

    private val _selectedBrushStyle = MutableStateFlow(BrushStyle.MARKER)
    val selectedBrushStyle: StateFlow<BrushStyle> = _selectedBrushStyle.asStateFlow()

    // Drawn paths lists for undo / redo
    private val _drawingPaths = MutableStateFlow<List<ToonPath>>(emptyList())
    val drawingPaths: StateFlow<List<ToonPath>> = _drawingPaths.asStateFlow()

    private val _undonePaths = MutableStateFlow<List<ToonPath>>(emptyList())

    // Animation / Sticker configurations
    private val _isAnimated = MutableStateFlow(true) // Start with playful live wiggles
    val isAnimated: StateFlow<Boolean> = _isAnimated.asStateFlow()

    private val _activeOverlaySpeechBubble = MutableStateFlow<String?>("POW!")
    val activeOverlaySpeechBubble: StateFlow<String?> = _activeOverlaySpeechBubble.asStateFlow()

    init {
        // Prepare initial beautiful preset bitmap
        viewModelScope.launch {
            val defaultBmp = createSampleSunsetBitmap()
            _originalBitmap.value = defaultBmp
            _filteredBitmap.value = defaultBmp
        }
    }

    // Set a custom image from Photo selection
    fun setImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _isProcessing.value = true
            val scaled = ToonFilters.downscaleIfNeeded(bitmap)
            _originalBitmap.value = scaled
            _drawingPaths.value = emptyList() // reset canvas on new image
            _undonePaths.value = emptyList()
            applyCurrentFilter()
        }
    }

    fun selectFilter(filterType: ToonFilters.FilterType) {
        if (_currentFilter.value == filterType) return
        _currentFilter.value = filterType
        viewModelScope.launch {
            applyCurrentFilter()
        }
    }

    private suspend fun applyCurrentFilter() {
        val src = _originalBitmap.value ?: return
        _isProcessing.value = true
        withContext(Dispatchers.Default) {
            val result = ToonFilters.applyFilter(src, _currentFilter.value)
            _filteredBitmap.value = result
        }
        _isProcessing.value = false
    }

    // Brush State setters
    fun setBrushColor(color: Color) {
        _brushColor.value = color
    }

    fun setBrushSize(size: Float) {
        _brushSize.value = size
    }

    fun setBrushOpacity(opacity: Float) {
        _brushOpacity.value = opacity
    }

    fun setBrushStyle(style: BrushStyle) {
        _selectedBrushStyle.value = style
    }

    // Canvas actions
    fun addPath(path: ToonPath) {
        _drawingPaths.value = _drawingPaths.value + path
        _undonePaths.value = emptyList() // clear redo history on new action
    }

    fun undo() {
        val current = _drawingPaths.value
        if (current.isNotEmpty()) {
            val last = current.last()
            _drawingPaths.value = current.dropLast(1)
            _undonePaths.value = _undonePaths.value + last
        }
    }

    fun redo() {
        val currentUndone = _undonePaths.value
        if (currentUndone.isNotEmpty()) {
            val lastUndone = currentUndone.last()
            _undonePaths.value = currentUndone.dropLast(1)
            _drawingPaths.value = _drawingPaths.value + lastUndone
        }
    }

    fun clearCanvas() {
        _drawingPaths.value = emptyList()
        _undonePaths.value = emptyList()
    }

    fun toggleAnimation() {
        _isAnimated.value = !_isAnimated.value
    }

    fun setOverlaySpeechBubble(bubble: String?) {
        _activeOverlaySpeechBubble.value = bubble
    }

    // Load static templates
    fun loadPresetTemplate(type: Int) {
        viewModelScope.launch {
            _isProcessing.value = true
            val bmp = when (type) {
                0 -> createSampleSunsetBitmap()
                1 -> createSampleCatBitmap()
                else -> createSampleAvatarBitmap()
            }
            _originalBitmap.value = bmp
            _drawingPaths.value = emptyList()
            _undonePaths.value = emptyList()
            _currentFilter.value = ToonFilters.FilterType.NORMAL
            _filteredBitmap.value = bmp
            _isProcessing.value = false
        }
    }

    // Creative, stylized vector generator for initial load
    private fun createSampleSunsetBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = true }

        // Sunset Horizon gradient
        for (y in 0 until 800) {
            val ratio = y.toFloat() / 800f
            // Shift color from deep violet to magical bubblegum coral
            val r = (30 + (ratio * 210)).toInt() // 30 -> 240
            val g = (27 + (ratio * 80)).toInt()   // 27 -> 107
            val b = (75 + (ratio * 12).toInt())   // 75 -> 87
            paint.color = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            canvas.drawLine(0f, y.toFloat(), 800f, y.toFloat(), paint)
        }

        // Draw vintage retro neon lined sun
        paint.color = 0xFFFDE047.toInt() // Radiant Yellow
        canvas.drawCircle(400f, 400f, 180f, paint)

        // Sunrise stripes overlay
        paint.color = 0xFFEC4899.toInt() // Pink stripes
        paint.strokeWidth = 14f
        for (i in 0..6) {
            val y = 430f + (i * 45f)
            canvas.drawLine(200f, y, 600f, y, paint)
        }

        // Silhouette retro cyber peak mountains
        paint.color = 0xFF100F2C.toInt() // Rich deep purple shadow
        val path1 = android.graphics.Path().apply {
            moveTo(0f, 800f)
            lineTo(300f, 400f)
            lineTo(550f, 800f)
            close()
        }
        canvas.drawPath(path1, paint)

        val path2 = android.graphics.Path().apply {
            moveTo(350f, 800f)
            lineTo(600f, 460f)
            lineTo(800f, 800f)
            close()
        }
        canvas.drawPath(path2, paint)

        // Drawn foreground details (birds/sparkles)
        paint.color = 0xFFFFFFFF.toInt()
        paint.strokeWidth = 6f
        paint.strokeCap = Paint.Cap.ROUND
        // Stylized geometric cloud
        canvas.drawLine(100f, 250f, 300f, 250f, paint)
        canvas.drawLine(520f, 320f, 700f, 320f, paint)

        return bmp
    }

    private fun createSampleCatBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = true }

        // Bold Retro Yellow Comics Background
        canvas.drawColor(0xFFFBBF24.toInt())

        // Stylized polka-dot manga screen background elements
        paint.color = 0xFFD97706.toInt() // Darker Amber
        for (x in 20..800 step 40) {
            for (y in 20..800 step 40) {
                canvas.drawCircle(x.toFloat(), y.toFloat(), 4f, paint)
            }
        }

        // Outer Dark Ink Outline for Cat Face
        paint.color = 0xFF1E1B4B.toInt()
        paint.style = Paint.Style.FILL

        // Cat profile
        canvas.drawCircle(400f, 460f, 200f, paint) // main head

        // Ears
        val earLeft = android.graphics.Path().apply {
            moveTo(230f, 370f)
            lineTo(200f, 150f)
            lineTo(330f, 310f)
            close()
        }
        canvas.drawPath(earLeft, paint)

        val earRight = android.graphics.Path().apply {
            moveTo(570f, 370f)
            lineTo(600f, 150f)
            lineTo(470f, 310f)
            close()
        }
        canvas.drawPath(earRight, paint)

        // Draw inner white cat details for cartoon illustration contrast
        paint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(400f, 460f, 184f, paint)

        // Inner Ears
        paint.color = 0xFFFDA4AF.toInt() // Sweet Rose Pink
        val innerEarLeft = android.graphics.Path().apply {
            moveTo(240f, 350f)
            lineTo(215f, 180f)
            lineTo(315f, 310f)
            close()
        }
        canvas.drawPath(innerEarLeft, paint)

        val innerEarRight = android.graphics.Path().apply {
            moveTo(560f, 350f)
            lineTo(585f, 180f)
            lineTo(485f, 310f)
            close()
        }
        canvas.drawPath(innerEarRight, paint)

        // Cat Eyes
        paint.color = 0xFF06B6D4.toInt() // Electric Cyan eyes
        canvas.drawCircle(320f, 420f, 26f, paint)
        canvas.drawCircle(480f, 420f, 26f, paint)

        paint.color = 0xFF1E1B4B.toInt() // Pupiles
        canvas.drawCircle(320f, 420f, 12f, paint)
        canvas.drawCircle(480f, 420f, 12f, paint)

        // Nose and Whiskers
        paint.color = 0xFFF43F5E.toInt() // Rose nose
        val nose = android.graphics.Path().apply {
            moveTo(380f, 480f)
            lineTo(420f, 480f)
            lineTo(400f, 500f)
            close()
        }
        canvas.drawPath(nose, paint)

        paint.color = 0xFF1E1B4B.toInt()
        paint.strokeWidth = 6f
        paint.strokeCap = Paint.Cap.ROUND
        // Whiskers Left
        canvas.drawLine(240f, 500f, 120f, 480f, paint)
        canvas.drawLine(240f, 520f, 100f, 520f, paint)
        // Whiskers Right
        canvas.drawLine(560f, 500f, 680f, 480f, paint)
        canvas.drawLine(560f, 520f, 700f, 520f, paint)

        return bmp
    }

    private fun createSampleAvatarBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = true }

        // Deep Purple cyber vibe
        canvas.drawColor(0xFF6366F1.toInt())

        // Starburst stripes
        paint.color = 0xFF818CF8.toInt()
        paint.strokeWidth = 24f
        for (i in 0..360 step 30) {
            val angle = Math.toRadians(i.toDouble())
            val x2 = 400f + (Math.cos(angle) * 800f).toFloat()
            val y2 = 400f + (Math.sin(angle) * 800f).toFloat()
            canvas.drawLine(400f, 400f, x2, y2, paint)
        }

        // Beautiful Cartoon Avatar Silhouette
        paint.color = 0xFF1E1B4B.toInt()
        // Shoulders
        canvas.drawOval(150f, 620f, 650f, 850f, paint)
        // Neck
        canvas.drawRect(360f, 500f, 440f, 650f, paint)
        // Head Oval
        canvas.drawCircle(400f, 380f, 160f, paint)

        // Hair styling (Retro comic pompadour / mohawk shape!)
        val hair = android.graphics.Path().apply {
            moveTo(240f, 380f)
            quadTo(200f, 200f, 400f, 140f)
            quadTo(600f, 200f, 560f, 380f)
            quadTo(400f, 280f, 240f, 380f)
        }
        canvas.drawPath(hair, paint)

        // Golden cyber glasses visor
        paint.color = 0xFFF59E0B.toInt() // Amber amber neon visor
        val glasses = android.graphics.Path().apply {
            moveTo(270f, 360f)
            lineTo(530f, 360f)
            lineTo(500f, 410f)
            lineTo(300f, 410f)
            close()
        }
        canvas.drawPath(glasses, paint)

        // Highlights on neon visor
        paint.color = 0xFFFFFFFF.toInt()
        paint.strokeWidth = 6f
        canvas.drawLine(310f, 370f, 420f, 370f, paint)

        return bmp
    }
}
