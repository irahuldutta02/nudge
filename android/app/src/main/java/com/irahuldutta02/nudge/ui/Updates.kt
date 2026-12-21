package com.irahuldutta02.nudge.ui

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.irahuldutta02.nudge.BuildConfig
import com.irahuldutta02.nudge.Prefs
import com.irahuldutta02.nudge.Updater
import com.irahuldutta02.nudge.logic.LATEST_RELEASE_URL
import com.irahuldutta02.nudge.logic.Release
import com.irahuldutta02.nudge.logic.isNewer
import com.irahuldutta02.nudge.logic.parseChecksum
import com.irahuldutta02.nudge.logic.pickRelease
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

enum class UpdateStatus { IDLE, CHECKING, UPTODATE, NONE, AVAILABLE, DOWNLOADING, READY, ERROR }

/**
 * Update flow, only ever started by the user: check GitHub for a newer release, download it with a
 * checksum check, then hand it to Android's installer.
 */
@Stable
class UpdateController(private val ctx: Context, private val scope: CoroutineScope) {
  var status by mutableStateOf(UpdateStatus.IDLE)
    private set
  var release by mutableStateOf<Release?>(null)
    private set
  var downloaded by mutableStateOf(0L)
    private set
  var total by mutableStateOf(0L)
    private set
  var error by mutableStateOf<String?>(null)
    private set
  /** True while the user needs to allow installs from this app in system settings. */
  var needsInstallPermission by mutableStateOf(false)

  val currentVersion: String get() = BuildConfig.VERSION_NAME

  /** An install that Android rejected after we handed it over reports back here. */
  fun lookForInstallError() {
    Prefs.takeUpdateError(ctx)?.let {
      error = it
      status = UpdateStatus.ERROR
    }
  }

  private fun fail(e: Throwable) {
    error = if (e is SocketTimeoutException) "The connection timed out." else e.message ?: e.toString()
    status = UpdateStatus.ERROR
  }

  private fun get(url: String, api: Boolean = false): Pair<Int, String> {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 15_000
    conn.readTimeout = 15_000
    conn.instanceFollowRedirects = true
    // Only the API wants this header; GitHub's file downloads answer an error to it.
    if (api) conn.setRequestProperty("Accept", "application/vnd.github+json")
    try {
      val code = conn.responseCode
      val body = if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else ""
      return code to body
    } finally {
      conn.disconnect()
    }
  }

  fun check() {
    status = UpdateStatus.CHECKING
    error = null
    scope.launch {
      try {
        val (code, body) = withContext(Dispatchers.IO) { get(LATEST_RELEASE_URL, api = true) }
        if (code == 404) {
          status = UpdateStatus.NONE
          return@launch
        }
        if (code !in 200..299) error("GitHub answered with an error ($code).")
        val picked = pickRelease(JSONObject(body)) ?: error("The latest release has no installable file.")
        if (!isNewer(picked.version, currentVersion)) {
          status = UpdateStatus.UPTODATE
          return@launch
        }
        release = picked
        status = UpdateStatus.AVAILABLE
      } catch (e: Exception) {
        fail(e)
      }
    }
  }

  fun install() {
    if (!Updater.canInstall(ctx)) {
      needsInstallPermission = true
      return
    }
    scope.launch {
      try {
        withContext(Dispatchers.IO) { Updater.install(ctx) }
      } catch (e: Exception) {
        fail(e)
      }
    }
  }

  fun openInstallSettings() {
    needsInstallPermission = false
    Updater.openInstallSettings(ctx)
  }

  fun download() {
    val r = release ?: return
    status = UpdateStatus.DOWNLOADING
    error = null
    downloaded = 0
    total = r.sizeBytes
    val poll: Job = scope.launch {
      while (true) {
        delay(400)
        downloaded = Updater.downloaded
        if (Updater.total > 0) total = Updater.total
      }
    }
    scope.launch {
      try {
        val sha = withContext(Dispatchers.IO) {
          val (code, text) = get(r.shaUrl)
          if (code !in 200..299) error("Could not read the checksum for this release (HTTP $code).")
          parseChecksum(text) ?: error("The release's checksum file is not valid.")
        }
        withContext(Dispatchers.IO) { Updater.download(ctx, r.apkUrl, sha) }
        status = UpdateStatus.READY
        install()
      } catch (e: Exception) {
        fail(e)
      } finally {
        poll.cancel()
      }
    }
  }
}
