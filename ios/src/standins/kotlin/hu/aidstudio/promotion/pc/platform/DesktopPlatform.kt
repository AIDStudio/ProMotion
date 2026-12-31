package hu.aidstudio.promotion.pc.platform

import java.io.File

object DesktopPlatform {
    val windows = false
    val mac = false
    val dataDir: File get() = hu.aidstudio.promotion.ios.IosOs.dataDir
    fun assets(): File = android.content.AssetManager.root()
}
