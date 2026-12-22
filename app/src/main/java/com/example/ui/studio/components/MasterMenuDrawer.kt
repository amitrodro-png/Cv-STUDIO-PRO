package com.example.ui.studio.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DevicePreviewMode
import com.example.data.model.DockPosition
import com.example.data.model.UiThemeMode

/**
 * Full 3-Line Master Menu Drawer matching every single category & action
 * from the user's original CV Studio Pro HTML.
 */
@Composable
fun MasterMenuDrawerContent(
    deviceMode: DevicePreviewMode,
    dockPosition: DockPosition,
    uiThemeMode: UiThemeMode,
    hasBlankBackup: Boolean,
    onClose: () -> Unit,
    onSetDeviceMode: (DevicePreviewMode) -> Unit,
    onLoadEnglish: () -> Unit,
    onLoadBangla: () -> Unit,
    onLoadGhost: () -> Unit,
    onLockDefault: () -> Unit,
    onOpenBlankPageModal: () -> Unit,
    onRestoreFromBlank: () -> Unit,
    onSaveDraft: () -> Unit,
    onOpenDraft: () -> Unit,
    onPrintPdf: () -> Unit,
    onExportWord: () -> Unit,
    onExportPng: () -> Unit,
    onExportJpg: () -> Unit,
    onExportTxt: () -> Unit,
    onImportTxt: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onSetDockPosition: (DockPosition) -> Unit,
    onToggleHideBar: () -> Unit,
    onSetUiTheme: (UiThemeMode) -> Unit,
    onOpenMyCvs: () -> Unit,
    onOpenSummaryTemplates: () -> Unit,
    onOpenCoverLetter: () -> Unit,
    onOpenJobTracker: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(305.dp).fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "☰ Master Menu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close Menu")
                }
            }
            HorizontalDivider()

            DrawerSectionTitle("Device Preview Modes")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DevicePreviewMode.entries.forEach { m ->
                    FilterChip(
                        selected = deviceMode == m,
                        onClick = { onSetDeviceMode(m); onClose() },
                        label = { Text(m.label, fontSize = 11.5.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            DrawerSectionTitle("Templates & Drafts")
            DrawerActionItem("Default CV (English)", Icons.Default.Description) { onLoadEnglish(); onClose() }
            DrawerActionItem("Default CV (বাংলা অনুবাদ)", Icons.Default.Description) { onLoadBangla(); onClose() }
            DrawerActionItem("Ghost Guide (EN+BN)", Icons.Default.Article) { onLoadGhost(); onClose() }
            DrawerActionItem("Set Current as Default", Icons.Default.Lock) { onLockDefault(); onClose() }
            DrawerActionItem("Blank Page (A4/A3/A5/Custom)", Icons.Default.Description) { onClose(); onOpenBlankPageModal() }
            if (hasBlankBackup) {
                DrawerActionItem("Restore Old CV", Icons.Default.Restore) { onRestoreFromBlank(); onClose() }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { onSaveDraft(); onClose() },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Save Draft", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    onClick = { onOpenDraft(); onClose() },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Drafts, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Open Draft", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            DrawerSectionTitle("Import & Export")
            DrawerActionItem("Export PDF / Print", Icons.Default.Print) { onClose(); onPrintPdf() }
            DrawerActionItem("Export Word (.doc)", Icons.Default.Article) { onClose(); onExportWord() }
            DrawerActionItem("Export Image (PNG)", Icons.Default.Image) { onClose(); onExportPng() }
            DrawerActionItem("Export Image (JPG)", Icons.Default.Image) { onClose(); onExportJpg() }
            DrawerActionItem("Export Text (.txt)", Icons.Default.TextSnippet) { onClose(); onExportTxt() }
            DrawerActionItem("Import Text (.txt)", Icons.Default.UploadFile) { onClose(); onImportTxt() }
            DrawerActionItem("Export Backup (.json)", Icons.Default.DataObject) { onClose(); onExportJson() }
            DrawerActionItem("Import Backup (.json)", Icons.Default.UploadFile) { onClose(); onImportJson() }

            DrawerSectionTitle("Menu Dock Position")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DockPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = dockPosition == pos,
                        onClick = { onSetDockPosition(pos) },
                        label = { Text(pos.label, fontSize = 10.sp, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            DrawerActionItem("Hide / Show Tool Bar", Icons.Default.VisibilityOff) { onToggleHideBar(); onClose() }

            DrawerSectionTitle("App UI Theme")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UiThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiThemeMode == mode,
                        onClick = { onSetUiTheme(mode) },
                        label = { Text(mode.label, fontSize = 11.5.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            DrawerSectionTitle("Tools & Vault")
            DrawerActionItem("My CVs & Trash Bin", Icons.Default.FolderOpen) { onClose(); onOpenMyCvs() }
            DrawerActionItem("Summary & Objective Templates", Icons.Default.AutoAwesome) { onClose(); onOpenSummaryTemplates() }
            DrawerActionItem("Cover Letter Builder", Icons.Default.Bookmark) { onClose(); onOpenCoverLetter() }
            DrawerActionItem("Job Application Tracker", Icons.Default.Work) { onClose(); onOpenJobTracker() }
            DrawerActionItem("UI Settings Dashboard", Icons.Default.Settings) { onClose(); onOpenSettings() }
            DrawerActionItem("Guide & About", Icons.Default.HelpOutline) { onClose(); onOpenHelp() }
            Spacer(Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DrawerSectionTitle(text: String) {
    Text(
        text.uppercase(),
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun DrawerActionItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
