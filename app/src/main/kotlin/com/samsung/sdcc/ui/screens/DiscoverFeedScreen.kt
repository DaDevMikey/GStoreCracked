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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.samsung.sdcc.model.FeedCategory
import com.samsung.sdcc.model.OdcAppMetadata
import com.samsung.sdcc.model.OdcEnvironment
import com.samsung.sdcc.model.OdcSearchResult
import com.samsung.sdcc.ui.components.OneUiButton
import com.samsung.sdcc.ui.components.OneUiButtonStyle
import com.samsung.sdcc.ui.components.OneUiCard
import com.samsung.sdcc.ui.components.OneUiLoadingIndicator
import com.samsung.sdcc.ui.components.OneUiSurface
import com.samsung.sdcc.ui.main.UiState
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTypography

@Composable
fun DiscoverFeedScreen(
    state: UiState,
    onCategoryChange: (FeedCategory) -> Unit,
    onEnvironmentChange: (OdcEnvironment) -> Unit,
    onSelectApp: (OdcSearchResult) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalOneUiPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Region & Category Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FeedCategory.entries.forEach { cat ->
                val selected = state.selectedFeedCategory == cat
                OneUiSurface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) palette.accent else palette.surface,
                    modifier = Modifier.clickable { onCategoryChange(cat) },
                ) {
                    Text(
                        text = cat.label,
                        style = OneUiTypography.labelLarge,
                        color = if (selected) palette.onAccent else palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            OdcEnvironment.entries.forEach { env ->
                val selected = state.config.environment == env
                OneUiSurface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) palette.accentContainer else palette.surface,
                    modifier = Modifier.clickable { onEnvironmentChange(env) },
                ) {
                    Text(
                        text = env.title,
                        style = OneUiTypography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) palette.accent else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                state.isLoadingFeed -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OneUiLoadingIndicator(size = 44.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Loading Galaxy Store...",
                            style = OneUiTypography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                state.feedError != null && state.feedApps.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = palette.error,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = state.feedError,
                            style = OneUiTypography.bodyMedium,
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(16.dp))
                        OneUiButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Retry")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${state.selectedFeedCategory.label} Apps",
                                    style = OneUiTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "${state.feedApps.size} apps",
                                    style = OneUiTypography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        items(state.feedApps, key = { it.packageName + (it.productId ?: "") }) { app ->
                            GalaxyStoreAppRow(
                                app = app,
                                onClick = { onSelectApp(app) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GalaxyStoreAppRow(
    app: OdcSearchResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOneUiPalette.current
    OneUiCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!app.iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = app.iconUrl,
                    contentDescription = app.productName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceElevated),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = app.productName,
                    style = OneUiTypography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = app.sellerName,
                    style = OneUiTypography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaParts = buildList {
                    app.version?.takeIf { it.isNotBlank() }?.let { add("v$it") }
                    app.realContentsSize?.takeIf { it > 0L }?.let { add(OdcAppMetadata.formatBytes(it)) }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = OneUiTypography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }

            OneUiButton(
                onClick = onClick,
                style = OneUiButtonStyle.ContainedNeutral,
                minHeight = 36.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Get",
                    style = OneUiTypography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                )
            }
        }
    }
}
