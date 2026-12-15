# GStoreCracked

**Galaxy Store, without sign-in.**

`GStoreCracked` (`com.gstore.cracked`) is a standalone Android client for browsing, searching, updating, and downloading APKs directly from Samsung's Galaxy Store (ODC) infrastructure—without needing the Galaxy Store app installed or a Samsung Account login.

---

## Features

- **No Sign-In Required**: Queries Samsung's production ODC endpoints anonymously (`asaaMode="1"`, zeroed IMEI) to browse catalogs, inspect metadata, and resolve signed CDN APK download links.
- **Apps Catalog**: Browse **New** (`newProductList2Notc`) and **Top Free** (`freeProductList2Notc`) apps across multiple regional store endpoints.
- **App Updates**: Scans installed Samsung and Good Lock packages on your device and checks for newer versions against the active store region.
- **Search & Exact Package Lookup**:
  - **App Name** mode searches the Galaxy Store catalog by keyword.
  - **Exact Package Name** mode looks up any Android package ID directly (e.g., `com.samsung.android.goodlock`).
- **App Details & Fullscreen Screenshots**: View app icon, developer, version, file size, target SDK, product ID, changelog (*What's New*), description, permissions, raw ODC fields, and a swipeable fullscreen screenshot viewer.
- **In-App APK Downloader & Installer**: Downloads APKs with live progress and launches Android's package installer via `FileProvider`.
- **Configurable Device Profile & Region**: Switch store regions or spoof device model, CSC, MCC, MNC, SDK version, and update channel (`predeployed=0` standalone vs `predeployed=1` preloaded baseline) from the Settings page.
- **One UI 9.5 Design**: Built with Jetpack Compose using Samsung One UI 9.5 light/dark palettes, `OneUiSans` variable typography, rim-bordered 22dp cards, a sweeping circular loading indicator, smooth screen transitions, and a frosted-glass floating bottom navigation bar (`dev.chrisbanes.haze`).

---

## How It Works

`GStoreCracked` communicates directly with Samsung's ODC XML API (`https://<host>/ods.as?reqId=<id>&ot=01&ct=B`) using `SamsungProtocol` request envelopes:

1. **Session & Request Envelope (`OdcApiClient.generateEnvelope`)**
   - Generates a random 8-byte `logId` identity and computes the SHA-256-based `transactionId` and `sessionId` expected by Samsung's ODC gateway.
   - Sends `deviceModel`, `mcc`, `mnc`, `csc`, `openApiVersion` (SDK), `oneUiVersion`, and `abi64` in the protocol header so responses match the selected device profile.

2. **Catalog & Search**
   - `newProductList2Notc` (`reqId=2033`): Fetches the **New** apps feed.
   - `freeProductList2Notc` (`reqId=2034`): Fetches the **Top Free** apps feed.
   - `searchEx` (`reqId=2040`): Searches apps by keyword.

3. **Multi-Shard Discovery & App Metadata**
   - `productBasicInfo` (`reqId=2353`): Queries across production hub and regional shards (`hub-odc`, `in-odc`, `kr-odc`, `us-odc`) and common device profiles to locate the newest available build for a package.
   - `getDownloadInfo` (`reqId=2298`) & `guidProductDetailExMain` (`reqId=2290`): Retrieves version, `versionCode`, file size, permissions, and the `signature` (`signID`) needed to request a binary.
   - `guidProductDetailExOverview` (`reqId=2291`): Fetches descriptions, changelogs, and screenshot templates (`screenShotImgURL`), expanding `screenShotIndex` / `screenShotCount` into `_1080_1920_<index>` CDN image URLs.

4. **APK Download Resolution**
   - Primary path: `downloadEx` (`reqId=2303`) using the resolved `productID` and `signID`.
   - Fallback path: `downloadEx2` (`reqId=2311`) when `signID` is unavailable.
   - Streams the APK from Samsung's CDN (`streamDownloadApk`) into the app's downloads directory and triggers installation via `FileProvider`.

---

## Store Regions & Settings

In **Settings** (gear icon in the top bar), you can configure:

| Setting | Purpose |
| :--- | :--- |
| **Store Region** | Switch between `Global Hub` (`hub-odc.samsungapps.com`), `Europe (NL)` (`nl-odc.samsungapps.com`), `Korea` (`kr-odc.samsungapps.com`), `United States` (`us-odc.samsungapps.com`), and `India` (`in-odc.samsungapps.com`). |
| **Device Profile** | Pick a preset (`Galaxy S26 Ultra`, `Galaxy S25 Ultra`, `Galaxy Z Flip7`, `Korea (KOO)`, `US (TMB)`) or customize `Model`, `CSC`, `MCC`, `MNC`, and `SDK`. |
| **Update Channel** | Toggle between `Standalone (Latest)` (`predeployed=0`) and `Preloaded Baseline` (`predeployed=1`). |

---

## Project Structure

```text
app/src/main/kotlin/com/samsung/sdcc/
├── MainActivity.kt                      # Edge-to-edge activity hosting OneUiTheme
├── model/
│   └── OdcModels.kt                     # OdcEnvironment, OdcConfig, metadata & search models
├── network/
│   ├── OdcApiClient.kt                  # SamsungProtocol XML client, shard discovery & APK downloader
│   └── OdcXmlParser.kt                  # Pull-parser for ODC XML responses
└── ui/
    ├── components/
    │   └── OneUiComponents.kt           # OneUiCard, OneUiButton, OneUiSearchField, OneUiLoadingIndicator, OneUiFloatingBottomBar
    ├── main/
    │   ├── MainScreen.kt                # Top-level page/tab transitions & floating bottom bar
    │   └── MainViewModel.kt             # State management, update scanning, download & install logic
    ├── screens/
    │   ├── DiscoverFeedScreen.kt        # Apps catalog feed & region/category pills
    │   ├── UpdatesScreen.kt             # Installed Samsung app update checker
    │   ├── SearchScreen.kt              # App Name & Exact Package Name search
    │   ├── ProductDetailScreen.kt       # App details, fullscreen screenshot pager & APK download/install
    │   └── SettingsScreen.kt            # Store region, device profile, update channel & about page
    └── theme/
        └── OneUiTheme.kt                # One UI 9.5 light/dark palettes, shapes & OneUiSans typography
```

---

## Building from Source

- **Requirements**: JDK 17, Android SDK 36 (`minSdk = 26`, `targetSdk = 36`).
- **Build Debug APK**:
  ```bash
  ./gradlew assembleDebug
  ```
- **Build Release APK**:
  ```bash
  ./gradlew assembleRelease
  ```

---

## Credits

Created by **DaManMikey** — [github.com/DaDevMikey/GStoreCracked](https://github.com/DaDevMikey/GStoreCracked)
