package tech.sociallink.myphonelock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import tech.sociallink.myphonelock.receiver.SessionExpiryReceiver
import tech.sociallink.myphonelock.ui.navigation.FocusLockNavGraph
import tech.sociallink.myphonelock.ui.theme.FocusLockTheme
import tech.sociallink.myphonelock.ui.viewmodel.AppSelectionViewModel
import tech.sociallink.myphonelock.ui.viewmodel.MainViewModel
import tech.sociallink.myphonelock.ui.viewmodel.SettingsViewModel
import tech.sociallink.myphonelock.ui.viewmodel.StatsViewModel

class MainActivity : ComponentActivity() {

    private val app: FocusLockApplication
        get() = application as FocusLockApplication

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(
            sessionEngine = app.sessionEngine,
            sessionRepository = app.sessionRepository,
            devicePolicyHelper = app.devicePolicyHelper,
            preferencesRepository = app.preferencesRepository
        )
    }

    private val appSelectionViewModel: AppSelectionViewModel by viewModels {
        AppSelectionViewModel.Factory(
            discoveryRepository = app.appDiscoveryRepository,
            preferencesRepository = app.preferencesRepository
        )
    }

    private val statsViewModel: StatsViewModel by viewModels {
        StatsViewModel.Factory(app.sessionRepository)
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(app.preferencesRepository)
    }

    private val sessionCompletedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            mainViewModel.reconcile(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FocusLockTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FocusLockNavGraph(
                        mainViewModel = mainViewModel,
                        appSelectionViewModel = appSelectionViewModel,
                        statsViewModel = statsViewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel.reconcile(this)

        val filter = IntentFilter(SessionExpiryReceiver.ACTION_SESSION_COMPLETED_BROADCAST)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(sessionCompletedReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(sessionCompletedReceiver, filter)
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(sessionCompletedReceiver)
        } catch (_: Exception) {}
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        mainViewModel.reconcile(this)
    }
}

