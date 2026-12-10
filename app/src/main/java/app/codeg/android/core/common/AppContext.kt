package app.codeg.android.core.common

import android.content.Context
import java.lang.ref.WeakReference

/**
 * The application context, for the one job that needs a message but has no view to ask.
 *
 * An exception becomes a sentence in the ViewModel that caught it, long before anything draws
 * it — and that sentence belongs to the reader's language. Threading a `Context` into thirty
 * ViewModels to say "令牌无效或缺失" would be a lot of plumbing for a resource lookup, so the
 * application holds it here instead.
 *
 * Deliberately narrow: this is NOT a way to reach a Context from a composable (use
 * `LocalContext`) or from a repository (inject one). It exists for message mapping, and only
 * [app.codeg.android.core.network.userMessage] reads it.
 *
 * Held weakly, and null until the Application is created: a unit test that maps an error with
 * no Android framework gets the English fallback instead of a crash.
 */
object AppContext {
    private var ref: WeakReference<Context>? = null

    fun install(context: Context) {
        ref = WeakReference(context.applicationContext)
    }

    /** The application context, or null before [install] (a unit test, a preview). */
    fun orNull(): Context? = ref?.get()
}
