package com.example

import android.content.Context
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ClothingItem
import com.example.data.ClothingRepository
import com.example.data.CustomPalette
import com.example.data.PackingTrip
import com.example.data.SavedOutfit
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.data.WardrobeSeason
import com.example.ui.screens.outfit.OutfitCanvasScreen
import com.example.ui.screens.wardrobe.WardrobeClosetScreen
import com.example.util.CapsulePackingBuilder
import com.example.util.ColorGapAnalyzer
import com.example.util.PaletteExportHelper
import com.example.util.ProvideAdaptiveLayout
import com.example.util.ProvideSystemAccessibility
import com.example.util.WardrobeBackupManager
import com.example.viewmodel.WardrobeViewModel
import com.example.viewmodel.WardrobeViewModelFactory
import com.example.widget.WadaDailyGlanceWidget
import com.example.widget.WadaWidgetSnapshot
import com.example.widget.WadaWidgetSnapshotStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.screens.MainScreen
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OfflineFeaturesSuiteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: ClothingRepository
    private lateinit var viewModelStore: androidx.lifecycle.ViewModelStore
    private lateinit var viewModel: WardrobeViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ClothingRepository(
            db.clothingDao(),
            context,
            db.localCacheDao(),
            db.favoritePaletteDao(),
            db.savedOutfitDao(),
            db.customPaletteDao(),
            db.packingTripDao()
        )
        viewModelStore = androidx.lifecycle.ViewModelStore()
        viewModel = androidx.lifecycle.ViewModelProvider(
            viewModelStore,
            WardrobeViewModelFactory(repository)
        )[WardrobeViewModel::class.java]
    }

    @After
    fun tearDown() {
        if (::viewModelStore.isInitialized) {
            viewModelStore.clear()
        }
        runBlocking { kotlinx.coroutines.delay(40) }
        context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("wada_widget_snapshot", Context.MODE_PRIVATE).edit().clear().commit()
        if (::db.isInitialized) {
            db.close()
        }
    }

    @Test
    fun testMigration6To7PreservesGarmentsAndCreatesOfflineTables() {
        val dbName = "migration_6_to_7_test.db"
        context.deleteDatabase(dbName)

        // Create a v6 schema database manually with one existing garment row
        val v6Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS clothing_items (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                filePath TEXT NOT NULL,
                                category TEXT NOT NULL,
                                hexColor TEXT NOT NULL,
                                dateAdded INTEGER NOT NULL,
                                isFavorite INTEGER NOT NULL DEFAULT 0,
                                colorGroup TEXT NOT NULL DEFAULT '',
                                thermalType TEXT NOT NULL DEFAULT '',
                                wadaColorName TEXT NOT NULL DEFAULT ''
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS favorite_palettes (
                                combinationId INTEGER NOT NULL PRIMARY KEY,
                                createdAtMillis INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS cached_wada_colors (
                                colorIndex INTEGER NOT NULL PRIMARY KEY,
                                name TEXT NOT NULL,
                                hex TEXT NOT NULL,
                                combinationsCsv TEXT NOT NULL,
                                colorGroup TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS cached_weather (
                                id INTEGER NOT NULL PRIMARY KEY,
                                temperatureCelsius REAL NOT NULL,
                                conditionName TEXT NOT NULL,
                                windSpeedKmh REAL NOT NULL,
                                fetchedAtMillis INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_clothing_items_colorGroup ON clothing_items(colorGroup)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_clothing_items_category ON clothing_items(category)")
                        db.execSQL(
                            "INSERT INTO clothing_items (filePath, category, hexColor, dateAdded, isFavorite, colorGroup, thermalType, wadaColorName) VALUES ('', 'Tops', '#1D2A44', 1000, 1, 'Blue', 'LIGHT', 'Indigo')"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v6Helper.writableDatabase.close()
        v6Helper.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(AppDatabase.MIGRATION_6_7)
            .build()
        try {
            runBlocking {
                val items = migratedDb.clothingDao().getAllClothingOnce()
                assertEquals(1, items.size)
                assertEquals("#1D2A44", items.first().hexColor)
                assertFalse(items.first().inLaundry)
                assertEquals("", items.first().seasonsCsv)
                assertEquals(0, items.first().wearCount)

                // Verify new v7 tables are writable
                val outfitId = migratedDb.savedOutfitDao().insertSavedOutfit(
                    SavedOutfit(
                        name = "Studio Look",
                        occasion = "Work",
                        topId = items.first().id,
                        bottomId = null,
                        shoesId = null,
                        accessoryId = null,
                        paletteId = 1,
                        paletteName = "Indigo Harmony",
                        paletteColorsCsv = "#1D2A44,#E5BFB1",
                        harmonyScore = 92
                    )
                )
                assertTrue(outfitId > 0L)
            }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun testLookbookWearLogAndStalenessNudge(): Unit = runBlocking {
        // Two identical-color Tops: one heavily worn, one unworn
        val wornTopId = repository.insertClothingReturningId(
            ClothingItem(
                filePath = "",
                category = "Tops",
                hexColor = "#1D2A44",
                wearCount = 8,
                colorGroup = "Blue"
            )
        ).toInt()
        val freshTopId = repository.insertClothingReturningId(
            ClothingItem(
                filePath = "",
                category = "Tops",
                hexColor = "#1D2A44",
                wearCount = 0,
                colorGroup = "Blue"
            )
        ).toInt()
        val bottomId = repository.insertClothingReturningId(
            ClothingItem(
                filePath = "",
                category = "Bottoms",
                hexColor = "#E5BFB1",
                wearCount = 0,
                colorGroup = "Pink"
            )
        ).toInt()

        withTimeout(5_000) {
            viewModel.wadaCombinations.first { it.isNotEmpty() }
            viewModel.allClothing.first { it.size == 3 }
        }

        val combo = WadaCombination(
            id = 1,
            name = "Indigo & Hermosa",
            colors = listOf("#1D2A44", "#E5BFB1"),
            part = 1,
            description = ""
        )
        viewModel.selectCombination(combo)
        viewModel.selectGarment(null)

        val rec = withTimeout(5_000) {
            viewModel.outfitRecommendations.first { it?.top != null }
        }
        // Wear-staleness nudge should prefer the unworn top (wearCount = 0) over wearCount = 8
        assertEquals(freshTopId, rec?.top?.id)

        // Pin & save outfit to Lookbook
        viewModel.saveCurrentOutfitToLookbook(
            name = "Morning Indigo",
            occasion = "Work",
            harmonyScore = 95,
            recommendation = rec,
            combo = combo
        )
        val savedList = withTimeout(5_000) {
            viewModel.savedOutfits.first { it.isNotEmpty() }
        }
        val saved = savedList.first()
        assertEquals("Morning Indigo", saved.name)
        assertEquals("Work", saved.occasion)

        // Log Wore Today on saved outfit -> increments garment & outfit wear counts + writes WearLogEntry
        viewModel.logWornToday(
            recommendation = null,
            combo = null,
            savedOutfit = saved
        )
        withTimeout(5_000) {
            viewModel.wearLogEntries.first { it.isNotEmpty() }
            viewModel.allClothing.first { items ->
                (items.firstOrNull { it.id == freshTopId }?.wearCount ?: 0) == 1
            }
        }
        val updatedSaved = viewModel.savedOutfits.value.first { it.id == saved.id }
        assertEquals(1, updatedSaved.wearCount)
        assertEquals(1, viewModel.wearLogEntries.value.size)
        assertEquals("Morning Indigo", viewModel.wearLogEntries.value.first().outfitTitle)
        assertTrue(wornTopId != freshTopId && bottomId > 0)
    }

    @Test
    fun testColorGapAnalyzerAndShoppingCompanionOfflineMath() {
        val closet = listOf(
            ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#1D2A44"), // Indigo
            ClothingItem(id = 2, filePath = "", category = "Shoes", hexColor = "#E5BFB1") // Hermosa Pink
        )
        val wadaColors = listOf(
            WadaColor(index = 1, name = "Indigo", hex = "#1D2A44", combinations = listOf(1, 2)),
            WadaColor(index = 2, name = "Hermosa Pink", hex = "#E5BFB1", combinations = listOf(1)),
            WadaColor(index = 3, name = "Apricot", hex = "#E28B44", combinations = listOf(2, 3)),
            WadaColor(index = 4, name = "Bamboo", hex = "#4E6D53", combinations = listOf(3))
        )
        val combos = listOf(
            WadaCombination(id = 1, name = "Already Recreatable", colors = listOf("#1D2A44", "#E5BFB1"), part = 1, description = ""),
            WadaCombination(id = 2, name = "Needs Apricot", colors = listOf("#1D2A44", "#E28B44"), part = 1, description = ""),
            WadaCombination(id = 3, name = "Needs Apricot & Bamboo", colors = listOf("#E28B44", "#4E6D53"), part = 2, description = "")
        )

        val gaps = ColorGapAnalyzer.analyzeColorGaps(
            clothes = closet,
            combinations = combos,
            wadaColors = wadaColors
        )
        assertEquals(1, gaps.currentRecreatableCount)
        assertTrue(gaps.singleColorUnlocks.isNotEmpty())
        assertEquals("Apricot", gaps.singleColorUnlocks.first().wadaColor.name)
        assertTrue(2 in gaps.singleColorUnlocks.first().unlockedPaletteIds)

        assertTrue(gaps.pairColorUnlocks.isNotEmpty())
        val pair = gaps.pairColorUnlocks.first()
        val pairNames = setOf(pair.primaryColor.name, pair.secondaryColor.name)
        assertEquals(setOf("Apricot", "Bamboo"), pairNames)

        // Shopping companion check for Apricot
        val shopCheck = ColorGapAnalyzer.analyzeShoppingCandidate(
            candidateHex = "#E28B44",
            clothes = closet,
            combinations = combos,
            wadaColors = wadaColors
        )
        assertTrue(shopCheck.matchingGarments.any { it.item.id == 1 })
        assertTrue(shopCheck.newlyUnlockedPaletteCount >= 1)
    }

    @Test
    fun testCapsulePackingBuilderSkipsLaundryRespectsSeasonAndPersistsChecklist(): Unit = runBlocking {
        val cleanWinterTop = ClothingItem(
            id = 1,
            filePath = "",
            category = "Tops",
            hexColor = "#1D2A44",
            seasonsCsv = "WINTER",
            inLaundry = false
        )
        val laundryTop = ClothingItem(
            id = 2,
            filePath = "",
            category = "Tops",
            hexColor = "#C96868",
            seasonsCsv = "WINTER",
            inLaundry = true
        )
        val summerOnlyTop = ClothingItem(
            id = 3,
            filePath = "",
            category = "Tops",
            hexColor = "#F4F0E8",
            seasonsCsv = "SUMMER",
            inLaundry = false
        )
        val winterBottom = ClothingItem(
            id = 4,
            filePath = "",
            category = "Bottoms",
            hexColor = "#E5BFB1",
            seasonsCsv = "ALL",
            inLaundry = false
        )
        val shoes = ClothingItem(
            id = 5,
            filePath = "",
            category = "Shoes",
            hexColor = "#3C3633",
            seasonsCsv = "",
            inLaundry = false
        )

        val combos = listOf(
            WadaCombination(id = 1, name = "Winter Indigo", colors = listOf("#1D2A44", "#E5BFB1", "#3C3633"), part = 1, description = "")
        )

        val plan = CapsulePackingBuilder.buildTripCapsule(
            clothes = listOf(cleanWinterTop, laundryTop, summerOnlyTop, winterBottom, shoes),
            combinations = combos,
            days = 4,
            activeSeason = WardrobeSeason.WINTER
        )

        val selectedIds = plan.selectedItems.map { it.id }.toSet()
        assertTrue(1 in selectedIds)
        assertTrue(4 in selectedIds)
        assertTrue(5 in selectedIds)
        assertFalse("Laundry item must be skipped", 2 in selectedIds)
        assertFalse("Summer-only item must be excluded in Winter capsule", 3 in selectedIds)
        assertTrue(plan.dailyOutfits.isNotEmpty())

        // Persist trip and toggle checklist item in Room
        val tripId = repository.insertPackingTrip(
            PackingTrip(
                name = "Sapporo 4-Day",
                days = 4,
                seasonTag = WardrobeSeason.WINTER.code,
                targetPaletteId = 1,
                estimatedOutfitsCount = plan.distinctOutfitCount
            )
        ).toInt()
        repository.insertPackingItems(plan.toPackingListItems(tripId))

        val items = repository.getAllPackingItemsOnce().filter { it.tripId == tripId }
        assertEquals(plan.selectedItems.size, items.size)
        assertFalse(items.first().isPacked)

        repository.togglePackingItemPacked(items.first().id, true)
        val updatedItems = repository.getAllPackingItemsOnce().filter { it.tripId == tripId }
        assertTrue(updatedItems.first { it.id == items.first().id }.isPacked)
    }

    @Test
    fun testWardrobeBackupZipRoundTripMergeAndReplace(): Unit = runBlocking {
        // Create a real image file on internal storage for one garment
        val sampleImg = File(context.filesDir, "backup_test_garment.jpg")
        val imagePayload = byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55)
        sampleImg.writeBytes(imagePayload)

        try {
            val gId = repository.insertClothingReturningId(
                ClothingItem(
                    filePath = sampleImg.absolutePath,
                    category = "Tops",
                    hexColor = "#1D2A44",
                    colorGroup = "Blue",
                    seasonsCsv = "AUTUMN,WINTER"
                )
            ).toInt()
            repository.insertSavedOutfit(
                SavedOutfit(
                    name = "Autumn Indigo",
                    occasion = "Weekend",
                    topId = gId,
                    bottomId = null,
                    shoesId = null,
                    accessoryId = null,
                    paletteId = 1,
                    paletteName = "Classic",
                    paletteColorsCsv = "#1D2A44,#E5BFB1",
                    harmonyScore = 90
                )
            )
            repository.insertCustomPalette(
                CustomPalette(
                    name = "My Dusk Palette",
                    colorsCsv = "#1D2A44,#BA7A5E"
                )
            )

            val baos = ByteArrayOutputStream()
            val exportSummary = WardrobeBackupManager.exportBackupToStream(context, baos, repository)
            assertEquals(1, exportSummary.garmentCount)
            assertEquals(1, exportSummary.savedOutfitCount)
            assertEquals(1, exportSummary.customPaletteCount)
            assertEquals(1, exportSummary.imageFileCount)

            val zipBytes = baos.toByteArray()
            val inspected = WardrobeBackupManager.inspectBackupStream(ByteArrayInputStream(zipBytes))
            assertEquals(1, inspected.garmentCount)
            assertEquals(1, inspected.imageFileCount)

            // Add a different item locally, then test MERGE restore
            repository.insertClothing(
                ClothingItem(
                    filePath = "",
                    category = "Bottoms",
                    hexColor = "#E5BFB1"
                )
            )
            val mergeResult = WardrobeBackupManager.importBackupStream(
                context = context,
                inputStream = ByteArrayInputStream(zipBytes),
                repository = repository,
                replaceExisting = false
            )
            assertFalse(mergeResult.replacedExisting)
            assertEquals(2, repository.getAllClothingOnce().size)

            // Now test REPLACE restore (wipes local extras, keeps archived items + image bytes)
            val replaceResult = WardrobeBackupManager.importBackupStream(
                context = context,
                inputStream = ByteArrayInputStream(zipBytes),
                repository = repository,
                replaceExisting = true
            )
            assertTrue(replaceResult.replacedExisting)
            val restoredClothes = repository.getAllClothingOnce()
            assertEquals(1, restoredClothes.size)
            assertEquals("AUTUMN,WINTER", restoredClothes.first().seasonsCsv)

            val restoredFile = File(restoredClothes.first().filePath)
            assertTrue(restoredFile.exists())
            assertArrayEquals(imagePayload, restoredFile.readBytes())
            restoredFile.delete()
        } finally {
            sampleImg.delete()
        }
        Unit
    }

    @Test
    fun testProDesignerPaletteExportsAcoAseSvgCssAndCompose() {
        val combo = WadaCombination(
            id = 12,
            name = "Terracotta & Indigo",
            colors = listOf("#1D2A44", "#BA7A5E", "#E5BFB1"),
            part = 1,
            description = ""
        )
        val wadaColors = listOf(
            WadaColor(1, "Indigo", "#1D2A44", listOf(12)),
            WadaColor(2, "Terracotta", "#BA7A5E", listOf(12)),
            WadaColor(3, "Hermosa Pink", "#E5BFB1", listOf(12))
        )

        val acoBytes = PaletteExportHelper.buildAcoBytes(combo, wadaColors)
        // ACO header: version = 1 (0x0001), count = 3 (0x0003)
        assertTrue(acoBytes.size > 40)
        assertEquals(0.toByte(), acoBytes[0])
        assertEquals(1.toByte(), acoBytes[1])
        assertEquals(0.toByte(), acoBytes[2])
        assertEquals(3.toByte(), acoBytes[3])

        val aseBytes = PaletteExportHelper.buildAseBytes(combo, wadaColors)
        val signature = String(aseBytes.copyOfRange(0, 4), Charsets.US_ASCII)
        assertEquals("ASEF", signature)

        val svg = PaletteExportHelper.buildSvgString(combo, wadaColors)
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("#1D2A44"))
        assertTrue(svg.contains("#BA7A5E"))

        val css = PaletteExportHelper.buildCssTokens(combo, wadaColors)
        assertTrue(css.contains(":root {"))
        assertTrue(css.contains("--wada-palette-12-"))

        val composeKt = PaletteExportHelper.buildComposeTokens(combo, wadaColors)
        assertTrue(composeKt.contains("object WadaPalette12"))
        assertTrue(composeKt.contains("Color(0xFF1D2A44)"))
    }

    @Test
    fun testLaundrySkipSeasonFilterAndCustomPalettesInViewModel() {
        val (cleanSummerTop, dirtyWinterTop) = runBlocking {
            val cleanId = repository.insertClothingReturningId(
                ClothingItem(filePath = "", category = "Tops", hexColor = "#1D2A44", inLaundry = false, seasonsCsv = "SUMMER")
            ).toInt()
            val dirtyId = repository.insertClothingReturningId(
                ClothingItem(filePath = "", category = "Tops", hexColor = "#D94E34", inLaundry = true, seasonsCsv = "WINTER")
            ).toInt()
            repository.insertClothing(
                ClothingItem(filePath = "", category = "Bottoms", hexColor = "#E5BFB1", inLaundry = false, seasonsCsv = "")
            )
            cleanId to dirtyId
        }

        val testCollectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        testCollectorScope.launch { viewModel.outfitRecommendations.collect {} }
        testCollectorScope.launch { viewModel.filteredClosetClothing.collect {} }

        try {
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                viewModel.wadaCombinations.value.isNotEmpty() && viewModel.allClothing.value.size == 3
            }

            // Dirty item is excluded from Outfit Recommendation by default
            viewModel.selectCombination(
                WadaCombination(1, "Test", listOf("#D94E34", "#E5BFB1"), 1, "")
            )
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                viewModel.outfitRecommendations.value?.combination?.id == 1
            }
            val rec = viewModel.outfitRecommendations.value
            assertEquals(cleanSummerTop, rec?.top?.id)
            assertTrue(rec?.top?.id != dirtyWinterTop)

            // Filtering Closet to Winter hides the Summer-only top
            viewModel.setSeasonFilter(WardrobeSeason.WINTER)
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                viewModel.filteredClosetClothing.value.isNotEmpty() &&
                    viewModel.filteredClosetClothing.value.none { it.id == cleanSummerTop }
            }
            viewModel.setSeasonFilter(WardrobeSeason.ALL)

            // Creating a Custom Palette surfaces it with +10_000 ID offset in allAvailablePalettes
            viewModel.createCustomPalette(
                name = "Custom Slate Rose",
                colors = listOf("#1D2A44", "#E5BFB1"),
                notes = "Evening blend"
            )
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                val custom = viewModel.customPalettes.value.firstOrNull()
                custom != null &&
                    viewModel.allAvailablePalettes.value.any { CustomPalette.isCustomCombination(it) } &&
                    viewModel.selectedCombination.value?.id == (custom.id + CustomPalette.CUSTOM_PALETTE_ID_OFFSET)
            }
            val createdCustom = viewModel.customPalettes.value.first()
            val expectedCustomId = createdCustom.id + CustomPalette.CUSTOM_PALETTE_ID_OFFSET
            assertEquals("Custom Slate Rose", createdCustom.name)
            assertEquals(expectedCustomId, viewModel.selectedCombination.value?.id)
        } finally {
            testCollectorScope.cancel()
        }
    }

    @Test
    fun testGlanceWidgetSnapshotAndTapIntentRoutesToOutfitCanvas() {
        val snapshot = WadaWidgetSnapshot(
            paletteId = 42,
            paletteName = "Wada #42",
            colors = listOf("#1D2A44", "#E5BFB1", "#BA7A5E"),
            dateKey = "2026-12-10",
            hasClosetInspiration = true
        )
        WadaWidgetSnapshotStore.save(context, snapshot)
        val readBack = WadaWidgetSnapshotStore.read(context)
        assertEquals(42, readBack.paletteId)
        assertEquals(listOf("#1D2A44", "#E5BFB1", "#BA7A5E"), readBack.colors)
        assertTrue(readBack.hasClosetInspiration)

        val intent = WadaDailyGlanceWidget.buildOpenOutfitIntent(context)
        assertEquals(
            WadaWidgetSnapshotStore.DEST_OUTFIT_CANVAS,
            intent.getStringExtra(WadaWidgetSnapshotStore.EXTRA_WIDGET_DESTINATION)
        )
    }

    @Test
    fun testOutfitCanvasLookbookAndWearUiFlows() {
        viewModel.createVirtualGarment(context, "Tops", "#1D2A44")
        viewModel.createVirtualGarment(context, "Bottoms", "#E5BFB1")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.allClothing.value.size >= 2 && viewModel.selectedCombination.value != null
        }

        composeTestRule.setContent {
            ProvideSystemAccessibility {
                ProvideAdaptiveLayout {
                    OutfitCanvasScreen(
                        viewModel = viewModel,
                        onNavigateToCloset = {},
                        onNavigateToDigitizer = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("outfit_save_look_btn").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_outfit_dialog").assertExists()
        composeTestRule.onNodeWithTag("confirm_save_outfit_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.savedOutfits.value.size == 1
        }

        composeTestRule.onNodeWithTag("outfit_wore_today_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.wearLogEntries.value.isNotEmpty()
        }

        composeTestRule.onNodeWithTag("outfit_open_lookbook_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lookbook_sheet_dialog").assertExists()
        composeTestRule.onNodeWithTag("close_lookbook_dialog_btn").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun testWardrobeClosetPlanningHubUiFlows() {
        viewModel.createVirtualGarment(context, "Tops", "#1D2A44")
        viewModel.createVirtualGarment(context, "Bottoms", "#E5BFB1")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.allClothing.value.size >= 2
        }

        composeTestRule.setContent {
            ProvideSystemAccessibility {
                ProvideAdaptiveLayout {
                    WardrobeClosetScreen(
                        viewModel = viewModel,
                        onNavigateToDigitizer = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("closet_hub_gaps_btn").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_gap_shopping_dialog").assertExists()
        composeTestRule.onNodeWithTag("close_gap_shopping_dialog_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("closet_hub_packing_btn").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("trip_packing_dialog").assertExists()
        composeTestRule.onNodeWithTag("close_trip_packing_dialog_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("closet_planning_hub_row")
            .performScrollToNode(hasTestTag("closet_hub_custom_palette_btn"))
        composeTestRule.onNodeWithTag("closet_hub_custom_palette_btn").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("custom_palette_builder_dialog").assertExists()
    }

    @Test
    fun testWardrobeBackupNestedFolderZipAndMergePhotoRepair(): Unit = runBlocking {
        val imagePayload = byteArrayOf(0x21, 0x32, 0x43, 0x54, 0x65)
        val archiveFile = File(context.cacheDir, "nested_test_backup.zip")
        val dateAdded = 1_700_000_000_000L

        val manifest = JSONObject().apply {
            put("archiveVersion", 1)
            put("exportedAtMillis", 1_700_000_123_000L)
            put(
                "clothingItems",
                JSONArray().put(
                    JSONObject().apply {
                        put("id", 7)
                        put("imageName", "garment_7_photo.jpg")
                        put("category", "Tops")
                        put("hexColor", "#1D2A44")
                        put("dateAdded", dateAdded)
                        put("isFavorite", true)
                        put("colorGroup", "Blue")
                        put("thermalType", "LIGHT")
                        put("wadaColorName", "Indigo")
                        put("inLaundry", false)
                        put("seasonsCsv", "AUTUMN")
                        put("wearCount", 2)
                        put("lastWornAtMillis", 0L)
                    }
                )
            )
            put("savedOutfits", JSONArray())
            put("wearLogs", JSONArray())
            put("customPalettes", JSONArray())
            put("favoritePaletteIds", JSONArray())
            put("packingTrips", JSONArray())
            put("packingItems", JSONArray())
        }

        ZipOutputStream(archiveFile.outputStream().buffered()).use { zos ->
            zos.putNextEntry(ZipEntry("my_export\\manifest.json"))
            zos.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("my_export/images/garment_7_photo.jpg"))
            zos.write(imagePayload)
            zos.closeEntry()
        }

        try {
            // Existing duplicate garment whose local photo file was lost/missing
            val existingId = repository.insertClothingReturningId(
                ClothingItem(
                    filePath = File(context.filesDir, "missing_photo_7.jpg").absolutePath,
                    category = "Tops",
                    hexColor = "#1D2A44",
                    dateAdded = dateAdded,
                    isFavorite = true,
                    colorGroup = "Blue"
                )
            ).toInt()

            val staged = WardrobeBackupManager.stageAndInspectBackupUri(context, Uri.fromFile(archiveFile))
            try {
                assertTrue(staged.stagedFile.exists())
                assertEquals(1, staged.summary.garmentCount)
                assertEquals(1, staged.summary.imageFileCount)

                val mergeRepair = WardrobeBackupManager.importBackupFile(
                    context = context,
                    archiveFile = staged.stagedFile,
                    repository = repository,
                    replaceExisting = false
                )
                assertEquals(0, mergeRepair.restoredGarments)
                assertEquals(1, mergeRepair.repairedPhotos)
                assertEquals(0, mergeRepair.skippedDuplicates)

                val allAfterRepair = repository.getAllClothingOnce()
                assertEquals(1, allAfterRepair.size)
                assertEquals(existingId, allAfterRepair.first().id)
                val repairedFile = File(allAfterRepair.first().filePath)
                assertTrue(repairedFile.exists())
                assertArrayEquals(imagePayload, repairedFile.readBytes())

                // Second merge when photo is already intact should skip without repairing again
                val secondMerge = WardrobeBackupManager.importBackupFile(
                    context = context,
                    archiveFile = staged.stagedFile,
                    repository = repository,
                    replaceExisting = false
                )
                assertEquals(0, secondMerge.restoredGarments)
                assertEquals(0, secondMerge.repairedPhotos)
                assertEquals(1, secondMerge.skippedDuplicates)

                repairedFile.delete()
            } finally {
                staged.stagedFile.delete()
            }
        } finally {
            archiveFile.delete()
        }
        Unit
    }

    @Test
    fun testBackupImportPreservesSettingsScreenAcrossStopStartAndShowsDialog() {
        val archiveFile = File(context.cacheDir, "ui_roundtrip_backup.zip")
        val sampleImg = File(context.filesDir, "ui_backup_source.jpg")
        val imgBytes = byteArrayOf(0x0A, 0x0B, 0x0C, 0x0D)
        sampleImg.writeBytes(imgBytes)

        runBlocking {
            val exportDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val exportRepo = ClothingRepository(
                    exportDb.clothingDao(),
                    context,
                    exportDb.localCacheDao(),
                    exportDb.favoritePaletteDao(),
                    exportDb.savedOutfitDao(),
                    exportDb.customPaletteDao(),
                    exportDb.packingTripDao()
                )
                exportRepo.insertClothing(
                    ClothingItem(
                        filePath = sampleImg.absolutePath,
                        category = "Tops",
                        hexColor = "#1D2A44",
                        colorGroup = "Blue"
                    )
                )
                archiveFile.outputStream().use { out ->
                    WardrobeBackupManager.exportBackupToStream(context, out, exportRepo)
                }
            } finally {
                exportDb.close()
            }
        }

        val fakeOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
        composeTestRule.runOnUiThread {
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        viewModel.setShowStartupAskPrompt(true)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides fakeOwner) {
                MainScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Navigate StartupAsk -> Normal App -> Settings
        composeTestRule.onNodeWithTag("startup_ask_closet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_settings").assertExists().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertExists()

        // Simulate launching SAF OpenDocument picker (suppress + ON_STOP + ON_START + inspect result)
        viewModel.suppressNextBackgroundPrompt()
        composeTestRule.runOnUiThread {
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            fakeOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        composeTestRule.waitForIdle()

        // Must stay on Settings instead of bouncing back to StartupAskScreen
        composeTestRule.onNodeWithTag("settings_screen").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertDoesNotExist()

        viewModel.inspectWardrobeBackup(context, Uri.fromFile(archiveFile))
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            viewModel.pendingBackupRestore.value != null
        }
        composeTestRule.waitForIdle()

        // Restore dialog should appear on top of Settings
        composeTestRule.onNodeWithTag("backup_restore_preview_dialog").assertExists()
        val stagedPath = viewModel.pendingBackupRestore.value?.stagedFilePath
        composeTestRule.onNodeWithTag("backup_merge_btn").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            viewModel.allClothing.value.size == 1 && !viewModel.isProcessingBackup.value
        }

        val importedItem = viewModel.allClothing.value.first()
        val importedPhotoFile = File(importedItem.filePath)
        assertTrue(importedPhotoFile.exists())
        assertArrayEquals(imgBytes, importedPhotoFile.readBytes())
        if (stagedPath != null) {
            assertFalse("Staged backup temp zip should be cleaned up", File(stagedPath).exists())
        }

        importedPhotoFile.delete()
        sampleImg.delete()
        archiveFile.delete()
    }
}
