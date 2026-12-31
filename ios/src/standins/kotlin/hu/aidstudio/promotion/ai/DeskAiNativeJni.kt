@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package hu.aidstudio.promotion.ai

import hu.aidstudio.promotion.ios.*
import hu.aidstudio.promotion.ios.engine.*

internal object DeskAiNativeJni {
    fun nativeCutoutPixels(handle: Long, pixels: IntArray, width: Int, height: Int, size: Int): Int = jni { Java_app_absentmotion_ai_DeskAiNative_nativeCutoutPixels(jniEnv, null, handle, i(pixels), width, height, size) }
    fun nativeCaptionCpu(): Boolean = jni { Java_app_absentmotion_ai_DeskAiNative_nativeCaptionCpu(jniEnv, null).jni() }
}
