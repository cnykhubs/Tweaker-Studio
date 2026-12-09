package id.tweaker.netbooster.model

import id.tweaker.netbooster.i18n.AppLanguage

data class DnsProvider(
    val id: String,
    val name: String,
    val primaryDns: String,
    val secondaryDns: String,
    val dohEndpoint: String,
    val badgeId: String,
    val badgeEn: String,
    val descriptionId: String,
    val descriptionEn: String,
    val lastLatencyMs: Long? = null
) {
    fun localizedBadge(lang: AppLanguage): String =
        if (lang == AppLanguage.ID) badgeId else badgeEn

    fun localizedDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.ID) descriptionId else descriptionEn
}

enum class OptimizationProfile(
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String,
    val recommendedMtu: Int,
    val keepAliveIntervalMs: Long,
    val preferredDnsId: String
) {
    GAMING(
        titleId = "Mode Gaming Pro",
        titleEn = "Pro Gaming Mode",
        subtitleId = "Anti-spike ping, MTU 1472 ringan & Keep-Alive agresif (1.5s)",
        subtitleEn = "Anti-spike latency, lightweight 1472 MTU & aggressive 1.5s keep-alive",
        recommendedMtu = 1472,
        keepAliveIntervalMs = 1500L,
        preferredDnsId = "cloudflare"
    ),
    STREAMING(
        titleId = "Mode Streaming 4K",
        titleEn = "4K Streaming Mode",
        subtitleId = "Throughput maksimal, MTU 1500 penuh & resolusi CDN cepat",
        subtitleEn = "Maximum throughput, full 1500 MTU & fast edge CDN resolution",
        recommendedMtu = 1500,
        keepAliveIntervalMs = 4000L,
        preferredDnsId = "google"
    ),
    FAST_BROWSING(
        titleId = "Browsing & Privasi",
        titleEn = "Fast Browsing & Privacy",
        subtitleId = "Blokir iklan/tracker otomatis (hemat kuota) & DNS terenkripsi",
        subtitleEn = "Blocks ad/tracker domains at DNS level & saves mobile data",
        recommendedMtu = 1492,
        keepAliveIntervalMs = 3000L,
        preferredDnsId = "adguard"
    ),
    CELLULAR_SAVER(
        titleId = "Sinyal Lemah / 4G Stabilizer",
        titleEn = "Weak Signal / 4G Stabilizer",
        subtitleId = "MTU 1420 anti-fragmentasi paket saat sinyal naik-turun",
        subtitleEn = "1420 MTU prevents IP packet fragmentation on fluctuating cellular links",
        recommendedMtu = 1420,
        keepAliveIntervalMs = 2000L,
        preferredDnsId = "quad9"
    );

    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.ID) titleId else titleEn

    fun localizedSubtitle(lang: AppLanguage): String =
        if (lang == AppLanguage.ID) subtitleId else subtitleEn
}

data class PingSample(
    val timestamp: Long,
    val latencyMs: Long,
    val success: Boolean
)

enum class TransportKind {
    WIFI, CELLULAR, ETHERNET, OTHER, OFFLINE, LIMITED, UNAVAILABLE
}

data class NetworkSignalSnapshot(
    val transportKind: TransportKind = TransportKind.UNAVAILABLE,
    val networkName: String = "-",
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0,
    val rssiDbm: Int? = null,
    val linkSpeedMbps: Int? = null,
    val localIp: String = "-",
    val privateDnsHost: String? = null,
    val isValidated: Boolean = false
)

enum class SpeedTestStage {
    READY, PING, DOWNLOAD, UPLOAD, DONE
}

data class SpeedTestResult(
    val isRunning: Boolean = false,
    val stage: SpeedTestStage = SpeedTestStage.READY,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val pingMs: Long = 0L,
    val jitterMs: Double = 0.0,
    val progress: Float = 0f
)

object PresetDnsCatalog {
    val providers = listOf(
        DnsProvider(
            id = "cloudflare",
            name = "Cloudflare 1.1.1.1 WarpCore",
            primaryDns = "1.1.1.1",
            secondaryDns = "1.0.0.1",
            dohEndpoint = "https://cloudflare-dns.com/dns-query",
            badgeId = "TERCEPAT GAMING",
            badgeEn = "FASTEST GAMING",
            descriptionId = "Resolusi DNS global ultra-cepat dengan routing langsung ke edge server terdekat.",
            descriptionEn = "Ultra-low latency global Anycast DNS with direct routing to nearest regional PoP."
        ),
        DnsProvider(
            id = "google",
            name = "Google Public DNS",
            primaryDns = "8.8.8.8",
            secondaryDns = "8.8.4.4",
            dohEndpoint = "https://dns.google/dns-query",
            badgeId = "STABIL & STREAMING",
            badgeEn = "STREAMING & CDN",
            descriptionId = "Akurasi CDN terbaik untuk YouTube, Netflix, Google Cloud, dan unduhan file besar.",
            descriptionEn = "Optimal EDNS client-subnet mapping for YouTube, cloud CDNs, and large downloads."
        ),
        DnsProvider(
            id = "quad9",
            name = "Quad9 Secure Anycast",
            primaryDns = "9.9.9.9",
            secondaryDns = "149.112.112.112",
            dohEndpoint = "https://dns.quad9.net/dns-query",
            badgeId = "KEAMANAN TINGGI",
            badgeEn = "HIGH SECURITY",
            descriptionId = "Proteksi otomatis domain berbahaya & koneksi sangat stabil pada jaringan seluler.",
            descriptionEn = "Built-in threat intelligence blocking malicious domains with rock-solid cellular stability."
        ),
        DnsProvider(
            id = "adguard",
            name = "AdGuard DNS Optimizer",
            primaryDns = "94.140.14.14",
            secondaryDns = "94.140.15.15",
            dohEndpoint = "https://dns.adguard-dns.com/dns-query",
            badgeId = "HEMAT KUOTA",
            badgeEn = "AD-BLOCK & SAVER",
            descriptionId = "Mempercepat loading halaman web hingga 40% dengan memblokir domain iklan & pelacak.",
            descriptionEn = "Speeds up page loads and cuts background data usage by filtering ad & tracker domains."
        ),
        DnsProvider(
            id = "opendns",
            name = "Cisco OpenDNS Home",
            primaryDns = "208.67.222.222",
            secondaryDns = "208.67.220.220",
            dohEndpoint = "https://doh.opendns.com/dns-query",
            badgeId = "KLASIK HANDAL",
            badgeEn = "RELIABLE ANYCAST",
            descriptionId = "Jaringan anycast Cisco dengan uptime tinggi dan cache domain yang luas.",
            descriptionEn = "Battle-tested Cisco Anycast infrastructure with high cache hit rates."
        )
    )
}
