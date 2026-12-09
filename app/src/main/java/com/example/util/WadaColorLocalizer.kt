package com.example.util

import android.content.Context
import com.example.R
import com.example.data.WadaCombination
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class LocalizedLoreEntry(
    val title: String = "",
    val meaning: String = "",
    val era: String = "",
    val history: String = "",
    val tip: String = ""
)

private data class WadaDictionaryJsonDto(
    val colors: Map<String, String> = emptyMap(),
    val families: Map<String, String> = emptyMap(),
    val meanings: Map<String, String> = emptyMap(),
    val lore: Map<String, LocalizedLoreEntry> = emptyMap()
)

data class WadaLanguageDictionary(
    val colors: Map<String, String>,
    val colorsLowercase: Map<String, String>,
    val families: Map<String, String>,
    val meanings: Map<String, String>,
    val lore: Map<String, LocalizedLoreEntry>
)

/**
 * Loads per-language Sanzo Wada color, family, meaning, and historical lore dictionaries
 * lazily from `assets/wada_i18n/<tag>.json` (with JVM unit-test file fallback).
 */
object WadaColorLocalizer {

    private val cache = ConcurrentHashMap<SupportedLanguage, WadaLanguageDictionary>()
    private val moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }
    private val dictionaryAdapter by lazy {
        moshi.adapter(WadaDictionaryJsonDto::class.java)
    }

    fun ensureLoaded(context: Context?, language: SupportedLanguage): WadaLanguageDictionary? {
        if (language == SupportedLanguage.EN) return null
        cache[language]?.let { return it }

        val jsonText = loadAssetJson(context, "wada_i18n/${language.dictionaryKey}.json") ?: return null
        return try {
            val dto = dictionaryAdapter.fromJson(jsonText) ?: return null
            val colorsMap = dto.colors
            val colorsLower = HashMap<String, String>(colorsMap.size * 2)
            for ((k, v) in colorsMap) {
                colorsLower[k.trim().lowercase()] = v
            }

            val bundle = WadaLanguageDictionary(
                colors = colorsMap,
                colorsLowercase = colorsLower,
                families = dto.families,
                meanings = dto.meanings,
                lore = dto.lore
            )
            cache[language] = bundle
            bundle
        } catch (_: Exception) {
            null
        }
    }

    private fun loadAssetJson(context: Context?, relativePath: String): String? {
        if (context != null) {
            try {
                return context.assets.open(relativePath).bufferedReader().use { it.readText() }
            } catch (_: Exception) {
            }
        }
        // Fallback for plain JVM unit tests running without an Android AssetManager
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath")
        )
        for (file in candidates) {
            if (file.exists() && file.isFile) {
                return file.readText()
            }
        }
        return null
    }

    fun translateColorName(
        englishName: String,
        language: SupportedLanguage,
        context: Context? = null
    ): String {
        if (language == SupportedLanguage.EN || englishName.isBlank()) return englishName
        val dict = ensureLoaded(context, language) ?: return englishName
        return dict.colors[englishName]
            ?: dict.colorsLowercase[englishName.trim().lowercase()]
            ?: englishName
    }

    fun translateFamily(
        englishFamily: String,
        language: SupportedLanguage,
        context: Context? = null
    ): String {
        if (language == SupportedLanguage.EN || englishFamily.isBlank()) return englishFamily
        val dict = ensureLoaded(context, language) ?: return englishFamily
        return dict.families[englishFamily]
            ?: dict.families.entries.firstOrNull { it.key.equals(englishFamily, ignoreCase = true) }?.value
            ?: englishFamily
    }

    fun translateMeaning(
        englishMeaning: String,
        language: SupportedLanguage,
        context: Context? = null
    ): String {
        if (language == SupportedLanguage.EN || englishMeaning.isBlank()) return englishMeaning
        val dict = ensureLoaded(context, language) ?: return englishMeaning
        return dict.meanings[englishMeaning]
            ?: dict.meanings.entries.firstOrNull { it.key.equals(englishMeaning, ignoreCase = true) }?.value
            ?: englishMeaning
    }

    fun translateLore(
        loreKey: String,
        defaultInfo: ColorLoreInfo,
        language: SupportedLanguage,
        context: Context? = null
    ): ColorLoreInfo {
        if (language == SupportedLanguage.EN) return defaultInfo
        val dict = ensureLoaded(context, language) ?: return defaultInfo
        val entry = dict.lore[loreKey] ?: return defaultInfo
        return defaultInfo.copy(
            title = entry.title.ifBlank { defaultInfo.title },
            englishMeaning = entry.meaning.ifBlank { defaultInfo.englishMeaning },
            era = entry.era.ifBlank { defaultInfo.era },
            history = entry.history.ifBlank { defaultInfo.history },
            wadaStylingNote = entry.tip.ifBlank { defaultInfo.wadaStylingNote }
        )
    }

    fun localizedCombinationName(
        combination: WadaCombination,
        wadaColors: List<com.example.data.WadaColor>,
        language: SupportedLanguage,
        context: Context? = null
    ): String {
        if (combination.colors.isEmpty()) return combination.name
        if (language == SupportedLanguage.EN) {
            return combination.name.ifBlank {
                combination.colors.joinToString(" • ") { hex ->
                    WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors).wadaName
                }
            }
        }
        val byHex = WadaColorRegistry.buildTraditionalColorLookup(wadaColors, language, context)
        val names = combination.colors.map { hex ->
            byHex[hex.trim().uppercase()]?.wadaName
                ?: WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language, context).wadaName
        }
        return AppLocaleManager.formatBidiSeparated(names, language)
    }

    fun localizedCategory(context: Context, canonicalCategory: String): String {
        return when (canonicalCategory.trim()) {
            "All" -> context.getString(R.string.category_all)
            "Favorites" -> context.getString(R.string.category_favorites)
            "Tops" -> context.getString(R.string.category_tops)
            "Top" -> context.getString(R.string.category_top_single)
            "Bottoms" -> context.getString(R.string.category_bottoms)
            "Bottom" -> context.getString(R.string.category_bottom_single)
            "Shoes" -> context.getString(R.string.category_shoes)
            "Accessories" -> context.getString(R.string.category_accessories)
            "Accessory" -> context.getString(R.string.category_accessory_single)
            else -> canonicalCategory
        }
    }

    fun localizedColorGroup(
        canonicalGroup: String,
        language: SupportedLanguage,
        context: Context?
    ): String {
        if (canonicalGroup.equals("All", ignoreCase = true) && context != null) {
            return context.getString(R.string.filter_all_groups)
        }
        return translateFamily(canonicalGroup, language, context)
    }
}
