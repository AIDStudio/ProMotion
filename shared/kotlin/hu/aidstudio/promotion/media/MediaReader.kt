package hu.aidstudio.promotion.media

import android.content.SharedPreferences
import hu.aidstudio.promotion.platform.Context
import hu.aidstudio.promotion.platform.PlatformFeatures

internal const val FFAMP_PREF = "mediaFfamp"

internal fun ffampChosen(settings: SharedPreferences): Boolean = PlatformFeatures.desktop || settings.getBoolean(FFAMP_PREF, true)

object MediaReader {
    @Volatile private var chosen: Boolean? = null

    fun ffamp(context: Context): Boolean =
        chosen ?: (PlatformFeatures.ffamp && ffampChosen(context.getSharedPreferences("settings", Context.MODE_PRIVATE))).also { chosen = it }
}
