package hu.aidstudio.promotion.ui.home

import androidx.compose.runtime.Composable
import hu.aidstudio.promotion.R
import hu.aidstudio.promotion.library.ProjectQrMaxPictures
import hu.aidstudio.promotion.platform.Context
import hu.aidstudio.promotion.platform.Uri


fun readProjectQrPicture(context: Context, uri: Uri): List<String> = uri.path?.let { hu.aidstudio.promotion.ios.IosHost.native?.qrCodes(it) }.orEmpty()

fun sendDeviceName(context: Context): String = platform.UIKit.UIDevice.currentDevice.name.take(64).ifBlank { "iPhone" }

fun sendWifiName(context: Context): String? = null

fun wifiSettings(context: Context): (() -> Unit)? = null

fun holdFastWifi(context: Context): () -> Unit = {}

fun sendHelp(): Pair<Int, Int?> = R.string.send_help_linux to null

fun openSendSettings() {}

object Updater {
    fun inApp(context: Context, source: UpdateSource): Boolean = false
    fun reveal(): Boolean = false
    fun signedLatest(source: UpdateSource, http: TrustedHttp, latest: String): Release? = null
}
