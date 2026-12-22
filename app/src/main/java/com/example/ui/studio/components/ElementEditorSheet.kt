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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartBar
import com.example.data.model.CvElement
import com.example.data.model.CvEntry
import com.example.data.model.CvPresets
import com.example.data.model.ElementType
import com.example.data.model.TextAlignMode

private val BoxBgSwatches = listOf(
    null to "Default",
    0xFFFFFFFF to "White",
    0xFFF8FAFC to "Slate",
    0xFFEFF6FF to "Blue Tint",
    0xFFECFDF5 to "Mint",
    0xFFFFFBEB to "Warm Gold",
    0xFF0B1F3A to "Navy",
    0xFF1E293B to "Dark"
)

private val TextSwatches = listOf(
    null, 0xFF0F172A, 0xFF1E3A8A, 0xFF065F46, 0xFF9F1239, 0xFFFFFFFF, 0xFF22D3EE
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElementEditorSheet(
    element: CvElement,
    onSave: (CvElement) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(element.id) { mutableStateOf(element) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Edit ${element.type.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Element", tint = Color(0xFFDC2626))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header / Title
                if (draft.type != ElementType.SHAPE && draft.type != ElementType.IMAGE) {
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { draft = draft.copy(title = it) },
                        label = {
                            Text(
                                when (draft.type) {
                                    ElementType.HEADER_NAME -> "Full Name"
                                    ElementType.BADGE -> "Badge Text"
                                    else -> "Section Title"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Subtitle (tagline or place/date)
                if (draft.type == ElementType.HEADER_NAME || draft.type == ElementType.DECLARATION) {
                    OutlinedTextField(
                        value = draft.subtitle,
                        onValueChange = { draft = draft.copy(subtitle = it) },
                        label = { Text(if (draft.type == ElementType.HEADER_NAME) "Tagline / Role" else "Place & Date") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }

                // Free body text
                if (draft.type in listOf(
                        ElementType.ADDRESS, ElementType.OBJECTIVE, ElementType.SUMMARY,
                        ElementType.DECLARATION, ElementType.TEXT_BOX, ElementType.SHAPE
                    )
                ) {
                    OutlinedTextField(
                        value = draft.body,
                        onValueChange = { draft = draft.copy(body = it) },
                        label = { Text(if (draft.type == ElementType.SHAPE) "Label Inside Shape" else "Body Text (EN / বাংলা)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 8
                    )
                }

                // Declaration signature name
                if (draft.type == ElementType.DECLARATION) {
                    val sigName = draft.entries.firstOrNull()?.title ?: ""
                    OutlinedTextField(
                        value = sigName,
                        onValueChange = { newName ->
                            draft = draft.copy(entries = listOf(CvEntry(CvPresets.uid("sg"), title = newName)))
                        },
                        label = { Text("Name Under Signature Line") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Structured List Entries
                if (draft.type in listOf(
                        ElementType.CONTACT, ElementType.PROFILES, ElementType.EDUCATION,
                        ElementType.CERTIFICATIONS, ElementType.LANGUAGES, ElementType.SOFT_SKILLS,
                        ElementType.PERSONAL_INFO, ElementType.TECH_SKILLS, ElementType.PROJECTS
                    )
                ) {
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Items (${draft.entries.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                draft = draft.copy(entries = draft.entries + CvEntry(CvPresets.uid("ent"), title = "New Item"))
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    draft.entries.forEachIndexed { idx, entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${idx + 1}", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        draft = draft.copy(entries = draft.entries.filterIndexed { i, _ -> i != idx })
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove Item", tint = Color(0xFFDC2626))
                                    }
                                }
                                OutlinedTextField(
                                    value = entry.title,
                                    onValueChange = { v -> updateEntry(draft, idx) { it.copy(title = v) }.also { draft = it } },
                                    label = { Text(if (draft.type == ElementType.PERSONAL_INFO) "Label" else "Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (draft.type in listOf(ElementType.EDUCATION, ElementType.CERTIFICATIONS)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = entry.date,
                                            onValueChange = { v -> updateEntry(draft, idx) { it.copy(date = v) }.also { draft = it } },
                                            label = { Text("Year/Date") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = entry.subtitle,
                                            onValueChange = { v -> updateEntry(draft, idx) { it.copy(subtitle = v) }.also { draft = it } },
                                            label = { Text("Institute") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.3f)
                                        )
                                    }
                                }
                                if (draft.type == ElementType.LANGUAGES) {
                                    OutlinedTextField(
                                        value = entry.subtitle,
                                        onValueChange = { v -> updateEntry(draft, idx) { it.copy(subtitle = v) }.also { draft = it } },
                                        label = { Text("Level (Native / Good / Basic)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${entry.progress}%", fontSize = 12.sp, modifier = Modifier.width(42.dp))
                                        Slider(
                                            value = entry.progress.toFloat(),
                                            onValueChange = { v -> updateEntry(draft, idx) { it.copy(progress = v.toInt()) }.also { draft = it } },
                                            valueRange = 10f..100f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (draft.type == ElementType.TECH_SKILLS) {
                                    var pillsText by remember(entry.id) { mutableStateOf(entry.pills.joinToString(", ")) }
                                    OutlinedTextField(
                                        value = pillsText,
                                        onValueChange = { v ->
                                            pillsText = v
                                            draft = updateEntry(draft, idx) {
                                                it.copy(pills = v.split(",").map { s -> s.trim() }.filter { s -> s.isNotEmpty() })
                                            }
                                        },
                                        label = { Text("Skills (comma separated)") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (draft.type in listOf(
                                        ElementType.CONTACT, ElementType.PROFILES, ElementType.EDUCATION,
                                        ElementType.CERTIFICATIONS, ElementType.PERSONAL_INFO, ElementType.PROJECTS
                                    )
                                ) {
                                    OutlinedTextField(
                                        value = entry.detail,
                                        onValueChange = { v -> updateEntry(draft, idx) { it.copy(detail = v) }.also { draft = it } },
                                        label = { Text("Details") },
                                        modifier = Modifier.fillMaxWidth(),
                                        maxLines = 4
                                    )
                                }
                            }
                        }
                    }
                }

                // Chart editor
                if (draft.type == ElementType.CHART) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Chart Bars", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = {
                            draft = draft.copy(chartBars = draft.chartBars + ChartBar("Skill", 70))
                        }) { Text("+ Bar") }
                    }
                    draft.chartBars.forEachIndexed { idx, bar ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = bar.label,
                                onValueChange = { v ->
                                    draft = draft.copy(chartBars = draft.chartBars.toMutableList().apply { set(idx, bar.copy(label = v)) })
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Slider(
                                value = bar.value.toFloat(),
                                onValueChange = { v ->
                                    draft = draft.copy(chartBars = draft.chartBars.toMutableList().apply { set(idx, bar.copy(value = v.toInt())) })
                                },
                                valueRange = 5f..100f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Styling Overrides (Box BG, Text Color, Font Size, Alignment)
                HorizontalDivider()
                Text("Box Style & Typography", style = MaterialTheme.typography.titleSmall)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Size ${(draft.elementFontScale * 100).toInt()}%", fontSize = 12.sp, modifier = Modifier.width(74.dp))
                    Slider(
                        value = draft.elementFontScale,
                        onValueChange = { draft = draft.copy(elementFontScale = it) },
                        valueRange = 0.7f..1.6f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextAlignMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draft.textAlign == mode,
                            onClick = { draft = draft.copy(textAlign = mode) },
                            label = { Text(mode.label, fontSize = 11.5.sp) }
                        )
                    }
                    FilterChip(
                        selected = draft.isBold,
                        onClick = { draft = draft.copy(isBold = !draft.isBold) },
                        label = { Text("B", fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = draft.isItalic,
                        onClick = { draft = draft.copy(isItalic = !draft.isItalic) },
                        label = { Text("I") }
                    )
                    FilterChip(
                        selected = draft.isUnderline,
                        onClick = { draft = draft.copy(isUnderline = !draft.isUnderline) },
                        label = { Text("U") }
                    )
                }

                Text("Background Color", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoxBgSwatches.forEach { (hex, label) ->
                        val active = draft.bgColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (hex != null) Color(hex) else Color(0xFFE2E8F0))
                                .border(if (active) 3.dp else 1.dp, if (active) Color(0xFF06B6D4) else Color(0xFF94A3B8), CircleShape)
                                .clickable { draft = draft.copy(bgColorHex = hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (hex == null) Text("Auto", fontSize = 8.sp, color = Color(0xFF334155))
                        }
                    }
                }

                Text("Text Color", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextSwatches.forEach { hex ->
                        val active = draft.textColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (hex != null) Color(hex) else Color(0xFFE2E8F0))
                                .border(if (active) 3.dp else 1.dp, if (active) Color(0xFF06B6D4) else Color(0xFF94A3B8), CircleShape)
                                .clickable { draft = draft.copy(textColorHex = hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (hex == null) Text("Auto", fontSize = 8.sp, color = Color(0xFF334155))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Apply Changes", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun updateEntry(docEl: CvElement, index: Int, transform: (CvEntry) -> CvEntry): CvElement {
    val copy = docEl.entries.toMutableList()
    if (index in copy.indices) copy[index] = transform(copy[index])
    return docEl.copy(entries = copy)
}
