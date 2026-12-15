package com.samsung.sdcc.ui.main

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.samsung.sdcc.R
import com.samsung.sdcc.ui.components.GalaxyNavItem
import com.samsung.sdcc.ui.components.OneUiFloatingBottomBar
import com.samsung.sdcc.ui.screens.DiscoverFeedScreen
import com.samsung.sdcc.ui.screens.ProductDetailScreen
import com.samsung.sdcc.ui.screens.SearchScreen
import com.samsung.sdcc.ui.screens.SettingsScreen
import com.samsung.sdcc.ui.screens.UpdatesScreen
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTypography
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private enum class AppPage {
    MAIN,
    DETAIL,
    SETTINGS,
}

@Composable
fun MainScreen(
    viewModel: MainViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalOneUiPalette.current
    val hazeState = remember { HazeState() }

    val currentPage = when {
        state.isConfigDialogOpen -> AppPage.SETTINGS
        state.isDetailViewActive -> AppPage.DETAIL
        else -> AppPage.MAIN
    }

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            val enteringSubpage = targetState != AppPage.MAIN && initialState == AppPage.MAIN
            if (enteringSubpage) {
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 3 } +
                    fadeIn(tween(220)))
                    .togetherWith(
                        slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 } +
                            fadeOut(tween(180))
                    )
            } else {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 } +
                    fadeIn(tween(200)))
                    .togetherWith(
                        slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 3 } +
                            fadeOut(tween(200))
                    )
            }
        },
        label = "PageTransition",
    ) { page ->
        when (page) {
            AppPage.SETTINGS -> {
                SettingsScreen(
                    currentConfig = state.config,
                    onBack = { viewModel.setConfigDialogOpen(false) },
                    onSave = viewModel::updateConfig,
                )
            }

            AppPage.DETAIL -> {
                ProductDetailScreen(
                    state = state,
                    onBack = viewModel::closeDetailView,
                    onGenerateApk = viewModel::generateApkDownloadUri,
                    onStartInAppDownload = { url, fileName -> viewModel.startInAppDownload(url, fileName) },
                    onInstallApk = viewModel::installApk,
                )
            }

            AppPage.MAIN -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bg)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "GStoreCracked",
                                style = OneUiTypography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                            )

                            IconButton(onClick = { viewModel.setConfigDialogOpen(true) }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_oui_settings),
                                    contentDescription = "Settings",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            AnimatedContent(
                                targetState = state.selectedTab,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 } +
                                            fadeIn(tween(180)))
                                            .togetherWith(
                                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } +
                                                    fadeOut(tween(160))
                                            )
                                    } else {
                                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } +
                                            fadeIn(tween(180)))
                                            .togetherWith(
                                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 } +
                                                    fadeOut(tween(160))
                                            )
                                    }
                                },
                                label = "TabTransition"
                            ) { targetTab ->
                                when (targetTab) {
                                    0 -> DiscoverFeedScreen(
                                        state = state,
                                        onCategoryChange = viewModel::loadFeed,
                                        onEnvironmentChange = viewModel::switchEnvironment,
                                        onSelectApp = viewModel::openProductDetail,
                                        onRefresh = { viewModel.loadFeed(state.selectedFeedCategory) }
                                    )
                                    1 -> UpdatesScreen(
                                        state = state,
                                        onCheckForUpdates = viewModel::checkForUpdates,
                                        onSelectUpdate = viewModel::openProductDetailFromUpdate,
                                        onInstallApk = viewModel::installApk
                                    )
                                    else -> SearchScreen(
                                        state = state,
                                        onSearchChange = viewModel::setSearchInput,
                                        onSearch = { viewModel.searchApps(it) },
                                        onSelectApp = viewModel::openProductDetail,
                                        onLookupPackage = { pkg -> viewModel.queryApp(pkg) }
                                    )
                                }
                            }
                        }
                    }

                    OneUiFloatingBottomBar(
                        items = listOf(
                            GalaxyNavItem(0, "Apps", R.drawable.ic_oui_apps, R.drawable.ic_oui_apps_filled),
                            GalaxyNavItem(1, "Updates", R.drawable.ic_oui_updates, badgeCount = state.availableUpdates.size),
                            GalaxyNavItem(2, "Search", R.drawable.ic_oui_search),
                        ),
                        selectedId = state.selectedTab,
                        onSelect = viewModel::setSelectedTab,
                        hazeState = hazeState,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}
