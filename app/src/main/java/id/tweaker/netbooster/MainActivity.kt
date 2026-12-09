package id.tweaker.netbooster

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.tweaker.netbooster.ui.TweakerAppScreen
import id.tweaker.netbooster.ui.theme.TweakerNetBoosterTheme
import id.tweaker.netbooster.viewmodel.TweakerViewModel

class MainActivity : ComponentActivity() {

    private lateinit var vm: TweakerViewModel
    private var requestedTab by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        vm = ViewModelProvider(this)[TweakerViewModel::class.java]
        consumeSharedUrlIntent(intent)

        setContent {
            TweakerNetBoosterTheme {
                val state by vm.uiState.collectAsStateWithLifecycle()

                // Request runtime POST_NOTIFICATIONS on Android 13+ (API 33) for foreground service visibility
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ -> }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                // System VpnService consent dialog launcher
                val vpnConsentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        vm.startDnsOptimizerService()
                    }
                }

                TweakerAppScreen(
                    state = state,
                    initialTab = requestedTab,
                    onToggleLanguage = { vm.toggleLanguage() },
                    onToggleMasterBoost = {
                        if (state.isDnsVpnActive) {
                            vm.stopDnsOptimizerService()
                        } else {
                            val prepareIntent = VpnService.prepare(this@MainActivity)
                            if (prepareIntent != null) {
                                vpnConsentLauncher.launch(prepareIntent)
                            } else {
                                vm.startDnsOptimizerService()
                            }
                        }
                    },
                    onToggleStabilizer = { vm.togglePingStabilizer() },
                    onToggleAdBlock = { vm.toggleAdBlock() },
                    onToggleShopeeRedirectLock = { vm.toggleShopeeRedirectLock() },
                    onCustomDomainInputChange = { vm.updateCustomDomainInput(it) },
                    onAddCustomDomain = { vm.addCustomBlockedDomain() },
                    onRemoveCustomDomain = { vm.removeCustomBlockedDomain(it) },
                    onSelectProfile = { vm.selectProfile(it) },
                    onSelectDns = { vm.selectDnsProvider(it) },
                    onBenchmarkDns = { autoSelect -> vm.benchmarkAllDns(autoSelect) },
                    onMtuChange = { vm.updateMtu(it) },
                    onMtuCommit = { vm.commitMtuToRunningService() },
                    onKeepAliveIntervalChange = { vm.updateKeepAliveInterval(it) },
                    onKeepAliveCommit = { vm.commitKeepAliveIntervalToRunningService() },
                    onDownloadUrlChange = { vm.updateDownloadUrl(it) },
                    onDownloadStreamsChange = { vm.updateDownloadStreams(it) },
                    onStartTurboDownload = { vm.startTurboDownload() },
                    onCancelTurboDownload = { vm.cancelTurboDownload() },
                    onRunSpeedTest = { vm.runFullSpeedTest() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeSharedUrlIntent(intent)
    }

    private fun consumeSharedUrlIntent(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_SEND || incoming.type != "text/plain") return
        val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val extractedUrl = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
            .find(sharedText)?.value ?: return
        vm.updateDownloadUrl(extractedUrl)
        requestedTab = 3
    }
}
