package com.samsung.sdcc.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samsung.sdcc.model.OdcSearchResult
import com.samsung.sdcc.ui.components.OneUiButton
import com.samsung.sdcc.ui.components.OneUiButtonStyle
import com.samsung.sdcc.ui.components.OneUiCard
import com.samsung.sdcc.ui.components.OneUiLoadingIndicator
import com.samsung.sdcc.ui.components.OneUiSearchField
import com.samsung.sdcc.ui.components.OneUiSurface
import com.samsung.sdcc.ui.main.UiState
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTypography

private val POPULAR_SEARCHES = listOf(
    "Good Lock",
    "Camera Assistant",
    "SoundAssistant",
    "Expert RAW",
    "Theme Park",
    "Keys Cafe",
    "ClockFace",
    "One Hand Operation",
    "Quick Share",
    "Samsung Find",
)

private val POPULAR_PACKAGES = listOf(
    "com.samsung.android.goodlock",
    "com.samsung.android.app.cameraassistant",
    "com.samsung.android.soundassistant",
    "com.samsung.android.app.raw",
)

@Composable
fun SearchScreen(
    state: UiState,
    onSearchChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onSelectApp: (OdcSearchResult) -> Unit,
    onLookupPackage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val palette = LocalOneUiPalette.current
    var exactPackageMode by remember { mutableStateOf(false) }
    val trimmed = state.searchInput.trim()
    val looksLikePackageName = trimmed.contains('.') && !trimmed.contains(' ') && trimmed.length >= 5

    val executeSearch = {
        focusManager.clearFocus()
        if (exactPackageMode) {
            if (trimmed.isNotEmpty()) onLookupPackage(trimmed)
        } else {
            onSearch(null)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Search Mode Toggle (App Name vs Exact Package Name)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OneUiSurface(
                shape = RoundedCornerShape(20.dp),
                color = if (!exactPackageMode) palette.accent else palette.surface,
                modifier = Modifier
                    .weight(1f)
                    .clickable { exactPackageMode = false },
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "App Name",
                        style = OneUiTypography.labelLarge,
                        color = if (!exactPackageMode) palette.onAccent else palette.textPrimary,
                    )
                }
            }
            OneUiSurface(
                shape = RoundedCornerShape(20.dp),
                color = if (exactPackageMode) palette.accent else palette.surface,
                modifier = Modifier
                    .weight(1f)
                    .clickable { exactPackageMode = true },
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Exact Package Name",
                        style = OneUiTypography.labelLarge,
                        color = if (exactPackageMode) palette.onAccent else palette.textPrimary,
                    )
                }
            }
        }

        // Search Field + Action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OneUiSearchField(
                value = state.searchInput,
                onValueChange = onSearchChange,
                onSearch = executeSearch,
                hint = if (exactPackageMode) "com.samsung.android.goodlock" else "Search Galaxy Store",
                modifier = Modifier.weight(1f),
            )
            if (trimmed.isNotEmpty()) {
                OneUiButton(
                    onClick = executeSearch,
                    style = OneUiButtonStyle.ContainedPrimary,
                    minHeight = 50.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    Text(if (exactPackageMode) "Open" else "Go")
                }
            }
        }

        // Quick direct package banner when in App Name mode and query looks like a package
        if (!exactPackageMode && looksLikePackageName) {
            OneUiCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                containerColor = palette.accentContainer,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                onClick = {
                    focusManager.clearFocus()
                    onLookupPackage(trimmed)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Open exact package",
                            style = OneUiTypography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                        )
                        Text(
                            text = trimmed,
                            style = OneUiTypography.bodySmall,
                            color = palette.textPrimary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = palette.accent,
                    )
                }
            }
        }

        // Suggestions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chips = if (exactPackageMode) POPULAR_PACKAGES else POPULAR_SEARCHES
            chips.forEach { tag ->
                OneUiSurface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    modifier = Modifier.clickable {
                        focusManager.clearFocus()
                        onSearchChange(tag)
                        if (exactPackageMode) {
                            onLookupPackage(tag)
                        } else {
                            onSearch(tag)
                        }
                    },
                ) {
                    Text(
                        text = tag,
                        style = OneUiTypography.labelMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                state.isSearching -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OneUiLoadingIndicator(size = 44.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Searching Galaxy Store...",
                            style = OneUiTypography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                state.searchError != null && state.searchResults.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, end = 24.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = state.searchError,
                            style = OneUiTypography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                state.searchResults.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, end = 24.dp, bottom = 80.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (exactPackageMode) "Lookup by Package Name" else "Search Galaxy Store",
                            style = OneUiTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (exactPackageMode) {
                                "Enter an exact Android package ID to fetch its app page and APK directly."
                            } else {
                                "Search by app name or switch to Exact Package Name above."
                            },
                            style = OneUiTypography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Text(
                                text = "${state.searchResults.size} results",
                                style = OneUiTypography.labelMedium,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                        items(state.searchResults, key = { it.packageName + (it.productId ?: "") }) { result ->
                            GalaxyStoreAppRow(
                                app = result,
                                onClick = { onSelectApp(result) },
                            )
                        }
                    }
                }
            }
        }
    }
}
