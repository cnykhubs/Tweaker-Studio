# Tweaker NetBooster

Android network utility (`id.tweaker.netbooster`) targeting Android 7.0 (API 24) through Android 17 (API 37). Built with Kotlin, Android Gradle Plugin 9.2, and Jetpack Compose for local split-route DNS acceleration, DNS-level ad/tracker filtering, interface MTU tuning, radio keep-alive stabilization, and multi-stream HTTP `Range` downloads without root access.

## Architecture

- **`service/TweakerDnsVpnService.kt` & `net/Ipv4UdpCodec.kt`**
  Split-route `/32` `VpnService` on `192.0.2.2/32` (`allowFamily(AF_INET)` + `allowFamily(AF_INET6)`) with `addDisallowedApplication(packageName)` to prevent self-interception. Captures UDP/53 queries for the configured resolver and hardcoded public DNS IPs, relays permitted queries over `protect(DatagramSocket)` sockets, validates 16-bit DNS Transaction ID + QR bit + RFC 1071/8200 checksums, and returns immediate IPv4/IPv6 TCP `RST,ACK` packets on captured DNS/ad endpoints so DoT/853 fallback probes fail fast.
- **`net/AdBlockEngine.kt` & `assets/adshield_domains.txt`**
  Dual-stack RFC 1035 QNAME parser and sinkhole responder (`0.0.0.0` / `::` / `NXDOMAIN`) backed by 62,530 root domain rules, user-defined custom block entries, and optional strict Shopee redirect blocking.
- **`service/PingStabilizerService.kt`**
  Foreground service holding `WIFI_MODE_FULL_LOW_LATENCY` (API 29+) and dispatching periodic physical-network UDP/53 and TCP/443 heartbeats (`TCP_NODELAY`, `IPTOS_LOWDELAY`) to prevent cellular RRC idle transitions.
- **`service/TurboDownloadService.kt` & `engine/ParallelDownloadEngine.kt`**
  Multi-connection HTTP/HTTPS download manager (`foregroundServiceType="dataSync"`) supporting 4x/8x/16x RFC 7233 `Range` workers, pre-connect 256 KiB `SO_RCVBUF` socket tuning, byte-offset resume with exponential backoff, and `MediaStore` export to `Downloads/TweakerBoost`.
- **`engine/NetworkAnalyzerEngine.kt`**
  Physical `NOT_VPN` `Network`-bound UDP/53 wire-format RTT prober, concurrent DNS resolver benchmark, jitter/loss estimator, `NetworkCapabilities` link diagnostics, and HTTPS throughput test.
- **`ui/TweakerAppScreen.kt` & `viewmodel/TweakerViewModel.kt`**
  Single-activity Material 3 Compose UI with real-time latency area chart, DNS resolver ranking, live service parameter commits, and bilingual localization (`EN` / `ID`).
- **`web-preview/`**
  Standalone Node.js browser simulator for UI and HTTP `Range` stream testing.

## Build & Test

```bash
gradle testDebugUnitTest assembleDebug assembleRelease
```

GitHub Actions (`.github/workflows/android-apk.yml`) runs unit tests and produces debug and release APK artifacts on every push.
