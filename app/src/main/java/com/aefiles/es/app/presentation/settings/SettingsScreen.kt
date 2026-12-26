package com.aefiles.es.app.presentation.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aefiles.es.app.presentation.security.SetPinDialog
import com.aefiles.es.core.data.preferences.AppAccentColor
import com.aefiles.es.core.data.preferences.AppThemeMode
import com.aefiles.es.core.data.preferences.FileSizeStandard
import com.aefiles.es.core.ui.components.AeBrandLogo
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.AeTopAppBar
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = LocalAeGlassTokens.current.isDark
    val snackbarHostState = remember { SnackbarHostState() }
    val licensesSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        topBar = {
            AeTopAppBar(
                title = "Engine Settings",
                eyebrow = "AEFILES CONFIG"
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Brand Card (Æ Neural Ligature)
            item(key = "hero_brand") {
                HeroBrandCard(isDark = isDark)
            }

            // 2. Section: Theme & Visual Aesthetics
            item(key = "section_appearance") {
                SectionTitle(title = "APPEARANCE & THEMES", icon = Icons.Outlined.Palette)
            }

            item(key = "card_theme_mode") {
                ThemeModeSelectorCard(
                    currentMode = uiState.preferences.themeMode,
                    onSelectMode = viewModel::setThemeMode,
                    isDark = isDark
                )
            }

            item(key = "card_accent_palette") {
                AccentPalettePickerCard(
                    currentAccent = uiState.preferences.accentColor,
                    onSelectAccent = viewModel::setAccentColor,
                    isDark = isDark
                )
            }

            item(key = "card_glass_blur") {
                SettingSwitchRow(
                    title = "Frosted Glassmorphism Blur",
                    subtitle = "Render live background blur & glowing translucent surfaces",
                    icon = Icons.Outlined.Layers,
                    checked = uiState.preferences.glassBlurEnabled,
                    onCheckedChange = viewModel::setGlassBlurEnabled,
                    isDark = isDark
                )
            }

            // 3. Section: Explorer Engine Preferences
            item(key = "section_explorer") {
                SectionTitle(title = "EXPLORER ENGINE PREFERENCES", icon = Icons.Outlined.Folder)
            }

            item(key = "card_show_hidden") {
                SettingSwitchRow(
                    title = "Show Hidden Files & Folders",
                    subtitle = "Display system dotfiles like .android_sdk and .git",
                    icon = Icons.Outlined.Visibility,
                    checked = uiState.preferences.showHiddenFiles,
                    onCheckedChange = viewModel::setShowHiddenFiles,
                    isDark = isDark
                )
            }

            item(key = "card_file_size_metric") {
                SettingClickableRow(
                    title = "File Size Calculation Metric",
                    subtitle = when (uiState.preferences.fileSizeStandard) {
                        FileSizeStandard.BINARY_1024 -> "Binary (1024 B = 1 KiB)"
                        FileSizeStandard.DECIMAL_1000 -> "Decimal (1000 B = 1 KB)"
                    },
                    icon = Icons.Outlined.Straighten,
                    onClick = viewModel::openSizeDialog,
                    isDark = isDark
                )
            }

            item(key = "card_default_folder") {
                SettingClickableRow(
                    title = "Default Startup Directory",
                    subtitle = uiState.preferences.defaultStartFolder,
                    icon = Icons.Outlined.FolderSpecial,
                    onClick = viewModel::openFolderDialog,
                    isDark = isDark
                )
            }

            // 4. Section: Network Server Preferences
            item(key = "section_network") {
                SectionTitle(title = "NETWORK SERVER PREFERENCES", icon = Icons.Outlined.Dns)
            }

            item(key = "card_ftp_port") {
                SettingClickableRow(
                    title = "Default FTP Server Port",
                    subtitle = "Port: ${uiState.preferences.ftpPort}",
                    icon = Icons.Outlined.Dns,
                    onClick = viewModel::openPortDialog,
                    isDark = isDark
                )
            }

            // 4b. Section: Security & App Lock
            item(key = "section_security") {
                SectionTitle(title = "SECURITY & APP LOCK", icon = Icons.Outlined.Lock)
            }

            item(key = "card_app_lock") {
                SettingSwitchRow(
                    title = "App Lock (PIN)",
                    subtitle = if (uiState.appLockConfig.isEnabled) "Protected on launch and resume" else "Require a PIN to open AeFiles",
                    icon = Icons.Outlined.Lock,
                    checked = uiState.appLockConfig.isEnabled,
                    onCheckedChange = viewModel::onToggleAppLock,
                    isDark = isDark
                )
            }

            if (uiState.appLockConfig.isEnabled) {
                item(key = "card_change_pin") {
                    SettingClickableRow(
                        title = "Change App Lock PIN",
                        subtitle = "Update your 4–8 digit unlock PIN",
                        icon = Icons.Outlined.Lock,
                        onClick = viewModel::openSetPinDialog,
                        isDark = isDark
                    )
                }

                item(key = "card_biometric_lock") {
                    SettingSwitchRow(
                        title = "Unlock with Biometrics",
                        subtitle = "Use fingerprint or device biometric prompt",
                        icon = Icons.Outlined.Fingerprint,
                        checked = uiState.appLockConfig.biometricEnabled,
                        onCheckedChange = viewModel::setBiometricUnlockEnabled,
                        isDark = isDark
                    )
                }
            }

            item(key = "card_privileged_access") {
                val context = androidx.compose.ui.platform.LocalContext.current
                val privStatus = remember(context) {
                    com.aefiles.es.core.data.privileged.PrivilegedAccessHelper.checkStatus(context)
                }
                SettingClickableRow(
                    title = "Shizuku / Root Access Status",
                    subtitle = privStatus.summaryLabel,
                    icon = Icons.Outlined.Shield,
                    onClick = {},
                    isDark = isDark
                )
            }

            // 5. Section: Storage & Maintenance
            item(key = "section_maintenance") {
                SectionTitle(title = "CACHE & STORAGE MAINTENANCE", icon = Icons.Outlined.CleaningServices)
            }

            item(key = "card_clear_cache") {
                SettingActionRow(
                    title = "Clear Thumbnails & Temporary Cache",
                    subtitle = "Current cache footprint: ${uiState.formattedCacheSize}",
                    buttonText = "Clear Cache",
                    icon = Icons.Outlined.CleaningServices,
                    onClick = viewModel::clearCache,
                    isDark = isDark
                )
            }

            item(key = "card_reset_defaults") {
                SettingActionRow(
                    title = "Reset Engine to Default Settings",
                    subtitle = "Revert themes, accents, and file view preferences",
                    buttonText = "Reset All",
                    icon = Icons.Outlined.RestartAlt,
                    onClick = viewModel::openResetDialog,
                    isDestructive = true,
                    isDark = isDark
                )
            }

            // 6. Section: About & System Engine
            item(key = "section_about") {
                SectionTitle(title = "ABOUT AEFILES ENGINE", icon = Icons.Outlined.Info)
            }

            item(key = "card_about_info") {
                AboutEngineCard(
                    onOpenLicenses = viewModel::openLicensesSheet,
                    isDark = isDark
                )
            }
        }
    }

    // Dialogs & Sheets
    if (uiState.showPortDialog) {
        FtpPortConfigDialog(
            currentPort = uiState.preferences.ftpPort,
            onConfirm = { port -> viewModel.setFtpPort(port) },
            onDismiss = viewModel::closePortDialog
        )
    }

    if (uiState.showFolderDialog) {
        StartFolderSelectDialog(
            currentPath = uiState.preferences.defaultStartFolder,
            onSelect = { path -> viewModel.setDefaultStartFolder(path) },
            onDismiss = viewModel::closeFolderDialog
        )
    }

    if (uiState.showSizeDialog) {
        SizeStandardSelectDialog(
            currentStandard = uiState.preferences.fileSizeStandard,
            onSelect = { std -> viewModel.setFileSizeStandard(std) },
            onDismiss = viewModel::closeSizeDialog
        )
    }

    if (uiState.showResetDialog) {
        ResetDefaultsConfirmDialog(
            onConfirm = viewModel::resetPreferences,
            onDismiss = viewModel::closeResetDialog
        )
    }

    if (uiState.showSetPinDialog) {
        SetPinDialog(
            title = if (uiState.appLockConfig.hasPin) "Change PIN" else "Set App Lock PIN",
            onConfirm = viewModel::saveAppLockPin,
            onDismiss = viewModel::closeSetPinDialog
        )
    }

    if (uiState.showLicensesSheet) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeLicensesSheet,
            sheetState = licensesSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            OpenSourceLicensesContent(onClose = viewModel::closeLicensesSheet)
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HeroBrandCard(isDark: Boolean) {
    val bgBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF0C1425), Color(0xFF131F37)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else Color(0xFFE2E8F0)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 4.dp else 2.dp)
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        AeBrandLogo(size = 48.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Ae File Explorer",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Short: AeFiles • Engine v2.4.0 PRO",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }

                    TechBadge(
                        text = "ACTIVE",
                        backgroundColor = if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5),
                        contentColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = if (isDark) Color(0xFF1E2F45) else Color(0xFFE2E8F0)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Package: com.aefiles.es",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = "UFS 4.0 / EXT4 Mount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeSelectorCard(
    currentMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
    isDark: Boolean
) {
    AeGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Color Theme Mode",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Select daytime, night, or pure pitch black aesthetics",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeMode.values().forEach { mode ->
                    val isSelected = currentMode == mode
                    val icon = when (mode) {
                        AppThemeMode.SYSTEM -> Icons.Outlined.Settings
                        AppThemeMode.DARK -> Icons.Outlined.DarkMode
                        AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                        AppThemeMode.AMOLED -> Icons.Outlined.DarkMode
                    }

                    val chipBg = if (isSelected) {
                        if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    } else {
                        if (isDark) Color(0xFF131F37) else Color(0xFFF1F5F9)
                    }

                    val chipBorder = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        if (isDark) Color(0xFF1E2F45) else Color(0xFFE2E8F0)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(chipBg)
                            .border(1.2.dp, chipBorder, RoundedCornerShape(14.dp))
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when (mode) {
                                    AppThemeMode.SYSTEM -> "System"
                                    AppThemeMode.DARK -> "Dark"
                                    AppThemeMode.LIGHT -> "Light"
                                    AppThemeMode.AMOLED -> "OLED"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentPalettePickerCard(
    currentAccent: AppAccentColor,
    onSelectAccent: (AppAccentColor) -> Unit,
    isDark: Boolean
) {
    AeGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Accent Color Palette",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Current: " + currentAccent.title,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(AppAccentColor.values()) { accent ->
                    val isSelected = currentAccent == accent
                    val colorA = Color(accent.hexCode)
                    val colorB = Color(accent.gradientEnd)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSelectAccent(accent) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(colorA, colorB)))
                                .border(
                                    if (isSelected) 3.dp else 1.dp,
                                    if (isSelected) (if (isDark) Color.White else Color(0xFF0F172A)) else (if (isDark) Color(0x33FFFFFF) else Color(0xFFCBD5E1)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = accent.title.split(" ").first(),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDark: Boolean
) {
    AeGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun SettingClickableRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isDark: Boolean
) {
    AeGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    buttonText: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    isDark: Boolean
) {
    AeGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onClick,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(buttonText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AboutEngineCard(
    onOpenLicenses: () -> Unit,
    isDark: Boolean
) {
    AeGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Ae File Explorer Core Architecture",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Built with Jetpack Compose, SMBJ, Sardine WebDAV, Commons-Net FTP, and Media3 ExoPlayer engines.",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenLicenses,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Source", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun FtpPortConfigDialog(
    currentPort: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var portText by remember { mutableStateOf(currentPort.toString()) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure FTP Port", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Specify the default listening port for the FTP Server (1024 - 65535):")
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = portText,
                    onValueChange = {
                        portText = it
                        val p = it.toIntOrNull()
                        isError = p == null || p < 1024 || p > 65535
                    },
                    isError = isError,
                    singleLine = true,
                    placeholder = { Text("e.g. 2121") }
                )
                if (isError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Port must be between 1024 and 65535", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = portText.toIntOrNull()
                    if (p != null && p in 1024..65535) {
                        onConfirm(p)
                    }
                },
                enabled = !isError && portText.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StartFolderSelectDialog(
    currentPath: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        "/storage/emulated/0" to "Internal Primary Storage",
        "/storage/emulated/0/Download" to "Downloads Folder",
        "/storage/emulated/0/DCIM" to "Camera & Media (DCIM)",
        "/storage/emulated/0/Documents" to "Documents Directory"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Startup Directory", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (path, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(path) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentPath == path,
                            onClick = { onSelect(path) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(path, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SizeStandardSelectDialog(
    currentStandard: FileSizeStandard,
    onSelect: (FileSizeStandard) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Size Calculation", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(FileSizeStandard.BINARY_1024) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = currentStandard == FileSizeStandard.BINARY_1024,
                        onClick = { onSelect(FileSizeStandard.BINARY_1024) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Binary (Base 2 - Recommended)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("1 KiB = 1024 Bytes, 1 MiB = 1024 KiB", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(FileSizeStandard.DECIMAL_1000) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = currentStandard == FileSizeStandard.DECIMAL_1000,
                        onClick = { onSelect(FileSizeStandard.DECIMAL_1000) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Decimal (Base 10)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("1 KB = 1000 Bytes, 1 MB = 1000 KB", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ResetDefaultsConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset to Default Settings?", fontWeight = FontWeight.Bold) },
        text = {
            Text("This will restore all visual themes, accent colors, file size metrics, and network defaults to factory settings.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Reset All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun OpenSourceLicensesContent(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "Open Source Licenses",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = """
                • SMBJ (Apache 2.0) - Hierynomus
                • Sardine-Android (Apache 2.0) - thegrizzlylabs
                • Apache Commons Net (Apache 2.0) - Apache Software Foundation
                • Apache Mina FTPServer (Apache 2.0) - Apache Software Foundation
                • Zip4j (Apache 2.0) - srikanth-lingala
                • Commons Compress (Apache 2.0) - Apache Software Foundation
                • AndroidX Media3 / ExoPlayer (Apache 2.0) - Google LLC
                • Coil Image Loader (Apache 2.0) - Coil-kt
            """.trimIndent(),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Done")
        }
    }
}
