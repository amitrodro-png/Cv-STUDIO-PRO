package com.example.ui.studio

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChartBar
import com.example.data.model.CvDocument
import com.example.data.model.CvElement
import com.example.data.model.CvFontId
import com.example.data.model.CvLayoutEngine
import com.example.data.model.CvPresets
import com.example.data.model.CvTemplateId
import com.example.data.model.CvThemeId
import com.example.data.model.DevicePreviewMode
import com.example.data.model.DockPosition
import com.example.data.model.DrawStroke
import com.example.data.model.ElementType
import com.example.data.model.FreehandTool
import com.example.data.model.JobApplication
import com.example.data.model.PageMode
import com.example.data.model.PhotoShape
import com.example.data.model.ShapeKind
import com.example.data.model.UiThemeMode
import com.example.data.storage.AppDatabase
import com.example.data.storage.CvRepository
import com.example.data.storage.CvSerializer
import com.example.data.storage.ImageStorage
import com.example.data.storage.LocalStudioPrefs
import com.example.data.storage.SavedCvSummary
import com.example.export.CvPdfRenderer
import com.example.media.BackgroundRemover
import com.example.media.ThemeColorExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ActiveSheet {
    NONE, DESIGN, ADD, MEDIA, SAVED, EXPORT, ELEMENT_EDITOR, SIGNATURE
}

enum class ActiveModal {
    NONE, SAVE_AS, BLANK_PAGE_SIZE, COVER_LETTER, SUMMARY_TEMPLATES, JOB_TRACKER, UI_SETTINGS, HELP_ABOUT
}

enum class FullscreenImageTool {
    NONE, CROP, BG_REMOVER
}

enum class ImageTarget {
    MAIN_PHOTO, CUSTOM_ELEMENT
}

data class StudioUiState(
    val document: CvDocument = CvPresets.amitEnglishCv(),
    val currentPageIndex: Int = 0,
    val selectedElementId: String? = null,
    val isMoveMode: Boolean = false,
    val snapEnabled: Boolean = true,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val activeModal: ActiveModal = ActiveModal.NONE,
    val imageTool: FullscreenImageTool = FullscreenImageTool.NONE,
    val editingBitmap: Bitmap? = null,
    val editingImageTarget: ImageTarget = ImageTarget.MAIN_PHOTO,
    val editingElementId: String? = null,
    val isExporting: Boolean = false,
    val exportProgressLabel: String = "Generating full-page A4 PDF…",
    val toastMessage: String? = null,
    val mediaVersion: Int = 0,
    // Turn 2 Master Menu / Pro Features
    val uiThemeMode: UiThemeMode = UiThemeMode.LIGHT,
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val deviceMode: DevicePreviewMode = DevicePreviewMode.PC,
    val autoSaveEnabled: Boolean = true,
    val ribbonHidden: Boolean = false,
    val hasBlankBackup: Boolean = false,
    val jobs: List<JobApplication> = emptyList(),
    val coverLetter: String = "",
    // Freehand Drawing Mode
    val isFreehandMode: Boolean = false,
    val freehandTool: FreehandTool = FreehandTool.PEN,
    val freehandColorHex: Long = 0xFF1D4ED8,
    val freehandSizePt: Float = 3.0f
)

class CvStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CvRepository(AppDatabase.getInstance(application).cvDao())
    private val prefs = LocalStudioPrefs(application)

    private val _uiState = MutableStateFlow(
        StudioUiState(
            uiThemeMode = prefs.loadUiTheme(),
            dockPosition = prefs.loadDockPosition(),
            deviceMode = prefs.loadDeviceMode(),
            autoSaveEnabled = prefs.loadAutoSave(),
            hasBlankBackup = prefs.hasBlankBackup(),
            jobs = prefs.loadJobs(),
            coverLetter = prefs.loadCoverLetter()
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val savedCvs: StateFlow<List<SavedCvSummary>> = repository.savedSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedCvs: StateFlow<List<SavedCvSummary>> = repository.trashedSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val undoStack = ArrayDeque<CvDocument>()
    private val redoStack = ArrayDeque<CvDocument>()
    private var autoSaveJob: Job? = null

    init {
        viewModelScope.launch {
            val existing = repository.loadActiveOrNull()
            if (existing != null && existing.elements.isNotEmpty()) {
                _uiState.update { it.copy(document = existing, currentPageIndex = 0) }
            } else {
                val locked = prefs.loadDefaultLocked()
                val initial = locked ?: CvPresets.amitEnglishCv()
                repository.save(initial, markActive = true)
                _uiState.update { it.copy(document = initial) }
            }
        }
    }

    private fun pushHistory(previous: CvDocument) {
        undoStack.addLast(previous)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun commitDocument(newDoc: CvDocument, recordUndo: Boolean = true) {
        val current = _uiState.value.document
        if (recordUndo && current != newDoc) {
            pushHistory(current)
        }
        val maxPage = (newDoc.activePageCount - 1).coerceAtLeast(0)
        _uiState.update {
            it.copy(
                document = newDoc,
                currentPageIndex = it.currentPageIndex.coerceIn(0, maxPage),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        if (_uiState.value.autoSaveEnabled) {
            scheduleAutoSave(newDoc)
        }
    }

    private fun scheduleAutoSave(doc: CvDocument) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(350)
            repository.save(doc, markActive = true)
        }
    }

    fun saveNow() {
        autoSaveJob?.cancel()
        val doc = _uiState.value.document.copy(updatedAt = System.currentTimeMillis())
        viewModelScope.launch {
            repository.save(doc, markActive = true)
            _uiState.update { it.copy(document = doc, toastMessage = "Saved \"${doc.title}\"") }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.document
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        _uiState.update {
            it.copy(
                document = prev,
                currentPageIndex = it.currentPageIndex.coerceIn(0, (prev.activePageCount - 1).coerceAtLeast(0)),
                selectedElementId = it.selectedElementId?.takeIf { id -> prev.elements.any { el -> el.id == id } },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        if (_uiState.value.autoSaveEnabled) scheduleAutoSave(prev)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.document
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _uiState.update {
            it.copy(
                document = next,
                currentPageIndex = it.currentPageIndex.coerceIn(0, (next.activePageCount - 1).coerceAtLeast(0)),
                selectedElementId = it.selectedElementId?.takeIf { id -> next.elements.any { el -> el.id == id } },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        if (_uiState.value.autoSaveEnabled) scheduleAutoSave(next)
    }

    fun selectElement(id: String?) {
        _uiState.update { it.copy(selectedElementId = id) }
    }

    fun toggleMoveMode(enabled: Boolean? = null) {
        _uiState.update { state ->
            val target = enabled ?: !state.isMoveMode
            state.copy(
                isMoveMode = target,
                isFreehandMode = if (target) false else state.isFreehandMode,
                toastMessage = if (target) "Move mode ON: Drag any box freely" else "Edit mode ON: Tap to edit, hold/double-tap to move"
            )
        }
    }

    fun toggleSnap() {
        _uiState.update {
            it.copy(
                snapEnabled = !it.snapEnabled,
                toastMessage = if (!it.snapEnabled) "Smart snap ON" else "Smart snap OFF"
            )
        }
    }

    fun setCurrentPage(index: Int) {
        val maxPage = (_uiState.value.document.activePageCount - 1).coerceAtLeast(0)
        _uiState.update { it.copy(currentPageIndex = index.coerceIn(0, maxPage), selectedElementId = null) }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    fun openModal(modal: ActiveModal) {
        _uiState.update { it.copy(activeModal = modal) }
    }

    fun closeModal() {
        _uiState.update { it.copy(activeModal = ActiveModal.NONE) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    // ===== UI Preferences, Dock, Theme, Preview Mode =====

    fun setUiTheme(mode: UiThemeMode) {
        prefs.saveUiTheme(mode)
        _uiState.update { it.copy(uiThemeMode = mode) }
    }

    fun setDockPosition(pos: DockPosition) {
        prefs.saveDockPosition(pos)
        _uiState.update { it.copy(dockPosition = pos, ribbonHidden = false) }
    }

    fun setDeviceMode(mode: DevicePreviewMode) {
        prefs.saveDeviceMode(mode)
        _uiState.update { it.copy(deviceMode = mode, toastMessage = "Preview: ${mode.label}") }
    }

    fun setAutoSave(enabled: Boolean) {
        prefs.saveAutoSave(enabled)
        _uiState.update { it.copy(autoSaveEnabled = enabled) }
    }

    fun toggleRibbonHidden() {
        _uiState.update {
            it.copy(
                ribbonHidden = !it.ribbonHidden,
                toastMessage = if (!it.ribbonHidden) "Toolbar hidden (double-tap top bar to show)" else "Toolbar shown"
            )
        }
    }

    // ===== Freehand Drawing Tools =====

    fun toggleFreehandMode(enabled: Boolean? = null) {
        _uiState.update { state ->
            val target = enabled ?: !state.isFreehandMode
            state.copy(
                isFreehandMode = target,
                isMoveMode = if (target) false else state.isMoveMode,
                selectedElementId = if (target) null else state.selectedElementId,
                toastMessage = if (target) "Draw mode ON: Draw directly on page" else "Draw mode OFF"
            )
        }
    }

    fun setFreehandTool(tool: FreehandTool) {
        _uiState.update { it.copy(freehandTool = tool) }
    }

    fun setFreehandColor(hex: Long) {
        _uiState.update { it.copy(freehandColorHex = hex) }
    }

    fun setFreehandSize(sizePt: Float) {
        _uiState.update { it.copy(freehandSizePt = sizePt.coerceIn(1f, 18f)) }
    }

    fun addFreehandStroke(stroke: DrawStroke) {
        if (stroke.points.size < 2) return
        val doc = _uiState.value.document
        commitDocument(doc.copy(freehandStrokes = doc.freehandStrokes + stroke))
    }

    fun undoFreehandStroke() {
        val doc = _uiState.value.document
        val targetPage = _uiState.value.currentPageIndex
        val idx = doc.freehandStrokes.indexOfLast { it.pageIndex == targetPage || doc.pageMode == PageMode.SINGLE_PAGE }
        if (idx >= 0) {
            val next = doc.freehandStrokes.toMutableList().apply { removeAt(idx) }
            commitDocument(doc.copy(freehandStrokes = next))
        }
    }

    fun clearFreehandStrokes() {
        val doc = _uiState.value.document
        if (doc.freehandStrokes.isEmpty()) return
        val targetPage = _uiState.value.currentPageIndex
        val next = if (doc.pageMode == PageMode.SINGLE_PAGE) {
            emptyList()
        } else {
            doc.freehandStrokes.filterNot { it.pageIndex == targetPage }
        }
        commitDocument(doc.copy(freehandStrokes = next))
        showToast("Drawings cleared")
    }

    // ===== Free-Form Element Manipulation =====

    fun updateElementGeometryLive(id: String, x: Float, y: Float, w: Float, h: Float, rotDeg: Float? = null) {
        _uiState.update { state ->
            val updated = state.document.elements.map { el ->
                if (el.id == id) {
                    el.copy(
                        x = x,
                        y = y,
                        width = w.coerceIn(0.06f, 1.0f),
                        height = h.coerceIn(0.018f, 1.0f),
                        rotationDeg = rotDeg ?: el.rotationDeg
                    )
                } else el
            }
            state.copy(document = state.document.copy(elements = updated))
        }
    }

    fun recordGeometrySnapshot(beforeDragDoc: CvDocument) {
        val current = _uiState.value.document
        if (beforeDragDoc != current) {
            pushHistory(beforeDragDoc)
            _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
            if (_uiState.value.autoSaveEnabled) scheduleAutoSave(current)
        }
    }

    fun updateElement(updated: CvElement) {
        val doc = _uiState.value.document
        val newElements = doc.elements.map { if (it.id == updated.id) updated else it }
        commitDocument(doc.copy(elements = newElements))
    }

    fun bringToFront(id: String) {
        val doc = _uiState.value.document
        val maxZ = doc.elements.maxOfOrNull { it.zIndex } ?: 1
        val newElements = doc.elements.map { if (it.id == id) it.copy(zIndex = maxZ + 1) else it }
        commitDocument(doc.copy(elements = newElements))
    }

    fun sendToBack(id: String) {
        val doc = _uiState.value.document
        val minZ = doc.elements.minOfOrNull { it.zIndex } ?: 1
        val newElements = doc.elements.map { if (it.id == id) it.copy(zIndex = minZ - 1) else it }
        commitDocument(doc.copy(elements = newElements))
    }

    fun duplicateElement(id: String) {
        val doc = _uiState.value.document
        val orig = doc.elements.firstOrNull { it.id == id } ?: return
        val copy = orig.copy(
            id = CvPresets.uid("dup"),
            x = (orig.x + 0.03f).coerceAtMost(0.95f - orig.width.coerceAtMost(0.9f)),
            y = (orig.y + 0.03f).coerceAtMost(0.95f - orig.height.coerceAtMost(0.9f)),
            zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 1) + 1
        )
        commitDocument(doc.copy(elements = doc.elements + copy))
        _uiState.update { it.copy(selectedElementId = copy.id, toastMessage = "Duplicated") }
    }

    fun deleteElement(id: String) {
        val doc = _uiState.value.document
        commitDocument(doc.copy(elements = doc.elements.filterNot { it.id == id }))
        _uiState.update {
            it.copy(
                selectedElementId = null,
                activeSheet = if (it.activeSheet == ActiveSheet.ELEMENT_EDITOR) ActiveSheet.NONE else it.activeSheet,
                toastMessage = "Removed"
            )
        }
    }

    fun toggleElementLock(id: String) {
        val doc = _uiState.value.document
        val target = doc.elements.firstOrNull { it.id == id } ?: return
        updateElement(target.copy(isLocked = !target.isLocked))
    }

    // ===== Adding New Elements =====

    fun addTextBox() {
        val doc = _uiState.value.document
        val el = CvElement(
            id = CvPresets.uid("txt"),
            pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
            type = ElementType.TEXT_BOX,
            title = "",
            body = "Double-tap to move or tap Edit to type your custom text.",
            x = 0.25f, y = 0.42f, width = 0.50f, height = 0.09f,
            zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 5) + 1,
            bgColorHex = 0xFFF0F9FF,
            borderColorHex = 0xFF06B6D4,
            borderWidthPt = 1.0f,
            cornerRadiusPt = 6f
        )
        commitDocument(doc.copy(elements = doc.elements + el))
        _uiState.update { it.copy(selectedElementId = el.id, activeSheet = ActiveSheet.ELEMENT_EDITOR) }
    }

    fun addCustomSection() {
        val doc = _uiState.value.document
        val el = CvElement(
            id = CvPresets.uid("sec"),
            pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
            type = ElementType.SUMMARY,
            title = "Achievements",
            body = "Add awards, honors, volunteering, or references here.",
            x = 0.34f, y = 0.44f, width = 0.62f, height = 0.11f,
            zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 5) + 1
        )
        commitDocument(doc.copy(elements = doc.elements + el))
        _uiState.update { it.copy(selectedElementId = el.id, activeSheet = ActiveSheet.ELEMENT_EDITOR) }
    }

    fun addShape(kind: ShapeKind) {
        val doc = _uiState.value.document
        val h = if (kind == ShapeKind.LINE) 0.025f else 0.10f
        val el = CvElement(
            id = CvPresets.uid("shp"),
            pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
            type = ElementType.SHAPE,
            shapeKind = kind,
            body = if (kind == ShapeKind.LINE || kind == ShapeKind.ARROW) "" else kind.label,
            x = 0.35f, y = 0.42f, width = 0.30f, height = h,
            zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 5) + 1,
            bgColorHex = 0x3306B6D4,
            borderColorHex = doc.effectiveAccent,
            borderWidthPt = 1.5f,
            cornerRadiusPt = 8f
        )
        commitDocument(doc.copy(elements = doc.elements + el))
        _uiState.update { it.copy(selectedElementId = el.id, activeSheet = ActiveSheet.NONE, isMoveMode = true, isFreehandMode = false, toastMessage = "Shape added — drag anywhere!") }
    }

    fun addChart() {
        val doc = _uiState.value.document
        val el = CvElement(
            id = CvPresets.uid("cht"),
            pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
            type = ElementType.CHART,
            title = "Core Skills",
            chartBars = listOf(
                ChartBar("Office", 95),
                ChartBar("Design", 82),
                ChartBar("Marketing", 78),
                ChartBar("Web", 65)
            ),
            x = 0.34f, y = 0.45f, width = 0.48f, height = 0.16f,
            zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 5) + 1
        )
        commitDocument(doc.copy(elements = doc.elements + el))
        _uiState.update { it.copy(selectedElementId = el.id, activeSheet = ActiveSheet.NONE, isMoveMode = true, isFreehandMode = false, toastMessage = "Chart added") }
    }

    fun addDivider() {
        val doc = _uiState.value.document
        val el = CvElement(
            id = CvPresets.uid("div"),
            pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
            type = ElementType.DIVIDER,
            x = 0.10f, y = 0.50f, width = 0.80f, height = 0.018f,
            borderWidthPt = 1.8f,
            accentColorHex = doc.effectiveAccent,
            zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 5) + 1
        )
        commitDocument(doc.copy(elements = doc.elements + el))
        _uiState.update { it.copy(selectedElementId = el.id, activeSheet = ActiveSheet.NONE, isMoveMode = true, isFreehandMode = false) }
    }

    // ===== Design, Templates, Themes, Page Mode & Sizes =====

    fun setTemplate(templateId: CvTemplateId) {
        val doc = _uiState.value.document
        val updated = CvLayoutEngine.applyTemplate(doc, templateId, doc.pageMode)
        commitDocument(updated)
        showToast("Format: ${templateId.displayName}")
    }

    fun resetAutoLayout() {
        val doc = _uiState.value.document
        val updated = CvLayoutEngine.applyTemplate(doc, doc.templateId, doc.pageMode)
        commitDocument(updated)
        _uiState.update { it.copy(selectedElementId = null, toastMessage = "Layout neatly reset") }
    }

    fun setPageMode(mode: PageMode) {
        val doc = _uiState.value.document
        if (doc.pageMode == mode) return
        val updated = CvLayoutEngine.applyTemplate(doc, doc.templateId, mode)
        commitDocument(updated)
        _uiState.update {
            it.copy(
                currentPageIndex = 0,
                selectedElementId = null,
                toastMessage = if (mode == PageMode.SINGLE_PAGE) "All sections fitted to 1 full page!" else "Expanded to ${updated.activePageCount} pages"
            )
        }
    }

    fun addBlankPage() {
        val doc = _uiState.value.document
        val newPageIdx = doc.activePageCount
        val newDoc = if (doc.pageMode == PageMode.SINGLE_PAGE) {
            CvLayoutEngine.applyTemplate(doc, doc.templateId, PageMode.MULTI_PAGE).copy(pageCount = 3)
        } else {
            doc.copy(pageCount = newPageIdx + 1)
        }
        commitDocument(newDoc)
        _uiState.update { it.copy(currentPageIndex = newDoc.activePageCount - 1, toastMessage = "Page ${newDoc.activePageCount} added") }
    }

    fun createBlankPage(widthMm: Float, heightMm: Float, label: String) {
        val current = _uiState.value.document
        prefs.saveBlankBackup(current)
        val blank = CvDocument(
            id = CvPresets.uid("blank"),
            title = "Blank $label",
            templateId = CvTemplateId.ATS_CLEAN,
            pageMode = PageMode.SINGLE_PAGE,
            pageCount = 1,
            pageWidthMm = widthMm.coerceIn(50f, 600f),
            pageHeightMm = heightMm.coerceIn(50f, 800f),
            marginMm = 6f,
            elements = emptyList(),
            updatedAt = System.currentTimeMillis()
        )
        commitDocument(blank)
        _uiState.update {
            it.copy(
                activeModal = ActiveModal.NONE,
                selectedElementId = null,
                currentPageIndex = 0,
                hasBlankBackup = true,
                toastMessage = "Blank $label ready (old CV backed up)"
            )
        }
    }

    fun restoreFromBlank() {
        val backup = prefs.loadBlankBackup()
        if (backup == null) {
            showToast("No backed-up CV found")
            return
        }
        commitDocument(backup.copy(id = CvPresets.uid("cv"), updatedAt = System.currentTimeMillis()))
        showToast("Previous CV restored!")
    }

    fun setTheme(themeId: CvThemeId) {
        val doc = _uiState.value.document
        commitDocument(doc.copy(themeId = themeId, customSidebarHex = null, customAccentHex = null))
    }

    fun setCustomSidebarColor(hex: Long) {
        commitDocument(_uiState.value.document.copy(customSidebarHex = hex))
    }

    fun setCustomAccentColor(hex: Long) {
        commitDocument(_uiState.value.document.copy(customAccentHex = hex))
    }

    fun applyPhotoTheme(uri: Uri) {
        viewModelScope.launch {
            val bmp = ImageStorage.decodeUriToBitmap(getApplication(), uri, maxDimension = 256)
            if (bmp == null) {
                showToast("Could not read image colors")
                return@launch
            }
            val extracted = ThemeColorExtractor.extractFromBitmap(bmp)
            commitDocument(
                _uiState.value.document.copy(
                    customSidebarHex = extracted.primaryHex,
                    customAccentHex = extracted.accentHex
                )
            )
            showToast("Theme colors matched to your photo!")
        }
    }

    fun setFont(fontId: CvFontId) {
        commitDocument(_uiState.value.document.copy(fontId = fontId))
    }

    fun setMarginMm(mm: Float) {
        commitDocument(_uiState.value.document.copy(marginMm = mm.coerceIn(0f, 14f)), recordUndo = false)
    }

    fun setFontScale(scale: Float) {
        commitDocument(_uiState.value.document.copy(fontScale = scale.coerceIn(0.75f, 1.25f)), recordUndo = false)
    }

    fun setLineHeight(factor: Float) {
        commitDocument(_uiState.value.document.copy(lineHeightFactor = factor.coerceIn(1.08f, 1.65f)), recordUndo = false)
    }

    fun setPhotoShape(shape: PhotoShape) {
        commitDocument(_uiState.value.document.copy(photoShape = shape))
    }

    fun setWatermark(text: String, show: Boolean) {
        commitDocument(_uiState.value.document.copy(watermarkText = text, showWatermark = show))
    }

    fun renameDocument(newTitle: String) {
        commitDocument(_uiState.value.document.copy(title = newTitle.trim().ifBlank { "Untitled CV" }))
    }

    // ===== Templates, Drafts, Default Lock, Vault & Trash Bin =====

    fun loadPreset(preset: CvDocument) {
        val existingPhoto = _uiState.value.document.photoPath
        val existingSig = _uiState.value.document.signaturePath
        val newDoc = preset.copy(
            id = CvPresets.uid("cv"),
            photoPath = existingPhoto,
            signaturePath = existingSig,
            updatedAt = System.currentTimeMillis()
        )
        commitDocument(newDoc)
        _uiState.update {
            it.copy(
                selectedElementId = null,
                currentPageIndex = 0,
                activeSheet = ActiveSheet.NONE,
                toastMessage = "Loaded ${preset.title}"
            )
        }
    }

    fun lockAsDefault() {
        prefs.saveDefaultLocked(_uiState.value.document)
        showToast("Current CV locked as Default!")
    }

    fun saveDraft() {
        prefs.saveDraft(_uiState.value.document)
        showToast("Draft saved")
    }

    fun openDraft() {
        val draft = prefs.loadDraft()
        if (draft == null) {
            showToast("No saved draft found")
            return
        }
        commitDocument(draft.copy(updatedAt = System.currentTimeMillis()))
        showToast("Draft restored")
    }

    fun saveNamedCopy(title: String) {
        viewModelScope.launch {
            val copy = _uiState.value.document.copy(
                id = CvPresets.uid("cv"),
                title = title.trim().ifBlank { _uiState.value.document.title },
                updatedAt = System.currentTimeMillis()
            )
            repository.save(copy, markActive = true)
            _uiState.update {
                it.copy(
                    document = copy,
                    activeModal = ActiveModal.NONE,
                    toastMessage = "Saved copy \"${copy.title}\""
                )
            }
        }
    }

    fun openSavedCv(id: String) {
        viewModelScope.launch {
            val doc = repository.loadById(id)
            if (doc != null) {
                undoStack.clear()
                redoStack.clear()
                _uiState.update {
                    it.copy(
                        document = doc,
                        currentPageIndex = 0,
                        selectedElementId = null,
                        activeSheet = ActiveSheet.NONE,
                        canUndo = false,
                        canRedo = false,
                        toastMessage = "Opened ${doc.title}"
                    )
                }
            }
        }
    }

    fun moveToTrash(id: String) {
        viewModelScope.launch {
            repository.moveToTrash(id)
            showToast("Moved to Trash Bin")
        }
    }

    fun restoreFromTrash(id: String) {
        viewModelScope.launch {
            repository.restoreFromTrash(id)
            showToast("Restored from Trash")
        }
    }

    fun deletePermanently(id: String) {
        viewModelScope.launch {
            repository.deletePermanently(id)
            showToast("Deleted permanently")
        }
    }

    // ===== Summary Templates, Cover Letter & Job Tracker =====

    fun insertTextIntoSection(isObjective: Boolean, text: String) {
        val doc = _uiState.value.document
        val targetType = if (isObjective) ElementType.OBJECTIVE else ElementType.SUMMARY
        val existing = doc.elements.firstOrNull { it.type == targetType }
        val updated = if (existing != null) {
            doc.copy(elements = doc.elements.map { if (it.id == existing.id) it.copy(body = text) else it })
        } else {
            val el = CvElement(
                id = CvPresets.uid("sec"),
                pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
                type = targetType,
                title = if (isObjective) "Career Objective" else "Professional Profile",
                body = text,
                x = 0.34f, y = 0.20f, width = 0.62f, height = 0.11f,
                zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 5) + 1
            )
            doc.copy(elements = doc.elements + el)
        }
        commitDocument(updated)
        _uiState.update {
            it.copy(
                activeModal = ActiveModal.NONE,
                toastMessage = if (isObjective) "Career Objective updated!" else "Profile Summary updated!"
            )
        }
    }

    fun updateCoverLetter(text: String) {
        prefs.saveCoverLetter(text)
        _uiState.update { it.copy(coverLetter = text) }
    }

    fun addJob(company: String, role: String, status: String) {
        val job = JobApplication(CvPresets.uid("job"), company, role, status)
        val updated = listOf(job) + _uiState.value.jobs
        prefs.saveJobs(updated)
        _uiState.update { it.copy(jobs = updated, toastMessage = "Added $company") }
    }

    fun deleteJob(id: String) {
        val updated = _uiState.value.jobs.filterNot { it.id == id }
        prefs.saveJobs(updated)
        _uiState.update { it.copy(jobs = updated) }
    }

    // ===== Photo, Custom Image, Crop & Background Removal =====

    fun onMainPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            val bmp = ImageStorage.decodeUriToBitmap(getApplication(), uri, maxDimension = 1280)
            if (bmp == null) {
                showToast("Could not open photo")
                return@launch
            }
            val path = ImageStorage.saveBitmapAsPng(getApplication(), bmp, "photo")
            val doc = _uiState.value.document
            val updated = doc.copy(photoPath = path, photoShape = if (doc.photoShape == PhotoShape.HIDDEN) PhotoShape.CIRCLE else doc.photoShape)
            commitDocument(updated)
            _uiState.update {
                it.copy(
                    mediaVersion = it.mediaVersion + 1,
                    toastMessage = "Photo added! Tap Crop or Remove BG anytime."
                )
            }
        }
    }

    fun onCustomImagePicked(uri: Uri) {
        viewModelScope.launch {
            val bmp = ImageStorage.decodeUriToBitmap(getApplication(), uri, maxDimension = 1200)
            if (bmp == null) {
                showToast("Could not open image")
                return@launch
            }
            val path = ImageStorage.saveBitmapAsPng(getApplication(), bmp, "extra")
            val doc = _uiState.value.document
            val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
            val w = 0.28f
            val h = (w * doc.pageAspectRatio / ratio).coerceIn(0.06f, 0.38f)
            val el = CvElement(
                id = CvPresets.uid("img"),
                pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
                type = ElementType.IMAGE,
                imagePath = path,
                imageFitCover = false,
                x = 0.36f, y = 0.40f, width = w, height = h,
                zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 6) + 1
            )
            commitDocument(doc.copy(elements = doc.elements + el))
            _uiState.update {
                it.copy(
                    selectedElementId = el.id,
                    isMoveMode = true,
                    isFreehandMode = false,
                    activeSheet = ActiveSheet.NONE,
                    mediaVersion = it.mediaVersion + 1,
                    toastMessage = "Image/QR added — drag anywhere!"
                )
            }
        }
    }

    fun openMainPhotoEditor(tool: FullscreenImageTool) {
        viewModelScope.launch {
            val path = _uiState.value.document.photoPath
            val bmp = withContext(Dispatchers.IO) { ImageStorage.loadBitmapFromPath(path) }
            if (bmp == null) {
                showToast("Upload a photo first")
                return@launch
            }
            _uiState.update {
                it.copy(
                    activeSheet = ActiveSheet.NONE,
                    imageTool = tool,
                    editingBitmap = bmp,
                    editingImageTarget = ImageTarget.MAIN_PHOTO,
                    editingElementId = null
                )
            }
        }
    }

    fun openSelectedImageEditor(elementId: String, tool: FullscreenImageTool) {
        viewModelScope.launch {
            val el = _uiState.value.document.elements.firstOrNull { it.id == elementId } ?: return@launch
            if (el.type == ElementType.PHOTO) {
                openMainPhotoEditor(tool)
                return@launch
            }
            val bmp = withContext(Dispatchers.IO) { ImageStorage.loadBitmapFromPath(el.imagePath) }
            if (bmp == null) {
                showToast("No image loaded")
                return@launch
            }
            _uiState.update {
                it.copy(
                    activeSheet = ActiveSheet.NONE,
                    imageTool = tool,
                    editingBitmap = bmp,
                    editingImageTarget = ImageTarget.CUSTOM_ELEMENT,
                    editingElementId = elementId
                )
            }
        }
    }

    fun closeImageTool() {
        _uiState.update { it.copy(imageTool = FullscreenImageTool.NONE, editingBitmap = null, editingElementId = null) }
    }

    fun commitEditedBitmap(result: Bitmap, toast: String) {
        val target = _uiState.value.editingImageTarget
        val elementId = _uiState.value.editingElementId
        viewModelScope.launch {
            val path = ImageStorage.saveBitmapAsPng(getApplication(), result, if (target == ImageTarget.MAIN_PHOTO) "photo" else "img")
            val doc = _uiState.value.document
            val updated = if (target == ImageTarget.MAIN_PHOTO) {
                doc.copy(photoPath = path)
            } else {
                doc.copy(elements = doc.elements.map { el ->
                    if (el.id == elementId) el.copy(imagePath = path) else el
                })
            }
            commitDocument(updated)
            _uiState.update {
                it.copy(
                    imageTool = FullscreenImageTool.NONE,
                    editingBitmap = null,
                    editingElementId = null,
                    mediaVersion = it.mediaVersion + 1,
                    toastMessage = toast
                )
            }
        }
    }

    // ===== Signature =====

    fun saveSignatureBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            val path = ImageStorage.saveBitmapAsPng(getApplication(), bitmap, "sig")
            commitDocument(_uiState.value.document.copy(signaturePath = path))
            _uiState.update { it.copy(activeSheet = ActiveSheet.NONE, mediaVersion = it.mediaVersion + 1, toastMessage = "Signature saved!") }
        }
    }

    fun onSignatureImagePicked(uri: Uri, removeBg: Boolean) {
        viewModelScope.launch {
            val raw = ImageStorage.decodeUriToBitmap(getApplication(), uri, maxDimension = 900) ?: return@launch
            val finalBmp = if (removeBg) BackgroundRemover.removeSignaturePaperBackground(raw) else raw
            saveSignatureBitmap(finalBmp)
        }
    }

    fun removeSignature() {
        commitDocument(_uiState.value.document.copy(signaturePath = null))
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE, mediaVersion = it.mediaVersion + 1, toastMessage = "Signature removed") }
    }

    // ===== Export & Import (PDF / Print / Word / PNG / JPG / TXT / JSON / Cover Letter) =====

    fun exportPdfToUri(uri: Uri, forceSinglePage: Boolean? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgressLabel = "Generating full-page PDF…") }
            try {
                val doc = prepareDocForExport(forceSinglePage)
                withContext(Dispatchers.IO) {
                    val temp = File(getApplication<Application>().cacheDir, "exports/cv_export.pdf")
                    CvPdfRenderer.exportPdfToFile(getApplication(), doc, temp)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        temp.inputStream().use { it.copyTo(out) }
                    }
                }
                _uiState.update { it.copy(isExporting = false, activeSheet = ActiveSheet.NONE, toastMessage = "PDF saved successfully!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, toastMessage = "Export failed: ${e.message}") }
            }
        }
    }

    fun exportWordToUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgressLabel = "Exporting Word (.doc)…") }
            try {
                val html = withContext(Dispatchers.IO) { CvPdfRenderer.exportWordDocHtml(_uiState.value.document) }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(html.toByteArray(Charsets.UTF_8))
                    }
                }
                _uiState.update { it.copy(isExporting = false, activeSheet = ActiveSheet.NONE, toastMessage = "Word (.doc) saved!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, toastMessage = "Word export failed: ${e.message}") }
            }
        }
    }

    fun exportPngToUri(uri: Uri) = exportImageToUri(uri, Bitmap.CompressFormat.PNG, 100, "PNG")
    fun exportJpgToUri(uri: Uri) = exportImageToUri(uri, Bitmap.CompressFormat.JPEG, 94, "JPG")

    private fun exportImageToUri(uri: Uri, format: Bitmap.CompressFormat, quality: Int, label: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgressLabel = "Rendering HD $label…") }
            try {
                val doc = _uiState.value.document
                val idx = _uiState.value.currentPageIndex.coerceIn(0, (doc.activePageCount - 1).coerceAtLeast(0))
                withContext(Dispatchers.IO) {
                    val bmp = CvPdfRenderer.exportPageBitmap(getApplication(), doc, idx)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(format, quality, out)
                    }
                    bmp.recycle()
                }
                _uiState.update { it.copy(isExporting = false, activeSheet = ActiveSheet.NONE, toastMessage = "$label image saved!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, toastMessage = "$label export failed: ${e.message}") }
            }
        }
    }

    fun exportTxtToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val txt = withContext(Dispatchers.IO) { CvPdfRenderer.exportPlainText(_uiState.value.document) }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(txt.toByteArray(Charsets.UTF_8))
                    }
                }
                showToast("Plain text (.txt) saved!")
            } catch (e: Exception) {
                showToast("TXT export failed: ${e.message}")
            }
        }
    }

    fun exportCoverLetterToUri(uri: Uri, text: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(text.toByteArray(Charsets.UTF_8))
                    }
                }
                updateCoverLetter(text)
                showToast("Cover letter exported!")
            } catch (e: Exception) {
                showToast("Export failed: ${e.message}")
            }
        }
    }

    fun importTxtFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val txt = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                }
                if (txt.isBlank()) {
                    showToast("Selected text file is empty")
                    return@launch
                }
                val doc = _uiState.value.document
                val el = CvElement(
                    id = CvPresets.uid("imp"),
                    pageIndex = if (doc.pageMode == PageMode.SINGLE_PAGE) 0 else _uiState.value.currentPageIndex,
                    type = ElementType.TEXT_BOX,
                    title = "Imported Notes",
                    body = txt.take(4000),
                    x = 0.08f, y = 0.14f, width = 0.84f, height = 0.28f,
                    zIndex = (doc.elements.maxOfOrNull { it.zIndex } ?: 6) + 1
                )
                commitDocument(doc.copy(elements = doc.elements + el))
                _uiState.update { it.copy(selectedElementId = el.id, isMoveMode = true, toastMessage = "Text imported onto canvas!") }
            } catch (e: Exception) {
                showToast("TXT import failed: ${e.message}")
            }
        }
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) { CvSerializer.toJson(_uiState.value.document) }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                showToast("JSON backup saved!")
            } catch (e: Exception) {
                showToast("JSON export failed: ${e.message}")
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                }
                val imported = CvSerializer.fromJson(raw).copy(id = CvPresets.uid("cv"), updatedAt = System.currentTimeMillis())
                commitDocument(imported)
                _uiState.update {
                    it.copy(
                        selectedElementId = null,
                        currentPageIndex = 0,
                        toastMessage = "Restored backup \"${imported.title}\""
                    )
                }
            } catch (e: Exception) {
                showToast("Invalid JSON backup: ${e.message}")
            }
        }
    }

    suspend fun generateShareablePdf(forceSinglePage: Boolean? = null): File = withContext(Dispatchers.IO) {
        val doc = prepareDocForExport(forceSinglePage)
        val safeName = doc.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CV_Studio" }
        val file = File(getApplication<Application>().cacheDir, "exports/${safeName}.pdf")
        CvPdfRenderer.exportPdfToFile(getApplication(), doc, file)
    }

    suspend fun generateShareablePng(pageIndex: Int, forceSinglePage: Boolean? = null): File = withContext(Dispatchers.IO) {
        val doc = prepareDocForExport(forceSinglePage)
        val bmp = CvPdfRenderer.exportPageBitmap(getApplication(), doc, pageIndex.coerceIn(0, (doc.activePageCount - 1).coerceAtLeast(0)))
        val file = File(getApplication<Application>().cacheDir, "exports/CV_Page_${pageIndex + 1}.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        file
    }

    fun prepareDocForExport(forceSinglePage: Boolean?): CvDocument {
        val doc = _uiState.value.document
        return when {
            forceSinglePage == true && doc.pageMode != PageMode.SINGLE_PAGE ->
                CvLayoutEngine.applyTemplate(doc, doc.templateId, PageMode.SINGLE_PAGE)
            forceSinglePage == false && doc.pageMode != PageMode.MULTI_PAGE ->
                CvLayoutEngine.applyTemplate(doc, doc.templateId, PageMode.MULTI_PAGE)
            else -> doc
        }
    }
}
