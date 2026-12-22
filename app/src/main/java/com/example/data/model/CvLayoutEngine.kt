package com.example.data.model

/**
 * Deterministic layout engine supporting all 24 formats from the original HTML
 * (14 core formats + 10 ZIP collection formats) across both Single-Page and Multi-Page modes.
 */
object CvLayoutEngine {

    fun applyTemplate(
        doc: CvDocument,
        templateId: CvTemplateId,
        pageMode: PageMode
    ): CvDocument {
        val structured = doc.elements.filter { !isCustomFreeform(it) }.map { it.copy(isVisible = true) }
        val custom = doc.elements.filter { isCustomFreeform(it) }

        val updatedStructured = when (pageMode) {
            PageMode.SINGLE_PAGE -> layoutSinglePage(structured, templateId)
            PageMode.MULTI_PAGE -> layoutMultiPage(structured, templateId)
        }

        val updatedCustom = if (pageMode == PageMode.SINGLE_PAGE) {
            custom.map { it.copy(pageIndex = 0) }
        } else custom

        val finalPageCount = if (pageMode == PageMode.SINGLE_PAGE) 1 else maxOf(2, (updatedStructured + updatedCustom).maxOfOrNull { it.pageIndex }?.plus(1) ?: 2)

        return doc.copy(
            templateId = templateId,
            pageMode = pageMode,
            pageCount = finalPageCount,
            elements = updatedStructured + updatedCustom
        )
    }

    private fun isCustomFreeform(el: CvElement): Boolean =
        el.type == ElementType.TEXT_BOX ||
            el.type == ElementType.SHAPE ||
            el.type == ElementType.IMAGE ||
            el.type == ElementType.CHART ||
            el.type == ElementType.DIVIDER

    private fun layoutSinglePage(
        elements: List<CvElement>,
        templateId: CvTemplateId
    ): List<CvElement> {
        return when (templateId) {
            CvTemplateId.SIDEBAR_LEFT,
            CvTemplateId.CORPORATE_BANNER,
            CvTemplateId.RIBBON,
            CvTemplateId.BENTO_CARDS,
            CvTemplateId.TIMELINE_PRO,
            CvTemplateId.GLASS_GRADIENT,
            CvTemplateId.L_FRAME,
            CvTemplateId.Z01_BLUE,
            CvTemplateId.Z04_NAVY,
            CvTemplateId.Z05_CREATIVE,
            CvTemplateId.Z08_STUDENT,
            CvTemplateId.Z09_TEAL -> layoutTwoColumnSingle(elements, sidebarOnRight = false, sideW = 0.318f)

            CvTemplateId.Z10_COMPACT -> layoutTwoColumnSingle(elements, sidebarOnRight = false, sideW = 0.285f)

            CvTemplateId.SIDEBAR_RIGHT -> layoutTwoColumnSingle(elements, sidebarOnRight = true, sideW = 0.318f)

            CvTemplateId.TOP_BAND -> layoutTopBandSingle(elements)

            CvTemplateId.CLASSIC_ACADEMIC,
            CvTemplateId.SWISS,
            CvTemplateId.ELEGANT_SERIF,
            CvTemplateId.ATS_CLEAN,
            CvTemplateId.BD_BIODATA,
            CvTemplateId.Z02_CLASSIC,
            CvTemplateId.Z03_MINIMAL,
            CvTemplateId.Z06_SERIF,
            CvTemplateId.Z07_ATS -> layoutOneColumnSingle(elements, templateId)
        }
    }

    private fun layoutTwoColumnSingle(
        elements: List<CvElement>,
        sidebarOnRight: Boolean,
        sideW: Float
    ): List<CvElement> {
        val gap = 0.020f
        val mainW = 1.0f - sideW - gap
        val sideX = if (sidebarOnRight) mainW + gap else 0.0f
        val mainX = if (sidebarOnRight) 0.0f else sideW + gap
        val sidePad = 0.018f
        val sideInnerW = sideW - sidePad * 2f

        val sidebarWeights = listOf(
            ElementType.PHOTO to 0.132f,
            ElementType.BADGE to 0.030f,
            ElementType.CONTACT to 0.168f,
            ElementType.ADDRESS to 0.106f,
            ElementType.PROFILES to 0.110f,
            ElementType.LANGUAGES to 0.112f,
            ElementType.SOFT_SKILLS to 0.110f,
            ElementType.PERSONAL_INFO to 0.138f
        )

        val mainWeights = listOf(
            ElementType.HEADER_NAME to 0.072f,
            ElementType.OBJECTIVE to 0.088f,
            ElementType.SUMMARY to 0.102f,
            ElementType.EDUCATION to 0.110f,
            ElementType.CERTIFICATIONS to 0.128f,
            ElementType.TECH_SKILLS to 0.138f,
            ElementType.PROJECTS to 0.200f,
            ElementType.DECLARATION to 0.086f
        )

        val mapped = mutableListOf<CvElement>()
        val usedIds = mutableSetOf<String>()

        val sideItems = sidebarWeights.mapNotNull { (t, w) ->
            elements.firstOrNull { it.type == t && it.id !in usedIds }?.let {
                usedIds.add(it.id)
                it to w
            }
        } + elements.filter { it.isSidebarSlot && it.id !in usedIds }.map {
            usedIds.add(it.id)
            it to 0.10f
        }

        val sideStart = 0.018f
        val sideEnd = 0.984f
        val sideGap = 0.010f
        val sideAvail = (sideEnd - sideStart - sideGap * (sideItems.size - 1).coerceAtLeast(0)).coerceAtLeast(0.2f)
        val sideTotalW = sideItems.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
        var sy = sideStart
        sideItems.forEach { (el, w) ->
            val h = (w / sideTotalW) * sideAvail
            mapped += el.copy(
                pageIndex = 0,
                x = sideX + sidePad,
                y = sy,
                width = sideInnerW,
                height = h,
                rotationDeg = 0f,
                isSidebarSlot = true
            )
            sy += h + sideGap
        }

        val mainItems = mainWeights.mapNotNull { (t, w) ->
            elements.firstOrNull { it.type == t && it.id !in usedIds }?.let {
                usedIds.add(it.id)
                it to w
            }
        } + elements.filter { it.id !in usedIds }.map {
            usedIds.add(it.id)
            it to 0.10f
        }

        val mainStart = 0.014f
        val mainEnd = 0.988f
        val mainGap = 0.009f
        val mainAvail = (mainEnd - mainStart - mainGap * (mainItems.size - 1).coerceAtLeast(0)).coerceAtLeast(0.2f)
        val mainTotalW = mainItems.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
        var my = mainStart
        mainItems.forEach { (el, w) ->
            val h = (w / mainTotalW) * mainAvail
            mapped += el.copy(
                pageIndex = 0,
                x = mainX,
                y = my,
                width = mainW,
                height = h,
                rotationDeg = 0f,
                isSidebarSlot = false
            )
            my += h + mainGap
        }

        return mapped
    }

    private fun layoutTopBandSingle(elements: List<CvElement>): List<CvElement> {
        val mapped = mutableListOf<CvElement>()
        val byType = elements.groupBy { it.type }
        val used = mutableSetOf<String>()
        fun take(type: ElementType): CvElement? = byType[type]?.firstOrNull { it.id !in used }?.also { used.add(it.id) }

        take(ElementType.PHOTO)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.025f, y = 0.018f, width = 0.145f, height = 0.112f, isSidebarSlot = true, rotationDeg = 0f)
        }
        take(ElementType.HEADER_NAME)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.188f, y = 0.024f, width = 0.56f, height = 0.078f, isSidebarSlot = true, rotationDeg = 0f)
        }
        take(ElementType.BADGE)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.77f, y = 0.036f, width = 0.205f, height = 0.038f, isSidebarSlot = true, rotationDeg = 0f)
        }
        take(ElementType.CONTACT)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.188f, y = 0.102f, width = 0.79f, height = 0.044f, isSidebarSlot = true, rotationDeg = 0f)
        }
        take(ElementType.ADDRESS)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.162f, width = 0.47f, height = 0.082f, isSidebarSlot = false, rotationDeg = 0f)
        }
        take(ElementType.PROFILES)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.512f, y = 0.162f, width = 0.47f, height = 0.082f, isSidebarSlot = false, rotationDeg = 0f)
        }

        val leftTypes = listOf(
            ElementType.OBJECTIVE to 0.095f,
            ElementType.EDUCATION to 0.125f,
            ElementType.LANGUAGES to 0.105f,
            ElementType.SOFT_SKILLS to 0.115f,
            ElementType.PERSONAL_INFO to 0.130f
        )
        val rightTypes = listOf(
            ElementType.SUMMARY to 0.100f,
            ElementType.CERTIFICATIONS to 0.135f,
            ElementType.TECH_SKILLS to 0.135f,
            ElementType.PROJECTS to 0.210f
        )

        val bodyTop = 0.256f
        val bodyBottom = 0.892f
        val gap = 0.010f

        val leftList = leftTypes.mapNotNull { (t, w) -> take(t)?.let { it to w } }
        val leftTotal = leftList.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
        val leftAvail = bodyBottom - bodyTop - gap * (leftList.size - 1).coerceAtLeast(0)
        var ly = bodyTop
        leftList.forEach { (el, w) ->
            val h = (w / leftTotal) * leftAvail
            mapped += el.copy(pageIndex = 0, x = 0.018f, y = ly, width = 0.472f, height = h, isSidebarSlot = false, rotationDeg = 0f)
            ly += h + gap
        }

        val rightList = rightTypes.mapNotNull { (t, w) -> take(t)?.let { it to w } }
        val rightTotal = rightList.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
        val rightAvail = bodyBottom - bodyTop - gap * (rightList.size - 1).coerceAtLeast(0)
        var ry = bodyTop
        rightList.forEach { (el, w) ->
            val h = (w / rightTotal) * rightAvail
            mapped += el.copy(pageIndex = 0, x = 0.510f, y = ry, width = 0.472f, height = h, isSidebarSlot = false, rotationDeg = 0f)
            ry += h + gap
        }

        take(ElementType.DECLARATION)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.902f, width = 0.964f, height = 0.086f, isSidebarSlot = false, rotationDeg = 0f)
        }

        elements.filter { it.id !in used }.forEach { el ->
            mapped += el.copy(pageIndex = 0, x = 0.02f, y = 0.88f, width = 0.96f, height = 0.08f, isSidebarSlot = false, rotationDeg = 0f)
        }
        return mapped
    }

    private fun layoutOneColumnSingle(
        elements: List<CvElement>,
        templateId: CvTemplateId
    ): List<CvElement> {
        val mapped = mutableListOf<CvElement>()
        val used = mutableSetOf<String>()
        val byType = elements.groupBy { it.type }
        fun take(type: ElementType): CvElement? = byType[type]?.firstOrNull { it.id !in used }?.also { used.add(it.id) }

        val showPhoto = templateId !in listOf(CvTemplateId.ATS_CLEAN, CvTemplateId.Z03_MINIMAL, CvTemplateId.Z07_ATS)
        if (showPhoto) {
            take(ElementType.HEADER_NAME)?.let {
                mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.014f, width = 0.77f, height = 0.072f, isSidebarSlot = false, rotationDeg = 0f)
            }
            take(ElementType.PHOTO)?.let {
                mapped += it.copy(pageIndex = 0, x = 0.815f, y = 0.012f, width = 0.165f, height = 0.095f, isSidebarSlot = false, rotationDeg = 0f)
            }
            take(ElementType.BADGE)?.let {
                mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.086f, width = 0.24f, height = 0.024f, isSidebarSlot = false, rotationDeg = 0f)
            }
        } else {
            take(ElementType.HEADER_NAME)?.let {
                mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.014f, width = 0.964f, height = 0.068f, isSidebarSlot = false, rotationDeg = 0f)
            }
            take(ElementType.PHOTO)?.let {
                mapped += it.copy(pageIndex = 0, x = 0.84f, y = 0.010f, width = 0.14f, height = 0.080f, isSidebarSlot = false, isVisible = false)
            }
            take(ElementType.BADGE)?.let {
                mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.082f, width = 0.24f, height = 0.022f, isSidebarSlot = false, rotationDeg = 0f)
            }
        }

        take(ElementType.CONTACT)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.114f, width = 0.345f, height = 0.086f, isSidebarSlot = false, rotationDeg = 0f)
        }
        take(ElementType.ADDRESS)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.378f, y = 0.114f, width = 0.30f, height = 0.086f, isSidebarSlot = false, rotationDeg = 0f)
        }
        take(ElementType.PROFILES)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.692f, y = 0.114f, width = 0.29f, height = 0.086f, isSidebarSlot = false, rotationDeg = 0f)
        }

        val fullRows = listOf(
            ElementType.OBJECTIVE to 0.072f,
            ElementType.SUMMARY to 0.082f,
            ElementType.EDUCATION to 0.098f,
            ElementType.CERTIFICATIONS to 0.105f,
            ElementType.TECH_SKILLS to 0.105f,
            ElementType.PROJECTS to 0.165f
        )

        val rowStart = 0.210f
        val rowEnd = 0.790f
        val rowGap = 0.008f
        val rowList = fullRows.mapNotNull { (t, w) -> take(t)?.let { it to w } }
        val rowTotal = rowList.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
        val rowAvail = rowEnd - rowStart - rowGap * (rowList.size - 1).coerceAtLeast(0)
        var ry = rowStart
        rowList.forEach { (el, w) ->
            val h = (w / rowTotal) * rowAvail
            mapped += el.copy(pageIndex = 0, x = 0.018f, y = ry, width = 0.964f, height = h, isSidebarSlot = false, rotationDeg = 0f)
            ry += h + rowGap
        }

        take(ElementType.LANGUAGES)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.800f, width = 0.305f, height = 0.106f, isSidebarSlot = false, rotationDeg = 0f)
        }
        take(ElementType.SOFT_SKILLS)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.338f, y = 0.800f, width = 0.305f, height = 0.106f, isSidebarSlot = false, rotationDeg = 0f)
        }
        take(ElementType.PERSONAL_INFO)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.658f, y = 0.800f, width = 0.324f, height = 0.106f, isSidebarSlot = false, rotationDeg = 0f)
        }
        take(ElementType.DECLARATION)?.let {
            mapped += it.copy(pageIndex = 0, x = 0.018f, y = 0.914f, width = 0.964f, height = 0.076f, isSidebarSlot = false, rotationDeg = 0f)
        }

        return mapped + elements.filter { it.id !in used }.map {
            it.copy(pageIndex = 0, x = 0.02f, y = 0.88f, width = 0.96f, height = 0.08f, isSidebarSlot = false)
        }
    }

    private fun layoutMultiPage(
        elements: List<CvElement>,
        templateId: CvTemplateId
    ): List<CvElement> {
        val sidebarOnRight = templateId == CvTemplateId.SIDEBAR_RIGHT
        val sideW = if (templateId == CvTemplateId.Z10_COMPACT) 0.295f else 0.330f
        val gap = 0.022f
        val mainW = 1.0f - sideW - gap
        val sideX = if (sidebarOnRight) mainW + gap else 0.0f
        val mainX = if (sidebarOnRight) 0.0f else sideW + gap
        val sidePad = 0.022f
        val sideInnerW = sideW - sidePad * 2f

        val used = mutableSetOf<String>()
        val byType = elements.groupBy { it.type }
        fun take(type: ElementType): CvElement? = byType[type]?.firstOrNull { it.id !in used }?.also { used.add(it.id) }

        val mapped = mutableListOf<CvElement>()

        val p1Side = listOf(
            ElementType.PHOTO to 0.180f,
            ElementType.BADGE to 0.042f,
            ElementType.CONTACT to 0.240f,
            ElementType.ADDRESS to 0.175f,
            ElementType.PROFILES to 0.185f
        )
        var sy = 0.030f
        p1Side.forEach { (t, h) ->
            take(t)?.let {
                mapped += it.copy(pageIndex = 0, x = sideX + sidePad, y = sy, width = sideInnerW, height = h, isSidebarSlot = true, rotationDeg = 0f)
                sy += h + 0.028f
            }
        }

        val p1Main = listOf(
            ElementType.HEADER_NAME to 0.105f,
            ElementType.OBJECTIVE to 0.165f,
            ElementType.SUMMARY to 0.185f,
            ElementType.EDUCATION to 0.205f,
            ElementType.CERTIFICATIONS to 0.220f
        )
        var my = 0.026f
        p1Main.forEach { (t, h) ->
            take(t)?.let {
                mapped += it.copy(pageIndex = 0, x = mainX, y = my, width = mainW, height = h, isSidebarSlot = false, rotationDeg = 0f)
                my += h + 0.016f
            }
        }

        val p2Side = listOf(
            ElementType.LANGUAGES to 0.240f,
            ElementType.SOFT_SKILLS to 0.245f,
            ElementType.PERSONAL_INFO to 0.300f
        )
        var s2y = 0.035f
        p2Side.forEach { (t, h) ->
            take(t)?.let {
                mapped += it.copy(pageIndex = 1, x = sideX + sidePad, y = s2y, width = sideInnerW, height = h, isSidebarSlot = true, rotationDeg = 0f)
                s2y += h + 0.035f
            }
        }

        val p2Main = listOf(
            ElementType.TECH_SKILLS to 0.275f,
            ElementType.PROJECTS to 0.455f,
            ElementType.DECLARATION to 0.175f
        )
        var m2y = 0.028f
        p2Main.forEach { (t, h) ->
            take(t)?.let {
                mapped += it.copy(pageIndex = 1, x = mainX, y = m2y, width = mainW, height = h, isSidebarSlot = false, rotationDeg = 0f)
                m2y += h + 0.020f
            }
        }

        elements.filter { it.id !in used }.forEach { el ->
            mapped += el.copy(pageIndex = el.pageIndex.coerceIn(0, 1))
        }

        return mapped
    }
}
