package com.velin.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.velin.launcher.data.AppRepository
import com.velin.launcher.data.JapaneseSearchNormalizer
import com.velin.launcher.data.PreferencesRepository
import com.velin.launcher.model.AppEntry
import com.velin.launcher.model.HomeAlignment
import com.velin.launcher.model.LauncherPreferences
import com.velin.launcher.model.PaperFont
import com.velin.launcher.model.PaperTone
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.Collator
import java.util.Locale

data class LauncherUiState(
    val preferences: LauncherPreferences = LauncherPreferences(),
    val favoriteApps: List<AppEntry> = emptyList(),
    val allApps: List<AppEntry> = emptyList(),
    val isLoadingApps: Boolean = true
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val appRepo = AppRepository(application, viewModelScope)
    private val japaneseCollator: Collator = Collator.getInstance(Locale.JAPANESE)

    val uiState: StateFlow<LauncherUiState> = combine(
        prefsRepo.preferencesFlow,
        appRepo.installedApps
    ) { prefs, rawApps ->
        if (!prefs.hasInitializedFavorites && rawApps.isNotEmpty()) {
            val suggested = appRepo.suggestDefaultFavorites(rawApps)
            prefsRepo.setInitialFavoritesIfNeeded(suggested)
        }

        // カスタム表示名を適用し、検索用インデックスを再構築
        val enrichedApps = rawApps.map { app ->
            val custom = prefs.customLabels[app.componentKey]
            if (custom != null) {
                app.copy(
                    customLabel = custom,
                    normalizedSearchText = JapaneseSearchNormalizer.buildSearchTarget(
                        app.originalLabel,
                        custom
                    )
                )
            } else {
                app
            }
        }

        val sortedAll = enrichedApps.sortedWith { a, b ->
            japaneseCollator.compare(a.displayLabel, b.displayLabel)
        }

        val appByKey = enrichedApps.associateBy { it.componentKey }
        val favorites = prefs.favorites.mapNotNull { key -> appByKey[key] }

        LauncherUiState(
            preferences = prefs,
            favoriteApps = favorites,
            allApps = sortedAll,
            isLoadingApps = rawApps.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(preferences = prefsRepo.preferencesFlow.value)
    )

    fun launchApp(entry: AppEntry) = appRepo.launchApp(entry)
    fun openAppInfo(entry: AppEntry) = appRepo.openAppInfo(entry)
    fun requestUninstall(entry: AppEntry) = appRepo.requestUninstall(entry)
    fun refreshApps() = appRepo.refreshApps()

    fun toggleFavorite(componentKey: String): Boolean = prefsRepo.toggleFavorite(componentKey)
    fun removeFavorite(componentKey: String) = prefsRepo.removeFavorite(componentKey)
    fun moveFavoriteUp(componentKey: String) = prefsRepo.moveFavorite(componentKey, -1)
    fun moveFavoriteDown(componentKey: String) = prefsRepo.moveFavorite(componentKey, +1)
    fun setCustomLabel(componentKey: String, label: String?) =
        prefsRepo.setCustomLabel(componentKey, label)

    fun setPaperTone(tone: PaperTone) = prefsRepo.setPaperTone(tone)
    fun setPaperFont(font: PaperFont) = prefsRepo.setPaperFont(font)
    fun setHomeAlignment(alignment: HomeAlignment) = prefsRepo.setHomeAlignment(alignment)
    fun setUse24HourClock(enabled: Boolean) = prefsRepo.setUse24HourClock(enabled)
    fun setShowBatteryInHeader(enabled: Boolean) = prefsRepo.setShowBatteryInHeader(enabled)
    fun setShowStatusBar(enabled: Boolean) = prefsRepo.setShowStatusBar(enabled)
    fun setAutoLaunchSingleMatch(enabled: Boolean) = prefsRepo.setAutoLaunchSingleMatch(enabled)
    fun setAutoKeyboardInDrawer(enabled: Boolean) = prefsRepo.setAutoKeyboardInDrawer(enabled)
    fun dismissHint() = prefsRepo.dismissHint()

    override fun onCleared() {
        super.onCleared()
        appRepo.unregister()
    }
}
