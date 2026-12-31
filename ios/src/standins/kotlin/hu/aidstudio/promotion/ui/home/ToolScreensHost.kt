package hu.aidstudio.promotion.ui.home

import hu.aidstudio.promotion.ios.fromSwift
import android.content.Desk
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.aidstudio.promotion.R
import hu.aidstudio.promotion.ai.AiDevice
import hu.aidstudio.promotion.ai.AiEnhance
import hu.aidstudio.promotion.ai.EnhanceOptions
import hu.aidstudio.promotion.ai.aiEstimate
import hu.aidstudio.promotion.ai.imageEstimateText
import hu.aidstudio.promotion.model.MediaDeclaration
import hu.aidstudio.promotion.model.XmlNode
import hu.aidstudio.promotion.tools.AudioJob
import hu.aidstudio.promotion.tools.Compressed
import hu.aidstudio.promotion.tools.GifJob
import hu.aidstudio.promotion.tools.MergeClip
import hu.aidstudio.promotion.tools.MergeJob
import hu.aidstudio.promotion.tools.PictureFormat
import hu.aidstudio.promotion.tools.PickedMedia
import hu.aidstudio.promotion.tools.PictureJob
import hu.aidstudio.promotion.tools.TrimJob
import hu.aidstudio.promotion.tools.VideoJob
import hu.aidstudio.promotion.tools.compressFolder
import hu.aidstudio.promotion.tools.compressPicture
import hu.aidstudio.promotion.tools.compressVideo
import hu.aidstudio.promotion.tools.convertPicture
import hu.aidstudio.promotion.tools.extractAudio
import hu.aidstudio.promotion.tools.makeGif
import hu.aidstudio.promotion.tools.mergeVideos
import hu.aidstudio.promotion.tools.outputName
import hu.aidstudio.promotion.tools.trimVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompressRun {
    var retry by mutableStateOf(false)
}

fun startCompress(work: ToolWork, run: CompressRun, media: PickedMedia, video: VideoJob?, picture: PictureJob?) {
    val context = Desk.context
    run.retry = false
    work.start { progress ->
        try {
            if (video != null) compressVideo(context, media, video) { fraction, retry ->
                if (run.retry != retry) run.retry = retry
                progress(fraction)
            } else compressPicture(context, media, checkNotNull(picture))
        } catch (e: OutOfMemoryError) {
            throw IllegalStateException(context.getString(R.string.compress_too_big))
        }
    }
}

fun startTrim(work: ToolWork, media: PickedMedia, job: TrimJob) = work.start { progress -> trimVideo(Desk.context, media, job, progress) }

fun startExtract(work: ToolWork, media: PickedMedia, jobs: List<AudioJob>) = work.start { progress -> extractAudio(Desk.context, media, jobs, progress) }

fun startGif(work: ToolWork, media: PickedMedia, job: GifJob) = work.start { progress -> makeGif(Desk.context, media, job, progress) }

fun startMerge(work: ToolWork, clips: List<MergeClip>, job: MergeJob) = work.start { progress -> mergeVideos(Desk.context, clips, job, progress) }

fun startConvert(work: ToolWork, media: PickedMedia, to: PictureFormat) = work.start { progress -> convertPicture(Desk.context, media, to, progress) }

fun startEnhance(work: ToolWork, media: PickedMedia, chosen: EnhanceOptions) {
    val context = Desk.context
    work.start { report ->
        withContext(Dispatchers.IO) {
            for (model in chosen.models) if (!model.installed(context)) model.download(context) { report(it * 0.1f) }
            val declaration = MediaDeclaration(XmlNode("media", mapOf("uri" to media.uri.toString(), "width" to "${media.source.width}", "height" to "${media.source.height}", "orientation" to "${media.rotation}")))
            val output = AiEnhance.image(context, media.uri.toString(), declaration, chosen, { fraction, _ -> withContext(Dispatchers.Main) { report(0.1f + fraction * 0.9f) } }, upright = true)
            try {
                val target = java.io.File(compressFolder(context).apply { mkdirs() }, outputName(media, "png", "enhanced"))
                output.file.copyTo(target, overwrite = true)
                Compressed(target, "image/png", false)
            } finally { output.file.delete() }
        }
    }
}

fun enhanceMissingBytes(options: EnhanceOptions): Long = options.models.filterNot { it.installed(Desk.context) }.sumOf { it.bytes }

@Throws(Exception::class)
suspend fun enhanceEstimate(options: EnhanceOptions, width: Int, height: Int, set: (String) -> Unit): Unit = fromSwift {
    val context = Desk.context
    val phone = AiDevice.phone(context)
    val gmac = options.gmacPerFrame(width, height)
    set(imageEstimateText(aiEstimate(phone, gmac, AiDevice.measured(options.model, phone.usesGpu))))
    AiDevice.benchmark(context, options.model)?.let { set(imageEstimateText(aiEstimate(phone, gmac, it))) }
}

fun collectToolHaptics(scope: kotlinx.coroutines.CoroutineScope, play: (Int) -> Unit): kotlinx.coroutines.Job = scope.launch {
    hu.aidstudio.promotion.tools.custom.ToolEffects.haptics.collect {
        play(when (it) {
            androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick -> 0
            androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick -> 1
            androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress -> 2
            else -> 3
        })
    }
}

fun defaultCustom() = hu.aidstudio.promotion.tools.CustomChoice()

fun defaultGif() = hu.aidstudio.promotion.tools.GifChoice()

fun defaultExtract() = hu.aidstudio.promotion.tools.ExtractChoice()

fun defaultEnhance() = EnhanceOptions(max = hu.aidstudio.promotion.platform.PlatformFeatures.desktop)

fun listTools(): List<hu.aidstudio.promotion.tools.custom.InstalledTool> = runCatching { hu.aidstudio.promotion.tools.custom.ToolStore(Desk.context).list() }.getOrDefault(emptyList())

@Throws(Exception::class)
suspend fun installTool(review: hu.aidstudio.promotion.tools.custom.Review): hu.aidstudio.promotion.tools.custom.InstalledTool =
    fromSwift(kotlinx.coroutines.Dispatchers.IO) { hu.aidstudio.promotion.tools.custom.installTool(Desk.context, review) }

@Throws(Exception::class)
suspend fun runUserTool(
    stop: hu.aidstudio.promotion.ios.SwiftStop, tool: hu.aidstudio.promotion.tools.custom.InstalledTool, values: Map<String, Any?>,
    project: hu.aidstudio.promotion.tools.custom.ToolProject?, progress: (Float) -> Unit, status: (String) -> Unit,
): hu.aidstudio.promotion.tools.custom.ToolEnd = fromSwift(stop.job) {
    hu.aidstudio.promotion.tools.custom.runTool(Desk.context, tool, hu.aidstudio.promotion.tools.custom.ToolStore(Desk.context), values, project, progress, status)
}

@Throws(Exception::class)
suspend fun downloadToolModel(
    stop: hu.aidstudio.promotion.ios.SwiftStop, tool: hu.aidstudio.promotion.tools.custom.InstalledTool, model: hu.aidstudio.promotion.tools.custom.ToolModel, progress: (Float) -> Unit,
): Unit = fromSwift(stop.job) { hu.aidstudio.promotion.tools.custom.toolModelDownload(Desk.context, tool, model, progress) }

@Throws(Exception::class)
suspend fun setToolEnabled(tool: hu.aidstudio.promotion.tools.custom.InstalledTool, on: Boolean) =
    fromSwift(kotlinx.coroutines.Dispatchers.IO) { hu.aidstudio.promotion.tools.custom.ToolStore(Desk.context).setEnabled(tool, on) }

@Throws(Exception::class)
suspend fun deleteTool(tool: hu.aidstudio.promotion.tools.custom.InstalledTool) =
    fromSwift(kotlinx.coroutines.Dispatchers.IO) { hu.aidstudio.promotion.tools.custom.removeTool(Desk.context, hu.aidstudio.promotion.tools.custom.ToolStore(Desk.context), tool) }

@Throws(Exception::class)
suspend fun saveToolSettings(tool: hu.aidstudio.promotion.tools.custom.InstalledTool, values: Map<String, Any?>) =
    fromSwift(kotlinx.coroutines.Dispatchers.IO) { hu.aidstudio.promotion.tools.custom.ToolSettings.save(Desk.context, tool, values) }

fun trimCopies(job: TrimJob): Boolean = job.copy

fun mergeCopies(job: MergeJob): Boolean = job.copy
