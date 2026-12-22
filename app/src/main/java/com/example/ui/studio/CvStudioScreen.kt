package com.example.ui.studio

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.CvPresets
import com.example.data.model.DockPosition
import com.example.data.model.ElementType
import com.example.data.model.FreehandTool
import com.example.data.model.PageMode
import com.example.export.CvPdfRenderer
import com.example.ui.studio.components.AddElementSheet
import com.example.ui.studio.components.BackgroundRemoverScreen
import com.example.ui.studio.components.BlankPageSizeModal
import com.example.ui.studio.components.CoverLetterModal
import com.example.ui.studio.components.CvCanvasView
import com.example.ui.studio.components.DesignSheet
import com.example.ui.studio.components.ElementEditorSheet
import com.example.ui.studio.components.ExportSheet
import com.example.ui.studio.components.HelpAboutModal
import com.example.ui.studio.components.ImageCropScreen
import com.example.ui.studio.components.JobTrackerModal
import com.example.ui.studio.components.MasterMenuDrawerContent
import com.example.ui.studio.components.MediaSheet
import com.example.ui.studio.components.SaveAsDialog
import com.example.ui.studio.components.SavedAndAtsSheet
import com.example.ui.studio.components.SignatureDialog
import com.example.ui.studio.components.SummaryTemplatesModal
import com.example.ui.studio.components.UiSettingsModal
import kotlinx.coroutines.launch

@Composable
fun CvStudioScreen(
    vm: CvStudioViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val savedCvs by vm.savedCvs.collectAsStateWithLifecycle()
    val trashedCvs by vm.trashedCvs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var pendingCoverLetterExport by remember { mutableStateOf(state.coverLetter) }

    val safeTitle = remember(state.document.title) {
        state.document.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CV_Studio" }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    // Zero-permission Photo Picker launchers (Play Policy compliant)
    val mainPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onMainPhotoPicked(uri)
    }
    val extraImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onCustomImagePicked(uri)
    }
    val photoThemePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.applyPhotoTheme(uri)
    }

    // SAF Export & Import Launchers
    val saveSinglePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) vm.exportPdfToUri(uri, forceSinglePage = true)
    }
    val saveMultiPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) vm.exportPdfToUri(uri, forceSinglePage = false)
    }
    val exportWordLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/msword")) { uri ->
        if (uri != null) vm.exportWordToUri(uri)
    }
    val exportPngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) vm.exportPngToUri(uri)
    }
    val exportJpgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        if (uri != null) vm.exportJpgToUri(uri)
    }
    val exportTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) vm.exportTxtToUri(uri)
    }
    val exportCoverLetterLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) vm.exportCoverLetterToUri(uri, pendingCoverLetterExport)
    }
    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportJsonToUri(uri)
    }
    val importTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importTxtFromUri(uri)
    }
    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importJsonFromUri(uri)
    }

    // Fullscreen Image Tools (Crop & Offline Background Remover)
    when (state.imageTool) {
        FullscreenImageTool.BG_REMOVER -> {
            state.editingBitmap?.let { bmp ->
                BackgroundRemoverScreen(
                    sourceBitmap = bmp,
                    onApply = { result -> vm.commitEditedBitmap(result, "Background removed & saved!") },
                    onDismiss = { vm.closeImageTool() }
                )
                return
            }
        }
        FullscreenImageTool.CROP -> {
            state.editingBitmap?.let { bmp ->
                ImageCropScreen(
                    sourceBitmap = bmp,
                    onApply = { result -> vm.commitEditedBitmap(result, "Cropped & saved!") },
                    onDismiss = { vm.closeImageTool() }
                )
                return
            }
        }
        FullscreenImageTool.NONE -> Unit
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !state.isFreehandMode,
        drawerContent = {
            MasterMenuDrawerContent(
                deviceMode = state.deviceMode,
                dockPosition = state.dockPosition,
                uiThemeMode = state.uiThemeMode,
                hasBlankBackup = state.hasBlankBackup,
                onClose = { scope.launch { drawerState.close() } },
                onSetDeviceMode = { vm.setDeviceMode(it) },
                onLoadEnglish = { vm.loadPreset(CvPresets.amitEnglishCv()) },
                onLoadBangla = { vm.loadPreset(CvPresets.amitBanglaCv()) },
                onLoadGhost = { vm.loadPreset(CvPresets.ghostGuideCv()) },
                onLockDefault = { vm.lockAsDefault() },
                onOpenBlankPageModal = { vm.openModal(ActiveModal.BLANK_PAGE_SIZE) },
                onRestoreFromBlank = { vm.restoreFromBlank() },
                onSaveDraft = { vm.saveDraft() },
                onOpenDraft = { vm.openDraft() },
                onPrintPdf = { vm.openSheet(ActiveSheet.EXPORT) },
                onExportWord = { exportWordLauncher.launch("${safeTitle}.doc") },
                onExportPng = { exportPngLauncher.launch("${safeTitle}_Page${state.currentPageIndex + 1}.png") },
                onExportJpg = { exportJpgLauncher.launch("${safeTitle}_Page${state.currentPageIndex + 1}.jpg") },
                onExportTxt = { exportTxtLauncher.launch("${safeTitle}.txt") },
                onImportTxt = { importTxtLauncher.launch(arrayOf("text/plain", "text/*")) },
                onExportJson = { exportJsonLauncher.launch("${safeTitle}_backup.json") },
                onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onSetDockPosition = { vm.setDockPosition(it) },
                onToggleHideBar = { vm.toggleRibbonHidden() },
                onSetUiTheme = { vm.setUiTheme(it) },
                onOpenMyCvs = { vm.openSheet(ActiveSheet.SAVED) },
                onOpenSummaryTemplates = { vm.openModal(ActiveModal.SUMMARY_TEMPLATES) },
                onOpenCoverLetter = { vm.openModal(ActiveModal.COVER_LETTER) },
                onOpenJobTracker = { vm.openModal(ActiveModal.JOB_TRACKER) },
                onOpenSettings = { vm.openModal(ActiveModal.UI_SETTINGS) },
                onOpenHelp = { vm.openModal(ActiveModal.HELP_ABOUT) }
            )
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                        // Always-visible top bar: ☰ Menu, Title, Undo, Redo, Save, Save As, Draw, PDF
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectTapGestures(onDoubleTap = { vm.toggleRibbonHidden() })
                                }
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("master_menu_button")
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Master Menu", tint = MaterialTheme.colorScheme.primary)
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { vm.openSheet(ActiveSheet.SAVED) }
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "CV Studio",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                                Text(
                                    state.document.title,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { vm.undo() },
                                    enabled = state.canUndo,
                                    modifier = Modifier.testTag("undo_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                                }
                                IconButton(
                                    onClick = { vm.redo() },
                                    enabled = state.canRedo,
                                    modifier = Modifier.testTag("redo_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                                }
                                IconButton(
                                    onClick = { vm.saveNow() },
                                    modifier = Modifier.testTag("save_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = "Save CV", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { vm.openModal(ActiveModal.SAVE_AS) },
                                    modifier = Modifier.testTag("save_as_button")
                                ) {
                                    Icon(Icons.Default.SaveAs, contentDescription = "Save As")
                                }
                                IconButton(
                                    onClick = { vm.toggleFreehandMode() },
                                    modifier = Modifier.testTag("draw_toggle_button")
                                ) {
                                    Icon(
                                        Icons.Default.Brush,
                                        contentDescription = "Freehand Draw",
                                        tint = if (state.isFreehandMode) Color(0xFF0891B2) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { vm.openSheet(ActiveSheet.EXPORT) },
                                    modifier = Modifier.testTag("export_pdf_top_button")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        // Collapsible Freehand Drawing Toolbar
                        AnimatedVisibility(visible = state.isFreehandMode) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FreehandTool.entries.forEach { tool ->
                                        FilterChip(
                                            selected = state.freehandTool == tool,
                                            onClick = { vm.setFreehandTool(tool) },
                                            label = { Text(tool.label, fontSize = 11.sp) }
                                        )
                                    }
                                    listOf(0xFF1D4ED8, 0xFF0F172A, 0xFFDC2626, 0xFF059669, 0xFFD97706, 0xFF7C3AED).forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (state.freehandColorHex == hex) 2.5.dp else 1.dp,
                                                    color = if (state.freehandColorHex == hex) Color.White else Color.Gray,
                                                    shape = CircleShape
                                                )
                                                .clickable { vm.setFreehandColor(hex) }
                                        )
                                    }
                                    IconButton(onClick = { vm.undoFreehandStroke() }) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Stroke", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { vm.clearFreehandStrokes() }) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Drawings", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text("Size ${state.freehandSizePt.toInt()}pt", fontSize = 11.sp, modifier = Modifier.width(62.dp))
                                    Slider(
                                        value = state.freehandSizePt,
                                        onValueChange = { vm.setFreehandSize(it) },
                                        valueRange = 1f..14f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Compact mode bar (hidden when user toggles Hide Tool Bar)
                        AnimatedVisibility(visible = !state.ribbonHidden) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = !state.isMoveMode && !state.isFreehandMode,
                                        onClick = { vm.toggleMoveMode(false); vm.toggleFreehandMode(false) },
                                        label = { Text("Edit", fontSize = 11.5.sp) },
                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("mode_edit_chip")
                                    )
                                    FilterChip(
                                        selected = state.isMoveMode,
                                        onClick = { vm.toggleMoveMode(true) },
                                        label = { Text("Move", fontSize = 11.5.sp) },
                                        leadingIcon = { Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF0891B2),
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("mode_move_chip")
                                    )

                                    Spacer(Modifier.weight(1f))

                                    Surface(
                                        onClick = {
                                            val next = if (state.document.pageMode == PageMode.SINGLE_PAGE) PageMode.MULTI_PAGE else PageMode.SINGLE_PAGE
                                            vm.setPageMode(next)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.testTag("page_mode_toggle")
                                    ) {
                                        Text(
                                            text = state.document.pageMode.label,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }

                                    IconButton(onClick = { vm.toggleSnap() }) {
                                        Icon(
                                            Icons.Default.GridOn,
                                            contentDescription = "Toggle Smart Snap Guides",
                                            tint = if (state.snapEnabled) Color(0xFF0891B2) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (state.document.pageMode == PageMode.MULTI_PAGE) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (i in 0 until state.document.activePageCount) {
                                            val active = state.currentPageIndex == i
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                                    .clickable { vm.setCurrentPage(i) }
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    "Page ${i + 1}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { vm.addBlankPage() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add Page", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Dock positioned at TOP
                        if (!state.ribbonHidden && state.dockPosition == DockPosition.TOP) {
                            HorizontalDivider()
                            StudioNavBar(state.activeSheet, onOpenSheet = { vm.openSheet(it) }, useNavInsets = false)
                        }
                    }
                }
            },
            bottomBar = {
                if (!state.ribbonHidden && state.dockPosition == DockPosition.BOTTOM) {
                    StudioNavBar(state.activeSheet, onOpenSheet = { vm.openSheet(it) }, useNavInsets = true)
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!state.ribbonHidden && state.dockPosition == DockPosition.LEFT) {
                    StudioNavRail(state.activeSheet, onOpenSheet = { vm.openSheet(it) })
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CvCanvasView(
                        doc = state.document,
                        pageIndex = state.currentPageIndex,
                        selectedElementId = state.selectedElementId,
                        isMoveMode = state.isMoveMode,
                        snapEnabled = state.snapEnabled,
                        mediaVersion = state.mediaVersion,
                        deviceMode = state.deviceMode,
                        isFreehandMode = state.isFreehandMode,
                        freehandTool = state.freehandTool,
                        freehandColorHex = state.freehandColorHex,
                        freehandSizePt = state.freehandSizePt,
                        onAddStroke = { vm.addFreehandStroke(it) },
                        onSelectElement = { vm.selectElement(it) },
                        onOpenEditor = { el ->
                            vm.selectElement(el.id)
                            if (el.type == ElementType.PHOTO) {
                                vm.openSheet(ActiveSheet.MEDIA)
                            } else {
                                vm.openSheet(ActiveSheet.ELEMENT_EDITOR)
                            }
                        },
                        onOpenCrop = { el -> vm.openSelectedImageEditor(el.id, FullscreenImageTool.CROP) },
                        onOpenBgRemover = { el -> vm.openSelectedImageEditor(el.id, FullscreenImageTool.BG_REMOVER) },
                        onLiveGeometryChange = { id, x, y, w, h -> vm.updateElementGeometryLive(id, x, y, w, h) },
                        onDragFinished = { beforeDoc -> vm.recordGeometrySnapshot(beforeDoc) },
                        onBringFront = { vm.bringToFront(it) },
                        onSendBack = { vm.sendToBack(it) },
                        onDuplicate = { vm.duplicateElement(it) },
                        onToggleLock = { vm.toggleElementLock(it) },
                        onDelete = { vm.deleteElement(it) },
                        onRequestMoveMode = { vm.toggleMoveMode(true) }
                    )

                    if (state.isMoveMode && state.selectedElementId == null && !state.isFreehandMode) {
                        Surface(
                            color = Color(0xCC0F172A),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        ) {
                            Text(
                                "Drag any box freely • Drag blue corners to resize",
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (state.isFreehandMode) {
                        Surface(
                            color = Color(0xCC0891B2),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        ) {
                            Text(
                                "Draw mode active (${state.freehandTool.label})",
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (state.isExporting) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(state.exportProgressLabel, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (!state.ribbonHidden && state.dockPosition == DockPosition.RIGHT) {
                    StudioNavRail(state.activeSheet, onOpenSheet = { vm.openSheet(it) })
                }
            }
        }
    }

    // Active Bottom Sheets
    when (state.activeSheet) {
        ActiveSheet.DESIGN -> DesignSheet(
            doc = state.document,
            onSetTemplate = { vm.setTemplate(it) },
            onSetTheme = { vm.setTheme(it) },
            onSetCustomSidebar = { vm.setCustomSidebarColor(it) },
            onSetCustomAccent = { vm.setCustomAccentColor(it) },
            onPickPhotoTheme = {
                vm.closeSheet()
                photoThemePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onSetFont = { vm.setFont(it) },
            onSetMarginMm = { vm.setMarginMm(it) },
            onSetFontScale = { vm.setFontScale(it) },
            onSetLineHeight = { vm.setLineHeight(it) },
            onSetPhotoShape = { vm.setPhotoShape(it) },
            onSetWatermark = { t, s -> vm.setWatermark(t, s) },
            onResetLayout = { vm.resetAutoLayout() },
            onDismiss = { vm.closeSheet() }
        )

        ActiveSheet.ADD -> AddElementSheet(
            onAddTextBox = { vm.addTextBox() },
            onAddSection = { vm.addCustomSection() },
            onAddChart = { vm.addChart() },
            onAddDivider = { vm.addDivider() },
            onAddImage = {
                vm.closeSheet()
                extraImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onAddShape = { vm.addShape(it) },
            onDismiss = { vm.closeSheet() }
        )

        ActiveSheet.MEDIA -> MediaSheet(
            hasPhoto = !state.document.photoPath.isNullOrBlank(),
            hasSignature = !state.document.signaturePath.isNullOrBlank(),
            onUploadPhoto = {
                vm.closeSheet()
                mainPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onCropPhoto = { vm.openMainPhotoEditor(FullscreenImageTool.CROP) },
            onRemoveBgPhoto = { vm.openMainPhotoEditor(FullscreenImageTool.BG_REMOVER) },
            onOpenSignature = { vm.openSheet(ActiveSheet.SIGNATURE) },
            onAddExtraImage = {
                vm.closeSheet()
                extraImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { vm.closeSheet() }
        )

        ActiveSheet.SAVED -> SavedAndAtsSheet(
            doc = state.document,
            savedList = savedCvs,
            trashedList = trashedCvs,
            onRename = { vm.renameDocument(it) },
            onSaveCopy = { vm.saveNamedCopy(it) },
            onLoadPreset = { vm.loadPreset(it) },
            onOpenSaved = { vm.openSavedCv(it) },
            onMoveToTrash = { vm.moveToTrash(it) },
            onRestoreSaved = { vm.restoreFromTrash(it) },
            onDeletePermanently = { vm.deletePermanently(it) },
            onDismiss = { vm.closeSheet() }
        )

        ActiveSheet.EXPORT -> ExportSheet(
            doc = state.document,
            onSaveSinglePagePdf = { saveSinglePdfLauncher.launch("${safeTitle}_1Page_A4.pdf") },
            onSaveMultiPagePdf = { saveMultiPdfLauncher.launch("${safeTitle}_Full.pdf") },
            onPrintCurrent = {
                vm.closeSheet()
                val printable = vm.prepareDocForExport(forceSinglePage = state.document.pageMode == PageMode.SINGLE_PAGE)
                CvPdfRenderer.printDocument(context, printable)
            },
            onExportWord = { exportWordLauncher.launch("${safeTitle}.doc") },
            onExportPngFile = { exportPngLauncher.launch("${safeTitle}_Page${state.currentPageIndex + 1}.png") },
            onExportJpgFile = { exportJpgLauncher.launch("${safeTitle}_Page${state.currentPageIndex + 1}.jpg") },
            onExportTxt = { exportTxtLauncher.launch("${safeTitle}.txt") },
            onExportJson = { exportJsonLauncher.launch("${safeTitle}_backup.json") },
            onSharePdf = { single ->
                scope.launch {
                    val file = vm.generateShareablePdf(forceSinglePage = single)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share CV PDF"))
                    vm.closeSheet()
                }
            },
            onSharePng = { single ->
                scope.launch {
                    val file = vm.generateShareablePng(0, forceSinglePage = single)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share CV Image"))
                    vm.closeSheet()
                }
            },
            onDismiss = { vm.closeSheet() }
        )

        ActiveSheet.ELEMENT_EDITOR -> {
            val target = state.document.elements.firstOrNull { it.id == state.selectedElementId }
            if (target != null) {
                ElementEditorSheet(
                    element = target,
                    onSave = { updated ->
                        vm.updateElement(updated)
                        vm.closeSheet()
                    },
                    onDelete = { vm.deleteElement(target.id) },
                    onDismiss = { vm.closeSheet() }
                )
            } else {
                vm.closeSheet()
            }
        }

        ActiveSheet.SIGNATURE -> SignatureDialog(
            onSaveDrawn = { bmp -> vm.saveSignatureBitmap(bmp) },
            onPickImage = { uri, removeBg -> vm.onSignatureImagePicked(uri, removeBg) },
            onRemove = { vm.removeSignature() },
            onDismiss = { vm.closeSheet() }
        )

        ActiveSheet.NONE -> Unit
    }

    // Active Pro Modals from ☰ Master Menu & Save As button
    when (state.activeModal) {
        ActiveModal.SAVE_AS -> SaveAsDialog(
            currentTitle = state.document.title,
            onConfirm = { newTitle -> vm.saveNamedCopy(newTitle) },
            onDismiss = { vm.closeModal() }
        )

        ActiveModal.BLANK_PAGE_SIZE -> BlankPageSizeModal(
            onCreateBlank = { w, h, label -> vm.createBlankPage(w, h, label) },
            onDismiss = { vm.closeModal() }
        )

        ActiveModal.COVER_LETTER -> CoverLetterModal(
            initialText = state.coverLetter,
            onSaveText = { vm.updateCoverLetter(it) },
            onDownloadTxt = { text ->
                pendingCoverLetterExport = text
                exportCoverLetterLauncher.launch("${safeTitle}_CoverLetter.txt")
            },
            onDismiss = { vm.closeModal() }
        )

        ActiveModal.SUMMARY_TEMPLATES -> SummaryTemplatesModal(
            onInsertObjective = { vm.insertTextIntoSection(isObjective = true, text = it) },
            onInsertSummary = { vm.insertTextIntoSection(isObjective = false, text = it) },
            onDismiss = { vm.closeModal() }
        )

        ActiveModal.JOB_TRACKER -> JobTrackerModal(
            jobs = state.jobs,
            onAddJob = { company, role, status -> vm.addJob(company, role, status) },
            onDeleteJob = { vm.deleteJob(it) },
            onDismiss = { vm.closeModal() }
        )

        ActiveModal.UI_SETTINGS -> UiSettingsModal(
            deviceMode = state.deviceMode,
            dockPosition = state.dockPosition,
            uiThemeMode = state.uiThemeMode,
            autoSave = state.autoSaveEnabled,
            snapEnabled = state.snapEnabled,
            onSetDeviceMode = { vm.setDeviceMode(it) },
            onSetDockPosition = { vm.setDockPosition(it) },
            onSetUiTheme = { vm.setUiTheme(it) },
            onSetAutoSave = { vm.setAutoSave(it) },
            onToggleSnap = { vm.toggleSnap() },
            onDismiss = { vm.closeModal() }
        )

        ActiveModal.HELP_ABOUT -> HelpAboutModal(onDismiss = { vm.closeModal() })

        ActiveModal.NONE -> Unit
    }
}

@Composable
private fun StudioNavBar(
    activeSheet: ActiveSheet,
    onOpenSheet: (ActiveSheet) -> Unit,
    useNavInsets: Boolean
) {
    NavigationBar(
        windowInsets = if (useNavInsets) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        NavigationBarItem(
            selected = activeSheet == ActiveSheet.DESIGN,
            onClick = { onOpenSheet(ActiveSheet.DESIGN) },
            icon = { Icon(Icons.Default.Palette, contentDescription = "Design") },
            label = { Text("Design", fontSize = 11.sp) },
            modifier = Modifier.testTag("nav_design")
        )
        NavigationBarItem(
            selected = activeSheet == ActiveSheet.ADD,
            onClick = { onOpenSheet(ActiveSheet.ADD) },
            icon = { Icon(Icons.Default.AddBox, contentDescription = "Add") },
            label = { Text("Add", fontSize = 11.sp) },
            modifier = Modifier.testTag("nav_add")
        )
        NavigationBarItem(
            selected = activeSheet == ActiveSheet.MEDIA,
            onClick = { onOpenSheet(ActiveSheet.MEDIA) },
            icon = { Icon(Icons.Default.PhotoCamera, contentDescription = "Photo") },
            label = { Text("Photo", fontSize = 11.sp) },
            modifier = Modifier.testTag("nav_photo")
        )
        NavigationBarItem(
            selected = activeSheet == ActiveSheet.SAVED,
            onClick = { onOpenSheet(ActiveSheet.SAVED) },
            icon = { Icon(Icons.Default.FolderOpen, contentDescription = "Saved") },
            label = { Text("Saved", fontSize = 11.sp) },
            modifier = Modifier.testTag("nav_saved")
        )
        NavigationBarItem(
            selected = activeSheet == ActiveSheet.EXPORT,
            onClick = { onOpenSheet(ActiveSheet.EXPORT) },
            icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = "Export") },
            label = { Text("Export", fontSize = 11.sp) },
            modifier = Modifier.testTag("nav_export")
        )
    }
}

@Composable
private fun StudioNavRail(
    activeSheet: ActiveSheet,
    onOpenSheet: (ActiveSheet) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        windowInsets = WindowInsets.navigationBars
    ) {
        NavigationRailItem(
            selected = activeSheet == ActiveSheet.DESIGN,
            onClick = { onOpenSheet(ActiveSheet.DESIGN) },
            icon = { Icon(Icons.Default.Palette, contentDescription = "Design") },
            label = { Text("Design", fontSize = 10.sp) }
        )
        NavigationRailItem(
            selected = activeSheet == ActiveSheet.ADD,
            onClick = { onOpenSheet(ActiveSheet.ADD) },
            icon = { Icon(Icons.Default.AddBox, contentDescription = "Add") },
            label = { Text("Add", fontSize = 10.sp) }
        )
        NavigationRailItem(
            selected = activeSheet == ActiveSheet.MEDIA,
            onClick = { onOpenSheet(ActiveSheet.MEDIA) },
            icon = { Icon(Icons.Default.PhotoCamera, contentDescription = "Photo") },
            label = { Text("Photo", fontSize = 10.sp) }
        )
        NavigationRailItem(
            selected = activeSheet == ActiveSheet.SAVED,
            onClick = { onOpenSheet(ActiveSheet.SAVED) },
            icon = { Icon(Icons.Default.FolderOpen, contentDescription = "Saved") },
            label = { Text("Saved", fontSize = 10.sp) }
        )
        NavigationRailItem(
            selected = activeSheet == ActiveSheet.EXPORT,
            onClick = { onOpenSheet(ActiveSheet.EXPORT) },
            icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = "Export") },
            label = { Text("Export", fontSize = 10.sp) }
        )
    }
}
