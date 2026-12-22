package com.example.ui.studio.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CvDocument
import com.example.data.model.CvElement
import com.example.data.model.CvPresets
import com.example.data.model.DevicePreviewMode
import com.example.data.model.DrawStroke
import com.example.data.model.ElementType
import com.example.data.model.FreehandTool
import com.example.data.model.PageMode
import com.example.data.model.StrokePoint
import com.example.data.storage.ImageStorage
import com.example.export.CvPdfRenderer
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioNavy
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

private enum class DragKind {
    NONE, MOVE, RESIZE_NW, RESIZE_NE, RESIZE_SE, RESIZE_SW
}

@Composable
fun CvCanvasView(
    doc: CvDocument,
    pageIndex: Int,
    selectedElementId: String?,
    isMoveMode: Boolean,
    snapEnabled: Boolean,
    mediaVersion: Int,
    deviceMode: DevicePreviewMode,
    isFreehandMode: Boolean,
    freehandTool: FreehandTool,
    freehandColorHex: Long,
    freehandSizePt: Float,
    onAddStroke: (DrawStroke) -> Unit,
    onSelectElement: (String?) -> Unit,
    onOpenEditor: (CvElement) -> Unit,
    onOpenCrop: (CvElement) -> Unit,
    onOpenBgRemover: (CvElement) -> Unit,
    onLiveGeometryChange: (id: String, x: Float, y: Float, w: Float, h: Float) -> Unit,
    onDragFinished: (beforeDoc: CvDocument) -> Unit,
    onBringFront: (String) -> Unit,
    onSendBack: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRequestMoveMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val photoBmp = remember(doc.photoPath, mediaVersion) { ImageStorage.loadBitmapFromPath(doc.photoPath) }
    val sigBmp = remember(doc.signaturePath, mediaVersion) { ImageStorage.loadBitmapFromPath(doc.signaturePath) }
    val customImages = remember(doc.elements, mediaVersion) { CvPdfRenderer.loadElementImages(doc) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var guideX by remember { mutableStateOf<Float?>(null) }
    var guideY by remember { mutableStateOf<Float?>(null) }
    var isDraggingElement by remember { mutableStateOf(false) }

    val activeStrokePoints = remember { mutableStateListOf<StrokePoint>() }

    val pageElements = remember(doc.elements, doc.pageMode, pageIndex) {
        doc.elements
            .filter { it.isVisible && (doc.pageMode == PageMode.SINGLE_PAGE || it.pageIndex == pageIndex) }
            .sortedBy { it.zIndex }
    }

    val selectedElement = remember(pageElements, selectedElementId) {
        pageElements.firstOrNull { it.id == selectedElementId }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newZoom = (zoomScale * zoomChange).coerceIn(1f, 3.2f)
                            zoomScale = newZoom
                            panOffset = if (newZoom <= 1.01f) Offset.Zero else panOffset + panChange
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val pageRatio = doc.pageAspectRatio.coerceIn(0.45f, 1.8f)
        val horizPad = 14.dp
        val vertPad = 16.dp
        val availW = ((maxWidth - horizPad * 2) * deviceMode.widthFraction).coerceAtLeast(100.dp)
        val availH = (maxHeight - vertPad * 2).coerceAtLeast(140.dp)

        val (sheetW, sheetH) = if (availW / availH > pageRatio) {
            (availH * pageRatio) to availH
        } else {
            availW to (availW / pageRatio)
        }

        Box(
            modifier = Modifier
                .size(width = sheetW, height = sheetH)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
                .shadow(elevation = 14.dp, shape = RoundedCornerShape(3.dp))
                .background(Color.White)
        ) {
            var activeDragKind by remember { mutableStateOf(DragKind.NONE) }
            var dragTargetId by remember { mutableStateOf<String?>(null) }
            var docBeforeDrag by remember { mutableStateOf<CvDocument?>(null) }

            fun hitTestElement(px: Float, py: Float, pageW: Float, pageH: Float): CvElement? {
                val box = CvPdfRenderer.printableRect(doc, pageW, pageH)
                val nx = (px - box.left) / box.width().coerceAtLeast(1f)
                val ny = (py - box.top) / box.height().coerceAtLeast(1f)
                return pageElements.asReversed().firstOrNull { el ->
                    nx in (el.x - 0.012f)..(el.x + el.width + 0.012f) &&
                        ny in (el.y - 0.008f)..(el.y + el.height + 0.008f)
                }
            }

            fun hitTestCornerHandle(px: Float, py: Float, pageW: Float, pageH: Float, el: CvElement): DragKind {
                val box = CvPdfRenderer.printableRect(doc, pageW, pageH)
                val l = box.left + el.x * box.width()
                val t = box.top + el.y * box.height()
                val r = box.left + (el.x + el.width) * box.width()
                val b = box.top + (el.y + el.height) * box.height()
                val hitR = 30f / zoomScale.coerceAtLeast(1f)
                return when {
                    hypot(px - l, py - t) < hitR -> DragKind.RESIZE_NW
                    hypot(px - r, py - t) < hitR -> DragKind.RESIZE_NE
                    hypot(px - r, py - b) < hitR -> DragKind.RESIZE_SE
                    hypot(px - l, py - b) < hitR -> DragKind.RESIZE_SW
                    else -> DragKind.NONE
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(doc, pageElements, selectedElementId, isMoveMode, snapEnabled, isFreehandMode) {
                        if (isFreehandMode) return@pointerInput
                        detectTapGestures(
                            onTap = { pos ->
                                val hit = hitTestElement(pos.x, pos.y, size.width.toFloat(), size.height.toFloat())
                                if (hit == null) {
                                    onSelectElement(null)
                                } else if (isMoveMode) {
                                    onSelectElement(hit.id)
                                } else {
                                    onSelectElement(hit.id)
                                    onOpenEditor(hit)
                                }
                            },
                            onDoubleTap = { pos ->
                                val hit = hitTestElement(pos.x, pos.y, size.width.toFloat(), size.height.toFloat())
                                if (hit != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectElement(hit.id)
                                    if (!isMoveMode) onRequestMoveMode()
                                }
                            },
                            onLongPress = { pos ->
                                val hit = hitTestElement(pos.x, pos.y, size.width.toFloat(), size.height.toFloat())
                                if (hit != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectElement(hit.id)
                                    if (!isMoveMode) onRequestMoveMode()
                                }
                            }
                        )
                    }
                    .pointerInput(doc.id, pageIndex, selectedElementId, isMoveMode, snapEnabled, isFreehandMode, freehandTool, freehandColorHex, freehandSizePt) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val pw = size.width.toFloat().coerceAtLeast(1f)
                                val ph = size.height.toFloat().coerceAtLeast(1f)

                                if (isFreehandMode) {
                                    activeStrokePoints.clear()
                                    activeStrokePoints.add(
                                        StrokePoint((start.x / pw).coerceIn(0f, 1f), (start.y / ph).coerceIn(0f, 1f))
                                    )
                                    return@detectDragGestures
                                }

                                val currentSelected = pageElements.firstOrNull { it.id == selectedElementId }
                                if (currentSelected != null && !currentSelected.isLocked) {
                                    val corner = hitTestCornerHandle(start.x, start.y, pw, ph, currentSelected)
                                    if (corner != DragKind.NONE) {
                                        activeDragKind = corner
                                        dragTargetId = currentSelected.id
                                        docBeforeDrag = doc
                                        isDraggingElement = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        return@detectDragGestures
                                    }
                                }

                                val hit = hitTestElement(start.x, start.y, pw, ph)
                                if (hit != null && !hit.isLocked && (isMoveMode || hit.id == selectedElementId)) {
                                    onSelectElement(hit.id)
                                    activeDragKind = DragKind.MOVE
                                    dragTargetId = hit.id
                                    docBeforeDrag = doc
                                    isDraggingElement = true
                                } else {
                                    activeDragKind = DragKind.NONE
                                    dragTargetId = null
                                }
                            },
                            onDrag = { change, drag ->
                                val pw = size.width.toFloat().coerceAtLeast(1f)
                                val ph = size.height.toFloat().coerceAtLeast(1f)

                                if (isFreehandMode) {
                                    change.consume()
                                    val pos = change.position
                                    activeStrokePoints.add(
                                        StrokePoint((pos.x / pw).coerceIn(0f, 1f), (pos.y / ph).coerceIn(0f, 1f))
                                    )
                                    return@detectDragGestures
                                }

                                val id = dragTargetId ?: return@detectDragGestures
                                val el = doc.elements.firstOrNull { it.id == id } ?: return@detectDragGestures
                                change.consume()

                                val box = CvPdfRenderer.printableRect(doc, pw, ph)
                                val dx = drag.x / box.width().coerceAtLeast(1f)
                                val dy = drag.y / box.height().coerceAtLeast(1f)

                                var nx = el.x
                                var ny = el.y
                                var nw = el.width
                                var nh = el.height
                                var gx: Float? = null
                                var gy: Float? = null
                                val snapThreshold = 0.015f

                                when (activeDragKind) {
                                    DragKind.MOVE -> {
                                        nx = (nx + dx).coerceIn(0f, (1f - nw).coerceAtLeast(0f))
                                        ny = (ny + dy).coerceIn(0f, (1f - nh).coerceAtLeast(0f))
                                        if (snapEnabled) {
                                            val xTargets = listOf(0f, 0.5f - nw / 2f, 1f - nw, 0.338f)
                                            for (t in xTargets) {
                                                if (abs(nx - t) < snapThreshold) {
                                                    nx = t
                                                    gx = if (t == 0.5f - nw / 2f) 0.5f else t
                                                    break
                                                }
                                            }
                                            val yTargets = listOf(0f, 0.5f - nh / 2f, 1f - nh)
                                            for (t in yTargets) {
                                                if (abs(ny - t) < snapThreshold) {
                                                    ny = t
                                                    gy = if (t == 0.5f - nh / 2f) 0.5f else t
                                                    break
                                                }
                                            }
                                        }
                                    }
                                    DragKind.RESIZE_SE -> {
                                        nw = (nw + dx).coerceIn(0.06f, 1f - nx)
                                        nh = (nh + dy).coerceIn(0.02f, 1f - ny)
                                    }
                                    DragKind.RESIZE_SW -> {
                                        val right = nx + nw
                                        nx = (nx + dx).coerceIn(0f, right - 0.06f)
                                        nw = right - nx
                                        nh = (nh + dy).coerceIn(0.02f, 1f - ny)
                                    }
                                    DragKind.RESIZE_NE -> {
                                        val bottom = ny + nh
                                        nw = (nw + dx).coerceIn(0.06f, 1f - nx)
                                        ny = (ny + dy).coerceIn(0f, bottom - 0.02f)
                                        nh = bottom - ny
                                    }
                                    DragKind.RESIZE_NW -> {
                                        val right = nx + nw
                                        val bottom = ny + nh
                                        nx = (nx + dx).coerceIn(0f, right - 0.06f)
                                        ny = (ny + dy).coerceIn(0f, bottom - 0.02f)
                                        nw = right - nx
                                        nh = bottom - ny
                                    }
                                    DragKind.NONE -> return@detectDragGestures
                                }

                                guideX = gx
                                guideY = gy
                                onLiveGeometryChange(id, nx, ny, nw, nh)
                            },
                            onDragEnd = {
                                if (isFreehandMode) {
                                    if (activeStrokePoints.size >= 2) {
                                        onAddStroke(
                                            DrawStroke(
                                                id = CvPresets.uid("str"),
                                                pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else pageIndex,
                                                tool = freehandTool,
                                                colorHex = freehandColorHex,
                                                sizePt = freehandSizePt,
                                                points = activeStrokePoints.toList()
                                            )
                                        )
                                    }
                                    activeStrokePoints.clear()
                                    return@detectDragGestures
                                }
                                docBeforeDrag?.let { onDragFinished(it) }
                                activeDragKind = DragKind.NONE
                                dragTargetId = null
                                docBeforeDrag = null
                                guideX = null
                                guideY = null
                                isDraggingElement = false
                            },
                            onDragCancel = {
                                activeStrokePoints.clear()
                                activeDragKind = DragKind.NONE
                                dragTargetId = null
                                docBeforeDrag = null
                                guideX = null
                                guideY = null
                                isDraggingElement = false
                            }
                        )
                    }
            ) {
                val pw = size.width
                val ph = size.height

                drawIntoCanvas { composeCanvas ->
                    CvPdfRenderer.renderPage(
                        context = context,
                        canvas = composeCanvas.nativeCanvas,
                        doc = doc,
                        pageIndex = pageIndex,
                        pageW = pw,
                        pageH = ph,
                        photoBmp = photoBmp,
                        sigBmp = sigBmp,
                        elementImages = customImages,
                        showMarginGuide = isDraggingElement || isMoveMode
                    )
                }

                // Live preview for active freehand stroke
                if (activeStrokePoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(activeStrokePoints[0].x * pw, activeStrokePoints[0].y * ph)
                        for (i in 1 until activeStrokePoints.size) {
                            lineTo(activeStrokePoints[i].x * pw, activeStrokePoints[i].y * ph)
                        }
                    }
                    val unitScale = pw / CvPdfRenderer.pageWidthPt(doc).toFloat().coerceAtLeast(1f)
                    val previewColor = when (freehandTool) {
                        FreehandTool.PEN -> Color(freehandColorHex)
                        FreehandTool.MARKER -> Color(freehandColorHex).copy(alpha = 0.40f)
                        FreehandTool.ERASER -> Color.White.copy(alpha = 0.85f)
                    }
                    val previewWidth = when (freehandTool) {
                        FreehandTool.PEN -> freehandSizePt * unitScale
                        FreehandTool.MARKER -> freehandSizePt * 2.8f * unitScale
                        FreehandTool.ERASER -> freehandSizePt * 3.2f * unitScale
                    }
                    drawPath(
                        path = path,
                        color = previewColor,
                        style = Stroke(width = previewWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Smart magnetic snap guide lines
                val box = CvPdfRenderer.printableRect(doc, pw, ph)
                guideX?.let { gx ->
                    val px = box.left + gx * box.width()
                    drawLine(StudioCyan, Offset(px, box.top), Offset(px, box.bottom), strokeWidth = 2f)
                }
                guideY?.let { gy ->
                    val py = box.top + gy * box.height()
                    drawLine(StudioCyan, Offset(box.left, py), Offset(box.right, py), strokeWidth = 2f)
                }

                // Crisp selection outline + 4 corner resize handles
                if (!isFreehandMode) {
                    selectedElement?.let { el ->
                        val l = box.left + el.x * box.width()
                        val t = box.top + el.y * box.height()
                        val w = el.width * box.width()
                        val h = el.height * box.height()
                        val outlineColor = if (el.isLocked) Color(0xFFD97706) else Color(0xFF2563EB)

                        drawRect(
                            color = outlineColor,
                            topLeft = Offset(l, t),
                            size = Size(w, h),
                            style = Stroke(
                                width = (2.4f / zoomScale).coerceAtLeast(1.2f),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                        )
                        if (!el.isLocked) {
                            val r = min(10f, (10f / zoomScale).coerceAtLeast(5f))
                            listOf(
                                Offset(l, t),
                                Offset(l + w, t),
                                Offset(l + w, t + h),
                                Offset(l, t + h)
                            ).forEach { corner ->
                                drawCircle(color = Color.White, radius = r, center = corner)
                                drawCircle(color = outlineColor, radius = r, center = corner, style = Stroke(width = 2.6f))
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = zoomScale > 1.05f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            Surface(
                onClick = { zoomScale = 1f; panOffset = Offset.Zero },
                color = StudioNavy.copy(alpha = 0.88f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("${(zoomScale * 100).toInt()}% • Reset", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        AnimatedVisibility(
            visible = selectedElement != null && !isFreehandMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
        ) {
            selectedElement?.let { el ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 10.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.widthIn(max = 520.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (el.type != ElementType.PHOTO && el.type != ElementType.DIVIDER) {
                            IconButton(onClick = { onOpenEditor(el) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Content & Style", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (el.type == ElementType.PHOTO || el.type == ElementType.IMAGE) {
                            IconButton(onClick = { onOpenCrop(el) }) {
                                Icon(Icons.Default.Crop, contentDescription = "Crop Image", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onOpenBgRemover(el) }) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = "Remove Background", tint = Color(0xFF0891B2))
                            }
                        }
                        IconButton(onClick = { onBringFront(el.id) }) {
                            Icon(Icons.Default.FlipToFront, contentDescription = "Bring Front")
                        }
                        IconButton(onClick = { onSendBack(el.id) }) {
                            Icon(Icons.Default.FlipToBack, contentDescription = "Send Back")
                        }
                        IconButton(onClick = { onDuplicate(el.id) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate")
                        }
                        IconButton(onClick = { onToggleLock(el.id) }) {
                            Icon(
                                if (el.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (el.isLocked) "Unlock" else "Lock",
                                tint = if (el.isLocked) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onDelete(el.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626))
                        }
                    }
                }
            }
        }
    }
}
