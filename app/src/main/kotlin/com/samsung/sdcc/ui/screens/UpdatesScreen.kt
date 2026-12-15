package com.samsung.sdcc.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.samsung.sdcc.model.AppUpdateItem
import com.samsung.sdcc.model.OdcAppMetadata
import com.samsung.sdcc.ui.components.OneUiButton
import com.samsung.sdcc.ui.components.OneUiButtonStyle
import com.samsung.sdcc.ui.components.OneUiCard
import com.samsung.sdcc.ui.components.OneUiLoadingIndicator
import com.samsung.sdcc.ui.main.UiState
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTypography

@Composable
fun UpdatesScreen(
    state: UiState,
    onCheckForUpdates: () -> Unit,
    onSelectUpdate: (AppUpdateItem) -> Unit,
    onInstallApk: (Context, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalOneUiPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Header Card
        OneUiCard(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Updates",
                        style = OneUiTypography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = state.config.environment.title,
                        style = OneUiTypography.bodySmall,
                        color = palette.accent,
                    )
                }

                OneUiButton(
                    onClick = onCheckForUpdates,
                    enabled = !state.isCheckingUpdates,
                    style = OneUiButtonStyle.ContainedPrimary,
                    minHeight = 40.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    if (state.isCheckingUpdates) {
                        OneUiLoadingIndicator(
                            size = 18.dp,
                            primaryColor = palette.onAccent,
                            secondaryColor = palette.onAccent.copy(alpha = 0.7f),
                        )
                        Text("Checking")
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Check")
                    }
                }
            }

            if (state.isCheckingUpdates) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    color = palette.accent,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (state.availableUpdates.isEmpty() && !state.isCheckingUpdates) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 32.dp, end = 32.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(palette.accentContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "All apps are up to date",
                        style = OneUiTypography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your installed Samsung apps are running the latest versions.",
                        style = OneUiTypography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.height(20.dp))
                    OneUiButton(
                        onClick = onCheckForUpdates,
                        style = OneUiButtonStyle.ContainedNeutral,
                    ) {
                        Text("Scan Again")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            text = "${state.availableUpdates.size} update${if (state.availableUpdates.size == 1) "" else "s"} available",
                            style = OneUiTypography.labelLarge,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    items(state.availableUpdates, key = { it.packageName }) { update ->
                        val downloadState = state.updateDownloadStates[update.packageName]
                        OneUiCard(
                            onClick = { onSelectUpdate(update) },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                if (!update.iconUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = update.iconUrl,
                                        contentDescription = update.productName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.surfaceElevated),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.accentContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accent)
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = update.productName,
                                        style = OneUiTypography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${update.currentVersion} → ${update.latestVersion}",
                                        style = OneUiTypography.bodySmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (update.realContentsSize > 0L) {
                                        Text(
                                            text = OdcAppMetadata.formatBytes(update.realContentsSize),
                                            style = OneUiTypography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                }

                                if (downloadState?.isCompleted == true && downloadState.downloadedFilePath != null) {
                                    OneUiButton(
                                        onClick = { onInstallApk(context, downloadState.downloadedFilePath) },
                                        style = OneUiButtonStyle.ContainedPrimary,
                                        minHeight = 36.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text("Install", style = OneUiTypography.labelMedium)
                                    }
                                } else {
                                    OneUiButton(
                                        onClick = { onSelectUpdate(update) },
                                        style = OneUiButtonStyle.ContainedNeutral,
                                        minHeight = 36.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text("Update", style = OneUiTypography.labelMedium, color = palette.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
