package hu.aidstudio.promotion.pc

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.util.prefs.Preferences
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import hu.aidstudio.promotion.model.Scene
import hu.aidstudio.promotion.pc.engine.DesktopEngine
import hu.aidstudio.promotion.pc.platform.DesktopPlatform
import hu.aidstudio.promotion.desk.DeskApp
import hu.aidstudio.promotion.desk.DeskAppState
import hu.aidstudio.promotion.desk.DeskBack
import hu.aidstudio.promotion.desk.DeskFiles
import hu.aidstudio.promotion.desk.DeskExportMini
import hu.aidstudio.promotion.desk.DeskInstance
import hu.aidstudio.promotion.desk.DeskOpen
import hu.aidstudio.promotion.desk.DeskOs
import hu.aidstudio.promotion.desk.DeskTaskbar
import hu.aidstudio.promotion.desk.DeskTyping
import hu.aidstudio.promotion.desk.DeskWindow
import hu.aidstudio.promotion.export.DeskExports
import hu.aidstudio.promotion.export.ExportRun
import hu.aidstudio.promotion.export.exportRange
import kotlinx.coroutines.runBlocking
import hu.aidstudio.promotion.desk.DeskKeys
import hu.aidstudio.promotion.desk.DeskMenus
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.roundToInt

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    System.getProperty("am.startMarker")?.let { runCatching { File(it).delete() } }
    if ("--mcp" in args) { hu.aidstudio.promotion.pc.mcp.runMcp(); System.exit(0); return }
    if (args.firstOrNull() == hu.aidstudio.promotion.engine.GpuGuard.PROBE) { hu.aidstudio.promotion.engine.GpuGuard.probeChild(); return }
    if (args.firstOrNull() == hu.aidstudio.promotion.export.EncoderGuard.PROBE) { hu.aidstudio.promotion.export.EncoderGuard.probeChild(); return }
    hu.aidstudio.promotion.desk.DeskMemory.tune()
    System.setProperty("apple.awt.application.appearance", "system")
    hu.aidstudio.promotion.ui.home.localFeed()?.let { hu.aidstudio.promotion.ui.home.Updates.source = it }
    hu.aidstudio.promotion.ui.home.localCommunity()?.let { hu.aidstudio.promotion.library.CommunityFeed.source = it }
    when (args.firstOrNull()) {
        "--warmup" -> { warmup(); return }
        "--scene-check" -> { sceneCheck(); return }
        "--render-check" -> { renderCheck(); return }
        "--render" -> {
            val source = File(args[1])
            DesktopEngine(DesktopPlatform.assets(), System.getProperty("am.repo")?.let(::File)).use { engine ->
                val scene = Scene.parse(source.readText())
                engine.setScene(scene, source.parentFile)
                val cap = args.getOrNull(4)?.toIntOrNull()?.takeIf { it > 0 } ?: 1200
                val scale = minOf(1.0, cap.toDouble() / maxOf(scene.width, scene.height))
                ImageIO.write(engine.render(args.getOrNull(3)?.toIntOrNull() ?: 0, (scene.width * scale).roundToInt(), (scene.height * scale).roundToInt()), "png", File(args[2]))
                println("Effects loaded: ${engine.definitions.size - engine.loadErrors.size}; failures: ${engine.loadErrors}")
            }
            return
        }
        "--export-video" -> {
            val source = File(args[1])
            val target = File(args[2])
            val startMs = args.getOrNull(3)?.toIntOrNull() ?: 0
            val endMs = args.getOrNull(4)?.toIntOrNull() ?: 0
            val fps = args.getOrNull(5)?.toIntOrNull() ?: 0
            val shortSide = args.getOrNull(6)?.toIntOrNull() ?: 0
            val context = android.content.Desk.context
            val engine = hu.aidstudio.promotion.engine.EngineThread(background = 0xFF000000.toInt(), context = context)
            try {
                val parsed = Scene.parse(source.readText())
                val scene = if (startMs > 0 || endMs != 0) parsed.exportRange(startMs, if (endMs == 0) parsed.totalTime else endMs) else parsed
                val base = hu.aidstudio.promotion.export.defaultSettings(hu.aidstudio.promotion.export.ExportKind.Video, scene)
                val settings = base.copy(
                    fps = if (fps > 0) fps else base.fps,
                    shortSide = if (shortSide > 0) shortSide else base.shortSide,
                )
                var lastPercent = -1
                val result = runBlocking {
                    hu.aidstudio.promotion.export.Exporter(context, engine, hu.aidstudio.promotion.export.MediaStoreExport(context))
                        .export(hu.aidstudio.promotion.export.ExportKind.Video, scene, settings, 0, target.nameWithoutExtension) { p ->
                            val pct = (p * 100).roundToInt()
                            if (pct != lastPercent) {
                                lastPercent = pct
                                println("AMExport $pct%")
                            }
                        }
                }
                val produced = result.uris.firstOrNull()?.toFile() ?: error("export produced no file")
                target.parentFile?.mkdirs()
                produced.copyTo(target, overwrite = true)
                println("AMExport done: ${target.absolutePath}")
            } finally {
                engine.close()
            }
            return
        }
    }
    java.util.Locale.setDefault(hu.aidstudio.promotion.desk.Strings.locale)
    val files = DeskOpen.fromArguments(args)
    if (!DeskInstance.claim(files)) return
    runCatching { hu.aidstudio.promotion.engine.GpuGuard.start() }
    runCatching { hu.aidstudio.promotion.export.EncoderGuard.start() }
    DeskOpen.offer(files)
    DeskOpen.listenForFiles()
    DeskInstance.serve { DeskOpen.offer(it); DeskOpen.raise() }
    Runtime.getRuntime().addShutdownHook(Thread { DeskOs.stopTools(); runCatching { hu.aidstudio.promotion.pc.mcp.McpLocks.hold(null) } })
    hu.aidstudio.promotion.Tier.hashCode()
    hu.aidstudio.promotion.desk.DeskWrap.install()
    application {
        val prefs = remember { Preferences.userNodeForPackage(DesktopPlatform::class.java) }
        val placed = remember {
            val saved = if (prefs.getInt("windowWidth", 0) > 0) java.awt.Rectangle(prefs.getInt("windowX", 0), prefs.getInt("windowY", 0), prefs.getInt("windowWidth", 0), prefs.getInt("windowHeight", 0)) else null
            val (screens, primary) = DeskWindow.screens()
            DeskWindow.place(saved, screens, primary, 800, 560)
        }
        val state = rememberWindowState(
            placement = if (prefs.getBoolean("windowMaximized", false)) WindowPlacement.Maximized else WindowPlacement.Floating,
            position = WindowPosition(placed.x.dp, placed.y.dp), width = placed.width.dp, height = placed.height.dp,
        )
        val desk = remember { DeskAppState() }
        val scope = rememberCoroutineScope()
        remember { desk.quitNow = { hu.aidstudio.promotion.ui.home.UpdateInstall.rearm(); exitApplication() } }
        LaunchedEffect(desk.settings.discordStatus) { DiscordPresence.enable(desk.settings.discordStatus) }
        LaunchedEffect(desk.editor?.projectId) { hu.aidstudio.promotion.pc.mcp.McpLocks.hold(desk.editor?.projectId) }
        LaunchedEffect(desk.settings.dragPastEdge) { hu.aidstudio.promotion.desk.DeskWrap.edges.on = desk.settings.dragPastEdge && hu.aidstudio.promotion.platform.PlatformFeatures.dragPastEdge }
        LaunchedEffect(DeskOpen.raised.intValue) { if (DeskOpen.raised.intValue > 0) desk.hidden = false }
        DisposableEffect(Unit) {
            val platform = runCatching { java.awt.Desktop.getDesktop().takeIf { java.awt.Desktop.isDesktopSupported() && it.isSupported(java.awt.Desktop.Action.APP_QUIT_HANDLER) } }.getOrNull()
            platform?.setQuitHandler { _, response ->
                if (ExportRun.running) { response.cancelQuit(); desk.requestQuit() }
                else scope.launch { if (desk.shutdown()) { hu.aidstudio.promotion.ui.home.UpdateInstall.rearm(); response.performQuit() } else { response.cancelQuit(); desk.afterClose = desk.quitNow } }
            }
            val reopen = object : java.awt.desktop.AppReopenedListener { override fun appReopened(e: java.awt.desktop.AppReopenedEvent) { desk.hidden = false } }
            val events = runCatching { java.awt.Desktop.getDesktop().takeIf { java.awt.Desktop.isDesktopSupported() && it.isSupported(java.awt.Desktop.Action.APP_EVENT_REOPENED) } }.getOrNull()
            events?.addAppEventListener(reopen)
            onDispose { runCatching { platform?.setQuitHandler(null) }; runCatching { events?.removeAppEventListener(reopen) } }
        }
        LaunchedEffect(DeskExports.running, (DeskExports.fraction * 100).toInt()) { DeskTaskbar.progress(if (DeskExports.running) (DeskExports.fraction * 100).toInt() else null) }
        if (desk.hidden) Window(onCloseRequest = desk::requestQuit, title = "ProMotion", state = rememberWindowState(position = WindowPosition(Alignment.Center), width = 460.dp, height = 220.dp), resizable = false) {
            remember(window) { DeskWindow.secondary(window) }
            DeskExportMini(desk)
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.window.LocalWindowExceptionHandlerFactory provides hu.aidstudio.promotion.pc.engine.NativeLoad.errors) { Window(onCloseRequest = desk::requestQuit, visible = !desk.hidden, title = "ProMotion", state = state,
            onPreviewKeyEvent = { it.type == KeyEventType.KeyDown && it.key == Key.Escape && DeskTyping.active == 0 && DeskBack.back() || DeskKeys.handle(desk, it) },
            onKeyEvent = { it.type == KeyEventType.KeyDown && it.key == Key.Escape && DeskTyping.active > 0 && DeskBack.back() || hu.aidstudio.promotion.desk.DeskGlobalKeys.handle(desk, it) }) {
            DeskFiles.window = window
            LaunchedEffect(window, hu.aidstudio.promotion.desk.DeskScale.percent) {
                val factor = hu.aidstudio.promotion.desk.DeskScale.percent / 100f
                window.minimumSize = java.awt.Dimension((820 * factor).roundToInt(), (560 * factor).roundToInt())
            }
            remember(window) { DeskWindow.attach(window) }
            LaunchedEffect(window) { hu.aidstudio.promotion.desk.copyDrops(window) }
            if (DeskOs.mac) DeskMenus(desk)
            DisposableEffect(window) {
                val listener = object : ComponentAdapter() {
                    private fun save() {
                        if (!window.isShowing || window.extendedState != java.awt.Frame.NORMAL) return
                        prefs.putInt("windowWidth", window.width); prefs.putInt("windowHeight", window.height)
                        prefs.putInt("windowX", window.x); prefs.putInt("windowY", window.y)
                    }
                    override fun componentMoved(e: ComponentEvent) = save()
                    override fun componentResized(e: ComponentEvent) = save()
                }
                val maximized = java.awt.event.WindowStateListener { prefs.putBoolean("windowMaximized", it.newState and java.awt.Frame.MAXIMIZED_BOTH == java.awt.Frame.MAXIMIZED_BOTH) }
                window.addComponentListener(listener)
                window.addWindowStateListener(maximized)
                onDispose { window.removeComponentListener(listener); window.removeWindowStateListener(maximized) }
            }
            hu.aidstudio.promotion.ui.theme.ThemeFadeHost { hu.aidstudio.promotion.ui.theme.FollowSystemTheme(desk.settings); hu.aidstudio.promotion.ui.theme.UiFontHost(desk.settings) { DeskApp(desk) } }
        } }
    }
}
