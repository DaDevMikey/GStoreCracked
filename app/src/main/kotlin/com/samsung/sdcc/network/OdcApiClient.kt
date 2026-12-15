package com.samsung.sdcc.network

import com.samsung.sdcc.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val hostCookies = store.getOrPut(url.host) { mutableListOf() }
        synchronized(hostCookies) {
            for (cookie in cookies) {
                hostCookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                hostCookies.add(cookie)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val hostCookies = store[url.host] ?: return emptyList()
        val now = System.currentTimeMillis()
        synchronized(hostCookies) {
            hostCookies.removeAll { it.expiresAt < now }
            return hostCookies.filter { it.matches(url) }
        }
    }
}

class OdcApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(InMemoryCookieJar())
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    companion object {
        const val ZERO_IMEI = "000000000000000"

        private val DISCOVERY_HOSTS = listOf(
            "hub-odc.samsungapps.com",
            "in-odc.samsungapps.com",
            "kr-odc.samsungapps.com",
            "us-odc.samsungapps.com"
        )

        private data class DeviceProfile(val model: String, val mcc: String, val mnc: String, val csc: String)

        private val DISCOVERY_PROFILES = listOf(
            DeviceProfile("SM-S958B", "450", "05", "KOO"),
            DeviceProfile("SM-S958B", "234", "10", "EUX"),
            DeviceProfile("SM-S958B", "310", "260", "TMB"),
            DeviceProfile("SM-S948B", "450", "05", "KOO"),
            DeviceProfile("SM-S938B", "234", "10", "EUX"),
            DeviceProfile("SM-A346E", "404", "45", "INS")
        )
    }

    private val sessionIdentity: String = generateIdentity()
    private val sessionId: String by lazy { buildSessionId(sessionIdentity) }

    private fun escapeXml(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    private fun generateIdentity(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun buildSessionId(identity: String): String {
        val (hourStr, minute, transaction) = buildTimeAndTransaction(identity)
        return "$transaction$hourStr$minute"
    }

    private fun buildTimeAndTransaction(identity: String): Triple<String, String, String> {
        val now = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.HOUR_OF_DAY, 8)
        }
        val year = now.get(Calendar.YEAR)
        val month = "%02d".format(now.get(Calendar.MONTH) + 1)
        val day = "%02d".format(now.get(Calendar.DAY_OF_MONTH))
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val hourStr = "$year$month$day$hour"

        val sha256 = MessageDigest.getInstance("SHA-256")
        val digest = sha256.digest("$identity${hourStr}GalaxyApps".toByteArray(Charsets.UTF_8))
        val digestHex = digest.joinToString("") { "%02x".format(it) }
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val transaction = "$dayNum${digestHex.substring(0, 7)}"
        return Triple(hourStr, minute, transaction)
    }

    private fun generateEnvelope(
        method: String,
        reqId: String,
        params: Map<String, String>,
        config: OdcConfig,
        identity: String,
        overrideStoreEnv: String? = null
    ): Pair<String, String> {
        val (_, _, transaction) = buildTimeAndTransaction(identity)
        val systemId = System.currentTimeMillis().toString()
        val language = if (config.isChina) "zh_CN" else "EN"

        val paramXml = params.entries.joinToString("\n") { (k, v) ->
            "    <param name=\"${escapeXml(k)}\">${escapeXml(v)}</param>"
        }

        val sdkInt = config.sdkVer.toIntOrNull() ?: 37
        val safeSdkVer = if (sdkInt > 37) "37" else sdkInt.toString()
        val escapedModel = escapeXml(config.deviceModel)
        val storeFilter = "themeDeviceModel=${escapedModel}_TM||OTFVersion=8000000||gearDeviceModel=${escapedModel}_SM-R800||gOSVersion=4.0.0"

        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<SamsungProtocol networkType="0" version2="0" lang="${escapeXml(language)}" openApiVersion="${escapeXml(safeSdkVer)}" deviceModel="$escapedModel" deviceMakerName="samsung" deviceMakerType="0" mcc="${escapeXml(config.mcc)}" mnc="${escapeXml(config.mnc)}" csc="${escapeXml(config.csc)}" odcVersion="6.6.18.22" storeFilter="$storeFilter" supportFeature="" version="7.8" filter="1" odcType="01" storeMode="0" cacheVersion="1" systemId="${escapeXml(systemId)}" sessionId="${escapeXml(sessionId)}" logId="${escapeXml(identity)}" deviceFeature="locale=${escapeXml(language)}||abi32=armeabi-v7a:armeabi||abi64=${escapeXml(config.abi)}||oneUiVersion=${escapeXml(config.oneUiVersion)}" userMode="0" asaaMode="1">
  <request name="${escapeXml(method)}" id="${escapeXml(reqId)}" numParam="${params.size}" transactionId="${escapeXml(transaction)}">
$paramXml
  </request>
</SamsungProtocol>""".trimIndent()

        return Pair(xml, transaction)
    }

    private suspend fun executeOdcRequest(
        method: String,
        reqId: String,
        params: Map<String, String>,
        config: OdcConfig,
        overrideStoreEnv: String? = null
    ): OdcXmlParser.OdcResponse {
        return executeOdcRequestRaw(method, reqId, params, config, overrideStoreEnv)
    }

    private suspend fun executeOdcRequestRaw(
        method: String,
        reqId: String,
        params: Map<String, String>,
        config: OdcConfig,
        overrideStoreEnv: String? = null
    ): OdcXmlParser.OdcResponse = withContext(Dispatchers.IO) {
        val (payload, _) = generateEnvelope(method, reqId, params, config, sessionIdentity, overrideStoreEnv)

        val url = if (config.baseUrl.contains("?")) {
            "${config.baseUrl}&reqId=$reqId&ot=01&ct=B"
        } else {
            "${config.baseUrl}?reqId=$reqId&ot=01&ct=B"
        }

        val contentType = "application/xml; charset=UTF-8"
        val acceptHeader = "text/xml"
        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", contentType)
            .addHeader("Accept", acceptHeader)
            .addHeader(
                "User-Agent",
                "Dalvik/2.1.0 (Linux; U; Android ${config.androidVersion}; ${config.deviceModel} Build/AP3A.240905.015)"
            )
            .post(payload.toRequestBody(contentType.toMediaType()))
            .build()

        val responseBody = client.newCall(request).execute().use { response ->
            val bodyText = response.body?.string()
            if (!response.isSuccessful) {
                val detail = bodyText?.takeIf { it.isNotBlank() } ?: response.message
                throw IllegalStateException("HTTP ${response.code}: $detail")
            }
            bodyText ?: throw IllegalStateException("Empty response body from $url (HTTP ${response.code})")
        }

        val parsed = OdcXmlParser.parse(responseBody)
        if (!parsed.isSuccess) {
            val msg = if (parsed.errorString.isNotEmpty()) parsed.errorString else "Error code: ${parsed.errorCode}"
            throw IllegalStateException("ODC Rejected ($method reqId=$reqId): $msg")
        }
        parsed
    }

    suspend fun discoverCountry(config: OdcConfig): OdcDiscoveryResult {
        val params = mapOf(
            "whoAmI" to "odc",
            "mcc" to config.mcc,
            "latestCountryCode" to config.mcc,
            "accountCountry" to "",
            "accountMcc" to ""
        )
        val response = executeOdcRequest("countrySearchEx", "2300", params, config)
        val v = response.singleValues
        return OdcDiscoveryResult(
            countryUrl = v["countryURL"] ?: "",
            countryExtUrl = v["countryExtURL"] ?: "",
            mcc = v["MCC"] ?: config.mcc,
            countryCode = v["countryCode"] ?: "",
            currencyUnit = v["currencyUnit"] ?: "",
            cpi = v["cpi"] ?: "",
            rawFields = v
        )
    }

    suspend fun productBasicInfo(
        config: OdcConfig,
        packageName: String
    ): List<Map<String, String>> {
        val params = linkedMapOf(
            "GUID" to packageName,
            "status" to "0"
        )
        val response = executeOdcRequest("productBasicInfo", "2353", params, config, overrideStoreEnv = "")
        return response.lists
    }

    private data class DiscoveredCandidate(
        val fields: Map<String, String>,
        val host: String,
        val profile: DeviceProfile
    )

    private suspend fun discoverNewestAcrossShards(
        baseConfig: OdcConfig,
        packageName: String
    ): List<DiscoveredCandidate> = coroutineScope {
        val userProfile = DeviceProfile(baseConfig.deviceModel, baseConfig.mcc, baseConfig.mnc, baseConfig.csc)
        val profiles = (listOf(userProfile) + DISCOVERY_PROFILES).distinct()
        val hosts = (listOf(baseConfig.odcHost) + DISCOVERY_HOSTS).distinct()

        val deferred = hosts.flatMap { host ->
            profiles.map { profile ->
                async(Dispatchers.IO) {
                    try {
                        val shardConfig = baseConfig.copy(
                            environment = OdcEnvironment.fromHost(host),
                            host = host,
                            deviceModel = profile.model,
                            mcc = profile.mcc,
                            mnc = profile.mnc,
                            csc = profile.csc
                        )
                        productBasicInfo(shardConfig, packageName)
                            .filter { !it["productID"].isNullOrBlank() }
                            .map { DiscoveredCandidate(it, host, profile) }
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }
        }

        val all = deferred.awaitAll().flatten()
        val deduped = linkedMapOf<Pair<String, String>, DiscoveredCandidate>()
        for (c in all) {
            val pid = c.fields["productID"] ?: continue
            val vc = c.fields["versionCode"] ?: "0"
            deduped.putIfAbsent(pid to vc, c)
        }
        deduped.values.sortedByDescending { it.fields["versionCode"]?.toLongOrNull() ?: 0L }
    }

    suspend fun getDownloadInfo(
        config: OdcConfig,
        packageName: String,
        productId: String? = null,
        overrideStoreEnv: String? = null
    ): OdcAppMetadata {
        val params = linkedMapOf(
            "mode" to "directDownload",
            "guid" to packageName,
            "productID" to (productId ?: ""),
            "imei" to ZERO_IMEI,
            "autoUpdateYN" to "N",
            "predeployed" to config.predeployed,
            "lkAppIncludedYN" to "Y",
            "unifiedPaymentYN" to "N",
            "versionCode" to "0",
            "signID" to ""
        )

        val response = executeOdcRequest("getDownloadInfo", "2298", params, config, overrideStoreEnv)
        val v = response.singleValues

        val parsedProductId = v["productID"] ?: productId ?: ""
        val permissionsRaw = v["permission"] ?: ""
        val permissions = if (permissionsRaw.isNotEmpty()) {
            permissionsRaw.split("||").filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        return OdcAppMetadata(
            packageName = v["GUID"] ?: packageName,
            productId = parsedProductId,
            productName = v["productName"] ?: packageName,
            productImgUrl = v["productImgUrl"],
            version = v["version"] ?: "",
            versionCode = v["versionCode"]?.toLongOrNull() ?: 0L,
            realContentsSize = v["realContentsSize"]?.toLongOrNull() ?: 0L,
            sellerName = v["sellerName"] ?: "Samsung Electronics Co.,Ltd.",
            targetSdkVersion = v["tgtSDKVersion"] ?: "",
            compatibleOs = v["compatibleOS"] ?: "",
            permissions = permissions,
            signature = v["signature"] ?: "",
            installableYN = v["installableYN"] ?: "Y",
            needToLogin = v["needToLogin"] ?: "0",
            sellingPrice = v["sellingPrice"] ?: "0.00",
            rawFields = v
        )
    }

    suspend fun getProductDetailExMain(
        config: OdcConfig,
        packageName: String,
        productId: String? = null,
        overrideStoreEnv: String? = null
    ): OdcAppMetadata {
        val identity = generateIdentity()
        val params = mapOf(
            "GUID" to packageName,
            "productID" to (productId ?: ""),
            "productImgWidth" to "135",
            "productImgHeight" to "135",
            "lkAppIncludedYN" to "Y",
            "predeployed" to config.predeployed,
            "imei" to identity,
            "stduk" to identity,
            "extuk" to identity,
            "triggeredFrom" to "detail"
        )

        val response = executeOdcRequest("guidProductDetailExMain", "2290", params, config, overrideStoreEnv)
        val v = response.singleValues

        val parsedProductId = v["productID"] ?: productId ?: ""
        val permissionsRaw = v["permission"] ?: ""
        val permissions = if (permissionsRaw.isNotEmpty()) {
            permissionsRaw.split("||").filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        return OdcAppMetadata(
            packageName = v["GUID"] ?: packageName,
            productId = parsedProductId,
            productName = v["productName"] ?: packageName,
            productImgUrl = v["productImgUrl"],
            version = v["version"] ?: "",
            versionCode = v["versionCode"]?.toLongOrNull() ?: 0L,
            realContentsSize = v["realContentsSize"]?.toLongOrNull() ?: 0L,
            sellerName = v["sellerName"] ?: "Samsung Electronics Co.,Ltd.",
            targetSdkVersion = v["tgtSDKVersion"] ?: "",
            compatibleOs = v["compatibleOS"] ?: "",
            permissions = permissions,
            signature = v["signature"] ?: "",
            installableYN = v["installableYN"] ?: "Y",
            needToLogin = v["needToLogin"] ?: "0",
            sellingPrice = v["sellingPrice"] ?: "0.00",
            rawFields = v
        )
    }

    suspend fun getProductOverview(
        config: OdcConfig,
        packageName: String,
        productId: String,
        overrideStoreEnv: String? = null
    ): Map<String, String> {
        return try {
            val identity = generateIdentity()
            val params = mapOf(
                "GUID" to packageName,
                "productID" to productId,
                "screenImgWidth" to "1080",
                "screenImgHeight" to "1920",
                "stduk" to identity,
                "extuk" to identity,
                "runestoneYn" to "N",
                "userAge" to ""
            )
            val response = executeOdcRequest(
                "guidProductDetailExOverview",
                "2291",
                params,
                config,
                overrideStoreEnv = overrideStoreEnv ?: ""
            )
            response.singleValues
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private suspend fun fetchViaHubShards(
        config: OdcConfig,
        effectivePkg: String
    ): OdcAppMetadata? {
        val candidates = discoverNewestAcrossShards(config, effectivePkg)
        for (c in candidates) {
            val pid = c.fields["productID"] ?: continue
            val candBase = config.copy(
                environment = OdcEnvironment.fromHost(c.host),
                host = c.host,
                deviceModel = c.profile.model,
                mcc = c.profile.mcc,
                mnc = c.profile.mnc,
                csc = c.profile.csc
            )
            val predepTries = listOf(config.predeployed, "1", "0").distinct()
            for (predep in predepTries) {
                try {
                    val candConfig = candBase.copy(predeployed = predep)
                    val meta = getDownloadInfo(candConfig, effectivePkg, pid, overrideStoreEnv = "")
                    return meta.copy(
                        resolvedHost = c.host,
                        resolvedDeviceModel = c.profile.model,
                        resolvedMcc = c.profile.mcc,
                        resolvedMnc = c.profile.mnc,
                        resolvedCsc = c.profile.csc
                    )
                } catch (_: Exception) {
                    // Try next predeployed mode or next candidate
                }
            }
        }
        return null
    }

    suspend fun fetchAppMetadataResilient(
        config: OdcConfig,
        packageName: String,
        productId: String? = null
    ): OdcAppMetadata {
        val effectivePkg = when (packageName.trim()) {
            "com.samsung.android.app.share",
            "com.samsung.android.share" -> "com.samsung.android.app.sharelive"
            else -> packageName.trim()
        }
        val targetPid = productId?.trim() ?: ""

        var baseMeta: OdcAppMetadata? = null
        var lastException: Exception? = null

        // 0. Use multi-host x multi-profile productBasicInfo (2353) first
        baseMeta = fetchViaHubShards(config, effectivePkg)

        // 1. Primary lookup with configured profile
        if (baseMeta == null) {
            try {
                baseMeta = getDownloadInfo(config, effectivePkg, targetPid)
            } catch (e: Exception) {
                lastException = e
            }
        }

        // 2. If productId was passed from search and failed, retry with empty productId (lookup by GUID)
        if (baseMeta == null && targetPid.isNotEmpty()) {
            try {
                baseMeta = getDownloadInfo(config, effectivePkg, "")
            } catch (e: Exception) {
                lastException = e
            }
        }

        // 3. Try legacy guidProductDetailExMain (2290)
        if (baseMeta == null) {
            try {
                baseMeta = getProductDetailExMain(config, effectivePkg, targetPid)
            } catch (e: Exception) {
                lastException = e
            }
        }

        val resolvedPid = baseMeta?.productId?.ifEmpty { targetPid } ?: targetPid
        val overview = if (resolvedPid.isNotEmpty()) {
            getProductOverview(config, effectivePkg, resolvedPid)
        } else {
            emptyMap()
        }

        val rawScreenshots = overview["screenShotImgURL"]
        val screenshotList = buildScreenshotUrls(
            rawUrl = rawScreenshots,
            rawIndices = overview["screenShotIndex"],
            rawCount = overview["screenShotCount"]
        )

        if (baseMeta != null) {
            return baseMeta.copy(
                packageName = effectivePkg,
                lastUpdateDate = overview["lastUpdateDate"] ?: baseMeta.lastUpdateDate,
                updateDescription = overview["updateDescription"] ?: baseMeta.updateDescription,
                productDescription = overview["productDescription"],
                screenShotImgURL = rawScreenshots,
                screenShotUrls = screenshotList,
                restrictedAge = overview["restrictedAge"] ?: baseMeta.rawFields["restrictedAge"],
                supportEmail = overview["supportEmail"],
                developerUrl = overview["developerUrl"],
                sellerPrivatePolicy = overview["sellerPrivatePolicy"],
                categoryName = overview["categoryName"] ?: baseMeta.rawFields["contentType"]
            )
        }

        if (overview.isNotEmpty()) {
            val size = overview["realContentsSize"]?.toLongOrNull() ?: 0L
            val ver = overview["version"] ?: "1.0.0"
            val seller = overview["sellerName"] ?: "Samsung Electronics Co., Ltd."
            return OdcAppMetadata(
                packageName = effectivePkg,
                productId = resolvedPid,
                productName = effectivePkg,
                productImgUrl = screenshotList.firstOrNull(),
                version = ver,
                versionCode = 1L,
                realContentsSize = size,
                sellerName = seller,
                targetSdkVersion = "35",
                compatibleOs = "24",
                permissions = emptyList(),
                signature = "",
                installableYN = "Y",
                needToLogin = "0",
                sellingPrice = "0.00",
                rawFields = overview,
                lastUpdateDate = overview["lastUpdateDate"],
                updateDescription = overview["updateDescription"],
                productDescription = overview["productDescription"],
                screenShotImgURL = rawScreenshots,
                screenShotUrls = screenshotList,
                restrictedAge = overview["restrictedAge"],
                supportEmail = overview["supportEmail"],
                developerUrl = overview["developerUrl"],
                sellerPrivatePolicy = overview["sellerPrivatePolicy"]
            )
        }

        throw lastException ?: IllegalStateException("Failed to inspect $effectivePkg (ODC Server rejected)")
    }

    private suspend fun executeDownloadEx(
        config: OdcConfig,
        effectivePkg: String,
        productId: String,
        signId: String,
        versionCode: Long,
        predeployed: String
    ): OdcDownloadInfo? {
        val plainPid = productId.removePrefix("_")
        val pidCandidates = if (productId.startsWith("_")) {
            listOf(productId, plainPid)
        } else {
            listOf("_$plainPid", plainPid)
        }.distinct()

        for (upid in pidCandidates) {
            try {
                val params = linkedMapOf(
                    "GUID" to effectivePkg,
                    "productID" to upid,
                    "imei" to ZERO_IMEI,
                    "dowloadType" to "new",
                    "predeployed" to predeployed,
                    "userID" to "",
                    "signID" to signId,
                    "versionCode" to versionCode.toString(),
                    "downloadFlag" to "1",
                    "contentType" to "application"
                )
                val response = executeOdcRequest("downloadEx", "2303", params, config, overrideStoreEnv = "")
                val v = response.singleValues
                val downloadUri = v["downLoadURI"] ?: v["downloadURI"]
                if (!downloadUri.isNullOrEmpty()) {
                    return OdcDownloadInfo(
                        downloadUri = downloadUri,
                        contentsSize = v["contentsSize"]?.toLongOrNull() ?: 0L,
                        productId = v["productID"] ?: upid,
                        productName = v["productName"] ?: "",
                        version = v["version"] ?: "",
                        versionCode = v["versionCode"]?.toLongOrNull() ?: versionCode,
                        binaryArch = v["binaryArch"] ?: "universal",
                        vOrderId = v["vOrderID"] ?: "",
                        rawFields = v
                    )
                }
            } catch (_: Exception) {
                // Try next productID format
            }
        }
        return null
    }

    suspend fun getApkDownloadUri(
        config: OdcConfig,
        packageName: String,
        productId: String,
        signId: String = "",
        versionCode: Long = 0L
    ): OdcDownloadInfo {
        val effectivePkg = when (packageName.trim()) {
            "com.samsung.android.app.share",
            "com.samsung.android.share" -> "com.samsung.android.app.sharelive"
            else -> packageName.trim()
        }

        // 1. Ensure we have a valid signature + versionCode from getDownloadInfo (2298)
        var activeSig = signId
        var activeVc = versionCode
        var activeConfig = config
        var activePid = productId

        if (activeSig.isBlank() || activeVc <= 0L) {
            val freshMeta = try {
                getDownloadInfo(config, effectivePkg, productId.removePrefix("_"))
            } catch (_: Exception) {
                fetchViaHubShards(config, effectivePkg)
            }
            if (freshMeta != null) {
                activeSig = freshMeta.signature
                activeVc = freshMeta.versionCode
                activePid = freshMeta.productId.ifBlank { productId }
                if (!freshMeta.resolvedHost.isNullOrBlank()) {
                    activeConfig = activeConfig.copy(
                        environment = OdcEnvironment.fromHost(freshMeta.resolvedHost),
                        host = freshMeta.resolvedHost,
                        deviceModel = freshMeta.resolvedDeviceModel ?: activeConfig.deviceModel,
                        mcc = freshMeta.resolvedMcc ?: activeConfig.mcc,
                        mnc = freshMeta.resolvedMnc ?: activeConfig.mnc,
                        csc = freshMeta.resolvedCsc ?: activeConfig.csc
                    )
                }
            }
        }

        // 2. Primary working path: downloadEx (2303) with leading '_' productID and 682-char signID
        if (activeSig.isNotBlank() && activeVc > 0L) {
            for (predep in listOf(activeConfig.predeployed, "1", "0").distinct()) {
                val dl = executeDownloadEx(activeConfig, effectivePkg, activePid, activeSig, activeVc, predep)
                if (dl != null) return dl
            }
        }

        // 3. Fallback to legacy downloadEx2 (2311)
        val identity = generateIdentity()
        val params = mapOf(
            "GUID" to effectivePkg,
            "productID" to productId,
            "imei" to identity,
            "extuk" to identity,
            "stduk" to identity,
            "autoUpdateYN" to "N",
            "predeployed" to activeConfig.predeployed,
            "resumeYN" to "N",
            "dowloadType" to "new",
            "deepLinkSource" to "N"
        )

        val response = executeOdcRequest("downloadEx2", "2311", params, activeConfig)
        val v = response.singleValues

        val downloadUri = v["downLoadURI"]
            ?: throw IllegalStateException("downLoadURI not found in response.")

        return OdcDownloadInfo(
            downloadUri = downloadUri,
            contentsSize = v["contentsSize"]?.toLongOrNull() ?: 0L,
            productId = v["productID"] ?: productId,
            productName = v["productName"] ?: "",
            version = v["version"] ?: "",
            versionCode = v["versionCode"]?.toLongOrNull() ?: 0L,
            binaryArch = v["binaryArch"] ?: "universal",
            vOrderId = v["vOrderID"] ?: "",
            rawFields = v
        )
    }

    suspend fun searchApps(config: OdcConfig, query: String): List<OdcSearchResult> {
        val identity = generateIdentity()
        val params = mapOf(
            "keyword" to query.trim(),
            "imgWidth" to "135",
            "imgHeight" to "135",
            "alignOrder" to "bestMatch",
            "startNum" to "1",
            "endNum" to "25",
            "contentType" to "all",
            "storeContentType" to "Apps",
            "status" to "0",
            "qlDomainCode" to "sa",
            "qlDeviceType" to "phone",
            "qlInputMethod" to "",
            "imei" to identity,
            "stduk" to identity,
            "extuk" to identity,
            "runestoneYn" to "N"
        )

        val response = executeOdcRequest("searchProductListEx2Notc", "2040", params, config)
        return response.lists.mapNotNull { item ->
            val pkg = item["GUID"] ?: return@mapNotNull null
            val name = item["productName"] ?: pkg
            val seller = item["sellerName"] ?: "Samsung Electronics"
            val icon = item["productImgUrl"]
            val prodId = item["productID"]
            OdcSearchResult(
                packageName = pkg,
                productName = name,
                sellerName = seller,
                iconUrl = icon,
                productId = prodId,
                version = item["version"],
                realContentsSize = item["realContentsSize"]?.toLongOrNull()
            )
        }
    }

    suspend fun getNewProductList(config: OdcConfig, startNum: Int = 1, endNum: Int = 30): List<OdcSearchResult> {
        val params = mapOf(
            "startNum" to startNum.toString(),
            "endNum" to endNum.toString(),
            "imgWidth" to "135",
            "imgHeight" to "135",
            "contentType" to "all"
        )

        val response = executeOdcRequest("newProductList2Notc", "2033", params, config)
        return response.lists.mapNotNull { item ->
            val pkg = item["GUID"] ?: return@mapNotNull null
            val name = item["productName"] ?: pkg
            val seller = item["sellerName"] ?: "Samsung Electronics"
            val icon = item["productImgUrl"]
            val prodId = item["productID"]
            OdcSearchResult(
                packageName = pkg,
                productName = name,
                sellerName = seller,
                iconUrl = icon,
                productId = prodId,
                version = item["version"],
                realContentsSize = item["realContentsSize"]?.toLongOrNull()
            )
        }
    }

    suspend fun getFreeProductList(config: OdcConfig, startNum: Int = 1, endNum: Int = 30): List<OdcSearchResult> {
        val params = mapOf(
            "startNum" to startNum.toString(),
            "endNum" to endNum.toString(),
            "imgWidth" to "135",
            "imgHeight" to "135",
            "contentType" to "all"
        )

        val response = executeOdcRequest("freeProductList2Notc", "2034", params, config)
        return response.lists.mapNotNull { item ->
            val pkg = item["GUID"] ?: return@mapNotNull null
            val name = item["productName"] ?: pkg
            val seller = item["sellerName"] ?: "Samsung Electronics"
            val icon = item["productImgUrl"]
            val prodId = item["productID"]
            OdcSearchResult(
                packageName = pkg,
                productName = name,
                sellerName = seller,
                iconUrl = icon,
                productId = prodId,
                version = item["version"],
                realContentsSize = item["realContentsSize"]?.toLongOrNull()
            )
        }
    }

    private fun buildScreenshotUrls(
        rawUrl: String?,
        rawIndices: String?,
        rawCount: String?
    ): List<String> {
        if (rawUrl.isNullOrBlank()) return emptyList()
        val directList = rawUrl.split("|", ",").map { it.trim() }.filter { it.startsWith("http") }
        if (directList.isEmpty()) return emptyList()
        if (directList.size > 1) return directList

        val baseUrl = directList.first()
        val indices = rawIndices?.split("|", ",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
            .ifEmpty {
                val count = rawCount?.toIntOrNull()?.coerceIn(0, 20) ?: 0
                (1..count).map { it.toString() }
            }

        if (indices.isEmpty()) return directList

        val dotIdx = baseUrl.lastIndexOf('.')
        val slashIdx = baseUrl.lastIndexOf('/')
        if (dotIdx <= slashIdx) return directList

        val prefix = baseUrl.substring(0, dotIdx)
        val ext = baseUrl.substring(dotIdx)
        return indices.map { idx -> "${prefix}_1080_1920_${idx}${ext}" }
    }

    suspend fun streamDownloadApk(
        url: String,
        destinationFile: File,
        onProgress: (bytesDownloaded: Long, totalBytes: Long, progress: Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .addHeader("User-Agent", "Dalvik/2.1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} downloading APK: ${response.message}")
            }
            val body = response.body ?: throw IOException("Empty download body from $url")
            val totalBytes = body.contentLength()

            body.byteStream().use { input ->
                destinationFile.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var bytesCopied = 0L
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        bytesCopied += bytesRead
                        val progress = if (totalBytes > 0) bytesCopied.toFloat() / totalBytes else 0f
                        onProgress(bytesCopied, totalBytes, progress)
                    }
                    output.flush()
                }
            }
        }
    }
}
