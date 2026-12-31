@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package hu.aidstudio.promotion.media

import hu.aidstudio.promotion.ios.*
import hu.aidstudio.promotion.ios.engine.*

internal object MotionTrackerJni {
    fun nativeCreate(points: DoubleArray, patchRadius: Int, searchRadius: Int, model: ByteArray): Long = jni { Java_app_absentmotion_media_MotionTracker_nativeCreate(jniEnv, null, d(points), patchRadius, searchRadius, b(model)) }
    fun nativeTrack(handle: Long, luma: ByteArray, width: Int, height: Int, out: DoubleArray): Boolean = jni { Java_app_absentmotion_media_MotionTracker_nativeTrack(jniEnv, null, handle, b(luma), width, height, d(out)).jni() }
    fun nativeRelease(handle: Long): Unit = jni { Java_app_absentmotion_media_MotionTracker_nativeRelease(jniEnv, null, handle) }
}
