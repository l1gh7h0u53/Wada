package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ClothingRepository
import com.example.ui.screens.MainScreen
import com.example.viewmodel.WardrobeViewModel
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var viewModel: WardrobeViewModel
    private lateinit var viewModelStore: androidx.lifecycle.ViewModelStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = ClothingRepository(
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
            com.example.viewmodel.WardrobeViewModelFactory(repository)
        )[WardrobeViewModel::class.java]
    }

    @After
    fun tearDown() {
        if (::viewModelStore.isInitialized) {
            viewModelStore.clear()
        }
        kotlinx.coroutines.runBlocking {
            // Give cancelled Dispatchers.IO Room jobs a brief yield to exit before db.close()
            kotlinx.coroutines.delay(50)
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE).edit().clear().commit()
        java.util.Locale.setDefault(java.util.Locale.US)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            try {
                context.getSystemService(android.app.LocaleManager::class.java)
                    ?.applicationLocales = android.os.LocaleList.getEmptyLocaleList()
            } catch (_: Throwable) {
            }
        }
        if (::db.isInitialized) {
            db.close()
        }
    }

    @Test
    fun testMainScreenNavigation() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
        }
        composeTestRule.waitForIdle()

        // Click nav_closet to navigate to the Digital Closet panel
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("nav_closet")).performClick()
        composeTestRule.waitForIdle()

        // Click digitize_fab to toggle the expandable Digitize menu
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("digitize_fab")).performClick()
        composeTestRule.waitForIdle()

        // Click nav_settings to navigate to the Settings panel
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("nav_settings")).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun testMainScreenRendersSuccessfully() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
        }
        composeTestRule.waitForIdle()

        // Verify Looks brand icon on top-left of Match screen
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertExists()
    }

    @Test
    fun testClosetWadaColorSearchBar() {
        composeTestRule.setContent {
            com.example.ui.screens.wardrobe.WardrobeClosetScreen(
                viewModel = viewModel,
                onNavigateToDigitizer = {}
            )
        }
        composeTestRule.waitForIdle()

        // Verify Style Tags above search bar are displayed and clickable
        composeTestRule.onNodeWithTag("style_tag_Casual").assertExists()
        composeTestRule.onNodeWithTag("style_tag_Casual").performClick()
        composeTestRule.waitForIdle()

        // Verify search input is present and functional
        composeTestRule.onNodeWithTag("closet_color_search_input").assertExists()
        composeTestRule.onNodeWithTag("closet_color_search_input").performClick()
        composeTestRule.onNodeWithTag("closet_color_search_input").performTextInput("Kon")
        composeTestRule.waitForIdle()

        // Verify Color Lore toggle button exists and can be clicked
        composeTestRule.onNodeWithTag("color_lore_toggle_btn").assertExists()
        composeTestRule.onNodeWithTag("color_lore_toggle_btn").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun testHiddenSimplePaletteModeUnlockAndSwipeBlock() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
        }
        composeTestRule.waitForIdle()

        // 1. App Icon in top-left exists
        val looksIcon = composeTestRule.onNodeWithTag("match_screen_looks_icon")
        looksIcon.assertExists()

        // 2. Tap 6 times: hidden mode should NOT open yet
        repeat(6) {
            looksIcon.performClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertDoesNotExist()

        // 3. Tap the 7th time: unlocks hidden simple palette mode
        looksIcon.performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertExists()

        // 4. Verify initial state: starts at Palette 1
        composeTestRule.onNodeWithTag("hidden_palette_counter").assertExists()

        // 5. Verify swipe-left / previous block on Palette 1 (cannot wrap to Palette 348)
        composeTestRule.onNodeWithTag("hidden_palette_prev_button").assertIsNotEnabled()

        // 6. Next button works to advance palette
        composeTestRule.onNodeWithTag("hidden_palette_next_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("hidden_palette_next_button").performClick()
        composeTestRule.waitForIdle()

        // Previous button is now enabled on Palette 2
        composeTestRule.onNodeWithTag("hidden_palette_prev_button").assertIsEnabled()

        // 7. Exit button returns smoothly to main app
        composeTestRule.onNodeWithTag("exit_hidden_mode_button").assertExists()
        composeTestRule.onNodeWithTag("exit_hidden_mode_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertDoesNotExist()
    }

    @Test
    fun testPaletteExportAndHarmonyLore() {
        val testCombo = com.example.data.WadaCombination(
            id = 1,
            name = "Classic Chic",
            colors = listOf("#1D2A44", "#E5BFB1", "#BA7A5E"),
            part = 1,
            description = "Deep Navy, Soft Peach, and Terracotta."
        )

        // 1. Verify Harmony Lore snippet generation
        val lore = com.example.util.PaletteExportHelper.getHarmonyLoreForPalette(testCombo)
        assertEquals("Palette #1: Classic Chic", lore.title)
        assertEquals("Triadic Resonance (3-Color Contrast & Anchor)", lore.harmonyType)
        assert(lore.principle.isNotBlank())
        assert(lore.description.isNotBlank())
        assert(lore.applicationAdvice.isNotBlank())

        // 2. Verify High-Res PNG Bitmap generation
        val bitmap = com.example.util.PaletteExportHelper.renderHighResPaletteBitmap(testCombo, emptyList())
        assertEquals(1200, bitmap.width)
        assertEquals(1600, bitmap.height)
    }

    @Test
    fun testSeedButtonsRemoved() {
        composeTestRule.setContent {
            com.example.ui.screens.settings.SettingsScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // Verify Seed Sample Garments button is completely removed from Settings
        composeTestRule.onNodeWithTag("seed_sample_garments_btn").assertDoesNotExist()
    }

    @Test
    fun testCategoriesDialogDone() {
        var dismissed = false
        var updatedList: List<String>? = null
        val initialCategories = listOf("Tops", "Bottoms", "Shoes")

        composeTestRule.setContent {
            com.example.ui.screens.dialogs.CategoriesDialog(
                categories = initialCategories,
                onDismiss = { dismissed = true },
                onUpdateCategories = { updatedList = it }
            )
        }
        composeTestRule.waitForIdle()

        // 1. Verify old header close X button is not present
        composeTestRule.onNodeWithContentDescription("Close").assertDoesNotExist()

        // 2. Add a new category
        composeTestRule.onNodeWithTag("new_category_input").performTextInput("Accessories")
        composeTestRule.onNodeWithTag("add_category_button").performClick()
        composeTestRule.waitForIdle()

        // 3. Verify pill-shaped Cancel button exists
        composeTestRule.onNodeWithTag("cancel_categories_button").assertExists()

        // 4. Click Done button and verify categories are persisted
        composeTestRule.onNodeWithTag("done_categories_button").assertExists()
        composeTestRule.onNodeWithTag("done_categories_button").performClick()
        composeTestRule.waitForIdle()

        assert(dismissed)
        assertEquals(listOf("Tops", "Bottoms", "Shoes", "Accessories"), updatedList)
    }

    @Test
    fun testCategoriesDialogCancel() {
        var dismissed = false
        var updatedList: List<String>? = null
        val initialCategories = listOf("Tops", "Bottoms", "Shoes")

        composeTestRule.setContent {
            com.example.ui.screens.dialogs.CategoriesDialog(
                categories = initialCategories,
                onDismiss = { dismissed = true },
                onUpdateCategories = { updatedList = it }
            )
        }
        composeTestRule.waitForIdle()

        // Click Cancel button: should dismiss without updating categories
        composeTestRule.onNodeWithTag("cancel_categories_button").assertExists()
        composeTestRule.onNodeWithTag("cancel_categories_button").performClick()
        composeTestRule.waitForIdle()

        assert(dismissed)
        assert(updatedList == null)
    }

    @Test
    fun readStringFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Wada", appName)
    }

    @Test
    fun testDailyInspirationDeterministicPerDay() {
        val sampleList = (1..348).map { id ->
            com.example.data.WadaCombination(
                id = id,
                name = "Palette $id",
                colors = listOf("#1D2A44", "#E5BFB1", "#BA7A5E"),
                part = 1,
                description = "Sample $id"
            )
        }
        val dayOne = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.NOVEMBER, 25) }
        val dayOneAgain = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.NOVEMBER, 25) }
        val dayTwo = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.NOVEMBER, 26) }

        // Empty or 1-color closet must not produce daily inspiration
        assertEquals(null, viewModel.computeDailyInspiration(emptyList(), sampleList, dayOne))
        val oneGarment = listOf(
            com.example.data.ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#1D2A44")
        )
        assertEquals(null, viewModel.computeDailyInspiration(oneGarment, sampleList, dayOne))

        // 2+ distinct colors logged in closet unlocks daily inspiration showing only logged colors
        val twoGarments = listOf(
            com.example.data.ClothingItem(id = 1, filePath = "", category = "Tops", hexColor = "#1D2A44"),
            com.example.data.ClothingItem(id = 2, filePath = "", category = "Bottoms", hexColor = "#E5BFB1")
        )
        val pick1 = viewModel.computeDailyInspiration(twoGarments, sampleList, dayOne)
        val pick1Repeat = viewModel.computeDailyInspiration(twoGarments, sampleList, dayOneAgain)
        val pick2 = viewModel.computeDailyInspiration(twoGarments, sampleList, dayTwo)

        assert(pick1 != null && pick2 != null)
        assertEquals(pick1?.combination?.id, pick1Repeat?.combination?.id)
        assertEquals(2, pick1?.displayedColors?.size)
        assert(pick1?.displayedColors?.containsAll(listOf("#1D2A44", "#E5BFB1")) == true)
        assert(pick1?.combination?.id != pick2?.combination?.id)
    }

    @Test
    fun testMatchScreenStreamlinedWithDailyInspiration() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
        }
        composeTestRule.waitForIdle()

        // Top Shuffle and History buttons are hidden on Match
        composeTestRule.onNodeWithTag("palette_history_header_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("shuffle_palette_button").assertDoesNotExist()

        // Historic combinations filter chips and duplicate empty wardrobe card are removed from Match
        composeTestRule.onNodeWithTag("part_filter_chip_0").assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Your Wardrobe is Empty")).assertDoesNotExist()

        // Top prompt to digitize first garment exists immediately
        composeTestRule.onNodeWithTag("minimalist_gallery_empty_state").assertExists()

        // With nothing logged in the closet, Daily Style Inspiration does not appear
        composeTestRule.onNodeWithTag("daily_style_inspiration_card").assertDoesNotExist()
    }

    @Test
    fun testEditGarmentDialogRotationAndExactColor() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempFile = java.io.File(context.cacheDir, "test_garment.png")
        val bmp = android.graphics.Bitmap.createBitmap(120, 80, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.parseColor("#1E2C3D"))
        java.io.FileOutputStream(tempFile).use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val item = com.example.data.ClothingItem(
            id = 42,
            filePath = tempFile.absolutePath,
            category = "Tops",
            hexColor = "#1E2C3D"
        )

        var savedHex: String? = null
        var savedRotation: Int? = null
        var savedThermal: String? = null

        composeTestRule.setContent {
            com.example.ui.screens.dialogs.EditGarmentDialog(
                item = item,
                wadaColors = emptyList(),
                onDismiss = {},
                onSave = { hex, rot, thermal ->
                    savedHex = hex
                    savedRotation = rot
                    savedThermal = thermal
                }
            )
        }
        composeTestRule.waitForIdle()

        // Rotate +90 degrees right
        composeTestRule.onNodeWithTag("edit_garment_rotate_right_btn").performClick()
        composeTestRule.waitForIdle()

        // Toggle Weather Fit to Warm
        composeTestRule.onNodeWithTag("edit_garment_thermal_warm_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Edit exact hex color
        composeTestRule.onNodeWithTag("edit_garment_hex_input").performScrollTo().performClick()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("edit_garment_hex_input"))
            .performTextInput("")

        // Save changes
        composeTestRule.onNodeWithTag("edit_garment_save_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("#1E2C3D", savedHex)
        assertEquals(90, savedRotation)
        assertEquals("WARM", savedThermal)
        tempFile.delete()
    }

    @Test
    fun testStartupAskWindowPalettesEmptyAndSettingsToggle() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // Startup Ask Window renders on launch by default with at least 2 preview swatches
        composeTestRule.onNodeWithTag("startup_ask_screen").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_palette_preview").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_preview_dot_0").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_preview_dot_1").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_palettes_button").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_all_palettes_button").assertExists()
        composeTestRule.onNodeWithTag("startup_ask_closet_button").assertExists()

        // Choosing Palettes opens RecreatablePalettesScreen with friendly empty state
        composeTestRule.onNodeWithTag("startup_ask_palettes_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recreatable_palettes_screen").assertExists()
        composeTestRule.onNodeWithTag("recreatable_palettes_empty_state").assertExists()
        composeTestRule.onNodeWithTag("recreatable_empty_add_items_btn").assertExists()

        // Return to Normal App and toggle Startup Ask Window off in Settings
        composeTestRule.onNodeWithTag("recreatable_empty_open_app_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertExists()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_prompt_switch").performScrollTo().assertExists().performClick()
        composeTestRule.waitForIdle()

        assertEquals(false, viewModel.showStartupAskPrompt.value)
    }

    @Test
    fun testStartupAskWindowClosetChoicePreservesEasterEgg() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // Choosing Closet enters the normal 4-tab view
        composeTestRule.onNodeWithTag("startup_ask_closet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertDoesNotExist()

        val looksIcon = composeTestRule.onNodeWithTag("match_screen_looks_icon")
        looksIcon.assertExists()

        // 7 taps still unlock the hidden Easter Egg
        repeat(7) {
            looksIcon.performClick()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertExists()
    }

    @Test
    fun testStartupAskWindowReappearsAfterBackgroundReopen() {
        lateinit var lifecycleRegistry: androidx.lifecycle.LifecycleRegistry
        val customOwner = object : androidx.lifecycle.LifecycleOwner {
            override val lifecycle: androidx.lifecycle.Lifecycle
                get() = lifecycleRegistry
        }
        lifecycleRegistry = androidx.lifecycle.LifecycleRegistry(customOwner)
        lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)

        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.lifecycle.compose.LocalLifecycleOwner provides customOwner
            ) {
                MainScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Enter Closet/Normal App
        composeTestRule.onNodeWithTag("startup_ask_closet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertDoesNotExist()
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertExists()

        // Simulate user closing app to background and reopening it without killing the process
        composeTestRule.runOnUiThread {
            lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        }
        composeTestRule.waitForIdle()

        // Ask Window must reappear automatically
        composeTestRule.onNodeWithTag("startup_ask_screen").assertExists()

        // If user disables the prompt in Settings, background/reopen should NOT reset back to Ask Window
        viewModel.setShowStartupAskPrompt(false)
        composeTestRule.onNodeWithTag("startup_ask_closet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.runOnUiThread {
            lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertDoesNotExist()
    }

    @Test
    fun testStartupAskWindowShowAllPalettesOpensFullPaletteBrowser() {
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // Tap Show All Palettes
        composeTestRule.onNodeWithTag("startup_ask_all_palettes_button").performClick()
        composeTestRule.waitForIdle()

        // Full 348-palette browser opens
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertExists()
        composeTestRule.onNodeWithTag("hidden_palette_counter").assertExists()

        // Exiting returns to normal app view
        composeTestRule.onNodeWithTag("exit_hidden_mode_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertDoesNotExist()
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertExists()
    }

    @Test
    fun testBackGestureReturnsToStartupAskWindowFromAllOpenings() {
        var backDispatcher: androidx.activity.OnBackPressedDispatcher? = null
        composeTestRule.setContent {
            backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            MainScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // 1. Choose Recreatable Palettes -> Back gesture returns to Ask Window (not full app)
        composeTestRule.onNodeWithTag("startup_ask_palettes_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recreatable_palettes_screen").assertExists()

        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertExists()
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertDoesNotExist()

        // 2. Choose Show All Palettes -> Back gesture returns to Ask Window (not full app)
        composeTestRule.onNodeWithTag("startup_ask_all_palettes_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_simple_palette_screen").assertExists()

        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertExists()
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertDoesNotExist()

        // 3. Choose Closet / Normal App -> Back gesture returns to Ask Window
        composeTestRule.onNodeWithTag("startup_ask_closet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("match_screen_looks_icon").assertExists()

        composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("startup_ask_screen").assertExists()
    }

    @Test
    fun testAllPalettesSearchBarFiltersByIdAndColorName() {
        val sampleCombos = listOf(
            com.example.data.WadaCombination(id = 1, name = "Classic", colors = listOf("#1D2A44", "#E5BFB1"), part = 1, description = ""),
            com.example.data.WadaCombination(id = 42, name = "Forest", colors = listOf("#4E6D53", "#F4F0E8"), part = 2, description = ""),
            com.example.data.WadaCombination(id = 347, name = "Olive Lilac", colors = listOf("#99B333", "#33FF7D"), part = 3, description = ""),
            com.example.data.WadaCombination(id = 348, name = "Final", colors = listOf("#1D2A44", "#4E6D53"), part = 3, description = "")
        )
        val sampleColors = listOf(
            com.example.data.WadaColor(index = 1, name = "Indigo", hex = "#1D2A44", combinations = listOf(1, 348)),
            com.example.data.WadaColor(index = 2, name = "Hermosa Pink", hex = "#E5BFB1", combinations = listOf(1)),
            com.example.data.WadaColor(index = 3, name = "Andover Green", hex = "#4E6D53", combinations = listOf(42, 348))
        )

        composeTestRule.setContent {
            com.example.ui.screens.palette.HiddenSimplePaletteScreen(
                combinations = sampleCombos,
                wadaColors = sampleColors,
                selectedCombination = null,
                onSelectPalette = {},
                onExit = {}
            )
        }
        composeTestRule.waitForIdle()

        // Search input, sort pills & horizontal primary color bar exist
        composeTestRule.onNodeWithTag("all_palettes_search_input").assertExists()
        composeTestRule.onNodeWithTag("all_palettes_sort_bar").assertExists()
        composeTestRule.onNodeWithTag("all_palettes_sort_numeric_chip").assertExists()
        composeTestRule.onNodeWithTag("all_palettes_sort_frequent_chip").assertExists()
        composeTestRule.onNodeWithTag("all_palettes_sort_hue_chip").assertExists()
        composeTestRule.onNodeWithTag("hidden_palette_card_1").assertExists()
        composeTestRule.onNodeWithTag("palette_preview_bar_1", useUnmergedTree = true).assertExists()

        // Toggle Most Frequent Colors and Color Hue sort pills cleanly
        composeTestRule.onNodeWithTag("all_palettes_sort_frequent_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_card_348").assertExists()

        composeTestRule.onNodeWithTag("all_palettes_sort_hue_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_palettes_sort_numeric_chip").performClick()
        composeTestRule.waitForIdle()

        // Filter by ID 42 -> shows Palette #42
        composeTestRule.onNodeWithTag("all_palettes_search_input").performTextInput("42")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_card_42").assertExists()
        composeTestRule.onNodeWithTag("hidden_palette_card_1").assertDoesNotExist()

        // Clear search button restores Palette #1
        composeTestRule.onNodeWithTag("all_palettes_search_clear_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_card_1").assertExists()

        // Typing 347 & 348 show matching palettes cleanly
        composeTestRule.onNodeWithTag("all_palettes_search_input").performTextInput("347")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_card_347").assertExists()

        composeTestRule.onNodeWithTag("all_palettes_search_clear_btn").performClick()
        composeTestRule.waitForIdle()

        // Typing 349 displays playful limit card and M3 Expressive #348 button that jumps to #348
        composeTestRule.onNodeWithTag("all_palettes_search_input").performTextInput("349")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_palettes_limit_349_card").assertExists()
        composeTestRule.onNodeWithTag("all_palettes_jump_348_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_card_348").assertExists()

        // Clear and test non-matching text query
        composeTestRule.onNodeWithTag("all_palettes_search_clear_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_palettes_search_input").performTextInput("zzzznonexistent")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_palettes_empty_search").assertExists()
        composeTestRule.onNodeWithTag("all_palettes_clear_search_empty_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_card_1").assertExists()

        // Tap Palette #1 in list -> shared-element transition opens Palette #1 detail view
        composeTestRule.onNodeWithTag("hidden_palette_card_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("palette_detail_view_1").assertExists()
        composeTestRule.onNodeWithTag("hidden_palette_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("palette_detail_view_42").assertExists()

        // Back button inside detail returns to All Palettes list
        composeTestRule.onNodeWithTag("palette_detail_back_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("all_palettes_list").assertExists()
    }

    @Test
    fun testStartupLanguageSelectorSearchesSwitchesToArabicRtl() {
        var observedDirection: androidx.compose.ui.unit.LayoutDirection? = null
        var observedContext: Context? = null

        composeTestRule.setContent {
            MainScreen(viewModel = viewModel)
            val lang by viewModel.selectedLanguage.collectAsState()
            com.example.util.ProvideAppLocale(selectedLanguage = lang) {
                observedDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                observedContext = androidx.compose.ui.platform.LocalContext.current
            }
        }
        composeTestRule.waitForIdle()

        // Pill-shaped Language button exists on Startup Ask window
        composeTestRule.onNodeWithTag("startup_ask_screen").assertExists()
        composeTestRule.onNodeWithTag("startup_language_pill_button").assertExists().performClick()
        composeTestRule.waitForIdle()

        // Searchable Language Selector screen opens
        composeTestRule.onNodeWithTag("language_selector_screen").assertExists()
        composeTestRule.onNodeWithTag("language_search_input").performTextInput("Arabic")
        composeTestRule.waitForIdle()

        // Select Arabic
        composeTestRule.onNodeWithTag("language_row_ar").assertExists().performClick()
        composeTestRule.waitForIdle()

        // Selector closes, Arabic is persisted, LayoutDirection mirrors to RTL, and Arabic resources load
        composeTestRule.onNodeWithTag("language_selector_screen").assertDoesNotExist()
        assertEquals(com.example.util.SupportedLanguage.AR, viewModel.selectedLanguage.value)
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, observedDirection)

        val arabicStartupTitle = observedContext!!.getString(R.string.startup_title)
        composeTestRule.onNode(androidx.compose.ui.test.hasText(arabicStartupTitle)).assertExists()
    }

    @Test
    fun testSettingsLanguageSwitchToJapaneseLocalizesSettings() {
        var observedDirection: androidx.compose.ui.unit.LayoutDirection? = null
        var observedContext: Context? = null

        composeTestRule.setContent {
            MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
            val lang by viewModel.selectedLanguage.collectAsState()
            com.example.util.ProvideAppLocale(selectedLanguage = lang) {
                observedDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                observedContext = androidx.compose.ui.platform.LocalContext.current
            }
        }
        composeTestRule.waitForIdle()

        // Navigate to Settings and open Language Selector via Settings card
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_language_card").assertExists().performClick()
        composeTestRule.waitForIdle()

        // Search for Japanese and select it
        composeTestRule.onNodeWithTag("language_selector_screen").assertExists()
        composeTestRule.onNodeWithTag("language_search_input").performTextInput("日本語")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("language_row_ja").assertExists().performClick()
        composeTestRule.waitForIdle()

        assertEquals(com.example.util.SupportedLanguage.JA, viewModel.selectedLanguage.value)
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Ltr, observedDirection)

        val japaneseSettingsTitle = observedContext!!.getString(R.string.settings_title)
        composeTestRule.onNode(androidx.compose.ui.test.hasText(japaneseSettingsTitle)).assertExists()
    }

    @Test
    fun testJapanesePaletteDetailPreservesKanjiBadge() {
        val sampleCombos = listOf(
            com.example.data.WadaCombination(id = 1, name = "Classic", colors = listOf("#1D2A44", "#E5BFB1"), part = 1, description = "")
        )
        val sampleColors = listOf(
            com.example.data.WadaColor(index = 1, name = "Deep Indigo", hex = "#1D2A44", combinations = listOf(1)),
            com.example.data.WadaColor(index = 2, name = "Hermosa Pink", hex = "#E5BFB1", combinations = listOf(1))
        )

        composeTestRule.setContent {
            com.example.util.ProvideAppLocale(selectedLanguage = com.example.util.SupportedLanguage.JA) {
                com.example.ui.screens.palette.HiddenSimplePaletteScreen(
                    combinations = sampleCombos,
                    wadaColors = sampleColors,
                    selectedCombination = null,
                    onSelectPalette = {},
                    onExit = {},
                    startInListView = false,
                    selectedLanguage = com.example.util.SupportedLanguage.JA
                )
            }
        }
        composeTestRule.waitForIdle()

        val jaIndigo = com.example.util.WadaColorRegistry.findClosestTraditionalColor(
            "#1D2A44",
            sampleColors,
            com.example.util.SupportedLanguage.JA
        )
        composeTestRule.onNode(androidx.compose.ui.test.hasText(jaIndigo.wadaName)).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Kon • 紺")).assertExists()
    }

    @Test
    fun testRuntimeLocaleAndDecorViewSynchronizeForArabicAndPersian() {
        var observedContext: Context? = null
        composeTestRule.setContent {
            MainScreen(viewModel = viewModel)
            val lang by viewModel.selectedLanguage.collectAsState()
            com.example.util.ProvideAppLocale(selectedLanguage = lang) {
                observedContext = androidx.compose.ui.platform.LocalContext.current
            }
        }
        composeTestRule.waitForIdle()

        viewModel.setAppLanguage(com.example.util.SupportedLanguage.AR)
        composeTestRule.waitForIdle()

        assertEquals("ar", java.util.Locale.getDefault().language)
        val arActivity = com.example.util.AppLocaleManager.findActivity(observedContext)
        assertEquals(
            android.view.View.LAYOUT_DIRECTION_RTL,
            observedContext!!.resources.configuration.layoutDirection
        )
        if (arActivity != null) {
            assertEquals(
                android.view.View.LAYOUT_DIRECTION_RTL,
                arActivity.window.decorView.layoutDirection
            )
        }

        viewModel.setAppLanguage(com.example.util.SupportedLanguage.FA)
        composeTestRule.waitForIdle()
        assertEquals("fa", java.util.Locale.getDefault().language)
        assertEquals(
            android.view.View.LAYOUT_DIRECTION_RTL,
            observedContext!!.resources.configuration.layoutDirection
        )

        viewModel.setAppLanguage(com.example.util.SupportedLanguage.EN)
        composeTestRule.waitForIdle()
        assertEquals("en", java.util.Locale.getDefault().language)
        assertEquals(
            android.view.View.LAYOUT_DIRECTION_LTR,
            observedContext!!.resources.configuration.layoutDirection
        )
    }

    @Test
    fun testRtlCustomSlidersEyedropperAndGaugeWorkInArabic() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoFile = java.io.File(context.cacheDir, "rtl_eyedropper_test.png")
        val bmp = android.graphics.Bitmap.createBitmap(80, 80, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(30, 80, 180))
        java.io.FileOutputStream(photoFile).use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val testItem = com.example.data.ClothingItem(
            id = 999,
            category = "Tops",
            hexColor = "#808080",
            filePath = photoFile.absolutePath,
            wadaColorName = "Deep Indigo"
        )
        var capturedHex: String? = null

        composeTestRule.setContent {
            com.example.util.ProvideAppLocale(selectedLanguage = com.example.util.SupportedLanguage.AR) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.HarmonyScoreGauge(
                        assessment = com.example.util.ColorUtils.HarmonyAssessment(
                            scorePercent = 88,
                            grade = "Excellent",
                            description = "Balanced contrast",
                            badgeColor = androidx.compose.ui.graphics.Color(0xFF2E7D32)
                        ),
                        selectedLanguage = com.example.util.SupportedLanguage.AR
                    )
                    com.example.ui.screens.dialogs.EditGarmentDialog(
                        item = testItem,
                        wadaColors = emptyList(),
                        onDismiss = {},
                        onSave = { hex, _, _ -> capturedHex = hex },
                        selectedLanguage = com.example.util.SupportedLanguage.AR
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("harmony_score_gauge_arc").assertExists()
        composeTestRule.onNodeWithTag("edit_garment_photo_preview_box").assertExists()

        // Tap inside preview photo in RTL and confirm reticle spawns accurately
        composeTestRule.onNodeWithTag("edit_garment_photo_preview_box").performTouchInput {
            click(center)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_garment_eyedropper_reticle").assertExists()

        // In RTL, clicking physical left edge sets brightness to ~100%
        val brightnessLabel = context.createConfigurationContext(
            com.example.util.AppLocaleManager.buildLocalizedConfiguration(
                context.resources.configuration,
                com.example.util.SupportedLanguage.AR
            )
        ).getString(R.string.edit_garment_brightness)
        composeTestRule.onNodeWithTag("hsv_slider_$brightnessLabel")
            .performScrollTo()
            .performTouchInput {
                click(centerLeft)
            }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_garment_save_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(7, capturedHex?.length)
        org.junit.Assert.assertNotEquals("#808080", capturedHex?.uppercase())

        photoFile.delete()
    }

    @Test
    fun testUniversalMediaPlayIconNeverMirrorsWhileNavIconsMirrorInRtl() {
        var playInnerDirection: androidx.compose.ui.unit.LayoutDirection? = null
        var outerDirection: androidx.compose.ui.unit.LayoutDirection? = null

        composeTestRule.setContent {
            com.example.util.ProvideAppLocale(selectedLanguage = com.example.util.SupportedLanguage.AR) {
                outerDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.UniversalMediaPlayIcon(
                        contentDescription = "Play"
                    )
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
                    ) {
                        playInnerDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, outerDirection)
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Ltr, playInnerDirection)
        org.junit.Assert.assertFalse(Icons.Filled.PlayArrow.autoMirror)
        org.junit.Assert.assertFalse(Icons.Filled.RotateLeft.autoMirror)
        org.junit.Assert.assertFalse(Icons.Filled.RotateRight.autoMirror)
        org.junit.Assert.assertTrue(Icons.AutoMirrored.Filled.ArrowBack.autoMirror)
        org.junit.Assert.assertTrue(Icons.AutoMirrored.Filled.ArrowForward.autoMirror)
    }

    @Test
    fun testSystemAccessibilityBridgeReadsLiveOsFlagsSilently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
        val shadowAm = org.robolectric.Shadows.shadowOf(am)

        try {
            android.provider.Settings.Secure.putInt(resolver, "accessibility_high_text_contrast_enabled", 1)
            android.provider.Settings.Secure.putInt(resolver, "accessibility_display_daltonizer_enabled", 1)
            android.provider.Settings.Secure.putInt(resolver, "accessibility_display_daltonizer", 12)
            android.provider.Settings.Global.putFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            shadowAm.setEnabled(true)
            shadowAm.setTouchExplorationEnabled(true)

            var observedCaps: com.example.util.AccessibilityCapabilities? = null
            composeTestRule.setContent {
                com.example.util.ProvideSystemAccessibility {
                    observedCaps = com.example.util.LocalAccessibilityCapabilities.current
                }
            }
            composeTestRule.waitForIdle()

            val caps = observedCaps!!
            org.junit.Assert.assertTrue(caps.isAssistiveServiceActive)
            org.junit.Assert.assertTrue(caps.isHighContrastActive)
            org.junit.Assert.assertTrue(caps.isReducedMotionEnabled)
            org.junit.Assert.assertTrue(caps.isColorCorrectionEnabled)
            assertEquals(com.example.util.DaltonizerMode.DEUTERANOMALY, caps.daltonizerMode)
        } finally {
            android.provider.Settings.Secure.putInt(resolver, "accessibility_high_text_contrast_enabled", 0)
            android.provider.Settings.Secure.putInt(resolver, "accessibility_display_daltonizer_enabled", 0)
            android.provider.Settings.Global.putFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            shadowAm.setTouchExplorationEnabled(false)
            shadowAm.setEnabled(false)
        }
    }

    @Test
    fun testGarmentCardAndDescriptionsExposeSpokenNamesAndTalkBackCustomActions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val item = com.example.data.ClothingItem(
            id = 101,
            filePath = "",
            category = "Tops",
            hexColor = "#1D2A44",
            colorGroup = "Blue",
            isFavorite = false,
            thermalType = "WARM"
        )
        val traditional = com.example.util.TraditionalWadaColor(
            index = 1,
            wadaName = "Deep Indigo",
            hex = "#1D2A44",
            japaneseRomaji = "Kon",
            japaneseKanji = "紺",
            englishMeaning = "Dark indigo dye",
            colorFamily = "Blue"
        )
        var favorited = false
        var edited = false
        var deleted = false

        val desc = com.example.util.AccessibilityDescriptionBuilder.describeGarmentCard(
            context = context,
            item = item,
            traditional = traditional,
            isSelected = true,
            language = com.example.util.SupportedLanguage.EN
        )
        org.junit.Assert.assertTrue(desc.contains("Deep Indigo"))
        org.junit.Assert.assertTrue(desc.contains("Blue"))

        composeTestRule.setContent {
            com.example.util.ProvideSystemAccessibility {
                com.example.ui.components.GarmentCard(
                    item = item,
                    isSelected = true,
                    onClick = {},
                    onToggleFavorite = { favorited = true },
                    onDeleteClick = { deleted = true },
                    onLongClick = { edited = true },
                    traditionalColor = traditional
                )
            }
        }
        composeTestRule.waitForIdle()

        val node = composeTestRule.onNodeWithTag("garment_card_101").fetchSemanticsNode()
        val actions = node.config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        actions.first { it.label == context.getString(R.string.a11y_action_toggle_favorite) }.action()
        actions.first { it.label == context.getString(R.string.a11y_action_edit_garment) }.action()
        actions.first { it.label == context.getString(R.string.a11y_action_delete_garment) }.action()

        org.junit.Assert.assertTrue(favorited)
        org.junit.Assert.assertTrue(edited)
        org.junit.Assert.assertTrue(deleted)
    }

    @Test
    fun testEditGarmentSliderStepperAndEyedropperCustomActionsWorkWithZeroVisibleA11yUi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoFile = java.io.File(context.cacheDir, "a11y_eyedropper_test.png")
        val bmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(217, 78, 52))
        java.io.FileOutputStream(photoFile).use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val testItem = com.example.data.ClothingItem(
            id = 505,
            category = "Tops",
            hexColor = "#808080",
            filePath = photoFile.absolutePath,
            wadaColorName = "Neutral"
        )

        composeTestRule.setContent {
            com.example.util.ProvideSystemAccessibility {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.screens.settings.SettingsScreen(viewModel = viewModel)
                    com.example.ui.screens.dialogs.EditGarmentDialog(
                        item = testItem,
                        wadaColors = emptyList(),
                        onDismiss = {},
                        onSave = { _, _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Ensure zero visible accessibility UI controls exist in Settings
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Accessibility", substring = true, ignoreCase = true)
        ).assertDoesNotExist()

        // Eyedropper exposes TalkBack custom actions and updates sampled reticle without touching screen coordinates
        val previewNode = composeTestRule.onNodeWithTag("edit_garment_photo_preview_box").fetchSemanticsNode()
        val eyedropperActions = previewNode.config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        eyedropperActions.first {
            it.label == context.getString(R.string.a11y_eyedropper_sample_center)
        }.action()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_garment_eyedropper_reticle").assertExists()

        // HSV slider exposes semantic range stepper and responds to SetProgress
        val brightnessLabel = context.getString(R.string.edit_garment_brightness)
        val sliderNode = composeTestRule.onNodeWithTag("hsv_slider_$brightnessLabel")
        sliderNode.performScrollTo()
        val rangeInfo = sliderNode.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(0f..1f, rangeInfo.range)

        sliderNode.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.SetProgress]
            .action?.invoke(0.25f)
        composeTestRule.waitForIdle()

        val updatedRange = sliderNode.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(0.25f, updatedRange.current, 0.05f)

        photoFile.delete()
    }

    @Test
    fun testFavoritePalettesPersistAcrossRepositoryAndViewModelRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fileDbName = "test_favorite_palettes_persist.db"
        context.deleteDatabase(fileDbName)

        val db1 = Room.databaseBuilder(context, AppDatabase::class.java, fileDbName)
            .allowMainThreadQueries()
            .addMigrations(AppDatabase.MIGRATION_5_6)
            .build()
        val store1 = androidx.lifecycle.ViewModelStore()
        try {
            val repo1 = ClothingRepository(
                db1.clothingDao(),
                context,
                db1.localCacheDao(),
                db1.favoritePaletteDao(),
                db1.savedOutfitDao(),
                db1.customPaletteDao(),
                db1.packingTripDao()
            )
            val vm1 = androidx.lifecycle.ViewModelProvider(
                store1,
                com.example.viewmodel.WardrobeViewModelFactory(repo1)
            )[WardrobeViewModel::class.java]

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                vm1.wadaCombinations.value.size >= 3
            }

            val comboA = vm1.wadaCombinations.value[0]
            val comboB = vm1.wadaCombinations.value[2]
            vm1.setFavoritePalette(comboA.id, true)
            Thread.sleep(15)
            vm1.setFavoritePalette(comboB.id, true)

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                vm1.favoritePaletteIds.value == setOf(comboA.id, comboB.id)
            }
            // Ordered most-recently bookmarked first
            assertEquals(listOf(comboB.id, comboA.id), vm1.favoritePalettes.value.map { it.id })
        } finally {
            store1.clear()
            kotlinx.coroutines.runBlocking { kotlinx.coroutines.delay(50) }
            db1.close()
        }

        // Reopen database & ViewModel to confirm local SQLite durability across app restarts
        val db2 = Room.databaseBuilder(context, AppDatabase::class.java, fileDbName)
            .allowMainThreadQueries()
            .addMigrations(AppDatabase.MIGRATION_5_6)
            .build()
        val store2 = androidx.lifecycle.ViewModelStore()
        try {
            val repo2 = ClothingRepository(
                db2.clothingDao(),
                context,
                db2.localCacheDao(),
                db2.favoritePaletteDao(),
                db2.savedOutfitDao(),
                db2.customPaletteDao(),
                db2.packingTripDao()
            )
            val vm2 = androidx.lifecycle.ViewModelProvider(
                store2,
                com.example.viewmodel.WardrobeViewModelFactory(repo2)
            )[WardrobeViewModel::class.java]

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                vm2.favoritePalettes.value.size == 2
            }
            val ids = vm2.favoritePaletteIds.value
            org.junit.Assert.assertEquals(2, ids.size)
            org.junit.Assert.assertTrue(vm2.favoritePalettes.value.isNotEmpty())
        } finally {
            store2.clear()
            kotlinx.coroutines.runBlocking { kotlinx.coroutines.delay(50) }
            db2.close()
            context.deleteDatabase(fileDbName)
        }
    }

    @Test
    fun testAllPalettesBookmarkAndFavoritesFilter() {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.wadaCombinations.value.size >= 3
        }

        composeTestRule.setContent {
            val combinations by viewModel.wadaCombinations.collectAsState()
            val colors by viewModel.wadaColors.collectAsState()
            val selected by viewModel.selectedCombination.collectAsState()
            val favoriteIds by viewModel.favoritePaletteIds.collectAsState()
            com.example.util.ProvideSystemAccessibility {
                com.example.ui.screens.palette.HiddenSimplePaletteScreen(
                    combinations = combinations.take(5),
                    wadaColors = colors,
                    selectedCombination = selected,
                    onSelectPalette = { viewModel.selectCombination(it) },
                    onExit = {},
                    startInListView = true,
                    favoritePaletteIds = favoriteIds,
                    onToggleFavoritePalette = { viewModel.toggleFavoritePalette(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Bookmark palettes #1 and #3 from the discovery list
        composeTestRule.onNodeWithTag("all_palettes_list")
            .performScrollToNode(hasTestTag("hidden_palette_card_1"))
        composeTestRule.onNodeWithTag("palette_favorite_btn_1").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { 1 in viewModel.favoritePaletteIds.value }
        composeTestRule.onNodeWithTag("all_palettes_list")
            .performScrollToNode(hasTestTag("hidden_palette_card_3"))
        composeTestRule.onNodeWithTag("palette_favorite_btn_3").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { 3 in viewModel.favoritePaletteIds.value }
        composeTestRule.waitForIdle()

        // Toggle Favorites filter chip -> only #1 and #3 should appear
        composeTestRule.onNodeWithTag("all_palettes_favorites_filter_chip").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hidden_palette_card_1").assertExists()
        composeTestRule.onNodeWithTag("hidden_palette_card_3").assertExists()
        composeTestRule.onNodeWithTag("hidden_palette_card_2").assertDoesNotExist()

        // Open Palette #1 detail view and remove bookmark from header action
        composeTestRule.onNodeWithTag("hidden_palette_card_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hidden_palette_favorite_btn_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { 1 !in viewModel.favoritePaletteIds.value }
        composeTestRule.onNodeWithTag("palette_detail_back_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hidden_palette_card_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hidden_palette_card_3").assertExists()
    }

    @Test
    fun testOutfitPlanningFavoritePalettesQuickBarAndSheetSwitching() {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.wadaCombinations.value.size >= 4
        }

        // Seed minimal wardrobe so OutfitCanvasScreen displays the hero card & planning controls
        val context = ApplicationProvider.getApplicationContext<Context>()
        viewModel.createVirtualGarment(context, category = "Tops", hexColor = "#1D2A44")
        viewModel.createVirtualGarment(context, category = "Bottoms", hexColor = "#E5BFB1")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.allClothing.value.size >= 2 && viewModel.selectedCombination.value != null
        }

        composeTestRule.setContent {
            com.example.util.ProvideSystemAccessibility {
                com.example.ui.screens.outfit.OutfitCanvasScreen(
                    viewModel = viewModel,
                    onNavigateToCloset = {},
                    onNavigateToDigitizer = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Initially shows empty prompt inside quick bar
        composeTestRule.onNodeWithTag("favorite_palettes_empty_prompt").assertExists()

        val initialCombo = viewModel.selectedCombination.value!!
        val altCombo = viewModel.wadaCombinations.value.first { it.id != initialCombo.id }

        // Bookmark currently active palette from hero card button
        composeTestRule.onNodeWithTag("hero_favorite_palette_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { initialCombo.id in viewModel.favoritePaletteIds.value }

        // Bookmark a second palette so quick bar has two choices to switch between
        viewModel.toggleFavoritePalette(altCombo)
        composeTestRule.waitUntil(timeoutMillis = 5_000) { altCombo.id in viewModel.favoritePaletteIds.value }
        composeTestRule.waitForIdle()

        // Switch active outfit palette with 1 tap on the quick-bar item
        composeTestRule.onNodeWithTag("favorite_palettes_quick_bar").performScrollTo()
        composeTestRule.onNodeWithTag("favorite_palette_quick_item_${altCombo.id}").performScrollTo()
        composeTestRule.onNodeWithTag("favorite_palette_quick_item_${altCombo.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(altCombo.id, viewModel.selectedCombination.value?.id)

        // Open Favorite Palettes bottom sheet from top action bar and remove initialCombo
        composeTestRule.onNodeWithTag("outfit_favorite_palettes_sheet_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("favorite_palettes_sheet").assertExists()
        composeTestRule.onNodeWithTag("favorite_sheet_item_${initialCombo.id}").assertExists()
        composeTestRule.onNodeWithTag("favorite_sheet_remove_btn_${initialCombo.id}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { initialCombo.id !in viewModel.favoritePaletteIds.value }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("favorite_sheet_item_${initialCombo.id}").assertDoesNotExist()
    }

    @Test
    fun testRecreatablePalettesCardBookmarking() {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.wadaCombinations.value.isNotEmpty()
        }
        val combo = viewModel.wadaCombinations.value.first()
        val sampleItem = com.example.data.ClothingItem(
            id = 77,
            filePath = "",
            category = "Tops",
            hexColor = combo.colors.first()
        )
        val match = com.example.util.RecreatablePaletteMatch(
            combination = combo,
            matchedPieces = listOf(
                com.example.util.MatchedCategoryPiece(
                    category = "Tops",
                    item = sampleItem,
                    paletteHex = combo.colors.first(),
                    deltaE = 1.2
                )
            ),
            averageDeltaE = 1.2
        )

        composeTestRule.setContent {
            val colors by viewModel.wadaColors.collectAsState()
            val selected by viewModel.selectedCombination.collectAsState()
            val favoriteIds by viewModel.favoritePaletteIds.collectAsState()
            com.example.util.ProvideSystemAccessibility {
                com.example.ui.screens.palette.RecreatablePalettesScreen(
                    recreatablePalettes = listOf(match),
                    wadaColors = colors,
                    selectedCombination = selected,
                    onApplyAndOpenMatch = {},
                    onAddItemsToCloset = {},
                    onExitToNormalApp = {},
                    favoritePaletteIds = favoriteIds,
                    onToggleFavoritePalette = { viewModel.toggleFavoritePalette(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recreatable_palette_favorite_btn_${combo.id}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { combo.id in viewModel.favoritePaletteIds.value }
        org.junit.Assert.assertTrue(combo.id in viewModel.favoritePaletteIds.value)
    }
}
