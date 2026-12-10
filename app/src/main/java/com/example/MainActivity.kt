package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.example.data.AppDatabase
import com.example.data.ClothingRepository
import com.example.ui.screens.MainScreen
import com.example.util.AppLocaleManager
import com.example.viewmodel.WardrobeViewModel
import com.example.viewmodel.WardrobeViewModelFactory
import com.example.widget.WadaWidgetSnapshotStore

class MainActivity : ComponentActivity() {

    private val openOutfitFromWidgetState = mutableStateOf(false)
    private val widgetLaunchNonceState = mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.applyToBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val initialLanguage = AppLocaleManager.resolvePreferredLanguage(this)
        AppLocaleManager.syncRuntimeLocale(this, initialLanguage, syncSystemLocaleManager = false)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeWidgetIntent(intent)

        // Initialize Room local database and repository layers
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ClothingRepository(
            clothingDao = database.clothingDao(),
            context = applicationContext,
            localCacheDao = database.localCacheDao(),
            favoritePaletteDao = database.favoritePaletteDao(),
            savedOutfitDao = database.savedOutfitDao(),
            customPaletteDao = database.customPaletteDao(),
            packingTripDao = database.packingTripDao()
        )
        val factory = WardrobeViewModelFactory(repository)

        setContent {
            // Retrieve viewModel with the custom factory
            val viewModel: WardrobeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                factory = factory
            )

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                MainScreen(
                    viewModel = viewModel,
                    initialBypassStartupPrompt = openOutfitFromWidgetState.value,
                    widgetDeepLinkNonce = widgetLaunchNonceState.intValue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
    }

    private fun consumeWidgetIntent(intent: Intent?) {
        val destination = intent?.getStringExtra(WadaWidgetSnapshotStore.EXTRA_WIDGET_DESTINATION)
        if (destination == WadaWidgetSnapshotStore.DEST_OUTFIT_CANVAS) {
            openOutfitFromWidgetState.value = true
            widgetLaunchNonceState.intValue += 1
        }
    }
}
