package com.glassframe.studio.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.ThemePreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 100% offline local storage for active theme state, custom presets, and imported TTF/OTF fonts.
 */
class ThemeRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val fontsDir: File get() = File(context.filesDir, "custom_fonts").apply { mkdirs() }

    fun loadActiveConfig(): ThemeConfig {
        val raw = prefs.getString(KEY_ACTIVE_CONFIG, null) ?: return ThemeConfig()
        return runCatching { ThemeConfig.fromJsonString(raw) }.getOrDefault(ThemeConfig())
    }

    fun saveActiveConfig(config: ThemeConfig) {
        prefs.edit().putString(KEY_ACTIVE_CONFIG, config.toJsonString()).apply()
    }

    fun loadSavedPresets(): List<ThemePreset> {
        val raw = prefs.getString(KEY_SAVED_PRESETS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ThemePreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            config = ThemeConfig.fromJsonString(obj.getString("config")),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePreset(name: String, config: ThemeConfig): List<ThemePreset> {
        val existing = loadSavedPresets().toMutableList()
        existing.add(
            0,
            ThemePreset(
                id = UUID.randomUUID().toString(),
                name = name.ifBlank { "Custom Preset ${existing.size + 1}" },
                config = config,
                isBuiltIn = false
            )
        )
        persistPresets(existing)
        return existing
    }

    fun deletePreset(id: String): List<ThemePreset> {
        val next = loadSavedPresets().filterNot { it.id == id }
        persistPresets(next)
        return next
    }

    private fun persistPresets(list: List<ThemePreset>) {
        val array = JSONArray()
        list.forEach { preset ->
            array.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("config", preset.config.toJsonString())
                }
            )
        }
        prefs.edit().putString(KEY_SAVED_PRESETS, array.toString()).apply()
    }

    /**
     * Copies a user-selected .ttf or .otf file into app-private storage and validates it as a Typeface.
     */
    fun importFontFromUri(uri: Uri): Result<Pair<String, String>> = runCatching {
        val displayName = resolveDisplayName(uri) ?: "CustomFont.ttf"
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destFile = File(fontsDir, "${System.currentTimeMillis()}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Unable to read selected font file")

        // Validate font binary before accepting it.
        val parsed = Typeface.createFromFile(destFile)
        if (parsed == Typeface.DEFAULT) {
            destFile.delete()
            error("Selected file is not a valid Android typeface")
        }

        val cleanLabel = displayName.substringBeforeLast('.')
        cleanLabel to destFile.absolutePath
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    companion object {
        private const val PREFS_NAME = "glassframe_studio_prefs"
        private const val KEY_ACTIVE_CONFIG = "active_config_json"
        private const val KEY_SAVED_PRESETS = "saved_presets_json"
    }
}
