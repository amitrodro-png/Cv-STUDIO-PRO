package com.example.data.storage

import com.example.data.model.ChartBar
import com.example.data.model.CvDocument
import com.example.data.model.CvElement
import com.example.data.model.CvEntry
import com.example.data.model.CvFontId
import com.example.data.model.CvTemplateId
import com.example.data.model.CvThemeId
import com.example.data.model.DrawStroke
import com.example.data.model.ElementType
import com.example.data.model.FreehandTool
import com.example.data.model.PageMode
import com.example.data.model.PhotoShape
import com.example.data.model.ShapeKind
import com.example.data.model.StrokePoint
import com.example.data.model.TextAlignMode
import org.json.JSONArray
import org.json.JSONObject

object CvSerializer {

    fun toJson(doc: CvDocument): String {
        val obj = JSONObject()
        obj.put("id", doc.id)
        obj.put("title", doc.title)
        obj.put("templateId", doc.templateId.name)
        obj.put("themeId", doc.themeId.name)
        doc.customSidebarHex?.let { obj.put("customSidebarHex", it) }
        doc.customAccentHex?.let { obj.put("customAccentHex", it) }
        doc.customTextHex?.let { obj.put("customTextHex", it) }
        obj.put("fontId", doc.fontId.name)
        obj.put("pageMode", doc.pageMode.name)
        obj.put("pageCount", doc.pageCount)
        obj.put("pageWidthMm", doc.pageWidthMm.toDouble())
        obj.put("pageHeightMm", doc.pageHeightMm.toDouble())
        obj.put("marginMm", doc.marginMm.toDouble())
        obj.put("fontScale", doc.fontScale.toDouble())
        obj.put("lineHeightFactor", doc.lineHeightFactor.toDouble())
        obj.put("photoShape", doc.photoShape.name)
        doc.photoPath?.let { obj.put("photoPath", it) }
        doc.signaturePath?.let { obj.put("signaturePath", it) }
        obj.put("watermarkText", doc.watermarkText)
        obj.put("showWatermark", doc.showWatermark)
        obj.put("updatedAt", doc.updatedAt)

        val elArr = JSONArray()
        doc.elements.forEach { el ->
            val e = JSONObject()
            e.put("id", el.id)
            e.put("pageIndex", el.pageIndex)
            e.put("type", el.type.name)
            e.put("title", el.title)
            e.put("subtitle", el.subtitle)
            e.put("body", el.body)
            e.put("shapeKind", el.shapeKind.name)
            el.imagePath?.let { e.put("imagePath", it) }
            e.put("imageFitCover", el.imageFitCover)
            e.put("x", el.x.toDouble())
            e.put("y", el.y.toDouble())
            e.put("width", el.width.toDouble())
            e.put("height", el.height.toDouble())
            e.put("rotationDeg", el.rotationDeg.toDouble())
            e.put("zIndex", el.zIndex)
            e.put("isSidebarSlot", el.isSidebarSlot)
            el.bgColorHex?.let { e.put("bgColorHex", it) }
            el.textColorHex?.let { e.put("textColorHex", it) }
            el.accentColorHex?.let { e.put("accentColorHex", it) }
            el.borderColorHex?.let { e.put("borderColorHex", it) }
            e.put("borderWidthPt", el.borderWidthPt.toDouble())
            e.put("cornerRadiusPt", el.cornerRadiusPt.toDouble())
            e.put("elementFontScale", el.elementFontScale.toDouble())
            e.put("textAlign", el.textAlign.name)
            e.put("isBold", el.isBold)
            e.put("isItalic", el.isItalic)
            e.put("isUnderline", el.isUnderline)
            e.put("isLocked", el.isLocked)
            e.put("isVisible", el.isVisible)

            val entArr = JSONArray()
            el.entries.forEach { ent ->
                val o = JSONObject()
                o.put("id", ent.id)
                o.put("title", ent.title)
                o.put("date", ent.date)
                o.put("subtitle", ent.subtitle)
                o.put("detail", ent.detail)
                o.put("progress", ent.progress)
                val pArr = JSONArray()
                ent.pills.forEach { pArr.put(it) }
                o.put("pills", pArr)
                entArr.put(o)
            }
            e.put("entries", entArr)

            val chartArr = JSONArray()
            el.chartBars.forEach { b ->
                val bo = JSONObject()
                bo.put("label", b.label)
                bo.put("value", b.value)
                chartArr.put(bo)
            }
            e.put("chartBars", chartArr)

            elArr.put(e)
        }
        obj.put("elements", elArr)

        val stArr = JSONArray()
        doc.freehandStrokes.forEach { st ->
            val so = JSONObject()
            so.put("id", st.id)
            so.put("pageIndex", st.pageIndex)
            so.put("tool", st.tool.name)
            so.put("colorHex", st.colorHex)
            so.put("sizePt", st.sizePt.toDouble())
            val pArr = JSONArray()
            st.points.forEach { pt ->
                pArr.put(JSONArray().put(pt.x.toDouble()).put(pt.y.toDouble()))
            }
            so.put("points", pArr)
            stArr.put(so)
        }
        obj.put("freehandStrokes", stArr)

        return obj.toString()
    }

    fun fromJson(json: String): CvDocument {
        val obj = JSONObject(json)
        val elArr = obj.optJSONArray("elements") ?: JSONArray()
        val elements = buildList {
            for (i in 0 until elArr.length()) {
                val e = elArr.getJSONObject(i)
                val entArr = e.optJSONArray("entries") ?: JSONArray()
                val entries = buildList {
                    for (j in 0 until entArr.length()) {
                        val o = entArr.getJSONObject(j)
                        val pArr = o.optJSONArray("pills") ?: JSONArray()
                        val pills = buildList {
                            for (k in 0 until pArr.length()) add(pArr.getString(k))
                        }
                        add(
                            CvEntry(
                                id = o.optString("id", "e_${i}_${j}"),
                                title = o.optString("title"),
                                date = o.optString("date"),
                                subtitle = o.optString("subtitle"),
                                detail = o.optString("detail"),
                                progress = o.optInt("progress", 80),
                                pills = pills
                            )
                        )
                    }
                }
                val chartArr = e.optJSONArray("chartBars") ?: JSONArray()
                val bars = buildList {
                    for (j in 0 until chartArr.length()) {
                        val b = chartArr.getJSONObject(j)
                        add(ChartBar(b.optString("label"), b.optInt("value", 50)))
                    }
                }
                add(
                    CvElement(
                        id = e.optString("id", "el_$i"),
                        pageIndex = e.optInt("pageIndex", 0),
                        type = enumOrDefault(e.optString("type"), ElementType.TEXT_BOX),
                        title = e.optString("title"),
                        subtitle = e.optString("subtitle"),
                        body = e.optString("body"),
                        entries = entries,
                        shapeKind = enumOrDefault(e.optString("shapeKind"), ShapeKind.ROUNDED),
                        chartBars = bars,
                        imagePath = e.optString("imagePath").takeIf { it.isNotEmpty() },
                        imageFitCover = e.optBoolean("imageFitCover", true),
                        x = e.optDouble("x", 0.05).toFloat(),
                        y = e.optDouble("y", 0.05).toFloat(),
                        width = e.optDouble("width", 0.4).toFloat(),
                        height = e.optDouble("height", 0.12).toFloat(),
                        rotationDeg = e.optDouble("rotationDeg", 0.0).toFloat(),
                        zIndex = e.optInt("zIndex", 1),
                        isSidebarSlot = e.optBoolean("isSidebarSlot", false),
                        bgColorHex = if (e.has("bgColorHex") && !e.isNull("bgColorHex")) e.getLong("bgColorHex") else null,
                        textColorHex = if (e.has("textColorHex") && !e.isNull("textColorHex")) e.getLong("textColorHex") else null,
                        accentColorHex = if (e.has("accentColorHex") && !e.isNull("accentColorHex")) e.getLong("accentColorHex") else null,
                        borderColorHex = if (e.has("borderColorHex") && !e.isNull("borderColorHex")) e.getLong("borderColorHex") else null,
                        borderWidthPt = e.optDouble("borderWidthPt", 0.0).toFloat(),
                        cornerRadiusPt = e.optDouble("cornerRadiusPt", 4.0).toFloat(),
                        elementFontScale = e.optDouble("elementFontScale", 1.0).toFloat(),
                        textAlign = enumOrDefault(e.optString("textAlign"), TextAlignMode.START),
                        isBold = e.optBoolean("isBold", false),
                        isItalic = e.optBoolean("isItalic", false),
                        isUnderline = e.optBoolean("isUnderline", false),
                        isLocked = e.optBoolean("isLocked", false),
                        isVisible = e.optBoolean("isVisible", true)
                    )
                )
            }
        }

        val stArr = obj.optJSONArray("freehandStrokes") ?: JSONArray()
        val strokes = buildList {
            for (i in 0 until stArr.length()) {
                val so = stArr.getJSONObject(i)
                val pArr = so.optJSONArray("points") ?: JSONArray()
                val pts = buildList {
                    for (j in 0 until pArr.length()) {
                        val pair = pArr.optJSONArray(j)
                        if (pair != null && pair.length() >= 2) {
                            add(StrokePoint(pair.getDouble(0).toFloat(), pair.getDouble(1).toFloat()))
                        }
                    }
                }
                add(
                    DrawStroke(
                        id = so.optString("id", "st_$i"),
                        pageIndex = so.optInt("pageIndex", 0),
                        tool = enumOrDefault(so.optString("tool"), FreehandTool.PEN),
                        colorHex = so.optLong("colorHex", 0xFF0F172A),
                        sizePt = so.optDouble("sizePt", 2.5).toFloat(),
                        points = pts
                    )
                )
            }
        }

        return CvDocument(
            id = obj.optString("id", "cv_default"),
            title = obj.optString("title", "Untitled CV"),
            templateId = enumOrDefault(obj.optString("templateId"), CvTemplateId.SIDEBAR_LEFT),
            themeId = enumOrDefault(obj.optString("themeId"), CvThemeId.NAVY),
            customSidebarHex = if (obj.has("customSidebarHex") && !obj.isNull("customSidebarHex")) obj.getLong("customSidebarHex") else null,
            customAccentHex = if (obj.has("customAccentHex") && !obj.isNull("customAccentHex")) obj.getLong("customAccentHex") else null,
            customTextHex = if (obj.has("customTextHex") && !obj.isNull("customTextHex")) obj.getLong("customTextHex") else null,
            fontId = enumOrDefault(obj.optString("fontId"), CvFontId.INTER),
            pageMode = enumOrDefault(obj.optString("pageMode"), PageMode.SINGLE_PAGE),
            pageCount = obj.optInt("pageCount", 2),
            pageWidthMm = obj.optDouble("pageWidthMm", 210.0).toFloat(),
            pageHeightMm = obj.optDouble("pageHeightMm", 297.0).toFloat(),
            marginMm = obj.optDouble("marginMm", 4.5).toFloat(),
            fontScale = obj.optDouble("fontScale", 1.0).toFloat(),
            lineHeightFactor = obj.optDouble("lineHeightFactor", 1.32).toFloat(),
            photoShape = enumOrDefault(obj.optString("photoShape"), PhotoShape.CIRCLE),
            photoPath = obj.optString("photoPath").takeIf { it.isNotEmpty() },
            signaturePath = obj.optString("signaturePath").takeIf { it.isNotEmpty() },
            watermarkText = obj.optString("watermarkText"),
            showWatermark = obj.optBoolean("showWatermark", false),
            elements = elements,
            freehandStrokes = strokes,
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }
}
