package com.velin.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import com.velin.launcher.model.AppEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * LauncherApps API を用いてインストール済みアプリ一覧の取得・変更監視・起動を担うリポジトリ。
 */
class AppRepository(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val launcherApps =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

    private val _installedApps = MutableStateFlow<List<AppEntry>>(emptyList())
    val installedApps: StateFlow<List<AppEntry>> = _installedApps.asStateFlow()

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            refreshApps()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            refreshApps()
        }
    }

    init {
        launcherApps.registerCallback(packageCallback)
        refreshApps()
    }

    fun refreshApps() {
        scope.launch(Dispatchers.IO) {
            val ownPackage = context.packageName
            val handle = Process.myUserHandle()
            val activities = runCatching {
                launcherApps.getActivityList(null, handle)
            }.getOrDefault(emptyList())

            val entries = activities
                .asSequence()
                .filter { it.applicationInfo.packageName != ownPackage }
                .map { info ->
                    val pkg = info.applicationInfo.packageName
                    val cls = info.componentName.className
                    val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                    AppEntry(
                        packageName = pkg,
                        className = cls,
                        originalLabel = label,
                        normalizedSearchText = JapaneseSearchNormalizer.buildSearchTarget(label, null)
                    )
                }
                .distinctBy { it.componentKey }
                .toList()

            _installedApps.value = entries
        }
    }

    fun launchApp(entry: AppEntry) {
        val component = ComponentName(entry.packageName, entry.className)
        val launched = runCatching {
            launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
            true
        }.getOrElse { false }

        if (!launched) {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(entry.packageName)
                fallback?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (fallback != null) {
                    context.startActivity(fallback)
                }
            }
        }
    }

    fun openAppInfo(entry: AppEntry) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${entry.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(entry: AppEntry) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${entry.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * 初回起動時にホーム画面へ並べる基本アプリ（電話・メッセージ・ブラウザ・カメラ・設定など）を自動選出する。
     */
    fun suggestDefaultFavorites(apps: List<AppEntry>): List<String> {
        if (apps.isEmpty()) return emptyList()
        val categories = listOf(
            listOf("dialer", "telecom", "contacts", "電話"),
            listOf("messaging", "mms", "sms", "line", "メッセージ"),
            listOf("chrome", "browser", "firefox", "brave", "ブラウザ"),
            listOf("camera", "カメラ"),
            listOf("photos", "gallery", "アルバム", "フォト", "写真"),
            listOf("settings", "設定")
        )

        val picked = mutableListOf<String>()
        for (keywords in categories) {
            val match = apps.firstOrNull { app ->
                app.componentKey !in picked && keywords.any { kw ->
                    app.packageName.contains(kw, ignoreCase = true) ||
                        app.originalLabel.contains(kw, ignoreCase = true)
                }
            }
            if (match != null) {
                picked.add(match.componentKey)
            }
            if (picked.size >= 5) break
        }

        if (picked.size < 4) {
            apps.forEach { app ->
                if (picked.size < 5 && app.componentKey !in picked) {
                    picked.add(app.componentKey)
                }
            }
        }
        return picked
    }

    fun unregister() {
        runCatching {
            launcherApps.unregisterCallback(packageCallback)
        }
    }
}
