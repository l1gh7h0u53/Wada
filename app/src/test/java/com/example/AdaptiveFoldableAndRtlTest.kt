package com.example

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ClothingRepository
import com.example.data.WadaColor
import com.example.data.WadaCombination
import com.example.ui.screens.MainScreen
import com.example.ui.screens.palette.HiddenSimplePaletteScreen
import com.example.util.AdaptiveLayoutCalculator
import com.example.util.AdaptiveNavigationType
import com.example.util.AdaptiveWidthTier
import com.example.util.AppLocaleManager
import com.example.util.FoldPosture
import com.example.util.HingeGeometry
import com.example.util.ProvideAdaptiveLayout
import com.example.util.ProvideAppLocale
import com.example.util.ProvideSystemAccessibility
import com.example.util.SupportedLanguage
import com.example.viewmodel.WardrobeViewModel
import org.junit.After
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdaptiveFoldableAndRtlTest {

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
            kotlinx.coroutines.delay(50)
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("wada_settings", Context.MODE_PRIVATE).edit().clear().commit()
        java.util.Locale.setDefault(java.util.Locale.US)
        if (::db.isInitialized) {
            db.close()
        }
    }

    @Test
    fun testAdaptiveCalculatorHandlesPhoneLandscapeMultiWindowAndFoldables() {
        // 1. Standard phone portrait stays COMPACT with BottomBar
        val phonePortrait = AdaptiveLayoutCalculator.compute(390.dp, 844.dp)
        assertEquals(AdaptiveWidthTier.COMPACT, phonePortrait.tier)
        assertEquals(AdaptiveNavigationType.BOTTOM_BAR, phonePortrait.navigationType)
        assertFalse(phonePortrait.isTabletOrFoldableMode)
        assertFalse(phonePortrait.isTwoPaneEnabled)
        assertEquals(2, phonePortrait.closetGridColumns)
        assertEquals(1.0f, phonePortrait.typographyScale, 0.001f)

        // 2. Landscape phone (800 x 380) has sw=380 < 600 -> stays COMPACT with BottomBar
        val phoneLandscape = AdaptiveLayoutCalculator.compute(800.dp, 380.dp)
        assertEquals(AdaptiveWidthTier.COMPACT, phoneLandscape.tier)
        assertEquals(AdaptiveNavigationType.BOTTOM_BAR, phoneLandscape.navigationType)
        assertFalse(phoneLandscape.isTabletOrFoldableMode)

        // 3. Foldable narrow split-screen window (360 x 720) with hinge outside bounds -> COMPACT, hinge ignored
        val externalHinge = HingeGeometry(
            posture = FoldPosture.BOOK,
            isHalfOpened = true,
            isSeparating = true,
            isOccluding = true,
            boundsLeftDp = 500.dp,
            boundsTopDp = 0.dp,
            boundsRightDp = 520.dp,
            boundsBottomDp = 720.dp
        )
        val narrowMultiWindow = AdaptiveLayoutCalculator.compute(360.dp, 720.dp, externalHinge)
        assertEquals(AdaptiveWidthTier.COMPACT, narrowMultiWindow.tier)
        assertEquals(AdaptiveNavigationType.BOTTOM_BAR, narrowMultiWindow.navigationType)
        assertEquals(FoldPosture.NONE, narrowMultiWindow.foldPosture)
        assertNull(narrowMultiWindow.hingeGeometry)

        // 4. Unfolded foldable / vertical tablet stays NavigationRail + single-column in portrait, two-pane in landscape
        val unfoldedPortrait = AdaptiveLayoutCalculator.compute(673.dp, 841.dp)
        assertEquals(AdaptiveWidthTier.MEDIUM, unfoldedPortrait.tier)
        assertEquals(AdaptiveNavigationType.NAVIGATION_RAIL, unfoldedPortrait.navigationType)
        assertTrue(unfoldedPortrait.isTabletOrFoldableMode)
        assertFalse(unfoldedPortrait.isTwoPaneEnabled)
        assertTrue(unfoldedPortrait.typographyScale > 1.0f)
        assertEquals(2, unfoldedPortrait.languageGridColumns)

        val unfoldedLandscape = AdaptiveLayoutCalculator.compute(841.dp, 673.dp)
        assertEquals(AdaptiveWidthTier.EXPANDED, unfoldedLandscape.tier)
        assertEquals(AdaptiveNavigationType.NAVIGATION_RAIL, unfoldedLandscape.navigationType)
        assertTrue(unfoldedLandscape.isTabletOrFoldableMode)
        assertTrue(unfoldedLandscape.isTwoPaneEnabled)

        val portraitTablet = AdaptiveLayoutCalculator.compute(800.dp, 1280.dp)
        assertEquals(AdaptiveWidthTier.EXPANDED, portraitTablet.tier)
        assertEquals(AdaptiveNavigationType.NAVIGATION_RAIL, portraitTablet.navigationType)
        assertTrue(portraitTablet.isTabletOrFoldableMode)
        assertFalse(portraitTablet.isTwoPaneEnabled)
        assertEquals(3, portraitTablet.closetGridColumns)

        // 5. Expanded Tablet (1120 x 800) -> EXPANDED, 3-column grids, max typography scale
        val tablet = AdaptiveLayoutCalculator.compute(1120.dp, 800.dp)
        assertEquals(AdaptiveWidthTier.EXPANDED, tablet.tier)
        assertEquals(AdaptiveNavigationType.NAVIGATION_RAIL, tablet.navigationType)
        assertEquals(3, tablet.closetGridColumns)
        assertEquals(3, tablet.languageGridColumns)
        assertEquals(1.15f, tablet.typographyScale, 0.001f)

        // 6. Book posture asymmetric vertical hinge respects both LTR and RTL pane widths cleanly
        val bookHinge = HingeGeometry(
            posture = FoldPosture.BOOK,
            isHalfOpened = true,
            isSeparating = true,
            isOccluding = true,
            boundsLeftDp = 320.dp,
            boundsTopDp = 0.dp,
            boundsRightDp = 340.dp,
            boundsBottomDp = 820.dp
        )
        val bookSpec = AdaptiveLayoutCalculator.compute(840.dp, 820.dp, bookHinge)
        assertEquals(FoldPosture.BOOK, bookSpec.foldPosture)
        val (ltrStart, ltrGap, ltrEnd) = bookSpec.resolveHorizontalSplitWidths(840.dp, isRtl = false)
        assertEquals(308.dp, ltrStart)
        assertEquals(44.dp, ltrGap)
        assertEquals(488.dp, ltrEnd)

        val (rtlStart, rtlGap, rtlEnd) = bookSpec.resolveHorizontalSplitWidths(840.dp, isRtl = true)
        assertEquals(488.dp, rtlStart)
        assertEquals(44.dp, rtlGap)
        assertEquals(308.dp, rtlEnd)

        // 7. Tabletop posture half-opened horizontal hinge computes clean top/bottom pane heights
        val tabletopHinge = HingeGeometry(
            posture = FoldPosture.TABLETOP,
            isHalfOpened = true,
            isSeparating = true,
            isOccluding = true,
            boundsLeftDp = 0.dp,
            boundsTopDp = 410.dp,
            boundsRightDp = 840.dp,
            boundsBottomDp = 430.dp
        )
        val tabletopSpec = AdaptiveLayoutCalculator.compute(840.dp, 840.dp, tabletopHinge)
        assertTrue(tabletopSpec.isTabletopPosture)
        assertEquals(FoldPosture.TABLETOP, tabletopSpec.foldPosture)
        val heights = tabletopSpec.resolveTabletopSplitHeights(840.dp)
        assertNotNull(heights)
        assertEquals(398.dp, heights!!.first)
        assertEquals(44.dp, heights.second)
        assertEquals(398.dp, heights.third)
    }

    @Test
    fun testDynamicMultiWindowResizeTransitionsBetweenNavigationRailAndBottomBarPreservingState() {
        var windowSize by mutableStateOf(DpSize(720.dp, 840.dp))

        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(windowSize)) {
                Box(modifier = Modifier.requiredSize(windowSize.width, windowSize.height)) {
                    MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
                }
            }
        }
        composeTestRule.waitForIdle()

        // Unfolded / Tablet bounds activate hidden NavigationRail automatically
        composeTestRule.onNodeWithTag("expressive_navigation_rail").assertExists()

        // Switch to Closet tab while expanded
        composeTestRule.onNodeWithTag("nav_closet").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("style_tags_row").assertExists()

        // Check Settings has zero visible tablet/foldable toggles
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Tablet", substring = true, ignoreCase = true)
        ).assertDoesNotExist()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Foldable", substring = true, ignoreCase = true)
        ).assertDoesNotExist()

        // Return to Closet tab before shrinking window
        composeTestRule.onNodeWithTag("nav_closet").performClick()
        composeTestRule.waitForIdle()

        // Resize dynamically into narrow multi-window split-screen (sw = 360.dp < 600.dp)
        windowSize = DpSize(360.dp, 720.dp)
        composeTestRule.waitForIdle()

        // Rail disappears, floating bottom bar re-activates, and Closet tab state stays intact
        composeTestRule.onNodeWithTag("expressive_navigation_rail").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_closet").assertExists()
        composeTestRule.onNodeWithTag("style_tags_row").assertExists()

        // Expand back out to Tablet width -> Rail cleanly returns with active Closet tab preserved
        windowSize = DpSize(1120.dp, 800.dp)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expressive_navigation_rail").assertExists()
        composeTestRule.onNodeWithTag("style_tags_row").assertExists()
    }

    @Test
    fun testBookAndTabletopHingesRenderTwoPanesWithoutOverlappingOrDroppingDetails() {
        val sampleCombos = listOf(
            WadaCombination(id = 1, name = "Classic", colors = listOf("#1D2A44", "#E5BFB1"), part = 1, description = ""),
            WadaCombination(id = 3, name = "Bamboo", colors = listOf("#4E6D53", "#F4F0E8"), part = 2, description = "")
        )
        val sampleColors = listOf(
            WadaColor(index = 1, name = "Indigo", hex = "#1D2A44", combinations = listOf(1)),
            WadaColor(index = 2, name = "Hermosa Pink", hex = "#E5BFB1", combinations = listOf(1)),
            WadaColor(index = 3, name = "Andover Green", hex = "#4E6D53", combinations = listOf(3))
        )
        val bookHinge = HingeGeometry(
            posture = FoldPosture.BOOK,
            isHalfOpened = true,
            isSeparating = true,
            isOccluding = true,
            boundsLeftDp = 410.dp,
            boundsTopDp = 0.dp,
            boundsRightDp = 430.dp,
            boundsBottomDp = 720.dp
        )

        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(840.dp, 720.dp))) {
                ProvideSystemAccessibility {
                    ProvideAdaptiveLayout(overrideHingeGeometry = bookHinge) {
                        HiddenSimplePaletteScreen(
                            combinations = sampleCombos,
                            wadaColors = sampleColors,
                            selectedCombination = null,
                            onSelectPalette = {},
                            onExit = {},
                            startInListView = true
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Master list and Detail card are BOTH visible simultaneously across the Book hinge
        composeTestRule.onNodeWithTag("all_palettes_list").assertExists()
        composeTestRule.onNodeWithTag("palette_detail_view_1").assertExists()

        val listBounds = composeTestRule.onNodeWithTag("all_palettes_list").fetchSemanticsNode().boundsInRoot
        val detailBounds = composeTestRule.onNodeWithTag("palette_detail_view_1").fetchSemanticsNode().boundsInRoot
        assertTrue("List pane should sit cleanly on left of Book hinge", listBounds.right < detailBounds.left)

        // Selecting Palette #3 updates the adjacent detail pane in-place
        composeTestRule.onNodeWithTag("hidden_palette_card_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("palette_detail_view_3").assertExists()
    }

    @Test
    fun testFastRtlToLtrRoundtripRestoresExactChildBoundsOrderWithoutInversion() {
        var observedDirection by mutableStateOf(LayoutDirection.Ltr)
        var observedContext: Context? = null

        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(412.dp, 892.dp))) {
                MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
                val lang by viewModel.selectedLanguage.collectAsState()
                ProvideAppLocale(selectedLanguage = lang) {
                    observedDirection = LocalLayoutDirection.current
                    observedContext = LocalContext.current
                }
            }
        }
        composeTestRule.waitForIdle()

        // Verify initial LTR bounds order
        assertEquals(LayoutDirection.Ltr, observedDirection)
        val ltrMatchLeft = composeTestRule.onNodeWithTag("nav_match").fetchSemanticsNode().boundsInRoot.left
        val ltrSettingsLeft = composeTestRule.onNodeWithTag("nav_settings").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected nav_match left of nav_settings in LTR", ltrMatchLeft < ltrSettingsLeft)

        val ltrLooksLeft = composeTestRule.onNodeWithTag("match_screen_looks_icon").fetchSemanticsNode().boundsInRoot.left
        val ltrFavBtnLeft = composeTestRule.onNodeWithTag("outfit_favorite_palettes_sheet_btn").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected Looks icon left of favorite button in LTR", ltrLooksLeft < ltrFavBtnLeft)

        // Switch EN -> AR (LTR -> RTL)
        viewModel.setAppLanguage(SupportedLanguage.AR)
        composeTestRule.waitForIdle()

        assertEquals(LayoutDirection.Rtl, observedDirection)
        val rtlMatchLeft = composeTestRule.onNodeWithTag("nav_match").fetchSemanticsNode().boundsInRoot.left
        val rtlSettingsLeft = composeTestRule.onNodeWithTag("nav_settings").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected nav_match right of nav_settings in RTL", rtlMatchLeft > rtlSettingsLeft)

        val rtlLooksLeft = composeTestRule.onNodeWithTag("match_screen_looks_icon").fetchSemanticsNode().boundsInRoot.left
        val rtlFavBtnLeft = composeTestRule.onNodeWithTag("outfit_favorite_palettes_sheet_btn").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected Looks icon right of favorite button in RTL", rtlLooksLeft > rtlFavBtnLeft)

        // Switch AR -> EN (RTL -> LTR) and confirm zero component inversion remains
        viewModel.setAppLanguage(SupportedLanguage.EN)
        composeTestRule.waitForIdle()

        assertEquals(LayoutDirection.Ltr, observedDirection)
        val restoredActivity = AppLocaleManager.findActivity(observedContext)
        if (restoredActivity != null) {
            assertEquals(View.LAYOUT_DIRECTION_LTR, restoredActivity.window.decorView.layoutDirection)
        }

        val backLtrMatchLeft = composeTestRule.onNodeWithTag("nav_match").fetchSemanticsNode().boundsInRoot.left
        val backLtrSettingsLeft = composeTestRule.onNodeWithTag("nav_settings").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected nav_match restored left of nav_settings after RTL->LTR", backLtrMatchLeft < backLtrSettingsLeft)

        val backLtrLooksLeft = composeTestRule.onNodeWithTag("match_screen_looks_icon").fetchSemanticsNode().boundsInRoot.left
        val backLtrFavBtnLeft = composeTestRule.onNodeWithTag("outfit_favorite_palettes_sheet_btn").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected Looks icon restored left of favorite button after RTL->LTR", backLtrLooksLeft < backLtrFavBtnLeft)
    }

    @Test
    fun testStartupAskPromptAndThreePillsCenteredOnPhoneScreen() {
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(390.dp, 844.dp))
            ) {
                ProvideSystemAccessibility {
                    ProvideAdaptiveLayout {
                        com.example.ui.screens.startup.StartupAskScreen(
                            recreatablePaletteCount = 12,
                            totalPaletteCount = 348,
                            closetItemCount = 6,
                            previewPaletteHexes = listOf("#1D2A44", "#E5BFB1", "#4E6D53"),
                            onChoosePalettes = {},
                            onChooseAllPalettes = {},
                            onChooseCloset = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onNodeWithTag("startup_ask_screen").fetchSemanticsNode().boundsInRoot
        val groupBounds = composeTestRule.onNodeWithTag("startup_ask_center_group").fetchSemanticsNode().boundsInRoot

        val groupCenterY = (groupBounds.top + groupBounds.bottom) / 2f
        val rootCenterY = (rootBounds.top + rootBounds.bottom) / 2f
        val topBarBottomApproxPx = (rootBounds.height * 0.14f)
        assertTrue(
            "Expected startup ask center group to have breathing room below top bar (top=${groupBounds.top}, threshold=$topBarBottomApproxPx)",
            groupBounds.top > topBarBottomApproxPx
        )
        assertTrue(
            "Expected startup ask center group to sit near vertical middle (groupCenterY=$groupCenterY, rootCenterY=$rootCenterY)",
            kotlin.math.abs(groupCenterY - rootCenterY) < rootBounds.height * 0.12f
        )
    }

    @Test
    fun testVerticalTabletClosetOutfitAndSheetStaySingleColumnWithRailAndZeroClipping() {
        val windowSize = DpSize(800.dp, 1280.dp)
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(windowSize)) {
                Box(modifier = Modifier.requiredSize(windowSize.width, windowSize.height)) {
                    MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
                }
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot

        // 1. Vertical tablet keeps side Navigation Rail
        val railBounds = composeTestRule.onNodeWithTag("expressive_navigation_rail")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot

        // 2. Outfit tab renders single-column with unclipped top actions and season filter row
        val lookbookBtnBounds = composeTestRule.onNodeWithTag("outfit_open_lookbook_btn")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot
        val favSheetBtnBounds = composeTestRule.onNodeWithTag("outfit_favorite_palettes_sheet_btn")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot
        val seasonRowBounds = composeTestRule.onNodeWithTag("outfit_season_filter_row")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Lookbook button clipped or overlapped rail", lookbookBtnBounds.left >= railBounds.right - 2f && lookbookBtnBounds.right <= rootBounds.right + 1f)
        assertTrue("Favorite sheet button clipped horizontally", favSheetBtnBounds.right <= rootBounds.right + 1f)
        assertTrue("Outfit season filter row clipped horizontally", seasonRowBounds.left >= railBounds.right - 2f && seasonRowBounds.right <= rootBounds.right + 1f)

        // Open Lookbook sheet in vertical tablet mode -> should render tabbed single-pane sheet cleanly
        composeTestRule.onNodeWithTag("outfit_open_lookbook_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lookbook_sheet_dialog").assertExists()
        composeTestRule.onNodeWithTag("lookbook_tab_saved").assertExists()
        composeTestRule.onNodeWithTag("lookbook_tab_wear_log").assertExists()
        composeTestRule.onNodeWithTag("close_lookbook_dialog_btn").performClick()
        composeTestRule.waitForIdle()

        // 3. Switch to Closet tab -> single-column scrollable layout with flowing filters inside bounds
        composeTestRule.onNodeWithTag("nav_closet").performClick()
        composeTestRule.waitForIdle()

        listOf(
            "closet_planning_hub_row",
            "closet_hub_gaps_btn",
            "closet_hub_packing_btn",
            "closet_hub_custom_palette_btn",
            "closet_hub_shop_btn",
            "style_tags_row",
            "closet_color_search_input",
            "color_group_filter_row",
            "closet_season_laundry_row"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performScrollTo()
            val bounds = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Closet node $tag should sit right of rail (${railBounds.right}) and inside root (${rootBounds.right}), got [${bounds.left}, ${bounds.right}]",
                bounds.left >= railBounds.right - 2f && bounds.right <= rootBounds.right + 1f
            )
        }
    }

    @Test
    fun testCompactVerticalTablet600dpClosetAndSettingsFitInsideRootBounds() {
        val windowSize = DpSize(600.dp, 1024.dp)
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(windowSize)) {
                Box(modifier = Modifier.requiredSize(windowSize.width, windowSize.height)) {
                    MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
                }
            }
        }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        val railBounds = composeTestRule.onNodeWithTag("expressive_navigation_rail")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot

        // Check Closet filters on 600dp vertical tablet
        composeTestRule.onNodeWithTag("nav_closet").performClick()
        composeTestRule.waitForIdle()

        listOf(
            "closet_planning_hub_row",
            "style_tags_row",
            "color_group_filter_row",
            "closet_season_laundry_row"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performScrollTo()
            val bounds = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Closet node $tag overflows 600dp vertical tablet bounds: [${bounds.left}, ${bounds.right}] vs [${railBounds.right}, ${rootBounds.right}]",
                bounds.left >= railBounds.right - 2f && bounds.right <= rootBounds.right + 1f
            )
        }

        // Check Settings backup buttons stay inside root bounds on 600dp vertical tablet
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_backup_export_btn").performScrollTo()
        val exportBounds = composeTestRule.onNodeWithTag("settings_backup_export_btn").fetchSemanticsNode().boundsInRoot
        val importBounds = composeTestRule.onNodeWithTag("settings_backup_import_btn").fetchSemanticsNode().boundsInRoot
        assertTrue("Export backup button clipped", exportBounds.left >= railBounds.right - 2f && exportBounds.right <= rootBounds.right + 1f)
        assertTrue("Import backup button clipped", importBounds.left >= railBounds.right - 2f && importBounds.right <= rootBounds.right + 1f)
    }

    @Test
    fun testMobilePortrait360dpKeepsFilterRowsAndTopActionsCompact() {
        val windowSize = DpSize(360.dp, 800.dp)
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(windowSize)) {
                Box(modifier = Modifier.requiredSize(windowSize.width, windowSize.height)) {
                    MainScreen(viewModel = viewModel, initialBypassStartupPrompt = true)
                }
            }
        }
        composeTestRule.waitForIdle()

        val density = composeTestRule.density.density
        val maxSingleRowPx = 56f * density

        // 1. Outfit top bar Lookbook + Favorites stay on one compact row, and Season strip is single-row
        val lookbookBounds = composeTestRule.onNodeWithTag("outfit_open_lookbook_btn")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot
        val favSheetBounds = composeTestRule.onNodeWithTag("outfit_favorite_palettes_sheet_btn")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Lookbook and Favorites buttons wrapped onto two rows on 360dp mobile",
            kotlin.math.abs(lookbookBounds.top - favSheetBounds.top) < 8f * density
        )

        val outfitSeasonBounds = composeTestRule.onNodeWithTag("outfit_season_filter_row")
            .assertExists()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Outfit season strip stacked vertically on mobile (height=${outfitSeasonBounds.height / density}dp)",
            outfitSeasonBounds.height <= maxSingleRowPx
        )

        // 2. Closet filter strips stay single-row horizontally scrollable on mobile
        composeTestRule.onNodeWithTag("nav_closet").performClick()
        composeTestRule.waitForIdle()

        listOf(
            "closet_planning_hub_row",
            "style_tags_row",
            "wada_color_quick_filters_row",
            "color_group_filter_row",
            "closet_season_laundry_row"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performScrollTo()
            val bounds = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue(
                "Closet strip $tag wrapped vertically on mobile (height=${bounds.height / density}dp)",
                bounds.height <= maxSingleRowPx
            )
        }
    }
}

