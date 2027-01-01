package dev.cluvex.zedsecure.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Status of CatNG's bundled Thefeed reader engine (`thefeed-client`). */
data class ThefeedStatus(
    val running: Boolean = false,
    val starting: Boolean = false,
    val url: String = "",
    val lastError: String = "",
    val dataDir: String = "",
)

/**
 * Hosts Thefeed, the DNS-only feed reader/messenger embedded in CatNG. The Android app runs the
 * client engine as a bundled executable and shows its loopback web UI in a WebView; the desktop
 * app does the same with the Windows build of the client and opens the loopback page in the
 * system browser.
 */
interface ThefeedTools {
    val supported: Boolean

    val status: StateFlow<ThefeedStatus>

    /** Starts the engine if needed and returns the loopback URL of its web UI. */
    fun start(): Result<String>

    fun stop()
}
