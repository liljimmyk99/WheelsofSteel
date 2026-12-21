package com.wheelsofsteel.jukebox.NowPlaying.View.components

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.wheelsofsteel.jukebox.R
import kotlinx.coroutines.delay

/**
 * The official YouTube embedded player (IFrame API in a WebView), drawn on screen at 16:9 and never
 * smaller than 200 x 200 dp. Nothing is drawn over it: callers put controls and text *around* it.
 * No download, no audio-only mode, and the page is loaded with the cache off (YouTube rules, see docs/playback.md).
 *
 * [playing] is the manager's play/pause state; [onState] reports the player's own (a tap inside the
 * video can pause it), [onEnded] fires when the video finishes and [onFailed] gets a notice for the host when it
 * cannot play (not embeddable, no internet, or too slow to load) so the song is skipped.
 */
@SuppressLint("SetJavaScriptEnabled") // the IFrame player is JavaScript; the page only ever loads youtube.com
@Composable
fun YouTubePlayerView(
    videoId: String,
    playing: Boolean,
    onState: (playing: Boolean, positionMs: Long) -> Unit,
    onEnded: () -> Unit,
    onFailed: (notice: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val failure = stringResource(R.string.youtube_failed)
    val offline = stringResource(R.string.youtube_offline)
    val currentOnState by rememberUpdatedState(onState)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnFailed by rememberUpdatedState(onFailed)
    var ready by remember(videoId) { mutableStateOf(false) }
    var web by remember(videoId) { mutableStateOf<WebView?>(null) }
    val valid = VIDEO_ID.matches(videoId) // the id goes into a script, so only the exact YouTube format is allowed

    // Cannot play at once: bad id or no internet. Or the player never became ready (connection dropped while loading).
    LaunchedEffect(videoId) {
        if (!valid) currentOnFailed(failure)
        else if (!isOnline(context)) currentOnFailed(offline)
        else {
            delay(LOAD_TIMEOUT_MS)
            if (!ready) currentOnFailed(offline)
        }
    }
    // The connection drops while a video plays: skip it with a notice (YouTube needs internet).
    DisposableEffect(videoId) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) { Handler(Looper.getMainLooper()).post { currentOnFailed(offline) } }
        }
        manager.registerDefaultNetworkCallback(callback)
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    if (!valid) return

    // Only when the wanted state changes (not on every recomposition), so a pause made inside the player is not undone.
    LaunchedEffect(playing, web, ready) {
        web?.evaluateJavascript(if (playing) "window.p&&p.playVideo&&p.playVideo()" else "window.p&&p.pauseVideo&&p.pauseVideo()", null)
    }

    // Leaving the app or the screen turning off: pause right here. The playing-state effect above needs a recomposition frame,
    // which may not come while the app is in the background, and YouTube must never keep playing there.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { web?.evaluateJavascript("window.p&&p.pauseVideo&&p.pauseVideo()", null) }

    AndroidView(
        modifier = modifier.fillMaxWidth().widthIn(min = 200.dp).heightIn(min = 200.dp).aspectRatio16by9(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.mediaPlaybackRequiresUserGesture = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                // Never leave the player page (no ads or links opening inside it).
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                }
                addJavascriptInterface(Bridge(this, { ready = true }, { p, ms -> currentOnState(p, ms) }, { currentOnEnded() }, { currentOnFailed(failure) }), "Android")
                loadDataWithBaseURL(PLAYER_ORIGIN, playerPage(videoId), "text/html", "utf-8", null)
                web = this
            }
        },
        onRelease = { it.destroy() },
    )
}

/** Receives the player's events on a background thread and hands them to the main thread. */
private class Bridge(
    private val view: WebView,
    private val onReady: () -> Unit,
    private val onState: (Boolean, Long) -> Unit,
    private val onEnded: () -> Unit,
    private val onError: () -> Unit,
) {
    @JavascriptInterface fun ready() { view.post(onReady) }
    @JavascriptInterface fun state(code: Int, seconds: Double) {
        view.post {
            when (code) { // YT.PlayerState: 0 ended, 1 playing, 2 paused
                0 -> onEnded()
                1 -> onState(true, (seconds * 1000).toLong())
                2 -> onState(false, (seconds * 1000).toLong())
            }
        }
    }
    @JavascriptInterface fun error(code: Int) { view.post(onError) }
}

/** Forces the 16:9 shape while the min sizes above still keep it at least 200 x 200 dp. */
private fun Modifier.aspectRatio16by9(): Modifier = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = (width * 9 / 16).coerceAtLeast(constraints.minHeight)
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
private const val LOAD_TIMEOUT_MS = 15_000L

/** Identifies this app to YouTube (error 152/153 otherwise): a unique https origin from the application id, never youtube.com itself. */
private const val PLAYER_ORIGIN = "https://com.wheelsofsteel.jukebox"

/** The official IFrame player API page; [videoId] has already been checked against [VIDEO_ID]. */
private fun playerPage(videoId: String) = """
<!DOCTYPE html><html><head><style>html,body{margin:0;background:#000}iframe{border:0}</style></head><body><div id="player"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var p;
function onYouTubeIframeAPIReady() {
  p = new YT.Player('player', {
    width: window.innerWidth, height: window.innerHeight, videoId: '$videoId',
    playerVars: { autoplay: 1, playsinline: 1, rel: 0, origin: '$PLAYER_ORIGIN' },
    events: {
      onReady: function () { Android.ready(); },
      onStateChange: function (e) { Android.state(e.data, p.getCurrentTime()); },
      onError: function (e) { Android.error(e.data); }
    }
  });
}
window.addEventListener('resize', function () { if (p && p.setSize) p.setSize(window.innerWidth, window.innerHeight); });
</script></body></html>
"""
