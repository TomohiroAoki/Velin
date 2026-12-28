package com.velin.launcher.data

import android.content.Context
import android.content.SharedPreferences
import com.velin.launcher.model.HomeAlignment
import com.velin.launcher.model.LauncherPreferences
import com.velin.launcher.model.PaperFont
import com.velin.launcher.model.PaperTone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * ランチャー起動時の1フレーム目からチラつきゼロで設定・お気に入りを描画するため、
 * 同期読み込み可能な SharedPreferences と StateFlow を組み合わせた軽量リポジトリ。
 */
class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readFromPrefs())
    val preferencesFlow: StateFlow<LauncherPreferences> = _state.asStateFlow()

    private fun readFromPrefs(): LauncherPreferences {
        val toneName = prefs.getString(KEY_PAPER_TONE, PaperTone.WARM_CREAM.name)
        val fontName = prefs.getString(KEY_PAPER_FONT, PaperFont.SERIF.name)
        val alignName = prefs.getString(KEY_HOME_ALIGNMENT, HomeAlignment.START.name)

        val favoritesJson = prefs.getString(KEY_FAVORITES_JSON, null)
        val favorites = parseStringList(favoritesJson)

        val customLabelsJson = prefs.getString(KEY_CUSTOM_LABELS_JSON, null)
        val customLabels = parseStringMap(customLabelsJson)

        return LauncherPreferences(
            paperTone = runCatching { PaperTone.valueOf(toneName!!) }.getOrDefault(PaperTone.WARM_CREAM),
            paperFont = runCatching { PaperFont.valueOf(fontName!!) }.getOrDefault(PaperFont.SERIF),
            homeAlignment = runCatching { HomeAlignment.valueOf(alignName!!) }.getOrDefault(HomeAlignment.START),
            use24HourClock = prefs.getBoolean(KEY_USE_24H_CLOCK, true),
            showBatteryInHeader = prefs.getBoolean(KEY_SHOW_BATTERY, true),
            showStatusBar = prefs.getBoolean(KEY_SHOW_STATUS_BAR, true),
            autoLaunchSingleMatch = prefs.getBoolean(KEY_AUTO_LAUNCH_SINGLE, true),
            autoKeyboardInDrawer = prefs.getBoolean(KEY_AUTO_KEYBOARD_DRAWER, true),
            favorites = favorites,
            customLabels = customLabels,
            hasInitializedFavorites = prefs.getBoolean(KEY_INITIALIZED_FAVORITES, false),
            hasDismissedHint = prefs.getBoolean(KEY_DISMISSED_HINT, false)
        )
    }

    private fun update(block: (SharedPreferences.Editor, LauncherPreferences) -> LauncherPreferences) {
        val current = _state.value
        val editor = prefs.edit()
        val next = block(editor, current)
        editor.apply()
        _state.value = next
    }

    fun setPaperTone(tone: PaperTone) = update { editor, cur ->
        editor.putString(KEY_PAPER_TONE, tone.name)
        cur.copy(paperTone = tone)
    }

    fun setPaperFont(font: PaperFont) = update { editor, cur ->
        editor.putString(KEY_PAPER_FONT, font.name)
        cur.copy(paperFont = font)
    }

    fun setHomeAlignment(alignment: HomeAlignment) = update { editor, cur ->
        editor.putString(KEY_HOME_ALIGNMENT, alignment.name)
        cur.copy(homeAlignment = alignment)
    }

    fun setUse24HourClock(enabled: Boolean) = update { editor, cur ->
        editor.putBoolean(KEY_USE_24H_CLOCK, enabled)
        cur.copy(use24HourClock = enabled)
    }

    fun setShowBatteryInHeader(enabled: Boolean) = update { editor, cur ->
        editor.putBoolean(KEY_SHOW_BATTERY, enabled)
        cur.copy(showBatteryInHeader = enabled)
    }

    fun setShowStatusBar(enabled: Boolean) = update { editor, cur ->
        editor.putBoolean(KEY_SHOW_STATUS_BAR, enabled)
        cur.copy(showStatusBar = enabled)
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) = update { editor, cur ->
        editor.putBoolean(KEY_AUTO_LAUNCH_SINGLE, enabled)
        cur.copy(autoLaunchSingleMatch = enabled)
    }

    fun setAutoKeyboardInDrawer(enabled: Boolean) = update { editor, cur ->
        editor.putBoolean(KEY_AUTO_KEYBOARD_DRAWER, enabled)
        cur.copy(autoKeyboardInDrawer = enabled)
    }

    fun dismissHint() = update { editor, cur ->
        editor.putBoolean(KEY_DISMISSED_HINT, true)
        cur.copy(hasDismissedHint = true)
    }

    fun setInitialFavoritesIfNeeded(suggestedKeys: List<String>) {
        if (_state.value.hasInitializedFavorites) return
        val trimmed = suggestedKeys.distinct().take(LauncherPreferences.MAX_FAVORITES)
        update { editor, cur ->
            editor.putString(KEY_FAVORITES_JSON, encodeStringList(trimmed))
            editor.putBoolean(KEY_INITIALIZED_FAVORITES, true)
            cur.copy(
                favorites = trimmed,
                hasInitializedFavorites = true
            )
        }
    }

    fun toggleFavorite(componentKey: String): Boolean {
        var added = false
        update { editor, cur ->
            val currentList = cur.favorites.toMutableList()
            if (currentList.contains(componentKey)) {
                currentList.remove(componentKey)
                added = false
            } else if (currentList.size < LauncherPreferences.MAX_FAVORITES) {
                currentList.add(componentKey)
                added = true
            }
            editor.putString(KEY_FAVORITES_JSON, encodeStringList(currentList))
            editor.putBoolean(KEY_INITIALIZED_FAVORITES, true)
            cur.copy(favorites = currentList, hasInitializedFavorites = true)
        }
        return added
    }

    fun removeFavorite(componentKey: String) = update { editor, cur ->
        val next = cur.favorites.filterNot { it == componentKey }
        editor.putString(KEY_FAVORITES_JSON, encodeStringList(next))
        cur.copy(favorites = next)
    }

    fun moveFavorite(componentKey: String, direction: Int) = update { editor, cur ->
        val list = cur.favorites.toMutableList()
        val idx = list.indexOf(componentKey)
        val targetIdx = idx + direction
        if (idx != -1 && targetIdx in list.indices) {
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            editor.putString(KEY_FAVORITES_JSON, encodeStringList(list))
            cur.copy(favorites = list)
        } else {
            cur
        }
    }

    fun setCustomLabel(componentKey: String, newLabel: String?) = update { editor, cur ->
        val nextMap = cur.customLabels.toMutableMap()
        val cleaned = newLabel?.trim()
        if (cleaned.isNullOrEmpty()) {
            nextMap.remove(componentKey)
        } else {
            nextMap[componentKey] = cleaned
        }
        editor.putString(KEY_CUSTOM_LABELS_JSON, encodeStringMap(nextMap))
        cur.copy(customLabels = nextMap)
    }

    private fun parseStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun parseStringMap(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) {
                    map[k] = v
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    companion object {
        private const val PREFS_NAME = "velin_launcher_prefs"
        private const val KEY_PAPER_TONE = "paper_tone"
        private const val KEY_PAPER_FONT = "paper_font"
        private const val KEY_HOME_ALIGNMENT = "home_alignment"
        private const val KEY_USE_24H_CLOCK = "use_24h_clock"
        private const val KEY_SHOW_BATTERY = "show_battery"
        private const val KEY_SHOW_STATUS_BAR = "show_status_bar"
        private const val KEY_AUTO_LAUNCH_SINGLE = "auto_launch_single"
        private const val KEY_AUTO_KEYBOARD_DRAWER = "auto_keyboard_drawer"
        private const val KEY_FAVORITES_JSON = "favorites_json"
        private const val KEY_CUSTOM_LABELS_JSON = "custom_labels_json"
        private const val KEY_INITIALIZED_FAVORITES = "initialized_favorites"
        private const val KEY_DISMISSED_HINT = "dismissed_hint"
    }
}
