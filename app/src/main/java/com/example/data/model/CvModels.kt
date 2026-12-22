package com.example.data.model

import androidx.compose.runtime.Immutable

enum class CvTemplateId(val displayName: String, val subtitle: String, val hasDarkSidebar: Boolean) {
    // 14 Core Formats
    SIDEBAR_LEFT("01. Navy", "Classic left sidebar", true),
    SIDEBAR_RIGHT("02. Right Split", "Modern right column", false),
    CORPORATE_BANNER("03. Corporate", "Bold header banner", true),
    CLASSIC_ACADEMIC("04. Academic", "Framed 1-col", false),
    TOP_BAND("05. Top Band", "Full-width dark header", true),
    RIBBON("06. Ribbon", "Left bar & pill headers", false),
    SWISS("07. Swiss", "Clean grid editorial", false),
    BENTO_CARDS("08. Bento", "Card-based layout", false),
    ELEGANT_SERIF("09. Serif", "Double-border formal", false),
    TIMELINE_PRO("10. Tech Pro", "Dark hero header", true),
    ATS_CLEAN("11. ATS 1-Col", "Recruiter 1-column", false),
    GLASS_GRADIENT("12. Glass", "Diagonal gradient side", true),
    L_FRAME("13. L-Frame", "Top bar & left side", true),
    BD_BIODATA("14. BD Biodata", "Formal govt style", false),
    // 10 ZIP Collection Formats
    Z01_BLUE("Z01. Modern Blue", "Vivid royal sidebar", true),
    Z02_CLASSIC("Z02. Classic Pro", "Clean header rule", false),
    Z03_MINIMAL("Z03. Minimal Clean", "Ultra-clean spacious", false),
    Z04_NAVY("Z04. Exec Navy", "Navy hero + side", true),
    Z05_CREATIVE("Z05. Creative Side", "Purple-pink gradient", true),
    Z06_SERIF("Z06. Elegant Serif", "Classic serif frame", false),
    Z07_ATS("Z07. ATS Strict", "Pure black & white", false),
    Z08_STUDENT("Z08. Student Acad.", "Emerald campus theme", true),
    Z09_TEAL("Z09. Teal Modern", "Teal executive side", true),
    Z10_COMPACT("Z10. Compact 2-Col", "Tight high-density", true)
}

enum class CvThemeId(
    val displayName: String,
    val primaryHex: Long,
    val primaryDeepHex: Long,
    val accentHex: Long,
    val cyanHex: Long,
    val softHex: Long
) {
    NAVY("Navy", 0xFF0B1F3A, 0xFF071529, 0xFF1D4ED8, 0xFF22D3EE, 0xFFEFF6FF),
    SLATE("Slate", 0xFF1E293B, 0xFF0F172A, 0xFF2563EB, 0xFF38BDF8, 0xFFF1F5F9),
    EMERALD("Emerald", 0xFF064E3B, 0xFF022C22, 0xFF059669, 0xFF2DD4BF, 0xFFECFDF5),
    MAROON("Maroon", 0xFF4C0519, 0xFF2A020D, 0xFFBE123C, 0xFFFBBF24, 0xFFFFF1F2),
    INDIGO("Indigo", 0xFF312E81, 0xFF1E1B4B, 0xFF6366F1, 0xFFF472B6, 0xFFEEF2FF),
    CHARCOAL("Charcoal", 0xFF18181B, 0xFF09090B, 0xFF3F3F46, 0xFF38BDF8, 0xFFF4F4F5),
    TEAL("Teal", 0xFF134E4A, 0xFF042F2E, 0xFF0F766E, 0xFFFB923C, 0xFFF0FDFA),
    GOLD("Royal Gold", 0xFF451A03, 0xFF270E02, 0xFFB45309, 0xFFFBBF24, 0xFFFFFBEB)
}

enum class CvFontId(val displayName: String) {
    INTER("Inter + Hind"),
    POPPINS("Poppins + Hind"),
    JAKARTA("Jakarta + Hind"),
    HIND("Hind Siliguri"),
    SERIF_BN("Serif + Bangla")
}

enum class PageMode(val label: String) {
    SINGLE_PAGE("1 Page"),
    MULTI_PAGE("Multi-Page")
}

enum class PageSizePreset(val label: String, val widthMm: Float, val heightMm: Float) {
    A4("A4", 210f, 297f),
    A3("A3", 297f, 420f),
    A5("A5", 148f, 210f),
    LETTER("Letter", 215.9f, 279.4f),
    LEGAL("Legal", 215.9f, 355.6f)
}

enum class PhotoShape(val label: String) {
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    SQUARE("Square"),
    HIDDEN("Hidden")
}

enum class UiThemeMode(val label: String) {
    LIGHT("Light"),
    INDIGO("Indigo"),
    CHARCOAL("Dark")
}

enum class DockPosition(val label: String) {
    BOTTOM("Bottom"),
    TOP("Top"),
    LEFT("Left"),
    RIGHT("Right")
}

enum class DevicePreviewMode(val label: String, val widthFraction: Float) {
    PC("PC", 1.0f),
    TAB("Tab", 0.86f),
    PHONE("Phone", 0.72f)
}

enum class FreehandTool(val label: String) {
    PEN("Pen"),
    MARKER("Marker"),
    ERASER("Eraser")
}

@Immutable
data class StrokePoint(val x: Float, val y: Float)

@Immutable
data class DrawStroke(
    val id: String,
    val pageIndex: Int,
    val tool: FreehandTool,
    val colorHex: Long,
    val sizePt: Float,
    val points: List<StrokePoint>
)

@Immutable
data class JobApplication(
    val id: String,
    val company: String,
    val role: String,
    val status: String
)

enum class ElementType {
    PHOTO,
    BADGE,
    HEADER_NAME,
    CONTACT,
    ADDRESS,
    PROFILES,
    OBJECTIVE,
    SUMMARY,
    EDUCATION,
    CERTIFICATIONS,
    LANGUAGES,
    SOFT_SKILLS,
    PERSONAL_INFO,
    TECH_SKILLS,
    PROJECTS,
    DECLARATION,
    TEXT_BOX,
    SHAPE,
    IMAGE,
    CHART,
    DIVIDER
}

enum class ShapeKind(val label: String) {
    RECTANGLE("Rectangle"),
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    TRIANGLE("Triangle"),
    DIAMOND("Diamond"),
    HEXAGON("Hexagon"),
    STAR("Star"),
    PILL("Pill"),
    LINE("Line"),
    ARROW("Arrow")
}

enum class TextAlignMode(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
    JUSTIFY("Justify")
}

@Immutable
data class CvEntry(
    val id: String,
    val title: String = "",
    val date: String = "",
    val subtitle: String = "",
    val detail: String = "",
    val progress: Int = 80,
    val pills: List<String> = emptyList()
)

@Immutable
data class ChartBar(
    val label: String,
    val value: Int
)

@Immutable
data class CvElement(
    val id: String,
    val pageIndex: Int = 0,
    val type: ElementType,
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val entries: List<CvEntry> = emptyList(),
    val shapeKind: ShapeKind = ShapeKind.ROUNDED,
    val chartBars: List<ChartBar> = emptyList(),
    val imagePath: String? = null,
    val imageFitCover: Boolean = true,
    // Normalized coordinates relative to the printable page area (0f..1f)
    val x: Float = 0.05f,
    val y: Float = 0.05f,
    val width: Float = 0.4f,
    val height: Float = 0.12f,
    val rotationDeg: Float = 0f,
    val zIndex: Int = 1,
    val isSidebarSlot: Boolean = false,
    // Per-element style overrides (null = follow template/theme)
    val bgColorHex: Long? = null,
    val textColorHex: Long? = null,
    val accentColorHex: Long? = null,
    val borderColorHex: Long? = null,
    val borderWidthPt: Float = 0f,
    val cornerRadiusPt: Float = 4f,
    val elementFontScale: Float = 1f,
    val textAlign: TextAlignMode = TextAlignMode.START,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true
)

@Immutable
data class CvDocument(
    val id: String,
    val title: String,
    val templateId: CvTemplateId = CvTemplateId.SIDEBAR_LEFT,
    val themeId: CvThemeId = CvThemeId.NAVY,
    val customSidebarHex: Long? = null,
    val customAccentHex: Long? = null,
    val customTextHex: Long? = null,
    val fontId: CvFontId = CvFontId.INTER,
    val pageMode: PageMode = PageMode.SINGLE_PAGE,
    val pageCount: Int = 2,
    val pageWidthMm: Float = 210f,
    val pageHeightMm: Float = 297f,
    val marginMm: Float = 4.5f,
    val fontScale: Float = 1.0f,
    val lineHeightFactor: Float = 1.32f,
    val photoShape: PhotoShape = PhotoShape.CIRCLE,
    val photoPath: String? = null,
    val signaturePath: String? = null,
    val watermarkText: String = "",
    val showWatermark: Boolean = false,
    val elements: List<CvElement> = emptyList(),
    val freehandStrokes: List<DrawStroke> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val effectivePrimary: Long
        get() = customSidebarHex ?: when (templateId) {
            CvTemplateId.Z01_BLUE -> 0xFF1E3A8A
            CvTemplateId.Z04_NAVY -> 0xFF0B1F3A
            CvTemplateId.Z05_CREATIVE -> 0xFF4C1D95
            CvTemplateId.Z08_STUDENT -> 0xFF065F46
            CvTemplateId.Z09_TEAL -> 0xFF115E59
            else -> themeId.primaryHex
        }

    val effectivePrimaryDeep: Long
        get() = customSidebarHex ?: when (templateId) {
            CvTemplateId.Z01_BLUE -> 0xFF1D4ED8
            CvTemplateId.Z04_NAVY -> 0xFF0B1F3A
            CvTemplateId.Z05_CREATIVE -> 0xFFBE185D
            CvTemplateId.Z08_STUDENT -> 0xFF047857
            CvTemplateId.Z09_TEAL -> 0xFF0F766E
            else -> themeId.primaryDeepHex
        }

    val effectiveAccent: Long
        get() = customAccentHex ?: when (templateId) {
            CvTemplateId.Z01_BLUE -> 0xFF2563EB
            CvTemplateId.Z05_CREATIVE -> 0xFFBE185D
            CvTemplateId.Z07_ATS -> 0xFF0F172A
            CvTemplateId.Z08_STUDENT -> 0xFF059669
            CvTemplateId.Z09_TEAL -> 0xFF0F766E
            else -> themeId.accentHex
        }

    val effectiveCyan: Long get() = customAccentHex ?: themeId.cyanHex
    val effectiveSoft: Long get() = themeId.softHex
    val effectiveTextDark: Long get() = customTextHex ?: 0xFF0F172A
    val effectiveTextMuted: Long get() = 0xFF475569
    val activePageCount: Int
        get() = if (pageMode == PageMode.SINGLE_PAGE) 1 else maxOf(1, pageCount, (elements.maxOfOrNull { it.pageIndex } ?: 0) + 1)
    val pageAspectRatio: Float
        get() = (pageWidthMm / pageHeightMm).coerceIn(0.45f, 1.4f)
}

@Immutable
data class AtsReport(
    val score: Int,
    val checks: List<AtsCheckItem>
)

@Immutable
data class AtsCheckItem(
    val label: String,
    val passed: Boolean,
    val hint: String
)

object CvAtsChecker {
    fun analyze(doc: CvDocument): AtsReport {
        val visible = doc.elements.filter { it.isVisible }
        val allText = visible.joinToString(" ") { el ->
            el.title + " " + el.subtitle + " " + el.body + " " +
                el.entries.joinToString(" ") { "${it.title} ${it.subtitle} ${it.detail} ${it.pills.joinToString(" ")}" }
        }
        val checks = listOf(
            AtsCheckItem(
                label = "Full Name & Headline",
                passed = visible.any { it.type == ElementType.HEADER_NAME && it.title.isNotBlank() && it.subtitle.isNotBlank() },
                hint = "Include your full name and a clear target role or tagline."
            ),
            AtsCheckItem(
                label = "Phone Number",
                passed = Regex("\\+?\\d[\\d\\s-]{7,}").containsMatchIn(allText),
                hint = "Add at least one active mobile number."
            ),
            AtsCheckItem(
                label = "Email Address",
                passed = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").containsMatchIn(allText),
                hint = "Include a professional email address."
            ),
            AtsCheckItem(
                label = "Objective / Summary",
                passed = visible.any { (it.type == ElementType.OBJECTIVE || it.type == ElementType.SUMMARY) && it.body.length >= 40 },
                hint = "Write a concise 2-4 line career objective or profile summary."
            ),
            AtsCheckItem(
                label = "Education Details",
                passed = visible.any { it.type == ElementType.EDUCATION && it.entries.any { e -> e.title.isNotBlank() } },
                hint = "List your degree, institution, year, and GPA/result."
            ),
            AtsCheckItem(
                label = "Skills Listed",
                passed = visible.any { (it.type == ElementType.TECH_SKILLS || it.type == ElementType.SOFT_SKILLS) && it.entries.isNotEmpty() },
                hint = "Add relevant technical and soft skills for keyword matching."
            ),
            AtsCheckItem(
                label = "Projects / Certificates",
                passed = visible.any { (it.type == ElementType.PROJECTS || it.type == ElementType.CERTIFICATIONS) && it.entries.any { e -> e.title.isNotBlank() } },
                hint = "Showcase practical projects or verified certifications."
            ),
            AtsCheckItem(
                label = "Declaration & Signature",
                passed = visible.any { it.type == ElementType.DECLARATION && it.body.isNotBlank() },
                hint = "Include a declaration line for formal/local applications."
            )
        )
        val passedCount = checks.count { it.passed }
        val score = ((passedCount.toFloat() / checks.size) * 100f).toInt()
        return AtsReport(score = score, checks = checks)
    }
}
