package com.example.data

import android.content.Context
import com.example.util.ColorGroupClassifier
import com.example.util.WeatherCondition
import com.example.util.WeatherInfo
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ClothingRepository(
    private val clothingDao: ClothingDao,
    private val context: Context,
    private val localCacheDao: LocalCacheDao = AppDatabase.getDatabase(context).localCacheDao(),
    private val favoritePaletteDao: FavoritePaletteDao = AppDatabase.getDatabase(context).favoritePaletteDao(),
    private val savedOutfitDao: SavedOutfitDao = AppDatabase.getDatabase(context).savedOutfitDao(),
    private val customPaletteDao: CustomPaletteDao = AppDatabase.getDatabase(context).customPaletteDao(),
    private val packingTripDao: PackingTripDao = AppDatabase.getDatabase(context).packingTripDao()
) {
    val allClothing: Flow<List<ClothingItem>> = clothingDao.getAllClothing()

    val favoritePaletteRecords: Flow<List<FavoritePalette>> = favoritePaletteDao.observeFavoritePalettes()

    val favoritePaletteIds: Flow<Set<Int>> = favoritePaletteRecords
        .map { rows -> rows.map { it.combinationId }.toSet() }

    val savedOutfits: Flow<List<SavedOutfit>> = savedOutfitDao.observeSavedOutfits()

    val wearLogEntries: Flow<List<WearLogEntry>> = savedOutfitDao.observeWearLog()

    val customPalettes: Flow<List<CustomPalette>> = customPaletteDao.observeCustomPalettes()

    val packingTrips: Flow<List<PackingTrip>> = packingTripDao.observeTrips()

    val packingListItems: Flow<List<PackingListItem>> = packingTripDao.observeAllPackingItems()

    val colorGroupCounts: Flow<Map<String, Int>> = clothingDao.getColorGroupCounts()
        .map { rows -> rows.associate { it.colorGroup to it.itemCount } }

    fun getClothingByCategory(category: String): Flow<List<ClothingItem>> {
        return clothingDao.getClothingByCategory(category)
    }

    fun getClothingByColorGroup(colorGroup: String): Flow<List<ClothingItem>> {
        return clothingDao.getClothingByColorGroup(colorGroup)
    }

    /**
     * Reactive Room SQLite query for offline wardrobe viewing and color filtering.
     */
    fun observeFilteredWardrobe(
        category: String,
        colorGroup: String,
        query: String
    ): Flow<List<ClothingItem>> {
        return clothingDao.filterClothingOffline(
            category = category,
            colorGroup = colorGroup,
            query = query.trim()
        )
    }

    suspend fun insertClothing(item: ClothingItem) {
        withContext(Dispatchers.IO) {
            clothingDao.insertClothing(item)
        }
    }

    suspend fun insertClothingReturningId(item: ClothingItem): Long = withContext(Dispatchers.IO) {
        clothingDao.insertClothingReturningId(item)
    }

    suspend fun getAllClothingOnce(): List<ClothingItem> = withContext(Dispatchers.IO) {
        clothingDao.getAllClothingOnce()
    }

    suspend fun deleteClothing(id: Int) {
        withContext(Dispatchers.IO) {
            clothingDao.deleteClothingById(id)
        }
    }

    suspend fun toggleFavorite(id: Int, isFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            clothingDao.updateFavorite(id, isFavorite)
        }
    }

    suspend fun setGarmentLaundry(id: Int, inLaundry: Boolean) {
        withContext(Dispatchers.IO) {
            clothingDao.updateLaundryStatus(id, inLaundry)
        }
    }

    suspend fun setGarmentSeasons(id: Int, seasonsCsv: String) {
        withContext(Dispatchers.IO) {
            clothingDao.updateSeasonsCsv(id, seasonsCsv)
        }
    }

    suspend fun updateGarmentFilePath(id: Int, filePath: String) {
        withContext(Dispatchers.IO) {
            clothingDao.updateFilePath(id, filePath)
        }
    }

    suspend fun recordWornToday(
        garmentIds: List<Int>,
        savedOutfitId: Int? = null,
        outfitTitle: String,
        paletteId: Int? = null,
        occasion: String = "",
        wornAtMillis: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val cleanIds = garmentIds.distinct().filter { it > 0 }
        if (cleanIds.isNotEmpty()) {
            clothingDao.incrementWearForIds(cleanIds, wornAtMillis)
        }
        if (savedOutfitId != null && savedOutfitId > 0) {
            savedOutfitDao.incrementOutfitWear(savedOutfitId, wornAtMillis)
        }
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = wornAtMillis }
        val dateKey = String.format(
            java.util.Locale.US,
            "%04d-%02d-%02d",
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
        savedOutfitDao.insertWearLogEntry(
            WearLogEntry(
                wornAtMillis = wornAtMillis,
                dateKey = dateKey,
                savedOutfitId = savedOutfitId,
                outfitTitle = outfitTitle,
                paletteId = paletteId,
                garmentIdsCsv = cleanIds.joinToString(","),
                occasion = occasion
            )
        )
    }

    suspend fun insertSavedOutfit(outfit: SavedOutfit): Long = withContext(Dispatchers.IO) {
        savedOutfitDao.insertSavedOutfit(outfit)
    }

    suspend fun getSavedOutfitsOnce(): List<SavedOutfit> = withContext(Dispatchers.IO) {
        savedOutfitDao.getSavedOutfitsOnce()
    }

    suspend fun deleteSavedOutfit(id: Int) {
        withContext(Dispatchers.IO) {
            savedOutfitDao.deleteSavedOutfitById(id)
        }
    }

    suspend fun getWearLogOnce(): List<WearLogEntry> = withContext(Dispatchers.IO) {
        savedOutfitDao.getWearLogOnce()
    }

    suspend fun insertWearLogEntry(entry: WearLogEntry): Long = withContext(Dispatchers.IO) {
        savedOutfitDao.insertWearLogEntry(entry)
    }

    suspend fun insertCustomPalette(palette: CustomPalette): Long = withContext(Dispatchers.IO) {
        customPaletteDao.insertCustomPalette(palette)
    }

    suspend fun getCustomPalettesOnce(): List<CustomPalette> = withContext(Dispatchers.IO) {
        customPaletteDao.getCustomPalettesOnce()
    }

    suspend fun deleteCustomPalette(rawId: Int) {
        withContext(Dispatchers.IO) {
            customPaletteDao.deleteCustomPaletteById(rawId)
            favoritePaletteDao.deleteFavoriteById(CustomPalette.CUSTOM_PALETTE_ID_OFFSET + rawId)
        }
    }

    suspend fun insertPackingTrip(trip: PackingTrip): Long = withContext(Dispatchers.IO) {
        packingTripDao.insertTrip(trip)
    }

    suspend fun insertPackingItems(items: List<PackingListItem>) {
        withContext(Dispatchers.IO) {
            packingTripDao.insertPackingItems(items)
        }
    }

    suspend fun getPackingTripsOnce(): List<PackingTrip> = withContext(Dispatchers.IO) {
        packingTripDao.getTripsOnce()
    }

    suspend fun getAllPackingItemsOnce(): List<PackingListItem> = withContext(Dispatchers.IO) {
        packingTripDao.getAllPackingItemsOnce()
    }

    suspend fun togglePackingItemPacked(itemId: Int, isPacked: Boolean) {
        withContext(Dispatchers.IO) {
            packingTripDao.updateItemPacked(itemId, isPacked)
        }
    }

    suspend fun deletePackingTrip(tripId: Int) {
        withContext(Dispatchers.IO) {
            packingTripDao.deleteItemsForTrip(tripId)
            packingTripDao.deleteTripById(tripId)
        }
    }

    suspend fun clearAllUserWardrobeData() {
        withContext(Dispatchers.IO) {
            clothingDao.deleteAllClothing()
            savedOutfitDao.deleteAllSavedOutfits()
            savedOutfitDao.deleteAllWearLogEntries()
            customPaletteDao.deleteAllCustomPalettes()
            favoritePaletteDao.clearFavorites()
            packingTripDao.deleteAllPackingItems()
            packingTripDao.deleteAllTrips()
        }
    }

    suspend fun toggleFavoritePalette(combinationId: Int): Boolean = withContext(Dispatchers.IO) {
        val currentlyFavorite = favoritePaletteDao.isFavorite(combinationId)
        if (currentlyFavorite) {
            favoritePaletteDao.deleteFavoriteById(combinationId)
            false
        } else {
            favoritePaletteDao.insertFavorite(
                FavoritePalette(
                    combinationId = combinationId,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun setFavoritePalette(combinationId: Int, isFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            if (isFavorite) {
                favoritePaletteDao.insertFavorite(
                    FavoritePalette(
                        combinationId = combinationId,
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
            } else {
                favoritePaletteDao.deleteFavoriteById(combinationId)
            }
        }
    }

    suspend fun upsertFavoritePaletteRecord(record: FavoritePalette) {
        withContext(Dispatchers.IO) {
            favoritePaletteDao.insertFavorite(record)
        }
    }

    suspend fun getFavoritePaletteIdsOnce(): List<Int> = withContext(Dispatchers.IO) {
        favoritePaletteDao.getFavoriteIdsOnce()
    }

    suspend fun getFavoritePaletteRecordsOnce(): List<FavoritePalette> = withContext(Dispatchers.IO) {
        favoritePaletteDao.getFavoriteRecordsOnce()
    }

    suspend fun updateClothingColorAndPath(
        id: Int,
        hexColor: String,
        filePath: String,
        colorGroup: String,
        thermalType: String,
        wadaColorName: String,
        inLaundry: Boolean = false,
        seasonsCsv: String = ""
    ) {
        withContext(Dispatchers.IO) {
            clothingDao.updateColorAndFilePath(
                id = id,
                hexColor = hexColor,
                filePath = filePath,
                colorGroup = colorGroup,
                thermalType = thermalType,
                wadaColorName = wadaColorName,
                inLaundry = inLaundry,
                seasonsCsv = seasonsCsv
            )
        }
    }

    suspend fun updateColorMetadata(id: Int, colorGroup: String, wadaColorName: String) {
        withContext(Dispatchers.IO) {
            clothingDao.updateColorMetadata(id, colorGroup, wadaColorName)
        }
    }

    suspend fun saveWeatherCache(info: WeatherInfo) {
        withContext(Dispatchers.IO) {
            localCacheDao.upsertCachedWeather(
                CachedWeather(
                    id = 1,
                    temperatureCelsius = info.temperatureCelsius,
                    conditionName = info.condition.name,
                    windSpeedKmh = info.windSpeedKmh,
                    fetchedAtMillis = info.fetchedAtMillis
                )
            )
        }
    }

    suspend fun getCachedWeatherInfo(): WeatherInfo? = withContext(Dispatchers.IO) {
        val cached = localCacheDao.getCachedWeatherOnce() ?: return@withContext null
        val condition = WeatherCondition.entries.firstOrNull { it.name == cached.conditionName }
            ?: WeatherCondition.PARTLY_CLOUDY
        WeatherInfo(
            temperatureCelsius = cached.temperatureCelsius,
            condition = condition,
            windSpeedKmh = cached.windSpeedKmh,
            fetchedAtMillis = cached.fetchedAtMillis,
            isFromCache = true
        )
    }

    suspend fun clearWeatherCache() {
        withContext(Dispatchers.IO) {
            localCacheDao.clearCachedWeather()
        }
    }

    fun getThemeSetting(): String {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        return prefs.getString("theme_preference", "SYSTEM") ?: "SYSTEM"
    }

    fun setThemeSetting(theme: String) {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("theme_preference", theme).apply()
    }

    fun getMonetMode(): String {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        return prefs.getString("monet_mode", "MONET") ?: "MONET"
    }

    fun setMonetMode(mode: String) {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("monet_mode", mode).apply()
    }

    fun getCategories(): List<String> {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        val catsString = prefs.getString("custom_categories", "Tops,Bottoms,Shoes,Accessories") ?: "Tops,Bottoms,Shoes,Accessories"
        return catsString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun saveCategories(categories: List<String>) {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        prefs.edit().putString("custom_categories", categories.joinToString(",")).apply()
    }

    fun getWeatherSuggestionsEnabled(): Boolean {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        return prefs.getBoolean("weather_suggestions_enabled", false)
    }

    fun setWeatherSuggestionsEnabled(enabled: Boolean) {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("weather_suggestions_enabled", enabled).apply()
    }

    fun getShowStartupAskPrompt(): Boolean {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        return prefs.getBoolean("show_startup_ask_prompt", true)
    }

    fun setShowStartupAskPrompt(enabled: Boolean) {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("show_startup_ask_prompt", enabled).apply()
    }

    fun getAppLanguageTag(): String? {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        return prefs.getString(com.example.util.AppLocaleManager.PREF_LANGUAGE_KEY, null)
    }

    fun setAppLanguageTag(tag: String?) {
        val prefs = context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (tag.isNullOrBlank()) {
                remove(com.example.util.AppLocaleManager.PREF_LANGUAGE_KEY)
            } else {
                putString(com.example.util.AppLocaleManager.PREF_LANGUAGE_KEY, tag)
            }
        }.apply()
        com.example.util.AppLocaleManager.fromTag(tag)?.let { lang ->
            com.example.util.AppLocaleManager.syncRuntimeLocale(
                context = context,
                language = lang,
                syncSystemLocaleManager = false
            )
        }
    }

    fun preloadLanguageDictionary(language: com.example.util.SupportedLanguage) {
        com.example.util.WadaColorLocalizer.ensureLoaded(context, language)
    }

    fun resolveInitialLanguage(): com.example.util.SupportedLanguage {
        val resolved = com.example.util.AppLocaleManager.resolvePreferredLanguage(context)
        com.example.util.WadaColorLocalizer.ensureLoaded(context, resolved)
        com.example.util.AppLocaleManager.syncRuntimeLocale(
            context = context,
            language = resolved,
            syncSystemLocaleManager = false
        )
        return resolved
    }

    private var cachedColors: List<WadaColor>? = null

    /**
     * Cache-aside loader for all 143 Sanzo Wada dictionary colors:
     * 1. Returns in-memory cache if already hydrated.
     * 2. Reads from Room SQLite (`cached_wada_colors`) if populated.
     * 3. Parses bundled JSON assets and persists them into Room SQLite for future offline use.
     */
    suspend fun loadWadaColors(): List<WadaColor> = withContext(Dispatchers.IO) {
        cachedColors?.let { return@withContext it }

        try {
            val dbCached = localCacheDao.getCachedWadaColorsOnce()
            if (dbCached.isNotEmpty()) {
                val mapped = dbCached.map { entity ->
                    WadaColor(
                        index = entity.colorIndex,
                        name = entity.name,
                        hex = entity.hex,
                        combinations = entity.combinationsCsv
                            .split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                    )
                }
                cachedColors = mapped
                return@withContext mapped
            }
        } catch (_: Exception) {
            // Fall through to asset load if DB cache read fails
        }

        try {
            val jsonString = context.assets.open("wada_colors.json").bufferedReader().use { it.readText() }
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            val listType = Types.newParameterizedType(List::class.java, WadaColor::class.java)
            val adapter = moshi.adapter<List<WadaColor>>(listType)
            val colors = adapter.fromJson(jsonString) ?: emptyList()

            if (colors.isNotEmpty()) {
                try {
                    localCacheDao.insertWadaColors(
                        colors.map { color ->
                            CachedWadaColor(
                                colorIndex = color.index,
                                name = color.name,
                                hex = color.hex,
                                combinationsCsv = color.combinations.joinToString(","),
                                colorGroup = ColorGroupClassifier.classifyHex(color.hex).label
                            )
                        }
                    )
                } catch (_: Exception) {
                }
            }

            cachedColors = colors
            colors
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Parse and load pre-packaged Sanzo Wada combinations from local Assets folder / Room-cached colors.
     */
    suspend fun loadWadaCombinations(): List<WadaCombination> = withContext(Dispatchers.IO) {
        try {
            val colors = loadWadaColors()

            val comboMap = mutableMapOf<Int, MutableList<WadaColor>>()
            for (color in colors) {
                for (comboId in color.combinations) {
                    comboMap.getOrPut(comboId) { mutableListOf() }.add(color)
                }
            }

            comboMap.map { (id, comboColors) ->
                val hexColors = comboColors.map { it.hex }
                val part = when {
                    id <= 120 -> 1
                    id <= 240 -> 2
                    else -> 3
                }
                val name = comboColors.joinToString(" • ") { it.name }
                val description = "A historical ${comboColors.size}-color palette compiled from Sanzo Wada's 1930s color dictionary."
                WadaCombination(
                    id = id,
                    name = name,
                    colors = hexColors,
                    part = part,
                    description = description
                )
            }.sortedBy { it.id }
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                val jsonString = context.assets.open("wada_combinations.json").bufferedReader().use { it.readText() }
                val moshi = Moshi.Builder()
                    .add(KotlinJsonAdapterFactory())
                    .build()
                val listType = Types.newParameterizedType(List::class.java, WadaCombination::class.java)
                val adapter = moshi.adapter<List<WadaCombination>>(listType)
                adapter.fromJson(jsonString) ?: emptyList()
            } catch (ex: Exception) {
                ex.printStackTrace()
                emptyList()
            }
        }
    }
}
