package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.ClothingItem
import com.example.data.ClothingRepository
import com.example.data.CustomPalette
import com.example.data.FavoritePalette
import com.example.data.PackingListItem
import com.example.data.PackingTrip
import com.example.data.SavedOutfit
import com.example.data.WearLogEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupInspectSummary(
    val archiveVersion: Int,
    val exportedAtMillis: Long,
    val garmentCount: Int,
    val savedOutfitCount: Int,
    val wearLogCount: Int,
    val customPaletteCount: Int,
    val favoritePaletteCount: Int,
    val packingTripCount: Int,
    val imageFileCount: Int
)

data class BackupRestoreResult(
    val restoredGarments: Int,
    val repairedPhotos: Int = 0,
    val skippedDuplicates: Int = 0,
    val restoredSavedOutfits: Int,
    val restoredCustomPalettes: Int,
    val restoredPackingTrips: Int,
    val restoredFavoritePalettes: Int = 0,
    val restoredWearLogEntries: Int = 0,
    val replacedExisting: Boolean
)

data class StagedBackupResult(
    val stagedFile: File,
    val summary: BackupInspectSummary
)

/**
 * 100% offline local backup and restore manager bundling Room database metadata,
 * wardrobe settings, and internal garment photos into a portable `.zip` archive via
 * Android Storage Access Framework (no storage permissions required).
 */
object WardrobeBackupManager {

    private const val ARCHIVE_VERSION = 1
    private const val MANIFEST_ENTRY = "manifest.json"
    private const val IMAGES_PREFIX = "images/"

    suspend fun exportBackupToUri(
        context: Context,
        uri: Uri,
        repository: ClothingRepository
    ): BackupInspectSummary {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            return exportBackupToStream(context, out, repository)
        } ?: throw IllegalStateException("Unable to open destination backup stream")
    }

    suspend fun exportBackupToStream(
        context: Context,
        outputStream: OutputStream,
        repository: ClothingRepository
    ): BackupInspectSummary {
        val clothes = repository.getAllClothingOnce()
        val savedOutfits = repository.getSavedOutfitsOnce()
        val wearLogs = repository.getWearLogOnce()
        val customPalettes = repository.getCustomPalettesOnce()
        val favoritePalettes = repository.getFavoritePaletteRecordsOnce()
        val packingTrips = repository.getPackingTripsOnce()
        val packingItems = repository.getAllPackingItemsOnce()
        val now = System.currentTimeMillis()

        val imageSources = linkedMapOf<String, () -> InputStream?>()
        val clothesJson = JSONArray()
        for (item in clothes) {
            val rawPath = item.filePath.trim()
            val fileObj = rawPath.takeIf { it.isNotBlank() && !it.startsWith("content://") }?.let { File(it) }
            val relativeImageName = when {
                fileObj != null && fileObj.exists() && fileObj.isFile && fileObj.length() > 0L -> {
                    val safeName = "garment_${item.id}_${sanitizeFileName(fileObj.name)}"
                    imageSources[safeName] = { fileObj.inputStream() }
                    safeName
                }
                rawPath.startsWith("content://") -> {
                    val safeName = "garment_${item.id}_photo.jpg"
                    val uri = runCatching { Uri.parse(rawPath) }.getOrNull()
                    if (uri != null) {
                        imageSources[safeName] = { context.contentResolver.openInputStream(uri) }
                        safeName
                    } else {
                        ""
                    }
                }
                else -> ""
            }
            clothesJson.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("imageName", relativeImageName)
                    put("category", item.category)
                    put("hexColor", item.hexColor)
                    put("dateAdded", item.dateAdded)
                    put("isFavorite", item.isFavorite)
                    put("colorGroup", item.colorGroup)
                    put("thermalType", item.thermalType)
                    put("wadaColorName", item.wadaColorName)
                    put("inLaundry", item.inLaundry)
                    put("seasonsCsv", item.seasonsCsv)
                    put("wearCount", item.wearCount)
                    put("lastWornAtMillis", item.lastWornAtMillis)
                }
            )
        }

        val savedOutfitsJson = JSONArray().apply {
            savedOutfits.forEach { outfit ->
                put(JSONObject().apply {
                    put("id", outfit.id)
                    put("name", outfit.name)
                    put("occasion", outfit.occasion)
                    put("topId", outfit.topId ?: JSONObject.NULL)
                    put("bottomId", outfit.bottomId ?: JSONObject.NULL)
                    put("shoesId", outfit.shoesId ?: JSONObject.NULL)
                    put("accessoryId", outfit.accessoryId ?: JSONObject.NULL)
                    put("paletteId", outfit.paletteId)
                    put("paletteName", outfit.paletteName)
                    put("paletteColorsCsv", outfit.paletteColorsCsv)
                    put("harmonyScore", outfit.harmonyScore)
                    put("wearCount", outfit.wearCount)
                    put("lastWornAtMillis", outfit.lastWornAtMillis)
                    put("createdAtMillis", outfit.createdAtMillis)
                })
            }
        }

        val wearLogJson = JSONArray().apply {
            wearLogs.forEach { entry ->
                put(JSONObject().apply {
                    put("id", entry.id)
                    put("wornAtMillis", entry.wornAtMillis)
                    put("dateKey", entry.dateKey)
                    put("savedOutfitId", entry.savedOutfitId ?: JSONObject.NULL)
                    put("outfitTitle", entry.outfitTitle)
                    put("paletteId", entry.paletteId ?: JSONObject.NULL)
                    put("garmentIdsCsv", entry.garmentIdsCsv)
                    put("occasion", entry.occasion)
                })
            }
        }

        val customPalettesJson = JSONArray().apply {
            customPalettes.forEach { palette ->
                put(JSONObject().apply {
                    put("id", palette.id)
                    put("name", palette.name)
                    put("colorsCsv", palette.colorsCsv)
                    put("notes", palette.notes)
                    put("createdAtMillis", palette.createdAtMillis)
                })
            }
        }

        val favoritesJson = JSONArray().apply {
            favoritePalettes.forEach { fav ->
                put(JSONObject().apply {
                    put("combinationId", fav.combinationId)
                    put("createdAtMillis", fav.createdAtMillis)
                })
            }
        }

        val tripsJson = JSONArray().apply {
            packingTrips.forEach { trip ->
                put(JSONObject().apply {
                    put("id", trip.id)
                    put("name", trip.name)
                    put("days", trip.days)
                    put("seasonTag", trip.seasonTag)
                    put("targetPaletteId", trip.targetPaletteId ?: JSONObject.NULL)
                    put("estimatedOutfitsCount", trip.estimatedOutfitsCount)
                    put("createdAtMillis", trip.createdAtMillis)
                })
            }
        }

        val packingItemsJson = JSONArray().apply {
            packingItems.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("tripId", item.tripId)
                    put("clothingItemId", item.clothingItemId ?: JSONObject.NULL)
                    put("category", item.category)
                    put("label", item.label)
                    put("hexColor", item.hexColor)
                    put("isPacked", item.isPacked)
                })
            }
        }

        val settingsJson = JSONObject().apply {
            put("categories", JSONArray(repository.getCategories()))
            put("themeSetting", repository.getThemeSetting())
            put("monetMode", repository.getMonetMode())
            put("showStartupAskPrompt", repository.getShowStartupAskPrompt())
        }

        val root = JSONObject().apply {
            put("archiveVersion", ARCHIVE_VERSION)
            put("exportedAtMillis", now)
            put("clothingItems", clothesJson)
            put("savedOutfits", savedOutfitsJson)
            put("wearLogEntries", wearLogJson)
            put("customPalettes", customPalettesJson)
            put("favoritePalettes", favoritesJson)
            put("packingTrips", tripsJson)
            put("packingListItems", packingItemsJson)
            put("settings", settingsJson)
        }

        var exportedImagesCount = 0
        ZipOutputStream(outputStream.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
            zip.write(root.toString(2).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            for ((safeName, openStream) in imageSources) {
                openStream()?.use { input ->
                    zip.putNextEntry(ZipEntry("$IMAGES_PREFIX$safeName"))
                    input.copyTo(zip)
                    zip.closeEntry()
                    exportedImagesCount++
                }
            }
            zip.flush()
        }

        return BackupInspectSummary(
            archiveVersion = ARCHIVE_VERSION,
            exportedAtMillis = now,
            garmentCount = clothes.size,
            savedOutfitCount = savedOutfits.size,
            wearLogCount = wearLogs.size,
            customPaletteCount = customPalettes.size,
            favoritePaletteCount = favoritePalettes.size,
            packingTripCount = packingTrips.size,
            imageFileCount = exportedImagesCount
        )
    }

    /**
     * Copies a SAF backup archive into a verified private cache file once and inspects it.
     * Ensures the subsequent Merge/Replace confirmation never fails on transient content:// URIs.
     */
    fun stageAndInspectBackupUri(context: Context, uri: Uri): StagedBackupResult {
        val stagedFile = File(
            context.cacheDir,
            "wada_staged_restore_${System.currentTimeMillis()}.zip"
        )
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to read backup archive")
            stream.use { input ->
                stagedFile.outputStream().buffered().use { output ->
                    input.copyTo(output)
                }
            }
            val summary = inspectBackupFile(stagedFile)
            return StagedBackupResult(stagedFile = stagedFile, summary = summary)
        } catch (t: Throwable) {
            runCatching { stagedFile.delete() }
            throw t
        }
    }

    fun inspectBackupFile(archiveFile: File): BackupInspectSummary {
        archiveFile.inputStream().use { input ->
            return inspectBackupStream(input)
        }
    }

    suspend fun importBackupFile(
        context: Context,
        archiveFile: File,
        repository: ClothingRepository,
        replaceExisting: Boolean
    ): BackupRestoreResult {
        archiveFile.inputStream().use { input ->
            return importBackupStream(context, input, repository, replaceExisting)
        }
    }

    fun inspectBackupUri(context: Context, uri: Uri): BackupInspectSummary {
        context.contentResolver.openInputStream(uri)?.use { input ->
            return inspectBackupStream(input)
        } ?: throw IllegalStateException("Unable to read backup archive")
    }

    fun inspectBackupStream(inputStream: InputStream): BackupInspectSummary {
        var manifestText: String? = null
        var bestManifestDepth = Int.MAX_VALUE
        var imageCount = 0

        ZipInputStream(inputStream.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normalized = normalizeZipEntryPath(entry.name)
                    if (normalized != null) {
                        if (isManifestPath(normalized)) {
                            val depth = normalized.count { it == '/' }
                            if (depth < bestManifestDepth) {
                                manifestText = readZipEntryBytes(zip).toString(Charsets.UTF_8)
                                bestManifestDepth = depth
                            }
                        } else if (extractImageRelativeName(normalized) != null) {
                            imageCount++
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val jsonText = manifestText ?: throw IllegalArgumentException("Backup archive missing manifest.json")
        val root = JSONObject(jsonText)
        return BackupInspectSummary(
            archiveVersion = root.optInt("archiveVersion", 1),
            exportedAtMillis = root.optLong("exportedAtMillis", 0L),
            garmentCount = root.optJSONArray("clothingItems")?.length() ?: 0,
            savedOutfitCount = root.optJSONArray("savedOutfits")?.length() ?: 0,
            wearLogCount = root.optJSONArray("wearLogEntries")?.length() ?: 0,
            customPaletteCount = root.optJSONArray("customPalettes")?.length() ?: 0,
            favoritePaletteCount = root.optJSONArray("favoritePalettes")?.length() ?: 0,
            packingTripCount = root.optJSONArray("packingTrips")?.length() ?: 0,
            imageFileCount = imageCount
        )
    }

    suspend fun importBackupUri(
        context: Context,
        uri: Uri,
        repository: ClothingRepository,
        replaceExisting: Boolean
    ): BackupRestoreResult {
        context.contentResolver.openInputStream(uri)?.use { input ->
            return importBackupStream(context, input, repository, replaceExisting)
        } ?: throw IllegalStateException("Unable to open backup archive for restore")
    }

    suspend fun importBackupStream(
        context: Context,
        inputStream: InputStream,
        repository: ClothingRepository,
        replaceExisting: Boolean
    ): BackupRestoreResult {
        var manifestText: String? = null
        var bestManifestDepth = Int.MAX_VALUE
        val restoredImagePaths = mutableMapOf<String, String>()
        val extractedTempFiles = mutableListOf<File>()
        val importBatchStamp = System.currentTimeMillis()

        ZipInputStream(inputStream.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normalized = normalizeZipEntryPath(entry.name)
                    if (normalized != null) {
                        if (isManifestPath(normalized)) {
                            val depth = normalized.count { it == '/' }
                            if (depth < bestManifestDepth) {
                                manifestText = readZipEntryBytes(zip).toString(Charsets.UTF_8)
                                bestManifestDepth = depth
                            }
                        } else {
                            val relativeImageName = extractImageRelativeName(normalized)
                            if (relativeImageName != null) {
                                val safeName = sanitizeFileName(relativeImageName)
                                if (safeName.isNotBlank()) {
                                    val targetFile = File(
                                        context.filesDir,
                                        "restored_${importBatchStamp}_${extractedTempFiles.size}_$safeName"
                                    )
                                    val bytes = readZipEntryBytes(zip)
                                    if (bytes.isNotEmpty()) {
                                        targetFile.writeBytes(bytes)
                                        extractedTempFiles.add(targetFile)
                                        restoredImagePaths[relativeImageName] = targetFile.absolutePath
                                        restoredImagePaths.putIfAbsent(safeName, targetFile.absolutePath)
                                    }
                                }
                            }
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val jsonText = manifestText ?: throw IllegalArgumentException("Backup archive missing manifest.json")
        val root = JSONObject(jsonText)

        if (replaceExisting) {
            repository.clearAllUserWardrobeData()
        }

        // Restore non-sensitive settings
        root.optJSONObject("settings")?.let { settings ->
            val catsArray = settings.optJSONArray("categories")
            if (catsArray != null && catsArray.length() > 0) {
                val importedCats = (0 until catsArray.length())
                    .mapNotNull { catsArray.optString(it).trim().takeIf(String::isNotEmpty) }
                if (importedCats.isNotEmpty()) {
                    val mergedCats = if (replaceExisting) {
                        importedCats
                    } else {
                        (repository.getCategories() + importedCats).distinct()
                    }
                    repository.saveCategories(mergedCats)
                }
            }
            if (replaceExisting) {
                settings.optString("themeSetting").takeIf { it.isNotBlank() }?.let {
                    repository.setThemeSetting(it)
                }
                settings.optString("monetMode").takeIf { it.isNotBlank() }?.let {
                    repository.setMonetMode(it)
                }
                if (settings.has("showStartupAskPrompt")) {
                    repository.setShowStartupAskPrompt(settings.optBoolean("showStartupAskPrompt", true))
                }
            }
        }

        // 1. Clothing items (mapping old ID -> new DB ID)
        val existingClothes = if (replaceExisting) emptyList() else repository.getAllClothingOnce()
        val clothingIdMap = mutableMapOf<Int, Int>()
        val clothesArray = root.optJSONArray("clothingItems") ?: JSONArray()
        var restoredGarments = 0
        var repairedPhotos = 0
        var skippedDuplicates = 0
        val referencedRestoredPaths = mutableSetOf<String>()

        for (i in 0 until clothesArray.length()) {
            val obj = clothesArray.optJSONObject(i) ?: continue
            val oldId = obj.optInt("id", 0)
            val imageName = obj.optString("imageName", "").trim()
            val restoredPath = resolveRestoredImagePath(imageName, restoredImagePaths)
            val category = obj.optString("category", "Tops")
            val hexColor = obj.optString("hexColor", "#1D2A44")
            val dateAdded = obj.optLong("dateAdded", System.currentTimeMillis())

            val duplicateMatch = if (!replaceExisting) {
                existingClothes.firstOrNull { existing ->
                    existing.category.equals(category, ignoreCase = true) &&
                        existing.hexColor.equals(hexColor, ignoreCase = true) &&
                        existing.dateAdded == dateAdded
                }
            } else {
                null
            }

            if (duplicateMatch != null) {
                clothingIdMap[oldId] = duplicateMatch.id
                val existingPhotoMissing = duplicateMatch.filePath.isBlank() ||
                    !File(duplicateMatch.filePath).let { it.exists() && it.isFile && it.length() > 0L }
                if (existingPhotoMissing && restoredPath.isNotBlank()) {
                    repository.updateGarmentFilePath(duplicateMatch.id, restoredPath)
                    referencedRestoredPaths.add(restoredPath)
                    repairedPhotos++
                } else {
                    skippedDuplicates++
                }
            } else {
                val insertedId = repository.insertClothingReturningId(
                    ClothingItem(
                        id = 0,
                        filePath = restoredPath,
                        category = category,
                        hexColor = hexColor,
                        dateAdded = dateAdded,
                        isFavorite = obj.optBoolean("isFavorite", false),
                        colorGroup = obj.optString("colorGroup", ""),
                        thermalType = obj.optString("thermalType", ""),
                        wadaColorName = obj.optString("wadaColorName", ""),
                        inLaundry = obj.optBoolean("inLaundry", false),
                        seasonsCsv = obj.optString("seasonsCsv", ""),
                        wearCount = obj.optInt("wearCount", 0),
                        lastWornAtMillis = obj.optLong("lastWornAtMillis", 0L)
                    )
                ).toInt()
                clothingIdMap[oldId] = insertedId
                if (restoredPath.isNotBlank()) {
                    referencedRestoredPaths.add(restoredPath)
                }
                restoredGarments++
            }
        }

        // Remove any extracted image files that were not linked to inserted or repaired garments
        for (file in extractedTempFiles) {
            if (file.absolutePath !in referencedRestoredPaths) {
                runCatching { file.delete() }
            }
        }

        // 2. Custom palettes (mapping old custom combo ID -> new custom combo ID)
        val existingCustom = if (replaceExisting) emptyList() else repository.getCustomPalettesOnce()
        val customComboIdMap = mutableMapOf<Int, Int>()
        val customArray = root.optJSONArray("customPalettes") ?: JSONArray()
        var restoredCustomPalettes = 0

        for (i in 0 until customArray.length()) {
            val obj = customArray.optJSONObject(i) ?: continue
            val oldRawId = obj.optInt("id", 0)
            val name = obj.optString("name", "Custom Palette")
            val colorsCsv = obj.optString("colorsCsv", "")
            val notes = obj.optString("notes", "")
            val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())

            val duplicate = if (!replaceExisting) {
                existingCustom.firstOrNull {
                    it.name == name && it.colorsCsv.equals(colorsCsv, ignoreCase = true)
                }
            } else {
                null
            }
            val newRawId = if (duplicate != null) {
                duplicate.id
            } else {
                restoredCustomPalettes++
                repository.insertCustomPalette(
                    CustomPalette(
                        id = 0,
                        name = name,
                        colorsCsv = colorsCsv,
                        notes = notes,
                        createdAtMillis = createdAt
                    )
                ).toInt()
            }
            customComboIdMap[CustomPalette.CUSTOM_PALETTE_ID_OFFSET + oldRawId] =
                CustomPalette.CUSTOM_PALETTE_ID_OFFSET + newRawId
        }

        // 3. Favorite palettes
        val existingFavIds = if (replaceExisting) emptySet() else repository.getFavoritePaletteRecordsOnce().map { it.combinationId }.toSet()
        val favArray = root.optJSONArray("favoritePalettes") ?: JSONArray()
        var restoredFavorites = 0
        for (i in 0 until favArray.length()) {
            val obj = favArray.optJSONObject(i) ?: continue
            val oldComboId = obj.optInt("combinationId", 0)
            val resolvedComboId = customComboIdMap[oldComboId] ?: oldComboId
            if (resolvedComboId > 0) {
                if (resolvedComboId !in existingFavIds) {
                    restoredFavorites++
                }
                repository.upsertFavoritePaletteRecord(
                    FavoritePalette(
                        combinationId = resolvedComboId,
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        // 4. Saved outfits
        val existingOutfits = if (replaceExisting) emptyList() else repository.getSavedOutfitsOnce()
        val savedOutfitIdMap = mutableMapOf<Int, Int>()
        val outfitsArray = root.optJSONArray("savedOutfits") ?: JSONArray()
        var restoredOutfits = 0

        for (i in 0 until outfitsArray.length()) {
            val obj = outfitsArray.optJSONObject(i) ?: continue
            val oldOutfitId = obj.optInt("id", 0)
            val name = obj.optString("name", "Saved Look")
            val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())
            val oldPaletteId = obj.optInt("paletteId", 1)
            val resolvedPaletteId = customComboIdMap[oldPaletteId] ?: oldPaletteId

            val duplicate = if (!replaceExisting) {
                existingOutfits.firstOrNull { it.name == name && it.createdAtMillis == createdAt }
            } else {
                null
            }
            if (duplicate != null) {
                savedOutfitIdMap[oldOutfitId] = duplicate.id
            } else {
                val newId = repository.insertSavedOutfit(
                    SavedOutfit(
                        id = 0,
                        name = name,
                        occasion = obj.optString("occasion", "Casual"),
                        topId = obj.optIntOrNull("topId")?.let { clothingIdMap[it] },
                        bottomId = obj.optIntOrNull("bottomId")?.let { clothingIdMap[it] },
                        shoesId = obj.optIntOrNull("shoesId")?.let { clothingIdMap[it] },
                        accessoryId = obj.optIntOrNull("accessoryId")?.let { clothingIdMap[it] },
                        paletteId = resolvedPaletteId,
                        paletteName = obj.optString("paletteName", ""),
                        paletteColorsCsv = obj.optString("paletteColorsCsv", ""),
                        harmonyScore = obj.optInt("harmonyScore", 80),
                        wearCount = obj.optInt("wearCount", 0),
                        lastWornAtMillis = obj.optLong("lastWornAtMillis", 0L),
                        createdAtMillis = createdAt
                    )
                ).toInt()
                savedOutfitIdMap[oldOutfitId] = newId
                restoredOutfits++
            }
        }

        // 5. Wear log entries
        val existingLogs = if (replaceExisting) emptyList() else repository.getWearLogOnce()
        val wearLogArray = root.optJSONArray("wearLogEntries") ?: JSONArray()
        var restoredWearLogs = 0
        for (i in 0 until wearLogArray.length()) {
            val obj = wearLogArray.optJSONObject(i) ?: continue
            val wornAt = obj.optLong("wornAtMillis", System.currentTimeMillis())
            val title = obj.optString("outfitTitle", "")
            val duplicate = !replaceExisting && existingLogs.any {
                it.wornAtMillis == wornAt && it.outfitTitle == title
            }
            if (!duplicate) {
                val mappedGarmentCsv = obj.optString("garmentIdsCsv", "")
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .mapNotNull { clothingIdMap[it] }
                    .joinToString(",")
                val oldPaletteId = obj.optIntOrNull("paletteId")
                val resolvedPaletteId = oldPaletteId?.let { customComboIdMap[it] ?: it }
                repository.insertWearLogEntry(
                    WearLogEntry(
                        id = 0,
                        wornAtMillis = wornAt,
                        dateKey = obj.optString("dateKey", ""),
                        savedOutfitId = obj.optIntOrNull("savedOutfitId")?.let { savedOutfitIdMap[it] },
                        outfitTitle = title,
                        paletteId = resolvedPaletteId,
                        garmentIdsCsv = mappedGarmentCsv,
                        occasion = obj.optString("occasion", "")
                    )
                )
                restoredWearLogs++
            }
        }

        // 6. Packing trips & packing items
        val existingTrips = if (replaceExisting) emptyList() else repository.getPackingTripsOnce()
        val tripIdMap = mutableMapOf<Int, Int>()
        val tripsArray = root.optJSONArray("packingTrips") ?: JSONArray()
        var restoredTrips = 0

        for (i in 0 until tripsArray.length()) {
            val obj = tripsArray.optJSONObject(i) ?: continue
            val oldTripId = obj.optInt("id", 0)
            val name = obj.optString("name", "Trip")
            val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())
            val duplicate = if (!replaceExisting) {
                existingTrips.firstOrNull { it.name == name && it.createdAtMillis == createdAt }
            } else {
                null
            }
            if (duplicate != null) {
                tripIdMap[oldTripId] = duplicate.id
            } else {
                val oldTargetPalette = obj.optIntOrNull("targetPaletteId")
                val resolvedTarget = oldTargetPalette?.let { customComboIdMap[it] ?: it }
                val newTripId = repository.insertPackingTrip(
                    PackingTrip(
                        id = 0,
                        name = name,
                        days = obj.optInt("days", 3),
                        seasonTag = obj.optString("seasonTag", ""),
                        targetPaletteId = resolvedTarget,
                        estimatedOutfitsCount = obj.optInt("estimatedOutfitsCount", 0),
                        createdAtMillis = createdAt
                    )
                ).toInt()
                tripIdMap[oldTripId] = newTripId
                restoredTrips++
            }
        }

        val packingItemsArray = root.optJSONArray("packingListItems") ?: JSONArray()
        val itemsToInsert = mutableListOf<PackingListItem>()
        for (i in 0 until packingItemsArray.length()) {
            val obj = packingItemsArray.optJSONObject(i) ?: continue
            val oldTripId = obj.optInt("tripId", 0)
            val newTripId = tripIdMap[oldTripId] ?: continue
            itemsToInsert.add(
                PackingListItem(
                    id = 0,
                    tripId = newTripId,
                    clothingItemId = obj.optIntOrNull("clothingItemId")?.let { clothingIdMap[it] },
                    category = obj.optString("category", "Tops"),
                    label = obj.optString("label", ""),
                    hexColor = obj.optString("hexColor", "#1D2A44"),
                    isPacked = obj.optBoolean("isPacked", false)
                )
            )
        }
        if (itemsToInsert.isNotEmpty()) {
            repository.insertPackingItems(itemsToInsert)
        }

        return BackupRestoreResult(
            restoredGarments = restoredGarments,
            repairedPhotos = repairedPhotos,
            skippedDuplicates = skippedDuplicates,
            restoredSavedOutfits = restoredOutfits,
            restoredCustomPalettes = restoredCustomPalettes,
            restoredPackingTrips = restoredTrips,
            restoredFavoritePalettes = restoredFavorites,
            restoredWearLogEntries = restoredWearLogs,
            replacedExisting = replaceExisting
        )
    }

    private fun normalizeZipEntryPath(rawEntryName: String): String? {
        val cleaned = rawEntryName
            .replace('\\', '/')
            .trim()
            .trimStart('/')
            .removePrefix("./")
        if (cleaned.isBlank()) return null
        val segments = cleaned.split('/').filter { it.isNotBlank() && it != "." }
        if (segments.isEmpty() || segments.any { it == ".." }) return null
        return segments.joinToString("/")
    }

    private fun isManifestPath(normalizedPath: String): Boolean {
        return normalizedPath == MANIFEST_ENTRY || normalizedPath.endsWith("/$MANIFEST_ENTRY")
    }

    private fun extractImageRelativeName(normalizedPath: String): String? {
        val directPrefix = IMAGES_PREFIX
        val nestedMarker = "/$IMAGES_PREFIX"
        val afterPrefix = when {
            normalizedPath.startsWith(directPrefix) -> normalizedPath.removePrefix(directPrefix)
            normalizedPath.contains(nestedMarker) -> normalizedPath.substringAfter(nestedMarker)
            else -> return null
        }
        return afterPrefix.takeIf { it.isNotBlank() }
    }

    private fun resolveRestoredImagePath(
        imageName: String,
        restoredImagePaths: Map<String, String>
    ): String {
        if (imageName.isBlank()) return ""
        val normalized = imageName.replace('\\', '/').trimStart('/')
        return restoredImagePaths[imageName]
            ?: restoredImagePaths[normalized]
            ?: restoredImagePaths[sanitizeFileName(normalized)]
            ?: ""
    }

    private fun readZipEntryBytes(zip: ZipInputStream): ByteArray {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var read = zip.read(buffer)
        while (read > 0) {
            out.write(buffer, 0, read)
            read = zip.read(buffer)
        }
        return out.toByteArray()
    }

    private fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
        return base.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)
}
