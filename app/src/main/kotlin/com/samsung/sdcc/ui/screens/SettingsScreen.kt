package com.samsung.sdcc.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samsung.sdcc.R
import com.samsung.sdcc.model.OdcConfig
import com.samsung.sdcc.model.OdcEnvironment
import com.samsung.sdcc.ui.components.OneUiButton
import com.samsung.sdcc.ui.components.OneUiButtonStyle
import com.samsung.sdcc.ui.components.OneUiCard
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTypography

private data class DevicePreset(
    val label: String,
    val model: String,
    val csc: String,
    val mcc: String,
    val mnc: String,
    val androidVersion: String,
    val sdkVer: String,
    val oneUiVersion: String,
)

private val DEVICE_PRESETS = listOf(
    DevicePreset("Galaxy S26 Ultra", "SM-S958B", "EUX", "204", "08", "17", "37", "90500"),
    DevicePreset("Galaxy S25 Ultra", "SM-S938B", "EUX", "204", "08", "16", "36", "80000"),
    DevicePreset("Galaxy Z Flip7", "SM-F766B", "EUX", "204", "08", "16", "36", "80000"),
    DevicePreset("Korea (KOO)", "SM-S958N", "KOO", "450", "05", "17", "37", "90500"),
    DevicePreset("US (TMB)", "SM-S958U", "TMB", "310", "260", "17", "37", "90500"),
)

@Composable
fun SettingsScreen(
    currentConfig: OdcConfig,
    onBack: () -> Unit,
    onSave: (OdcConfig) -> Unit,
) {
    BackHandler(onBack = onBack)
    val palette = LocalOneUiPalette.current
    val context = LocalContext.current

    var selectedEnv by remember { mutableStateOf(currentConfig.environment) }
    var host by remember { mutableStateOf(currentConfig.host) }
    var deviceModel by remember { mutableStateOf(currentConfig.deviceModel) }
    var csc by remember { mutableStateOf(currentConfig.csc) }
    var mcc by remember { mutableStateOf(currentConfig.mcc) }
    var mnc by remember { mutableStateOf(currentConfig.mnc) }
    var androidVersion by remember { mutableStateOf(currentConfig.androidVersion) }
    var sdkVer by remember { mutableStateOf(currentConfig.sdkVer) }
    var oneUiVersion by remember { mutableStateOf(currentConfig.oneUiVersion) }
    var abi by remember { mutableStateOf(currentConfig.abi) }
    var predeployed by remember { mutableStateOf(currentConfig.predeployed) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // One UI 9.5 Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_oui_back),
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                )
            }
            Text(
                text = "Settings",
                style = OneUiTypography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
            )
            OneUiButton(
                onClick = {
                    onSave(
                        currentConfig.copy(
                            environment = selectedEnv,
                            host = host.trim().ifEmpty { selectedEnv.host },
                            deviceModel = deviceModel.trim(),
                            csc = csc.trim(),
                            mcc = mcc.trim(),
                            mnc = mnc.trim(),
                            androidVersion = androidVersion.trim(),
                            sdkVer = sdkVer.trim(),
                            oneUiVersion = oneUiVersion.trim(),
                            abi = abi.trim(),
                            predeployed = predeployed,
                        )
                    )
                },
                style = OneUiButtonStyle.ContainedPrimary,
                minHeight = 38.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            ) {
                Text("Apply")
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Store Region
            Text(
                text = "Store Region",
                style = OneUiTypography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            OneUiCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OdcEnvironment.entries.forEach { env ->
                        val isSelected = selectedEnv == env
                        OneUiCard(
                            cornerRadius = 16.dp,
                            containerColor = if (isSelected) palette.accentContainer else palette.surfaceElevated,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onClick = {
                                selectedEnv = env
                                host = env.host
                            },
                        ) {
                            Text(
                                text = env.title,
                                style = OneUiTypography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) palette.accent else palette.textPrimary,
                            )
                            Text(
                                text = env.description,
                                style = OneUiTypography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // 2. Device Profile
            Text(
                text = "Device Profile",
                style = OneUiTypography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            OneUiCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DEVICE_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = deviceModel == preset.model && csc == preset.csc,
                                onClick = {
                                    deviceModel = preset.model
                                    csc = preset.csc
                                    mcc = preset.mcc
                                    mnc = preset.mnc
                                    androidVersion = preset.androidVersion
                                    sdkVer = preset.sdkVer
                                    oneUiVersion = preset.oneUiVersion
                                },
                                label = { Text(preset.label) },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = deviceModel,
                            onValueChange = { deviceModel = it },
                            label = { Text("Model") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = csc,
                            onValueChange = { csc = it },
                            label = { Text("CSC") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mcc,
                            onValueChange = { mcc = it },
                            label = { Text("MCC") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = mnc,
                            onValueChange = { mnc = it },
                            label = { Text("MNC") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = sdkVer,
                            onValueChange = { sdkVer = it },
                            label = { Text("SDK") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
            }

            // 3. Update Channel
            Text(
                text = "Update Channel",
                style = OneUiTypography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            OneUiCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = predeployed == "0",
                        onClick = { predeployed = "0" },
                        label = { Text("Standalone (Latest)") },
                    )
                    FilterChip(
                        selected = predeployed == "1",
                        onClick = { predeployed = "1" },
                        label = { Text("Preloaded Baseline") },
                    )
                }
            }

            // 4. About & Credits
            Text(
                text = "About",
                style = OneUiTypography.labelLarge,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            OneUiCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "GStoreCracked",
                        style = OneUiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Created by DaManMikey",
                        style = OneUiTypography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    OneUiButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/DaDevMikey/GStoreCracked"),
                            )
                            context.startActivity(intent)
                        },
                        style = OneUiButtonStyle.ContainedNeutral,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "GitHub: DaDevMikey/GStoreCracked",
                            color = palette.accent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
