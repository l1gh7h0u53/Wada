# 🎨 Wada

> A modern vibe coded Android color-matching & wardrobe canvas powered by Sanzo Wada’s pioneering 1930s color combinations (*Haishoku Sōkan* • 配色総鑑).

[![Version](https://img.shields.io/badge/version-1.8.0-blue.svg)](https://github.com/your-username/wada/releases/tag/v1.8.0)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%20Design-M3%20Expressive-7B1FA2.svg)](https://m3.material.io/)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

---

## 📖 Overview

**Wada** bridges historical color theory and modern sartorial styling—100% offline. Built on top of **Sanzo Wada’s 348 avant-garde color combinations** from 1930s Japan, Wada analyzes your real wardrobe pieces using perceptual **CIELAB $\Delta E$ color science** to build dynamically harmonized outfits, plan trip capsules, track wears, and uncover wardrobe color gaps.

Whether you're pairing daily outfits, shopping in-store, or exporting print-ready and digital swatches for external design tools (Figma, Canva, Procreate, Photoshop, Illustrator, CSS, Jetpack Compose), Wada delivers a zen, adaptive Material 3 experience rooted in traditional Japanese color aesthetics.

---

## ✨ Key Features

### 🎨 1930s Sanzo Wada Color Engine & Custom Palettes
* **Authentic 348 Palette Catalog**: Complete catalog of combinations from *Haishoku Sōkan* (配色総鑑), spanning 2-color, 3-color, and 4-color palettes (Parts 1–3).
* **Custom User Palettes**: Compose and save your own 2–4 swatch Wada-inspired combinations (picking from the 143 traditional colors, closet items, or custom hex codes) that can be browsed, bookmarked, applied, and exported alongside the 348 historical palettes.
* **Traditional Color Registry**: Every swatch is mapped with its English name, Japanese Romaji, Kanji, and Hex code (e.g., *Uguisucha* • 鶯茶 `#6B6B47`, *Shinshu* • 眞朱 `#AB4B38`, *Asagi* • 浅葱 `#33A3A1`).
* **CIELAB $\Delta E$ Color Science**: Accurate garment color matching using perceptual Delta-E distance calculation to pair physical clothing with Wada’s historical swatches.

### 👔 Match, Outfit Canvas & Lookbook
* **Dynamic Outfit Harmonization**: Automatically suggests top-matching clean garments based on your selected Wada palette and optional Season filter.
* **Saved Outfits & Wear Calendar (Lookbook)**: Pin and name exact outfit combinations (Top + Bottom + Shoes + Accessory, paired palette ID, and harmony score) for occasions like *Casual*, *Work*, *Weekend*, *Rainy Day*, or *Formal*.
* **Wear Log & Rotation Nudge**: One-tap **Wore Today** logging increments garment and outfit wear counts locally in Room, records dated wear history, and gently favors least-worn clean garments during outfit matching.
* **Score & Harmony Breakdown**: Live calculations of overall outfit harmony percentages and visual $\Delta E$ accuracy metrics.
* **Theme Application**: Apply any Wada palette directly to your app workspace theme in one tap.

### 🧥 Wardrobe, Closet & Offline Planning Hub
* **Zero-Permission Photo Capture**: Native integration with Android Photo Picker (`ActivityResultContracts.PickVisualMedia`) and Camera—no intrusive storage permissions required.
* **Laundry & Season Controls**: One-tap **In Laundry / Clean** toggle on closet garments (dirty items are skipped by default across Outfit Matching, Daily Inspiration, Recreatable Palettes, Color Gaps, Shopping Check, and Trip Packing) plus **Season tags** (`Spring`, `Summer`, `Autumn`, `Winter`) and filter chips.
* **Wardrobe "Color Gap" Analyzer**: Uses local CIELAB math to identify the 1–2 missing Wada pigments—and suggested categories—that unlock the highest number of new Recreatable Palettes in your closet.
* **Shopping Companion Mode**: Offline *"Will this match my closet?"* check via Photo Picker, Camera snap, Wada pigment selector, or hex input to see matching closet garments and newly unlocked palettes while shopping.
* **Offline Trip Capsule Packing Builder**: Pick a 3–7 day duration, optional season, or target Wada palette to deterministically build a minimal capsule wardrobe maximizing high-harmony daily outfits, saved as a checkable packing list in Room.
* **Material 3 Expressive Category Manager**: Custom apparel organization (Tops, Bottoms, Outerwear, Shoes, Accessories) featuring pill-shaped tonal chips and inline state persistence.

### 📐 Pro Designer & Palette Export Suite
* **High-Resolution & Vector Exports**: Export any historical or custom palette as a high-DPI print-ready **PNG** card or scalable **SVG** swatch sheet.
* **Design App & Developer Formats**: Export palettes directly to **`.aco`** (Adobe Photoshop / Procreate), **`.ase`** (Adobe Swatch Exchange), **CSS variables**, and **Jetpack Compose `Color(0xFF...)` tokens** via the Android Share Sheet or clipboard.

### 💾 Local Backup & Restore (`.zip`)
* **100% Offline Wardrobe Archive**: Bundle all Room garment metadata, saved outfits, wear logs, custom palettes, packing trips, favorite palettes, app preferences, and internal garment photos into a single `.zip` archive via Android’s Storage Access Framework (`CreateDocument` / `OpenDocument`).
* **Smart Merge or Replace**: Inspects `.zip` archives before restoring and prompts whether to **Merge with Existing** items or **Replace All** wardrobe data on the device.

### 📱 Home Screen Glance Widget (Offline)
* **Daily Style Inspiration on Your Launcher**: Built with Jetpack Glance to display today’s deterministic Daily Style Inspiration color swatches and Wada palette number directly on your Android home screen—opening straight into the **Outfit Canvas** when tapped.

### 📚 Educational Color Harmony Principles
* **Historical & Theory Lore**: Educational dialogs on the Outfit Canvas highlighting color harmony principles (Dyad, Complementary, Triadic, Split-Complementary, Nuanced Earth Tones, and Heian Court aesthetic influences).
* **Contextual Harmony Snippets**: Insights into contrast ratios, temperature balance, and Wada's pioneering 1930s avant-garde color theories.

### 🧘 Secret "Simple Palette" Mode (Easter Egg)
* **Secret Access Flow**: Tap the **Looks App Icon** 7 times in the top-left corner to unlock a distraction-free, zen palette browser.
* **Minimalist Swatch Cards**: Browse sequential palettes (1 to 348, including #347 and #348) with strict boundary control, native back handling (`BackHandler`), and multi-format export buttons.

---

## 🎨 Material 3 Expressive Theming

* **Authentic Washi & Sumi Theme**: Inspired by traditional Japanese Washi paper (`#F7F4EB`) and Sumi ink (`#1A1715`).
* **Monet Dynamic Color**: Adapts natively to Android Material You wallpaper palettes.
* **Adaptive Tablet & Foldable Layouts**: Automatically scales grids, typography, and two-pane layouts based on live window size and fold hinges (`androidx.window`), switching the floating bottom bar to a side `NavigationRail` on expanded screens and multi-window sizes.
* **Edge-to-Edge & Fast RTL/LTR Switching**: Seamless `WindowInsets` handling and fast layout-direction transitions across supported languages.
* **Adaptive App Bar**: Dynamic app icon rendering (`#000000` on Light Mode / `#FFFFFF` on Dark Mode).

---

## 🛠️ Tech Stack & Architecture

* **Language**: 100% Kotlin
* **UI Framework**: Jetpack Compose, Material 3 Expressive Components & Jetpack Glance (Home Screen Widget)
* **Adaptive & Windowing**: Jetpack `androidx.window` WindowSizeClass & FoldingFeature hinge awareness
* **Architecture**: Reactive MVVM with Kotlin `StateFlow` and Coroutines
* **Database**: Local Jetpack Room SQLite persistence with automatic schema migrations (v7) & SAF `.zip` backup/restore
* **Color Math**: Custom CIELAB $\Delta E$ calculation engine, combinatorial capsule matching, & Android Palette API
* **Security**: 100% offline wardrobe & styling pipeline with zero hardcoded API keys or external runtime trackers

---

## 🚀 Recent Release Notes (v1.8.0)

* **Build Bump**: Updated to `versionName` **1.8.0** (`versionCode` 10) across Gradle, Settings, and documentation.
* **Saved Outfits & Wear Calendar (Lookbook)**: Pin and name exact outfits (`SavedOutfit`) with occasion tags, plus one-tap **Wore Today** logging (`WearLogEntry`) that tracks wear history and nudges least-worn clean garments forward.
* **Color Gap Analyzer & Shopping Companion**: Offline CIELAB analysis finding 1–2 missing Wada pigments that unlock the most Recreatable Palettes, plus an in-store **Shopping Companion** check via Photo Picker, Camera, Wada pigment picker, or hex input.
* **Offline Trip Capsule Packing Builder**: Deterministic 3–7 day capsule planner maximizing distinct high-harmony outfits with Room-persisted checkable packing items.
* **Local Backup & Restore (`.zip`)**: Storage Access Framework export/import bundling Room data, settings, and garment images into a `.zip` archive with a **Merge** or **Replace** restore prompt.
* **Pro Designer Exports, Laundry/Season Toggles & Custom Palettes**: Added `.aco`, `.ase`, `.svg`, CSS, and Compose `Color()` exports; **In Laundry / Clean** auto-skipping and `Spring`/`Summer`/`Autumn`/`Winter` season filters; and custom 2–4 swatch user palettes.
* **Offline Glance Home Screen Widget**: Launcher widget displaying today’s Daily Style Inspiration swatches and palette number that opens straight into the Outfit Canvas.
* **Automatic Tablet & Foldable Adaptive Mode**: Live `smallestScreenWidth` and fold/hinge awareness switching to a side `NavigationRail` and two-pane layouts across multi-window sizes.
* **Faster RTL/LTR Switching & Startup Prompt Layout**: Synchronous pre-frame `ProvideAppLocale` direction updates to eliminate inverted UI glitches when switching RTL <-> LTR, plus re-centering the *"What would you like to open?"* three-pill startup prompt vertically on screen.

---

## 🤝 AI Collaboration Disclosure

In creating this Kotlin Application, I collaborated with Gemini to assist with Coding, UI/UX, Bug Fixing, Feature Implementation and Planing. I affirm that all AI-generated and co-created content underwent thorough review and evaluation. The final output accurately reflects my understanding, expertise, and intended meaning. While AI assistance was instrumental in the process, I maintain full responsibility for the content, its accuracy, and its presentation. This disclosure is made in the spirit of transparency and to acknowledge the role of AI in the creation process.

---

## 📄 License

This project is licensed under the GPL-3.0 License - see the [LICENSE](LICENSE) file for details.
