package com.example.ui.screens.dialogs

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ClothingItem
import com.example.data.WadaColor
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.components.NonMirroredPhysicalIcon
import com.example.ui.components.computeSliderFractionFromPointerX
import com.example.ui.components.computeSliderThumbOffsetPx
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.SupportedLanguage
import com.example.util.SystemAccessibilityBridge
import com.example.util.TraditionalWadaColor
import com.example.util.WadaColorLocalizer
import com.example.util.WadaColorRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * EditGarmentDialog lets the user edit an item's exact color (via photo tap-to-sample
 * eyedropper, HSV gradient sliders, or exact Hex input) and rotate its picture in 90° steps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditGarmentDialog(
    item: ClothingItem,
    wadaColors: List<WadaColor>,
    onDismiss: () -> Unit,
    onSave: (newHexColor: String, rotationDegrees: Int, thermalType: String) -> Unit = { _, _, _ -> },
    selectedLanguage: SupportedLanguage = SupportedLanguage.EN,
    onSaveWithMetadata: ((newHexColor: String, rotationDegrees: Int, thermalType: String, inLaundry: Boolean, seasonsCsv: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val accessibility = LocalAccessibilityCapabilities.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Initial HSV state parsed from existing garment hex color
    val initialColor = remember(item.id, item.hexColor) {
        ColorUtils.parseSafeColor(item.hexColor)
    }
    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        val argb = android.graphics.Color.rgb(
            (initialColor.red * 255f).roundToInt().coerceIn(0, 255),
            (initialColor.green * 255f).roundToInt().coerceIn(0, 255),
            (initialColor.blue * 255f).roundToInt().coerceIn(0, 255)
        )
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv
    }

    var hue by remember(item.id) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(item.id) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(item.id) { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(item.id) { mutableStateOf(ColorUtils.toHexString(initialColor)) }
    var isHexError by remember(item.id) { mutableStateOf(false) }

    var rotationDegrees by remember(item.id) { mutableIntStateOf(0) }
    var thermalType by remember(item.id) { mutableStateOf(item.thermalType) }
    var inLaundry by remember(item.id) { mutableStateOf(item.inLaundry) }
    var selectedSeasons by remember(item.id) {
        mutableStateOf(com.example.data.WardrobeSeason.parseCsv(item.seasonsCsv))
    }
    var isSaving by remember(item.id) { mutableStateOf(false) }

    // Decoded garment picture (null if the garment has no photo file on disk)
    var originalBitmap by remember(item.id, item.filePath) { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember(item.id, item.filePath) { mutableStateOf<Bitmap?>(null) }
    var imageBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var sampleNormalizedPoint by remember(item.id) { mutableStateOf<Offset?>(null) }

    // Spring animation delta applied briefly during 90° rotation transitions
    val rotationSpringDelta = remember { Animatable(0f) }

    // Load and sub-sample the photo asynchronously to prevent main-thread hitching or OOM
    LaunchedEffect(item.id, item.filePath) {
        originalBitmap = withContext(Dispatchers.IO) {
            loadSubsampledBitmap(item.filePath, maxDimension = 900)
        }
    }

    // Generate cleanly rotated preview bitmap whenever rotationDegrees changes
    LaunchedEffect(originalBitmap, rotationDegrees) {
        val base = originalBitmap
        previewBitmap = if (base == null) {
            null
        } else if (rotationDegrees % 360 == 0) {
            base
        } else {
            withContext(Dispatchers.Default) {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                Bitmap.createBitmap(base, 0, 0, base.width, base.height, matrix, true)
            }
        }
    }

    val currentColor = Color.hsv(
        hue = hue.coerceIn(0f, 360f),
        saturation = saturation.coerceIn(0f, 1f),
        value = value.coerceIn(0f, 1f)
    )
    val currentHex = ColorUtils.toHexString(currentColor)
    val closestWadaColor = remember(currentHex, wadaColors, selectedLanguage, context) {
        if (wadaColors.isEmpty()) null
        else WadaColorRegistry.findClosestTraditionalColor(currentHex, wadaColors, selectedLanguage, context)
    }

    // Helper to update HSV & Hex from an ARGB pixel integer
    fun applyPickedPixel(pixel: Int) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(pixel, hsv)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        hexInput = ColorUtils.toHexString(Color.hsv(hue, saturation, value))
        isHexError = false
    }

    // Helper to sample a normalized (0..1) pixel coordinate for both touch and TalkBack custom actions
    fun sampleNormalized(normX: Float, normY: Float, announceResult: Boolean = false) {
        val bmp = previewBitmap ?: return
        val clampedX = normX.coerceIn(0f, 1f)
        val clampedY = normY.coerceIn(0f, 1f)
        val px = (clampedX * bmp.width.toFloat()).toInt().coerceIn(0, bmp.width - 1)
        val py = (clampedY * bmp.height.toFloat()).toInt().coerceIn(0, bmp.height - 1)

        val pixel = bmp.getPixel(px, py)
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha > 16) {
            sampleNormalizedPoint = Offset(clampedX, clampedY)
            applyPickedPixel(pixel)
            if (announceResult) {
                val pickedHex = ColorUtils.toHexString(Color(pixel))
                SystemAccessibilityBridge.announce(
                    view,
                    context.getString(R.string.a11y_eyedropper_sampled, pickedHex)
                )
            }
        }
    }

    // Helper to sample a pixel under a tap/drag point inside the ContentScale.Fit image box
    fun sampleColorAt(offset: Offset) {
        val bmp = previewBitmap ?: return
        if (imageBoxSize.width <= 0 || imageBoxSize.height <= 0) return

        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()
        val boxW = imageBoxSize.width.toFloat()
        val boxH = imageBoxSize.height.toFloat()
        val scale = minOf(boxW / bmpW, boxH / bmpH)
        val renderedW = bmpW * scale
        val renderedH = bmpH * scale
        val left = (boxW - renderedW) / 2f
        val top = (boxH - renderedH) / 2f

        val normX = ((offset.x - left) / renderedW).coerceIn(0f, 1f)
        val normY = ((offset.y - top) / renderedH).coerceIn(0f, 1f)
        sampleNormalized(normX, normY)
    }

    // Helper to rotate preview by -90 or +90 degrees with M3 Expressive spring physics
    fun rotateBy(deltaDegrees: Int) {
        rotationDegrees = (rotationDegrees + deltaDegrees + 360) % 360
        sampleNormalizedPoint = sampleNormalizedPoint?.let { pt ->
            if (deltaDegrees > 0) Offset(1f - pt.y, pt.x) else Offset(pt.y, 1f - pt.x)
        }
        coroutineScope.launch {
            if (accessibility.isReducedMotionEnabled) {
                rotationSpringDelta.snapTo(0f)
            } else {
                rotationSpringDelta.snapTo(-deltaDegrees.toFloat())
                rotationSpringDelta.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val dialogSurfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val dialogBorderColor = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = dialogSurfaceColor,
        preferredColor = MaterialTheme.colorScheme.outlineVariant,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.45f
    )

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val adaptive = LocalAdaptiveLayoutSpec.current
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = dialogSurfaceColor,
            tonalElevation = 6.dp,
            border = BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, dialogBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = if (adaptive.isTabletOrFoldableMode) 520.dp else 380.dp)
                .testTag("edit_garment_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header: Title, Category Badge, and Circular Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.edit_garment_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = WadaColorLocalizer.localizedCategory(context, item.category).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { if (!isSaving) onDismiss() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_garment_close_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_dismiss),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Interactive Photo Preview & Picture Rotation Section (only when item has a picture file)
                val hasImageFile = remember(item.id, item.filePath) {
                    item.filePath.isNotBlank() && File(item.filePath).let { it.exists() && it.length() > 0L }
                }
                val activePreview = previewBitmap
                if (hasImageFile) {
                    if (activePreview == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(WadaShapes.SwatchSquircle)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        val imageBitmap = remember(activePreview) { activePreview.asImageBitmap() }

                    val outerLayoutDirection = LocalLayoutDirection.current
                    val eyedropperDesc = stringResource(R.string.a11y_eyedropper_desc)
                    val sampleCenterLabel = stringResource(R.string.a11y_eyedropper_sample_center)
                    val sampleTopLabel = stringResource(R.string.a11y_eyedropper_sample_top)
                    val sampleBottomLabel = stringResource(R.string.a11y_eyedropper_sample_bottom)

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(WadaShapes.SwatchSquircle)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .border(
                                    BorderStroke(
                                        if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                        ColorUtils.ensureHighContrastBorderColor(
                                            MaterialTheme.colorScheme.surfaceContainerLowest,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            accessibility.isHighContrastActive,
                                            defaultAlpha = 0.5f
                                        )
                                    ),
                                    WadaShapes.SwatchSquircle
                                )
                                .onSizeChanged { imageBoxSize = it }
                                .pointerInput(activePreview, imageBoxSize) {
                                    detectTapGestures { offset ->
                                        focusManager.clearFocus()
                                        sampleColorAt(offset)
                                    }
                                }
                                .pointerInput(activePreview, imageBoxSize) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            focusManager.clearFocus()
                                            sampleColorAt(offset)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            sampleColorAt(change.position)
                                        }
                                    )
                                }
                                .focusable()
                                .semantics {
                                    contentDescription = eyedropperDesc
                                    customActions = listOf(
                                        CustomAccessibilityAction(sampleCenterLabel) {
                                            sampleNormalized(0.5f, 0.5f, announceResult = true)
                                            true
                                        },
                                        CustomAccessibilityAction(sampleTopLabel) {
                                            sampleNormalized(0.5f, 0.25f, announceResult = true)
                                            true
                                        },
                                        CustomAccessibilityAction(sampleBottomLabel) {
                                            sampleNormalized(0.5f, 0.75f, announceResult = true)
                                            true
                                        }
                                    )
                                }
                                .testTag("edit_garment_photo_preview_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = stringResource(R.string.cd_garment_picture_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationZ = rotationSpringDelta.value
                                    }
                            )

                            // Eyedropper Reticle pinned to physical top-left bitmap coordinates in LTR & RTL
                            val norm = sampleNormalizedPoint
                            if (norm != null && imageBoxSize.width > 0 && imageBoxSize.height > 0) {
                                val bmpW = activePreview.width.toFloat()
                                val bmpH = activePreview.height.toFloat()
                                val boxW = imageBoxSize.width.toFloat()
                                val boxH = imageBoxSize.height.toFloat()
                                val scale = minOf(boxW / bmpW, boxH / bmpH)
                                val renderedW = bmpW * scale
                                val renderedH = bmpH * scale
                                val left = (boxW - renderedW) / 2f
                                val top = (boxH - renderedH) / 2f

                                val reticleRadiusPx = with(density) { 14.dp.toPx() }
                                val xPx = (left + norm.x * renderedW - reticleRadiusPx).roundToInt()
                                val yPx = (top + norm.y * renderedH - reticleRadiusPx).roundToInt()

                                Box(
                                    modifier = Modifier
                                        .align(AbsoluteAlignment.TopLeft)
                                        .absoluteOffset { IntOffset(xPx, yPx) }
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(currentColor)
                                        .border(BorderStroke(2.5.dp, Color.White), CircleShape)
                                        .border(BorderStroke(1.dp, Color.Black.copy(alpha = 0.45f)), CircleShape)
                                        .testTag("edit_garment_eyedropper_reticle")
                                )
                            }

                            // Restore outer RTL/LTR layout direction inside the localized hint pill
                            CompositionLocalProvider(LocalLayoutDirection provides outerLayoutDirection) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Colorize,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.edit_garment_sample_hint),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Picture Rotation Controls Row (physical rotation icons never mirror in RTL)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { rotateBy(-90) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("edit_garment_rotate_left_btn")
                        ) {
                            @Suppress("DEPRECATION")
                            NonMirroredPhysicalIcon(
                                imageVector = Icons.Filled.RotateLeft,
                                contentDescription = stringResource(R.string.cd_rotate_left),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.edit_garment_rotate_left), style = MaterialTheme.typography.labelMedium)
                        }

                        val angleStateDesc = stringResource(
                            R.string.a11y_rotation_angle_state,
                            AppLocaleManager.formatInteger(rotationDegrees, selectedLanguage)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .semantics {
                                    stateDescription = angleStateDesc
                                    liveRegion = LiveRegionMode.Polite
                                }
                                .testTag("edit_garment_angle_badge")
                        ) {
                            Text(
                                text = AppLocaleManager.ltrIsolate(
                                    "${AppLocaleManager.formatInteger(rotationDegrees, selectedLanguage)}°"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (rotationDegrees == 0) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        FilledTonalButton(
                            onClick = { rotateBy(90) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("edit_garment_rotate_right_btn")
                        ) {
                            Text(stringResource(R.string.edit_garment_rotate_right), style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(6.dp))
                            @Suppress("DEPRECATION")
                            NonMirroredPhysicalIcon(
                                imageVector = Icons.Filled.RotateRight,
                                contentDescription = stringResource(R.string.cd_rotate_right),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Exact Color Section
                Text(
                    text = stringResource(R.string.edit_garment_exact_color),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Original vs New Color Comparison Bar
                val compBorderColor = ColorUtils.ensureHighContrastBorderColor(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.outlineVariant,
                    accessibility.isHighContrastActive,
                    defaultAlpha = 1f
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .border(BorderStroke(if (accessibility.isHighContrastActive) 1.5.dp else 1.dp, compBorderColor), CircleShape)
                ) {
                    val origTextCol = ColorUtils.getContrastingTextColor(initialColor)
                    val newTextCol = ColorUtils.getContrastingTextColor(currentColor)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(initialColor),
                        contentAlignment = Alignment.Center
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = item.hexColor)
                        Text(
                            text = stringResource(
                                R.string.edit_garment_was_hex,
                                AppLocaleManager.ltrIsolate(item.hexColor.uppercase())
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = origTextCol.copy(alpha = 0.85f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .fillMaxHeight()
                            .background(currentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = currentHex)
                        Text(
                            text = AppLocaleManager.ltrIsolate(currentHex),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = newTextCol
                        )
                    }
                }

                // Live Closest Traditional Wada Pigment Badge
                closestWadaColor?.let { trad ->
                    Spacer(modifier = Modifier.height(8.dp))
                    val swatchSpokenDesc = remember(trad, selectedLanguage, accessibility.isColorCorrectionEnabled, context) {
                        AccessibilityDescriptionBuilder.describeSwatch(
                            context = context,
                            hex = trad.hex,
                            traditional = trad,
                            language = selectedLanguage,
                            includeFamily = accessibility.isColorCorrectionEnabled
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                contentDescription = swatchSpokenDesc
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(ColorUtils.parseSafeColor(trad.hex))
                                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.6f)), CircleShape)
                            ) {
                                DaltonizerSwatchPatternOverlay(hexColor = trad.hex)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.edit_garment_closest_wada,
                                    AppLocaleManager.isolateForLocale(trad.wadaName, selectedLanguage),
                                    AppLocaleManager.formatBidiMixedLtrSegment(trad.japaneseKanji, selectedLanguage)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Hue Gradient Slider (0° - 360°)
                HsvGradientSlider(
                    label = stringResource(R.string.edit_garment_hue),
                    valueText = AppLocaleManager.ltrIsolate(
                        "${AppLocaleManager.formatInteger(hue.roundToInt(), selectedLanguage)}°"
                    ),
                    fraction = (hue / 360f).coerceIn(0f, 1f),
                    gradientColors = listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red
                    ),
                    thumbColor = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f),
                    closestWada = closestWadaColor,
                    onFractionChange = { f ->
                        hue = (f * 360f).coerceIn(0f, 360f)
                        hexInput = ColorUtils.toHexString(Color.hsv(hue, saturation, value))
                        isHexError = false
                    }
                )

                // Saturation Gradient Slider (0% - 100%)
                HsvGradientSlider(
                    label = stringResource(R.string.edit_garment_saturation),
                    valueText = AppLocaleManager.formatPercent((saturation * 100f).roundToInt(), selectedLanguage),
                    fraction = saturation.coerceIn(0f, 1f),
                    gradientColors = listOf(
                        Color.hsv(hue.coerceIn(0f, 360f), 0f, value.coerceIn(0f, 1f)),
                        Color.hsv(hue.coerceIn(0f, 360f), 1f, value.coerceIn(0f, 1f))
                    ),
                    thumbColor = currentColor,
                    closestWada = closestWadaColor,
                    onFractionChange = { f ->
                        saturation = f.coerceIn(0f, 1f)
                        hexInput = ColorUtils.toHexString(Color.hsv(hue, saturation, value))
                        isHexError = false
                    }
                )

                // Brightness Gradient Slider (0% - 100%)
                HsvGradientSlider(
                    label = stringResource(R.string.edit_garment_brightness),
                    valueText = AppLocaleManager.formatPercent((value * 100f).roundToInt(), selectedLanguage),
                    fraction = value.coerceIn(0f, 1f),
                    gradientColors = listOf(
                        Color.Black,
                        Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), 1f)
                    ),
                    thumbColor = currentColor,
                    closestWada = closestWadaColor,
                    onFractionChange = { f ->
                        value = f.coerceIn(0f, 1f)
                        hexInput = ColorUtils.toHexString(Color.hsv(hue, saturation, value))
                        isHexError = false
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Exact Hex Code Text Field
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { input ->
                        hexInput = input.uppercase()
                        val cleaned = input.trim().removePrefix("#")
                        if (cleaned.length == 3 || cleaned.length == 6) {
                            val parsed = ColorUtils.parseSafeColor(input, Color.Unspecified)
                            if (parsed != Color.Unspecified) {
                                val hsv = FloatArray(3)
                                val argb = android.graphics.Color.rgb(
                                    (parsed.red * 255f).roundToInt().coerceIn(0, 255),
                                    (parsed.green * 255f).roundToInt().coerceIn(0, 255),
                                    (parsed.blue * 255f).roundToInt().coerceIn(0, 255)
                                )
                                android.graphics.Color.colorToHSV(argb, hsv)
                                hue = hsv[0]
                                saturation = hsv[1]
                                value = hsv[2]
                                isHexError = false
                            } else {
                                isHexError = true
                            }
                        } else {
                            isHexError = true
                        }
                    },
                    label = { Text(stringResource(R.string.edit_garment_hex_label)) },
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    singleLine = true,
                    isError = isHexError,
                    supportingText = if (isHexError) {
                        { Text(stringResource(R.string.edit_garment_hex_error)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_garment_hex_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Weather Fit Toggle: Light (warm & normal weather) vs Warm (cold weather)
                Text(
                    text = stringResource(R.string.edit_garment_weather_fit),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.edit_garment_weather_fit_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackThermal = maxWidth < 310.dp
                    val isLightSelected = thermalType.equals("LIGHT", ignoreCase = true)
                    val isWarmSelected = thermalType.equals("WARM", ignoreCase = true)

                    @Composable
                    fun LightThermalBtn(btnModifier: Modifier) {
                        FilledTonalButton(
                            onClick = { thermalType = if (isLightSelected) "" else "LIGHT" },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isLightSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                contentColor = if (isLightSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ),
                            border = BorderStroke(
                                width = if (isLightSelected) 1.5.dp else 1.dp,
                                color = if (isLightSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = btnModifier
                                .heightIn(min = 54.dp)
                                .semantics { selected = isLightSelected }
                                .testTag("edit_garment_thermal_light_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = stringResource(R.string.thermal_light),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isLightSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.edit_garment_thermal_light_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLightSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    @Composable
                    fun WarmThermalBtn(btnModifier: Modifier) {
                        FilledTonalButton(
                            onClick = { thermalType = if (isWarmSelected) "" else "WARM" },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isWarmSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                contentColor = if (isWarmSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ),
                            border = BorderStroke(
                                width = if (isWarmSelected) 1.5.dp else 1.dp,
                                color = if (isWarmSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = btnModifier
                                .heightIn(min = 54.dp)
                                .semantics { selected = isWarmSelected }
                                .testTag("edit_garment_thermal_warm_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Whatshot,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = stringResource(R.string.thermal_warm),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isWarmSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.edit_garment_thermal_warm_desc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isWarmSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (stackThermal) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LightThermalBtn(Modifier.fillMaxWidth())
                            WarmThermalBtn(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LightThermalBtn(Modifier.weight(1f))
                            WarmThermalBtn(Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Laundry Status Toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = stringResource(R.string.edit_garment_laundry_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.edit_garment_laundry_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = inLaundry,
                            onCheckedChange = { inLaundry = it },
                            modifier = Modifier.testTag("edit_garment_laundry_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Season Tags
                Text(
                    text = stringResource(R.string.edit_garment_seasons_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.edit_garment_seasons_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                AdaptiveChipStrip(
                    horizontalSpacing = 8.dp,
                    verticalSpacing = 2.dp
                ) {
                    com.example.data.WardrobeSeason.selectableSeasons.forEach { season ->
                        val isSeasonSelected = season in selectedSeasons
                        FilterChip(
                            selected = isSeasonSelected,
                            onClick = {
                                selectedSeasons = if (isSeasonSelected) {
                                    selectedSeasons - season
                                } else {
                                    selectedSeasons + season
                                }
                            },
                            label = { Text(localizedSeasonName(season), maxLines = 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_garment_season_${season.code.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Footer Action Buttons (fully rounded pill corners)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { if (!isSaving) onDismiss() },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_garment_cancel_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = {
                            if (!isSaving && !isHexError) {
                                isSaving = true
                                val seasonsCsv = com.example.data.WardrobeSeason.toCsv(selectedSeasons)
                                if (onSaveWithMetadata != null) {
                                    onSaveWithMetadata(currentHex, rotationDegrees, thermalType, inLaundry, seasonsCsv)
                                } else {
                                    onSave(currentHex, rotationDegrees, thermalType)
                                }
                            }
                        },
                        enabled = !isSaving && !isHexError,
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_garment_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.edit_garment_saving),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.edit_garment_save_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive HSV gradient slider with a 48dp accessible touch target, smooth drag/tap response,
 * and direction-aware RTL/LTR gradient, pointer mapping, and thumb offset geometry.
 */
@Composable
private fun HsvGradientSlider(
    label: String,
    valueText: String,
    fraction: Float,
    gradientColors: List<Color>,
    thumbColor: Color,
    closestWada: TraditionalWadaColor? = null,
    onFractionChange: (Float) -> Unit
) {
    val context = LocalContext.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var isFocused by remember { mutableStateOf(false) }
    val clampedFraction = fraction.coerceIn(0f, 1f)
    val sliderSummary = AccessibilityDescriptionBuilder.describeHsvSlider(
        context = context,
        sliderLabel = label,
        valueText = valueText,
        closestWada = closestWada
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        var trackWidthPx by remember { mutableIntStateOf(1) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .then(
                    if (isFocused) {
                        Modifier.border(
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val forwardStep = if (isRtl) -0.02f else 0.02f
                    val delta = when (keyEvent.key) {
                        Key.DirectionRight -> forwardStep
                        Key.DirectionLeft -> -forwardStep
                        Key.DirectionUp -> 0.05f
                        Key.DirectionDown -> -0.05f
                        Key.PageUp -> 0.10f
                        Key.PageDown -> -0.10f
                        else -> null
                    }
                    if (delta != null) {
                        onFractionChange((clampedFraction + delta).coerceIn(0f, 1f))
                        true
                    } else {
                        false
                    }
                }
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    stateDescription = sliderSummary
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = clampedFraction,
                        range = 0f..1f
                    )
                    setProgress { target ->
                        onFractionChange(target.coerceIn(0f, 1f))
                        true
                    }
                }
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(isRtl) {
                    detectTapGestures { offset ->
                        onFractionChange(
                            computeSliderFractionFromPointerX(offset.x, trackWidthPx.toFloat(), isRtl)
                        )
                    }
                }
                .pointerInput(isRtl) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onFractionChange(
                            computeSliderFractionFromPointerX(change.position.x, trackWidthPx.toFloat(), isRtl)
                        )
                    }
                }
                .testTag("hsv_slider_$label"),
            contentAlignment = AbsoluteAlignment.CenterLeft
        ) {
            // Gradient Pill Track
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .border(
                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        CircleShape
                    )
            ) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = gradientColors,
                        startX = if (isRtl) size.width else 0f,
                        endX = if (isRtl) 0f else size.width
                    )
                )
            }

            // Draggable Thumb (absoluteOffset always shifts in physical pixels from left edge)
            val thumbDiameter = 24.dp
            val thumbOffsetPx = with(LocalDensity.current) {
                val usableWidth = (trackWidthPx.toFloat() - thumbDiameter.toPx()).coerceAtLeast(0f)
                computeSliderThumbOffsetPx(fraction, usableWidth, isRtl)
            }

            Box(
                modifier = Modifier
                    .absoluteOffset { IntOffset(thumbOffsetPx, 0) }
                    .size(thumbDiameter)
                    .clip(CircleShape)
                    .background(thumbColor)
                    .border(BorderStroke(2.5.dp, Color.White), CircleShape)
                    .border(BorderStroke(1.dp, Color.Black.copy(alpha = 0.35f)), CircleShape)
            )
        }
    }
}

/**
 * Safely decodes a garment image from disk, sub-sampling oversized camera images so preview
 * rendering and rotation stay fast and memory-safe.
 */
private fun loadSubsampledBitmap(filePath: String, maxDimension: Int): Bitmap? {
    if (filePath.isBlank()) return null
    val file = File(filePath)
    if (!file.exists() || file.length() <= 0L) return null

    return try {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        var inSampleSize = 1
        while (
            boundsOptions.outWidth / inSampleSize > maxDimension ||
            boundsOptions.outHeight / inSampleSize > maxDimension
        ) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inJustDecodeBounds = false
        }
        BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
    } catch (_: Exception) {
        null
    }
}
