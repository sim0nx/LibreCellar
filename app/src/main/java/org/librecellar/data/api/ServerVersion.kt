package org.librecellar.data.api

import org.librecellar.data.model.ServerHealth

/**
 * API level of the server this app is built for. The server's `api_version` (GET /api/health) must
 * be exactly this; on any mismatch the app stays read-only. Bump it together with the server's
 * `backend.API_VERSION`, in the same release: app and server are always run at their latest version.
 */
const val REQUIRED_SERVER_API_VERSION = 1

/** Whether the server's API level matches the one this app is built for. */
sealed interface ServerCompatibility {
    data object Compatible : ServerCompatibility

    /** The server must be upgraded. */
    data class ServerTooOld(val serverVersion: String?) : ServerCompatibility

    /** The app must be updated. */
    data class AppTooOld(val serverVersion: String?) : ServerCompatibility

    companion object {
        fun of(health: ServerHealth): ServerCompatibility {
            val level = health.apiVersion
            return when {
                level == null || level < REQUIRED_SERVER_API_VERSION -> ServerTooOld(health.version)
                level > REQUIRED_SERVER_API_VERSION -> AppTooOld(health.version)
                else -> Compatible
            }
        }
    }
}

/** User-facing explanation of an incompatible server; null when compatible. */
val ServerCompatibility.problem: String?
    get() = when (this) {
        ServerCompatibility.Compatible -> null
        is ServerCompatibility.ServerTooOld ->
            "The LibreCellar server (${serverVersion ?: "version unknown"}) is too old for this app. " +
                "Upgrade the server to its latest version. Until then the app is read-only."
        is ServerCompatibility.AppTooOld ->
            "The LibreCellar server (${serverVersion ?: "version unknown"}) is newer than this app. " +
                "Update the app to its latest version. Until then the app is read-only."
    }
