package com.example.ui.screens.digitizer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.AdaptiveChipStrip
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.components.DaltonizerSwatchPatternOverlay
import com.example.ui.theme.WadaShapes
import com.example.util.AccessibilityDescriptionBuilder
import com.example.util.AdaptiveWidthTier
import com.example.util.AppLocaleManager
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.WadaColorLocalizer
import com.example.viewmodel.WardrobeViewModel
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * DigitizerStudioScreen allows digitizing real garments via CameraX
 * or generating virtual swatches using Wada's pigment laboratory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigitizerStudioScreen(
    viewModel: WardrobeViewModel,
    onDigitizeSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val categories by viewModel.categories.collectAsState()

    var activeStudioMode by remember { mutableStateOf(0) } // 0 = Camera Lens, 1 = Swatch Lab
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull() ?: "Tops") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("digitizer_studio_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode Switcher (Hero control)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = adaptive.contentMaxWidthDp)
                .padding(start = adaptive.horizontalPaddingDp, end = adaptive.horizontalPaddingDp, top = 8.dp, bottom = 4.dp)
        ) {

            // Studio Mode Tabs (Camera Lens vs Swatch Lab)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = activeStudioMode == 0,
                    onClick = { activeStudioMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) {
                    Text(
                        text = stringResource(R.string.digitizer_tab_camera),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = activeStudioMode == 1,
                    onClick = { activeStudioMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Filled.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) {
                    Text(
                        text = stringResource(R.string.digitizer_tab_swatch),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Apparel Category Selector Pill Flow
            Text(
                text = stringResource(R.string.digitizer_assign_category),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(4.dp))
            AdaptiveChipStrip(
                horizontalSpacing = 8.dp,
                verticalSpacing = 2.dp
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = WadaColorLocalizer.localizedCategory(context, cat),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        shape = WadaShapes.FilterPill,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("digitize_cat_chip_$cat")
                    )
                }
            }
        }

        // 2. Active Mode Workspace
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = adaptive.contentMaxWidthDp)
                .weight(1f)
                .padding(horizontal = adaptive.horizontalPaddingDp)
        ) {
            if (activeStudioMode == 0) {
                CameraLensSection(
                    selectedCategory = selectedCategory,
                    onBeforePermissionRequest = { viewModel.suppressNextBackgroundPrompt() },
                    onDigitizePhoto = { file ->
                        viewModel.digitizePhoto(context, file, selectedCategory) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.toast_digitized_photo),
                                Toast.LENGTH_SHORT
                            ).show()
                            onDigitizeSuccess()
                        }
                    }
                )
            } else {
                SwatchCanvasSection(
                    selectedCategory = selectedCategory,
                    onDigitizeColor = { hex ->
                        viewModel.createVirtualGarment(context, selectedCategory, hex)
                        Toast.makeText(
                            context,
                            context.getString(
                                R.string.toast_saved_swatch,
                                AppLocaleManager.ltrIsolate(hex.uppercase())
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                        onDigitizeSuccess()
                    }
                )
            }
        }
    }
}

/**
 * CameraLensSection provides live CameraX viewfinder with center-weighted reticle
 * and high-resolution photo capture for dominant color extraction.
 */
@Composable
private fun CameraLensSection(
    selectedCategory: String,
    onBeforePermissionRequest: () -> Unit = {},
    onDigitizePhoto: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val localizedCategory = WadaColorLocalizer.localizedCategory(context, selectedCategory)

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var isCapturing by remember { mutableStateOf(false) }

    val triggerCapture: () -> Unit = {
        if (!isCapturing) {
            isCapturing = true
            val capture = imageCapture
            if (capture != null) {
                val photoFile = File(context.cacheDir, "sample_${System.currentTimeMillis()}.jpg")
                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                capture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            isCapturing = false
                            onDigitizePhoto(photoFile)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            isCapturing = false
                            Toast.makeText(
                                context,
                                context.getString(R.string.toast_capture_error, exception.message ?: ""),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            } else {
                isCapturing = false
            }
        }
    }

    if (!hasCameraPermission) {
        // Fallback UI when permission not yet granted
        Card(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = adaptive.bottomChromeClearanceDp),
            shape = WadaShapes.AsymmetricHeroCard,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.digitizer_camera_perm_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.digitizer_camera_perm_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        onBeforePermissionRequest()
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("request_camera_perm_button")
                ) {
                    Text(stringResource(R.string.digitizer_grant_permission))
                }
            }
        }
    } else {
        // Live Camera Viewfinder with adaptive single-pane, Book, and Tabletop controls
        val viewfinderDesc = stringResource(R.string.a11y_camera_viewfinder_desc)

        @Composable
        fun CameraPreviewSurface(
            modifier: Modifier = Modifier,
            showOverlayShutter: Boolean
        ) {
            Box(
                modifier = modifier
                    .clip(WadaShapes.AsymmetricHeroCard)
                    .background(Color.Black)
                    .semantics {
                        contentDescription = viewfinderDesc
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }

                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                imageCapture = capture

                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Center Target Crosshair for color sampling
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .align(Alignment.Center)
                        .border(BorderStroke(2.dp, Color.White.copy(alpha = 0.8f)), CircleShape)
                )

                if (showOverlayShutter) {
                    FloatingActionButton(
                        onClick = triggerCapture,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp)
                            .size(68.dp)
                            .testTag("camera_capture_button")
                    ) {
                        if (isCapturing) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                Icons.Filled.CameraAlt,
                                contentDescription = stringResource(R.string.cd_capture),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }

        AdaptiveTwoPaneLayout(
            allowTabletopSplit = true,
            startPaneWeight = 0.58f,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = adaptive.bottomChromeClearanceDp),
            singlePaneContent = {
                CameraPreviewSurface(
                    modifier = Modifier.fillMaxSize(),
                    showOverlayShutter = true
                )
            },
            startPane = {
                CameraPreviewSurface(
                    modifier = Modifier.fillMaxSize(),
                    showOverlayShutter = false
                )
            },
            endPane = {
                Card(
                    shape = WadaShapes.AsymmetricHeroCard,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = WadaShapes.FilterPill,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = localizedCategory.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.digitizer_tab_camera),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.a11y_camera_viewfinder_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = triggerCapture,
                            enabled = !isCapturing,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 320.dp)
                                .height(56.dp)
                                .testTag("camera_capture_button")
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.cd_capture),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        )
    }
}

/**
 * SwatchCanvasSection allows interactive color exploration from Sanzo Wada's
 * primary pigments and custom hex inputs with real-time preview.
 */
@Composable
private fun SwatchCanvasSection(
    selectedCategory: String,
    onDigitizeColor: (String) -> Unit
) {
    val context = LocalContext.current
    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val localizedCategory = WadaColorLocalizer.localizedCategory(context, selectedCategory)
    val curatedSwatches = remember {
        listOf(
            "#1E2C3D" to "Kon-iro (Indigo)",
            "#D94E34" to "Shu-iro (Vermilion)",
            "#568F8B" to "Asagi (Celadon)",
            "#627254" to "Moegi (Bamboo)",
            "#D49B35" to "Yamabuki (Amber)",
            "#7A3E48" to "Azuki (Russet)",
            "#2C4A6F" to "Ruri (Lapis)",
            "#1C1917" to "Kuro (Charcoal)",
            "#A84432" to "Beni (Carmine)",
            "#E0C9A6" to "Torinoko (Eggshell)",
            "#847C6F" to "Rikyu (Tea Gray)",
            "#4D5840" to "Sensai (Deep Moss)"
        )
    }

    var selectedHex by remember { mutableStateOf(curatedSwatches.first().first) }
    var customHexInput by remember { mutableStateOf("") }
    val activeColor = ColorUtils.parseSafeColor(selectedHex)
    val activeToneDesc = AccessibilityDescriptionBuilder.describeTone(context, activeColor)

    @Composable
    fun SwatchPreviewCard(cardModifier: Modifier) {
        Card(
            modifier = cardModifier.semantics(mergeDescendants = true) {
                contentDescription = "${selectedHex.uppercase()}, $activeToneDesc, $localizedCategory"
            },
            shape = WadaShapes.AsymmetricHeroCard,
            colors = CardDefaults.cardColors(containerColor = activeColor),
            border = BorderStroke(
                if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                ColorUtils.ensureHighContrastBorderColor(
                    activeColor,
                    MaterialTheme.colorScheme.outlineVariant,
                    accessibility.isHighContrastActive,
                    defaultAlpha = 0.5f
                )
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                DaltonizerSwatchPatternOverlay(hexColor = selectedHex)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = AppLocaleManager.ltrIsolate(selectedHex.uppercase()),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = ColorUtils.getContrastingTextColor(activeColor)
                    )
                    Text(
                        text = stringResource(
                            R.string.digitizer_ready_for_cat,
                            localizedCategory.uppercase()
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = ColorUtils.getContrastingTextColor(activeColor).copy(alpha = 0.8f)
                    )
                }
            }
        }
    }

    @Composable
    fun SwatchControlsColumn(
        columnModifier: Modifier,
        gridColumns: Int,
        gridHeightDp: androidx.compose.ui.unit.Dp
    ) {
        Column(modifier = columnModifier) {
            Text(
                text = stringResource(R.string.digitizer_curated_pigments),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeightDp)
            ) {
                items(curatedSwatches) { (hex, name) ->
                    val col = ColorUtils.parseSafeColor(hex)
                    val isSelected = selectedHex.equals(hex, ignoreCase = true)
                    val toneDesc = AccessibilityDescriptionBuilder.describeTone(context, col)

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .aspectRatio(1f)
                            .clip(WadaShapes.SwatchSquircle)
                            .background(col)
                            .border(
                                BorderStroke(
                                    if (isSelected) 3.dp else if (accessibility.isHighContrastActive) 1.5.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = if (accessibility.isHighContrastActive) 0.45f else 0.15f)
                                ),
                                WadaShapes.SwatchSquircle
                            )
                            .clickable(role = Role.RadioButton) { selectedHex = hex }
                            .semantics {
                                selected = isSelected
                                contentDescription = "$name, $toneDesc"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        DaltonizerSwatchPatternOverlay(hexColor = hex)
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = ColorUtils.getContrastingTextColor(col),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = customHexInput,
                onValueChange = { input ->
                    customHexInput = input
                    if (input.isNotBlank()) {
                        val parsed = ColorUtils.parseSafeColor(input, Color.Unspecified)
                        if (parsed != Color.Unspecified) {
                            selectedHex = if (input.startsWith("#")) input else "#$input"
                        }
                    }
                },
                label = { Text(stringResource(R.string.digitizer_custom_hex_label)) },
                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                singleLine = true,
                shape = WadaShapes.SwatchSquircle,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onDigitizeColor(selectedHex) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("digitize_swatch_button")
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.digitizer_save_to_cat, localizedCategory),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    AdaptiveTwoPaneLayout(
        allowTabletopSplit = true,
        startPaneWeight = 0.44f,
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = adaptive.bottomChromeClearanceDp),
        singlePaneContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                SwatchPreviewCard(
                    cardModifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                SwatchControlsColumn(
                    columnModifier = Modifier.fillMaxWidth(),
                    gridColumns = 4,
                    gridHeightDp = 180.dp
                )
            }
        },
        startPane = {
            SwatchPreviewCard(
                cardModifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp)
            )
        },
        endPane = {
            val gridColumns = if (adaptive.tier == AdaptiveWidthTier.EXPANDED) 6 else 4
            val gridHeight = if (gridColumns >= 6) 150.dp else 180.dp
            SwatchControlsColumn(
                columnModifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                gridColumns = gridColumns,
                gridHeightDp = gridHeight
            )
        }
    )
}
