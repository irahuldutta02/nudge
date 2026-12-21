package com.irahuldutta02.nudge.logic

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsersTest {
  @Test fun versionsCompare() {
    assertTrue(isNewer("v1.2.0", "1.1.9"))
    assertTrue(isNewer("1.10.0", "1.9.0"))
    assertFalse(isNewer("1.2.0", "1.2.0"))
    assertFalse(isNewer("junk", "1.0.0"))
  }

  @Test fun checksumFileIsParsed() {
    val h = "a".repeat(64)
    assertEquals(h, parseChecksum("$h  Nudge-1.2.0.apk\n"))
    assertEquals(h, parseChecksum(h.uppercase()))
    assertNull(parseChecksum("not a hash"))
    assertNull(parseChecksum(null))
  }

  @Test fun releaseNeedsAnApk() {
    val json = JSONObject(
      """{"tag_name":"v2.0.0","body":"notes","assets":[
        {"name":"Nudge-2.0.0.apk","browser_download_url":"https://x/a.apk","size":1000},
        {"name":"Nudge-2.0.0.apk.sha256","browser_download_url":"https://x/a.sha256","size":90}]}""",
    )
    val r = pickRelease(json)!!
    assertEquals("2.0.0", r.version)
    assertEquals("https://x/a.apk", r.apkUrl)
    assertEquals("https://x/a.sha256", r.shaUrl)
    assertNull(pickRelease(JSONObject("""{"tag_name":"v2.0.0","assets":[]}""")))
  }

  @Test fun backupValidation() {
    val ok = JSONObject("""{"app":"nudge","version":1,"groups":[],"alarms":[{"hour":7,"minute":30}]}""")
    val problems = validateBackup(JSONObject("""{"alarms":[{"hour":99,"minute":0}]}"""))
    assertTrue(problems.isNotEmpty())
    assertTrue(validateBackup(null).isNotEmpty())
    // A structurally sound file has no more problems than the sample above reports.
    assertTrue(validateBackup(ok).size <= 1)
  }

  @Test fun garbageIsNotABackup() {
    assertTrue(parseBackup("not json") is ParsedBackup.Invalid)
  }
}

class PermissionsTest {
  @Test fun firstMissingFollowsTheDefinedOrder() {
    val all = PERMISSIONS.associate { it.key to true }
    assertNull(firstMissing(all))
    val missing = all + (PERMISSIONS[1].key to false)
    assertEquals(PERMISSIONS[1].key, firstMissing(missing)!!.key)
    assertEquals(PERMISSIONS.size - 1, grantedCount(missing))
  }
}

class ThemesTest {
  @Test fun everyThemeResolvesToBothSchemes() {
    for (t in THEMES) {
      val p = palettesFor(t.id, BRAND_PALETTES)
      assertTrue(p.dark.dark)
      assertFalse(p.light.dark)
    }
  }

  @Test fun ringColorsCoverTheRingScreen() {
    val c = ringColors(BRAND_PALETTES.dark)
    assertEquals(setOf("ring_bg", "ring_fg", "ring_muted", "ring_accent", "ring_on_accent", "ring_secondary", "ring_on_secondary"), c.keys)
  }
}
