package com.samsung.sdcc.model

enum class OdcEnvironment(
    val title: String,
    val host: String,
    val description: String = ""
) {
    PRODUCTION("Global Hub", "hub-odc.samsungapps.com", "Global Galaxy Store Production Hub"),
    NL_DIRECT("Europe (NL)", "nl-odc.samsungapps.com", "European regional endpoint"),
    KR_DIRECT("Korea", "kr-odc.samsungapps.com", "Korean regional endpoint"),
    US_DIRECT("United States", "us-odc.samsungapps.com", "US regional endpoint"),
    IN_DIRECT("India", "in-odc.samsungapps.com", "India regional endpoint");

    companion object {
        fun fromHost(host: String): OdcEnvironment {
            return entries.firstOrNull { it.host.equals(host, ignoreCase = true) } ?: PRODUCTION
        }
    }
}

enum class FeedCategory(val label: String) {
    NEW_RELEASES("New"),
    TOP_FREE("Top Free")
}

data class OdcConfig(
    val environment: OdcEnvironment = OdcEnvironment.PRODUCTION,
    val host: String = OdcEnvironment.PRODUCTION.host,
    val deviceModel: String = "SM-S958B",
    val csc: String = "EUX",
    val mcc: String = "204",
    val mnc: String = "08",
    val androidVersion: String = "17",
    val sdkVer: String = "37",
    val oneUiVersion: String = "90500",
    val abi: String = "arm64-v8a",
    val predeployed: String = "0" // "0" for live standalone update, "1" for preloaded baseline
) {
    val odcHost: String
        get() = host

    val baseUrl: String
        get() = if (odcHost.startsWith("http://") || odcHost.startsWith("https://")) {
            odcHost
        } else {
            "https://$odcHost/ods.as"
        }

    val isChina: Boolean
        get() = csc.equals("CHC", ignoreCase = true) || mcc == "460"

    val formattedOneUi: String
        get() = when (oneUiVersion) {
            "90500" -> "One UI 9.5"
            "90000" -> "One UI 9.0"
            "85000" -> "One UI 8.5"
            "80000" -> "One UI 8.0"
            "70000" -> "One UI 7.0"
            "60100" -> "One UI 6.1"
            "60000" -> "One UI 6.0"
            else -> "One UI $oneUiVersion"
        }
}

data class DownloadProgressState(
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedFilePath: String? = null,
    val isCompleted: Boolean = false,
    val error: String? = null
)

data class AppUpdateItem(
    val packageName: String,
    val productName: String,
    val iconUrl: String?,
    val currentVersion: String,
    val currentVersionCode: Long,
    val latestVersion: String,
    val latestVersionCode: Long,
    val changelog: String?,
    val realContentsSize: Long,
    val productId: String,
    val downloadProgress: DownloadProgressState = DownloadProgressState()
)

data class OdcAppMetadata(
    val packageName: String,
    val productId: String,
    val productName: String,
    val productImgUrl: String?,
    val version: String,
    val versionCode: Long,
    val realContentsSize: Long,
    val sellerName: String,
    val targetSdkVersion: String,
    val compatibleOs: String,
    val permissions: List<String>,
    val signature: String,
    val installableYN: String,
    val needToLogin: String,
    val sellingPrice: String,
    val rawFields: Map<String, String> = emptyMap(),
    val downloadUri: String? = null,
    val downloadSize: Long? = null,
    val binaryArch: String? = null,
    val lastUpdateDate: String? = null,
    val updateDescription: String? = null,
    val productDescription: String? = null,
    val screenShotImgURL: String? = null,
    val screenShotUrls: List<String> = emptyList(),
    val restrictedAge: String? = null,
    val supportEmail: String? = null,
    val developerUrl: String? = null,
    val sellerPrivatePolicy: String? = null,
    val categoryName: String? = null,
    val rating: String = "4.5 ★",
    val resolvedHost: String? = null,
    val resolvedDeviceModel: String? = null,
    val resolvedMcc: String? = null,
    val resolvedMnc: String? = null,
    val resolvedCsc: String? = null
) {
    val formattedSize: String
        get() = formatBytes(realContentsSize)

    val formattedDownloadSize: String
        get() = formatBytes(downloadSize ?: realContentsSize)

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val mb = bytes.toDouble() / (1024 * 1024)
            return if (mb >= 1.0) {
                String.format("%.2f MB", mb)
            } else {
                val kb = bytes.toDouble() / 1024
                String.format("%.1f KB", kb)
            }
        }
    }
}

data class OdcDownloadInfo(
    val downloadUri: String,
    val contentsSize: Long,
    val productId: String,
    val productName: String,
    val version: String,
    val versionCode: Long,
    val binaryArch: String,
    val vOrderId: String,
    val rawFields: Map<String, String> = emptyMap()
)

data class OdcSearchResult(
    val packageName: String,
    val productName: String,
    val sellerName: String,
    val iconUrl: String?,
    val productId: String?,
    val version: String? = null,
    val realContentsSize: Long? = null,
    val category: String? = null
)

data class OdcDiscoveryResult(
    val countryUrl: String,
    val countryExtUrl: String,
    val mcc: String,
    val countryCode: String,
    val currencyUnit: String,
    val cpi: String,
    val rawFields: Map<String, String> = emptyMap()
)
