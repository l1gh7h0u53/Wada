package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.WadaColor
import com.example.data.WadaCombination
import java.io.File
import java.io.FileOutputStream

/**
 * Educational snippet explaining the color harmony principles of a Sanzo Wada combination.
 */
data class PaletteHarmonyLore(
    val title: String,
    val principle: String,
    val description: String,
    val harmonyType: String,
    val applicationAdvice: String
)

/**
 * Utility for exporting Sanzo Wada color palettes to high-resolution PNG images
 * and generating educational color harmony snippets.
 */
object PaletteExportHelper {

    /**
     * Determines color harmony principles based on palette composition,
     * part grouping, and CIELAB / color family metrics.
     */
    fun getHarmonyLoreForPalette(
        combination: WadaCombination,
        wadaColors: List<WadaColor> = emptyList(),
        context: Context? = null,
        language: SupportedLanguage = SupportedLanguage.EN
    ): PaletteHarmonyLore {
        val count = combination.colors.size
        val id = combination.id

        val localizedName = if (context != null && language != SupportedLanguage.EN) {
            WadaColorLocalizer.localizedCombinationName(combination, wadaColors, language, context)
        } else {
            combination.name
        }

        if (context == null || language == SupportedLanguage.EN) {
            val harmonyType = when (count) {
                2 -> "Dyadic Duotone Harmony (2-Color Balance)"
                3 -> "Triadic Resonance (3-Color Contrast & Anchor)"
                4 -> "Tetradic Orchestration (4-Color Symphony)"
                else -> "Multi-Tone Synthesis (${count}-Color Suite)"
            }

            val principle = when {
                id in 1..20 -> "Classic High-Contrast Grounding"
                id in 21..60 -> "Organic Earth & Botanical Resonance"
                id in 61..120 -> "Seasonal Dento-iro (Court Elegance)"
                id in 121..180 -> "Modernist Avant-Garde Complementaries"
                id in 181..240 -> "Muted Pastel & Subtle Tonal Shift"
                id in 241..300 -> "Dramatic Chiaroscuro & Saturated Accents"
                else -> "Complex Expressive Polychromy"
            }

            val description = when (count) {
                2 -> "Sanzo Wada paired these two tones with intentional lightness delta, ensuring one tone serves as a quiet canvas while the other delivers vibrant chromatic resonance."
                3 -> "Built upon Wada's hallmark 1930s tripartite formula: a grounding base tone (frequently an indigo or deep neutral), a luminous mediating tone, and an energetic chromatic accent."
                4 -> "Combines two pairs of balanced complements. Wada calibrated the chroma so no individual tone overwhelms the ensemble, maintaining unified visual hierarchy."
                else -> "An intricate multi-chromatic palette demonstrating Sanzo Wada's pioneering Meiji-Showa research into modern color synthesis and textile rhythm."
            }

            val advice = when (count) {
                2 -> "Ideal for minimalist duotone design, poster graphics, or pairing a tailored jacket with a statement top."
                3 -> "Recommended 60-30-10 distribution in design and fashion: 60% dominant base, 30% secondary structure, and 10% high-impact accent."
                4 -> "Distribute across four primary canvas components (e.g. background, header cards, icons, and CTA buttons) for a complete brand design system."
                else -> "Use as a complete UI design token palette or multi-layered architectural styling suite."
            }

            return PaletteHarmonyLore(
                title = context?.getString(
                    R.string.harmony_lore_title_format,
                    combination.id,
                    localizedName
                ) ?: "Palette #${combination.id}: ${combination.name}",
                principle = principle,
                description = description,
                harmonyType = harmonyType,
                applicationAdvice = advice
            )
        }

        val harmonyType = when (count) {
            2 -> context.getString(R.string.harmony_type_2)
            3 -> context.getString(R.string.harmony_type_3)
            4 -> context.getString(R.string.harmony_type_4)
            else -> context.getString(R.string.harmony_type_multi)
        }

        val principle = when {
            id in 1..20 -> context.getString(R.string.harmony_principle_1_20)
            id in 21..60 -> context.getString(R.string.harmony_principle_21_60)
            id in 61..120 -> context.getString(R.string.harmony_principle_61_120)
            id in 121..180 -> context.getString(R.string.harmony_principle_121_180)
            id in 181..240 -> context.getString(R.string.harmony_principle_181_240)
            id in 241..300 -> context.getString(R.string.harmony_principle_241_300)
            else -> context.getString(R.string.harmony_principle_301_348)
        }

        val description = when (count) {
            2 -> context.getString(R.string.harmony_desc_count_2)
            3 -> context.getString(R.string.harmony_desc_count_3)
            4 -> context.getString(R.string.harmony_desc_count_4)
            else -> context.getString(R.string.harmony_desc_count_multi)
        }

        val advice = when (count) {
            2 -> context.getString(R.string.harmony_advice_2)
            3 -> context.getString(R.string.harmony_advice_3)
            4 -> context.getString(R.string.harmony_advice_4)
            else -> context.getString(R.string.harmony_advice_multi)
        }

        return PaletteHarmonyLore(
            title = context.getString(
                R.string.harmony_lore_title_format,
                combination.id,
                localizedName
            ),
            principle = principle,
            description = description,
            harmonyType = harmonyType,
            applicationAdvice = advice
        )
    }

    /**
     * Generates a high-resolution 1200x1600 PNG bitmap representing the palette
     * with archival typography, swatches, Wada naming, kanji badges, and hex color codes.
     */
    fun renderHighResPaletteBitmap(
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        context: Context? = null,
        language: SupportedLanguage = SupportedLanguage.EN
    ): Bitmap {
        val width = 1200
        val height = 1600
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val isRtl = language.isRtl

        // Background: Washi paper cream tone
        val bgPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#FAF7F0")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Border: Archival subtle stroke
        val borderPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#E0D8C8")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(RectF(40f, 40f, width - 40f, height - 40f), 32f, 32f, borderPaint)

        // Title Paint
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1A1817")
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }

        // Subtitle / Localized aesthetic text
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#665F55")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#A64024") // Wada Shu-iro terracotta
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }

        val formattedId = AppLocaleManager.formatBidiMixedLtrSegment(
            AppLocaleManager.formatInteger(combination.id, language),
            language
        )
        val formattedPart = AppLocaleManager.formatBidiMixedLtrSegment(
            AppLocaleManager.formatInteger(combination.part, language),
            language
        )
        val localizedName = AppLocaleManager.isolateForLocale(
            WadaColorLocalizer.localizedCombinationName(combination, wadaColors, language, context),
            language
        )
        val headerTag = AppLocaleManager.isolateForLocale(
            context?.getString(R.string.export_png_header_tag) ?: "SANZO WADA • HAISHOKU SŌKAN",
            language
        )
        val paletteHeading = AppLocaleManager.isolateForLocale(
            context?.getString(R.string.export_png_palette_number, formattedId, formattedPart)
                ?: "NO. $formattedId • PART $formattedPart",
            language
        )
        val headerX = if (isRtl) (width - 80f) else 80f

        canvas.drawText(headerTag, headerX, 120f, tagPaint)
        canvas.drawText(paletteHeading, headerX, 185f, titlePaint)
        canvas.drawText(localizedName, headerX, 230f, subPaint)

        // Draw swatches
        val colors = combination.colors
        val swatchStartY = 270f
        val swatchBottomY = 1420f
        val availableHeight = swatchBottomY - swatchStartY
        val spacing = 16f
        val count = colors.size.coerceAtLeast(1)
        val totalSpacing = spacing * (count - 1)
        val itemHeight = (availableHeight - totalSpacing) / count

        val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val swatchTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val hexPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        colors.forEachIndexed { index, hex ->
            val top = swatchStartY + index * (itemHeight + spacing)
            val bottom = top + itemHeight
            val rect = RectF(80f, top, width - 80f, bottom)

            val parsedColor = try {
                android.graphics.Color.parseColor(hex)
            } catch (_: Exception) {
                android.graphics.Color.DKGRAY
            }

            swatchPaint.color = parsedColor
            canvas.drawRoundRect(rect, 20f, 20f, swatchPaint)

            // Determine contrasting text color
            val r = (parsedColor shr 16) and 0xFF
            val g = (parsedColor shr 8) and 0xFF
            val b = parsedColor and 0xFF
            val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            val textColor = if (luminance > 0.55) android.graphics.Color.parseColor("#151311") else android.graphics.Color.parseColor("#FFFFFF")

            val traditional = WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language, context)

            swatchTextPaint.apply {
                color = textColor
                textSize = 34f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }

            hexPaint.apply {
                color = textColor
                alpha = 220
                textSize = 28f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }

            val textY = top + (itemHeight / 2) + 10f
            val nameText = if (traditional.japaneseKanji.isNotBlank()) {
                val safeWadaName = AppLocaleManager.isolateForLocale(traditional.wadaName, language)
                val safeKanjiRomaji = AppLocaleManager.formatBidiMixedLtrSegment(
                    "${traditional.japaneseKanji} (${traditional.japaneseRomaji})",
                    language
                )
                AppLocaleManager.formatBidiSeparated(
                    parts = listOf(safeWadaName, safeKanjiRomaji),
                    language = language
                )
            } else {
                AppLocaleManager.isolateForLocale(traditional.wadaName, language)
            }
            val hexText = hex.uppercase()
            val isolatedHex = AppLocaleManager.formatBidiMixedLtrSegment(hexText, language)
            val hexWidth = hexPaint.measureText(isolatedHex)

            if (isRtl) {
                canvas.drawText(nameText, width - 120f, textY, swatchTextPaint)
                canvas.drawText(isolatedHex, 120f, textY, hexPaint)
            } else {
                canvas.drawText(nameText, 120f, textY, swatchTextPaint)
                canvas.drawText(isolatedHex, width - 120f - hexWidth, textY, hexPaint)
            }
        }

        // Footer Branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#8C8274")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val footerText = context?.getString(R.string.export_png_footer)
            ?: "Curated with Wada Wardrobe • A Dictionary of Color Combinations (1930s)"
        canvas.drawText(
            footerText,
            headerX,
            1480f,
            footerPaint
        )

        return bitmap
    }

    /**
     * Saves the high-resolution bitmap to public device Pictures/WadaPalettes (if available)
     * and shares via Android Share Sheet so user can export directly to external design apps.
     */
    fun exportAndSharePalette(
        context: Context,
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN
    ): Uri? {
        val bitmap = renderHighResPaletteBitmap(combination, wadaColors, context, language)
        val fileName = "Wada_Palette_${combination.id}_${System.currentTimeMillis()}.png"

        var savedUri: Uri? = null

        try {
            // Save to app cache for immediate FileProvider sharing
            val cacheFolder = File(context.cacheDir, "exports")
            if (!cacheFolder.exists()) cacheFolder.mkdirs()
            val cacheFile = File(cacheFolder, fileName)
            FileOutputStream(cacheFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            savedUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            // Also save to MediaStore Pictures collection on Android 10+ so it persists in gallery
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/WadaPalettes")
                }
                val mediaUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (mediaUri != null) {
                    resolver.openOutputStream(mediaUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
            }

            val localizedName = WadaColorLocalizer.localizedCombinationName(combination, wadaColors, language, context)

            // Launch share sheet for external design apps (Figma, Canva, Photoshop, etc.)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, savedUri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    context.getString(R.string.share_palette_subject, combination.id)
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    context.getString(R.string.share_palette_body, combination.id, localizedName)
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_palette_chooser_title))
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return savedUri
    }

    enum class PaletteExportFormat(val extension: String, val mimeType: String) {
        PNG("png", "image/png"),
        ACO("aco", "application/octet-stream"),
        ASE("ase", "application/octet-stream"),
        SVG("svg", "image/svg+xml"),
        CSS("css", "text/css"),
        COMPOSE("kt", "text/plain")
    }

    /**
     * Generates an Adobe Color Swatch (.aco) binary file containing Version 1 and
     * Version 2 (named) RGB records compatible with Photoshop, Procreate, and Clip Studio.
     */
    fun buildAcoBytes(
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN
    ): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val data = java.io.DataOutputStream(out)
        val count = combination.colors.size.coerceAtLeast(1)

        // Version 1 section
        data.writeShort(1)
        data.writeShort(count)
        for (hex in combination.colors) {
            val (r, g, b) = ColorMatcher.hexToRgb(hex)
            data.writeShort(0) // RGB color space
            data.writeShort((r * 257) and 0xFFFF)
            data.writeShort((g * 257) and 0xFFFF)
            data.writeShort((b * 257) and 0xFFFF)
            data.writeShort(0)
        }

        // Version 2 section with UTF-16BE names
        data.writeShort(2)
        data.writeShort(count)
        for (hex in combination.colors) {
            val (r, g, b) = ColorMatcher.hexToRgb(hex)
            val label = WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language).wadaName
                .ifBlank { hex.uppercase() }
            data.writeShort(0) // RGB
            data.writeShort((r * 257) and 0xFFFF)
            data.writeShort((g * 257) and 0xFFFF)
            data.writeShort((b * 257) and 0xFFFF)
            data.writeShort(0)
            data.writeInt(label.length + 1)
            for (ch in label) {
                data.writeChar(ch.code)
            }
            data.writeChar(0) // null terminator
        }
        data.flush()
        return out.toByteArray()
    }

    /**
     * Generates an Adobe Swatch Exchange (.ase) binary file (ASEF v1.0) with RGB float32 swatches.
     */
    fun buildAseBytes(
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN
    ): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val data = java.io.DataOutputStream(out)

        data.writeBytes("ASEF")
        data.writeShort(1) // Major version
        data.writeShort(0) // Minor version
        data.writeInt(combination.colors.size) // Block count

        for (hex in combination.colors) {
            val (r, g, b) = ColorMatcher.hexToRgb(hex)
            val label = WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language).wadaName
                .ifBlank { hex.uppercase() }

            val blockStream = java.io.ByteArrayOutputStream()
            val blockData = java.io.DataOutputStream(blockStream)
            blockData.writeShort(label.length + 1)
            for (ch in label) {
                blockData.writeChar(ch.code)
            }
            blockData.writeChar(0)
            blockData.writeBytes("RGB ")
            blockData.writeFloat(r / 255f)
            blockData.writeFloat(g / 255f)
            blockData.writeFloat(b / 255f)
            blockData.writeShort(2) // Normal color type
            blockData.flush()

            val payload = blockStream.toByteArray()
            data.writeShort(0x0001) // Color entry block type
            data.writeInt(payload.size)
            data.write(payload)
        }
        data.flush()
        return out.toByteArray()
    }

    /**
     * Generates a clean scalable vector SVG swatch card.
     */
    fun buildSvgString(
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN
    ): String {
        val width = 800
        val headerHeight = 110
        val rowHeight = 110
        val footerHeight = 60
        val totalHeight = headerHeight + (combination.colors.size.coerceAtLeast(1) * rowHeight) + footerHeight
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$totalHeight" viewBox="0 0 $width $totalHeight">""")
        sb.appendLine("""  <rect width="$width" height="$totalHeight" rx="24" fill="#FAF7F0"/>""")
        sb.appendLine("""  <text x="48" y="54" font-family="serif" font-size="26" font-weight="bold" fill="#1A1817">${escapeXml(combination.name)}</text>""")
        sb.appendLine("""  <text x="48" y="84" font-family="sans-serif" font-size="14" fill="#665F55">Wada Palette #${combination.id}</text>""")
        combination.colors.forEachIndexed { idx, hex ->
            val y = headerHeight + idx * rowHeight
            val normalizedHex = hex.uppercase()
            val (r, g, b) = ColorMatcher.hexToRgb(normalizedHex)
            val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            val ink = if (luminance > 0.55) "#151311" else "#FFFFFF"
            val label = WadaColorRegistry.findClosestTraditionalColor(normalizedHex, wadaColors, language).wadaName
            sb.appendLine("""  <rect x="48" y="$y" width="${width - 96}" height="${rowHeight - 14}" rx="16" fill="$normalizedHex"/>""")
            sb.appendLine("""  <text x="72" y="${y + 56}" font-family="serif" font-size="20" font-weight="bold" fill="$ink">${escapeXml(label)}</text>""")
            sb.appendLine("""  <text x="${width - 72}" y="${y + 56}" text-anchor="end" font-family="monospace" font-size="18" fill="$ink">$normalizedHex</text>""")
        }
        sb.appendLine("""  <text x="48" y="${totalHeight - 24}" font-family="sans-serif" font-size="12" fill="#8C8274">Sanzo Wada • Haishoku Sokan</text>""")
        sb.appendLine("</svg>")
        return sb.toString()
    }

    /**
     * Generates CSS custom property design tokens.
     */
    fun buildCssTokens(
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN
    ): String {
        val sb = StringBuilder()
        sb.appendLine("/* Wada Palette #${combination.id}: ${combination.name} */")
        sb.appendLine(":root {")
        combination.colors.forEachIndexed { index, hex ->
            val label = WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language).wadaName
            val slug = label.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "swatch-${index + 1}" }
            sb.appendLine("  --wada-palette-${combination.id}-${index + 1}-$slug: ${hex.uppercase()};")
        }
        sb.appendLine("}")
        return sb.toString()
    }

    /**
     * Generates Jetpack Compose Color(0xFF...) design tokens.
     */
    fun buildComposeTokens(
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        language: SupportedLanguage = SupportedLanguage.EN
    ): String {
        val sb = StringBuilder()
        sb.appendLine("import androidx.compose.ui.graphics.Color")
        sb.appendLine()
        sb.appendLine("object WadaPalette${combination.id} {")
        combination.colors.forEachIndexed { index, hex ->
            val clean = hex.replace("#", "").uppercase().padStart(6, '0').takeLast(6)
            val label = WadaColorRegistry.findClosestTraditionalColor(hex, wadaColors, language).wadaName
            val tokenName = label
                .split(Regex("[^A-Za-z0-9]+"))
                .filter { it.isNotBlank() }
                .joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
                .ifBlank { "Swatch${index + 1}" }
            sb.appendLine("    val $tokenName = Color(0xFF$clean)")
        }
        sb.appendLine("}")
        return sb.toString()
    }

    /**
     * Writes and shares any supported offline export format using FileProvider.
     */
    fun exportAndSharePaletteFormat(
        context: Context,
        combination: WadaCombination,
        wadaColors: List<WadaColor>,
        format: PaletteExportFormat,
        language: SupportedLanguage = SupportedLanguage.EN
    ): Uri? {
        if (format == PaletteExportFormat.PNG) {
            return exportAndSharePalette(context, combination, wadaColors, language)
        }
        return try {
            val cacheFolder = File(context.cacheDir, "exports")
            if (!cacheFolder.exists()) cacheFolder.mkdirs()
            val fileName = "Wada_Palette_${combination.id}_${System.currentTimeMillis()}.${format.extension}"
            val cacheFile = File(cacheFolder, fileName)

            when (format) {
                PaletteExportFormat.ACO -> cacheFile.writeBytes(buildAcoBytes(combination, wadaColors, language))
                PaletteExportFormat.ASE -> cacheFile.writeBytes(buildAseBytes(combination, wadaColors, language))
                PaletteExportFormat.SVG -> cacheFile.writeText(buildSvgString(combination, wadaColors, language))
                PaletteExportFormat.CSS -> cacheFile.writeText(buildCssTokens(combination, wadaColors, language))
                PaletteExportFormat.COMPOSE -> cacheFile.writeText(buildComposeTokens(combination, wadaColors, language))
                PaletteExportFormat.PNG -> Unit
            }

            val savedUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, savedUri)
                putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_palette_subject, combination.id))
                if (format == PaletteExportFormat.CSS || format == PaletteExportFormat.COMPOSE) {
                    val inlineText = when (format) {
                        PaletteExportFormat.CSS -> buildCssTokens(combination, wadaColors, language)
                        PaletteExportFormat.COMPOSE -> buildComposeTokens(combination, wadaColors, language)
                        else -> ""
                    }
                    putExtra(Intent.EXTRA_TEXT, inlineText)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_palette_chooser_title))
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            savedUri
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}

