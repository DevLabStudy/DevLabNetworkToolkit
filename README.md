<div align="center">

# DevLab Network Toolkit

**A lightweight, zero-telemetry Android network diagnostics and sysadmin toolkit — right from your pocket.**

[![Version](https://img.shields.io/badge/version-v1.1.3-blue?style=flat-square)](../../releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-green?style=flat-square)](./LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%206.0%2B%20(API%2023)-3DDC84?style=flat-square&logo=android&logoColor=white)](./app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](./gradle/libs.versions.toml)
[![CI](https://img.shields.io/github/actions/workflow/status/DevLabStudy/DevLabNetworkToolkit/android-ci.yml?style=flat-square&label=CI)](./.github/workflows/android-ci.yml)

[Download APK](https://www.devlabstudy.ovh/phone/) • [Project Website](https://www.devlabstudy.ovh/) • [Report a Bug](../../issues)

</div>

---

## Why DevLabNetworkToolkit?

- **Lightweight & Native:** Built with Kotlin, Jetpack Compose (Material 3), and Kotlin Coroutines—no heavy webviews or bloated SDKs.
- **Zero Telemetry & No Ads:** No analytics trackers, no ad networks, and no background data harvesting.
- **Local & Offline-First Utilities:** Core calculators (CIDR/VLSM, IP/base/storage converters, password & SHA-256/Base64 tools) and LAN diagnostics (LAN scanner, Ping, Port Scanner, Wake-on-LAN) run directly on your device without requiring cloud connectivity or root access.
- **Built for Students, Homelabbers & Devs:** Designed for quick troubleshooting of Wi-Fi subnets, Proxmox/NAS/Raspberry Pi homelabs, HTTP endpoints, and networking coursework.

---

## Features

All tools below are implemented in [`MainActivity.kt`](app/src/main/java/ovh/devlabstudy/devlabnetworktoolkit/MainActivity.kt) and [`ui/`](app/src/main/java/ovh/devlabstudy/devlabnetworktoolkit/ui):

| Tool | Description |
|---|---|
| **LAN Scanner** | Auto-detects the Wi-Fi subnet and gateway; performs multithreaded IPv4 scanning (8 threads Free / 100 threads PRO), resolves hostnames (NetBIOS / DNS), measures latency (ms), and identifies common device roles (routers, switches/APs, NAS, Proxmox, Jellyfin/Plex, database servers, Windows PCs, Raspberry Pi). |
| **Ping** | Tests host reachability and latency using `InetAddress` with selectable packet counts (`4`, `8`, `16`, `32`), plus optional background monitoring via `NetworkBackgroundService`. |
| **Traceroute** | Traces the IPv4 packet route hop-by-hop to a target domain or IP address. |
| **Port Scanner** | Scans common TCP ports (Free) and UDP ports such as TFTP, NTP, NetBIOS, DNS, DHCP, VPN, and mDNS (PRO / module unlock) with live cancellation. |
| **DNS Lookup** | Queries IPv4 (`A`) and IPv6 (`AAAA`) records for any domain and exports formatted results. |
| **HTTP Inspector** | Inspects HTTP status codes, response latency, and response headers for a target URL (`INTERNET` permission only). |
| **Public IP** | Fetches the device's public IP address via `api.ipify.org`. |
| **Speedtest** | Multi-phase connection test (Ping/Jitter, Download, Upload) featuring an animated gauge, live throughput counter, and summary result cards. |
| **Subnet Calculator** | Free CIDR subnet calculator plus Variable Length Subnet Masking (**VLSM**) planner (PRO). |
| **Converter** | Three-in-one utility: Number Systems (`DEC`/`BIN`/`OCT`/`HEX`), Storage & Download Time Estimator (`GB` to `GiB`/`TiB`, `Mbps` to `MB/s` & ETA), and IPv4 Format Converter (binary, hex, 32-bit integer) with shareable reports. |
| **Passwords & Hash** | Configurable password generator (length, uppercase, lowercase, digits, special characters) alongside Base64 encode/decode and SHA-256 hashing. |
| **Wake-on-LAN (WoL)** | Sends UDP Magic Packets (port `9`) to wake LAN machines by MAC address and broadcast IP. |
| **Network Info** | Displays local IP, active transport (Wi-Fi/Cellular), and Wi-Fi SSID (explaining Android's location permission requirement beforehand). |
| **Customizable Grid** | Reorderable tool dashboard (`2`–`5` columns) persisted locally in `SharedPreferences`. |

---

## Getting Started / Installation

### Option 1: Install Prebuilt APK
1. Download the latest `.apk` from [devlabstudy.ovh/phone](https://www.devlabstudy.ovh/phone/) or the [Releases](../../releases) page.
2. Enable **Install from unknown sources** on your Android device (Android 6.0 / API 23 or higher).
3. Open the downloaded file to install.

### Option 2: Build from Source
**Prerequisites:** JDK 21, Android SDK (Compile/Target SDK 36, Min SDK 23).

```bash
git clone https://github.com/DevLabStudy/DevLabNetworkToolkit.git
cd DevLabNetworkToolkit
cp local.properties.example local.properties
```

*(Optional)* Edit `local.properties` to provide `supabaseUrl` and `supabaseAnonKey` if you want to test remote license key activation via the Supabase Edge Function (`supabase/functions/activate-license`). All local network and calculator tools work without it.

Build and run unit tests:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

---

## Screenshots

| LAN Scanner & Dashboard | Speedtest & Gauge | Subnet Calculator (CIDR/VLSM) |
| :---: | :---: | :---: |
| ![LAN Scanner](docs/screenshots/lan_scanner.png) | ![Speedtest](docs/screenshots/speedtest.png) | ![Subnet Calculator](docs/screenshots/subnet_calculator.png) |

| Port Scanner | HTTP Inspector | Converter & Hash Tools |
| :---: | :---: | :---: |
| ![Port Scanner](docs/screenshots/port_scanner.png) | ![HTTP Inspector](docs/screenshots/http_inspector.png) | ![Converter](docs/screenshots/converter.png) |

---

## Roadmap

- [ ] **Full Internationalization (i18n):** Extract remaining hardcoded Polish UI strings into `res/values/strings.xml` and add complete English (`values-en`) translations.
- [ ] **Expanded DNS Record Support:** Add `MX`, `TXT`, `NS`, `CNAME`, and `SOA` lookups (e.g., via DNS-over-HTTPS or raw UDP DNS queries).
- [ ] **mDNS / SSDP Discovery:** Enhance `LanScannerScreen` with service discovery for smarter IoT and homelab device identification.
- [ ] **Persistent Scan History:** Save recent Ping, Traceroute, and LAN scan snapshots locally using Room or DataStore.
- [ ] **IPv6 Subnetting:** Extend `SubnetCalculatorScreen` and `ConverterUtils` beyond IPv4.

---

## Contributing

Contributions, bug reports, and feature suggestions are welcome! See [`CONTRIBUTING.md`](./CONTRIBUTING.md) for guidelines.

1. Fork the repository and create a feature branch (`git checkout -b feat/your-feature`).
2. Follow the existing Kotlin + Jetpack Compose structure and add unit tests under `app/src/test/` where applicable.
3. Verify the build and tests pass locally (`./gradlew :app:testDebugUnitTest`).
4. Open a Pull Request describing your changes.

---

## License

This project is licensed under the **MIT License**. See [`LICENSE`](./LICENSE) for the full text.
