package com.example.ui.studio.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.BackgroundRemover
import com.example.ui.theme.StudioCyanBright
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

private enum class BgToolMode {
    AUTO, MAGIC_TAP, ERASE, RESTORE
}

private enum class BackdropPreset(val label: String, val argb: Int?, val swatch: Color) {
    TRANSPARENT("Transparent", null, Color(0xFF94A3B8)),
    WHITE("White", AndroidColor.WHITE, Color.White),
    SKY_BLUE("Sky Blue", AndroidColor.parseColor("#60A5FA"), Color(0xFF60A5FA)),
    ROYAL_BLUE("Studio Blue", AndroidColor.parseColor("#1D4ED8"), Color(0xFF1D4ED8)),
    SOFT_GRAY("Soft Gray", AndroidColor.parseColor("#E2E8F0"), Color(0xFFE2E8F0))
}

@Composable
fun BackgroundRemoverScreen(
    sourceBitmap: Bitmap,
    onApply: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val scope = rememberCoroutineScope()

    val original = remember(sourceBitmap) {
        sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
    }
    var workingBitmap by remember(sourceBitmap) {
        mutableStateOf(sourceBitmap.copy(Bitmap.Config.ARGB_8888, true))
    }
    var drawTick by remember { mutableIntStateOf(0) }
    val history = remember { mutableStateListOf<Bitmap>() }

    var toolMode by remember { mutableStateOf(BgToolMode.AUTO) }
    var tolerance by remember { mutableFloatStateOf(26f) }
    var brushSize by remember { mutableFloatStateOf(44f) }
    var softEdge by remember { mutableStateOf(true) }
    var selectedBackdrop by remember { mutableStateOf(BackdropPreset.TRANSPARENT) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Tap Auto Remove for instant offline cutout") }
    var lastBrushPoint by remember { mutableStateOf<Offset?>(null) }

    fun pushUndo() {
        history.add(workingBitmap.copy(Bitmap.Config.ARGB_8888, false))
        if (history.size > 12) history.removeAt(0)
    }

    fun runAutoRemove() {
        if (isProcessing) return
        scope.launch {
            isProcessing = true
            statusText = "Analyzing edges & removing background…"
            pushUndo()
            val result = BackgroundRemover.smartAutoRemove(
                source = original,
                tolerance = tolerance,
                softEdge = softEdge,
                removeInteriorHoles = true
            )
            workingBitmap = result.copy(Bitmap.Config.ARGB_8888, true)
            drawTick++
            isProcessing = false
            statusText = "Done! Refine edges with Tap / Erase / Restore or pick a backdrop."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1220))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("bg_close_button")) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Background Remover", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(statusText, color = Color(0xFF94A3B8), fontSize = 11.sp, maxLines = 1)
            }
            IconButton(
                onClick = {
                    if (history.isNotEmpty()) {
                        workingBitmap = history.removeAt(history.lastIndex).copy(Bitmap.Config.ARGB_8888, true)
                        drawTick++
                        statusText = "Undone"
                    }
                },
                enabled = history.isNotEmpty() && !isProcessing,
                modifier = Modifier.testTag("bg_undo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (history.isNotEmpty()) Color.White else Color(0xFF475569)
                )
            }
            IconButton(
                onClick = {
                    pushUndo()
                    workingBitmap = original.copy(Bitmap.Config.ARGB_8888, true)
                    drawTick++
                    statusText = "Reset to original"
                },
                enabled = !isProcessing,
                modifier = Modifier.testTag("bg_reset_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color.White)
            }
        }

        // Interactive Preview Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            var stageRect by remember { mutableStateOf(Rect.Zero) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(toolMode, tolerance, softEdge, brushSize) {
                        detectTapGestures { pos ->
                            if (isProcessing || stageRect.isEmpty) return@detectTapGestures
                            if (toolMode == BgToolMode.MAGIC_TAP && stageRect.contains(pos)) {
                                val nx = ((pos.x - stageRect.left) / stageRect.width).coerceIn(0f, 1f)
                                val ny = ((pos.y - stageRect.top) / stageRect.height).coerceIn(0f, 1f)
                                val px = (nx * workingBitmap.width).roundToInt()
                                val py = (ny * workingBitmap.height).roundToInt()
                                scope.launch {
                                    isProcessing = true
                                    statusText = "Removing tapped area…"
                                    pushUndo()
                                    val res = BackgroundRemover.magicWandRemove(workingBitmap, px, py, tolerance, softEdge)
                                    workingBitmap = res.copy(Bitmap.Config.ARGB_8888, true)
                                    drawTick++
                                    isProcessing = false
                                    statusText = "Area removed! Tap more spots or press Apply."
                                }
                            }
                        }
                    }
                    .pointerInput(toolMode, brushSize) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                if (toolMode != BgToolMode.ERASE && toolMode != BgToolMode.RESTORE) return@detectDragGestures
                                if (stageRect.isEmpty) return@detectDragGestures
                                pushUndo()
                                val bx = ((pos.x - stageRect.left) / stageRect.width) * workingBitmap.width
                                val by = ((pos.y - stageRect.top) / stageRect.height) * workingBitmap.height
                                val bRad = brushSize * (workingBitmap.width / stageRect.width.coerceAtLeast(1f)) * 0.5f
                                BackgroundRemover.applyBrushStroke(workingBitmap, original, bx, by, bRad, toolMode == BgToolMode.ERASE)
                                lastBrushPoint = pos
                                drawTick++
                            },
                            onDrag = { change, _ ->
                                if (toolMode != BgToolMode.ERASE && toolMode != BgToolMode.RESTORE) return@detectDragGestures
                                change.consume()
                                val pos = change.position
                                if (stageRect.isEmpty) return@detectDragGestures
                                val bx = ((pos.x - stageRect.left) / stageRect.width) * workingBitmap.width
                                val by = ((pos.y - stageRect.top) / stageRect.height) * workingBitmap.height
                                val bRad = brushSize * (workingBitmap.width / stageRect.width.coerceAtLeast(1f)) * 0.5f
                                BackgroundRemover.applyBrushStroke(workingBitmap, original, bx, by, bRad, toolMode == BgToolMode.ERASE)
                                lastBrushPoint = pos
                                drawTick++
                            },
                            onDragEnd = { lastBrushPoint = null },
                            onDragCancel = { lastBrushPoint = null }
                        )
                    }
            ) {
                // Checkerboard or selected solid backdrop
                val bgArgb = selectedBackdrop.argb
                if (bgArgb == null) {
                    val cell = 24f
                    val cols = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            drawRect(
                                color = if ((r + c) % 2 == 0) Color(0xFF334155) else Color(0xFF1E293B),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell, cell)
                            )
                        }
                    }
                } else {
                    drawRect(Color(bgArgb))
                }

                // Compute fitted bitmap rect
                val bw = workingBitmap.width.toFloat()
                val bh = workingBitmap.height.toFloat()
                val scale = min(size.width / bw, size.height / bh)
                val dw = bw * scale
                val dh = bh * scale
                val left = (size.width - dw) / 2f
                val top = (size.height - dh) / 2f
                stageRect = Rect(left, top, left + dw, top + dh)

                // Observe drawTick to force instant redraws after mutable brush strokes
                if (drawTick >= 0) {
                    drawImage(
                        image = workingBitmap.asImageBitmap(),
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), dh.roundToInt().coerceAtLeast(1))
                    )
                }

                lastBrushPoint?.let { pt ->
                    drawCircle(
                        color = if (toolMode == BgToolMode.ERASE) StudioCyanBright else Color(0xFF34D399),
                        radius = brushSize * 0.5f,
                        center = pt,
                        style = Stroke(width = 2.5f)
                    )
                }
            }

            if (isProcessing) {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = StudioCyanBright, strokeWidth = 2.5.dp)
                        Text("Processing…", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Control Dock
        Surface(
            color = Color(0xFF141C2B),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mode Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = toolMode == BgToolMode.AUTO,
                        onClick = { toolMode = BgToolMode.AUTO; statusText = "Adjust Sensitivity and tap Auto Remove" },
                        label = { Text("Auto Remove") },
                        leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF0891B2), selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                    FilterChip(
                        selected = toolMode == BgToolMode.MAGIC_TAP,
                        onClick = { toolMode = BgToolMode.MAGIC_TAP; statusText = "Tap any background spot to erase it" },
                        label = { Text("Tap Erase") },
                        leadingIcon = { Icon(Icons.Default.Colorize, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF0891B2), selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                    FilterChip(
                        selected = toolMode == BgToolMode.ERASE,
                        onClick = { toolMode = BgToolMode.ERASE; statusText = "Drag finger to manually erase background" },
                        label = { Text("Brush Erase") },
                        leadingIcon = { Icon(Icons.Default.Healing, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF0891B2), selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                    FilterChip(
                        selected = toolMode == BgToolMode.RESTORE,
                        onClick = { toolMode = BgToolMode.RESTORE; statusText = "Drag finger to restore original pixels" },
                        label = { Text("Restore") },
                        leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF059669), selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White)
                    )
                }

                // Contextual Sliders
                if (toolMode == BgToolMode.AUTO || toolMode == BgToolMode.MAGIC_TAP) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Sensitivity ${tolerance.toInt()}", color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.width(96.dp))
                        Slider(
                            value = tolerance,
                            onValueChange = { tolerance = it },
                            valueRange = 8f..62f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = StudioCyanBright, activeTrackColor = StudioCyanBright)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Soft", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        Switch(checked = softEdge, onCheckedChange = { softEdge = it })
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Brush ${brushSize.toInt()}px", color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.width(88.dp))
                        Slider(
                            value = brushSize,
                            onValueChange = { brushSize = it },
                            valueRange = 16f..140f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = StudioCyanBright, activeTrackColor = StudioCyanBright)
                        )
                    }
                }

                // Passport Backdrop Fill Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Backdrop:", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    BackdropPreset.entries.forEach { preset ->
                        val active = preset == selectedBackdrop
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color(0xFF1E3A8A) else Color(0xFF1E293B))
                                .border(1.5.dp, if (active) StudioCyanBright else Color.Transparent, RoundedCornerShape(999.dp))
                                .clickable { selectedBackdrop = preset }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(preset.swatch)
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            )
                            Text(preset.label, color = Color.White, fontSize = 11.5.sp)
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { runAutoRemove() },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("bg_auto_remove_button")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto Remove", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val finalBmp = BackgroundRemover.compositeWithBackdrop(workingBitmap, selectedBackdrop.argb)
                            onApply(finalBmp)
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("bg_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply & Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
