package com.velin.launcher.model

enum class PaperTone(val titleJa: String, val subtitleJa: String) {
    WARM_CREAM("生成り上質紙", "書籍のような温かみのあるクリーム紙"),
    CRISP_IVORY("白上質紙", "すっきりとした明るいアイボリー紙"),
    NIGHT_INK("夜間の黒紙", "暗所で目に優しいダークペーパー"),
    AUTO_DAY_NIGHT("昼夜自動", "システム設定に合わせて生成り／黒紙を切替")
}

enum class PaperFont(val titleJa: String) {
    SERIF("明朝・セリフ体（書籍調）"),
    SANS("ゴシック体（モダン調）")
}

enum class HomeAlignment(val titleJa: String) {
    START("左揃え"),
    CENTER("中央揃え"),
    END("右揃え")
}

data class LauncherPreferences(
    val paperTone: PaperTone = PaperTone.WARM_CREAM,
    val paperFont: PaperFont = PaperFont.SERIF,
    val homeAlignment: HomeAlignment = HomeAlignment.START,
    val use24HourClock: Boolean = true,
    val showBatteryInHeader: Boolean = true,
    val showStatusBar: Boolean = true,
    val autoLaunchSingleMatch: Boolean = true,
    val autoKeyboardInDrawer: Boolean = true,
    val favorites: List<String> = emptyList(),
    val customLabels: Map<String, String> = emptyMap(),
    val hasInitializedFavorites: Boolean = false,
    val hasDismissedHint: Boolean = false
) {
    companion object {
        const val MAX_FAVORITES = 9
    }
}
