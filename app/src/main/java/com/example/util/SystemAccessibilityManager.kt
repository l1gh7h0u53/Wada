package com.example.util

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.UiModeManager
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Android Daltonizer (system color correction) mode reported via Settings.Secure.
 * Used invisibly to augment color swatches with subtle non-color geometric differentiators
 * and family cues only when Android OS color correction is active.
 */
enum class DaltonizerMode {
    OFF,
    MONOCHROMACY,
    PROTANOMALY,
    DEUTERANOMALY,
    TRITANOMALY,
    UNKNOWN
}

/**
 * Snapshot of Android OS accessibility preferences observed silently without adding any visible UI toggles.
 */
@Immutable
data class AccessibilityCapabilities(
    val isAccessibilityEnabled: Boolean = false,
    val isTouchExplorationEnabled: Boolean = false,
    val isHighTextContrastEnabled: Boolean = false,
    val systemContrastLevel: Float = 0f,
    val isReducedMotionEnabled: Boolean = false,
    val isColorCorrectionEnabled: Boolean = false,
    val daltonizerMode: DaltonizerMode = DaltonizerMode.OFF,
    val fontScale: Float = 1f
) {
    /** True when either OS high-text contrast or elevated API 34+ system UI contrast is active. */
    val isHighContrastActive: Boolean
        get() = isHighTextContrastEnabled || systemContrastLevel >= 0.45f

    /** True when either TalkBack / Touch Exploration or another spoken/switch service is active. */
    val isAssistiveServiceActive: Boolean
        get() = isAccessibilityEnabled || isTouchExplorationEnabled
}

val LocalAccessibilityCapabilities = staticCompositionLocalOf { AccessibilityCapabilities() }

/**
 * Bridges Android's native accessibility services, Settings.Secure / Settings.Global accessibility flags,
 * and API 34+ UiModeManager contrast callbacks into Compose reactively and invisibly.
 */
object SystemAccessibilityBridge {

    private const val SETTING_HIGH_TEXT_CONTRAST = "accessibility_high_text_contrast_enabled"
    private const val SETTING_DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val SETTING_DALTONIZER_MODE = "accessibility_display_daltonizer"

    fun mapDaltonizerMode(enabled: Boolean, rawMode: Int): DaltonizerMode {
        if (!enabled) return DaltonizerMode.OFF
        return when (rawMode) {
            0 -> DaltonizerMode.MONOCHROMACY
            11 -> DaltonizerMode.PROTANOMALY
            12 -> DaltonizerMode.DEUTERANOMALY
            13 -> DaltonizerMode.TRITANOMALY
            else -> DaltonizerMode.UNKNOWN
        }
    }

    fun isMotionReducedFromScales(animatorDurationScale: Float, transitionScale: Float): Boolean {
        return animatorDurationScale <= 0f || transitionScale <= 0f
    }

    /**
     * Reads current system accessibility flags safely across Android API levels and Robolectric test runners.
     */
    fun readCapabilities(context: Context): AccessibilityCapabilities {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val isTouchExploration = try {
            am?.isTouchExplorationEnabled == true
        } catch (_: Throwable) {
            false
        }
        val hasEnabledServices = try {
            am?.isEnabled == true && !am.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            ).isNullOrEmpty()
        } catch (_: Throwable) {
            am?.isEnabled == true
        }
        val isAccessibilityEnabled = isTouchExploration || hasEnabledServices

        val resolver = context.contentResolver
        val highTextContrast = readSecureInt(resolver, SETTING_HIGH_TEXT_CONTRAST, 0) == 1
        val daltonizerEnabled = readSecureInt(resolver, SETTING_DALTONIZER_ENABLED, 0) == 1
        val daltonizerRaw = readSecureInt(resolver, SETTING_DALTONIZER_MODE, -1)
        val daltonizerMode = mapDaltonizerMode(daltonizerEnabled, daltonizerRaw)

        val animatorScale = readGlobalFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val transitionScale = readGlobalFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
        val reducedMotion = isMotionReducedFromScales(animatorScale, transitionScale)

        val uiContrast = readSystemContrast(context)
        val fontScale = try {
            context.resources.configuration.fontScale
        } catch (_: Throwable) {
            1f
        }

        return AccessibilityCapabilities(
            isAccessibilityEnabled = isAccessibilityEnabled,
            isTouchExplorationEnabled = isTouchExploration,
            isHighTextContrastEnabled = highTextContrast,
            systemContrastLevel = uiContrast,
            isReducedMotionEnabled = reducedMotion,
            isColorCorrectionEnabled = daltonizerEnabled,
            daltonizerMode = daltonizerMode,
            fontScale = fontScale
        )
    }

    private fun readSecureInt(
        resolver: android.content.ContentResolver?,
        key: String,
        defaultValue: Int
    ): Int {
        if (resolver == null) return defaultValue
        return try {
            Settings.Secure.getInt(resolver, key, defaultValue)
        } catch (_: Throwable) {
            defaultValue
        }
    }

    private fun readGlobalFloat(
        resolver: android.content.ContentResolver?,
        key: String,
        defaultValue: Float
    ): Float {
        if (resolver == null) return defaultValue
        return try {
            Settings.Global.getFloat(resolver, key, defaultValue)
        } catch (_: Throwable) {
            defaultValue
        }
    }

    private fun readSystemContrast(context: Context): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return 0f
        return try {
            val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            uiModeManager?.contrast?.coerceIn(0f, 1f) ?: 0f
        } catch (_: Throwable) {
            0f
        }
    }

    /**
     * Dispatches a polite system announcement when accessibility services are active.
     */
    @Suppress("DEPRECATION")
    fun announce(view: View?, message: String) {
        if (view == null || message.isBlank()) return
        try {
            val am = view.context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            if (am?.isEnabled == true) {
                view.announceForAccessibility(message)
            }
        } catch (_: Throwable) {
        }
    }

    /**
     * Returns observed Secure/Global settings URIs for ContentObserver registration.
     */
    fun observedSettingUris(): List<Uri> = listOfNotNull(
        Settings.Secure.getUriFor(SETTING_HIGH_TEXT_CONTRAST),
        Settings.Secure.getUriFor(SETTING_DALTONIZER_ENABLED),
        Settings.Secure.getUriFor(SETTING_DALTONIZER_MODE),
        Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
        Settings.Global.getUriFor(Settings.Global.TRANSITION_ANIMATION_SCALE)
    )
}

/**
 * Provides live [AccessibilityCapabilities] driven purely by Android system settings and
 * accessibility managers, updating immediately on Quick Settings / OS setting changes.
 */
@Composable
fun ProvideSystemAccessibility(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var capabilities by remember(context) {
        mutableStateOf(
            SystemAccessibilityBridge.readCapabilities(context)
                .copy(fontScale = configuration.fontScale)
        )
    }

    fun refreshCapabilities() {
        capabilities = SystemAccessibilityBridge.readCapabilities(context)
            .copy(fontScale = configuration.fontScale)
    }

    // Sync fontScale changes immediately
    DisposableEffect(configuration.fontScale) {
        capabilities = capabilities.copy(fontScale = configuration.fontScale)
        onDispose { }
    }

    // Observe OS accessibility listeners, settings URIs, contrast listener (API 34+), and resume
    DisposableEffect(context, lifecycleOwner) {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val stateListener = AccessibilityManager.AccessibilityStateChangeListener {
            refreshCapabilities()
        }
        val touchListener = AccessibilityManager.TouchExplorationStateChangeListener {
            refreshCapabilities()
        }
        try {
            am?.addAccessibilityStateChangeListener(stateListener)
            am?.addTouchExplorationStateChangeListener(touchListener)
        } catch (_: Throwable) {
        }

        val handler = Handler(Looper.getMainLooper())
        val contentObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                refreshCapabilities()
            }
        }
        try {
            val resolver = context.contentResolver
            SystemAccessibilityBridge.observedSettingUris().forEach { uri ->
                resolver.registerContentObserver(uri, false, contentObserver)
            }
        } catch (_: Throwable) {
        }

        var contrastCallback: Any? = null
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && uiModeManager != null) {
            try {
                val listener = UiModeManager.ContrastChangeListener {
                    refreshCapabilities()
                }
                contrastCallback = listener
                uiModeManager.addContrastChangeListener(context.mainExecutor, listener)
            } catch (_: Throwable) {
            }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshCapabilities()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            try {
                am?.removeAccessibilityStateChangeListener(stateListener)
                am?.removeTouchExplorationStateChangeListener(touchListener)
            } catch (_: Throwable) {
            }
            try {
                context.contentResolver.unregisterContentObserver(contentObserver)
            } catch (_: Throwable) {
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                uiModeManager != null &&
                contrastCallback is UiModeManager.ContrastChangeListener
            ) {
                try {
                    uiModeManager.removeContrastChangeListener(contrastCallback)
                } catch (_: Throwable) {
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalAccessibilityCapabilities provides capabilities,
        content = content
    )
}

/**
 * Returns a gentle spring or an instant [snap] when Android OS reduced motion is active.
 */
fun <T> accessibleSpring(
    reducedMotion: Boolean,
    dampingRatio: Float = Spring.DampingRatioMediumBouncy,
    stiffness: Float = Spring.StiffnessMediumLow
): AnimationSpec<T> {
    return if (reducedMotion) snap() else spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

/**
 * Returns a duration tween or an instant [snap] when Android OS reduced motion is active.
 */
fun <T> accessibleTween(
    reducedMotion: Boolean,
    durationMillis: Int = 300
): AnimationSpec<T> {
    return if (reducedMotion) snap() else tween(durationMillis = durationMillis)
}

/**
 * Collapses animated enter transitions when OS reduced motion is active.
 */
fun accessibleEnterTransition(
    reducedMotion: Boolean,
    default: EnterTransition
): EnterTransition = if (reducedMotion) EnterTransition.None else default

/**
 * Collapses animated exit transitions when OS reduced motion is active.
 */
fun accessibleExitTransition(
    reducedMotion: Boolean,
    default: ExitTransition
): ExitTransition = if (reducedMotion) ExitTransition.None else default
