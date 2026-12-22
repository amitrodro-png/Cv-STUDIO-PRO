package com.example.ui.studio.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CvAtsChecker
import com.example.data.model.CvDocument
import com.example.data.model.CvFontId
import com.example.data.model.CvPresets
import com.example.data.model.CvTemplateId
import com.example.data.model.CvThemeId
import com.example.data.model.PageMode
import com.example.data.model.PhotoShape
import com.example.data.model.ShapeKind
import com.example.data.storage.SavedCvSummary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignSheet(
    doc: CvDocument,
    onSetTemplate: (CvTemplateId) -> Unit,
    onSetTheme: (CvThemeId) -> Unit,
    onSetCustomSidebar: (Long) -> Unit,
    onSetCustomAccent: (Long) -> Unit,
    onPickPhotoTheme: () -> Unit,
    onSetFont: (CvFontId) -> Unit,
    onSetMarginMm: (Float) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetPhotoShape: (PhotoShape) -> Unit,
    onSetWatermark: (String, Boolean) -> Unit,
    onResetLayout: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 590.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Design & 24 Formats", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onResetLayout) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Auto Align", fontSize = 12.sp)
                }
            }

            // All 24 Templates (14 Core + 10 ZIP Collection)
            Text("Templates (14 Core + 10 ZIP Collection)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CvTemplateId.entries.forEach { tpl ->
                    val active = doc.templateId == tpl
                    Surface(
                        onClick = { onSetTemplate(tpl) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.width(134.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                tpl.displayName,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            Text(
                                tpl.subtitle,
                                color = if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Theme Colors + Photo -> Theme
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Color Palette", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onPickPhotoTheme, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Photo → Theme", fontSize = 11.5.sp)
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CvThemeId.entries.forEach { theme ->
                    val active = doc.themeId == theme && doc.customSidebarHex == null
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSetTheme(theme) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(theme.primaryHex))
                                .border(if (active) 3.dp else 1.dp, if (active) Color(0xFF06B6D4) else Color(0xFFCBD5E1), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.cyanHex))
                            )
                        }
                        Text(theme.displayName, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Custom Sidebar Color Overrides
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sidebar:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(0xFF0B1F3A, 0xFF0F172A, 0xFF064E3B, 0xFF4C0519, 0xFF312E81, 0xFF134E4A, 0xFF18181B, 0xFF451A03).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(2.dp, if (doc.customSidebarHex == hex) Color(0xFF06B6D4) else Color.White, CircleShape)
                            .clickable { onSetCustomSidebar(hex) }
                    )
                }
            }

            // Quick Accent Overrides
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Accent:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(0xFF1D4ED8, 0xFF06B6D4, 0xFF059669, 0xFFBE123C, 0xFFD97706, 0xFF7C3AED, 0xFF0F172A).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(2.dp, if (doc.customAccentHex == hex) Color.Black else Color.White, CircleShape)
                            .clickable { onSetCustomAccent(hex) }
                    )
                }
            }

            // Fonts
            Text("Typography (EN & বাংলা)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CvFontId.entries.forEach { f ->
                    FilterChip(
                        selected = doc.fontId == f,
                        onClick = { onSetFont(f) },
                        label = { Text(f.displayName, fontSize = 12.sp) }
                    )
                }
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Margins (All 4 sides)", fontSize = 12.5.sp, modifier = Modifier.width(136.dp))
                Slider(
                    value = doc.marginMm,
                    onValueChange = onSetMarginMm,
                    valueRange = 0f..12f,
                    modifier = Modifier.weight(1f)
                )
                Text("${String.format(Locale.US, "%.1f", doc.marginMm)}mm", fontSize = 11.5.sp, modifier = Modifier.width(44.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Text Scale", fontSize = 12.5.sp, modifier = Modifier.width(136.dp))
                Slider(
                    value = doc.fontScale,
                    onValueChange = onSetFontScale,
                    valueRange = 0.78f..1.22f,
                    modifier = Modifier.weight(1f)
                )
                Text("${(doc.fontScale * 100).toInt()}%", fontSize = 11.5.sp, modifier = Modifier.width(44.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Line Spacing", fontSize = 12.5.sp, modifier = Modifier.width(136.dp))
                Slider(
                    value = doc.lineHeightFactor,
                    onValueChange = onSetLineHeight,
                    valueRange = 1.08f..1.60f,
                    modifier = Modifier.weight(1f)
                )
                Text(String.format(Locale.US, "%.2f", doc.lineHeightFactor), fontSize = 11.5.sp, modifier = Modifier.width(44.dp))
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Photo:", fontSize = 12.5.sp)
                PhotoShape.entries.forEach { s ->
                    FilterChip(selected = doc.photoShape == s, onClick = { onSetPhotoShape(s) }, label = { Text(s.label) })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var wm by remember(doc.watermarkText) { mutableStateOf(doc.watermarkText.ifBlank { "CONFIDENTIAL" }) }
                OutlinedTextField(
                    value = wm,
                    onValueChange = { wm = it; if (doc.showWatermark) onSetWatermark(it, true) },
                    label = { Text("Watermark Text") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = doc.showWatermark, onCheckedChange = { onSetWatermark(wm, it) })
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddElementSheet(
    onAddTextBox: () -> Unit,
    onAddSection: () -> Unit,
    onAddChart: () -> Unit,
    onAddDivider: () -> Unit,
    onAddImage: () -> Unit,
    onAddShape: (ShapeKind) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add to CV Canvas", style = MaterialTheme.typography.titleLarge)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickTile("Text Box", Icons.Default.TextFields, Modifier.weight(1f), onAddTextBox)
                QuickTile("Section", Icons.Default.ViewAgenda, Modifier.weight(1f), onAddSection)
                QuickTile("Image / QR", Icons.Default.AddPhotoAlternate, Modifier.weight(1f), onAddImage)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickTile("Skills Chart", Icons.Default.BarChart, Modifier.weight(1f), onAddChart)
                QuickTile("Divider", Icons.Default.HorizontalRule, Modifier.weight(1f), onAddDivider)
            }

            Text("Shapes (Freely Movable)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShapeKind.entries.forEach { kind ->
                    OutlinedButton(onClick = { onAddShape(kind) }) {
                        Text(kind.label)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaSheet(
    hasPhoto: Boolean,
    hasSignature: Boolean,
    onUploadPhoto: () -> Unit,
    onCropPhoto: () -> Unit,
    onRemoveBgPhoto: () -> Unit,
    onOpenSignature: () -> Unit,
    onAddExtraImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Photo & Signature Studio", style = MaterialTheme.typography.titleLarge)

            Button(
                onClick = onUploadPhoto,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("media_upload_photo_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (hasPhoto) "Change Profile Photo" else "Upload Profile Photo", fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRemoveBgPhoto,
                    enabled = hasPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("media_bg_remover_button")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remove BG", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onCropPhoto,
                    enabled = hasPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("media_crop_button")
                ) {
                    Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Crop & Rotate", fontWeight = FontWeight.Bold)
                }
            }

            if (!hasPhoto) {
                Text(
                    "Tip: Upload a photo first to unlock instant offline Background Removal and precision Crop & Rotate.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenSignature,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("media_signature_button")
                ) {
                    Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasSignature) "Edit Signature" else "Add Signature", fontSize = 12.5.sp)
                }
                OutlinedButton(
                    onClick = onAddExtraImage,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Image / QR", fontSize = 12.5.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedAndAtsSheet(
    doc: CvDocument,
    savedList: List<SavedCvSummary>,
    trashedList: List<SavedCvSummary>,
    onRename: (String) -> Unit,
    onSaveCopy: (String) -> Unit,
    onLoadPreset: (CvDocument) -> Unit,
    onOpenSaved: (String) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreSaved: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val report = remember(doc) { CvAtsChecker.analyze(doc) }
    var docName by remember(doc.id, doc.title) { mutableStateOf(doc.title) }
    var showTrashTab by remember { mutableStateOf(false) }
    val sdf = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 590.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("My CVs, Trash Bin & ATS", style = MaterialTheme.typography.titleLarge)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = docName,
                    onValueChange = { docName = it },
                    label = { Text("CV Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onRename(docName); onSaveCopy(docName) },
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save Copy")
                }
            }

            Text("Quick Templates", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { onLoadPreset(CvPresets.amitEnglishCv()) }) { Text("Amit (EN)") }
                OutlinedButton(onClick = { onLoadPreset(CvPresets.amitBanglaCv()) }) { Text("অমিত (BN)") }
                OutlinedButton(onClick = { onLoadPreset(CvPresets.ghostGuideCv()) }) { Text("Blank Guide") }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ATS Readiness Score", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "${report.score}/100",
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                report.score >= 80 -> SuccessGreen
                                report.score >= 55 -> WarningAmber
                                else -> DangerRed
                            }
                        )
                    }
                    LinearProgressIndicator(
                        progress = { report.score / 100f },
                        color = if (report.score >= 80) SuccessGreen else WarningAmber,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                    report.checks.forEach { chk ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                if (chk.passed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (chk.passed) SuccessGreen else WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (chk.passed) chk.label else "${chk.label} — ${chk.hint}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Saved vs Trash Bin Toggle
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showTrashTab,
                    onClick = { showTrashTab = false },
                    label = { Text("Saved (${savedList.size})") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showTrashTab,
                    onClick = { showTrashTab = true },
                    label = { Text("Trash Bin (${trashedList.size})") },
                    modifier = Modifier.weight(1f)
                )
            }

            if (!showTrashTab) {
                savedList.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (item.isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenSaved(item.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Text(
                                    "${if (item.pageMode == PageMode.SINGLE_PAGE.name) "1 Page" else "Multi-Page"} • ${sdf.format(Date(item.updatedAt))}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (savedList.size > 1) {
                                IconButton(onClick = { onMoveToTrash(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Move to Trash", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            } else {
                if (trashedList.isEmpty()) {
                    Text(
                        "Trash Bin is empty.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    trashedList.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(sdf.format(Date(item.updatedAt)), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onRestoreSaved(item.id) }) {
                                    Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore CV", tint = SuccessGreen)
                                }
                                IconButton(onClick = { onDeletePermanently(item.id) }) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete Forever", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    doc: CvDocument,
    onSaveSinglePagePdf: () -> Unit,
    onSaveMultiPagePdf: () -> Unit,
    onPrintCurrent: () -> Unit,
    onExportWord: () -> Unit,
    onExportPngFile: () -> Unit,
    onExportJpgFile: () -> Unit,
    onExportTxt: () -> Unit,
    onExportJson: () -> Unit,
    onSharePdf: (Boolean) -> Unit,
    onSharePng: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Export & Print", style = MaterialTheme.typography.titleLarge)
            Text(
                "Page: ${doc.pageWidthMm.toInt()}×${doc.pageHeightMm.toInt()}mm • Margin: ${String.format(Locale.US, "%.1f", doc.marginMm)} mm equally on all 4 sides. Single-Page PDF fits EVERY section edge-to-edge with zero clipping.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onSaveSinglePagePdf,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("export_single_pdf_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Download Single-Page PDF (Full A4)", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSaveMultiPagePdf,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_multi_pdf_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Download Multi-Page PDF (2+ Pages)")
            }

            OutlinedButton(
                onClick = onPrintCurrent,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_print_button")
            ) {
                Icon(Icons.Default.Print, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Print / Android Save as PDF")
            }

            HorizontalDivider()

            Text("More Formats & Backup", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportWord, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Word .doc", fontSize = 11.5.sp)
                }
                OutlinedButton(onClick = onExportPngFile, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("HD PNG", fontSize = 11.5.sp)
                }
                OutlinedButton(onClick = onExportJpgFile, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("JPG", fontSize = 11.5.sp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportTxt, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Text (.txt)", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Backup (.json)", fontSize = 12.sp)
                }
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onSharePdf(true) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share 1-Pg PDF", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onSharePng(true) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share HD PNG", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.height(74.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
