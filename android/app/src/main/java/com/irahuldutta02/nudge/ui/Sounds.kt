package com.irahuldutta02.nudge.ui

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri

object Sounds {
  /** The title of an alarm sound, or the system default's when [uri] is null. */
  fun title(ctx: Context, uri: String?): String? = try {
    val u = uri?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    RingtoneManager.getRingtone(ctx, u)?.getTitle(ctx)
  } catch (e: Exception) {
    null
  }
}
