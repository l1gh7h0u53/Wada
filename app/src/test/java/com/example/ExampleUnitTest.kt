package com.example

import com.example.data.WadaCombination
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import kotlin.random.Random

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun dailyInspirationSeed_isConsistentPerDayAndVariesAcrossDays() {
    val combinations = (1..348).map { id ->
      WadaCombination(
        id = id,
        name = "Palette $id",
        colors = listOf("#1D2A44", "#E5BFB1"),
        part = 1,
        description = "Sample $id"
      )
    }

    fun pickFor(year: Int, dayOfYear: Int): WadaCombination {
      val seed = year * 1000L + dayOfYear
      return combinations[Random(seed).nextInt(combinations.size)]
    }

    val nov25First = pickFor(2026, 329)
    val nov25Second = pickFor(2026, 329)
    val nov26 = pickFor(2026, 330)

    assertEquals(nov25First.id, nov25Second.id)
    assertNotEquals(nov25First.id, nov26.id)
  }

  @Test
  fun exactColorAndRotationNormalization_isConsistent() {
    fun normalizeRotation(deg: Int): Int = ((deg % 360) + 360) % 360

    assertEquals(0, normalizeRotation(0))
    assertEquals(90, normalizeRotation(90))
    assertEquals(270, normalizeRotation(-90))
    assertEquals(0, normalizeRotation(360))
    assertEquals(180, normalizeRotation(540))

    val parsed = com.example.util.ColorUtils.parseSafeColor("#4e6d53")
    assertEquals("#4E6D53", com.example.util.ColorUtils.toHexString(parsed))

    val shorthand = com.example.util.ColorUtils.parseSafeColor("abc")
    assertEquals("#AABBCC", com.example.util.ColorUtils.toHexString(shorthand))
  }

  @Test
  fun primaryColorGroupClassifier_mapsExpectedGroups() {
    assertEquals(com.example.util.PrimaryColorGroup.BLUE, com.example.util.ColorGroupClassifier.classifyHex("#1E2C3D"))
    assertEquals(com.example.util.PrimaryColorGroup.GREEN, com.example.util.ColorGroupClassifier.classifyHex("#4E6D53"))
    assertEquals(com.example.util.PrimaryColorGroup.RED, com.example.util.ColorGroupClassifier.classifyHex("#C9303E"))
    assertEquals(com.example.util.PrimaryColorGroup.BROWN, com.example.util.ColorGroupClassifier.classifyHex("#7A5238"))
    assertEquals(com.example.util.PrimaryColorGroup.BLACK, com.example.util.ColorGroupClassifier.classifyHex("#151414"))
    assertEquals(com.example.util.PrimaryColorGroup.WHITE, com.example.util.ColorGroupClassifier.classifyHex("#F5F3EE"))
    assertEquals(com.example.util.PrimaryColorGroup.GRAY, com.example.util.ColorGroupClassifier.classifyHex("#808080"))
    assertEquals(com.example.util.PrimaryColorGroup.YELLOW, com.example.util.ColorGroupClassifier.classifyHex("#E6B830"))
  }

  @Test
  fun weatherOutfitAdvisor_suggestsWeatherAwareMatches() {
    val clothes = listOf(
      com.example.data.ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#F4F0E8", colorGroup = "White"),
      com.example.data.ClothingItem(id = 2, filePath = "", category = "Tops", hexColor = "#1E2C3D", colorGroup = "Blue"),
      com.example.data.ClothingItem(id = 3, filePath = "", category = "Bottoms", hexColor = "#3B3633", colorGroup = "Black")
    )
    val combo = WadaCombination(
      id = 1,
      name = "Wada Test",
      colors = listOf("#1E2C3D", "#F4F0E8"),
      part = 1,
      description = "Test"
    )

    val coldRain = com.example.util.WeatherInfo(
      temperatureCelsius = 7.0,
      condition = com.example.util.WeatherService.mapWmoCodeToCondition(61),
      windSpeedKmh = 14.0
    )
    val warmClear = com.example.util.WeatherInfo(
      temperatureCelsius = 28.0,
      condition = com.example.util.WeatherService.mapWmoCodeToCondition(0),
      windSpeedKmh = 6.0
    )

    val coldMatches = com.example.util.WeatherOutfitAdvisor.suggestMatches(clothes, combo, coldRain)
    val warmMatches = com.example.util.WeatherOutfitAdvisor.suggestMatches(clothes, combo, warmClear)

    assertEquals(2, coldMatches.size)
    assertEquals(2, coldMatches.first { it.item.category == "Tops" }.item.id)
    assertEquals(1, warmMatches.first { it.item.category == "Tops" }.item.id)
    assertTrue(com.example.util.WeatherOutfitAdvisor.buildAdvice(coldRain).contains("Rain"))
  }

  @Test
  fun weatherOutfitAdvisor_respectsThermalTypeToggle() {
    // Even if a light-colored cream sweater is WARM and a dark navy t-shirt is LIGHT,
    // the weather advisor must pick WARM in cold weather and LIGHT in hot weather.
    val clothes = listOf(
      com.example.data.ClothingItem(
        id = 10,
        filePath = "",
        category = "Tops",
        hexColor = "#F4F0E8",
        colorGroup = "White",
        thermalType = "WARM"
      ),
      com.example.data.ClothingItem(
        id = 11,
        filePath = "",
        category = "Tops",
        hexColor = "#1E2C3D",
        colorGroup = "Blue",
        thermalType = "LIGHT"
      )
    )
    val combo = WadaCombination(
      id = 1,
      name = "Wada Contrast",
      colors = listOf("#1E2C3D", "#F4F0E8"),
      part = 1,
      description = "Test"
    )

    val freezing = com.example.util.WeatherInfo(
      temperatureCelsius = 4.0,
      condition = com.example.util.WeatherCondition.SNOW,
      windSpeedKmh = 18.0
    )
    val normalMild = com.example.util.WeatherInfo(
      temperatureCelsius = 18.0,
      condition = com.example.util.WeatherCondition.PARTLY_CLOUDY,
      windSpeedKmh = 10.0
    )
    val hotSummer = com.example.util.WeatherInfo(
      temperatureCelsius = 30.0,
      condition = com.example.util.WeatherCondition.CLEAR,
      windSpeedKmh = 5.0
    )

    val coldPick = com.example.util.WeatherOutfitAdvisor.suggestMatches(clothes, combo, freezing).first()
    val normalPick = com.example.util.WeatherOutfitAdvisor.suggestMatches(clothes, combo, normalMild).first()
    val hotPick = com.example.util.WeatherOutfitAdvisor.suggestMatches(clothes, combo, hotSummer).first()

    assertEquals(10, coldPick.item.id)
    assertTrue(coldPick.reason.contains("Warm"))
    assertEquals(11, normalPick.item.id)
    assertTrue(normalPick.reason.contains("Light"))
    assertEquals(11, hotPick.item.id)
    assertTrue(hotPick.reason.contains("Light"))
  }

  @Test
  fun offlineColorCachingAndSearch_worksWithoutNetwork() {
    val wadaPalette = listOf(
      com.example.data.WadaColor(index = 1, name = "Indigo", hex = "#1E2C3D", combinations = listOf(1)),
      com.example.data.WadaColor(index = 2, name = "Andover Green", hex = "#4E6D53", combinations = listOf(1))
    )

    val label = com.example.util.WadaColorRegistry.buildSearchableWadaLabel("#1E2C3D", wadaPalette)
    assertTrue(label.contains("Indigo"))
    assertTrue(label.contains("Kon"))

    assertTrue(com.example.util.WadaColorRegistry.matchesWadaColorSearch("#1E2C3D", "#1E2C", wadaPalette))
    assertTrue(com.example.util.WadaColorRegistry.matchesWadaColorSearch("#1E2C3D", "Kon", wadaPalette))
    assertFalse(com.example.util.WadaColorRegistry.matchesWadaColorSearch("#1E2C3D", "Moegi", wadaPalette))

    val cachedWeather = com.example.util.WeatherInfo(
      temperatureCelsius = 19.0,
      condition = com.example.util.WeatherCondition.PARTLY_CLOUDY,
      windSpeedKmh = 8.0,
      isFromCache = true
    )
    assertTrue(cachedWeather.isFromCache)
  }

  @Test
  fun recreatablePaletteMatcher_enforcesSingleItemPerCategoryAndDeltaE() {
    val twoTopsOnly = listOf(
      com.example.data.ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#1D2A44"),
      com.example.data.ClothingItem(id = 2, filePath = "", category = "Tops", hexColor = "#E5BFB1")
    )
    val twoColorPalette = WadaCombination(
      id = 1,
      name = "Navy & Peach",
      colors = listOf("#1D2A44", "#E5BFB1"),
      part = 1,
      description = "Two colors"
    )
    val threeColorPalette = WadaCombination(
      id = 2,
      name = "Triad",
      colors = listOf("#1D2A44", "#E5BFB1", "#BA7A5E"),
      part = 1,
      description = "Three colors"
    )
    val unreachablePalette = WadaCombination(
      id = 3,
      name = "Neon Green",
      colors = listOf("#1D2A44", "#00FF00"),
      part = 1,
      description = "Missing neon green"
    )

    // Two Tops cannot recreate a 2-color palette because categories must be unique (no 2 Tops!)
    assertTrue(
      com.example.util.RecreatablePaletteMatcher.findRecreatablePalettes(
        clothes = twoTopsOnly,
        combinations = listOf(twoColorPalette, threeColorPalette, unreachablePalette)
      ).isEmpty()
    )

    // With 1 Top, 1 Bottom, and 1 Shoes, both 2-color and 3-color palettes match with 1 item per category
    val balancedCloset = listOf(
      com.example.data.ClothingItem(id = 10, filePath = "", category = "Shoes", hexColor = "#BA7A5E"),
      com.example.data.ClothingItem(id = 11, filePath = "", category = "Bottoms", hexColor = "#E5BFB1"),
      com.example.data.ClothingItem(id = 12, filePath = "", category = "Tops", hexColor = "#1D2A44")
    )

    val matches = com.example.util.RecreatablePaletteMatcher.findRecreatablePalettes(
      clothes = balancedCloset,
      combinations = listOf(twoColorPalette, threeColorPalette, unreachablePalette)
    )

    assertEquals(2, matches.size)
    assertTrue(matches.none { it.combination.id == 3 })

    val triadMatch = matches.first { it.combination.id == 2 }
    assertEquals(3, triadMatch.matchedPieces.size)
    // Ordered canonically: Tops, Bottoms, Shoes
    assertEquals(listOf("Tops", "Bottoms", "Shoes"), triadMatch.matchedPieces.map { it.category })
    // Every piece is a distinct garment ID
    assertEquals(3, triadMatch.matchedPieces.map { it.item.id }.toSet().size)
  }

  @Test
  fun recreatablePaletteMatcher_resolvesConflictingSlotsWithBacktracking() {
    // Top is close to both #1D2A44 and #22304A, Bottom is close to #22304A only.
    // Solver should assign Bottom -> #22304A and Top -> #1D2A44 instead of greedily failing.
    val closet = listOf(
      com.example.data.ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#1D2A44"),
      com.example.data.ClothingItem(id = 2, filePath = "", category = "Bottoms", hexColor = "#253450")
    )
    val palette = WadaCombination(
      id = 10,
      name = "Tonal Navy",
      colors = listOf("#1D2A44", "#22304A"),
      part = 1,
      description = "Close navy pair"
    )

    val matches = com.example.util.RecreatablePaletteMatcher.findRecreatablePalettes(
      clothes = closet,
      combinations = listOf(palette)
    )

    assertEquals(1, matches.size)
    assertEquals(listOf("Tops", "Bottoms"), matches.first().matchedPieces.map { it.category })
  }

  @Test
  fun recreatablePaletteMatcher_sortsPalettesNumericallyById() {
    val closet = listOf(
      com.example.data.ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#1D2A44"),
      com.example.data.ClothingItem(id = 2, filePath = "", category = "Bottoms", hexColor = "#E5BFB1")
    )
    // Palette #183 is an exact match (Delta-E = 0), while #2 and #42 have slightly higher Delta-E.
    // Results must still be ordered numerically: #2, #42, #183.
    val p183 = WadaCombination(id = 183, name = "Exact 183", colors = listOf("#1D2A44", "#E5BFB1"), part = 2, description = "")
    val p42 = WadaCombination(id = 42, name = "Close 42", colors = listOf("#202E4A", "#E2BCB0"), part = 1, description = "")
    val p2 = WadaCombination(id = 2, name = "Close 2", colors = listOf("#253450", "#DFB7AA"), part = 1, description = "")

    val matches = com.example.util.RecreatablePaletteMatcher.findRecreatablePalettes(
      clothes = closet,
      combinations = listOf(p183, p42, p2)
    )

    assertEquals(listOf(2, 42, 183), matches.map { it.combination.id })
  }

  @Test
  fun wadaColorRegistry_filterCombinations_matchesByIdAndColorNames() {
    val wadaColors = listOf(
      com.example.data.WadaColor(index = 1, name = "Indigo", hex = "#1D2A44", combinations = listOf(1, 42)),
      com.example.data.WadaColor(index = 2, name = "Hermosa Pink", hex = "#E5BFB1", combinations = listOf(1)),
      com.example.data.WadaColor(index = 3, name = "Andover Green", hex = "#4E6D53", combinations = listOf(42, 142)),
      com.example.data.WadaColor(index = 4, name = "Ivory", hex = "#F5F3EE", combinations = listOf(142))
    )
    val combos = listOf(
      WadaCombination(id = 1, name = "Classic", colors = listOf("#1D2A44", "#E5BFB1"), part = 1, description = ""),
      WadaCombination(id = 42, name = "Forest Indigo", colors = listOf("#1D2A44", "#4E6D53"), part = 2, description = ""),
      WadaCombination(id = 142, name = "Pine Mist", colors = listOf("#4E6D53", "#F5F3EE"), part = 3, description = "")
    )

    // Exact ID ranks #42 first before #142
    val byId = com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "42")
    assertEquals(listOf(42, 142), byId.map { it.id })

    // #42 prefix works cleanly too
    val byHashId = com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "#1")
    assertEquals(1, byHashId.first().id)

    // Search by Wada color name or Japanese romaji name
    val byIndigo = com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "Indigo")
    assertEquals(listOf(1, 42), byIndigo.map { it.id })

    val bySakura = com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "Sakura")
    assertEquals(listOf(1), bySakura.map { it.id })

    val byMatsuba = com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "Matsuba")
    assertEquals(listOf(42, 142), byMatsuba.map { it.id })

    // Multi-token color query matches combinations containing both colors
    val multiColor = com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "Indigo Andover")
    assertEquals(listOf(42), multiColor.map { it.id })

    // Searching by ID must NOT falsely match hex codes containing those digits
    val comboWith42InHex = WadaCombination(
      id = 99,
      name = "Hex42Trap",
      colors = listOf("#1D2A42", "#F5F3EE"),
      part = 1,
      description = "4200 test"
    )
    val strictById = com.example.util.WadaColorRegistry.filterCombinations(
      combos + comboWith42InHex,
      wadaColors,
      "42"
    )
    assertEquals(listOf(42, 142), strictById.map { it.id })

    // Multi-ID query returns only those IDs
    val multiIds = com.example.util.WadaColorRegistry.filterCombinations(
      combos + comboWith42InHex,
      wadaColors,
      "1, 99"
    )
    assertEquals(listOf(1, 99), multiIds.map { it.id })

    // Numeric input cap at 349
    assertEquals("348", com.example.util.WadaColorRegistry.sanitizePaletteSearchInput("348"))
    assertEquals("349", com.example.util.WadaColorRegistry.sanitizePaletteSearchInput("349"))
    assertEquals("349", com.example.util.WadaColorRegistry.sanitizePaletteSearchInput("350"))
    assertEquals("#349", com.example.util.WadaColorRegistry.sanitizePaletteSearchInput("#999"))
    assertEquals("Indigo 500", com.example.util.WadaColorRegistry.sanitizePaletteSearchInput("Indigo 500"))
    assertTrue(com.example.util.WadaColorRegistry.isPaletteIdLimitExceeded("349"))
    assertTrue(com.example.util.WadaColorRegistry.isPaletteIdLimitExceeded("#349"))
    assertFalse(com.example.util.WadaColorRegistry.isPaletteIdLimitExceeded("348"))
    assertFalse(com.example.util.WadaColorRegistry.isPaletteIdLimitExceeded("347"))

    // Empty query returns everything unchanged
    assertEquals(3, com.example.util.WadaColorRegistry.filterCombinations(combos, wadaColors, "   ").size)
  }

  @Test
  fun wadaColorRegistry_sortCombinations_supportsFrequencyAndHue() {
    val red = "#E02020"      // ~0 deg Red
    val green = "#20C040"    // ~133 deg Green
    val blue = "#2040E0"     // ~228 deg Blue
    val gray = "#808080"     // Neutral

    val wadaColors = listOf(
      com.example.data.WadaColor(index = 1, name = "Red", hex = red, combinations = listOf(1)),
      com.example.data.WadaColor(index = 2, name = "Green", hex = green, combinations = (1..10).toList()),
      com.example.data.WadaColor(index = 3, name = "Blue", hex = blue, combinations = (1..5).toList()),
      com.example.data.WadaColor(index = 4, name = "Gray", hex = gray, combinations = listOf(4))
    )

    val pRedRare = WadaCombination(id = 1, name = "Rare Red", colors = listOf(red), part = 1, description = "")
    val pGreenFrequent = WadaCombination(id = 2, name = "Frequent Green", colors = listOf(green), part = 1, description = "")
    val pBlueMid = WadaCombination(id = 3, name = "Mid Blue", colors = listOf(blue), part = 1, description = "")
    val pNeutral = WadaCombination(id = 4, name = "Neutral Gray", colors = listOf(gray), part = 1, description = "")
    val input = listOf(pRedRare, pGreenFrequent, pBlueMid, pNeutral)

    // 1. Default Numeric preserves input order
    assertEquals(
      listOf(1, 2, 3, 4),
      com.example.util.WadaColorRegistry.sortCombinations(input, wadaColors, com.example.util.PaletteSortMode.NUMERIC).map { it.id }
    )

    // 2. Most Frequent Colors ranks Green (10) -> Blue (5) -> Red (1) -> Gray (1, higher id)
    assertEquals(
      listOf(2, 3, 1, 4),
      com.example.util.WadaColorRegistry.sortCombinations(input, wadaColors, com.example.util.PaletteSortMode.MOST_FREQUENT_COLORS).map { it.id }
    )

    // 3. Color Hue orders Red (~0°) -> Green (~133°) -> Blue (~228°), with Neutral-only placed cleanly after chromatic palettes
    assertEquals(
      listOf(1, 2, 3, 4),
      com.example.util.WadaColorRegistry.sortCombinations(input, wadaColors, com.example.util.PaletteSortMode.COLOR_HUE).map { it.id }
    )
    val reversedForHue = listOf(pNeutral, pBlueMid, pGreenFrequent, pRedRare)
    assertEquals(
      listOf(1, 2, 3, 4),
      com.example.util.WadaColorRegistry.sortCombinations(reversedForHue, wadaColors, com.example.util.PaletteSortMode.COLOR_HUE).map { it.id }
    )
  }

  @Test
  fun localeResolution_matchesDeviceLocalesAndFallbacksCorrectly() {
    assertEquals(28, com.example.util.SupportedLanguage.entries.size)

    // Saved preference overrides device locale
    assertEquals(
      com.example.util.SupportedLanguage.JA,
      com.example.util.AppLocaleManager.resolveLanguage("ja", java.util.Locale.ENGLISH)
    )

    // Chinese Traditional & Simplified disambiguation
    assertEquals(
      com.example.util.SupportedLanguage.ZH_HANT,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.TRADITIONAL_CHINESE)
    )
    assertEquals(
      com.example.util.SupportedLanguage.ZH_HANT,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("zh-HK"))
    )
    assertEquals(
      com.example.util.SupportedLanguage.ZH_HANS,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.SIMPLIFIED_CHINESE)
    )

    // Filipino/Tagalog & Norwegian variants
    assertEquals(
      com.example.util.SupportedLanguage.FIL,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("tl-PH"))
    )
    assertEquals(
      com.example.util.SupportedLanguage.NB,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("nn-NO"))
    )
    assertEquals(
      com.example.util.SupportedLanguage.NB,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("no"))
    )

    // RTL & unsupported locale fallback to English
    assertEquals(
      com.example.util.SupportedLanguage.AR,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("ar-AE"))
    )
    assertEquals(
      com.example.util.SupportedLanguage.FA,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("fa-IR"))
    )
    assertEquals(
      com.example.util.SupportedLanguage.EN,
      com.example.util.AppLocaleManager.resolveLanguage(null, java.util.Locale.forLanguageTag("sw-KE"))
    )
  }

  @Test
  fun supportedLanguages_rtlFlagsAndCollatorSortingWorkAcrossLocales() {
    val rtlLangs = com.example.util.SupportedLanguage.entries.filter { it.isRtl }.toSet()
    assertEquals(
      setOf(com.example.util.SupportedLanguage.AR, com.example.util.SupportedLanguage.FA),
      rtlLangs
    )

    val englishSorted = com.example.util.AppLocaleManager.sortLanguagesAlphabetically(
      languages = com.example.util.SupportedLanguage.entries,
      activeLanguage = com.example.util.SupportedLanguage.EN,
      localizedNameProvider = { it.englishName }
    )
    assertEquals(com.example.util.SupportedLanguage.AR, englishSorted.first())
    assertEquals(com.example.util.SupportedLanguage.VI, englishSorted.last())

    val customFrenchNames = mapOf(
      com.example.util.SupportedLanguage.DE to "Allemand",
      com.example.util.SupportedLanguage.EN to "Anglais",
      com.example.util.SupportedLanguage.ES to "Espagnol",
      com.example.util.SupportedLanguage.AR to "Arabe"
    )
    val frenchSubset = com.example.util.AppLocaleManager.sortLanguagesAlphabetically(
      languages = customFrenchNames.keys.toList(),
      activeLanguage = com.example.util.SupportedLanguage.FR,
      localizedNameProvider = { customFrenchNames.getValue(it) }
    )
    assertEquals(
      listOf(
        com.example.util.SupportedLanguage.DE,
        com.example.util.SupportedLanguage.EN,
        com.example.util.SupportedLanguage.AR,
        com.example.util.SupportedLanguage.ES
      ),
      frenchSubset
    )
  }

  @Test
  fun all27WadaDictionaries_loadCleanlyCoverAllColorsAndPreserveKanjiBadges() {
    val wadaColorsFile = listOf(
      java.io.File("src/main/assets/wada_colors.json"),
      java.io.File("app/src/main/assets/wada_colors.json")
    ).first { it.exists() }
    val moshi = com.squareup.moshi.Moshi.Builder()
      .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
      .build()
    val listType = com.squareup.moshi.Types.newParameterizedType(
      List::class.java,
      com.example.data.WadaColor::class.java
    )
    val parsedColors = moshi.adapter<List<com.example.data.WadaColor>>(listType)
      .fromJson(wadaColorsFile.readText())
      .orEmpty()
    val allColorNames = parsedColors.map { it.name }.distinct() + "Wada Neutral"

    val expectedFamilies = listOf(
      "Red", "Orange", "Yellow", "Green", "Blue", "Purple",
      "Pink", "Brown", "Black", "White", "Gray", "Neutral"
    )
    val expectedLoreKeys = listOf(
      "kon", "ai", "moegi", "yamabuki", "beni", "sumi",
      "sakura", "asagi", "sienna", "fuji", "akane", "rikyu", "wada"
    )

    val nonEnglish = com.example.util.SupportedLanguage.entries.filter { it != com.example.util.SupportedLanguage.EN }
    assertEquals(27, nonEnglish.size)

    for (lang in nonEnglish) {
      val dict = com.example.util.WadaColorLocalizer.ensureLoaded(null, lang)
      assertNotNull("Missing dictionary for ${lang.tag}", dict)
      dict!!

      for (colorName in allColorNames) {
        assertTrue(
          "Missing color '$colorName' in ${lang.tag}",
          dict.colors.containsKey(colorName) && dict.colors[colorName]!!.isNotBlank()
        )
      }
      for (family in expectedFamilies) {
        assertTrue(
          "Missing family '$family' in ${lang.tag}",
          dict.families.containsKey(family) && dict.families[family]!!.isNotBlank()
        )
      }
      assertTrue("Insufficient meanings in ${lang.tag}", dict.meanings.size >= 34)
      for (loreKey in expectedLoreKeys) {
        val entry = dict.lore[loreKey]
        assertNotNull("Missing lore '$loreKey' in ${lang.tag}", entry)
        assertTrue("Blank lore history for '$loreKey' in ${lang.tag}", entry!!.history.isNotBlank())
      }
    }

    // Verify Kanji badge stays intact when translating Sanzo Wada color details
    val deepIndigo = com.example.data.WadaColor(index = 1, name = "Deep Indigo", hex = "#1D2A44", combinations = listOf(1))
    val arDetails = com.example.util.WadaColorRegistry.resolveTraditionalDetails(
      color = deepIndigo,
      language = com.example.util.SupportedLanguage.AR
    )
    assertEquals("紺", arDetails.japaneseKanji)
    assertEquals("نيلي عميق", arDetails.wadaName)

    val jaDetails = com.example.util.WadaColorRegistry.resolveTraditionalDetails(
      color = deepIndigo,
      language = com.example.util.SupportedLanguage.JA
    )
    assertEquals("紺", jaDetails.japaneseKanji)
    assertNotEquals("Deep Indigo", jaDetails.wadaName)
  }

  @Test
  fun bidiIsolation_wrapsMixedRtlRunsSafelyAndKeepsLtrClean() {
    val ltr = com.example.util.AppLocaleManager.ltrIsolate("#1D2A44")
    assertEquals("\u2066#1D2A44\u2069", ltr)

    val rtl = com.example.util.AppLocaleManager.rtlIsolate("نيلي")
    assertEquals("\u2067نيلي\u2069", rtl)

    val fsi = com.example.util.AppLocaleManager.firstStrongIsolate("Kon • 紺")
    assertEquals("\u2068Kon • 紺\u2069", fsi)

    // Exact plain output preserved for LTR Japanese/English
    assertEquals(
      "Kon • 紺",
      com.example.util.AppLocaleManager.formatBidiSeparated(
        listOf("Kon", "紺"),
        com.example.util.SupportedLanguage.JA
      )
    )

    // Both segments isolated for RTL Arabic/Persian
    assertEquals(
      "\u2068نيلي عميق\u2069 • \u2068紺\u2069",
      com.example.util.AppLocaleManager.formatBidiSeparated(
        listOf("نيلي عميق", "紺"),
        com.example.util.SupportedLanguage.AR
      )
    )

    // Pure JVM safety fallback never crashes
    val wrapped = com.example.util.AppLocaleManager.formatWithSystemBidiFormatter(
      "21°C / 70°F",
      com.example.util.SupportedLanguage.AR
    )
    assertTrue(wrapped.contains("21°C / 70°F"))
  }

  @Test
  fun directionalCanvasMath_reversesSegmentsSlidersAndGaugeSweepInRtl() {
    val ltrSegments = com.example.ui.components.computePaletteBarSegments(
      colorCount = 3,
      totalWidth = 300f,
      isRtl = false,
      overlapPx = 0f
    )
    assertEquals(0f, ltrSegments[0].left, 0.01f)
    assertEquals(200f, ltrSegments[2].left, 0.01f)

    val rtlSegments = com.example.ui.components.computePaletteBarSegments(
      colorCount = 3,
      totalWidth = 300f,
      isRtl = true,
      overlapPx = 0f
    )
    assertEquals(200f, rtlSegments[0].left, 0.01f)
    assertEquals(100f, rtlSegments[1].left, 0.01f)
    assertEquals(0f, rtlSegments[2].left, 0.01f)

    // Slider progress: physical right = 1f in LTR, physical right = 0f in RTL
    assertEquals(1f, com.example.ui.components.computeSliderFractionFromPointerX(300f, 300f, isRtl = false), 0.001f)
    assertEquals(0f, com.example.ui.components.computeSliderFractionFromPointerX(300f, 300f, isRtl = true), 0.001f)
    assertEquals(1f, com.example.ui.components.computeSliderFractionFromPointerX(0f, 300f, isRtl = true), 0.001f)

    assertEquals(150, com.example.ui.components.computeSliderThumbOffsetPx(0.75f, 200f, isRtl = false))
    assertEquals(50, com.example.ui.components.computeSliderThumbOffsetPx(0.75f, 200f, isRtl = true))

    // Circular gauge sweep: clockwise in LTR (+), counter-clockwise in RTL (-)
    assertEquals(180f, com.example.ui.components.computeGaugeSweepAngle(0.5f, isRtl = false), 0.01f)
    assertEquals(-180f, com.example.ui.components.computeGaugeSweepAngle(0.5f, isRtl = true), 0.01f)
  }

  @Test
  fun systemAccessibilityBridge_mapsDaltonizerAndReducedMotionFlagsAccurately() {
    assertEquals(
      com.example.util.DaltonizerMode.OFF,
      com.example.util.SystemAccessibilityBridge.mapDaltonizerMode(enabled = false, rawMode = 12)
    )
    assertEquals(
      com.example.util.DaltonizerMode.MONOCHROMACY,
      com.example.util.SystemAccessibilityBridge.mapDaltonizerMode(enabled = true, rawMode = 0)
    )
    assertEquals(
      com.example.util.DaltonizerMode.PROTANOMALY,
      com.example.util.SystemAccessibilityBridge.mapDaltonizerMode(enabled = true, rawMode = 11)
    )
    assertEquals(
      com.example.util.DaltonizerMode.DEUTERANOMALY,
      com.example.util.SystemAccessibilityBridge.mapDaltonizerMode(enabled = true, rawMode = 12)
    )
    assertEquals(
      com.example.util.DaltonizerMode.TRITANOMALY,
      com.example.util.SystemAccessibilityBridge.mapDaltonizerMode(enabled = true, rawMode = 13)
    )

    assertFalse(com.example.util.SystemAccessibilityBridge.isMotionReducedFromScales(1f, 1f))
    assertTrue(com.example.util.SystemAccessibilityBridge.isMotionReducedFromScales(0f, 1f))
    assertTrue(com.example.util.SystemAccessibilityBridge.isMotionReducedFromScales(1f, 0f))
  }

  @Test
  fun colorUtils_accessibilityContrastToneAndHighContrastSchemeWorkProperly() {
    val lightPaper = androidx.compose.ui.graphics.Color(0xFFFBF8F2)
    val darkInk = androidx.compose.ui.graphics.Color(0xFF191614)
    val midOlive = androidx.compose.ui.graphics.Color(0xFF8C9E7A)

    assertEquals(com.example.util.ColorUtils.LuminanceTone.LIGHT, com.example.util.ColorUtils.classifyTone(lightPaper))
    assertEquals(com.example.util.ColorUtils.LuminanceTone.DARK, com.example.util.ColorUtils.classifyTone(darkInk))
    assertEquals(com.example.util.ColorUtils.LuminanceTone.MEDIUM, com.example.util.ColorUtils.classifyTone(midOlive))

    assertTrue(com.example.util.ColorUtils.contrastRatio(lightPaper, darkInk) >= 15.0)
    assertEquals(1.0, com.example.util.ColorUtils.contrastRatio(midOlive, midOlive), 0.001)

    // Under high-contrast mode, a low-contrast outline escalates to contrasting charcoal/white
    val faintGray = androidx.compose.ui.graphics.Color(0xFFEAE4DC)
    val normalBorder = com.example.util.ColorUtils.ensureHighContrastBorderColor(
      surfaceColor = lightPaper,
      preferredColor = faintGray,
      highContrastEnabled = false,
      defaultAlpha = 0.45f
    )
    assertEquals(0.45f, normalBorder.alpha, 0.01f)

    val highContrastBorder = com.example.util.ColorUtils.ensureHighContrastBorderColor(
      surfaceColor = lightPaper,
      preferredColor = faintGray,
      highContrastEnabled = true,
      defaultAlpha = 0.45f
    )
    assertTrue(com.example.util.ColorUtils.contrastRatio(highContrastBorder, lightPaper) >= 7.0)

    val hcLight = com.example.util.ColorUtils.highContrastColorScheme(
      androidx.compose.material3.lightColorScheme(),
      darkTheme = false
    )
    assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), hcLight.onSurface)

    val hcDark = com.example.util.ColorUtils.highContrastColorScheme(
      androidx.compose.material3.darkColorScheme(),
      darkTheme = true
    )
    assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), hcDark.onSurface)
  }
}
