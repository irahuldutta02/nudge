package com.irahuldutta02.nudge.logic

import org.json.JSONObject

/** GitHub releases endpoint for this app. Only queried when the user taps "Check for updates". */
const val LATEST_RELEASE_URL = "https://api.github.com/repos/irahuldutta02/nudge/releases/latest"

/** "v1.2.3" or "1.2.3" as three numbers, or null when it is not a plain numeric version. */
fun parseVersion(text: String?): List<Int>? {
  val m = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$").find((text ?: "").trim()) ?: return null
  return m.groupValues.drop(1).map { it.toIntOrNull() ?: return null }
}

/** True when [latest] is a higher version than [current]. Unparseable versions never count as newer. */
fun isNewer(latest: String?, current: String?): Boolean {
  val a = parseVersion(latest) ?: return false
  val b = parseVersion(current) ?: return false
  for (i in 0 until 3) if (a[i] != b[i]) return a[i] > b[i]
  return false
}

data class Release(val version: String, val notes: String, val apkUrl: String, val sizeBytes: Long, val shaUrl: String, val pageUrl: String = "")

/** The release APK and its checksum file from a GitHub release payload, or null if either is missing. */
fun pickRelease(release: JSONObject?): Release? {
  if (release == null) return null
  val version = release.optString("tag_name").removePrefix("v")
  val assets = release.optJSONArray("assets") ?: return null
  val list = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
  val apk = list.firstOrNull { Regex("^Nudge-.*\\.apk$").matches(it.optString("name")) } ?: return null
  val sha = list.firstOrNull { it.optString("name") == apk.optString("name") + ".sha256" } ?: return null
  if (parseVersion(version) == null) return null
  return Release(
    version = version,
    notes = release.optString("body").trim(),
    apkUrl = apk.getString("browser_download_url"),
    sizeBytes = apk.optLong("size", 0),
    shaUrl = sha.getString("browser_download_url"),
    pageUrl = release.optString("html_url").ifEmpty { "https://github.com/irahuldutta02/nudge/releases/tag/v$version" },
  )
}

/** The checksum file holds "<hash>  <file name>"; returns the hash, or null if it is not one. */
fun parseChecksum(text: String?): String? {
  val hash = (text ?: "").trim().split(Regex("\\s+")).firstOrNull() ?: return null
  return if (Regex("^[0-9a-fA-F]{64}$").matches(hash)) hash.lowercase() else null
}
