package com.example.ui.studio.components

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.ImageCropUtils
import com.example.ui.theme.StudioCyanBright
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CropAspect(val label: String, val ratio: Float?, val isCircle: Boolean = false) {
    FREE("Free", null),
    PASSPORT("3:4 Passport", 3f / 4f),
    SQUARE("1:1 Square", 1f),
    CIRCLE("Circle", 1f, true),
    PORTRAIT("4:5", 4f / 5f),
    STANDARD("4:3", 4f / 3f),
    WIDE("16:9", 16f / 9f)
}

private enum class CropHandle {
    NONE, MOVE, NW, N, NE, E, SE, S, SW, W
}

@Composable
fun ImageCropScreen(
    sourceBitmap: Bitmap,
    onApply: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var baseRotation by remember { mutableFloatStateOf(0f) }
    var fineAngle by remember { mutableFloatStateOf(0f) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var aspect by remember { mutableStateOf(CropAspect.FREE) }
    var addBorder by remember { mutableStateOf(false) }

    val workingBitmap = remember(sourceBitmap, baseRotation, fineAngle, flipH, flipV) {
        ImageCropUtils.transformBitmap(sourceBitmap, baseRotation + fineAngle, flipH, flipV)
    }

    // Normalized crop box [0f..1f] inside workingBitmap
    var cropLeft by remember { mutableFloatStateOf(0.08f) }
    var cropTop by remember { mutableFloatStateOf(0.08f) }
    var cropRight by remember { mutableFloatStateOf(0.92f) }
    var cropBottom by remember { mutableFloatStateOf(0.92f) }

    fun applyAspectPreset(target: CropAspect) {
        aspect = target
        val ratio = target.ratio ?: return
        val bmpRatio = workingBitmap.width.toFloat() / workingBitmap.height.coerceAtLeast(1)
        val normRatio = ratio / bmpRatio
        var w = 0.84f
        var h = w / normRatio
        if (h > 0.84f) {
            h = 0.84f
            w = h * normRatio
        }
        cropLeft = (1f - w) / 2f
        cropRight = cropLeft + w
        cropTop = (1f - h) / 2f
        cropBottom = cropTop + h
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1220))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("crop_close_button")) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Crop & Rotate", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Drag corners, edges, or inside the frame", color = Color(0xFF94A3B8), fontSize = 11.sp)
            }
            IconButton(
                onClick = {
                    baseRotation = 0f; fineAngle = 0f; flipH = false; flipV = false
                    cropLeft = 0.08f; cropTop = 0.08f; cropRight = 0.92f; cropBottom = 0.92f
                    aspect = CropAspect.FREE
                },
                modifier = Modifier.testTag("crop_reset_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color.White)
            }
        }

        // Interactive Crop Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF111827))
        ) {
            var stageRect by remember { mutableStateOf(Rect.Zero) }
            var activeHandle by remember { mutableStateOf(CropHandle.NONE) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(workingBitmap, aspect) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                if (stageRect.isEmpty) return@detectDragGestures
                                val l = stageRect.left + cropLeft * stageRect.width
                                val t = stageRect.top + cropTop * stageRect.height
                                val r = stageRect.left + cropRight * stageRect.width
                                val b = stageRect.top + cropBottom * stageRect.height
                                val cx = (l + r) / 2f
                                val cy = (t + b) / 2f
                                val hitRadius = 46f

                                activeHandle = when {
                                    hypot(pos.x - l, pos.y - t) < hitRadius -> CropHandle.NW
                                    hypot(pos.x - r, pos.y - t) < hitRadius -> CropHandle.NE
                                    hypot(pos.x - r, pos.y - b) < hitRadius -> CropHandle.SE
                                    hypot(pos.x - l, pos.y - b) < hitRadius -> CropHandle.SW
                                    hypot(pos.x - cx, pos.y - t) < hitRadius -> CropHandle.N
                                    hypot(pos.x - cx, pos.y - b) < hitRadius -> CropHandle.S
                                    hypot(pos.x - l, pos.y - cy) < hitRadius -> CropHandle.W
                                    hypot(pos.x - r, pos.y - cy) < hitRadius -> CropHandle.E
                                    pos.x in l..r && pos.y in t..b -> CropHandle.MOVE
                                    else -> CropHandle.NONE
                                }
                            },
                            onDrag = { change, drag ->
                                if (stageRect.isEmpty || activeHandle == CropHandle.NONE) return@detectDragGestures
                                change.consume()
                                val dx = drag.x / stageRect.width
                                val dy = drag.y / stageRect.height
                                val minSpan = 0.12f

                                if (activeHandle == CropHandle.MOVE) {
                                    val w = cropRight - cropLeft
                                    val h = cropBottom - cropTop
                                    val nl = (cropLeft + dx).coerceIn(0f, 1f - w)
                                    val nt = (cropTop + dy).coerceIn(0f, 1f - h)
                                    cropLeft = nl; cropRight = nl + w
                                    cropTop = nt; cropBottom = nt + h
                                } else {
                                    var nl = cropLeft
                                    var nt = cropTop
                                    var nr = cropRight
                                    var nb = cropBottom
                                    when (activeHandle) {
                                        CropHandle.NW -> { nl = (nl + dx).coerceIn(0f, nr - minSpan); nt = (nt + dy).coerceIn(0f, nb - minSpan) }
                                        CropHandle.NE -> { nr = (nr + dx).coerceIn(nl + minSpan, 1f); nt = (nt + dy).coerceIn(0f, nb - minSpan) }
                                        CropHandle.SE -> { nr = (nr + dx).coerceIn(nl + minSpan, 1f); nb = (nb + dy).coerceIn(nt + minSpan, 1f) }
                                        CropHandle.SW -> { nl = (nl + dx).coerceIn(0f, nr - minSpan); nb = (nb + dy).coerceIn(nt + minSpan, 1f) }
                                        CropHandle.N -> nt = (nt + dy).coerceIn(0f, nb - minSpan)
                                        CropHandle.S -> nb = (nb + dy).coerceIn(nt + minSpan, 1f)
                                        CropHandle.W -> nl = (nl + dx).coerceIn(0f, nr - minSpan)
                                        CropHandle.E -> nr = (nr + dx).coerceIn(nl + minSpan, 1f)
                                        else -> {}
                                    }
                                    val ratio = aspect.ratio
                                    if (ratio != null) {
                                        val bmpRatio = workingBitmap.width.toFloat() / workingBitmap.height.coerceAtLeast(1)
                                        val normRatio = ratio / bmpRatio
                                        val w = nr - nl
                                        val targetH = (w / normRatio).coerceIn(minSpan, 1f)
                                        if (activeHandle == CropHandle.NW || activeHandle == CropHandle.NE || activeHandle == CropHandle.N) {
                                            nt = (nb - targetH).coerceIn(0f, nb - minSpan)
                                        } else {
                                            nb = (nt + targetH).coerceIn(nt + minSpan, 1f)
                                        }
                                        val actualW = ((nb - nt) * normRatio).coerceIn(minSpan, 1f)
                                        if (activeHandle == CropHandle.NW || activeHandle == CropHandle.SW || activeHandle == CropHandle.W) {
                                            nl = (nr - actualW).coerceIn(0f, nr - minSpan)
                                        } else {
                                            nr = (nl + actualW).coerceIn(nl + minSpan, 1f)
                                        }
                                    }
                                    cropLeft = nl; cropTop = nt; cropRight = nr; cropBottom = nb
                                }
                            },
                            onDragEnd = { activeHandle = CropHandle.NONE },
                            onDragCancel = { activeHandle = CropHandle.NONE }
                        )
                    }
            ) {
                val bw = workingBitmap.width.toFloat()
                val bh = workingBitmap.height.toFloat()
                val scale = min(size.width / bw, size.height / bh)
                val dw = bw * scale
                val dh = bh * scale
                val left = (size.width - dw) / 2f
                val top = (size.height - dh) / 2f
                stageRect = Rect(left, top, left + dw, top + dh)

                val img = workingBitmap.asImageBitmap()
                // Dimmed base image
                drawImage(
                    image = img,
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), dh.roundToInt().coerceAtLeast(1))
                )
                drawRect(color = Color.Black.copy(alpha = 0.58f), topLeft = Offset(left, top), size = Size(dw, dh))

                // Clear bright crop preview
                val cl = left + cropLeft * dw
                val ct = top + cropTop * dh
                val cr = left + cropRight * dw
                val cb = top + cropBottom * dh
                val cw = (cr - cl).coerceAtLeast(1f)
                val ch = (cb - ct).coerceAtLeast(1f)

                val previewClip = Path().apply {
                    if (aspect.isCircle) {
                        addOval(Rect(cl, ct, cr, cb))
                    } else {
                        addRect(Rect(cl, ct, cr, cb))
                    }
                }
                clipPath(previewClip) {
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), dh.roundToInt().coerceAtLeast(1))
                    )
                }

                // Rule of thirds grid
                val gridColor = Color.White.copy(alpha = 0.42f)
                drawLine(gridColor, Offset(cl + cw / 3f, ct), Offset(cl + cw / 3f, cb), strokeWidth = 1f)
                drawLine(gridColor, Offset(cl + cw * 2f / 3f, ct), Offset(cl + cw * 2f / 3f, cb), strokeWidth = 1f)
                drawLine(gridColor, Offset(cl, ct + ch / 3f), Offset(cr, ct + ch / 3f), strokeWidth = 1f)
                drawLine(gridColor, Offset(cl, ct + ch * 2f / 3f), Offset(cr, ct + ch * 2f / 3f), strokeWidth = 1f)

                // Crop border
                if (aspect.isCircle) {
                    drawOval(
                        color = StudioCyanBright,
                        topLeft = Offset(cl, ct),
                        size = Size(cw, ch),
                        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f)))
                    )
                } else {
                    drawRect(
                        color = StudioCyanBright,
                        topLeft = Offset(cl, ct),
                        size = Size(cw, ch),
                        style = Stroke(width = 3f)
                    )
                }

                // Bold white corner handles
                val hLen = 22f
                val hW = 6f
                listOf(
                    Offset(cl, ct) to Pair(Offset(hLen, 0f), Offset(0f, hLen)),
                    Offset(cr, ct) to Pair(Offset(-hLen, 0f), Offset(0f, hLen)),
                    Offset(cr, cb) to Pair(Offset(-hLen, 0f), Offset(0f, -hLen)),
                    Offset(cl, cb) to Pair(Offset(hLen, 0f), Offset(0f, -hLen))
                ).forEach { (pt, dirs) ->
                    drawLine(Color.White, pt, pt + dirs.first, strokeWidth = hW)
                    drawLine(Color.White, pt, pt + dirs.second, strokeWidth = hW)
                }
            }
        }

        // Control Panel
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
                // Aspect Ratios
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CropAspect.entries.forEach { preset ->
                        FilterChip(
                            selected = aspect == preset,
                            onClick = { applyAspectPreset(preset) },
                            label = { Text(preset.label, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0891B2),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Rotate & Flip toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { baseRotation = (baseRotation - 90f) % 360f }) {
                        Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate Left", tint = Color.White)
                    }
                    IconButton(onClick = { baseRotation = (baseRotation + 90f) % 360f }) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate Right", tint = Color.White)
                    }
                    IconButton(onClick = { flipH = !flipH }) {
                        Icon(Icons.Default.Flip, contentDescription = "Flip Horizontal", tint = if (flipH) StudioCyanBright else Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Border", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        Spacer(Modifier.width(4.dp))
                        Switch(checked = addBorder, onCheckedChange = { addBorder = it })
                    }
                }

                // Fine straighten slider
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Angle ${fineAngle.roundToInt()}°", color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.width(72.dp))
                    Slider(
                        value = fineAngle,
                        onValueChange = { fineAngle = it },
                        valueRange = -45f..45f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = StudioCyanBright, activeTrackColor = StudioCyanBright)
                    )
                }

                // Action Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val result = ImageCropUtils.cropNormalized(
                                source = workingBitmap,
                                normRect = RectF(cropLeft, cropTop, cropRight, cropBottom),
                                isCircle = aspect.isCircle,
                                addWhiteBorder = addBorder
                            )
                            onApply(result)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("crop_apply_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply Crop", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
