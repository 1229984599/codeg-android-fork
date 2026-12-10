package app.codeg.android

import android.app.Application
import app.codeg.android.core.common.AppContext
import app.codeg.android.core.notify.TurnNotifier
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point. [@HiltAndroidApp][HiltAndroidApp] triggers Hilt's
 * code generation and creates the application-level dependency container.
 */
@HiltAndroidApp
class CodegApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // The one context the error-message mapping reaches for. See [AppContext].
        AppContext.install(this)
        // Registered up front so the channel's name and description are in the language the
        // app starts in: a channel created later takes whatever language is active at that
        // moment, and the system remembers it for good.
        TurnNotifier.ensureChannel(this)
    }
}
