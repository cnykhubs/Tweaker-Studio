package id.tweaker.netbooster.net

import android.content.Context
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Universal RFC 1035 DNS Ad, Tracker, Gambling & Malvertising sinkhole engine.
 *
 * Combines:
 * 1. Embedded high-priority mobile ad SDKs, SEA slot/gambling networks, ISP ad injectors, and
 *    Shopee ad/affiliate redirect trackers (always resident in memory for zero-delay startup).
 * 2. The bundled 62,500+ root-deduplicated universal blocklist (`assets/adshield_domains.txt`,
 *    compiled from StevenBlack Unified + Gambling, AdAway Mobile, AdGuard Base/Mobile/Spyware,
 *    and ABPindo Indonesian ad/gambling rules, covering 110,000+ ad/tracker hosts via suffix
 *    matching).
 * 3. User-defined custom blocked domains persisted on-device.
 */
object AdBlockEngine {

    private const val ASSET_BLOCKLIST_FILE = "adshield_domains.txt"

    data class DnsQuestion(
        val qname: String,
        val qtype: Int,
        val qclass: Int,
        val questionEndOffset: Int
    )

    private const val QTYPE_A = 1
    private const val QTYPE_AAAA = 28
    private const val QCLASS_IN = 1

    /**
     * Never-blocked critical infrastructure hosts so Google Play, WhatsApp, YouTube, banking,
     * connectivity validation, and upstream DNS-over-HTTPS bootstrap never suffer false positives.
     */
    private val criticalSafeHosts: Set<String> = hashSetOf(
        "cloudflare-dns.com",
        "dns.google",
        "dns.adguard-dns.com",
        "dns.quad9.net",
        "doh.opendns.com",
        "connectivitycheck.gstatic.com",
        "clients3.google.com",
        "play.googleapis.com",
        "android.clients.google.com",
        "fcm.googleapis.com",
        "mtalk.google.com",
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "googlevideo.com",
        "ytimg.com",
        "whatsapp.com",
        "whatsapp.net",
        "graph.facebook.com",
        "connect.facebook.net"
    )

    /**
     * Built-in core mobile ad SDK, Indonesian ISP ad-injector, slot/gambling banner, and Shopee
     * ad/affiliate domains active immediately even before asset streaming finishes.
     */
    private val coreBlockedDomains: Set<String> = hashSetOf(
        // Google AdMob, DoubleClick, AdSense & IMA video ads
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "admob.com",
        "adservice.google.com",
        "adservice.google.co.id",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "imasdk.googleapis.com",
        "fundingchoicesmessages.google.com",
        "app-measurement.com",

        // Mintegral / Mobvista (Royal Dream & SEA slot/game install banners)
        "rayjump.com",
        "mobvista.com",
        "mintegral.com",
        "mtgglobals.com",
        "lenzmx.com",

        // Pangle / ByteDance Ads
        "pangle.io",
        "tiktokpangle.us",
        "pangolin-sdk-toutiao.com",
        "pangolin-sdk-toutiao-b.com",
        "pangolin-sdk-toutiao1.com",

        // AppLovin, Unity Ads, IronSource, Vungle/Liftoff, InMobi, Chartboost, Fyber, Tapjoy
        "applovin.com",
        "applvn.com",
        "unityads.unity3d.com",
        "supersonicads.com",
        "ironsrc.com",
        "ironsrc.mobi",
        "vungle.com",
        "liftoff.io",
        "liftoff-creatives.io",
        "inmobi.com",
        "inmobicdn.net",
        "chartboost.com",
        "fyber.com",
        "inner-active.mobi",
        "tpbid.com",
        "tapjoy.com",
        "tapjoyads.com",

        // MX Player, Xiaomi/MIUI, OPPO/ColorOS, Vivo, ShareIt, Bigo & SnapTube ad servers
        "bigoad.com",
        "ad.xiaomi.com",
        "mistat.xiaomi.com",
        "tracking.miui.com",
        "sdkconfig.ad.xiaomi.com",
        "j2inter.com",
        "mxvp-ad-config.zenmxapps.com",
        "ad-config.zenmxapps.com",
        "tracking.zenmxapps.com",
        "zenmxapps.com",
        "wshareit.com",
        "ushareit.com",
        "ads.oppomobile.com",
        "adx.ads.oppomobile.com",
        "ads.heytapmobile.com",
        "ads.vivo.com.cn",
        "api.ad.snaptube.app",
        "flatads.net",
        "mobyoung.com",

        // Indonesian ISP ad injectors & regional ad networks
        "uzone.id",
        "cfs.uzone.id",
        "cfs1.uzone.id",
        "cfs2.uzone.id",
        "csf.uzone.id",
        "ads.telkomsel.com",
        "digiads.co.id",
        "ads.indosatooredoo.com",
        "adstarsmedia.co.id",
        "adskom.com",
        "accesstrade.co.id",

        // Meta Audience Network & Mobile Attribution / Trackers
        "an.facebook.com",
        "adjust.com",
        "appsflyer.com",
        "appsflyersdk.com",
        "branch.io",
        "kochava.com",
        "singular.net",
        "umeng.com",
        "umengcloud.com",

        // Shopee Ad-Network, Affiliate Pop-up Redirects & In-App Tracking Beacons
        "shopeeads.com",
        "shope.ee",
        "shp.ee",
        "s.shopee.co.id",
        "s.shopee.com.my",
        "s.shopee.sg",
        "s.shopee.vn",
        "s.shopee.co.th",
        "s.shopee.ph",
        "s.shopee.tw",
        "s.shopee.com.br",
        "shopee.prf.hn",
        "prf.hn",
        "mmp.shopee.co.id",
        "mmp.shopee.com",
        "mmp.shopeemobile.com",
        "app-advertising.shopee.co.id",
        "app-advertising.shopee.com",
        "deeplink.shopee.co.id",
        "deeplink.shopee.com",
        "ads.shopee.co.id",
        "ads.shopee.com",
        "ad.shopee.co.id",
        "ad.shopee.com",
        "tracking.shopee.co.id",
        "tracking.shopee.com",
        "tracking.shopeemobile.com",
        "patronus.idata.shopeemobile.com",
        "idata.shopeemobile.com",
        "df.infra.sz.shopee.io",
        "rtb.shopee.co.id",
        "rtb.shopee.com",

        // Programmatic RTB Exchanges, Popunders & Native Ad Networks
        "adnxs.com",
        "adsrvr.org",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "smartadserver.com",
        "smaato.net",
        "taboola.com",
        "outbrain.com",
        "mgid.com",
        "propellerads.com",
        "popads.net",
        "popcash.net",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "adsterra.com",
        "hilltopads.net",
        "clickadu.com",
        "adcolony.com",
        "mopub.com",
        "startappservice.com",
        "startapp.com",
        "yandexadexchange.net"
    )

    @Volatile
    private var universalAssetDomains: Set<String> = emptySet()

    private val userCustomBlockedDomains: MutableSet<String> =
        Collections.newSetFromMap(ConcurrentHashMap())

    private val loadedRuleCount = AtomicInteger(coreBlockedDomains.size)

    /**
     * Full Shopee ecosystem domains blocked only when [blockShopeeRedirectMode] is enabled.
     */
    private val strictShopeeEcosystemDomains: Set<String> = hashSetOf(
        "shopee.co.id",
        "shopee.com",
        "shopeemobile.com",
        "susercontent.com",
        "shopee.io",
        "shopee.sg",
        "shopee.com.my",
        "shopee.vn",
        "shopee.co.th",
        "shopee.ph",
        "shopee.tw",
        "shopee.com.br",
        "shopee.com.mx",
        "shopee.com.co",
        "shopee.cl",
        "sea.com",
        "seagroup.com"
    )

    /**
     * Dedicated Shopee ad-delivery CIDR (`119.28.32.0/24` = `shopeeads.com` cluster) routed to
     * TUN as a blackhole so hardcoded IP connections to Shopee's ad server are rejected locally.
     */
    val shopeeAdBlackholeCidrs: List<Pair<String, Int>> = listOf(
        "119.28.32.0" to 24
    )

    /**
     * Strict Shopee ecosystem CIDRs optionally blackholed when full Shopee Lockdown is enabled.
     */
    val strictShopeeEcosystemCidrs: List<Pair<String, Int>> = listOf(
        "147.136.0.0" to 16,
        "134.65.0.0" to 16,
        "45.119.218.0" to 24
    )

    /**
     * Prefix/keyword heuristics on left-most host labels (`ads.example.com`, `adserver.*`, etc.)
     * to catch newly spun-up ad-serving subdomains on day zero.
     */
    private val blockedSubdomainLabels: Set<String> = hashSetOf(
        "ads",
        "adserver",
        "adservice",
        "adx",
        "adtrack",
        "adtracker",
        "adlog",
        "adclick",
        "adbanner",
        "adapi",
        "adcdn",
        "pagead",
        "pagead2",
        "bannerads",
        "mobileads",
        "popads",
        "popunder",
        "telemetry-ads"
    )

    /**
     * Loads the bundled 62,500+ universal blocklist from Android `assets/adshield_domains.txt`
     * idempotently into an O(1) `HashSet`. Safe to call from any thread.
     */
    fun ensureUniversalBlocklistLoaded(context: Context): Int {
        if (universalAssetDomains.isNotEmpty()) return activeRuleCount()
        synchronized(this) {
            if (universalAssetDomains.isNotEmpty()) return activeRuleCount()
            return try {
                context.assets.open(ASSET_BLOCKLIST_FILE).use { stream ->
                    loadUniversalStream(stream)
                }
            } catch (_: Exception) {
                activeRuleCount()
            }
        }
    }

    internal fun loadUniversalStream(stream: InputStream): Int {
        val parsed = HashSet<String>(65536)
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                val clean = line.trim().lowercase(Locale.ROOT)
                if (clean.isNotEmpty() && !clean.startsWith('#') && clean.contains('.')) {
                    parsed.add(clean)
                }
                line = reader.readLine()
            }
        }
        universalAssetDomains = parsed
        loadedRuleCount.set(coreBlockedDomains.size + parsed.size + userCustomBlockedDomains.size)
        return loadedRuleCount.get()
    }

    fun activeRuleCount(): Int =
        coreBlockedDomains.size + universalAssetDomains.size + userCustomBlockedDomains.size

    fun setCustomBlockedDomains(domains: Collection<String>) {
        userCustomBlockedDomains.clear()
        for (raw in domains) {
            val normalized = normalizeCustomDomain(raw)
            if (normalized != null) {
                userCustomBlockedDomains.add(normalized)
            }
        }
        loadedRuleCount.set(activeRuleCount())
    }

    fun normalizeCustomDomain(input: String): String? {
        var s = input.trim().lowercase(Locale.ROOT)
        if (s.startsWith("http://")) s = s.removePrefix("http://")
        if (s.startsWith("https://")) s = s.removePrefix("https://")
        val slash = s.indexOf('/')
        if (slash >= 0) s = s.substring(0, slash)
        s = s.trim('.').trim()
        if (s.length < 4 || !s.contains('.') || s.contains(' ')) return null
        if (criticalSafeHosts.contains(s)) return null
        return s
    }

    /**
     * Parses the first DNS question from an RFC 1035 UDP payload.
     */
    fun extractQuestion(dnsPayload: ByteArray): DnsQuestion? {
        if (dnsPayload.size < 17) return null
        val qdCount = ((dnsPayload[4].toInt() and 0xFF) shl 8) or (dnsPayload[5].toInt() and 0xFF)
        if (qdCount < 1) return null

        var pos = 12
        val labels = ArrayList<String>(6)

        while (pos < dnsPayload.size) {
            val labelLen = dnsPayload[pos].toInt() and 0xFF
            if (labelLen == 0) {
                pos += 1
                break
            }
            if ((labelLen and 0xC0) != 0 || labelLen > 63 || pos + 1 + labelLen > dnsPayload.size) {
                return null
            }
            val label = String(dnsPayload, pos + 1, labelLen, Charsets.US_ASCII)
                .lowercase(Locale.ROOT)
            labels.add(label)
            pos += 1 + labelLen
        }

        if (labels.isEmpty() || pos + 4 > dnsPayload.size) return null

        val qtype = ((dnsPayload[pos].toInt() and 0xFF) shl 8) or (dnsPayload[pos + 1].toInt() and 0xFF)
        val qclass = ((dnsPayload[pos + 2].toInt() and 0xFF) shl 8) or (dnsPayload[pos + 3].toInt() and 0xFF)

        return DnsQuestion(
            qname = labels.joinToString("."),
            qtype = qtype,
            qclass = qclass,
            questionEndOffset = pos + 4
        )
    }

    /**
     * Returns `true` if [domain] matches any root/subdomain in the core mobile ad list, the
     * 62,500+ universal blocklist, the user's custom blocklist, or day-zero ad-host label rules.
     */
    fun shouldBlockDomain(domain: String, blockShopeeRedirectMode: Boolean = false): Boolean {
        val clean = domain.trimEnd('.').lowercase(Locale.ROOT)
        if (clean.isEmpty() || !clean.contains('.')) return false

        if (criticalSafeHosts.contains(clean)) return false

        val assetSet = universalAssetDomains
        var cursor = clean
        while (true) {
            if (coreBlockedDomains.contains(cursor)) return true
            if (assetSet.isNotEmpty() && assetSet.contains(cursor)) return true
            if (userCustomBlockedDomains.contains(cursor)) return true
            if (blockShopeeRedirectMode && strictShopeeEcosystemDomains.contains(cursor)) return true

            val dot = cursor.indexOf('.')
            if (dot < 0) break
            cursor = cursor.substring(dot + 1)
        }

        val firstDot = clean.indexOf('.')
        if (firstDot > 0) {
            val firstLabel = clean.substring(0, firstDot)
            if (blockedSubdomainLabels.contains(firstLabel)) return true
        }

        return false
    }

    /**
     * Synthesizes a valid RFC 1035 DNS sinkhole response for [queryPayload] when blocked:
     * - `A` (`QTYPE=1`): `NOERROR` with `0.0.0.0` (TTL 300s)
     * - `AAAA` (`QTYPE=28`): `NOERROR` with `::` (TTL 300s)
     * - `HTTPS`/`SVCB` (`QTYPE=65/64`) or other types: `NXDOMAIN` (`RCODE=3`) so browsers/WebViews
     *   cannot upgrade to ECH/HTTP3 ad endpoints.
     */
    fun interceptDnsQueryIfBlocked(
        queryPayload: ByteArray,
        blockShopeeRedirectMode: Boolean = false
    ): ByteArray? {
        val question = extractQuestion(queryPayload) ?: return null
        if (question.qclass != QCLASS_IN) return null

        if (!shouldBlockDomain(question.qname, blockShopeeRedirectMode)) return null

        val out = ByteArrayOutputStream(question.questionEndOffset + 32)

        out.write(queryPayload[0].toInt())
        out.write(queryPayload[1].toInt())

        val rdBit = queryPayload[2].toInt() and 0x01
        val flagsHigh = 0x80 or rdBit

        val isSinkholeIpType = question.qtype == QTYPE_A || question.qtype == QTYPE_AAAA
        val flagsLow = if (isSinkholeIpType) 0x80 else 0x83

        out.write(flagsHigh)
        out.write(flagsLow)

        out.write(0x00)
        out.write(0x01)

        out.write(0x00)
        out.write(if (isSinkholeIpType) 0x01 else 0x00)

        out.write(byteArrayOf(0x00, 0x00, 0x00, 0x00))

        out.write(queryPayload, 12, question.questionEndOffset - 12)

        if (question.qtype == QTYPE_A) {
            out.write(
                byteArrayOf(
                    0xC0.toByte(), 0x0C,
                    0x00, 0x01,
                    0x00, 0x01,
                    0x00, 0x00, 0x01, 0x2C,
                    0x00, 0x04,
                    0x00, 0x00, 0x00, 0x00
                )
            )
        } else if (question.qtype == QTYPE_AAAA) {
            out.write(
                byteArrayOf(
                    0xC0.toByte(), 0x0C,
                    0x00, 0x1C,
                    0x00, 0x01,
                    0x00, 0x00, 0x01, 0x2C,
                    0x00, 0x10
                )
            )
            out.write(ByteArray(16))
        }

        return out.toByteArray()
    }
}
