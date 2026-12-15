package com.samsung.sdcc.ui.main

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.samsung.sdcc.model.*
import com.samsung.sdcc.network.OdcApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class UiState(
    val config: OdcConfig = OdcConfig(),
    val selectedTab: Int = 0, // 0: Store, 1: Updates, 2: Search
    val selectedFeedCategory: FeedCategory = FeedCategory.NEW_RELEASES,
    val isConfigDialogOpen: Boolean = false,

    // Discover Feed
    val isLoadingFeed: Boolean = false,
    val feedApps: List<OdcSearchResult> = emptyList(),
    val feedError: String? = null,

    // Updates
    val isCheckingUpdates: Boolean = false,
    val availableUpdates: List<AppUpdateItem> = emptyList(),
    val updateCheckError: String? = null,
    val updateDownloadStates: Map<String, DownloadProgressState> = emptyMap(),

    // Search
    val searchInput: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<OdcSearchResult> = emptyList(),
    val searchError: String? = null,

    // Inspect & Detail
    val packageInput: String = "com.xumingxun.honeysort.app",
    val isLoadingApp: Boolean = false,
    val isGeneratingApkUrl: Boolean = false,
    val appMetadata: OdcAppMetadata? = null,
    val inspectError: String? = null,
    val isDetailViewActive: Boolean = false,
    val detailDownloadProgress: DownloadProgressState = DownloadProgressState(),

    // Discovery
    val isDiscovering: Boolean = false,
    val discoveryResult: OdcDiscoveryResult? = null,
    val discoveryError: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("odc_prefs", Context.MODE_PRIVATE)
    private val apiClient = OdcApiClient()

    private val _state = MutableStateFlow(
        UiState(
            config = loadSavedConfig()
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        // Initial setup on app launch
        loadFeed(FeedCategory.NEW_RELEASES)
        checkForUpdates()
    }

    private fun loadSavedConfig(): OdcConfig {
        val envName = prefs.getString("env_name", OdcEnvironment.PRODUCTION.name) ?: OdcEnvironment.PRODUCTION.name
        val env = try {
            OdcEnvironment.valueOf(envName)
        } catch (_: Exception) {
            OdcEnvironment.PRODUCTION
        }

        return OdcConfig(
            environment = env,
            host = prefs.getString("host", env.host) ?: env.host,
            deviceModel = prefs.getString("device_model", "SM-S958B") ?: "SM-S958B",
            csc = prefs.getString("csc", "EUX") ?: "EUX",
            mcc = prefs.getString("mcc", "204") ?: "204",
            mnc = prefs.getString("mnc", "08") ?: "08",
            androidVersion = prefs.getString("android_version", "17") ?: "17",
            sdkVer = prefs.getString("sdk_ver", "37") ?: "37",
            oneUiVersion = prefs.getString("one_ui_version", "90500") ?: "90500",
            abi = prefs.getString("abi", "arm64-v8a") ?: "arm64-v8a",
            predeployed = prefs.getString("predeployed", "0") ?: "0"
        )
    }

    private fun saveConfig(config: OdcConfig) {
        prefs.edit()
            .putString("env_name", config.environment.name)
            .putString("host", config.host)
            .putString("device_model", config.deviceModel)
            .putString("csc", config.csc)
            .putString("mcc", config.mcc)
            .putString("mnc", config.mnc)
            .putString("android_version", config.androidVersion)
            .putString("sdk_ver", config.sdkVer)
            .putString("one_ui_version", config.oneUiVersion)
            .putString("abi", config.abi)
            .putString("predeployed", config.predeployed)
            .apply()
    }

    fun togglePredeployed() {
        val current = _state.value.config
        val nextPredeployed = if (current.predeployed == "0") "1" else "0"
        val updated = current.copy(predeployed = nextPredeployed)
        updateConfig(updated)
    }

    fun setDeviceModelPreset(model: String) {
        val current = _state.value.config
        val updated = current.copy(deviceModel = model)
        updateConfig(updated)
    }

    fun setSelectedTab(tab: Int) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun setConfigDialogOpen(isOpen: Boolean) {
        _state.update { it.copy(isConfigDialogOpen = isOpen) }
    }

    fun switchEnvironment(env: OdcEnvironment) {
        val updated = _state.value.config.copy(
            environment = env,
            host = env.host
        )
        saveConfig(updated)
        _state.update {
            it.copy(
                config = updated,
                isConfigDialogOpen = false
            )
        }
        loadFeed(_state.value.selectedFeedCategory)
        checkForUpdates()
    }

    fun updateConfig(config: OdcConfig) {
        saveConfig(config)
        _state.update { it.copy(config = config, isConfigDialogOpen = false) }
        loadFeed(_state.value.selectedFeedCategory)
        checkForUpdates()
    }

    fun setPackageInput(input: String) {
        _state.update { it.copy(packageInput = input) }
    }

    fun setSearchInput(input: String) {
        _state.update { it.copy(searchInput = input) }
    }

    fun closeDetailView() {
        _state.update { it.copy(isDetailViewActive = false) }
    }

    fun loadFeed(category: FeedCategory) {
        _state.update {
            it.copy(
                selectedFeedCategory = category,
                isLoadingFeed = true,
                feedError = null
            )
        }

        viewModelScope.launch {
            try {
                val config = _state.value.config
                val results = when (category) {
                    FeedCategory.NEW_RELEASES -> apiClient.getNewProductList(config, 1, 30)
                    FeedCategory.TOP_FREE -> apiClient.getFreeProductList(config, 1, 30)
                }

                _state.update {
                    it.copy(
                        isLoadingFeed = false,
                        feedApps = results,
                        feedError = if (results.isEmpty()) "No apps found in category ${category.label}" else null
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingFeed = false,
                        feedError = e.message ?: "Failed to load ${category.label} catalog"
                    )
                }
            }
        }
    }

    fun checkForUpdates() {
        _state.update {
            it.copy(
                isCheckingUpdates = true,
                updateCheckError = null
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val pm = app.packageManager
            val targetPackages = mutableListOf<String>()

            // Always check core Samsung & Good Lock packages
            val priorityPackages = listOf(
                "com.samsung.android.app.find",
                "com.samsung.android.goodlock",
                "com.samsung.android.soundassistant",
                "com.sec.android.app.camera",
                "com.sec.android.gallery3d",
                "com.samsung.android.oneconnect",
                "com.sec.android.app.samsungapps",
                "com.samsung.android.app.sharelive",
                "com.samsung.android.themedesigner",
                "com.samsung.android.keyscafe",
                "com.samsung.android.app.dressroom",
                "com.samsung.android.app.routines",
                "com.samsung.android.app.spage"
            )

            val installedPkgs = pm.getInstalledPackages(0)
            val installedMap = installedPkgs.associate { it.packageName to it }

            for (pkg in priorityPackages) {
                if (installedMap.containsKey(pkg)) {
                    targetPackages.add(pkg)
                }
            }

            // Also include other installed Samsung packages (up to 15 apps total for speed)
            for (p in installedPkgs) {
                if (targetPackages.size >= 15) break
                val name = p.packageName
                if ((name.startsWith("com.samsung.") || name.startsWith("com.sec.")) && !targetPackages.contains(name)) {
                    targetPackages.add(name)
                }
            }

            val updatesFound = mutableListOf<AppUpdateItem>()
            val config = _state.value.config

            for (pkg in targetPackages) {
                val pInfo = installedMap[pkg] ?: continue
                val currentVersion = pInfo.versionName ?: "1.0.0"
                val currentVersionCode = PackageInfoCompat.getLongVersionCode(pInfo)

                try {
                    val meta = apiClient.fetchAppMetadataResilient(config, pkg)
                    val hasUpdate = isNewerVersion(currentVersion, meta.version, currentVersionCode, meta.versionCode)
                    if (hasUpdate) {
                        updatesFound.add(
                            AppUpdateItem(
                                packageName = pkg,
                                productName = meta.productName,
                                iconUrl = meta.productImgUrl,
                                currentVersion = currentVersion,
                                currentVersionCode = currentVersionCode,
                                latestVersion = meta.version,
                                latestVersionCode = meta.versionCode,
                                changelog = meta.updateDescription,
                                realContentsSize = meta.realContentsSize,
                                productId = meta.productId
                            )
                        )
                    }
                } catch (_: Exception) {
                    // Skip apps that aren't on the current ODC server
                }
            }

            withContext(Dispatchers.Main) {
                _state.update {
                    it.copy(
                        isCheckingUpdates = false,
                        availableUpdates = updatesFound,
                        updateCheckError = if (updatesFound.isEmpty()) "All Samsung apps are up to date." else null
                    )
                }
            }
        }
    }

    private fun isNewerVersion(currentVer: String, latestVer: String, currentCode: Long, latestCode: Long): Boolean {
        if (latestCode > 0 && currentCode > 0) {
            return latestCode > currentCode
        }
        val curParts = currentVer.split(".").mapNotNull { p -> p.filter { it.isDigit() }.toLongOrNull() }
        val newParts = latestVer.split(".").mapNotNull { p -> p.filter { it.isDigit() }.toLongOrNull() }
        val maxLen = maxOf(curParts.size, newParts.size)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0L }
            val n = newParts.getOrElse(i) { 0L }
            if (n > c) return true
            if (n < c) return false
        }
        return false
    }

    fun openProductDetail(item: OdcSearchResult) {
        _state.update {
            it.copy(
                packageInput = item.packageName,
                isDetailViewActive = true,
                detailDownloadProgress = DownloadProgressState()
            )
        }
        queryApp(packageName = item.packageName, productId = item.productId)
    }

    fun openProductDetailFromUpdate(update: AppUpdateItem) {
        _state.update {
            it.copy(
                packageInput = update.packageName,
                isDetailViewActive = true,
                detailDownloadProgress = DownloadProgressState()
            )
        }
        queryApp(packageName = update.packageName, productId = update.productId)
    }

    fun queryApp(packageName: String? = null, productId: String? = null) {
        val rawPkg = (packageName ?: _state.value.packageInput).trim()
        if (rawPkg.isEmpty()) return
        val targetPkg = when (rawPkg) {
            "com.samsung.android.app.share",
            "com.samsung.android.share" -> "com.samsung.android.app.sharelive"
            else -> rawPkg
        }

        _state.update {
            it.copy(
                packageInput = targetPkg,
                isLoadingApp = true,
                inspectError = null,
                detailDownloadProgress = DownloadProgressState()
            )
        }

        viewModelScope.launch {
            try {
                val config = _state.value.config
                val metadata = apiClient.fetchAppMetadataResilient(config, targetPkg, productId)

                val app = getApplication<Application>()
                val destDir = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: app.cacheDir
                val destFile = File(destDir, "${metadata.packageName}_v${metadata.version}.apk")
                val isDownloaded = destFile.exists() && destFile.length() > 0

                _state.update {
                    it.copy(
                        isLoadingApp = false,
                        appMetadata = metadata,
                        inspectError = null,
                        detailDownloadProgress = if (isDownloaded) {
                            DownloadProgressState(
                                isDownloading = false,
                                progress = 1f,
                                bytesDownloaded = destFile.length(),
                                totalBytes = destFile.length(),
                                downloadedFilePath = destFile.absolutePath,
                                isCompleted = true
                            )
                        } else {
                            DownloadProgressState()
                        }
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingApp = false,
                        inspectError = e.message ?: "Failed to fetch app metadata"
                    )
                }
            }
        }
    }

    fun generateApkDownloadUri() {
        val current = _state.value.appMetadata ?: return
        if (current.productId.isEmpty()) return

        _state.update { it.copy(isGeneratingApkUrl = true, inspectError = null) }

        viewModelScope.launch {
            try {
                val baseConfig = _state.value.config
                val effectiveConfig = if (!current.resolvedHost.isNullOrBlank()) {
                    baseConfig.copy(
                        environment = OdcEnvironment.fromHost(current.resolvedHost),
                        host = current.resolvedHost,
                        deviceModel = current.resolvedDeviceModel ?: baseConfig.deviceModel,
                        mcc = current.resolvedMcc ?: baseConfig.mcc,
                        mnc = current.resolvedMnc ?: baseConfig.mnc,
                        csc = current.resolvedCsc ?: baseConfig.csc
                    )
                } else {
                    baseConfig
                }
                val downloadInfo = apiClient.getApkDownloadUri(
                    config = effectiveConfig,
                    packageName = current.packageName,
                    productId = current.productId,
                    signId = current.signature,
                    versionCode = current.versionCode
                )

                val app = getApplication<Application>()
                val destDir = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: app.cacheDir
                val destFile = File(destDir, "${current.packageName}_v${current.version}.apk")
                val isDownloaded = destFile.exists() && destFile.length() > 0

                _state.update { state ->
                    val updatedMeta = state.appMetadata?.copy(
                        downloadUri = downloadInfo.downloadUri,
                        downloadSize = downloadInfo.contentsSize,
                        binaryArch = downloadInfo.binaryArch
                    )
                    state.copy(
                        isGeneratingApkUrl = false,
                        appMetadata = updatedMeta,
                        inspectError = null,
                        detailDownloadProgress = if (isDownloaded) {
                            DownloadProgressState(
                                isDownloading = false,
                                progress = 1f,
                                bytesDownloaded = destFile.length(),
                                totalBytes = destFile.length(),
                                downloadedFilePath = destFile.absolutePath,
                                isCompleted = true
                            )
                        } else {
                            state.detailDownloadProgress
                        }
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isGeneratingApkUrl = false,
                        inspectError = e.message ?: "Failed to generate download URI"
                    )
                }
            }
        }
    }

    fun startInAppDownload(url: String, fileName: String, forPackage: String? = null) {
        val app = getApplication<Application>()
        val destDir = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: app.cacheDir
        val destFile = File(destDir, fileName)

        val initialProgress = DownloadProgressState(isDownloading = true, progress = 0f)

        if (forPackage != null) {
            _state.update { s ->
                val map = s.updateDownloadStates.toMutableMap()
                map[forPackage] = initialProgress
                s.copy(updateDownloadStates = map)
            }
        } else {
            _state.update { it.copy(detailDownloadProgress = initialProgress) }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                apiClient.streamDownloadApk(url, destFile) { downloaded, total, progress ->
                    val pState = DownloadProgressState(
                        isDownloading = true,
                        progress = progress,
                        bytesDownloaded = downloaded,
                        totalBytes = total,
                        downloadedFilePath = destFile.absolutePath,
                        isCompleted = false
                    )
                    if (forPackage != null) {
                        _state.update { s ->
                            val map = s.updateDownloadStates.toMutableMap()
                            map[forPackage] = pState
                            s.copy(updateDownloadStates = map)
                        }
                    } else {
                        _state.update { it.copy(detailDownloadProgress = pState) }
                    }
                }

                val completedState = DownloadProgressState(
                    isDownloading = false,
                    progress = 1f,
                    bytesDownloaded = destFile.length(),
                    totalBytes = destFile.length(),
                    downloadedFilePath = destFile.absolutePath,
                    isCompleted = true
                )

                withContext(Dispatchers.Main) {
                    if (forPackage != null) {
                        _state.update { s ->
                            val map = s.updateDownloadStates.toMutableMap()
                            map[forPackage] = completedState
                            s.copy(updateDownloadStates = map)
                        }
                    } else {
                        _state.update { it.copy(detailDownloadProgress = completedState) }
                    }
                    Toast.makeText(app, "Download complete: $fileName", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                val errorState = DownloadProgressState(
                    isDownloading = false,
                    error = e.message ?: "Download failed"
                )
                withContext(Dispatchers.Main) {
                    if (forPackage != null) {
                        _state.update { s ->
                            val map = s.updateDownloadStates.toMutableMap()
                            map[forPackage] = errorState
                            s.copy(updateDownloadStates = map)
                        }
                    } else {
                        _state.update { it.copy(detailDownloadProgress = errorState) }
                    }
                    Toast.makeText(app, "Download error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun installApk(context: Context, filePath: String) {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "APK file not found: $filePath", Toast.LENGTH_SHORT).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                Toast.makeText(context, "Please enable 'Install unknown apps' permission to install the APK", Toast.LENGTH_LONG).show()
                return
            }
        }

        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open installer: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun searchApps(query: String? = null) {
        val targetQuery = (query ?: _state.value.searchInput).trim()
        if (targetQuery.isEmpty()) return

        _state.update {
            it.copy(
                searchInput = targetQuery,
                isSearching = true,
                searchError = null
            )
        }

        viewModelScope.launch {
            try {
                val results = apiClient.searchApps(_state.value.config, targetQuery)
                _state.update {
                    it.copy(
                        isSearching = false,
                        searchResults = results,
                        searchError = if (results.isEmpty()) "No apps found matching \"$targetQuery\"" else null
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isSearching = false,
                        searchError = e.message ?: "Failed to execute search"
                    )
                }
            }
        }
    }

    fun runDiscovery() {
        _state.update { it.copy(isDiscovering = true, discoveryError = null) }

        viewModelScope.launch {
            try {
                val result = apiClient.discoverCountry(_state.value.config)
                _state.update {
                    it.copy(
                        isDiscovering = false,
                        discoveryResult = result,
                        discoveryError = null
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isDiscovering = false,
                        discoveryError = e.message ?: "Discovery failed"
                    )
                }
            }
        }
    }
}
