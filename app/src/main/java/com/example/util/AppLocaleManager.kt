package com.example.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.text.BidiFormatter
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.R
import java.text.Collator
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

/**
 * Supported languages in the Wada 28-language i18n suite.
 * Each entry tracks its canonical BCP-47 tag, flag badge, native autonym, RTL directionality,
 * and localized string resource ID so its subtitle adapts cleanly to the active UI language.
 */
enum class SupportedLanguage(
    val tag: String,
    val flagEmoji: String,
    val nativeName: String,
    val isRtl: Boolean,
    @StringRes val localizedNameRes: Int,
    val englishName: String,
    val searchAliases: List<String> = emptyList()
) {
    AR(
        tag = "ar",
        flagEmoji = "🇸🇦",
        nativeName = "العربية",
        isRtl = true,
        localizedNameRes = R.string.lang_name_ar,
        englishName = "Arabic",
        searchAliases = listOf("ar", "arabic", "al-arabiyya", "uae", "saudi")
    ),
    BN(
        tag = "bn",
        flagEmoji = "🇧🇩",
        nativeName = "বাংলা",
        isRtl = false,
        localizedNameRes = R.string.lang_name_bn,
        englishName = "Bengali",
        searchAliases = listOf("bn", "bengali", "bangla")
    ),
    ZH_HANS(
        tag = "zh-CN",
        flagEmoji = "🇨🇳",
        nativeName = "简体中文",
        isRtl = false,
        localizedNameRes = R.string.lang_name_zh_hans,
        englishName = "Chinese (Simplified)",
        searchAliases = listOf("zh", "zh-cn", "zh-hans", "chinese", "simplified", "mandarin", "zhongwen")
    ),
    ZH_HANT(
        tag = "zh-TW",
        flagEmoji = "🇹🇼",
        nativeName = "繁體中文",
        isRtl = false,
        localizedNameRes = R.string.lang_name_zh_hant,
        englishName = "Chinese (Traditional)",
        searchAliases = listOf("zh-tw", "zh-hk", "zh-hant", "chinese", "traditional", "taiwan", "hong kong")
    ),
    CS(
        tag = "cs",
        flagEmoji = "🇨🇿",
        nativeName = "Čeština",
        isRtl = false,
        localizedNameRes = R.string.lang_name_cs,
        englishName = "Czech",
        searchAliases = listOf("cs", "cz", "czech", "cestina")
    ),
    DA(
        tag = "da",
        flagEmoji = "🇩🇰",
        nativeName = "Dansk",
        isRtl = false,
        localizedNameRes = R.string.lang_name_da,
        englishName = "Danish",
        searchAliases = listOf("da", "dk", "danish", "dansk")
    ),
    NL(
        tag = "nl",
        flagEmoji = "🇳🇱",
        nativeName = "Nederlands",
        isRtl = false,
        localizedNameRes = R.string.lang_name_nl,
        englishName = "Dutch",
        searchAliases = listOf("nl", "dutch", "nederlands")
    ),
    EN(
        tag = "en",
        flagEmoji = "🇬🇧",
        nativeName = "English",
        isRtl = false,
        localizedNameRes = R.string.lang_name_en,
        englishName = "English",
        searchAliases = listOf("en", "english", "uk", "us")
    ),
    FIL(
        tag = "fil",
        flagEmoji = "🇵🇭",
        nativeName = "Tagalog",
        isRtl = false,
        localizedNameRes = R.string.lang_name_fil,
        englishName = "Filipino",
        searchAliases = listOf("fil", "tl", "filipino", "tagalog", "pilipino")
    ),
    FI(
        tag = "fi",
        flagEmoji = "🇫🇮",
        nativeName = "Suomi",
        isRtl = false,
        localizedNameRes = R.string.lang_name_fi,
        englishName = "Finnish",
        searchAliases = listOf("fi", "finnish", "suomi")
    ),
    FR(
        tag = "fr",
        flagEmoji = "🇫🇷",
        nativeName = "Français",
        isRtl = false,
        localizedNameRes = R.string.lang_name_fr,
        englishName = "French",
        searchAliases = listOf("fr", "french", "francais")
    ),
    DE(
        tag = "de",
        flagEmoji = "🇩🇪",
        nativeName = "Deutsch",
        isRtl = false,
        localizedNameRes = R.string.lang_name_de,
        englishName = "German",
        searchAliases = listOf("de", "german", "deutsch")
    ),
    HI(
        tag = "hi",
        flagEmoji = "🇮🇳",
        nativeName = "हिन्दी",
        isRtl = false,
        localizedNameRes = R.string.lang_name_hi,
        englishName = "Hindi",
        searchAliases = listOf("hi", "hindi")
    ),
    IS(
        tag = "is",
        flagEmoji = "🇮🇸",
        nativeName = "Íslenska",
        isRtl = false,
        localizedNameRes = R.string.lang_name_is,
        englishName = "Icelandic",
        searchAliases = listOf("is", "icelandic", "islenska")
    ),
    IT(
        tag = "it",
        flagEmoji = "🇮🇹",
        nativeName = "Italiano",
        isRtl = false,
        localizedNameRes = R.string.lang_name_it,
        englishName = "Italian",
        searchAliases = listOf("it", "italian", "italiano")
    ),
    JA(
        tag = "ja",
        flagEmoji = "🇯🇵",
        nativeName = "日本語",
        isRtl = false,
        localizedNameRes = R.string.lang_name_ja,
        englishName = "Japanese",
        searchAliases = listOf("ja", "jp", "japanese", "nihongo")
    ),
    KO(
        tag = "ko",
        flagEmoji = "🇰🇷",
        nativeName = "한국어",
        isRtl = false,
        localizedNameRes = R.string.lang_name_ko,
        englishName = "Korean",
        searchAliases = listOf("ko", "kr", "korean", "hangugeo")
    ),
    NB(
        tag = "nb",
        flagEmoji = "🇳🇴",
        nativeName = "Norsk bokmål",
        isRtl = false,
        localizedNameRes = R.string.lang_name_nb,
        englishName = "Norwegian",
        searchAliases = listOf("nb", "no", "nn", "norwegian", "norsk", "bokmal")
    ),
    FA(
        tag = "fa",
        flagEmoji = "🇮🇷",
        nativeName = "فارسی",
        isRtl = true,
        localizedNameRes = R.string.lang_name_fa,
        englishName = "Persian (Farsi)",
        searchAliases = listOf("fa", "persian", "farsi", "iran")
    ),
    PL(
        tag = "pl",
        flagEmoji = "🇵🇱",
        nativeName = "Polski",
        isRtl = false,
        localizedNameRes = R.string.lang_name_pl,
        englishName = "Polish",
        searchAliases = listOf("pl", "polish", "polski")
    ),
    PT(
        tag = "pt",
        flagEmoji = "🇵🇹",
        nativeName = "Português",
        isRtl = false,
        localizedNameRes = R.string.lang_name_pt,
        englishName = "Portuguese",
        searchAliases = listOf("pt", "portuguese", "portugues")
    ),
    RU(
        tag = "ru",
        flagEmoji = "🇷🇺",
        nativeName = "Русский",
        isRtl = false,
        localizedNameRes = R.string.lang_name_ru,
        englishName = "Russian",
        searchAliases = listOf("ru", "russian", "russkiy")
    ),
    ES(
        tag = "es",
        flagEmoji = "🇪🇸",
        nativeName = "Español",
        isRtl = false,
        localizedNameRes = R.string.lang_name_es,
        englishName = "Spanish",
        searchAliases = listOf("es", "spanish", "espanol", "castellano")
    ),
    SV(
        tag = "sv",
        flagEmoji = "🇸🇪",
        nativeName = "Svenska",
        isRtl = false,
        localizedNameRes = R.string.lang_name_sv,
        englishName = "Swedish",
        searchAliases = listOf("sv", "se", "swedish", "svenska")
    ),
    TH(
        tag = "th",
        flagEmoji = "🇹🇭",
        nativeName = "ไทย",
        isRtl = false,
        localizedNameRes = R.string.lang_name_th,
        englishName = "Thai",
        searchAliases = listOf("th", "thai")
    ),
    TR(
        tag = "tr",
        flagEmoji = "🇹🇷",
        nativeName = "Türkçe",
        isRtl = false,
        localizedNameRes = R.string.lang_name_tr,
        englishName = "Turkish",
        searchAliases = listOf("tr", "turkish", "turkce")
    ),
    UK(
        tag = "uk",
        flagEmoji = "🇺🇦",
        nativeName = "Українська",
        isRtl = false,
        localizedNameRes = R.string.lang_name_uk,
        englishName = "Ukrainian",
        searchAliases = listOf("uk", "ua", "ukrainian", "ukrayinska")
    ),
    VI(
        tag = "vi",
        flagEmoji = "🇻🇳",
        nativeName = "Tiếng Việt",
        isRtl = false,
        localizedNameRes = R.string.lang_name_vi,
        englishName = "Vietnamese",
        searchAliases = listOf("vi", "vn", "vietnamese", "tieng viet")
    );

    fun toLocale(): Locale = when (this) {
        ZH_HANS -> Locale.SIMPLIFIED_CHINESE
        ZH_HANT -> Locale.TRADITIONAL_CHINESE
        FIL -> Locale.Builder().setLanguage("fil").build()
        NB -> Locale.Builder().setLanguage("nb").build()
        AR -> Locale.Builder().setLanguage("ar").build()
        FA -> Locale.Builder().setLanguage("fa").build()
        else -> Locale.Builder().setLanguage(tag).build()
    }

    /**
     * Locale used for native numeral/date formatting. Uses native numbering systems for
     * Arabic, Persian, Bengali, and Hindi where supported by ICU.
     */
    fun toFormattingLocale(): Locale = when (this) {
        AR -> Locale.forLanguageTag("ar-SA-u-nu-arab")
        FA -> Locale.forLanguageTag("fa-IR-u-nu-arabext")
        BN -> Locale.forLanguageTag("bn-BD-u-nu-beng")
        else -> toLocale()
    }

    /**
     * Key used in wada_i18n.json dictionary tables.
     */
    val dictionaryKey: String
        get() = tag
}

/**
 * Coordinates locale resolution, language-aware Collator sorting, RTL directionality,
 * native number/date/BiDi formatting, and reactive Jetpack Compose Context overrides.
 */
object AppLocaleManager {

    const val PREF_LANGUAGE_KEY = "app_language_tag"

    /**
     * Resolves an explicit language tag or system device Locale into one of the 28 [SupportedLanguage]s.
     * Falls back to [SupportedLanguage.EN] when the device locale is not one of the 28 languages.
     */
    fun resolveLanguage(savedTag: String?, deviceLocale: Locale = Locale.getDefault()): SupportedLanguage {
        if (!savedTag.isNullOrBlank()) {
            fromTag(savedTag)?.let { return it }
        }
        return matchLocale(deviceLocale) ?: SupportedLanguage.EN
    }

    /**
     * Resolves from an Android [LocaleList] (in priority order) before falling back to English.
     */
    fun resolveFromLocaleList(savedTag: String?, localeList: LocaleList?): SupportedLanguage {
        if (!savedTag.isNullOrBlank()) {
            fromTag(savedTag)?.let { return it }
        }
        if (localeList != null) {
            for (i in 0 until localeList.size()) {
                matchLocale(localeList[i])?.let { return it }
            }
        }
        return matchLocale(Locale.getDefault()) ?: SupportedLanguage.EN
    }

    fun fromTag(rawTag: String?): SupportedLanguage? {
        if (rawTag.isNullOrBlank()) return null
        val norm = rawTag.trim().lowercase(Locale.ROOT).replace('_', '-')
        return when (norm) {
            "zh-cn", "zh-sg", "zh-hans", "zh-hans-cn" -> SupportedLanguage.ZH_HANS
            "zh-tw", "zh-hk", "zh-mo", "zh-hant", "zh-hant-tw", "zh-hant-hk" -> SupportedLanguage.ZH_HANT
            "tl", "tl-ph", "fil", "fil-ph" -> SupportedLanguage.FIL
            "no", "nb", "nb-no", "nn", "nn-no" -> SupportedLanguage.NB
            else -> SupportedLanguage.entries.firstOrNull { it.tag.equals(norm, ignoreCase = true) }
                ?: SupportedLanguage.entries.firstOrNull {
                    norm.startsWith(it.tag.lowercase(Locale.ROOT) + "-")
                }
        }
    }

    fun matchLocale(locale: Locale?): SupportedLanguage? {
        if (locale == null) return null
        val lang = locale.language.lowercase(Locale.ROOT)
        val country = locale.country.uppercase(Locale.ROOT)
        val script = try {
            locale.script
        } catch (_: Exception) {
            ""
        }.lowercase(Locale.ROOT)

        return when (lang) {
            "zh" -> {
                if (script == "hant" || country in setOf("TW", "HK", "MO")) {
                    SupportedLanguage.ZH_HANT
                } else {
                    SupportedLanguage.ZH_HANS
                }
            }
            "tl", "fil" -> SupportedLanguage.FIL
            "no", "nb", "nn" -> SupportedLanguage.NB
            else -> SupportedLanguage.entries.firstOrNull { it.tag.equals(lang, ignoreCase = true) }
        }
    }

    /**
     * Sorts the 28 supported languages alphabetically in the currently selected language's rules
     * using [java.text.Collator], sorting by the localized language name in that active locale.
     */
    fun sortLanguagesAlphabetically(
        languages: List<SupportedLanguage>,
        activeLanguage: SupportedLanguage,
        localizedNameProvider: (SupportedLanguage) -> String
    ): List<SupportedLanguage> {
        val collator = Collator.getInstance(activeLanguage.toLocale()).apply {
            strength = Collator.PRIMARY
        }
        return languages.sortedWith { a, b ->
            val nameA = localizedNameProvider(a)
            val nameB = localizedNameProvider(b)
            val cmp = collator.compare(nameA, nameB)
            if (cmp != 0) cmp else a.nativeName.compareTo(b.nativeName)
        }
    }

    /**
     * Filters languages against localized name, native name, English name, and ISO aliases.
     */
    fun matchesSearch(
        language: SupportedLanguage,
        localizedName: String,
        query: String
    ): Boolean {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return localizedName.lowercase(Locale.ROOT).contains(q) ||
            language.nativeName.lowercase(Locale.ROOT).contains(q) ||
            language.englishName.lowercase(Locale.ROOT).contains(q) ||
            language.tag.lowercase(Locale.ROOT).contains(q) ||
            language.searchAliases.any { it.contains(q) }
    }

    fun formatInteger(value: Int, language: SupportedLanguage): String {
        return NumberFormat.getIntegerInstance(language.toFormattingLocale()).format(value)
    }

    fun formatPercent(percent: Int, language: SupportedLanguage): String {
        return NumberFormat.getPercentInstance(language.toFormattingLocale()).format(percent / 100.0)
    }

    fun formatNumber(value: Double, language: SupportedLanguage, maxDecimals: Int = 1): String {
        val nf = NumberFormat.getNumberInstance(language.toFormattingLocale()).apply {
            maximumFractionDigits = maxDecimals
            minimumFractionDigits = 0
        }
        return nf.format(value)
    }

    fun formatShortMonthDay(date: Date, language: SupportedLanguage): String {
        val fmt = DateFormat.getDateInstance(DateFormat.MEDIUM, language.toLocale())
        return fmt.format(date)
    }

    /**
     * Wraps technical codes like "#1E2C3D", "v1.7.0", or "21°C / 70°F" in Unicode BiDi LTR
     * isolates (`U+2066 ... U+2069`) so they remain LTR inside RTL Arabic and Persian text.
     */
    fun ltrIsolate(raw: String): String = "\u2066$raw\u2069"

    /**
     * Wraps explicit RTL runs in Unicode BiDi RTL isolates (`U+2067 ... U+2069`).
     */
    fun rtlIsolate(raw: String): String = "\u2067$raw\u2069"

    /**
     * Wraps mixed or user-provided segments in Unicode First-Strong Isolates (`U+2068 ... U+2069`)
     * so each segment resolves its own base direction without leaking into neighboring text.
     */
    fun firstStrongIsolate(raw: String): String = "\u2068$raw\u2069"

    /**
     * Isolates a segment when rendering inside an RTL locale while preserving exact plain strings
     * for LTR locales (e.g. English/Japanese).
     */
    fun isolateForLocale(raw: String, language: SupportedLanguage): String {
        return if (language.isRtl && raw.isNotBlank()) firstStrongIsolate(raw) else raw
    }

    /**
     * Isolates an explicitly LTR run (such as Romaji, Kanji badges, hex codes, or telemetry)
     * when rendered inside an RTL locale while leaving LTR locales clean.
     */
    fun formatBidiMixedLtrSegment(ltrSegment: String, language: SupportedLanguage): String {
        return if (language.isRtl && ltrSegment.isNotBlank()) ltrIsolate(ltrSegment) else ltrSegment
    }

    /**
     * Joins heterogeneous tokens (e.g. translated names, Kanji, Romaji, weather tags) with [separator].
     * In RTL locales each segment is BiDi-isolated so punctuation and mixed-script runs never reorder.
     */
    fun formatBidiSeparated(
        parts: List<String>,
        language: SupportedLanguage,
        separator: String = " • "
    ): String {
        val clean = parts.filter { it.isNotBlank() }
        if (clean.isEmpty()) return ""
        return if (language.isRtl) {
            clean.joinToString(separator) { firstStrongIsolate(it) }
        } else {
            clean.joinToString(separator)
        }
    }

    /**
     * Formats an arbitrary run through Android's [BidiFormatter] with a pure-JVM safe fallback.
     */
    fun formatWithSystemBidiFormatter(text: String, language: SupportedLanguage): String {
        if (text.isBlank()) return text
        return try {
            BidiFormatter.getInstance(language.toLocale()).unicodeWrap(text)
        } catch (_: Throwable) {
            isolateForLocale(text, language)
        }
    }

    fun buildLocalizedConfiguration(baseConfig: Configuration, language: SupportedLanguage): Configuration {
        val locale = language.toLocale()
        val config = Configuration(baseConfig)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return config
    }

    tailrec fun findActivity(context: Context?): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    @Suppress("DEPRECATION")
    private fun applyConfigurationToResources(
        resources: Resources?,
        language: SupportedLanguage,
        desiredViewDirection: Int
    ) {
        if (resources == null) return
        val currentConfig = resources.configuration
        val targetTag = language.toLocale().toLanguageTag()
        val currentTag = try {
            currentConfig.locales.get(0)?.toLanguageTag()
        } catch (_: Throwable) {
            null
        }
        if (currentConfig.layoutDirection == desiredViewDirection &&
            currentTag.equals(targetTag, ignoreCase = true)
        ) {
            return
        }
        val updated = buildLocalizedConfiguration(currentConfig, language)
        resources.updateConfiguration(updated, resources.displayMetrics)
    }

    /**
     * Synchronizes JVM [Locale.setDefault], Android [Configuration.locales] & layout direction,
     * [Activity.getWindow]'s decorView layoutDirection (mirroring Dialogs/Sheets/Toasts/AndroidViews),
     * and optionally API 33+ [android.app.LocaleManager.setApplicationLocales].
     */
    fun syncRuntimeLocale(
        context: Context,
        language: SupportedLanguage,
        syncSystemLocaleManager: Boolean = false
    ) {
        val locale = language.toLocale()
        if (Locale.getDefault() != locale) {
            Locale.setDefault(locale)
        }

        val desiredViewDirection = if (language.isRtl) {
            View.LAYOUT_DIRECTION_RTL
        } else {
            View.LAYOUT_DIRECTION_LTR
        }

        try {
            applyConfigurationToResources(context.resources, language, desiredViewDirection)
        } catch (_: Throwable) {
        }

        val activity = findActivity(context)
        if (activity != null) {
            try {
                if (activity.resources !== context.resources) {
                    applyConfigurationToResources(activity.resources, language, desiredViewDirection)
                }
                val decorView = activity.window?.decorView
                if (decorView != null && decorView.layoutDirection != desiredViewDirection) {
                    decorView.layoutDirection = desiredViewDirection
                }
            } catch (_: Throwable) {
            }
        }

        val appContext = context.applicationContext
        if (appContext != null && appContext !== context && appContext !== activity) {
            try {
                applyConfigurationToResources(appContext.resources, language, desiredViewDirection)
            } catch (_: Throwable) {
            }
        }

        if (syncSystemLocaleManager && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                val targetList = LocaleList.forLanguageTags(language.tag)
                val currentTags = localeManager?.applicationLocales?.toLanguageTags().orEmpty()
                val targetTags = targetList.toLanguageTags()
                if (localeManager != null && !currentTags.equals(targetTags, ignoreCase = true)) {
                    localeManager.applicationLocales = targetList
                }
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Resolves active app language prioritizing saved app preferences, then API 33+
     * system per-app [LocaleManager], then configuration/device locales.
     */
    fun resolvePreferredLanguage(context: Context): SupportedLanguage {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        val savedTag = prefs.getString(PREF_LANGUAGE_KEY, null)
        if (!savedTag.isNullOrBlank()) {
            fromTag(savedTag)?.let { return it }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                val appLocales = localeManager?.applicationLocales
                if (appLocales != null && !appLocales.isEmpty) {
                    return resolveFromLocaleList(null, appLocales)
                }
            } catch (_: Throwable) {
            }
        }

        val deviceLocales = try {
            context.resources.configuration.locales
        } catch (_: Exception) {
            null
        }
        return resolveFromLocaleList(null, deviceLocales)
    }

    fun createLocalizedContext(base: Context, language: SupportedLanguage): Context {
        val config = buildLocalizedConfiguration(base.resources.configuration, language)
        val localizedResourcesContext = base.createConfigurationContext(config)
        return object : ContextWrapper(base) {
            override fun getResources() = localizedResourcesContext.resources
            override fun getAssets() = localizedResourcesContext.assets
            override fun getTheme() = base.theme
            override fun createConfigurationContext(overrideConfiguration: Configuration): Context {
                return localizedResourcesContext.createConfigurationContext(overrideConfiguration)
            }
        }
    }

    fun applyToBaseContext(base: Context): Context {
        val resolved = resolvePreferredLanguage(base)
        Locale.setDefault(resolved.toLocale())
        return base.createConfigurationContext(
            buildLocalizedConfiguration(base.resources.configuration, resolved)
        )
    }
}

/**
 * Provides reactive locale Configuration, Context resources, LayoutDirection (LTR/RTL),
 * and synchronizes Android's runtime [Locale], [Configuration], and Activity `decorView.layoutDirection`
 * across the entire Compose and platform View hierarchy whenever [selectedLanguage] switches.
 */
@Composable
fun ProvideAppLocale(
    selectedLanguage: SupportedLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current

    // Synchronize runtime Locale, resources, and decorView synchronously before Frame 1 composes
    // so RTL <-> LTR switches happen atomically without stale-direction frames or async broadcasts.
    remember(selectedLanguage, baseContext) {
        AppLocaleManager.syncRuntimeLocale(
            context = baseContext,
            language = selectedLanguage,
            syncSystemLocaleManager = false
        )
        true
    }

    val localizedConfig = remember(selectedLanguage, baseConfiguration) {
        AppLocaleManager.buildLocalizedConfiguration(baseConfiguration, selectedLanguage)
    }
    val localizedContext = remember(selectedLanguage, baseContext) {
        AppLocaleManager.createLocalizedContext(baseContext, selectedLanguage)
    }
    val layoutDirection = if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides layoutDirection,
        content = content
    )
}
