package com.example.data.storage

import android.content.Context
import com.example.data.model.CvDocument
import com.example.data.model.DevicePreviewMode
import com.example.data.model.DockPosition
import com.example.data.model.JobApplication
import com.example.data.model.UiThemeMode
import org.json.JSONArray
import org.json.JSONObject

class LocalStudioPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("cv_studio_prefs_v1", Context.MODE_PRIVATE)

    fun saveDraft(doc: CvDocument) {
        prefs.edit().putString(KEY_DRAFT, CvSerializer.toJson(doc)).apply()
    }

    fun loadDraft(): CvDocument? =
        prefs.getString(KEY_DRAFT, null)?.let { runCatching { CvSerializer.fromJson(it) }.getOrNull() }

    fun saveDefaultLocked(doc: CvDocument) {
        prefs.edit().putString(KEY_DEFAULT_LOCK, CvSerializer.toJson(doc)).apply()
    }

    fun loadDefaultLocked(): CvDocument? =
        prefs.getString(KEY_DEFAULT_LOCK, null)?.let { runCatching { CvSerializer.fromJson(it) }.getOrNull() }

    fun saveBlankBackup(doc: CvDocument) {
        prefs.edit().putString(KEY_BLANK_BACKUP, CvSerializer.toJson(doc)).apply()
    }

    fun hasBlankBackup(): Boolean = prefs.contains(KEY_BLANK_BACKUP)

    fun loadBlankBackup(): CvDocument? =
        prefs.getString(KEY_BLANK_BACKUP, null)?.let { runCatching { CvSerializer.fromJson(it) }.getOrNull() }

    fun saveJobs(jobs: List<JobApplication>) {
        val arr = JSONArray()
        jobs.forEach { j ->
            arr.put(JSONObject().put("id", j.id).put("company", j.company).put("role", j.role).put("status", j.status))
        }
        prefs.edit().putString(KEY_JOBS, arr.toString()).apply()
    }

    fun loadJobs(): List<JobApplication> {
        val raw = prefs.getString(KEY_JOBS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(JobApplication(o.optString("id"), o.optString("company"), o.optString("role"), o.optString("status", "Applied")))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCoverLetter(text: String) {
        prefs.edit().putString(KEY_COVER_LETTER, text).apply()
    }

    fun loadCoverLetter(): String = prefs.getString(
        KEY_COVER_LETTER,
        "Dear Hiring Manager,\n\nI am writing to express my strong interest in the advertised position. With my academic background, certified computer skills, and eagerness to learn, I am confident in my ability to contribute effectively to your organization.\n\nSincerely,\nAmit RudroPal"
    ) ?: ""

    fun saveUiTheme(mode: UiThemeMode) {
        prefs.edit().putString(KEY_UI_THEME, mode.name).apply()
    }

    fun loadUiTheme(): UiThemeMode =
        runCatching { UiThemeMode.valueOf(prefs.getString(KEY_UI_THEME, UiThemeMode.LIGHT.name)!!) }.getOrDefault(UiThemeMode.LIGHT)

    fun saveDockPosition(pos: DockPosition) {
        prefs.edit().putString(KEY_DOCK, pos.name).apply()
    }

    fun loadDockPosition(): DockPosition =
        runCatching { DockPosition.valueOf(prefs.getString(KEY_DOCK, DockPosition.BOTTOM.name)!!) }.getOrDefault(DockPosition.BOTTOM)

    fun saveDeviceMode(mode: DevicePreviewMode) {
        prefs.edit().putString(KEY_DEVICE, mode.name).apply()
    }

    fun loadDeviceMode(): DevicePreviewMode =
        runCatching { DevicePreviewMode.valueOf(prefs.getString(KEY_DEVICE, DevicePreviewMode.PC.name)!!) }.getOrDefault(DevicePreviewMode.PC)

    fun saveAutoSave(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply()
    }

    fun loadAutoSave(): Boolean = prefs.getBoolean(KEY_AUTO_SAVE, true)

    companion object {
        private const val KEY_DRAFT = "draft_cv_json"
        private const val KEY_DEFAULT_LOCK = "default_locked_cv_json"
        private const val KEY_BLANK_BACKUP = "blank_backup_cv_json"
        private const val KEY_JOBS = "job_tracker_json"
        private const val KEY_COVER_LETTER = "cover_letter_text"
        private const val KEY_UI_THEME = "ui_theme_mode"
        private const val KEY_DOCK = "dock_position"
        private const val KEY_DEVICE = "device_preview_mode"
        private const val KEY_AUTO_SAVE = "auto_save_enabled"
    }
}
