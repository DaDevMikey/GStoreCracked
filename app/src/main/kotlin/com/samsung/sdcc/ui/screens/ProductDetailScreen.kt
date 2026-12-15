package com.samsung.sdcc.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.samsung.sdcc.model.OdcAppMetadata
import com.samsung.sdcc.ui.components.OneUiLoadingIndicator
import com.samsung.sdcc.ui.main.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    state: UiState,
    onBack: () -> Unit,
    onGenerateApk: () -> Unit,
    onStartInAppDownload: (url: String, fileName: String) -> Unit,
    onInstallApk: (Context, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val metadata = state.appMetadata
    val dlProgress = state.detailDownloadProgress
    var fullscreenScreenshotIndex by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = metadata?.productName ?: state.packageInput,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(com.samsung.sdcc.R.drawable.ic_oui_back),
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (metadata != null) {
                        IconButton(onClick = {
                            val shareText = "App: ${metadata.productName}\nPackage: ${metadata.packageName}\nVersion: ${metadata.version}\nProduct ID: ${metadata.productId}"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share App Information"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (metadata != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // In-app download progress bar if downloading
                        if (dlProgress.isDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { dlProgress.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Downloading: ${(dlProgress.progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${OdcAppMetadata.formatBytes(dlProgress.bytesDownloaded)} / ${OdcAppMetadata.formatBytes(dlProgress.totalBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (dlProgress.isCompleted && dlProgress.downloadedFilePath != null) {
                                // 1. Downloaded -> Show Install Button!
                                Button(
                                    onClick = { onInstallApk(context, dlProgress.downloadedFilePath) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Default.InstallMobile, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Install APK",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            } else if (metadata.downloadUri != null) {
                                // 2. CDN URL resolved -> Show Download APK
                                Button(
                                    onClick = {
                                        val fileName = "${metadata.packageName}_v${metadata.version}.apk"
                                        onStartInAppDownload(metadata.downloadUri, fileName)
                                    },
                                    enabled = !dlProgress.isDownloading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (dlProgress.isDownloading) "Downloading..." else "Download APK (${metadata.formattedDownloadSize})",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                FilledTonalIconButton(
                                    onClick = {
                                        copyToClipboard(context, "CDN APK URL", metadata.downloadUri)
                                    },
                                    modifier = Modifier.size(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy CDN URL")
                                }

                                FilledTonalIconButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(metadata.downloadUri))
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.size(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in Browser")
                                }
                            } else {
                                // 3. Need to resolve CDN URL
                                Button(
                                    onClick = onGenerateApk,
                                    enabled = !state.isGeneratingApkUrl && metadata.productId.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    if (state.isGeneratingApkUrl) {
                                        OneUiLoadingIndicator(
                                            size = 20.dp,
                                            primaryColor = MaterialTheme.colorScheme.onPrimary,
                                            secondaryColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Preparing download...")
                                    } else {
                                        Icon(Icons.Default.Download, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Download (${metadata.formattedSize})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isLoadingApp) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OneUiLoadingIndicator(size = 44.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Loading Galaxy Store details...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (state.inspectError != null && metadata == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Failed to load application",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        state.inspectError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onBack) {
                        Text("Go Back")
                    }
                }
            } else if (metadata != null) {
                var showPermissions by remember { mutableStateOf(false) }
                var showRawFields by remember { mutableStateOf(false) }
                var isDescExpanded by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // App Title
                    Text(
                        text = metadata.productName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Hero Header Row: Icon + Seller + Rating + Price + Age
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        if (!metadata.productImgUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = metadata.productImgUrl,
                                contentDescription = metadata.productName,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(84.dp),
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Android,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = metadata.sellerName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = metadata.rating,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                Text(
                                    text = if (metadata.sellingPrice == "0.0" || metadata.sellingPrice == "0.00" || metadata.sellingPrice == "0") "Free" else "$${metadata.sellingPrice}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (!metadata.restrictedAge.isNullOrEmpty()) {
                                    Text(
                                        text = "•  ${metadata.restrictedAge}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = metadata.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Notice if error on CDN URL
                    if (state.inspectError != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = state.inspectError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // Quick Specs Chips
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = {},
                            label = { Text("v${metadata.version} (${metadata.versionCode})") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Numbers, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )

                        AssistChip(
                            onClick = {},
                            label = { Text(metadata.formattedSize) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )

                        if (metadata.targetSdkVersion.isNotEmpty()) {
                            AssistChip(
                                onClick = {},
                                label = { Text("SDK ${metadata.targetSdkVersion}") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }

                        if (metadata.productId.isNotEmpty()) {
                            AssistChip(
                                onClick = {
                                    copyToClipboard(context, "Product ID", metadata.productId)
                                },
                                label = { Text("ID: ${metadata.productId}") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }

                    // Screenshots Gallery
                    if (metadata.screenShotUrls.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Screenshots",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                metadata.screenShotUrls.forEachIndexed { index, url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Screenshot ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(160.dp)
                                            .height(280.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { fullscreenScreenshotIndex = index }
                                    )
                                }
                            }
                        }
                    }

                    // What's New / Changelog
                    if (!metadata.updateDescription.isNullOrEmpty() || !metadata.lastUpdateDate.isNullOrEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "What's New",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!metadata.lastUpdateDate.isNullOrEmpty()) {
                                    Text(
                                        metadata.lastUpdateDate.replace(";", "-").trimEnd('-'),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = metadata.updateDescription ?: "Bug fixes and performance improvements for a smoother experience.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    // Description
                    if (!metadata.productDescription.isNullOrEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Description",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = metadata.productDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = if (isDescExpanded) Int.MAX_VALUE else 5,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 22.sp
                                    )
                                    if (metadata.productDescription.length > 200) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = if (isDescExpanded) "Show less" else "Show more...",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.clickable { isDescExpanded = !isDescExpanded }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Technical Details (App Specifications)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Technical Details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DetailRow("Package Name", metadata.packageName, copyable = true, context = context)
                                DetailRow("Version", "${metadata.version} (${metadata.versionCode})")
                                DetailRow("File Size", metadata.formattedSize)
                                if (metadata.targetSdkVersion.isNotEmpty()) {
                                    DetailRow("Target SDK", metadata.targetSdkVersion)
                                }
                                if (metadata.compatibleOs.isNotEmpty()) {
                                    DetailRow("Minimum Android OS", metadata.compatibleOs)
                                }
                                if (metadata.productId.isNotEmpty()) {
                                    DetailRow("Product ID", metadata.productId, copyable = true, context = context)
                                }
                                if (!metadata.supportEmail.isNullOrEmpty()) {
                                    DetailRow("Support Email", metadata.supportEmail, copyable = true, context = context)
                                }
                                if (!metadata.developerUrl.isNullOrEmpty()) {
                                    DetailRow("Developer Website", metadata.developerUrl, isLink = true, context = context)
                                }
                                if (!metadata.sellerPrivatePolicy.isNullOrEmpty()) {
                                    DetailRow("Privacy Policy", metadata.sellerPrivatePolicy, isLink = true, context = context)
                                }
                            }
                        }
                    }

                    // Permissions
                    if (metadata.permissions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPermissions = !showPermissions }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Declared Permissions (${metadata.permissions.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = if (showPermissions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showPermissions) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        metadata.permissions.forEach { perm ->
                                            val shortName = perm.substringAfterLast(".")
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                                Text(
                                                    text = shortName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Raw Protocol Fields
                    if (metadata.rawFields.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showRawFields = !showRawFields }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Raw Protocol Fields (${metadata.rawFields.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        imageVector = if (showRawFields) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showRawFields) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        metadata.rawFields.forEach { (k, v) ->
                                            if (v.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = k,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = if (v.length > 35) v.take(32) + "..." else v,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }

    val screenshots = metadata?.screenShotUrls.orEmpty()
    val activeIdx = fullscreenScreenshotIndex
    if (activeIdx != null && screenshots.isNotEmpty()) {
        val pagerState = rememberPagerState(
            initialPage = activeIdx.coerceIn(0, screenshots.lastIndex),
            pageCount = { screenshots.size },
        )
        Dialog(
            onDismissRequest = { fullscreenScreenshotIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    AsyncImage(
                        model = screenshots[page],
                        contentDescription = "Screenshot ${page + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { fullscreenScreenshotIndex = null },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${screenshots.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }

                    IconButton(
                        onClick = { fullscreenScreenshotIndex = null },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    copyable: Boolean = false,
    isLink: Boolean = false,
    context: Context? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = copyable || isLink) {
                if (isLink && context != null) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value)))
                    } catch (_: Exception) {}
                } else if (copyable && context != null) {
                    copyToClipboard(context, label, value)
                }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isLink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
}
