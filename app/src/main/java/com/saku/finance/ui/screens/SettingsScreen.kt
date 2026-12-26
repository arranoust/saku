package com.saku.finance.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saku.finance.BuildConfig
import com.saku.finance.data.model.CornerStyle
import com.saku.finance.data.model.CurrencyCode
import com.saku.finance.data.model.NavTab
import com.saku.finance.data.model.ThemeMode
import com.saku.finance.data.model.UserPreferences
import com.saku.finance.ui.components.ScreenHeader
import com.saku.finance.ui.navTabIcon
import com.saku.finance.ui.state.SakuUiState
import com.saku.finance.ui.theme.MaterialYouPalette
import com.saku.finance.util.Formatters
import com.saku.finance.util.parseHexColor
import kotlinx.coroutines.launch

/**
 * Hub menu Pengaturan dengan kategori rapi menuju sub-layar masing-masing.
 */
@Composable
fun SettingsScreen(
    uiState: SakuUiState,
    onOpenAppearance: () -> Unit,
    onOpenNavbar: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenData: () -> Unit,
) {
    val prefs = uiState.preferences

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Pengaturan",
                subtitle = "Kelola tampilan, navigasi, profil, dan data lokal",
            )
        }

        // Kategori: Personalisasi
        item(key = "section_personalization") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsCategoryLabel("Personalisasi")
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column {
                        SettingsMenuRow(
                            icon = Icons.Rounded.Palette,
                            title = "Tampilan & Tema",
                            subtitle = "${prefs.themeMode.label} · ${
                                if (prefs.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Material You"
                                else MaterialYouPalette.PRESETS.firstOrNull { it.hex.equals(prefs.seedColorHex, true) }?.name ?: "Kustom"
                            } · ${prefs.cornerStyle.label}",
                            onClick = onOpenAppearance,
                        )
                        SettingsRowDivider()
                        SettingsMenuRow(
                            icon = Icons.Rounded.ViewCarousel,
                            title = "Navigasi Bawah",
                            subtitle = "${prefs.navTabs.size} tab aktif · Urutan & isi navbar",
                            onClick = onOpenNavbar,
                        )
                    }
                }
            }
        }

        // Kategori: Preferensi
        item(key = "section_preferences") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsCategoryLabel("Umum")
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column {
                        SettingsMenuRow(
                            icon = Icons.Rounded.Person,
                            title = "Profil & Mata Uang",
                            subtitle = "${prefs.displayName} · ${prefs.currency.label}",
                            onClick = onOpenProfile,
                        )
                        SettingsRowDivider()
                        SettingsMenuRow(
                            icon = Icons.Rounded.Storage,
                            title = "Data & Cadangan",
                            subtitle = "${uiState.wallets.size} dompet · ${uiState.transactions.size} transaksi · Backup JSON",
                            onClick = onOpenData,
                        )
                    }
                }
            }
        }

        // Info Privasi & Versi
        item(key = "privacy_info") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.large,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "100% Lokal & Offline",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Tanpa akun, tanpa iklan, dan tanpa izin internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        item(key = "version") {
            Text(
                text = "Saku v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun SettingsCategoryLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    )
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsSubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

// =========================================================================
// 1. Sub-Screen: Tampilan & Tema
// =========================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
) {
    val supportsWallpaperColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            SettingsSubScreenHeader(
                title = "Tampilan & Tema",
                subtitle = "Material You, mode layar, dan bentuk sudut",
                onBack = onBack,
            )
        }

        item(key = "preview") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Pratinjau Palet Aktif", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RolePreviewChip("Primary", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, Modifier.weight(1f))
                        RolePreviewChip("Container", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                        RolePreviewChip("Secondary", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                    }
                }
            }
        }

        item(key = "colors") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Warna Dinamis", style = MaterialTheme.typography.titleMedium)

                    if (supportsWallpaperColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ikuti Warna Wallpaper", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Otomatis dari sistem Android 12+",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = prefs.useDynamicColor,
                                onCheckedChange = { enabled ->
                                    onUpdatePreferences { it.copy(useDynamicColor = enabled) }
                                },
                            )
                        }
                    }

                    Text(
                        text = if (supportsWallpaperColor && prefs.useDynamicColor)
                            "Pilih preset untuk mengganti warna wallpaper:"
                        else "Preset Warna Saku:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MaterialYouPalette.PRESETS.forEach { preset ->
                            val selected = (!prefs.useDynamicColor || !supportsWallpaperColor) &&
                                prefs.seedColorHex.equals(preset.hex, ignoreCase = true)
                            val color = parseHexColor(preset.hex)
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = MaterialTheme.shapes.medium,
                                    )
                                    .clickable {
                                        onUpdatePreferences {
                                            it.copy(useDynamicColor = false, seedColorHex = preset.hex)
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(color),
                                    )
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "mode_and_shape") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Mode Tema", style = MaterialTheme.typography.titleMedium)
                    val modes = ThemeMode.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onUpdatePreferences { it.copy(themeMode = mode) } },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            ) { Text(mode.label) }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Bentuk Sudut", style = MaterialTheme.typography.titleMedium)
                    val corners = CornerStyle.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        corners.forEachIndexed { idx, style ->
                            SegmentedButton(
                                selected = prefs.cornerStyle == style,
                                onClick = { onUpdatePreferences { it.copy(cornerStyle = style) } },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = corners.size),
                            ) { Text(style.label) }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Sub-Screen: Kustomisasi Navigasi Bawah
// =========================================================================
@Composable
fun NavbarSettingsScreen(
    activeTabs: List<NavTab>,
    onBack: () -> Unit,
    onSaveTabs: (List<NavTab>) -> Unit,
    onResetTabs: () -> Unit,
) {
    val availableToAdd = remember(activeTabs) {
        NavTab.entries.filter { it !in activeTabs }
    }
    val canRemove = activeTabs.size > NavTab.MIN_TABS
    val canAdd = activeTabs.size < NavTab.MAX_TABS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            SettingsSubScreenHeader(
                title = "Navigasi Bawah",
                subtitle = "Minimal ${NavTab.MIN_TABS} tab, maksimal ${NavTab.MAX_TABS} tab",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onResetTabs) {
                        Icon(Icons.Rounded.Restore, contentDescription = "Reset default")
                    }
                },
            )
        }

        // Live Preview Navbar
        item(key = "preview") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pratinjau Navbar",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        activeTabs.forEachIndexed { idx, tab ->
                            val highlighted = idx == 0
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (highlighted) MaterialTheme.colorScheme.secondaryContainer
                                            else Color.Transparent,
                                        )
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = navTabIcon(tab),
                                        contentDescription = tab.label,
                                        tint = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (highlighted) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Tabs (reorder & remove)
        item(key = "active_tabs") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tab Aktif (${activeTabs.size}/${NavTab.MAX_TABS})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column {
                        activeTabs.forEachIndexed { index, tab ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = navTabIcon(tab),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    if (tab.required) {
                                        Text(
                                            "Wajib aktif agar pengaturan selalu bisa diakses",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val next = activeTabs.toMutableList()
                                            val moved = next.removeAt(index)
                                            next.add(index - 1, moved)
                                            onSaveTabs(next)
                                        }
                                    },
                                    enabled = index > 0,
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Geser naik", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (index < activeTabs.lastIndex) {
                                            val next = activeTabs.toMutableList()
                                            val moved = next.removeAt(index)
                                            next.add(index + 1, moved)
                                            onSaveTabs(next)
                                        }
                                    },
                                    enabled = index < activeTabs.lastIndex,
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Geser turun", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (!tab.required && canRemove) {
                                            onSaveTabs(activeTabs.filterNot { it == tab })
                                        }
                                    },
                                    enabled = !tab.required && canRemove,
                                ) {
                                    Icon(
                                        imageVector = if (tab.required) Icons.Rounded.Lock else Icons.Rounded.Remove,
                                        contentDescription = if (tab.required) "Wajib" else "Hapus tab",
                                        tint = if (!tab.required && canRemove) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (index < activeTabs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Available Tabs to Add
        item(key = "available_tabs") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tab Tersedia",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                ) {
                    if (availableToAdd.isEmpty()) {
                        Text(
                            text = "Semua tab sudah ditampilkan di navbar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        Column {
                            availableToAdd.forEachIndexed { idx, tab ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = navTabIcon(tab),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tab.label, style = MaterialTheme.typography.bodyLarge)
                                        if (!canAdd) {
                                            Text(
                                                "Hapus 1 tab aktif untuk menambahkan",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSaveTabs(activeTabs + tab) },
                                        enabled = canAdd,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Tambah tab",
                                            tint = if (canAdd) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        )
                                    }
                                }
                                if (idx < availableToAdd.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. Sub-Screen: Profil & Mata Uang
// =========================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onNotify: (String) -> Unit,
) {
    var nameInput by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            SettingsSubScreenHeader(
                title = "Profil & Mata Uang",
                subtitle = "Nama sapaan dan format mata uang",
                onBack = onBack,
            )
        }

        item(key = "name_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Nama Panggilan", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(80) },
                        label = { Text("Ditampilkan di halaman Ringkasan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onUpdatePreferences { it.copy(displayName = nameInput) }
                            onNotify("Nama panggilan disimpan.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Simpan Nama") }
                }
            }
        }

        item(key = "currency_card") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Mata Uang Utama", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CurrencyCode.entries.forEach { code ->
                            FilterChip(
                                selected = prefs.currency == code,
                                onClick = {
                                    onUpdatePreferences { it.copy(currency = code) }
                                    onNotify("Mata uang diubah ke ${code.label}.")
                                },
                                label = { Text("${code.symbol} ${code.name}") },
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. Sub-Screen: Data & Cadangan
// =========================================================================
@Composable
fun DataSettingsScreen(
    uiState: SakuUiState,
    onBack: () -> Unit,
    onBuildBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val jsonText = onBuildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onNotify("Backup JSON berhasil disimpan.")
            }.onFailure {
                onNotify("Gagal menyimpan backup JSON.")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        }.onSuccess { raw ->
            if (raw.isNotBlank()) onImportBackupJson(raw)
        }.onFailure {
            onNotify("Gagal membaca file backup.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            SettingsSubScreenHeader(
                title = "Data & Cadangan",
                subtitle = "Semua tersimpan lokal di perangkat",
                onBack = onBack,
            )
        }

        item(key = "summary") {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.large,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DataStat("Dompet", uiState.wallets.size.toString())
                    DataStat("Transaksi", uiState.transactions.size.toString())
                    DataStat("Target", uiState.goals.size.toString())
                    DataStat("Rutin", uiState.recurringBills.size.toString())
                }
            }
        }

        item(key = "backup_actions") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Cadangan JSON", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Simpan salinan data ke file JSON atau pulihkan kembali saat berpindah HP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { exportJsonLauncher.launch("saku-backup-${Formatters.todayIso()}.json") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ekspor Backup JSON")
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pulihkan dari Backup JSON")
                    }
                }
            }
        }

        item(key = "danger_zone") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Kelola Isi Data", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = onLoadSampleData,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Muat Data Contoh")
                    }
                    Button(
                        onClick = { confirmClear = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hapus Semua Data Lokal")
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Hapus semua data lokal?") },
            text = { Text("Semua dompet, transaksi, anggaran, target, hutang, dan jadwal rutin akan dihapus permanen. Pastikan kamu sudah mengekspor backup JSON bila perlu.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        confirmClear = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Hapus Semua") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun DataStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun RolePreviewChip(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            maxLines = 1,
        )
    }
}
