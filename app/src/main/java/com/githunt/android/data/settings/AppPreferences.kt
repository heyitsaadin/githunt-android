package com.githunt.android.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** [short] is the label used where space is tight (the segmented picker). */
enum class ThemeMode(val label: String, val short: String) {
    System("System default", "System"),
    Light("Light", "Light"),
    Dark("Dark", "Dark"),
    Amoled("Pure black", "Black"),
}

/**
 * The overall look of the app. Android is the app as it has always been. iOS is the Glasmio liquid
 * glass look; so far it covers the bottom navigation and its search button. It needs Android 12.
 * Until the person picks one, the default is chosen from what the phone can handle
 * (see [DeviceCapability]).
 */
enum class AppearanceSkin(val label: String, val description: String) {
    Android("Android", "The GitHunt look you already know. Nothing changes."),
    Ios("iOS", "Liquid glass like iOS. For now: a glass bottom navigation (Home, Explore, Profile) with a floating search button."),
}

/** Which bottom bar the signed-in app uses. [description] is the line shown in Settings. */
enum class NavStyle(val label: String, val description: String) {
    Classic("Classic", "Full-width bar with a sliding pill behind the active tab."),
    Ios("iOS", "A floating rounded bar with icon and label."),
}

/**
 * The material of the floating iOS bar. It is no longer a setting: the bar always uses
 * [LiquidGlass]. The enum stays because the bar's drawing code still knows all three.
 */
enum class NavTheme(val label: String, val description: String) {
    Plain("Plain", "A solid colour bar. Nothing shows through."),
    LiquidGlass("Liquid glass", "Clear, glossy glass over the page. The active tab is a liquid lens that stretches as it slides."),
    FrostedGlass("Frosted glass", "Milky glass that blurs the page behind it."),
}

data class TranslationLanguage(val code: String, val label: String)

/** Same list as the website's LanguageProvider. */
object TranslationLanguages {
    val all: List<TranslationLanguage> = listOf(
        TranslationLanguage("off", "Off (show original)"),
        TranslationLanguage("en", "English"),
        TranslationLanguage("es", "Spanish"),
        TranslationLanguage("fr", "French"),
        TranslationLanguage("de", "German"),
        TranslationLanguage("pt", "Portuguese"),
        TranslationLanguage("it", "Italian"),
        TranslationLanguage("ru", "Russian"),
        TranslationLanguage("ja", "Japanese"),
        TranslationLanguage("ko", "Korean"),
        TranslationLanguage("zh-CN", "Chinese (Simplified)"),
        TranslationLanguage("zh-TW", "Chinese (Traditional)"),
        TranslationLanguage("ar", "Arabic"),
        TranslationLanguage("hi", "Hindi"),
        TranslationLanguage("vi", "Vietnamese"),
        TranslationLanguage("id", "Indonesian"),
        TranslationLanguage("tr", "Turkish"),
        TranslationLanguage("nl", "Dutch"),
        TranslationLanguage("pl", "Polish"),
        TranslationLanguage("th", "Thai"),
    )

    fun label(code: String): String = all.firstOrNull { it.code == code }?.label ?: "English"
}

/** Device-only settings (the website keeps these in localStorage). */
class AppPreferences(private val context: Context, private val activityLog: AppActivityLog) {
    private val store = context.getSharedPreferences("githunt_settings", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(readTheme())
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    private val _language = MutableStateFlow(readLanguage())
    val language: StateFlow<String> = _language.asStateFlow()

    private val _appearanceSkin = MutableStateFlow(readAppearanceSkin())
    val appearanceSkin: StateFlow<AppearanceSkin> = _appearanceSkin.asStateFlow()

    private val _navStyle = MutableStateFlow(readNavStyle())
    val navStyle: StateFlow<NavStyle> = _navStyle.asStateFlow()

    private val _navTheme = MutableStateFlow(readNavTheme())
    val navTheme: StateFlow<NavTheme> = _navTheme.asStateFlow()

    private val _developerOptions = MutableStateFlow(store.getBoolean(KEY_DEVELOPER_OPTIONS, false))
    val developerOptions: StateFlow<Boolean> = _developerOptions.asStateFlow()

    init {
        activityLog.setEnabled(_developerOptions.value)
    }

    fun setDeveloperOptions(enabled: Boolean) {
        if (_developerOptions.value == enabled) return
        store.edit().putBoolean(KEY_DEVELOPER_OPTIONS, enabled).apply()
        _developerOptions.value = enabled
        activityLog.setEnabled(enabled)
        if (enabled) activityLog.record("Settings", "Developer options enabled", status = "success")
    }

    fun setTheme(mode: ThemeMode) {
        if (_theme.value != mode) activityLog.record("Settings", "Theme changed", mode.label, "success")
        store.edit().putString(KEY_THEME, mode.name).apply()
        _theme.value = mode
    }

    fun setAppearanceSkin(skin: AppearanceSkin) {
        if (_appearanceSkin.value != skin) activityLog.record("Settings", "Appearance changed", skin.label, "success")
        store.edit().putString(KEY_APPEARANCE_SKIN, skin.name).apply()
        _appearanceSkin.value = skin
    }

    fun setNavStyle(style: NavStyle) {
        if (_navStyle.value != style) activityLog.record("Settings", "Navigation style changed", style.label, "success")
        store.edit().putString(KEY_NAV_STYLE, style.name).apply()
        _navStyle.value = style
    }

    fun setNavTheme(theme: NavTheme) {
        if (_navTheme.value != theme) activityLog.record("Settings", "Navigation theme changed", theme.label, "success")
        store.edit().putString(KEY_NAV_THEME, theme.name).apply()
        _navTheme.value = theme
    }

    fun setLanguage(code: String) {
        if (TranslationLanguages.all.none { it.code == code }) return
        if (_language.value != code) activityLog.record("Settings", "Translation language changed", TranslationLanguages.label(code), "success")
        store.edit().putString(KEY_LANGUAGE, code).apply()
        _language.value = code
    }

    private fun readTheme(): ThemeMode {
        val saved = store.getString(KEY_THEME, null)
        return ThemeMode.values().firstOrNull { it.name == saved } ?: ThemeMode.System
    }

    /**
     * What the person picked, or, if they never picked, the look this phone can handle: iOS on
     * capable phones, Android on the rest. A saved choice always wins over the detected default.
     */
    private fun readAppearanceSkin(): AppearanceSkin {
        val saved = store.getString(KEY_APPEARANCE_SKIN, null)
        return AppearanceSkin.values().firstOrNull { it.name == saved }
            ?: DeviceCapability.recommendedSkin(context)
    }

    private fun readNavStyle(): NavStyle {
        val saved = store.getString(KEY_NAV_STYLE, null)
        return NavStyle.values().firstOrNull { it.name == saved } ?: NavStyle.Classic
    }

    // The material is no longer a setting, so whatever an older version saved is ignored.
    private fun readNavTheme(): NavTheme = NavTheme.LiquidGlass

    private fun readLanguage(): String {
        val saved = store.getString(KEY_LANGUAGE, null)
        return if (saved != null && TranslationLanguages.all.any { it.code == saved }) saved else "en"
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_LANGUAGE = "gh-language"
        const val KEY_DEVELOPER_OPTIONS = "developer_options_enabled"
        const val KEY_NAV_STYLE = "nav_style"
        const val KEY_NAV_THEME = "nav_theme"
        const val KEY_APPEARANCE_SKIN = "appearance_skin"
    }
}
