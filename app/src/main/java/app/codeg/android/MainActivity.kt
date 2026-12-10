package app.codeg.android

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import app.codeg.android.app.CodegApp
import app.codeg.android.core.common.AppForeground
import app.codeg.android.core.common.DeepLinkBus
import app.codeg.android.core.common.LocaleManager
import app.codeg.android.core.notify.TurnNotifier
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single-activity host. The whole UI is Compose; this activity enables
 * edge-to-edge and hosts the [CodegApp] root. [attachBaseContext] applies the
 * user-chosen app language (see [LocaleManager]); changing it calls `recreate()`.
 * Incoming `codeg://` deep links are dispatched to [DeepLinkBus]. Start/stop drive
 * [AppForeground] (the server event hub and version checks follow it).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var foreground: AppForeground

    /**
     * Asked once, on the first launch, and never again on its own: a refusal is an answer, and
     * the app works without it — [TurnNotifier] simply posts nothing. Android 13 and up is the
     * only version that asks; below it the manifest grant is enough.
     */
    private val askToNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { CodegApp() }
        DeepLinkBus.dispatch(intent?.data)
        maybeAskToNotify()
    }

    private fun maybeAskToNotify() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onStart() {
        super.onStart()
        foreground.onStart()
    }

    override fun onStop() {
        foreground.onStop(isChangingConfigurations)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinkBus.dispatch(intent.data)
    }
}
