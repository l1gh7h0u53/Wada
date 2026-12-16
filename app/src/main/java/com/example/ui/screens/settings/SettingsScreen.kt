package com.example.ui.screens.settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AdaptiveTwoPaneLayout
import com.example.ui.screens.dialogs.BackupRestorePreviewDialog
import com.example.ui.screens.dialogs.CategoriesDialog
import com.example.ui.theme.WadaShapes
import com.example.ui.theme.buildWadaText
import com.example.util.AppLocaleManager
import com.example.util.BackupRestoreResult
import com.example.util.ColorUtils
import com.example.util.LocalAccessibilityCapabilities
import com.example.util.LocalAdaptiveLayoutSpec
import com.example.util.WadaColorLocalizer
import com.example.viewmodel.WardrobeViewModel

/**
 * SettingsScreen provides configuration for language, themes, Sanzo Wada historical context,
 * category customization, and launch prompt behavior.
 */
@Composable
fun SettingsScreen(
    viewModel: WardrobeViewModel,
    onOpenLanguageSelector: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeSetting by viewModel.themeSetting.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val showStartupAskPrompt by viewModel.showStartupAskPrompt.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()

    val accessibility = LocalAccessibilityCapabilities.current
    val adaptive = LocalAdaptiveLayoutSpec.current
    val surfaceContainerColor = MaterialTheme.colorScheme.surfaceContainer
    val cardBorderColor = ColorUtils.ensureHighContrastBorderColor(
        surfaceColor = surfaceContainerColor,
        preferredColor = MaterialTheme.colorScheme.outlineVariant,
        highContrastEnabled = accessibility.isHighContrastActive,
        defaultAlpha = 0.4f
    )
    val borderWidth = if (accessibility.isHighContrastActive) 1.5.dp else 1.dp

    var showCategoriesDialog by remember { mutableStateOf(false) }
    val pendingRestore by viewModel.pendingBackupRestore.collectAsState()
    val isProcessingBackup by viewModel.isProcessingBackup.collectAsState()
    val monetMode by viewModel.monetMode.collectAsState()
    val localizedCategoriesText = remember(categories, selectedLanguage, context) {
        categories.joinToString(", ") { WadaColorLocalizer.localizedCategory(context, it) }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportWardrobeBackup(context, uri) { result ->
                result.onSuccess { summary ->
                    Toast.makeText(
                        context,
                        context.getString(
                            R.string.toast_backup_exported,
                            summary.garmentCount.toString(),
                            summary.imageFileCount.toString()
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure {
                    Toast.makeText(
                        context,
                        context.getString(R.string.toast_backup_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectWardrobeBackup(context, uri) {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_backup_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val languageAndAppearancePane: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 0. Language & Region Section
            Text(
                text = stringResource(R.string.settings_section_language),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenLanguageSelector)
                .testTag("settings_language_card"),
            shape = WadaShapes.OutfitPieceShape,
            colors = CardDefaults.cardColors(containerColor = surfaceContainerColor),
            border = BorderStroke(borderWidth, cardBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_language_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_language_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = selectedLanguage.flagEmoji,
                                fontSize = 14.sp
                            )
                            Text(
                                text = AppLocaleManager.formatBidiSeparated(
                                    parts = listOf(
                                        selectedLanguage.nativeName,
                                        stringResource(selectedLanguage.localizedNameRes)
                                    ),
                                    language = selectedLanguage
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 1. Theme Configuration Section
        Text(
            text = stringResource(R.string.settings_section_appearance),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = WadaShapes.OutfitPieceShape,
            colors = CardDefaults.cardColors(containerColor = surfaceContainerColor),
            border = BorderStroke(borderWidth, cardBorderColor)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.settings_display_mode),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = themeSetting == "SYSTEM",
                        onClick = { viewModel.setThemeSetting("SYSTEM") },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = { Icon(Icons.Filled.SettingsBrightness, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("theme_system_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_system),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = themeSetting == "LIGHT",
                        onClick = { viewModel.setThemeSetting("LIGHT") },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = { Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("theme_light_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_light),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = themeSetting == "DARK",
                        onClick = { viewModel.setThemeSetting("DARK") },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        icon = { Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("theme_dark_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_dark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.settings_color_engine),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                    // Connected button group for Monet and Standard
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = monetMode == "MONET",
                            onClick = { viewModel.setMonetMode("MONET") },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("theme_monet_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.settings_engine_monet),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = monetMode == "STANDARD",
                            onClick = { viewModel.setMonetMode("STANDARD") },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("theme_standard_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.settings_engine_standard),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (monetMode == "MONET") {
                            stringResource(R.string.settings_engine_monet_desc)
                        } else {
                            stringResource(R.string.settings_engine_standard_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    val wardrobeAndAboutPane: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 2. Category Management & Launch Experience
            Text(
                text = stringResource(R.string.settings_section_wardrobe),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { showCategoriesDialog = true },
            shape = WadaShapes.OutfitPieceShape,
            colors = CardDefaults.cardColors(containerColor = surfaceContainerColor),
            border = BorderStroke(borderWidth, cardBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Category,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_categories_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_categories_summary,
                                AppLocaleManager.formatInteger(categories.size, selectedLanguage),
                                localizedCategoriesText
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { viewModel.setShowStartupAskPrompt(!showStartupAskPrompt) },
            shape = WadaShapes.OutfitPieceShape,
            colors = CardDefaults.cardColors(containerColor = surfaceContainerColor),
            border = BorderStroke(borderWidth, cardBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_startup_ask_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_startup_ask_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = showStartupAskPrompt,
                    onCheckedChange = { viewModel.setShowStartupAskPrompt(it) },
                    modifier = Modifier.testTag("startup_ask_prompt_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 2b. Offline Local Backup & Restore (.zip)
        Text(
            text = stringResource(R.string.settings_section_backup),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_backup_card"),
            shape = WadaShapes.OutfitPieceShape,
            colors = CardDefaults.cardColors(containerColor = surfaceContainerColor),
            border = BorderStroke(borderWidth, cardBorderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Archive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_backup_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isProcessingBackup) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = stringResource(R.string.settings_backup_processing),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackBackupButtons = maxWidth < 300.dp
                    val launchExport: () -> Unit = {
                        viewModel.suppressNextBackgroundPrompt()
                        exportBackupLauncher.launch("wada_wardrobe_backup.zip")
                    }
                    val launchImport: () -> Unit = {
                        viewModel.suppressNextBackgroundPrompt()
                        importBackupLauncher.launch(
                            arrayOf(
                                "application/zip",
                                "application/x-zip-compressed",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    }
                    if (stackBackupButtons) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = launchExport,
                                enabled = !isProcessingBackup,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_backup_export_btn")
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_backup_export_btn),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = launchImport,
                                enabled = !isProcessingBackup,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_backup_import_btn")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_backup_import_btn),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = launchExport,
                                enabled = !isProcessingBackup,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_backup_export_btn")
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_backup_export_btn),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = launchImport,
                                enabled = !isProcessingBackup,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_backup_import_btn")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_backup_import_btn),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. Sanzo Wada Literature & Philosophy
        Text(
            text = stringResource(R.string.settings_section_about_wada),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = WadaShapes.AsymmetricHeroCard,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(borderWidth, cardBorderColor)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_wada_book_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.settings_wada_bio),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // App Version Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = WadaShapes.FilterPill,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Text(
                    text = AppLocaleManager.ltrIsolate("v1.8.0"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_footer_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    val containerBottomPadding = if (adaptive.navigationType == com.example.util.AdaptiveNavigationType.BOTTOM_BAR) {
        adaptive.bottomChromeClearanceDp
    } else {
        16.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = adaptive.horizontalPaddingDp,
                end = adaptive.horizontalPaddingDp,
                top = 16.dp,
                bottom = containerBottomPadding
            )
            .semantics { isTraversalGroup = true }
            .testTag("settings_screen")
    ) {
        // Title Header
        Text(
            text = buildWadaText(stringResource(R.string.settings_title)),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        AdaptiveTwoPaneLayout(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            startPaneWeight = 0.5f,
            singlePaneContent = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = adaptive.bottomChromeClearanceDp)
                ) {
                    languageAndAppearancePane()
                    Spacer(modifier = Modifier.height(20.dp))
                    wardrobeAndAboutPane()
                }
            },
            startPane = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = adaptive.bottomChromeClearanceDp)
                ) {
                    languageAndAppearancePane()
                }
            },
            endPane = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = adaptive.bottomChromeClearanceDp)
                ) {
                    wardrobeAndAboutPane()
                }
            }
        )
    }

    if (showCategoriesDialog) {
        CategoriesDialog(
            categories = categories,
            onDismiss = { showCategoriesDialog = false },
            onUpdateCategories = { viewModel.updateCategories(it) },
            selectedLanguage = selectedLanguage
        )
    }

    pendingRestore?.let { pending ->
        BackupRestorePreviewDialog(
            summary = pending.summary,
            onMerge = {
                viewModel.confirmPendingBackupImport(context, replaceExisting = false) { result ->
                    result.onSuccess { restored ->
                        showBackupRestoreToast(context, restored)
                    }.onFailure {
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_backup_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onReplace = {
                viewModel.confirmPendingBackupImport(context, replaceExisting = true) { result ->
                    result.onSuccess { restored ->
                        showBackupRestoreToast(context, restored)
                    }.onFailure {
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_backup_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onDismiss = { viewModel.dismissPendingBackupRestore() }
        )
    }
}

private fun showBackupRestoreToast(
    context: Context,
    restored: BackupRestoreResult
) {
    val message = when {
        restored.repairedPhotos > 0 -> context.getString(
            R.string.toast_backup_imported_repaired,
            restored.restoredGarments.toString(),
            restored.repairedPhotos.toString(),
            restored.restoredSavedOutfits.toString()
        )
        restored.restoredGarments == 0 &&
            restored.restoredSavedOutfits == 0 &&
            restored.restoredCustomPalettes == 0 &&
            restored.restoredPackingTrips == 0 &&
            restored.skippedDuplicates > 0 -> context.getString(
            R.string.toast_backup_up_to_date,
            restored.skippedDuplicates.toString()
        )
        else -> context.getString(
            R.string.toast_backup_imported,
            restored.restoredGarments.toString(),
            restored.restoredSavedOutfits.toString()
        )
    }
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
