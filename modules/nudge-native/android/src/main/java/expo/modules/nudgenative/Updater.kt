package expo.modules.nudgenative

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * In-app updates: downloads a release APK from this app's own GitHub releases, checks its SHA-256,
 * and hands it to Android's package installer, which asks the user to confirm. Android only accepts
 * the update if it is signed with the same key as the installed app.
 */
object Updater {
  private const val ALLOWED_PREFIX = "https://github.com/irahuldutta02/nudge/releases/download/"

  @Volatile var downloaded = 0L
  @Volatile var total = 0L

  private fun apkFile(ctx: Context) = File(File(ctx.cacheDir, "updates"), "update.apk")

  /** Downloads [url] and returns the file path. Throws if the URL, size or checksum is wrong. */
  fun download(ctx: Context, url: String, expectedSha256: String): String {
    require(url.startsWith(ALLOWED_PREFIX)) { "Refusing to download from an unexpected address." }
    require(Regex("[0-9a-fA-F]{64}").matches(expectedSha256)) { "The release has no valid checksum." }

    val file = apkFile(ctx)
    file.parentFile?.mkdirs()
    file.delete()
    downloaded = 0
    total = 0

    val digest = MessageDigest.getInstance("SHA-256")
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 15_000
    conn.readTimeout = 30_000
    conn.instanceFollowRedirects = true
    try {
      check(conn.responseCode == 200) { "The download failed (HTTP ${conn.responseCode})." }
      total = conn.contentLengthLong.coerceAtLeast(0)
      conn.inputStream.use { input ->
        file.outputStream().use { out ->
          val buf = ByteArray(64 * 1024)
          while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            digest.update(buf, 0, n)
            downloaded += n
          }
        }
      }
    } catch (e: Exception) {
      file.delete()
      throw e
    } finally {
      conn.disconnect()
    }

    val actual = digest.digest().joinToString("") { "%02x".format(it) }
    if (!actual.equals(expectedSha256, ignoreCase = true)) {
      file.delete()
      throw IllegalStateException("The downloaded file does not match its checksum, so it was discarded.")
    }
    return file.absolutePath
  }

  fun canInstall(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

  fun openInstallSettings(ctx: Context) {
    ctx.startActivity(
      Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
  }

  /** Streams the downloaded APK into an install session. Android then shows its own confirm screen. */
  fun install(ctx: Context) {
    val file = apkFile(ctx)
    check(file.exists()) { "There is no downloaded update to install." }
    val installer = ctx.packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
    params.setAppPackageName(ctx.packageName)
    val id = installer.createSession(params)
    installer.openSession(id).use { session ->
      file.inputStream().use { input ->
        session.openWrite("nudge-update", 0, file.length()).use { out ->
          input.copyTo(out)
          session.fsync(out)
        }
      }
      val intent = Intent(ctx, InstallReceiver::class.java).setPackage(ctx.packageName)
      val pending = PendingIntent.getBroadcast(
        ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
      )
      session.commit(pending.intentSender)
    }
  }
}

/** Receives the installer's result: shows the confirm screen, or remembers why it failed. */
class InstallReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      @Suppress("DEPRECATION")
      val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
      confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { context.startActivity(it) }
    } else if (status != PackageInstaller.STATUS_SUCCESS) {
      val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "The install failed."
      context.getSharedPreferences("nudge_prefs", Context.MODE_PRIVATE)
        .edit().putString("update_error", message).apply()
    }
  }
}
