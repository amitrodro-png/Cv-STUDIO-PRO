package com.example.ui.studio.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DevicePreviewMode
import com.example.data.model.DockPosition
import com.example.data.model.JobApplication
import com.example.data.model.PageSizePreset
import com.example.data.model.UiThemeMode

@Composable
fun SaveAsDialog(
    currentTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(currentTitle) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Save As New CV", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Document Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                    Button(onClick = { onConfirm(name.ifBlank { "Untitled CV" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Save Copy") }
                }
            }
        }
    }
}

@Composable
fun BlankPageSizeModal(
    onCreateBlank: (widthMm: Float, heightMm: Float, label: String) -> Unit,
    onDismiss: () -> Unit
) {
    var customW by remember { mutableStateOf("210") }
    var customH by remember { mutableStateOf("297") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Blank Page Size", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Text("Your current CV is backed up automatically so you can restore it anytime from the ☰ Menu.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageSizePreset.entries.take(3).forEach { preset ->
                        OutlinedButton(onClick = { onCreateBlank(preset.widthMm, preset.heightMm, preset.label) }, modifier = Modifier.weight(1f)) {
                            Text(preset.label, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageSizePreset.entries.drop(3).forEach { preset ->
                        OutlinedButton(onClick = { onCreateBlank(preset.widthMm, preset.heightMm, preset.label) }, modifier = Modifier.weight(1f)) {
                            Text(preset.label, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                HorizontalDivider()
                Text("Custom Size (mm)", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customW, onValueChange = { customW = it }, label = { Text("Width") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f)
                    )
                    Text("×")
                    OutlinedTextField(
                        value = customH, onValueChange = { customH = it }, label = { Text("Height") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val w = (customW.toFloatOrNull() ?: 210f).coerceIn(50f, 600f)
                        val h = (customH.toFloatOrNull() ?: 297f).coerceIn(50f, 800f)
                        onCreateBlank(w, h, "${w.toInt()}×${h.toInt()}mm")
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Create Blank Page", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun CoverLetterModal(
    initialText: String,
    onSaveText: (String) -> Unit,
    onDownloadTxt: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cover Letter Builder", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; onSaveText(it) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 340.dp),
                    label = { Text("Cover Letter Body") }
                )
                Button(onClick = { onDownloadTxt(text) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Export Cover Letter (.txt)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SummaryTemplatesModal(
    onInsertObjective: (String) -> Unit,
    onInsertSummary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var role by remember { mutableStateOf("Business Studies Student") }
    var generated by remember {
        mutableStateOf("Dedicated and motivated Business Studies student with certified computer office skills, digital marketing knowledge, and a proactive mindset. Experienced in teamwork, problem-solving, and delivering clean, organized results.")
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Summary & Objective Templates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Target Job / Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val r = role.ifBlank { "professional" }
                            generated = "Dedicated and motivated $r with strong computer office skills, digital marketing knowledge, and a proactive mindset. Experienced in teamwork, problem-solving, and delivering clean, organized results in professional environments."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Summary", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = {
                            val r = role.ifBlank { "entry-level professional" }
                            generated = "Seeking a growth-oriented opportunity as a $r where I can apply my technical skills, creativity, and dedication to add measurable value while continuously learning."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Objective", fontSize = 12.sp) }
                }
                OutlinedTextField(value = generated, onValueChange = { generated = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), label = { Text("Preview & Edit") })
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onInsertSummary(generated) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Insert Profile") }
                    OutlinedButton(onClick = { onInsertObjective(generated) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Insert Objective") }
                }
            }
        }
    }
}

@Composable
fun JobTrackerModal(
    jobs: List<JobApplication>,
    onAddJob: (company: String, role: String, status: String) -> Unit,
    onDeleteJob: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var company by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Applied") }
    val statuses = listOf("Applied", "Interview", "Selected", "Rejected")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(
                modifier = Modifier.padding(18.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Job Application Tracker", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Position") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    statuses.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st, fontSize = 11.sp) })
                    }
                }
                Button(
                    onClick = {
                        if (company.isNotBlank()) {
                            onAddJob(company.trim(), role.trim(), status)
                            company = ""; role = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Application")
                }
                HorizontalDivider()
                if (jobs.isEmpty()) {
                    Text("No applications tracked yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    jobs.forEach { j ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(j.company, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${j.role.ifBlank { "Role" }} • ${j.status}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteJob(j.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Job", tint = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UiSettingsModal(
    deviceMode: DevicePreviewMode,
    dockPosition: DockPosition,
    uiThemeMode: UiThemeMode,
    autoSave: Boolean,
    snapEnabled: Boolean,
    onSetDeviceMode: (DevicePreviewMode) -> Unit,
    onSetDockPosition: (DockPosition) -> Unit,
    onSetUiTheme: (UiThemeMode) -> Unit,
    onSetAutoSave: (Boolean) -> Unit,
    onToggleSnap: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("UI Settings Dashboard", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Text("Device Preview Mode", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DevicePreviewMode.entries.forEach { m ->
                        FilterChip(selected = deviceMode == m, onClick = { onSetDeviceMode(m) }, label = { Text(m.label) })
                    }
                }
                Text("Menu Dock Position", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DockPosition.entries.forEach { p ->
                        FilterChip(selected = dockPosition == p, onClick = { onSetDockPosition(p) }, label = { Text(p.label, fontSize = 10.5.sp) })
                    }
                }
                Text("App Theme", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UiThemeMode.entries.forEach { t ->
                        FilterChip(selected = uiThemeMode == t, onClick = { onSetUiTheme(t) }, label = { Text(t.label) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-Save Changes", modifier = Modifier.weight(1f))
                    Switch(checked = autoSave, onCheckedChange = onSetAutoSave)
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Smart Snap Guides", modifier = Modifier.weight(1f))
                    Switch(checked = snapEnabled, onCheckedChange = { onToggleSnap() })
                }
                Spacer(Modifier.height(4.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Done") }
            }
        }
    }
}

@Composable
fun HelpAboutModal(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CV Studio — Guide & About", style = MaterialTheme.typography.titleLarge)
                Text(
                    "• যেকোনো লেখা বা সেকশনে ট্যাপ করলে এডিট হবে।\n" +
                        "• ডাবল-ট্যাপ বা চেপে ধরে রাখলে (অথবা Move মোডে) যেকোনো কিছু যেখানে খুশি সরানো ও কোণা টেনে ছোট-বড় করা যাবে।\n" +
                        "• ☰ থ্রি-লাইন মেনু থেকে Device Mode (PC/Tab/Phone), Dock Position, Templates, Drafts, Cover Letter, Job Tracker এবং Word/JPG/PNG/TXT/JSON ইমপোর্ট-এক্সপোর্ট সব পাবেন।\n" +
                        "• Auto Background Remover সম্পূর্ণ অফলাইনে চলে এবং Crop-এ ৮-পয়েন্ট ড্র্যাগ, রেশিও ও রোটেট আছে।\n" +
                        "• Single-Page PDF দিলে দুই পেজের সব তথ্য সমান অল্প মার্জিন রেখে এক পূর্ণ A4 পেজে সুন্দরভাবে সেট হবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
                )
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Got It") }
            }
        }
    }
}
