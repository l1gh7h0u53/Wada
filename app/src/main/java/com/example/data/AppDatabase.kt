package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ClothingItem::class,
        CachedWadaColor::class,
        CachedWeather::class,
        FavoritePalette::class,
        SavedOutfit::class,
        WearLogEntry::class,
        CustomPalette::class,
        PackingTrip::class,
        PackingListItem::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun clothingDao(): ClothingDao
    abstract fun localCacheDao(): LocalCacheDao
    abstract fun favoritePaletteDao(): FavoritePaletteDao
    abstract fun savedOutfitDao(): SavedOutfitDao
    abstract fun customPaletteDao(): CustomPaletteDao
    abstract fun packingTripDao(): PackingTripDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN colorGroup TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN thermalType TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN wadaColorName TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_clothing_items_colorGroup ON clothing_items(colorGroup)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_clothing_items_category ON clothing_items(category)")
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
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favorite_palettes (
                        combinationId INTEGER NOT NULL PRIMARY KEY,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN inLaundry INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN seasonsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN wearCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE clothing_items ADD COLUMN lastWornAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_clothing_items_colorGroup ON clothing_items(colorGroup)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_clothing_items_category ON clothing_items(category)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_outfits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        occasion TEXT NOT NULL,
                        topId INTEGER,
                        bottomId INTEGER,
                        shoesId INTEGER,
                        accessoryId INTEGER,
                        paletteId INTEGER NOT NULL,
                        paletteName TEXT NOT NULL,
                        paletteColorsCsv TEXT NOT NULL,
                        harmonyScore INTEGER NOT NULL,
                        wearCount INTEGER NOT NULL DEFAULT 0,
                        lastWornAtMillis INTEGER NOT NULL DEFAULT 0,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wear_log_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        wornAtMillis INTEGER NOT NULL,
                        dateKey TEXT NOT NULL,
                        savedOutfitId INTEGER,
                        outfitTitle TEXT NOT NULL,
                        paletteId INTEGER,
                        garmentIdsCsv TEXT NOT NULL,
                        occasion TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_palettes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        colorsCsv TEXT NOT NULL,
                        notes TEXT NOT NULL DEFAULT '',
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS packing_trips (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        days INTEGER NOT NULL,
                        seasonTag TEXT NOT NULL DEFAULT '',
                        targetPaletteId INTEGER,
                        estimatedOutfitsCount INTEGER NOT NULL DEFAULT 0,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS packing_list_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tripId INTEGER NOT NULL,
                        clothingItemId INTEGER,
                        category TEXT NOT NULL,
                        label TEXT NOT NULL,
                        hexColor TEXT NOT NULL,
                        isPacked INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wardrobe_database"
                )
                .addMigrations(
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7
                )
                .fallbackToDestructiveMigration(true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
