package id.tweaker.netbooster.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.tweaker.netbooster.i18n.AppLanguage
import id.tweaker.netbooster.i18n.AppStrings
import id.tweaker.netbooster.model.DnsProvider
import id.tweaker.netbooster.model.OptimizationProfile
import id.tweaker.netbooster.model.PingSample
import id.tweaker.netbooster.model.SpeedTestStage
import id.tweaker.netbooster.model.TransportKind
import id.tweaker.netbooster.service.TurboDownloadPhase
import id.tweaker.netbooster.ui.theme.AccentPurple
import id.tweaker.netbooster.ui.theme.BronzeMedal
import id.tweaker.netbooster.ui.theme.CoralAlert
import id.tweaker.netbooster.ui.theme.CrispBorder
import id.tweaker.netbooster.ui.theme.DarkActionNavy
import id.tweaker.netbooster.ui.theme.GoldMedal
import id.tweaker.netbooster.ui.theme.InkPrimary
import id.tweaker.netbooster.ui.theme.InkSecondary
import id.tweaker.netbooster.ui.theme.InkTertiary
import id.tweaker.netbooster.ui.theme.PureWhiteSurface
import id.tweaker.netbooster.ui.theme.SilverMedal
import id.tweaker.netbooster.ui.theme.SoftBlueTint
import id.tweaker.netbooster.ui.theme.SoftCanvasBg
import id.tweaker.netbooster.ui.theme.SoftEmeraldTint
import id.tweaker.netbooster.ui.theme.SoftPurpleTint
import id.tweaker.netbooster.ui.theme.SoftSecondarySurface
import id.tweaker.netbooster.ui.theme.TrendEmerald
import id.tweaker.netbooster.ui.theme.VibrantRoyalBlue
import id.tweaker.netbooster.viewmodel.TweakerUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TweakerAppScreen(
    state: TweakerUiState,
    initialTab: Int = 0,
    onToggleLanguage: () -> Unit,
    onToggleMasterBoost: () -> Unit,
    onToggleStabilizer: () -> Unit,
    onToggleAdBlock: () -> Unit = {},
    onToggleShopeeRedirectLock: () -> Unit = {},
    onCustomDomainInputChange: (String) -> Unit = {},
    onAddCustomDomain: () -> Unit = {},
    onRemoveCustomDomain: (String) -> Unit = {},
    onSelectProfile: (OptimizationProfile) -> Unit,
    onSelectDns: (DnsProvider) -> Unit,
    onBenchmarkDns: (Boolean) -> Unit,
    onMtuChange: (Int) -> Unit,
    onMtuCommit: () -> Unit = {},
    onKeepAliveIntervalChange: (Long) -> Unit,
    onKeepAliveCommit: () -> Unit = {},
    onDownloadUrlChange: (String) -> Unit,
    onDownloadStreamsChange: (Int) -> Unit,
    onStartTurboDownload: () -> Unit,
    onCancelTurboDownload: () -> Unit,
    onRunSpeedTest: () -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val strings = state.strings

    Scaffold(
        containerColor = SoftCanvasBg,
        bottomBar = {
            NavigationBar(
                containerColor = PureWhiteSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.border(width = 1.dp, color = CrispBorder)
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VibrantRoyalBlue,
                    selectedTextColor = VibrantRoyalBlue,
                    indicatorColor = SoftBlueTint,
                    unselectedIconColor = InkSecondary,
                    unselectedTextColor = InkSecondary
                )

                val tabs = listOf(
                    strings.navBoost to "01",
                    strings.navDns to "02",
                    strings.navAntiLag to "03",
                    strings.navDownload to "04",
                    strings.navSpeedTest to "05"
                )
                tabs.forEachIndexed { idx, (label, code) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = {
                            Text(
                                text = code,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        },
                        label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                        colors = navColors
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CleanTopBar(
                state = state,
                onToggleLanguage = onToggleLanguage,
                onToggleMasterBoost = onToggleMasterBoost
            )

            when (selectedTab) {
                0 -> BoosterOverviewTab(
                    state = state,
                    onToggleMasterBoost = onToggleMasterBoost,
                    onToggleStabilizer = onToggleStabilizer,
                    onToggleAdBlock = onToggleAdBlock,
                    onSelectProfile = onSelectProfile,
                    onAutoOptimizeDns = { onBenchmarkDns(true) }
                )
                1 -> DnsRankPodiumTab(
                    state = state,
                    onToggleAdBlock = onToggleAdBlock,
                    onToggleShopeeRedirectLock = onToggleShopeeRedirectLock,
                    onCustomDomainInputChange = onCustomDomainInputChange,
                    onAddCustomDomain = onAddCustomDomain,
                    onRemoveCustomDomain = onRemoveCustomDomain,
                    onSelectDns = onSelectDns,
                    onBenchmarkDns = onBenchmarkDns
                )
                2 -> PingStabilizerTab(
                    state = state,
                    onToggleStabilizer = onToggleStabilizer,
                    onMtuChange = onMtuChange,
                    onMtuCommit = onMtuCommit,
                    onKeepAliveIntervalChange = onKeepAliveIntervalChange,
                    onKeepAliveCommit = onKeepAliveCommit
                )
                3 -> TurboDownloadTab(
                    state = state,
                    onUrlChange = onDownloadUrlChange,
                    onStreamsChange = onDownloadStreamsChange,
                    onStartDownload = onStartTurboDownload,
                    onCancelDownload = onCancelTurboDownload
                )
                4 -> AuthorityScoreAndSpeedTab(
                    state = state,
                    onRunSpeedTest = onRunSpeedTest
                )
            }
        }
    }
}

/**
 * Clean studio-style top header: circular blue avatar on the left + brand title,
 * white rounded pill language toggle + dark circular master boost power button on the right.
 */
@Composable
private fun CleanTopBar(
    state: TweakerUiState,
    onToggleLanguage: () -> Unit,
    onToggleMasterBoost: () -> Unit
) {
    val isActive = state.isDnsVpnActive
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(VibrantRoyalBlue)
            ) {
                Text(
                    text = "T",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Tweaker Studio",
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    text = state.statusBanner,
                    color = InkSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // White pill language switcher
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(PureWhiteSurface)
                    .border(1.dp, CrispBorder, CircleShape)
                    .clickable { onToggleLanguage() }
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = state.language.badge,
                    color = InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(if (isActive) TrendEmerald else DarkActionNavy)
                    .clickable { onToggleMasterBoost() }
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = if (isActive) "ON" else "OFF",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun BoosterOverviewTab(
    state: TweakerUiState,
    onToggleMasterBoost: () -> Unit,
    onToggleStabilizer: () -> Unit,
    onToggleAdBlock: () -> Unit,
    onSelectProfile: (OptimizationProfile) -> Unit,
    onAutoOptimizeDns: () -> Unit
) {
    val strings = state.strings
    var selectedRangeChip by rememberSaveable { mutableIntStateOf(4) }
    val rangeChips = listOf("30S", "1M", "2M", "5M", "LIVE")
    val windowSize = when (selectedRangeChip) {
        0 -> 15
        1 -> 30
        2 -> 60
        3 -> 150
        else -> 24
    }
    val windowedSamples = state.pingHistory.takeLast(windowSize)
    val validPings = windowedSamples.filter { it.success }.map { it.latencyMs }
    val avgPing = if (validPings.isNotEmpty()) validPings.average() else null
    val pingText = state.currentPingMs?.toString() ?: "--"
    val stabilityRate = (100.0 - state.packetLossPercent).coerceIn(0.0, 100.0)
    val subStatus = if (avgPing != null) {
        String.format(
            Locale.US,
            "%s %.0f ms | %s",
            if (state.language == AppLanguage.ID) "rata-rata" else "avg",
            avgPing,
            state.selectedDns.primaryDns
        )
    } else {
        "${strings.measuring} | ${state.selectedDns.primaryDns}"
    }
    val privateDnsWarning = state.signalSnapshot.privateDnsHost

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Real Private DNS conflict banner when Android system DoT overrides local VpnService DNS
        if (privateDnsWarning != null) {
            item {
                CleanWhiteCard(borderColor = CoralAlert) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (state.language == AppLanguage.ID) {
                                "System Private DNS Aktif ($privateDnsWarning)"
                            } else {
                                "System Private DNS Active ($privateDnsWarning)"
                            },
                            color = CoralAlert,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (state.language == AppLanguage.ID) {
                                "Matikan DNS Pribadi di Pengaturan Android agar pemblokir iklan Universal AdShield dapat menyaring seluruh aplikasi."
                            } else {
                                "Set Android System Private DNS to Off/Automatic so Universal AdShield can filter in-app ad domains."
                            },
                            color = InkSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Hero Exposure-style Latency Area Chart Card
        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.metricLivePing,
                            color = InkSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (state.isDnsVpnActive) SoftEmeraldTint else SoftSecondarySurface)
                                .clickable { onToggleMasterBoost() }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (state.isDnsVpnActive) strings.turboActiveBadge else strings.orbTapBoost,
                                color = if (state.isDnsVpnActive) TrendEmerald else InkPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = pingText,
                            color = InkPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1).sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ms",
                            color = InkSecondary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = String.format(Locale.US, "%.0f%% OK", stabilityRate),
                            color = if (state.packetLossPercent < 5.0) TrendEmerald else CoralAlert,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = subStatus,
                            color = InkSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    SmoothBlueAreaChart(
                        samples = windowedSamples,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                    )

                    Spacer(Modifier.height(14.dp))

                    // Time-window pill selector row (1M, 5M, 15M, 1H, LIVE)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rangeChips.forEachIndexed { index, label ->
                            val isSelected = selectedRangeChip == index
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) SoftSecondarySurface else Color.Transparent)
                                    .clickable { selectedRangeChip = index }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) InkPrimary else InkSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoStatTile(
                        modifier = Modifier.weight(1f),
                        tag = "DNS",
                        tagBg = if (state.isAdBlockEnabled) TrendEmerald else VibrantRoyalBlue,
                        title = if (state.language == AppLanguage.ID) "Iklan Diblokir" else "Ads Blocked",
                        value = "${state.adsBlockedCount}",
                        badge = if (state.isAdBlockEnabled) "${state.loadedBlockRuleCount / 1000}k+ rules" else "OFF",
                        onClick = onToggleAdBlock
                    )
                    BentoStatTile(
                        modifier = Modifier.weight(1f),
                        tag = "RTT",
                        tagBg = VibrantRoyalBlue,
                        title = strings.metricJitter,
                        value = String.format(Locale.US, "%.1f", state.jitterMs),
                        badge = "ms",
                        onClick = onToggleStabilizer
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoStatTile(
                        modifier = Modifier.weight(1f),
                        tag = "LOCK",
                        tagBg = AccentPurple,
                        title = "Anti-Lag Lock",
                        value = if (state.isStabilizerActive) "ON" else "OFF",
                        badge = "${state.stabilizerHeartbeats} hb",
                        onClick = onToggleStabilizer
                    )
                    BentoStatTile(
                        modifier = Modifier.weight(1f),
                        tag = "LINK",
                        tagBg = DarkActionNavy,
                        title = strings.metricNetwork,
                        value = formatTransportLabel(state.signalSnapshot.transportKind, strings),
                        badge = "MTU ${state.customMtu}",
                        onClick = onToggleMasterBoost
                    )
                }
            }
        }

        item {
            Button(
                onClick = onToggleMasterBoost,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isDnsVpnActive) TrendEmerald else VibrantRoyalBlue,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (state.isDnsVpnActive) {
                        strings.orbHintActive(state.selectedDns.primaryDns, state.customMtu)
                    } else {
                        strings.orbTapBoost + " | Split-Route DNS"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        item {
            Text(
                text = strings.profilesHeading,
                color = InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }

        items(OptimizationProfile.entries) { profile ->
            val selected = state.selectedProfile == profile
            CleanWhiteCard(
                borderColor = if (selected) VibrantRoyalBlue else CrispBorder,
                onClick = { onSelectProfile(profile) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) SoftBlueTint else SoftSecondarySurface)
                    ) {
                        Text(
                            text = profile.name.take(2),
                            color = if (selected) VibrantRoyalBlue else InkSecondary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.localizedTitle(state.language),
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = profile.localizedSubtitle(state.language),
                            color = InkSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (selected) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(VibrantRoyalBlue)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ON",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Middle-screen inspired "DNS Latency Rank" podium (#2 Silver, #1 Gold, #3 Bronze) +
 * ranked list (#4, #5) + rounded pill bar chart.
 */
@Composable
private fun DnsRankPodiumTab(
    state: TweakerUiState,
    onToggleAdBlock: () -> Unit,
    onToggleShopeeRedirectLock: () -> Unit,
    onCustomDomainInputChange: (String) -> Unit,
    onAddCustomDomain: () -> Unit,
    onRemoveCustomDomain: (String) -> Unit,
    onSelectDns: (DnsProvider) -> Unit,
    onBenchmarkDns: (Boolean) -> Unit
) {
    val strings = state.strings
    val providers = state.dnsProviders
    val first = providers.getOrNull(0)
    val second = providers.getOrNull(1)
    val third = providers.getOrNull(2)
    val rest = if (providers.size > 3) providers.drop(3) else emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Universal All-Ads Sinkhole Card (62,500+ deduplicated root rules covering 110k+ hosts)
        item {
            CleanWhiteCard(
                borderColor = if (state.isAdBlockEnabled) TrendEmerald else CrispBorder
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAdBlock() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Universal AdShield (${String.format(Locale.US, "%,d", state.loadedBlockRuleCount)} Rules)",
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (state.language == AppLanguage.ID) {
                                    "Memblokir SEMUA kategori iklan sistem: aplikasi Android, browser, banner judi/slot, injeksi ISP (Uzone/Telkomsel), Shopee Ads, AdMob, Pangle & pelacak di IPv4/IPv6 + intersepsi DNS paksa."
                                } else {
                                    "Blocks ALL ad categories system-wide: Android apps, browsers, gambling/slot banners, ISP injectors, Shopee Ads, AdMob, Pangle & trackers across IPv4/IPv6 + hardcoded DNS interception."
                                },
                                color = InkSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = state.isAdBlockEnabled,
                            onCheckedChange = { onToggleAdBlock() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = TrendEmerald
                            )
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Strict Anti-Redirect Shopee Lockdown Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftSecondarySurface)
                            .clickable { onToggleShopeeRedirectLock() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.language == AppLanguage.ID) {
                                    "Mode Ketat: Blokir Pop-up Paksa Buka Aplikasi Shopee"
                                } else {
                                    "Strict Mode: Block Forced Shopee App Auto-Open"
                                },
                                color = InkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = if (state.language == AppLanguage.ID) {
                                    "Matikan sementara saat Anda ingin belanja di aplikasi Shopee"
                                } else {
                                    "Turn off temporarily when shopping inside the Shopee app"
                                },
                                color = InkSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.isShopeeRedirectLockEnabled,
                            onCheckedChange = { onToggleShopeeRedirectLock() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CoralAlert
                            )
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Custom User Blacklist Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.customDomainInput,
                            onValueChange = onCustomDomainInputChange,
                            placeholder = {
                                Text(
                                    text = if (state.language == AppLanguage.ID) {
                                        "Tambah domain blokir manual (cth: iklan.xyz)"
                                    } else {
                                        "Add custom domain to block (e.g. ads.xyz)"
                                    },
                                    fontSize = 12.sp,
                                    color = InkTertiary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VibrantRoyalBlue,
                                unfocusedBorderColor = CrispBorder,
                                focusedContainerColor = PureWhiteSurface,
                                unfocusedContainerColor = SoftSecondarySurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onAddCustomDomain,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkActionNavy,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = if (state.language == AppLanguage.ID) "Blokir" else "Block",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (state.customBlockedDomains.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        state.customBlockedDomains.take(8).forEach { dom ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "- $dom",
                                    color = InkPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (state.language == AppLanguage.ID) "Hapus" else "Remove",
                                    color = CoralAlert,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onRemoveCustomDomain(dom) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.smartDnsTitle,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Powered by TCP/53 Anycast Probe",
                                color = InkSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SoftBlueTint)
                                .clickable { onBenchmarkDns(true) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (state.isBenchmarkingDns) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = VibrantRoyalBlue
                                )
                            } else {
                                Text(
                                    text = "Scan",
                                    color = VibrantRoyalBlue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Top 3 Podium Cards: #2 Left, #1 Center, #3 Right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (second != null) {
                            PodiumResolverCard(
                                rank = 2,
                                medalColor = SilverMedal,
                                badgeTint = SoftPurpleTint,
                                badgeTextColor = AccentPurple,
                                provider = second,
                                isSelected = state.selectedDns.id == second.id,
                                onClick = { onSelectDns(second) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (first != null) {
                            PodiumResolverCard(
                                rank = 1,
                                medalColor = GoldMedal,
                                badgeTint = SoftBlueTint,
                                badgeTextColor = VibrantRoyalBlue,
                                provider = first,
                                isSelected = state.selectedDns.id == first.id,
                                onClick = { onSelectDns(first) },
                                modifier = Modifier.weight(1.08f)
                            )
                        }
                        if (third != null) {
                            PodiumResolverCard(
                                rank = 3,
                                medalColor = BronzeMedal,
                                badgeTint = Color(0xFFFEF3C7),
                                badgeTextColor = BronzeMedal,
                                provider = third,
                                isSelected = state.selectedDns.id == third.id,
                                onClick = { onSelectDns(third) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (rest.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        rest.forEachIndexed { idx, item ->
                            val rankNum = idx + 4
                            val isSelected = state.selectedDns.id == item.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) SoftBlueTint.copy(alpha = 0.5f) else Color.Transparent)
                                    .clickable { onSelectDns(item) }
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#$rankNum",
                                    color = InkSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.width(26.dp)
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFEF08A))
                                ) {
                                    Text(
                                        text = item.name.take(1),
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.name,
                                    color = InkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = item.primaryDns,
                                    color = InkSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = item.lastLatencyMs?.let { "${it}ms" } ?: "--",
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (state.language == AppLanguage.ID) "Total Kueri DNS Tersaring & Dipercepat" else "Filtered & Accelerated DNS Queries",
                        color = InkSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${state.acceleratedQueries}",
                        color = InkPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (state.language == AppLanguage.ID) {
                            "${state.adsBlockedCount} iklan diblokir | rute /32 lokal aktif"
                        } else {
                            "${state.adsBlockedCount} ads blocked | /32 split-route active"
                        },
                        color = TrendEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(16.dp))
                    RoundedPillBarChart(
                        values = providers.map { p ->
                            val lat = (p.lastLatencyMs ?: 30L).coerceIn(8L, 120L)
                            (130f - lat.toFloat()).coerceAtLeast(25f)
                        },
                        labels = providers.map { it.name.take(3).uppercase(Locale.ROOT) },
                        highlightedIndex = providers.indexOfFirst { it.id == state.selectedDns.id }.coerceAtLeast(0)
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumResolverCard(
    rank: Int,
    medalColor: Color,
    badgeTint: Color,
    badgeTextColor: Color,
    provider: DnsProvider,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) SoftBlueTint.copy(alpha = 0.45f) else SoftSecondarySurface.copy(alpha = 0.7f))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) VibrantRoyalBlue else CrispBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeTint)
        ) {
            Text(
                text = provider.name.take(2).uppercase(Locale.ROOT),
                color = badgeTextColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(medalColor)
        ) {
            Text(
                text = "$rank",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = provider.name.substringBefore(" "),
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1
        )
        Text(
            text = provider.lastLatencyMs?.let { "$it ms" } ?: provider.primaryDns,
            color = InkSecondary,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PingStabilizerTab(
    state: TweakerUiState,
    onToggleStabilizer: () -> Unit,
    onMtuChange: (Int) -> Unit,
    onMtuCommit: () -> Unit,
    onKeepAliveIntervalChange: (Long) -> Unit,
    onKeepAliveCommit: () -> Unit
) {
    val strings = state.strings
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanWhiteCard(
                borderColor = if (state.isStabilizerActive) TrendEmerald else CrispBorder
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.stabilizerTitle,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.stabilizerDesc,
                                color = InkSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.isStabilizerActive,
                            onCheckedChange = { onToggleStabilizer() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VibrantRoyalBlue,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = InkTertiary
                            )
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftSecondarySurface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.heartbeatsSent(state.stabilizerHeartbeats),
                            color = VibrantRoyalBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.dnsQueriesAccelerated(state.acceleratedQueries),
                            color = TrendEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.keepAliveIntervalTitle, color = InkPrimary, fontWeight = FontWeight.Bold)
                        Text("${state.keepAliveIntervalMs} ms", color = VibrantRoyalBlue, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(strings.keepAliveIntervalDesc, color = InkSecondary, fontSize = 12.sp)
                    Slider(
                        value = state.keepAliveIntervalMs.toFloat(),
                        onValueChange = { onKeepAliveIntervalChange(it.toLong()) },
                        onValueChangeFinished = onKeepAliveCommit,
                        valueRange = 800f..5000f,
                        colors = SliderDefaults.colors(
                            thumbColor = VibrantRoyalBlue,
                            activeTrackColor = VibrantRoyalBlue,
                            inactiveTrackColor = SoftBlueTint
                        )
                    )
                }
            }
        }

        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.mtuSizeTitle, color = InkPrimary, fontWeight = FontWeight.Bold)
                        Text("${state.customMtu} bytes", color = TrendEmerald, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(strings.mtuSizeDesc, color = InkSecondary, fontSize = 12.sp)
                    Slider(
                        value = state.customMtu.toFloat(),
                        onValueChange = { onMtuChange(it.toInt()) },
                        onValueChangeFinished = onMtuCommit,
                        valueRange = 1280f..1500f,
                        colors = SliderDefaults.colors(
                            thumbColor = TrendEmerald,
                            activeTrackColor = TrendEmerald,
                            inactiveTrackColor = SoftEmeraldTint
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun TurboDownloadTab(
    state: TweakerUiState,
    onUrlChange: (String) -> Unit,
    onStreamsChange: (Int) -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit
) {
    val strings = state.strings
    val dl = state.turboDownload
    val isRunning = dl.phase == TurboDownloadPhase.PROBING || dl.phase == TurboDownloadPhase.DOWNLOADING

    val statusText = when (dl.phase) {
        TurboDownloadPhase.IDLE -> strings.dlPhaseIdle
        TurboDownloadPhase.PROBING -> strings.dlPhaseProbing
        TurboDownloadPhase.DOWNLOADING -> strings.dlPhaseDownloading(dl.activeStreams)
        TurboDownloadPhase.COMPLETED -> strings.dlPhaseCompleted(dl.savedLocation ?: "Downloads/TweakerBoost")
        TurboDownloadPhase.FAILED -> strings.dlPhaseFailed(dl.errorMessage ?: "-")
        TurboDownloadPhase.CANCELLED -> strings.dlPhaseCancelled
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.dlTitle,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.dlDesc,
                        color = InkSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.downloadUrlInput,
                        onValueChange = onUrlChange,
                        enabled = !isRunning,
                        singleLine = true,
                        placeholder = {
                            Text(strings.dlUrlPlaceholder, color = InkTertiary, fontSize = 12.sp)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VibrantRoyalBlue,
                            unfocusedBorderColor = CrispBorder,
                            focusedTextColor = InkPrimary,
                            unfocusedTextColor = InkPrimary,
                            focusedContainerColor = SoftSecondarySurface,
                            unfocusedContainerColor = SoftSecondarySurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.dlStreamsLabel,
                            color = InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4, 8, 16).forEach { count ->
                                val selected = state.downloadStreamCount == count
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) VibrantRoyalBlue else SoftSecondarySurface)
                                        .clickable(enabled = !isRunning) { onStreamsChange(count) }
                                        .padding(horizontal = 13.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${count}x",
                                        color = if (selected) Color.White else InkPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (isRunning) {
                        OutlinedButton(
                            onClick = onCancelDownload,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.dlBtnCancel, color = CoralAlert, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onStartDownload,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VibrantRoyalBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.dlBtnStart, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dl.fileName.ifBlank { "Ready Transfer" },
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f Mbps", dl.speedMbps),
                            color = TrendEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { dl.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = VibrantRoyalBlue,
                        trackColor = SoftBlueTint
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val mbDone = dl.downloadedBytes / (1024.0 * 1024.0)
                        val mbTotal = if (dl.totalBytes > 0L) {
                            String.format(Locale.US, "%.1f / %.1f MB", mbDone, dl.totalBytes / (1024.0 * 1024.0))
                        } else {
                            String.format(Locale.US, "%.1f MB", mbDone)
                        }
                        Text(mbTotal, color = VibrantRoyalBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = String.format(Locale.US, "%.0f%%", dl.progressFraction * 100f),
                            color = InkPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (dl.segments.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        dl.segments.chunked(4).forEach { rowSegs ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowSegs.forEach { seg ->
                                    LinearProgressIndicator(
                                        progress = { seg.fraction },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(CircleShape),
                                        color = TrendEmerald,
                                        trackColor = SoftSecondarySurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftSecondarySurface)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (isRunning) strings.dlLocksActiveNote else statusText,
                            color = InkSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Right-screen inspired "Network Health Score" radial green tick-gauge (`/100`) +
 * clean throughput test & diagnostics cards.
 */
@Composable
private fun AuthorityScoreAndSpeedTab(
    state: TweakerUiState,
    onRunSpeedTest: () -> Unit
) {
    val strings = state.strings
    val st = state.speedTest
    val sig = state.signalSnapshot

    val hasRealPing = state.currentPingMs != null
    val rawPing = (state.currentPingMs ?: 120L).coerceIn(5L, 400L)
    val computedScore = if (!hasRealPing) {
        0.0
    } else {
        (100.0 - (rawPing - 5L) * 0.18 - state.jitterMs * 0.6 - state.packetLossPercent * 1.5)
            .coerceIn(0.0, 100.0)
    }

    val stageLabel = when (st.stage) {
        SpeedTestStage.READY -> strings.speedStageReady
        SpeedTestStage.PING -> strings.speedStagePing
        SpeedTestStage.DOWNLOAD -> strings.speedStageDownload
        SpeedTestStage.UPLOAD -> strings.speedStageUpload
        SpeedTestStage.DONE -> strings.speedStageDone
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CleanWhiteCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (state.language == AppLanguage.ID) "Skor Kualitas Jaringan" else "Network Quality Score",
                        color = InkSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))

                    Box(
                        contentAlignment = Alignment.BottomCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                    ) {
                        TickArcGauge(
                            score = computedScore.toFloat(),
                            modifier = Modifier
                                .size(width = 240.dp, height = 140.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", computedScore),
                                    color = InkPrimary,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = " /100",
                                    color = InkSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Ping %s | Jitter %.1f ms | Loss %.0f%%",
                                    state.currentPingMs?.let { "$it ms" } ?: "--",
                                    state.jitterMs,
                                    state.packetLossPercent
                                ),
                                color = if (state.packetLossPercent < 5.0) TrendEmerald else CoralAlert,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SoftSecondarySurface)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (state.language == AppLanguage.ID) {
                                "Sangat baik! Mengukur kualitas latensi, rendahnya jitter, dan kesiapan jalur koneksi Anda."
                            } else {
                                "Awesome. Measures your real-time routing latency, jitter consistency, and radio link readiness!"
                            },
                            color = InkSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Throughput Test Card
        item {
            CleanWhiteCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = strings.speedTestHeading,
                        color = InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.downloadLabel, color = InkSecondary, fontSize = 11.sp)
                            Text(
                                text = String.format(Locale.US, "%.1f", st.downloadMbps),
                                color = VibrantRoyalBlue,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Mbps", color = InkSecondary, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.uploadLabel, color = InkSecondary, fontSize = 11.sp)
                            Text(
                                text = String.format(Locale.US, "%.1f", st.uploadMbps),
                                color = TrendEmerald,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Mbps", color = InkSecondary, fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { st.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = VibrantRoyalBlue,
                        trackColor = SoftBlueTint
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stageLabel,
                        color = InkSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = onRunSpeedTest,
                        enabled = !st.isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VibrantRoyalBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (st.isRunning) strings.btnSpeedTestRunning else strings.btnSpeedTestStart,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Radio Diagnostics Card
        item {
            CleanWhiteCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = strings.diagHeading,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    DiagRow(
                        strings.diagTransport,
                        "${formatTransportLabel(sig.transportKind, strings)} (${sig.networkName})"
                    )
                    DiagRow(strings.diagLocalIp, sig.localIp)
                    DiagRow(strings.diagRssi, sig.rssiDbm?.let { "$it dBm" } ?: strings.diagSystemAuto)
                    DiagRow(strings.diagLinkSpeed, sig.linkSpeedMbps?.let { "$it Mbps" } ?: strings.diagDynamic)
                    DiagRow(strings.diagPrivateDns, sig.privateDnsHost ?: strings.diagPrivateDnsOff)
                    DiagRow(
                        strings.diagValidation,
                        if (sig.isValidated) strings.diagValidatedActive else strings.diagValidatedLimited
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanWhiteCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CrispBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickableMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Card(
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .then(clickableMod)
    ) {
        content()
    }
}

@Composable
private fun BentoStatTile(
    modifier: Modifier = Modifier,
    tag: String,
    tagBg: Color,
    title: String,
    value: String,
    badge: String,
    onClick: () -> Unit
) {
    CleanWhiteCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(15.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(tagBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = tag,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                color = InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    color = InkPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = badge,
                    color = TrendEmerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SmoothBlueAreaChart(
    samples: List<PingSample>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val valid = samples.filter { it.success }.map { it.latencyMs.toFloat() }
        if (valid.size < 2) {
            // Flat baseline while waiting for real physical RTT samples
            val midY = size.height * 0.65f
            drawLine(
                color = VibrantRoyalBlue.copy(alpha = 0.35f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val points = valid

        val maxVal = (points.maxOrNull() ?: 60f).coerceAtLeast(45f)
        val minVal = (points.minOrNull() ?: 5f).coerceAtMost(maxVal - 10f)
        val span = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = (v - minVal) / span
            val y = size.height * 0.82f - (norm * size.height * 0.68f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    VibrantRoyalBlue.copy(alpha = 0.22f),
                    VibrantRoyalBlue.copy(alpha = 0.0f)
                )
            )
        )

        drawPath(
            path = linePath,
            color = VibrantRoyalBlue,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun RoundedPillBarChart(
    values: List<Float>,
    labels: List<String>,
    highlightedIndex: Int
) {
    val maxVal = (values.maxOrNull() ?: 100f).coerceAtLeast(1f)
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(105.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceAtMost(32.dp.toPx())

            values.forEachIndexed { i, v ->
                val frac = (v / maxVal).coerceIn(0.22f, 1f)
                val barH = size.height * frac
                val left = i * slotW + (slotW - barW) / 2f
                val top = size.height - barH

                drawRoundRect(
                    color = if (i == highlightedIndex) VibrantRoyalBlue else SoftBlueTint,
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    color = if (idx == highlightedIndex) InkPrimary else InkSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (idx == highlightedIndex) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TickArcGauge(
    score: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val totalTicks = 36
        val activeTicks = ((score / 100f).coerceIn(0f, 1f) * totalTicks).toInt()
        val cx = size.width / 2f
        val cy = size.height * 0.94f
        val outerR = minOf(size.width / 2f, size.height * 0.9f)
        val innerR = outerR - 14.dp.toPx()

        for (i in 0 until totalTicks) {
            val angleDeg = 180.0 + (i.toDouble() / (totalTicks - 1).toDouble()) * 180.0
            val rad = angleDeg * (PI / 180.0)
            val start = Offset(
                x = cx + (innerR * cos(rad)).toFloat(),
                y = cy + (innerR * sin(rad)).toFloat()
            )
            val end = Offset(
                x = cx + (outerR * cos(rad)).toFloat(),
                y = cy + (outerR * sin(rad)).toFloat()
            )
            drawLine(
                color = if (i < activeTicks) TrendEmerald else Color(0xFFE2E8F0),
                start = start,
                end = end,
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun formatTransportLabel(kind: TransportKind, strings: AppStrings): String {
    return when (kind) {
        TransportKind.WIFI -> "Wi-Fi"
        TransportKind.CELLULAR -> "5G/4G"
        TransportKind.ETHERNET -> "LAN"
        TransportKind.OTHER -> strings.netOther
        TransportKind.OFFLINE -> strings.netOffline
        TransportKind.LIMITED -> strings.netLimited
        TransportKind.UNAVAILABLE -> strings.netUnavailable
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = InkSecondary, fontSize = 12.sp)
        Text(text = value, color = InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
