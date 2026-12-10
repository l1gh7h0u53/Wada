package com.example.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local snapshot consumed by [WadaDailyGlanceWidget] without opening Room
 * inside an AppWidget broadcast receiver.
 */
data class WadaWidgetSnapshot(
    val paletteId: Int,
    val paletteName: String,
    val colors: List<String>,
    val dateKey: String,
    val hasClosetInspiration: Boolean
)

object WadaWidgetSnapshotStore {
    private const val PREFS_NAME = "wada_widget_snapshot"
    private const val KEY_JSON = "daily_snapshot_json"

    const val EXTRA_WIDGET_DESTINATION = "extra_wada_widget_destination"
    const val DEST_OUTFIT_CANVAS = "outfit_canvas"

    fun save(context: Context, snapshot: WadaWidgetSnapshot) {
        val obj = JSONObject().apply {
            put("paletteId", snapshot.paletteId)
            put("paletteName", snapshot.paletteName)
            put("colors", JSONArray(snapshot.colors))
            put("dateKey", snapshot.dateKey)
            put("hasClosetInspiration", snapshot.hasClosetInspiration)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
    }

    fun read(context: Context): WadaWidgetSnapshot {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
        if (raw.isNullOrBlank()) {
            return WadaWidgetSnapshot(
                paletteId = 1,
                paletteName = "Sanzo Wada Daily Harmony",
                colors = listOf("#1D2A44", "#E5BFB1", "#BA7A5E"),
                dateKey = "",
                hasClosetInspiration = false
            )
        }
        return try {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("colors") ?: JSONArray()
            val colors = (0 until arr.length())
                .mapNotNull { arr.optString(it).takeIf { hex -> hex.startsWith("#") } }
                .ifEmpty { listOf("#1D2A44", "#E5BFB1", "#BA7A5E") }
            WadaWidgetSnapshot(
                paletteId = obj.optInt("paletteId", 1),
                paletteName = obj.optString("paletteName", "Sanzo Wada Daily Harmony"),
                colors = colors,
                dateKey = obj.optString("dateKey", ""),
                hasClosetInspiration = obj.optBoolean("hasClosetInspiration", false)
            )
        } catch (_: Exception) {
            WadaWidgetSnapshot(
                paletteId = 1,
                paletteName = "Sanzo Wada Daily Harmony",
                colors = listOf("#1D2A44", "#E5BFB1", "#BA7A5E"),
                dateKey = "",
                hasClosetInspiration = false
            )
        }
    }
}
