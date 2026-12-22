package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.CvDocument
import com.example.data.model.CvElement
import com.example.data.model.CvFontId
import com.example.data.model.CvTemplateId
import com.example.data.model.ElementType
import com.example.data.model.FreehandTool
import com.example.data.model.PageMode
import com.example.data.model.PhotoShape
import com.example.data.model.ShapeKind
import com.example.data.model.TextAlignMode
import com.example.data.storage.ImageStorage
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object CvPdfRenderer {

    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842
    private const val MM_TO_PT = 72f / 25.4f

    data class FontPair(val body: Typeface, val head: Typeface)

    private val typefaceCache = mutableMapOf<Int, Typeface>()

    fun pageWidthPt(doc: CvDocument): Int = (doc.pageWidthMm.coerceIn(50f, 600f) * MM_TO_PT).roundToInt()
    fun pageHeightPt(doc: CvDocument): Int = (doc.pageHeightMm.coerceIn(50f, 800f) * MM_TO_PT).roundToInt()

    fun resolveFonts(context: Context, fontId: CvFontId): FontPair {
        fun get(resId: Int): Typeface = typefaceCache.getOrPut(resId) {
            runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.SANS_SERIF
        }
        return when (fontId) {
            CvFontId.INTER -> FontPair(get(R.font.inter), get(R.font.plus_jakarta_sans))
            CvFontId.POPPINS -> FontPair(get(R.font.poppins), get(R.font.poppins))
            CvFontId.JAKARTA -> FontPair(get(R.font.plus_jakarta_sans), get(R.font.plus_jakarta_sans))
            CvFontId.HIND -> FontPair(get(R.font.hind_siliguri), get(R.font.hind_siliguri))
            CvFontId.SERIF_BN -> FontPair(get(R.font.noto_serif_bengali), get(R.font.noto_serif_bengali))
        }
    }

    fun exportPdfToFile(context: Context, doc: CvDocument, outFile: File): File {
        val pdf = PdfDocument()
        val pw = pageWidthPt(doc)
        val ph = pageHeightPt(doc)
        val pageCount = doc.activePageCount
        val photoBmp = ImageStorage.loadBitmapFromPath(doc.photoPath)
        val sigBmp = ImageStorage.loadBitmapFromPath(doc.signaturePath)
        val elementImages = loadElementImages(doc)
        try {
            for (p in 0 until pageCount) {
                val info = PdfDocument.PageInfo.Builder(pw, ph, p + 1).create()
                val page = pdf.startPage(info)
                renderPage(context, page.canvas, doc, p, pw.toFloat(), ph.toFloat(), photoBmp, sigBmp, elementImages, false)
                pdf.finishPage(page)
            }
            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return outFile
    }

    fun exportPdfToStream(context: Context, doc: CvDocument, out: FileOutputStream) {
        val pdf = PdfDocument()
        val pw = pageWidthPt(doc)
        val ph = pageHeightPt(doc)
        val pageCount = doc.activePageCount
        val photoBmp = ImageStorage.loadBitmapFromPath(doc.photoPath)
        val sigBmp = ImageStorage.loadBitmapFromPath(doc.signaturePath)
        val elementImages = loadElementImages(doc)
        try {
            for (p in 0 until pageCount) {
                val info = PdfDocument.PageInfo.Builder(pw, ph, p + 1).create()
                val page = pdf.startPage(info)
                renderPage(context, page.canvas, doc, p, pw.toFloat(), ph.toFloat(), photoBmp, sigBmp, elementImages, false)
                pdf.finishPage(page)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    fun exportPageBitmap(
        context: Context,
        doc: CvDocument,
        pageIndex: Int,
        longEdgePx: Int = 2200
    ): Bitmap {
        val ratio = doc.pageAspectRatio
        val (w, h) = if (ratio <= 1f) (longEdgePx * ratio).roundToInt() to longEdgePx else longEdgePx to (longEdgePx / ratio).roundToInt()
        val bmp = Bitmap.createBitmap(max(100, w), max(100, h), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        renderPage(
            context = context,
            canvas = canvas,
            doc = doc,
            pageIndex = pageIndex,
            pageW = bmp.width.toFloat(),
            pageH = bmp.height.toFloat(),
            photoBmp = ImageStorage.loadBitmapFromPath(doc.photoPath),
            sigBmp = ImageStorage.loadBitmapFromPath(doc.signaturePath),
            elementImages = loadElementImages(doc),
            showMarginGuide = false
        )
        return bmp
    }

    fun exportPlainText(doc: CvDocument): String = buildString {
        doc.elements.filter { it.isVisible }.sortedWith(compareBy({ it.pageIndex }, { it.y }, { it.x })).forEach { el ->
            if (el.title.isNotBlank()) appendLine(el.title.uppercase())
            if (el.subtitle.isNotBlank()) appendLine(el.subtitle)
            if (el.body.isNotBlank()) appendLine(el.body)
            el.entries.forEach { e ->
                val line = listOf(e.title, e.date, e.subtitle, e.detail, e.pills.joinToString(", "))
                    .filter { it.isNotBlank() }
                    .joinToString(" | ")
                if (line.isNotBlank()) appendLine("• $line")
            }
            appendLine()
        }
    }.trim()

    fun exportWordDocHtml(doc: CvDocument): String {
        val primaryHex = String.format("#%06X", (0xFFFFFF and doc.effectivePrimary.toInt()))
        val accentHex = String.format("#%06X", (0xFFFFFF and doc.effectiveAccent.toInt()))
        val esc: (String) -> String = { s ->
            s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>")
        }
        return buildString {
            append("""<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:w="urn:schemas-microsoft-com:office:word"><head><meta charset="utf-8"><title>${esc(doc.title)}</title>""")
            append("""<style>body{font-family:Arial,'Hind Siliguri',sans-serif;color:#0f172a;margin:18px;}h1{color:$primaryHex;margin-bottom:2px;}h2{color:$primaryHex;border-bottom:1.5px solid $accentHex;padding-bottom:3px;font-size:14px;text-transform:uppercase;margin-top:14px;}.sub{color:$accentHex;font-weight:bold;margin-top:0;}.item{margin:6px 0;}.meta{color:#475569;font-size:12px;}</style></head><body>""")
            doc.elements.filter { it.isVisible }.sortedWith(compareBy({ it.pageIndex }, { it.isSidebarSlot }, { it.y })).forEach { el ->
                when (el.type) {
                    ElementType.HEADER_NAME -> {
                        append("<h1>${esc(el.title)}</h1>")
                        if (el.subtitle.isNotBlank()) append("<p class='sub'>${esc(el.subtitle)}</p>")
                    }
                    ElementType.PHOTO, ElementType.DIVIDER, ElementType.SHAPE -> Unit
                    else -> {
                        if (el.title.isNotBlank()) append("<h2>${esc(el.title)}</h2>")
                        if (el.body.isNotBlank()) append("<p>${esc(el.body)}</p>")
                        el.entries.forEach { e ->
                            append("<div class='item'><b>${esc(e.title)}</b>")
                            if (e.date.isNotBlank()) append(" <span class='meta'>(${esc(e.date)})</span>")
                            if (e.subtitle.isNotBlank()) append("<br><span>${esc(e.subtitle)}</span>")
                            if (e.detail.isNotBlank()) append("<br><span class='meta'>${esc(e.detail)}</span>")
                            if (e.pills.isNotEmpty()) append("<br><span class='meta'>${esc(e.pills.joinToString(" • "))}</span>")
                            append("</div>")
                        }
                    }
                }
            }
            append("</body></html>")
        }
    }

    fun printDocument(context: Context, doc: CvDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = doc.title.ifBlank { "CV Studio" }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(doc.activePageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        exportPdfToStream(context, doc, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun loadElementImages(doc: CvDocument): Map<String, Bitmap> {
        val map = mutableMapOf<String, Bitmap>()
        doc.elements.forEach { el ->
            if (!el.imagePath.isNullOrBlank()) {
                ImageStorage.loadBitmapFromPath(el.imagePath)?.let { map[el.id] = it }
            }
        }
        return map
    }

    fun printableRect(doc: CvDocument, pageW: Float, pageH: Float): RectF {
        val unitScale = pageW / pageWidthPt(doc).toFloat().coerceAtLeast(1f)
        val m = (doc.marginMm.coerceIn(0f, 16f) * MM_TO_PT) * unitScale
        return RectF(m, m, pageW - m, pageH - m)
    }

    fun renderPage(
        context: Context,
        canvas: Canvas,
        doc: CvDocument,
        pageIndex: Int,
        pageW: Float,
        pageH: Float,
        photoBmp: Bitmap?,
        sigBmp: Bitmap?,
        elementImages: Map<String, Bitmap>,
        showMarginGuide: Boolean
    ) {
        val unitScale = pageW / pageWidthPt(doc).toFloat().coerceAtLeast(1f)
        val box = printableRect(doc, pageW, pageH)
        val fonts = resolveFonts(context, doc.fontId)

        canvas.drawColor(Color.WHITE)
        renderTemplateBackground(canvas, doc, box, unitScale)

        if (doc.showWatermark && doc.watermarkText.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(18, 15, 23, 42)
                textSize = 48f * unitScale
                typeface = Typeface.create(fonts.head, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.rotate(-32f, pageW / 2f, pageH / 2f)
            canvas.drawText(doc.watermarkText.uppercase(), pageW / 2f, pageH / 2f, wmPaint)
            canvas.restore()
        }

        if (showMarginGuide) {
            val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(95, 6, 182, 212)
                style = Paint.Style.STROKE
                strokeWidth = 0.9f * unitScale
                pathEffect = DashPathEffect(floatArrayOf(4f * unitScale, 3f * unitScale), 0f)
            }
            canvas.drawRect(box, guidePaint)
        }

        val pageElements = doc.elements
            .filter { it.isVisible && (doc.pageMode == PageMode.SINGLE_PAGE || it.pageIndex == pageIndex) }
            .sortedBy { it.zIndex }

        pageElements.forEach { el ->
            val elRect = RectF(
                box.left + el.x * box.width(),
                box.top + el.y * box.height(),
                box.left + (el.x + el.width) * box.width(),
                box.top + (el.y + el.height) * box.height()
            )
            renderElement(canvas, doc, el, elRect, unitScale, fonts, photoBmp, sigBmp, elementImages[el.id])
        }

        // Render Freehand Drawing Layer (Pen / Marker / Eraser)
        val strokes = doc.freehandStrokes.filter { doc.pageMode == PageMode.SINGLE_PAGE || it.pageIndex == pageIndex }
        if (strokes.isNotEmpty()) {
            val saved = canvas.saveLayer(0f, 0f, pageW, pageH, null)
            strokes.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    val path = Path().apply {
                        val first = stroke.points.first()
                        moveTo(first.x * pageW, first.y * pageH)
                        for (i in 1 until stroke.points.size) {
                            val pt = stroke.points[i]
                            lineTo(pt.x * pageW, pt.y * pageH)
                        }
                    }
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                        when (stroke.tool) {
                            FreehandTool.PEN -> {
                                color = stroke.colorHex.toInt()
                                strokeWidth = stroke.sizePt * unitScale
                            }
                            FreehandTool.MARKER -> {
                                color = stroke.colorHex.toInt()
                                alpha = 95
                                strokeWidth = stroke.sizePt * 3.5f * unitScale
                            }
                            FreehandTool.ERASER -> {
                                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                                strokeWidth = stroke.sizePt * 4.5f * unitScale
                            }
                        }
                    }
                    canvas.drawPath(path, p)
                }
            }
            canvas.restoreToCount(saved)
        }
    }

    private fun renderTemplateBackground(
        canvas: Canvas,
        doc: CvDocument,
        box: RectF,
        unitScale: Float
    ) {
        val primary = doc.effectivePrimary.toInt()
        val primaryDeep = doc.effectivePrimaryDeep.toInt()
        val accent = doc.effectiveAccent.toInt()
        val cyan = doc.effectiveCyan.toInt()
        val soft = doc.effectiveSoft.toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (doc.templateId) {
            CvTemplateId.SIDEBAR_LEFT,
            CvTemplateId.CORPORATE_BANNER,
            CvTemplateId.TIMELINE_PRO,
            CvTemplateId.Z01_BLUE,
            CvTemplateId.Z04_NAVY,
            CvTemplateId.Z08_STUDENT,
            CvTemplateId.Z09_TEAL -> {
                val sideW = box.width() * 0.318f
                paint.shader = LinearGradient(box.left, box.top, box.left, box.bottom, primary, primaryDeep, Shader.TileMode.CLAMP)
                canvas.drawRect(box.left, box.top, box.left + sideW, box.bottom, paint)
                paint.shader = null
                paint.color = cyan
                canvas.drawRect(box.left + sideW - 2.2f * unitScale, box.top, box.left + sideW, box.bottom, paint)
            }

            CvTemplateId.Z10_COMPACT -> {
                val sideW = box.width() * 0.285f
                paint.shader = LinearGradient(box.left, box.top, box.left, box.bottom, primary, primaryDeep, Shader.TileMode.CLAMP)
                canvas.drawRect(box.left, box.top, box.left + sideW, box.bottom, paint)
                paint.shader = null
            }

            CvTemplateId.GLASS_GRADIENT, CvTemplateId.Z05_CREATIVE -> {
                val sideW = box.width() * 0.318f
                paint.shader = LinearGradient(box.left, box.top, box.left + sideW, box.bottom, primary, accent, Shader.TileMode.CLAMP)
                canvas.drawRect(box.left, box.top, box.left + sideW, box.bottom, paint)
                paint.shader = null
            }

            CvTemplateId.L_FRAME -> {
                val sideW = box.width() * 0.318f
                paint.shader = LinearGradient(box.left, box.top, box.left, box.bottom, primary, primaryDeep, Shader.TileMode.CLAMP)
                canvas.drawRect(box.left, box.top, box.left + sideW, box.bottom, paint)
                paint.shader = null
                paint.color = primary
                canvas.drawRect(box.left, box.top, box.right, box.top + 8f * unitScale, paint)
            }

            CvTemplateId.RIBBON -> {
                val sideW = box.width() * 0.318f
                paint.color = primary
                canvas.drawRect(box.left, box.top, box.left + 8f * unitScale, box.bottom, paint)
                paint.color = Color.parseColor("#E2E8F0")
                paint.strokeWidth = 0.8f * unitScale
                canvas.drawLine(box.left + sideW, box.top, box.left + sideW, box.bottom, paint)
            }

            CvTemplateId.SIDEBAR_RIGHT -> {
                val sideW = box.width() * 0.318f
                val sideLeft = box.right - sideW
                paint.color = soft
                canvas.drawRect(sideLeft, box.top, box.right, box.bottom, paint)
                paint.color = accent
                canvas.drawRect(sideLeft, box.top, sideLeft + 2.5f * unitScale, box.bottom, paint)
            }

            CvTemplateId.TOP_BAND -> {
                val bandH = box.height() * 0.150f
                paint.shader = LinearGradient(box.left, box.top, box.right, box.top + bandH, primary, primaryDeep, Shader.TileMode.CLAMP)
                canvas.drawRect(box.left, box.top, box.right, box.top + bandH, paint)
                paint.shader = null
                paint.color = cyan
                canvas.drawRect(box.left, box.top + bandH - 2.5f * unitScale, box.right, box.top + bandH, paint)
            }

            CvTemplateId.BENTO_CARDS -> {
                paint.color = Color.parseColor("#F1F5F9")
                canvas.drawRect(box, paint)
                val sideW = box.width() * 0.318f
                paint.color = Color.WHITE
                canvas.drawRoundRect(
                    RectF(box.left + 3f * unitScale, box.top + 3f * unitScale, box.left + sideW - 2f * unitScale, box.bottom - 3f * unitScale),
                    8f * unitScale, 8f * unitScale, paint
                )
            }

            CvTemplateId.ELEGANT_SERIF, CvTemplateId.Z06_SERIF -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.4f * unitScale
                paint.color = primary
                canvas.drawRect(box, paint)
                paint.strokeWidth = 0.5f * unitScale
                canvas.drawRect(RectF(box.left + 3f * unitScale, box.top + 3f * unitScale, box.right - 3f * unitScale, box.bottom - 3f * unitScale), paint)
            }

            CvTemplateId.SWISS -> {
                paint.color = primary
                canvas.drawRect(box.left, box.top, box.right, box.top + 4f * unitScale, paint)
                paint.color = Color.parseColor("#0F172A")
                paint.strokeWidth = 1.2f * unitScale
                canvas.drawLine(box.left, box.top + box.height() * 0.205f, box.right, box.top + box.height() * 0.205f, paint)
            }

            CvTemplateId.CLASSIC_ACADEMIC, CvTemplateId.BD_BIODATA -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.1f * unitScale
                paint.color = Color.parseColor("#475569")
                canvas.drawRect(box, paint)
            }

            CvTemplateId.Z02_CLASSIC, CvTemplateId.Z03_MINIMAL, CvTemplateId.ATS_CLEAN, CvTemplateId.Z07_ATS -> {
                paint.color = Color.parseColor("#CBD5E1")
                paint.strokeWidth = 0.9f * unitScale
                canvas.drawLine(box.left, box.top + box.height() * 0.202f, box.right, box.top + box.height() * 0.202f, paint)
            }
        }
    }

    private fun isDarkSlot(doc: CvDocument, el: CvElement): Boolean {
        if (el.bgColorHex != null) {
            val c = el.bgColorHex.toInt()
            val lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c))
            return lum < 130
        }
        return el.isSidebarSlot && doc.templateId.hasDarkSidebar && doc.templateId != CvTemplateId.BENTO_CARDS && doc.templateId != CvTemplateId.RIBBON
    }

    fun renderElement(
        canvas: Canvas,
        doc: CvDocument,
        el: CvElement,
        rect: RectF,
        unitScale: Float,
        fonts: FontPair,
        photoBmp: Bitmap?,
        sigBmp: Bitmap?,
        customImgBmp: Bitmap?
    ) {
        if (rect.width() <= 2f || rect.height() <= 2f) return

        canvas.save()
        if (el.rotationDeg != 0f) canvas.rotate(el.rotationDeg, rect.centerX(), rect.centerY())

        val dark = isDarkSlot(doc, el)
        val primary = if (doc.templateId == CvTemplateId.Z07_ATS) Color.BLACK else doc.effectivePrimary.toInt()
        val accent = (el.accentColorHex ?: if (doc.templateId == CvTemplateId.Z07_ATS) 0xFF000000 else doc.effectiveAccent).toInt()
        val cyan = if (dark) doc.effectiveCyan.toInt() else accent
        val soft = doc.effectiveSoft.toInt()
        val textMain = (el.textColorHex ?: if (dark) 0xFFF8FAFC else doc.effectiveTextDark).toInt()
        val textMuted = if (dark) Color.parseColor("#CBD5E1") else doc.effectiveTextMuted.toInt()
        val scale = unitScale * doc.fontScale * el.elementFontScale

        val isHeroBanner = el.type == ElementType.HEADER_NAME &&
            doc.templateId in listOf(CvTemplateId.CORPORATE_BANNER, CvTemplateId.TIMELINE_PRO, CvTemplateId.Z04_NAVY)

        when {
            el.bgColorHex != null && el.type != ElementType.SHAPE && el.type != ElementType.BADGE -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = el.bgColorHex.toInt() }
                canvas.drawRoundRect(rect, el.cornerRadiusPt * unitScale, el.cornerRadiusPt * unitScale, bgPaint)
            }
            doc.templateId == CvTemplateId.BENTO_CARDS && !el.isSidebarSlot && el.type != ElementType.SHAPE -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawRoundRect(rect, 5f * unitScale, 5f * unitScale, bgPaint)
                val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 0.7f * unitScale
                }
                canvas.drawRoundRect(rect, 5f * unitScale, 5f * unitScale, bPaint)
            }
            isHeroBanner -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = if (doc.templateId == CvTemplateId.TIMELINE_PRO) {
                        LinearGradient(rect.left, rect.top, rect.right, rect.bottom, Color.parseColor("#0F172A"), Color.parseColor("#1E293B"), Shader.TileMode.CLAMP)
                    } else {
                        LinearGradient(rect.left, rect.top, rect.right, rect.bottom, primary, accent, Shader.TileMode.CLAMP)
                    }
                }
                canvas.drawRoundRect(rect, 6f * unitScale, 6f * unitScale, bgPaint)
            }
        }

        if (el.borderWidthPt > 0f && el.borderColorHex != null && el.type != ElementType.SHAPE) {
            val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = el.borderColorHex.toInt(); style = Paint.Style.STROKE; strokeWidth = el.borderWidthPt * unitScale
            }
            canvas.drawRoundRect(rect, el.cornerRadiusPt * unitScale, el.cornerRadiusPt * unitScale, bPaint)
        }

        val pad = when {
            el.type in listOf(ElementType.PHOTO, ElementType.SHAPE, ElementType.IMAGE, ElementType.DIVIDER) -> 0f
            doc.templateId == CvTemplateId.BENTO_CARDS -> 5f * unitScale
            isHeroBanner -> 8f * unitScale
            else -> 2.5f * unitScale
        }
        val inner = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)

        when (el.type) {
            ElementType.PHOTO -> drawPhoto(canvas, inner, doc, photoBmp, unitScale, cyan, accent)
            ElementType.BADGE -> drawBadge(canvas, inner, el, scale, unitScale, fonts, primary, cyan, dark)
            ElementType.HEADER_NAME -> drawHeaderName(canvas, inner, doc, el, scale, unitScale, fonts, primary, cyan, accent, isHeroBanner || doc.templateId == CvTemplateId.TOP_BAND)
            ElementType.CONTACT, ElementType.PROFILES -> drawKeyDetailList(canvas, inner, el, scale, unitScale, fonts, primary, cyan, textMain, dark, false)
            ElementType.ADDRESS, ElementType.OBJECTIVE, ElementType.SUMMARY, ElementType.TEXT_BOX -> drawTextSection(canvas, inner, el, scale, unitScale, fonts, primary, cyan, textMain, textMuted, dark, doc.lineHeightFactor, doc.templateId)
            ElementType.EDUCATION, ElementType.CERTIFICATIONS -> drawTimelineSection(canvas, inner, el, scale, unitScale, fonts, primary, accent, cyan, soft, textMain, textMuted, dark, doc.templateId)
            ElementType.LANGUAGES -> drawLanguagesSection(canvas, inner, el, scale, unitScale, fonts, primary, accent, cyan, textMain, dark)
            ElementType.SOFT_SKILLS -> drawSoftSkillsSection(canvas, inner, el, scale, unitScale, fonts, primary, cyan, textMain, dark)
            ElementType.PERSONAL_INFO -> drawPersonalInfoSection(canvas, inner, el, scale, unitScale, fonts, primary, cyan, textMain, textMuted, dark)
            ElementType.TECH_SKILLS -> drawSkillCardsSection(canvas, inner, el, scale, unitScale, fonts, primary, accent, textMain, doc.templateId)
            ElementType.PROJECTS -> drawProjectsSection(canvas, inner, el, scale, unitScale, fonts, primary, accent, textMuted, doc.templateId)
            ElementType.DECLARATION -> drawDeclarationSection(canvas, inner, el, scale, unitScale, fonts, primary, accent, textMain, textMuted, sigBmp)
            ElementType.SHAPE -> drawShape(canvas, rect, el, accent, primary, unitScale, fonts, scale)
            ElementType.IMAGE -> drawCustomImage(canvas, rect, el, customImgBmp, unitScale)
            ElementType.CHART -> drawChart(canvas, inner, el, scale, unitScale, fonts, primary, accent, cyan, textMuted)
            ElementType.DIVIDER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (el.accentColorHex ?: doc.effectiveAccent).toInt()
                    strokeWidth = max(1f, el.borderWidthPt.takeIf { it > 0f } ?: 1.5f) * unitScale
                }
                canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), p)
            }
        }

        canvas.restore()
    }

    private fun drawPhoto(canvas: Canvas, rect: RectF, doc: CvDocument, photoBmp: Bitmap?, unitScale: Float, cyan: Int, accent: Int) {
        if (doc.photoShape == PhotoShape.HIDDEN) return
        val side = min(rect.width(), rect.height())
        val cx = rect.centerX()
        val cy = rect.centerY()
        val sq = RectF(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
        val ringW = 2.6f * unitScale
        val innerSq = RectF(sq.left + ringW, sq.top + ringW, sq.right - ringW, sq.bottom - ringW)
        val radius = when (doc.photoShape) {
            PhotoShape.CIRCLE -> side / 2f
            PhotoShape.ROUNDED -> side * 0.16f
            PhotoShape.SQUARE -> side * 0.03f
            PhotoShape.HIDDEN -> 0f
        }
        val innerRadius = (radius - ringW).coerceAtLeast(0f)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(sq.left, sq.top, sq.right, sq.bottom, cyan, accent, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(sq, radius, radius, ringPaint)

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(innerSq, innerRadius, innerRadius, Path.Direction.CW) })
        if (photoBmp != null) {
            val sr = photoBmp.width.toFloat() / photoBmp.height.coerceAtLeast(1)
            val dr = innerSq.width() / innerSq.height().coerceAtLeast(1f)
            val srcRect = if (sr > dr) {
                val nw = (photoBmp.height * dr).toInt()
                val left = (photoBmp.width - nw) / 2
                Rect(left, 0, left + nw, photoBmp.height)
            } else {
                val nh = (photoBmp.width / dr).toInt()
                val top = ((photoBmp.height - nh) * 0.25f).toInt().coerceAtLeast(0)
                Rect(0, top, photoBmp.width, (top + nh).coerceAtMost(photoBmp.height))
            }
            canvas.drawBitmap(photoBmp, srcRect, innerSq, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawRect(innerSq, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") })
            val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B") }
            canvas.drawCircle(innerSq.centerX(), innerSq.top + innerSq.height() * 0.37f, innerSq.width() * 0.19f, fg)
            canvas.drawOval(RectF(innerSq.left + innerSq.width() * 0.15f, innerSq.top + innerSq.height() * 0.62f, innerSq.right - innerSq.width() * 0.15f, innerSq.bottom + innerSq.height() * 0.25f), fg)
        }
        canvas.restore()
    }

    private fun drawBadge(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, cyan: Int, dark: Boolean) {
        val text = el.title.ifBlank { return }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) cyan else Color.WHITE
            textSize = (8.0f * scale).coerceIn(5.5f * unitScale, 16f * unitScale)
            typeface = Typeface.create(fonts.head, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pillW = min(rect.width(), tp.measureText(text) + 16f * unitScale)
        val pillH = min(rect.height(), tp.textSize * 1.95f)
        val pr = RectF(rect.centerX() - pillW / 2f, rect.centerY() - pillH / 2f, rect.centerX() + pillW / 2f, rect.centerY() + pillH / 2f)
        canvas.drawRoundRect(pr, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = el.bgColorHex?.toInt() ?: if (dark) Color.argb(46, Color.red(cyan), Color.green(cyan), Color.blue(cyan)) else primary
        })
        if (dark) {
            canvas.drawRoundRect(pr, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, Color.red(cyan), Color.green(cyan), Color.blue(cyan)); style = Paint.Style.STROKE; strokeWidth = 0.8f * unitScale
            })
        }
        canvas.drawText(text, pr.centerX(), pr.centerY() - (tp.descent() + tp.ascent()) / 2f, tp)
    }

    private fun drawHeaderName(
        canvas: Canvas, rect: RectF, doc: CvDocument, el: CvElement, scale: Float, unitScale: Float,
        fonts: FontPair, primary: Int, cyan: Int, accent: Int, isDarkBanner: Boolean
    ) {
        val nameColor = el.textColorHex?.toInt() ?: if (isDarkBanner) Color.WHITE else primary
        val tagColor = if (isDarkBanner) Color.parseColor("#67E8F9") else cyan
        val maxW = max(10, rect.width().toInt())
        var nameSize = 20.5f * scale
        var nameLayout: StaticLayout
        var tagLayout: StaticLayout?

        while (true) {
            val np = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = nameColor; textSize = nameSize; typeface = Typeface.create(fonts.head, Typeface.BOLD)
            }
            nameLayout = buildLayout(el.title, np, maxW, Layout.Alignment.ALIGN_NORMAL, 1.04f)
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tagColor; textSize = nameSize * 0.43f; typeface = Typeface.create(fonts.body, Typeface.BOLD)
            }
            tagLayout = if (el.subtitle.isNotBlank()) buildLayout(el.subtitle, tp, maxW, Layout.Alignment.ALIGN_NORMAL, 1.15f) else null
            if (nameLayout.height + (tagLayout?.height?.plus(3f * unitScale) ?: 0f) <= rect.height() - 4f * unitScale || nameSize <= 9f * unitScale) break
            nameSize *= 0.92f
        }
        val totalH = nameLayout.height + (tagLayout?.height?.plus(2.5f * unitScale) ?: 0f)
        val startY = rect.top + max(0f, (rect.height() - totalH - 4f * unitScale) / 2f)
        canvas.save(); canvas.translate(rect.left, startY); nameLayout.draw(canvas)
        tagLayout?.let { canvas.translate(0f, nameLayout.height + 2.5f * unitScale); it.draw(canvas) }
        canvas.restore()

        if (!isDarkBanner) {
            canvas.drawLine(rect.left, rect.bottom - 1f * unitScale, rect.right, rect.bottom - 1f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1.2f * unitScale })
            canvas.drawLine(rect.left, rect.bottom - 1f * unitScale, rect.left + rect.width() * 0.22f, rect.bottom - 1f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; strokeWidth = 2.0f * unitScale })
        }
    }

    private fun drawSectionHeader(
        canvas: Canvas, rect: RectF, title: String, scale: Float, unitScale: Float,
        fonts: FontPair, primary: Int, cyan: Int, dark: Boolean, templateId: CvTemplateId
    ): Float {
        if (title.isBlank()) return rect.top
        val titleSize = (8.8f * scale).coerceAtLeast(5.6f * unitScale)
        val headerH = titleSize * 1.65f
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) cyan else primary; textSize = titleSize; typeface = Typeface.create(fonts.head, Typeface.BOLD); letterSpacing = 0.04f
        }
        when {
            templateId == CvTemplateId.BD_BIODATA && !dark -> {
                canvas.drawRect(rect.left, rect.top, rect.right, rect.top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") })
                canvas.drawRect(rect.left, rect.top, rect.right, rect.top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8"); style = Paint.Style.STROKE; strokeWidth = 0.6f * unitScale })
                canvas.drawText(title.uppercase(), rect.left + 4f * unitScale, rect.top + headerH / 2f - (p.descent() + p.ascent()) / 2f, p)
            }
            templateId == CvTemplateId.RIBBON && !dark -> {
                canvas.drawRoundRect(RectF(rect.left, rect.top, rect.right, rect.top + headerH), 2.5f * unitScale, 2.5f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") })
                canvas.drawRect(rect.left, rect.top, rect.left + 3f * unitScale, rect.top + headerH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cyan })
                canvas.drawText(title.uppercase(), rect.left + 6f * unitScale, rect.top + headerH / 2f - (p.descent() + p.ascent()) / 2f, p)
            }
            else -> {
                if (!dark && templateId != CvTemplateId.Z07_ATS) {
                    canvas.drawRect(rect.left, rect.top + 1.5f * unitScale, rect.left + 2.8f * unitScale, rect.top + headerH - 3f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cyan })
                    canvas.drawText(title.uppercase(), rect.left + 6.5f * unitScale, rect.top + titleSize * 1.05f, p)
                } else {
                    canvas.drawText(title.uppercase(), rect.left, rect.top + titleSize * 1.05f, p)
                }
                canvas.drawLine(rect.left, rect.top + headerH - 1f * unitScale, rect.right, rect.top + headerH - 1f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (dark) Color.argb(65, 255, 255, 255) else Color.parseColor("#CBD5E1"); strokeWidth = 0.7f * unitScale
                })
            }
        }
        return rect.top + headerH + 2.5f * unitScale
    }

    private fun drawTextSection(
        canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair,
        primary: Int, cyan: Int, textMain: Int, textMuted: Int, dark: Boolean, lineHeight: Float, templateId: CvTemplateId
    ) {
        val bodyTop = if (el.type != ElementType.TEXT_BOX || el.title.isNotBlank()) {
            drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, cyan, dark, templateId)
        } else rect.top
        val availH = (rect.bottom - bodyTop).coerceAtLeast(4f)
        val content = el.body.ifBlank { return }
        val align = when (el.textAlign) {
            TextAlignMode.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignMode.END -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        val styleBits = (if (el.isBold) Typeface.BOLD else 0) or (if (el.isItalic) Typeface.ITALIC else 0)
        val tf = Typeface.create(fonts.body, if (styleBits == 0) Typeface.NORMAL else styleBits)

        var fs = 7.6f * scale
        var layout: StaticLayout
        while (true) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (el.type == ElementType.TEXT_BOX) textMain else textMuted
                textSize = fs; typeface = tf; isUnderlineText = el.isUnderline
            }
            layout = buildLayout(content, tp, max(10, rect.width().toInt()), align, lineHeight.coerceIn(1.08f, 1.55f))
            if (layout.height <= availH || fs <= 4.3f * unitScale) break
            fs *= 0.92f
        }
        canvas.save(); canvas.clipRect(rect.left, bodyTop, rect.right, rect.bottom); canvas.translate(rect.left, bodyTop); layout.draw(canvas); canvas.restore()
    }

    private fun drawKeyDetailList(
        canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float,
        fonts: FontPair, primary: Int, cyan: Int, textMain: Int, dark: Boolean, isBullets: Boolean
    ) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, cyan, dark, CvTemplateId.SIDEBAR_LEFT)
        val combined = buildString {
            el.entries.forEachIndexed { idx, entry ->
                if (idx > 0) append("\n\n")
                if (isBullets) append("• ")
                if (entry.title.isNotBlank()) append(entry.title)
                if (entry.detail.isNotBlank()) { if (entry.title.isNotBlank()) append("\n"); append(entry.detail) }
            }
        }
        if (combined.isBlank()) return
        val availH = (rect.bottom - bodyTop).coerceAtLeast(4f)
        var fs = 7.2f * scale
        var layout: StaticLayout
        while (true) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.parseColor("#E2E8F0") else textMain; textSize = fs; typeface = fonts.body }
            layout = buildLayout(combined, tp, max(10, rect.width().toInt()), Layout.Alignment.ALIGN_NORMAL, 1.18f)
            if (layout.height <= availH || fs <= 4.0f * unitScale) break
            fs *= 0.92f
        }
        canvas.save(); canvas.clipRect(rect.left, bodyTop, rect.right, rect.bottom); canvas.translate(rect.left, bodyTop); layout.draw(canvas); canvas.restore()
    }

    private fun drawTimelineSection(
        canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair,
        primary: Int, accent: Int, cyan: Int, soft: Int, textMain: Int, textMuted: Int, dark: Boolean, templateId: CvTemplateId
    ) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, cyan, dark, templateId)
        val entries = el.entries
        if (entries.isEmpty()) return
        val availH = (rect.bottom - bodyTop).coerceAtLeast(8f)
        val railX = rect.left + 4.5f * unitScale
        val contentX = rect.left + 12f * unitScale
        val contentW = max(10, (rect.right - contentX).toInt())

        data class MeasuredItem(val t: StaticLayout, val sub: StaticLayout?, val det: StaticLayout?, val date: String)
        var fs = 7.6f * scale
        var items: List<MeasuredItem>
        var gap: Float
        while (true) {
            gap = 4.2f * unitScale * (fs / (7.6f * scale).coerceAtLeast(1f))
            val tpT = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.WHITE else primary; textSize = fs; typeface = Typeface.create(fonts.head, Typeface.BOLD) }
            val tpS = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.parseColor("#E2E8F0") else textMain; textSize = fs * 0.90f; typeface = Typeface.create(fonts.body, Typeface.BOLD) }
            val tpD = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = fs * 0.85f; typeface = fonts.body }
            items = entries.map { e ->
                val res = if (e.date.isNotBlank()) (contentW * 0.30f).toInt() else 0
                MeasuredItem(
                    buildLayout(e.title, tpT, max(10, contentW - res), Layout.Alignment.ALIGN_NORMAL, 1.08f),
                    e.subtitle.takeIf { it.isNotBlank() }?.let { buildLayout(it, tpS, contentW, Layout.Alignment.ALIGN_NORMAL, 1.1f) },
                    e.detail.takeIf { it.isNotBlank() }?.let { buildLayout(it, tpD, contentW, Layout.Alignment.ALIGN_NORMAL, 1.14f) },
                    e.date
                )
            }
            val totalH = items.sumOf { (it.t.height + (it.sub?.height ?: 0) + (it.det?.height ?: 0)).toDouble() }.toFloat() + gap * (items.size - 1)
            if (totalH <= availH || fs <= 4.1f * unitScale) break
            fs *= 0.91f
        }

        canvas.drawLine(railX, bodyTop + 4f * unitScale, railX, rect.bottom - 3f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1.1f * unitScale })
        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 1.5f * unitScale }
        val dateP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = (fs * 0.74f).coerceAtLeast(3.8f * unitScale); typeface = Typeface.create(fonts.body, Typeface.BOLD); textAlign = Paint.Align.RIGHT }
        val dateBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = soft }

        var cy = bodyTop
        canvas.save(); canvas.clipRect(rect.left, bodyTop, rect.right, rect.bottom)
        items.forEach { item ->
            canvas.drawCircle(railX, cy + fs * 0.52f, 2.7f * unitScale, dotFill)
            canvas.drawCircle(railX, cy + fs * 0.52f, 2.7f * unitScale, dotStroke)
            canvas.save(); canvas.translate(contentX, cy); item.t.draw(canvas)
            if (item.date.isNotBlank()) {
                val tw = dateP.measureText(item.date)
                val pr = RectF(contentW - tw - 6f * unitScale, 0f, contentW.toFloat(), dateP.textSize * 1.48f)
                canvas.drawRoundRect(pr, pr.height() / 2f, pr.height() / 2f, dateBg)
                canvas.drawText(item.date, pr.right - 3f * unitScale, dateP.textSize * 1.10f, dateP)
            }
            var dy = item.t.height.toFloat() + 1f * unitScale
            item.sub?.let { canvas.save(); canvas.translate(0f, dy); it.draw(canvas); canvas.restore(); dy += it.height + 0.8f * unitScale }
            item.det?.let { canvas.save(); canvas.translate(0f, dy); it.draw(canvas); canvas.restore(); dy += it.height }
            canvas.restore()
            cy += dy + gap
        }
        canvas.restore()
    }

    private fun drawLanguagesSection(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, accent: Int, cyan: Int, textMain: Int, dark: Boolean) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, cyan, dark, CvTemplateId.SIDEBAR_LEFT)
        if (el.entries.isEmpty()) return
        val availH = (rect.bottom - bodyTop).coerceAtLeast(6f)
        val stepH = availH / el.entries.size
        val fs = min(7.4f * scale, stepH * 0.42f).coerceAtLeast(4.2f * unitScale)
        val nameP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.WHITE else textMain; textSize = fs; typeface = Typeface.create(fonts.body, Typeface.BOLD) }
        val lvlP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) cyan else accent; textSize = fs * 0.86f; typeface = fonts.body; textAlign = Paint.Align.RIGHT }
        val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.argb(50, 255, 255, 255) else Color.parseColor("#CBD5E1") }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
        el.entries.forEachIndexed { idx, e ->
            val baseY = bodyTop + idx * stepH + fs * 1.05f
            canvas.drawText(e.title, rect.left, baseY, nameP)
            if (e.subtitle.isNotBlank()) canvas.drawText(e.subtitle, rect.right, baseY, lvlP)
            val barTop = baseY + 2.8f * unitScale
            val barH = min(4.2f * unitScale, (stepH - fs * 1.5f).coerceAtLeast(2.2f * unitScale))
            val barR = RectF(rect.left, barTop, rect.right, barTop + barH)
            canvas.drawRoundRect(barR, barH / 2f, barH / 2f, trackP)
            val pct = e.progress.coerceIn(5, 100) / 100f
            val fillR = RectF(rect.left, barTop, rect.left + barR.width() * pct, barTop + barH)
            fillP.shader = LinearGradient(fillR.left, fillR.top, fillR.right, fillR.top, accent, cyan, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(fillR, barH / 2f, barH / 2f, fillP)
        }
    }

    private fun drawSoftSkillsSection(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, cyan: Int, textMain: Int, dark: Boolean) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, cyan, dark, CvTemplateId.SIDEBAR_LEFT)
        if (el.entries.isEmpty()) return
        val rowH = (rect.bottom - bodyTop).coerceAtLeast(6f) / el.entries.size
        val fs = min(7.2f * scale, rowH * 0.62f).coerceAtLeast(4.1f * unitScale)
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cyan }
        val textP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.parseColor("#E2E8F0") else textMain; textSize = fs; typeface = fonts.body }
        el.entries.forEachIndexed { i, e ->
            val cy = bodyTop + i * rowH + rowH * 0.48f
            canvas.drawCircle(rect.left + 2.5f * unitScale, cy, 1.9f * unitScale, dotP)
            canvas.drawText(e.title, rect.left + 8f * unitScale, cy - (textP.descent() + textP.ascent()) / 2f, textP)
        }
    }

    private fun drawPersonalInfoSection(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, cyan: Int, textMain: Int, textMuted: Int, dark: Boolean) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, cyan, dark, CvTemplateId.SIDEBAR_LEFT)
        if (el.entries.isEmpty()) return
        val rowH = (rect.bottom - bodyTop).coerceAtLeast(6f) / el.entries.size
        val fs = min(7.0f * scale, rowH * 0.56f).coerceAtLeast(3.9f * unitScale)
        val keyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.parseColor("#94A3B8") else textMuted; textSize = fs; typeface = fonts.body }
        val valP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.WHITE else textMain; textSize = fs; typeface = Typeface.create(fonts.body, Typeface.BOLD); textAlign = Paint.Align.RIGHT }
        val dashP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) Color.argb(45, 255, 255, 255) else Color.parseColor("#CBD5E1"); strokeWidth = 0.5f * unitScale }
        el.entries.forEachIndexed { i, e ->
            val top = bodyTop + i * rowH
            val base = top + rowH * 0.48f - (keyP.descent() + keyP.ascent()) / 2f
            canvas.drawText(e.title, rect.left, base, keyP)
            canvas.drawText(e.detail, rect.right, base, valP)
            if (i < el.entries.lastIndex) canvas.drawLine(rect.left, top + rowH - 0.8f * unitScale, rect.right, top + rowH - 0.8f * unitScale, dashP)
        }
    }

    private fun drawSkillCardsSection(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, accent: Int, textMain: Int, templateId: CvTemplateId) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, accent, false, templateId)
        val entries = el.entries
        if (entries.isEmpty()) return
        val cols = if (entries.size >= 2 && rect.width() > 140f * unitScale) 2 else 1
        val rows = (entries.size + cols - 1) / cols
        val gapX = 5f * unitScale
        val gapY = 4.5f * unitScale
        val cardW = (rect.width() - gapX * (cols - 1)) / cols
        val cardH = ((rect.bottom - bodyTop) - gapY * (rows - 1)) / rows
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 0.7f * unitScale }
        val stripP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.6f * unitScale }
        val headSize = (7.1f * scale).coerceAtMost(cardH * 0.28f).coerceAtLeast(4.1f * unitScale)
        val pillSize = (headSize * 0.84f).coerceAtLeast(3.7f * unitScale)
        val headP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = headSize; typeface = Typeface.create(fonts.head, Typeface.BOLD) }
        val pillP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMain; textSize = pillSize; typeface = fonts.body }

        entries.forEachIndexed { idx, e ->
            val cx = rect.left + (idx % cols) * (cardW + gapX)
            val cy = bodyTop + (idx / cols) * (cardH + gapY)
            val cr = RectF(cx, cy, cx + cardW, cy + cardH)
            canvas.drawRoundRect(cr, 3.5f * unitScale, 3.5f * unitScale, cardBg)
            canvas.drawRoundRect(cr, 3.5f * unitScale, 3.5f * unitScale, cardBorder)
            canvas.drawRoundRect(RectF(cx, cy, cx + 2.2f * unitScale, cy + cardH), 1.5f * unitScale, 1.5f * unitScale, stripP)
            val padX = 5.5f * unitScale
            canvas.drawText(e.title, cx + padX, cy + headSize + 2.5f * unitScale, headP)
            var px = cx + padX
            var py = cy + headSize + 6.5f * unitScale
            val pillH = pillSize * 1.52f
            e.pills.forEach { label ->
                val pw = pillP.measureText(label) + 6.5f * unitScale
                if (px + pw > cr.right - 3.5f * unitScale && px > cx + padX) { px = cx + padX; py += pillH + 2.4f * unitScale }
                if (py + pillH <= cr.bottom - 1.5f * unitScale) {
                    val pr = RectF(px, py, (px + pw).coerceAtMost(cr.right - 3f * unitScale), py + pillH)
                    canvas.drawRoundRect(pr, 2.5f * unitScale, 2.5f * unitScale, pillBg)
                    canvas.drawRoundRect(pr, 2.5f * unitScale, 2.5f * unitScale, pillBorder)
                    canvas.drawText(label, pr.left + 3.2f * unitScale, pr.centerY() - (pillP.descent() + pillP.ascent()) / 2f, pillP)
                }
                px += pw + 2.6f * unitScale
            }
        }
    }

    private fun drawProjectsSection(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, accent: Int, textMuted: Int, templateId: CvTemplateId) {
        val bodyTop = drawSectionHeader(canvas, rect, el.title, scale, unitScale, fonts, primary, accent, false, templateId)
        val entries = el.entries
        if (entries.isEmpty()) return
        val availH = (rect.bottom - bodyTop).coerceAtLeast(8f)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); style = Paint.Style.STROKE; strokeWidth = 0.6f * unitScale }
        val gap = 2.6f * unitScale
        val maxCardW = max(10, (rect.width() - 8f * unitScale).toInt())
        val padV = 2.6f * unitScale
        data class ProjMeasured(val t: StaticLayout, val d: StaticLayout?)
        var fs = 7.0f * scale
        var measured: List<ProjMeasured>
        while (true) {
            val tpT = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = fs; typeface = Typeface.create(fonts.head, Typeface.BOLD) }
            val tpD = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = fs * 0.87f; typeface = fonts.body }
            measured = entries.map { e ->
                ProjMeasured(
                    buildLayout(e.title, tpT, maxCardW, Layout.Alignment.ALIGN_NORMAL, 1.05f),
                    e.detail.takeIf { it.isNotBlank() }?.let { buildLayout(it, tpD, maxCardW, Layout.Alignment.ALIGN_NORMAL, 1.09f) }
                )
            }
            val total = measured.sumOf { (it.t.height + (it.d?.height ?: 0) + padV * 2f).toDouble() }.toFloat() + gap * (entries.size - 1)
            if (total <= availH || fs <= 3.9f * unitScale) break
            fs *= 0.91f
        }
        var cy = bodyTop
        canvas.save(); canvas.clipRect(rect.left, bodyTop, rect.right, rect.bottom)
        measured.forEach { m ->
            val cardH = m.t.height + (m.d?.height ?: 0) + padV * 2f
            val cr = RectF(rect.left, cy, rect.right, cy + cardH)
            canvas.drawRoundRect(cr, 3.2f * unitScale, 3.2f * unitScale, cardBg)
            canvas.drawRoundRect(cr, 3.2f * unitScale, 3.2f * unitScale, cardBorder)
            canvas.save(); canvas.translate(rect.left + 4f * unitScale, cy + padV); m.t.draw(canvas)
            m.d?.let { canvas.translate(0f, m.t.height.toFloat() + 0.6f * unitScale); it.draw(canvas) }
            canvas.restore()
            cy += cardH + gap
        }
        canvas.restore()
    }

    private fun drawDeclarationSection(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, accent: Int, textMain: Int, textMuted: Int, sigBmp: Bitmap?) {
        canvas.drawLine(rect.left, rect.top, rect.right, rect.top, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1"); strokeWidth = 0.9f * unitScale; pathEffect = DashPathEffect(floatArrayOf(3f * unitScale, 2.5f * unitScale), 0f)
        })
        val headTop = drawSectionHeader(canvas, RectF(rect.left, rect.top + 3f * unitScale, rect.right, rect.bottom), el.title, scale, unitScale, fonts, primary, accent, false, CvTemplateId.SIDEBAR_LEFT)
        val declP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = (6.8f * scale).coerceAtLeast(4.2f * unitScale); typeface = fonts.body }
        val declLayout = buildLayout(el.body, declP, max(10, rect.width().toInt()), Layout.Alignment.ALIGN_NORMAL, 1.15f)
        canvas.save(); canvas.translate(rect.left, headTop); declLayout.draw(canvas); canvas.restore()

        val sigLabel = el.entries.firstOrNull()?.title ?: ""
        val sigLineY = rect.bottom - 10f * unitScale
        val placeP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMain; textSize = (6.8f * scale).coerceAtLeast(4.2f * unitScale); typeface = Typeface.create(fonts.body, Typeface.BOLD) }
        if (el.subtitle.isNotBlank()) canvas.drawText(el.subtitle, rect.left, sigLineY + 7f * unitScale, placeP)

        val sigW = min(105f * unitScale, rect.width() * 0.36f)
        val sigLeft = rect.right - sigW
        if (sigBmp != null) {
            val availSigH = (sigLineY - (headTop + declLayout.height + 2f * unitScale)).coerceAtLeast(10f * unitScale)
            val ratio = sigBmp.width.toFloat() / sigBmp.height.coerceAtLeast(1)
            val dh = min(availSigH, 28f * unitScale)
            val dw = min(sigW, dh * ratio)
            canvas.drawBitmap(sigBmp, null, RectF(sigLeft + (sigW - dw) / 2f, sigLineY - dh - 1f * unitScale, sigLeft + (sigW + dw) / 2f, sigLineY - 1f * unitScale), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawLine(sigLeft, sigLineY, rect.right, sigLineY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; strokeWidth = 1.0f * unitScale })
        val sigNameP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = (6.9f * scale).coerceAtLeast(4.2f * unitScale); typeface = Typeface.create(fonts.head, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        canvas.drawText(sigLabel, sigLeft + sigW / 2f, sigLineY + 8f * unitScale, sigNameP)
    }

    private fun drawShape(canvas: Canvas, rect: RectF, el: CvElement, accent: Int, primary: Int, unitScale: Float, fonts: FontPair, scale: Float) {
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = el.bgColorHex?.toInt() ?: Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent)) }
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = el.borderColorHex?.toInt() ?: accent; style = Paint.Style.STROKE; strokeWidth = max(1f, el.borderWidthPt.takeIf { it > 0f } ?: 1.4f) * unitScale }
        when (el.shapeKind) {
            ShapeKind.RECTANGLE -> { canvas.drawRect(rect, fillP); canvas.drawRect(rect, strokeP) }
            ShapeKind.ROUNDED -> { val r = el.cornerRadiusPt * unitScale; canvas.drawRoundRect(rect, r, r, fillP); canvas.drawRoundRect(rect, r, r, strokeP) }
            ShapeKind.PILL -> { val r = min(rect.width(), rect.height()) / 2f; canvas.drawRoundRect(rect, r, r, fillP); canvas.drawRoundRect(rect, r, r, strokeP) }
            ShapeKind.CIRCLE -> { canvas.drawOval(rect, fillP); canvas.drawOval(rect, strokeP) }
            ShapeKind.TRIANGLE -> Path().apply { moveTo(rect.centerX(), rect.top); lineTo(rect.right, rect.bottom); lineTo(rect.left, rect.bottom); close() }.also { canvas.drawPath(it, fillP); canvas.drawPath(it, strokeP) }
            ShapeKind.DIAMOND -> Path().apply { moveTo(rect.centerX(), rect.top); lineTo(rect.right, rect.centerY()); lineTo(rect.centerX(), rect.bottom); lineTo(rect.left, rect.centerY()); close() }.also { canvas.drawPath(it, fillP); canvas.drawPath(it, strokeP) }
            ShapeKind.HEXAGON -> Path().apply {
                moveTo(rect.left + rect.width() * 0.25f, rect.top)
                lineTo(rect.left + rect.width() * 0.75f, rect.top)
                lineTo(rect.right, rect.centerY())
                lineTo(rect.left + rect.width() * 0.75f, rect.bottom)
                lineTo(rect.left + rect.width() * 0.25f, rect.bottom)
                lineTo(rect.left, rect.centerY())
                close()
            }.also { canvas.drawPath(it, fillP); canvas.drawPath(it, strokeP) }
            ShapeKind.STAR -> Path().apply {
                val cx = rect.centerX(); val cy = rect.centerY()
                val rxOuter = rect.width() / 2f; val ryOuter = rect.height() / 2f
                val rxInner = rxOuter * 0.42f; val ryInner = ryOuter * 0.42f
                for (i in 0 until 10) {
                    val ang = -PI / 2.0 + i * PI / 5.0
                    val rx = if (i % 2 == 0) rxOuter else rxInner
                    val ry = if (i % 2 == 0) ryOuter else ryInner
                    val px = cx + (cos(ang) * rx).toFloat()
                    val py = cy + (sin(ang) * ry).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }.also { canvas.drawPath(it, fillP); canvas.drawPath(it, strokeP) }
            ShapeKind.LINE -> canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), strokeP)
            ShapeKind.ARROW -> Path().apply {
                val mid = rect.centerY(); val hw = min(rect.width() * 0.35f, rect.height() * 0.7f)
                moveTo(rect.left, mid - rect.height() * 0.22f); lineTo(rect.right - hw, mid - rect.height() * 0.22f)
                lineTo(rect.right - hw, rect.top); lineTo(rect.right, mid); lineTo(rect.right - hw, rect.bottom)
                lineTo(rect.right - hw, mid + rect.height() * 0.22f); lineTo(rect.left, mid + rect.height() * 0.22f); close()
            }.also { canvas.drawPath(it, fillP); canvas.drawPath(it, strokeP) }
        }
        if (el.body.isNotBlank()) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = el.textColorHex?.toInt() ?: primary; textSize = (8.0f * scale).coerceAtLeast(4.8f * unitScale); typeface = Typeface.create(fonts.body, if (el.isBold) Typeface.BOLD else Typeface.NORMAL) }
            val layout = buildLayout(el.body, tp, max(10, (rect.width() - 8f * unitScale).toInt()), Layout.Alignment.ALIGN_CENTER, 1.15f)
            canvas.save(); canvas.translate(rect.left + 4f * unitScale, rect.centerY() - layout.height / 2f); layout.draw(canvas); canvas.restore()
        }
    }

    private fun drawCustomImage(canvas: Canvas, rect: RectF, el: CvElement, bmp: Bitmap?, unitScale: Float) {
        if (bmp == null) { canvas.drawRoundRect(rect, 4f * unitScale, 4f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }); return }
        canvas.save()
        if (el.cornerRadiusPt > 0f) canvas.clipPath(Path().apply { addRoundRect(rect, el.cornerRadiusPt * unitScale, el.cornerRadiusPt * unitScale, Path.Direction.CW) })
        if (el.imageFitCover) {
            val sr = bmp.width.toFloat() / bmp.height.coerceAtLeast(1); val dr = rect.width() / rect.height().coerceAtLeast(1f)
            val src = if (sr > dr) { val nw = (bmp.height * dr).toInt(); val l = (bmp.width - nw) / 2; Rect(l, 0, l + nw, bmp.height) }
            else { val nh = (bmp.width / dr).toInt(); val t = (bmp.height - nh) / 2; Rect(0, t, bmp.width, t + nh) }
            canvas.drawBitmap(bmp, src, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val sr = bmp.width.toFloat() / bmp.height.coerceAtLeast(1); val dr = rect.width() / rect.height().coerceAtLeast(1f)
            val dst = if (sr > dr) { val nh = rect.width() / sr; RectF(rect.left, rect.centerY() - nh / 2f, rect.right, rect.centerY() + nh / 2f) }
            else { val nw = rect.height() * sr; RectF(rect.centerX() - nw / 2f, rect.top, rect.centerX() + nw / 2f, rect.bottom) }
            canvas.drawBitmap(bmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        canvas.restore()
    }

    private fun drawChart(canvas: Canvas, rect: RectF, el: CvElement, scale: Float, unitScale: Float, fonts: FontPair, primary: Int, accent: Int, cyan: Int, textMuted: Int) {
        canvas.drawRoundRect(rect, 5f * unitScale, 5f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = el.bgColorHex?.toInt() ?: Color.parseColor("#F8FAFC") })
        canvas.drawRoundRect(rect, 5f * unitScale, 5f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.7f * unitScale })
        val headP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = (7.4f * scale).coerceAtLeast(4.5f * unitScale); typeface = Typeface.create(fonts.head, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        canvas.drawText(el.title.ifBlank { "SKILLS CHART" }.uppercase(), rect.centerX(), rect.top + 10f * unitScale, headP)
        val bars = el.chartBars.ifEmpty { listOf(com.example.data.model.ChartBar("Office", 92), com.example.data.model.ChartBar("Design", 80), com.example.data.model.ChartBar("Mktg", 75), com.example.data.model.ChartBar("Web", 65)) }
        val chartTop = rect.top + 15f * unitScale; val chartBottom = rect.bottom - 12f * unitScale; val chartH = (chartBottom - chartTop).coerceAtLeast(10f)
        val slotW = (rect.width() - 12f * unitScale) / bars.size; val barW = slotW * 0.56f
        val lblP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; textSize = (5.8f * scale).coerceAtLeast(3.8f * unitScale); typeface = fonts.body; textAlign = Paint.Align.CENTER }
        val colors = intArrayOf(accent, cyan, primary, Color.parseColor("#0D9488"), Color.parseColor("#D97706"))
        bars.forEachIndexed { idx, b ->
            val cx = rect.left + 6f * unitScale + idx * slotW + slotW / 2f
            val h = (b.value.coerceIn(5, 100) / 100f) * chartH
            canvas.drawRoundRect(RectF(cx - barW / 2f, chartBottom - h, cx + barW / 2f, chartBottom), 2.5f * unitScale, 2.5f * unitScale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors[idx % colors.size] })
            canvas.drawText(b.label.take(8), cx, rect.bottom - 3f * unitScale, lblP)
        }
    }

    private fun buildLayout(text: CharSequence, paint: TextPaint, width: Int, alignment: Layout.Alignment, spacingMult: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, max(10, width)).setAlignment(alignment).setLineSpacing(0f, spacingMult).setIncludePad(false).build()
}
