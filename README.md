<div align="center">

<h1>tML Pocket Altara</h1>

<img src="docs/branding/tml-pocket-launcher/current/pocket-launcher-192.png" width="80" height="80" alt="tML Pocket Altara icon" />

**Lightweight community fork of tML-Pocket-Launcher tuned for 4–6 GB RAM & mid/low-tier GPU Android devices (ARM Mali-G57 / MediaTek MT6789).**

[![Latest Release](https://img.shields.io/github/v/release/Alenkaa-Uther-Argan/tML-Pocket-Altara?label=release&color=409566)](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/releases/latest)
![Android 9+ · ARM64](https://img.shields.io/badge/Android-9%2B%20%7C%20ARM64-278557?logo=android&logoColor=white)
![.NET 10 / 11](https://img.shields.io/badge/.NET-10%20%2F%2011-512BD4?logo=dotnet&logoColor=white)
[![GPL-3.0-only](https://img.shields.io/badge/license-GPL--3.0--only-e56b24)](LICENSE)
<br />
[![Total Downloads](https://img.shields.io/github/downloads/Alenkaa-Uther-Argan/tML-Pocket-Altara/total?color=1675d1)](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/releases)
[![Last Commit](https://img.shields.io/github/last-commit/Alenkaa-Uther-Argan/tML-Pocket-Altara/lightweight?color=62b122)](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/commits/lightweight/)

[![Download Android APK](https://img.shields.io/badge/Download-APK%20(14.8%20MB)-238636?logo=android&logoColor=white)](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/releases/latest)
[![Documentation Hub](https://img.shields.io/badge/Docs-Hub%20(ID%2FEN)-0969da)](docs/README.md)
[![Panduan ID](https://img.shields.io/badge/Panduan-Bahasa%20Indonesia-00897b)](docs/guide-id.md)
[![Benchmark Report](https://img.shields.io/badge/Benchmark-Infinix%20Hot%2050-6f42c1)](docs/benchmark_before_after.md)
[![Upstream Repo](https://img.shields.io/badge/Upstream-tML--Pocket--Launcher-555555?logo=github)](https://github.com/FireworkSky/tML-Pocket-Launcher)

[Docs Hub](docs/README.md) · [Panduan (ID)](docs/guide-id.md) · [Optimasi 4–6 GB](docs/mod-optimization-id.md) · [FAQ](docs/faq-id.md) · [Benchmarks](#benchmarks-infinix-hot-50) · [Build](#build)

<img src="website/assets/1.jpg" width="100%" alt="Modded Terraria gameplay on Android with touch controls" />

</div>

> **Fork & Non-Affiliation Notice:** **tML Pocket Altara** (`io.github.alenkaa.tmlpocketaltara`) is an independent community fork of [FireworkSky/tML-Pocket-Launcher](https://github.com/FireworkSky/tML-Pocket-Launcher) maintained by [@Alenkaa-Uther-Argan](https://github.com/Alenkaa-Uther-Argan) under **GNU GPL-3.0-only**. It is **not affiliated with or endorsed by** Re-Logic, the tModLoader team, or the upstream `tML-Pocket-Launcher` maintainers.

---

## What's Different in Altara

**tML Pocket Altara** keeps upstream's proven native stack (`.NET CoreCLR` ARM64, `SDL3`, `FNA3D`, `FAudio`, Rust/NEON `ASTC 6x6`, `libvorbisfile` streaming, Terraria PE converter, and `tML-Pocket-Patches`) while adding focused, measurable optimizations for **4–6 GB RAM** and **Mali-G57 / Helio G99–G100** devices:

* **Co-Installable Package ID:** Uses `io.github.alenkaa.tmlpocketaltara` so it installs cleanly side-by-side with upstream (`app.com.tmlpocket`) without package conflicts.
* **Smart Low-RAM & Mali-G57 Defaults (`AltaraDeviceProfile`):**
  * Explicitly recognizes `MT6789` / Helio G99 / G100 and `Mali-G57` as low-tier from the very first launch (even before EGL probe cache exists).
  * Automatically applies Mali-friendly & RAM-friendly defaults when unset: `managedMemoryMode=balanced` (`DOTNET_GCConserveMemory=5`), **Low-Precision Shaders (FP16)**, **Dynamic Resolution Scaling**, and **Swappy-aligned FPS cap** (`45 FPS` on 90 Hz displays, `60 FPS` on 60/120 Hz-only displays).
  * **100% respects manual user choices** (including explicitly choosing *Follow profile* / `"default"`). Zero overrides on 8 GB+ mid/high-tier devices.
* **Auto-Rollback Safe Mode (`AltaraSafeMode`):** Automatically reverts to *Upstream Default* (zero Altara overrides) after 2 consecutive early crashes (< 60s or before first frame), and resets automatically on normal exit.
* **Clearer Auto Heap Guidance:** Distinguishes manual vs auto `.NET Heap Limit` warnings on 6 GB devices with tight transient free RAM.
* **Compact Release APK (`14.8 MB`):** Built `arm64-v8a`-only with R8 (`minifyEnabled` + `shrinkResources`), Rust LTO, C++ ThinLTO, and stripped symbols.
* **Reproducible ADB Benchmark Tooling:** Includes [`scripts/measure.ps1`](scripts/measure.ps1) to capture UI/`:game` PSS, `gfxinfo`, thermal, and `ApplicationExitInfo` logs.

Read the full technical details in **[docs/altara-features.md](docs/altara-features.md)**.

---

## Benchmarks (Infinix Hot 50)

Tested on a physical **Infinix Hot 50 4G (`Infinix X6882`)** — MediaTek `MT6789` (Helio G100), **ARM Mali-G57 MC2** (GLES 3.2), `5.54 GiB` RAM + `4.15 GiB` swap, Android 14 (XOS 14.5), `1080×2460 @ 120 Hz`:

| Metric (`tModLoader 2026.10.3.1`, Medium Expert `6400×1800`, 1600×720) | Upstream Graphics Default (`FP32`, `DRS=OFF`) | **Altara Smart Defaults (`FP16`, `DRS=ON`)** | Delta |
| :--- | ---: | ---: | :--- |
| **In-World FPS (median)** | 57.7 FPS | **59.7 FPS** *(locked 60)* | **+2.0 FPS** |
| **1% Low FPS (median)** | 34.0 FPS | **54.2 FPS** | **+59.4% (+20.2 FPS)** |
| **Frametime `p95` (median)** | 21.1 ms | **17.6 ms** | **−16.6%** |
| **Frametime `max` spike (median)** | 29.4 ms | **18.5 ms** | **−37.1%** |
| **Peak `:game` PSS (in-world)** | 1,377.3 MB | **1,348.2 MB** | **−29.1 MB** |
| **Battery Temp / LMK Kills** | 39 °C / 0 kills | **39 °C / 0 kills** | Stable |

* **Release APK (`14.8 MB`):** Cold start **798 ms** (−68.8% vs Debug), launcher background PSS **89.3 MB** (−48.9% vs Debug), warm tML boot **34.7 s** (vs 66.5 s cold).
* Full reports: [docs/baseline_metrics.md](docs/baseline_metrics.md) · [docs/benchmark_before_after.md](docs/benchmark_before_after.md)

---

## Quick Start

**Requirements:** **Android 9.0+ (ARM64 / `arm64-v8a`)** and a legitimate copy of *Terraria* from [Steam](https://store.steampowered.com/app/105600/Terraria/), [GOG](https://www.gog.com/en/game/terraria), or [Google Play (Terraria PE)](https://play.google.com/store/apps/details?id=com.and.games505.TerrariaPaid).

1. Download and install the latest APK from **[Releases](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/releases/latest)**.
2. Open **Games → Add game** and select your legal Terraria source (Terraria PE is detected automatically if installed).
3. On **Home**, tap **Set up game** to install `.NET 10` and `tModLoader` (downloaded on demand).
4. Optional: tap **Get mods** to install Workshop mods, then tap **Launch game**.

> **BYOT Policy:** This APK does **not** bundle Terraria assets, tModLoader ZIPs, or proprietary game files.

---

## Build

<details>
<summary>Branches, prerequisites, and build commands</summary>

### Branch Layout
* `lightweight` — active default branch for **tML Pocket Altara** (all Altara code isolated under `android/app/src/main/java/app/com/tmlpocket/lite/`).
* `upstream-main` — clean mirror of `FireworkSky/tML-Pocket-Launcher` (`main`) for straightforward rebasing.

### Prerequisites
* `.NET SDK 10` (see `global.json`)
* `JDK 21`
* `Rust` (`stable` / `1.88.0+`) with target `aarch64-linux-android`
* `Android SDK Platform 37`, `build-tools 37`, `NDK 30.0.14904198`, `CMake 3.22.1+`
* `Git`, `Python 3.10+`, `Node.js 22+`
* Precompiled `tModLoader` release directory (compile-only references, never packaged in the APK)

### Build Commands (Windows PowerShell)
```powershell
git clone --recurse-submodules https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara.git
Set-Location tML-Pocket-Altara

.\scripts\build\prepare-game-references.ps1 -TmlRoot '<path-to-precompiled-tModLoader>'

# Run Altara & runtime unit tests
.\android\gradlew.bat -p android :app:testDebugUnitTest `
  --tests "app.com.tmlpocket.lite.*" `
  --tests "app.com.tmlpocket.core.config.EngineEffectsConfigTest" `
  --tests "app.com.tmlpocket.core.runtime.GameRuntimeHeapLimitTest"

# Build ARM64 Release APK
.\android\gradlew.bat -p android :app:assembleRelease --console=plain
```

See [docs/environment.md](docs/environment.md) and [docs/development.md](docs/development.md) for detailed local setup notes (including Windows `MAX_PATH` handling and Smart App Control notes).

</details>

---

## Issues & Feedback
Found a bug or tested on another 4–6 GB Android phone? Open an issue at **[Alenkaa-Uther-Argan/tML-Pocket-Altara/issues](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/issues)** and include your device model, RAM, GPU, Android version, and logcat/crash report.

---

## License and Attribution
* **License:** **GNU General Public License v3.0 (`GPL-3.0-only`)** — see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
* **Upstream Credits:** Huge thanks to [FireworkSky](https://github.com/FireworkSky/tML-Pocket-Launcher) and all upstream contributors, as well as the [tModLoader](https://github.com/tModLoader/tModLoader), [FNA](https://fna-xna.github.io/), and [SDL](https://www.libsdl.org/) teams whose open-source work makes modded Terraria on Android possible.
