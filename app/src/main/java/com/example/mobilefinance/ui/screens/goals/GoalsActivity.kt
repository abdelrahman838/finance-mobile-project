package com.example.mobilefinance.ui.screens.goals

import androidx.lifecycle.lifecycleScope
import com.example.mobilefinance.BuildConfig
import com.example.mobilefinance.data.remote.SupabaseClientProvider
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock

/**
 * Hosts the Flutter Goals screens (`goals_module/`).
 *
 * Flutter has no login of its own: it asks for the Supabase settings and the current session over
 * a MethodChannel. The other end is `goals_module/lib/bridge/host_bridge.dart`.
 */
class GoalsActivity : FlutterActivity() {

    private val refreshMutex = Mutex()

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "getConfig" -> result.success(
                        mapOf(
                            "url" to BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
                            "anonKey" to BuildConfig.SUPABASE_ANON_KEY.trim()
                        )
                    )
                    "getSession" -> sendSession(result)
                    else -> result.notImplemented()
                }
            }
    }

    private fun sendSession(result: MethodChannel.Result) {
        lifecycleScope.launch {
            try {
                val session = currentSession()
                val userId = session?.user?.id
                if (session == null || userId == null) {
                    result.error(NOT_AUTHENTICATED, "User is not logged in", null)
                } else {
                    result.success(mapOf("accessToken" to session.accessToken, "userId" to userId))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: RestException) {
                // Supabase refused to refresh the session, so the user has to log in again.
                result.error(NOT_AUTHENTICATED, "Session could not be refreshed", null)
            } catch (e: Exception) {
                result.error("SESSION_ERROR", e.message, null)
            }
        }
    }

    /** Refreshes an expired session first. Flutter may ask several times at once, hence the lock. */
    private suspend fun currentSession() = refreshMutex.withLock {
        val auth = SupabaseClientProvider.client.auth
        auth.awaitInitialization()
        val session = auth.currentSessionOrNull()
        if (session != null && session.expiresAt <= Clock.System.now()) {
            auth.refreshCurrentSession()
        }
        auth.currentSessionOrNull()
    }

    private companion object {
        const val CHANNEL = "mobilefinance/bridge"
        const val NOT_AUTHENTICATED = "NOT_AUTHENTICATED"
    }
}
