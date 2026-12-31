package hu.aidstudio.promotion.ios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import hu.aidstudio.promotion.compat.oldAlightImport
import hu.aidstudio.promotion.compat.withReimportTipShown
import hu.aidstudio.promotion.ui.home.embedTemplate
import hu.aidstudio.promotion.R
import hu.aidstudio.promotion.editor.EditorState
import hu.aidstudio.promotion.editor.PreviewCache
import hu.aidstudio.promotion.engine.EngineThread
import hu.aidstudio.promotion.globalState
import hu.aidstudio.promotion.library.AppSettings
import hu.aidstudio.promotion.library.CrashLogs
import hu.aidstudio.promotion.library.DiskThread
import hu.aidstudio.promotion.library.ProjectSaver
import hu.aidstudio.promotion.library.ProjectStore
import hu.aidstudio.promotion.library.Recovery
import hu.aidstudio.promotion.library.stoppableImport
import hu.aidstudio.promotion.model.Scene
import hu.aidstudio.promotion.ui.editor.MediaPicks
import hu.aidstudio.promotion.ui.home.HomeChrome
import hu.aidstudio.promotion.ui.home.WhatsNewNotes
import hu.aidstudio.promotion.ui.onboarding.FirstRun
import hu.aidstudio.promotion.ui.onboarding.ONBOARDING_DONE
import hu.aidstudio.promotion.ui.theme.Am
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
class IosAppState {
    val context = android.content.Desk.context
    val store = ProjectStore(context)
    val isPad = platform.UIKit.UIDevice.currentDevice.userInterfaceIdiom == platform.UIKit.UIUserInterfaceIdiomPad ||
        Platform.isDebugBinary && platform.Foundation.NSUserDefaults.standardUserDefaults.stringForKey("pad") != null
    init { hu.aidstudio.promotion.ui.theme.Themes.device = if (isPad) "tablet" else "phone" }
    val settings = AppSettings(context)
    private val recovery = Recovery(File(context.filesDir, "recovery"))
    private val engineMade = lazy { EngineThread(background = Am.PreviewBg.toArgb(), context = context) { false } }
    val engine by engineMade

    fun freeMemory() {
        CrashLogs.memoryWarning(15)
        PreviewCache.trim(15)
        hu.aidstudio.promotion.media.dropThumbnails()
        hu.aidstudio.promotion.ui.editor.dropVideoThumbnails()
        hu.aidstudio.promotion.ui.editor.dropShapeIcons()
        if (!hu.aidstudio.promotion.export.ExportRun.running && engineMade.isInitialized()) engine.trimMemory()
        kotlinx.coroutines.CoroutineScope(Dispatchers.Default).launch { System.gc() }
    }
    var editor by mutableStateOf<EditorState?>(null)
    var opening by globalState { mutableStateOf(false) }
    var openFailed by mutableStateOf<String?>(null)
    var saveFailed by mutableStateOf(false)
    var closeAnyway = false
    var recovered by mutableStateOf<hu.aidstudio.promotion.library.RecoveryOffer?>(null)
    var crashed by mutableStateOf<hu.aidstudio.promotion.ui.home.CrashRow?>(null)
    var menuPage by mutableStateOf<MenuPage?>(null)
    var sharedFiles by mutableStateOf<List<File>>(emptyList())
    var projectsChanged by globalState { mutableIntStateOf(0) }
    private val closeLock = Mutex()
    private val migration by lazy { hu.aidstudio.promotion.compat.EffectMigration.read(context) }
    val addedEffects = hu.aidstudio.promotion.ui.editor.effects.AddedEffectImport(context) { engine }
    private val templates = hu.aidstudio.promotion.library.TemplateStore(context)
    var imported by mutableStateOf<List<hu.aidstudio.promotion.library.ImportReport>>(emptyList())
    var importFailed by mutableStateOf<String?>(null)
    var projectLinkInput by mutableStateOf<String?>(null)
    var exportingFromList by mutableStateOf<Scene?>(null)
    var editingTemplate by mutableStateOf<String?>(null)
    var whatsNew by mutableStateOf<hu.aidstudio.promotion.ui.home.WhatsNew?>(null)
    var firstRun by mutableStateOf<FirstRun?>(null)
    var historyFor by mutableStateOf<HistoryFor?>(null)

    init {
        afterUpdate()
        hu.aidstudio.promotion.ui.home.DeviceSend.importer = { file -> importFiles(listOf(android.net.Uri.fromFile(file)), fromLink = true) }
        hu.aidstudio.promotion.ui.home.DeviceSend.opener = { id -> scope?.launch { open(id) } }
        hu.aidstudio.promotion.ui.home.DeviceSend.changed = { projectsChanged++ }
    }

    fun afterUpdate() {
        val existingUser = settings.onboarding >= ONBOARDING_DONE ||
            !settings.whatsNewSeen.isNullOrEmpty() ||
            File(context.filesDir, "projects").list()?.isNotEmpty() == true
        if (existingUser) {
            if (settings.onboarding < ONBOARDING_DONE) settings.onboarding = ONBOARDING_DONE
            if (!settings.lookChosen) settings.lookChosen = true
        }
        firstRun = FirstRun.of(settings, null)
        whatsNew = WhatsNewNotes.pending(context, settings)
    }

    fun onboarded() {
        firstRun = null
        hu.aidstudio.promotion.ui.tutorial.Tutorial.firstRunFinished(settings)
        if (whatsNew == null) whatsNew = WhatsNewNotes.pending(context, settings)
    }

    fun readNews() {
        whatsNew = null
        WhatsNewNotes.seen(context, settings)
    }

    var packUpdate by mutableStateOf<hu.aidstudio.promotion.library.PackUpdate?>(null)

    fun findPackUpdate() {
        scope?.launch {
            packUpdate = withContext(Dispatchers.IO) {
                runCatching { hu.aidstudio.promotion.library.PackUpdates.check(context, hu.aidstudio.promotion.effects.EffectCatalog(hu.aidstudio.promotion.effects.AddedEffectStore(context).definitions())) }.getOrNull()
            }
        }
    }

    fun answerPackUpdate(found: hu.aidstudio.promotion.library.PackUpdate, update: Boolean) {
        packUpdate = null
        if (!update) return hu.aidstudio.promotion.library.PackUpdates.skip(context, found.item)
        scope?.launch {
            try {
                val file = withContext(Dispatchers.IO) { hu.aidstudio.promotion.library.CommunityClient(context.cacheDir).download(found.item) }
                addedEffects.pickCommunity(file, found.item, found.changed.map { it.id }.toSet())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, context.getString(hu.aidstudio.promotion.R.string.added_effect_community_unreachable), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    fun openTemplate(id: String) {
        if (!opening && editor == null) editingTemplate = id
    }

    suspend fun projectFromTemplate(scene: Scene) {
        if (opening) return
        opening = true
        val id = try { withContext(Dispatchers.IO) { templates.createProject(scene, store) } }
        catch (e: java.io.IOException) {
            android.widget.Toast.makeText(context, context.getString(hu.aidstudio.promotion.R.string.home_create_project_failed), android.widget.Toast.LENGTH_LONG).show()
            return
        } finally { opening = false }
        editingTemplate = null
        projectsChanged++
        open(id)
    }

    suspend fun embed(state: EditorState, template: Scene) {
        if (opening) return
        opening = true
        val local = try { withContext(Dispatchers.IO) { templates.localize(template, store.mediaDir(state.projectId)) } }
        catch (e: java.io.IOException) {
            android.widget.Toast.makeText(context, context.getString(hu.aidstudio.promotion.R.string.template_add_failed), android.widget.Toast.LENGTH_LONG).show()
            return
        } finally { opening = false }
        state.embedTemplate(local, context.getString(hu.aidstudio.promotion.R.string.template))
        hu.aidstudio.promotion.ui.home.EmbedRequest.templateId = null
    }

    fun installPicks() {
        android.net.NetWatch.start()
        hu.aidstudio.promotion.platform.MobileData.install(context)
        hu.aidstudio.promotion.ui.editor.MediaPicks.install(
            this,
            { IosPick.media(0, true) { hu.aidstudio.promotion.ui.editor.MediaPicks.addPictures(it) } },
            { IosPick.files(hu.aidstudio.promotion.ui.editor.MediaPicks.FileTypes.toList(), true) { hu.aidstudio.promotion.ui.editor.MediaPicks.addPictures(it) } },
            { IosPick.files(listOf("audio/*"), true) { hu.aidstudio.promotion.ui.editor.MediaPicks.addSounds(it) } },
        ) { editor?.projectId }
        IosFolders.start()
        IosSideButtons.watch()
        if (isPad) IosDesk.watch()
        scope?.launch(Dispatchers.IO) { runCatching { IosPick.forgetOld() } }
        scope?.launch(Dispatchers.IO) { hu.aidstudio.promotion.export.DeskEncoders.seedReport(context) }
    }

    @Throws(Exception::class)
    suspend fun exportFromList(id: String): Unit = fromSwift {
        if (editor != null || opening) return@fromSwift
        exportingFromList = load(id)
    }

    suspend fun importHomeFiles(uris: List<android.net.Uri>, assets: Boolean): List<hu.aidstudio.promotion.i18n.UiText> {
        val batch = hu.aidstudio.promotion.library.HomeImportBatch(assets, context)
        importFiles(uris, batch)
        return batch.messages()
    }

    private suspend fun takeEffectFiles(uris: List<android.net.Uri>): List<android.net.Uri> {
        val (effects, rest) = withContext(Dispatchers.IO) { uris.map { it to hu.aidstudio.promotion.effects.readAddedEffectUri(context, it) }.partition { it.second != null } }
        addedEffects.present(effects.mapNotNull { it.second })
        return rest.map { it.first }
    }

    suspend fun importFiles(
        uris: List<android.net.Uri>, homeBatch: hu.aidstudio.promotion.library.HomeImportBatch? = null, asProjects: Boolean = false, fromLink: Boolean = false,
    ): List<hu.aidstudio.promotion.library.ImportReport> {
        val projects = if (homeBatch != null) uris else takeEffectFiles(uris)
        if (projects.isEmpty()) return emptyList()
        val progress = kotlin.coroutines.coroutineContext[hu.aidstudio.promotion.library.LinkProgressReporter]
        val reports = ArrayList<hu.aidstudio.promotion.library.ImportReport>()
        var presetsAdded = 0
        var linkFailure: String? = null
        val overlay = !opening && !fromLink && homeBatch == null
        if (overlay) opening = true
        try {
            withContext(Dispatchers.IO) {
                val job = coroutineContext[kotlinx.coroutines.Job]!!
                val importer = hu.aidstudio.promotion.library.Importer.forApp(context, store, asElement = homeBatch?.assets)
                val presets = hu.aidstudio.promotion.library.PresetStore(context)
                for (uri in projects) try {
                    val items = importer.import(
                        onProgress = { fraction ->
                            progress?.report(hu.aidstudio.promotion.library.LinkImportUpdate(fraction = fraction * 0.88f))
                        },
                        fileName = hu.aidstudio.promotion.library.importFileName(context, uri),
                    ) { context.contentResolver.openInputStream(uri)?.stoppableImport(job) }
                    withContext(Dispatchers.Main) { addedEffects.confirmImported(items, store) }
                    reports += items.map { it.copy(bundledEffects = emptyMap()) }.mapNotNull {
                        if (homeBatch != null) it
                        else if (it.community?.preset == true && presets.adopt(store, it.id, templates::localize) != null) null.also { presetsAdded++ }
                        else if (!it.template) it else if (asProjects) it.copy(template = false) else templates.adopt(store, it.id, engine)?.let { id -> it.copy(id = id) } ?: it.copy(template = false)
                    }
                    if (fromLink) {
                        reports.lastOrNull()?.let { report ->
                            progress?.report(
                                hu.aidstudio.promotion.library.LinkImportUpdate(
                                    fraction = 0.92f,
                                    title = report.title,
                                    detail = report.community?.creator?.takeIf { it.isNotBlank() },
                                    template = report.template,
                                    report = report,
                                ),
                            )
                        }
                    }
                    homeBatch?.success(uri)
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) {
                    android.util.Log.w("AMImport", "cannot import $uri", e)
                    val reason = (e as? hu.aidstudio.promotion.library.ImportFailed)?.text?.resolve(context) ?: e.message ?: context.getString(hu.aidstudio.promotion.R.string.library_err_unsupported_type)
                    if (homeBatch != null) homeBatch.failure(uri, reason) else if (fromLink) linkFailure = linkFailure ?: reason else importFailed = reason
                }
            }
        } finally { if (overlay) opening = false; projectsChanged++ }
        if (presetsAdded > 0) android.widget.Toast.makeText(context, context.getString(hu.aidstudio.promotion.R.string.community_added_preset), android.widget.Toast.LENGTH_SHORT).show()
        if (reports.isNotEmpty() && !fromLink && homeBatch == null) imported = reports
        var drawn = false
        for (report in reports) if (!report.template) {
            val scene = withContext(Dispatchers.IO) { store.load(report.id)?.also { engine.fonts?.fetchMissing(it) } } ?: continue
            if (fromLink) {
                val sizeBytes = withContext(Dispatchers.IO) { uris.firstOrNull()?.path?.let { File(it).length() } ?: 0L }
                progress?.report(
                    hu.aidstudio.promotion.library.LinkImportUpdate(
                        fraction = 0.95f,
                        title = scene.title,
                        detail = hu.aidstudio.promotion.ui.home.linkSceneDetails(scene, sizeBytes, report.community?.creator),
                    ),
                )
            }
            drawn = saveThumbnail(scene, scene.totalTime / 2, report.id) || drawn
            if (fromLink) {
                progress?.report(
                    hu.aidstudio.promotion.library.LinkImportUpdate(
                        fraction = 0.99f,
                        thumbnail = store.thumbnailFile(report.id).takeIf { it.exists() },
                    ),
                )
            }
        } else if (fromLink) {
            val scene = withContext(Dispatchers.IO) { templates.load(report.id) }
            if (scene != null) {
                val sizeBytes = withContext(Dispatchers.IO) { uris.firstOrNull()?.path?.let { File(it).length() } ?: 0L }
                progress?.report(
                    hu.aidstudio.promotion.library.LinkImportUpdate(
                        fraction = 0.96f,
                        title = scene.title,
                        detail = hu.aidstudio.promotion.ui.home.linkSceneDetails(scene, sizeBytes, report.community?.creator),
                        thumbnail = withContext(Dispatchers.IO) { templates.list().firstOrNull { it.id == report.id }?.thumbnail },
                    ),
                )
            }
        }
        if (drawn) projectsChanged++
        linkFailure?.let { throw hu.aidstudio.promotion.library.ProjectLinkImportFailure(it) }
        return reports
    }

    private suspend fun saveThumbnail(scene: Scene, timeMs: Int, id: String): Boolean {
        val longSide = maxOf(scene.width, scene.height, 1)
        return engine.stillPng(scene, scene.thumbnailTime(timeMs), (512 * scene.width / longSide).coerceAtLeast(1), (512 * scene.height / longSide).coerceAtLeast(1), store.thumbnailFile(id))
    }

    suspend fun openFiles(files: List<File>, ask: Boolean = false) {
        val projectKinds = setOf("absproj", "amproj", "xml", "fla", "abmfx", "json", "zip", "psd", "psb", "fcpxml", "edl", "otio", "drp", "drt", "lottie")
        val (projects, media) = files.partition { it.extension.lowercase() in projectKinds }
        if (projects.isNotEmpty()) {
            val single = importFiles(projects.map(android.net.Uri::fromFile)).singleOrNull()?.takeIf { !it.template && it.sections.isEmpty() && it.community == null }
            if (single != null && editor == null) { imported = emptyList(); open(single.id) }
        }
        if (media.isEmpty()) return
        val state = editor
        when {
            state != null -> queueShared(state.projectId, media)
            ask && withContext(Dispatchers.IO) { store.list().any { !it.isElement } } -> sharedFiles += media
            else -> newProjectWith(media)?.let { queueShared(it, media) }
        }
    }

    val sharedCount: Int get() {
        val kinds = sharedFiles.map { context.contentResolver.getType(android.net.Uri.fromFile(it)).orEmpty().substringBefore('/') }.toSet()
        return when (kinds.singleOrNull()) {
            "video" -> R.plurals.share_videos
            "image" -> R.plurals.share_pictures
            "audio" -> R.plurals.share_sounds
            else -> R.plurals.share_files
        }
    }

    fun openShared(project: String?) {
        val media = sharedFiles
        if (media.isEmpty() || editor != null || opening) return
        sharedFiles = emptyList()
        scope?.launch {
            if (project != null) open(project)
            val id = if (project == null) newProjectWith(media) else editor?.projectId
            if (id == null) sharedFiles = media else queueShared(id, media)
        }
    }

    private fun queueShared(project: String, media: List<File>) = hu.aidstudio.promotion.ui.editor.MediaPicks.addShared(
        project, media.map(android.net.Uri::fromFile).map { it to context.contentResolver.getType(it).orEmpty() }.sortedBy { it.second.startsWith("audio/") },
    )

    private suspend fun newProjectWith(media: List<File>): String? {
        val first = media.first()
        val visual = media.firstNotNullOfOrNull { f -> context.contentResolver.getType(android.net.Uri.fromFile(f))?.takeIf { it.startsWith("video/") || it.startsWith("image/") && it != "image/svg+xml" }?.let { f to it } }
        val fitted = visual?.let { (f, type) -> hu.aidstudio.promotion.media.mediaDeclaration(context, android.net.Uri.fromFile(f), type) }
            ?.takeIf { it.width > 0 && it.height > 0 && (!it.type.startsWith("video/") || it.duration > 0) }
            ?.let { runCatching { hu.aidstudio.promotion.ui.home.mediaProject(first.nameWithoutExtension, it) }.getOrNull() }
        val scene = fitted ?: hu.aidstudio.promotion.ui.home.Form(settings.newProject, emptyList(), hu.aidstudio.promotion.ui.home.DefaultNames(context), false).apply { name = first.nameWithoutExtension }.scene()
        val id = try { withContext(Dispatchers.IO) { store.create(scene) } } catch (e: java.io.IOException) { toast(R.string.home_create_project_failed); return null }
        projectsChanged++
        open(id)
        return id
    }

    @Throws(Exception::class)
    suspend fun load(id: String, manageOpening: Boolean = true): Scene? = fromSwift {
        if (manageOpening) opening = true
        var tip = false
        try {
            withContext(DiskThread.dispatcher) {
                runCatching { store.snapshot(id) }
                store.load(id)
            }?.let { scene ->
                withContext(Dispatchers.IO) {
                    hu.aidstudio.promotion.model.ShapeCatalog.load(context)
                    migration.migrate(hu.aidstudio.promotion.library.MediaRelink.relink(context, scene)).scene
                        .let { if (it.oldAlightImport()) it.withReimportTipShown().also { tip = true } else it }
                        .also { if (it != scene) runCatching { store.save(id, it) } }
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Throwable) { android.util.Log.e("AMStore", "cannot open project $id", e); null }
        finally { if (manageOpening) opening = false }.also {
            if (it == null) openFailed = id
            if (tip) android.widget.Toast.makeText(context, hu.aidstudio.promotion.R.string.alight_reimport_tip, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    @Throws(Exception::class)
    suspend fun open(id: String): Unit = fromSwift {
        if (editor != null || opening) return@fromSwift
        opening = true
        try {
            val scene = load(id, manageOpening = false) ?: return@fromSwift
            addedEffects.confirmMissing(scene, id)
            val saver = ProjectSaver(id, store, recovery, failed = { Main.post { android.widget.Toast.makeText(context, hu.aidstudio.promotion.R.string.home_save_project_failed, android.widget.Toast.LENGTH_SHORT).show() } })
            val opened = EditorState(id, scene, store, engine, settings, saver)
            editor = opened
            scope?.launch(Dispatchers.IO) { engine.fonts?.fetchMissing(opened.project) { kotlinx.coroutines.delay(60_000); editor === opened } }
            CrashLogs.opened(scene)
        } finally {
            opening = false
        }
    }

    fun leave() { scope?.launch { runCatching { close() } } }

    fun keepUnsaved() { runCatching { editor?.let { recovery.write(it.projectId, it.project) } } }

    suspend fun checkRecovery() {
        recovered = withContext(DiskThread.dispatcher) { runCatching { recovery.pending(store) }.getOrNull() }
    }

    private suspend fun checkCrash() {
        crashed = withContext(DiskThread.dispatcher) { runCatching { CrashLogs.collect(context) }.getOrNull() }?.let { hu.aidstudio.promotion.ui.home.closedRow(it) }
    }

    fun crashSeen() {
        crashed?.let { CrashLogs.markShown(context, it.entry.time) }
        crashed = null
    }

    fun outdated(): hu.aidstudio.promotion.ui.home.Outdated? =
        hu.aidstudio.promotion.ui.home.outdatedHint(settings.autoUpdateCheck, hu.aidstudio.promotion.ui.home.Updates.installed(context), settings.newestVersion, settings.newestLink)

    private val idle: Boolean get() = editor == null && !opening && editingTemplate == null && exportingFromList == null && firstRun == null &&
        androidx.lifecycle.AppLifecycle.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)

    private suspend fun lookAfterStorage() {
        kotlinx.coroutines.delay(15_000)
        androidx.compose.runtime.snapshotFlow { idle }.first { it }
        settings.autoBackupUri?.let(android.net.Uri::parse)?.lastPathSegment?.let { name ->
            settings.autoBackupUri = android.net.Uri.fromFile(File(IosOs.exports, name)).toString()
        }
        hu.aidstudio.promotion.ui.home.autoBackupIfDue(context, settings)
        hu.aidstudio.promotion.library.sweepStorageDaily(context, keepMedia = true)
    }

    fun answerRecovery(offer: hu.aidstudio.promotion.library.RecoveryOffer, restore: Boolean) {
        recovered = null
        scope?.launch {
            val done = withContext(DiskThread.dispatcher) {
                runCatching { if (restore) recovery.restore(store, offer) else recovery.discard(store, offer) }
                    .onFailure { android.util.Log.e("AMStore", "cannot answer the recovery of ${offer.id}", it) }.isSuccess
            }
            projectsChanged++
            when {
                !done -> android.widget.Toast.makeText(context, context.getString(hu.aidstudio.promotion.R.string.home_restore_edits_failed), android.widget.Toast.LENGTH_LONG).show()
                restore -> open(offer.id)
                else -> checkRecovery()
            }
        }
    }

    private val openLock = Mutex()
    var scope: kotlinx.coroutines.CoroutineScope? = null

    fun openLater(files: List<File>) { scope?.launch { openLock.withLock { openFiles(files, ask = true) } } }

    private fun toast(text: Int) = android.widget.Toast.makeText(context, context.getString(text), android.widget.Toast.LENGTH_LONG).show()

    @Throws(Exception::class)
    suspend fun collectMedia(id: String): Unit = fromSwift {
        if (opening) return@fromSwift
        opening = true
        val result = try {
            withContext(Dispatchers.IO) {
                runCatching {
                    store.load(id)?.let { scene ->
                        hu.aidstudio.promotion.library.MediaKeeper(store, { uri -> context.contentResolver.openInputStream(android.net.Uri.parse(uri)) })
                            .collect(id, hu.aidstudio.promotion.library.MediaRelink.relink(context, scene)).also {
                                if (it.copied > 0) {
                                    store.snapshot(id)
                                    store.save(id, it.scene)
                                }
                            }
                    }
                }.getOrNull()
            }
        } finally { opening = false }
        projectsChanged++
        when {
            result == null -> toast(R.string.home_collect_unreadable_project)
            result.copied == 0 && result.unreadable == 0 && !result.noSpace -> toast(if (result.scene.media.any { result.scene.isMissing(it.uri) }) R.string.home_collect_missing else R.string.home_collect_already_kept)
            else -> android.widget.Toast.makeText(context, listOfNotNull(
                result.copied.takeIf { it > 0 }?.let { context.resources.getQuantityString(R.plurals.home_collect_copied, it, it.toString()) },
                result.unreadable.takeIf { it > 0 }?.let { context.resources.getQuantityString(R.plurals.home_collect_could_not_read, it, it.toString()) },
                context.getString(R.string.home_collect_storage_full).takeIf { result.noSpace },
            ).joinToString(" "), android.widget.Toast.LENGTH_LONG).show()
        }
    }

    @Throws(Exception::class)
    suspend fun deleteDamaged(id: String): Unit = fromSwift {
        historyFor = null
        withContext(Dispatchers.IO) { store.delete(id, context.getExternalFilesDir(null)?.resolve("ai")) }
        projectsChanged++
    }

    @Throws(Exception::class)
    suspend fun restoreVersion(id: String, version: hu.aidstudio.promotion.library.ProjectVersions.Version): Unit = fromSwift {
        historyFor = null
        val state = editor?.takeIf { it.projectId == id }
        if (state != null) {
            state.playing = false
            state.commitTyping()
            state.endGesture()
            state.historyOpen = false
            opening = true
        }
        val failure = try {
            val saved = state == null || withContext(Dispatchers.IO) { runCatching { state.saver.flush().get() }.isSuccess && !state.saver.failing }
            if (!saved) java.io.IOException("cannot save edits before restoring $id")
            else withContext(DiskThread.dispatcher) { runCatching { store.restore(id, version) }.exceptionOrNull() }
        } finally { if (state != null) opening = false }
        if (failure == null && state != null && editor === state) {
            state.saver.cancel()
            closeLock.withLock {
                PreviewCache.remove()
                engine.audio?.release()
                withContext(NonCancellable) { runCatching { engine.forgetMedia() } }
                editor = null
            }
            projectsChanged++
            open(id)
            return@fromSwift
        }
        projectsChanged++
        toast(
            if (failure == null) R.string.home_version_restored
            else if (failure is ProjectStore.DamagedVersion) R.string.home_restore_version_damaged
            else R.string.home_restore_version_failed,
        )
    }

    @Throws(Exception::class)
    suspend fun close() = fromSwift {
        closeLock.withLock {
            val state = editor ?: return@withLock
            state.playing = false
            PreviewCache.remove()
            state.commitTyping()
            state.endGesture()
            state.leaveGroups()
            val scene = state.scene
            withContext(Dispatchers.IO) { runCatching { state.saver.flush().get() } }
            if (state.saver.failing && !closeAnyway) {
                saveFailed = true
                return@withLock
            }
            closeAnyway = false
            try {
                state.saver.snapshot(scene)
                engine.audio?.release()
                val longSide = maxOf(scene.width, scene.height, 1)
                engine.stillPng(scene, scene.thumbnailTime(state.timeMs), (512 * scene.width / longSide).coerceAtLeast(1), (512 * scene.height / longSide).coerceAtLeast(1), store.thumbnailFile(state.projectId))
            } finally {
                withContext(NonCancellable) { runCatching { engine.forgetMedia() } }
                editor = null
                projectsChanged++
                Reads.forget()
            }
        }
    }

    fun begin() {
        val main = kotlinx.coroutines.MainScope()
        scope = main
        installPicks()
        hu.aidstudio.promotion.desk.DeskShortcuts.reload()
        IosHooks.start(this, main)
        IosHost.takeWaiting().takeIf { it.isNotEmpty() }?.let(::openLater)
        main.launch { checkRecovery(); checkCrash() }
        main.launch { lookAfterStorage() }
        main.launch(Dispatchers.IO) {
            runCatching { hu.aidstudio.promotion.export.MediaStoreExport(context).discardAbandoned() }
            runCatching { hu.aidstudio.promotion.library.sweepStaleTemps(context.filesDir, context.cacheDir) }
            runCatching { hu.aidstudio.promotion.ai.AiModel.dropReplaced(context) }
        }
        main.launch {
            androidx.compose.runtime.snapshotFlow { firstRun }.first { it == null }
            IosSamples.install(store, context) { projectsChanged++ }
        }
        main.launch {
            androidx.compose.runtime.snapshotFlow { editor to MediaPicks.waiting }.collect { (state, waiting) -> if (state != null && waiting > 0) MediaPicks.deliver(state, context) }
        }
    }
}

class HistoryFor(val id: String, val title: String, val damaged: Boolean)

object IosHost {
    var native: IosNative? = null
    var state: IosAppState? = null
    private val waiting = ArrayList<File>()

    fun opened(paths: List<String>) = Main.post {
        val app = state
        val files = paths.map(::File)
        if (app == null) waiting += files else app.openLater(files)
    }

    fun takeWaiting(): List<File> = waiting.toList().also { waiting.clear() }

    var onChrome: ((Boolean) -> Unit)? = null

    fun useSystemBar() {
        hu.aidstudio.promotion.ui.editor.MusicLibrary.open = {
            IosPick.music { uris -> if (uris.isNotEmpty()) { hu.aidstudio.promotion.ui.editor.MediaPicks.forgetTarget(); hu.aidstudio.promotion.ui.editor.MediaPicks.addSounds(uris) } }
        }
    }

    fun galleryChanged() = Main.post {
        IosGallery.forget()
        android.content.ContentResolver.notifyLibraryChanged()
    }

    fun showPage(page: Int) = Main.post { hu.aidstudio.promotion.ui.home.HomeChrome.page = page }

    fun startProject() = Main.post { hu.aidstudio.promotion.ui.home.HomeChrome.newAsked = true }

    fun labels(): List<String> = listOf("home_tab_projects", "home_tab_community", "home_tab_templates", "home_tab_tools", "settings_help", "home_new_project").map { Strings.byName(it) ?: it }

    fun allowLandscape(): Boolean = state?.settings?.allowLandscape
        ?: android.content.Desk.context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).getBoolean("allowLandscape", false)
    fun exportTitle(): String = Strings.get(hu.aidstudio.promotion.export.ExportRun.title)
    fun exportProgress(): Float = hu.aidstudio.promotion.export.ExportRun.progress
    fun exportSucceeded(): Boolean = hu.aidstudio.promotion.export.ExportRun.outcome == true
    fun cancelExport() = Main.post { hu.aidstudio.promotion.export.ExportRun.cancel() }
    fun exportNotice(): String? = when (hu.aidstudio.promotion.export.ExportRun.outcome) {
        null -> null
        true -> Strings.get(hu.aidstudio.promotion.R.string.export_notify_done)
        false -> Strings.get(if (hu.aidstudio.promotion.export.ExportRun.title == hu.aidstudio.promotion.R.string.export_running_ai_smooth) hu.aidstudio.promotion.R.string.ai_smooth_download_failed else hu.aidstudio.promotion.R.string.export_notify_failed)
    }
}

private fun Throwable.causes(): String {
    platform.Foundation.NSLog(("AMError " + generateSequence(this) { it.cause }.take(8).joinToString(" <- ") { it.toString() }).replace("%", "%%"))
    stackTraceToString().lines().filter { "kfun:" in it }.map { it.substringAfter("kfun:").substringBefore(" + ") }.chunked(6).forEach { platform.Foundation.NSLog(("AMTrace " + it.joinToString(" | ")).replace("%", "%%")) }
    return ""
}


private fun reportCrash(error: Throwable) {
    platform.Foundation.NSLog(("AMCrash " + error.causes()).replace("%", "%%"))
    runCatching {
        val trace = error.stackTraceToString()
        hu.aidstudio.promotion.library.writeCrash(
            File(android.content.Desk.context.filesDir, "crashlogs"), System.currentTimeMillis(), hu.aidstudio.promotion.library.crashReason(error, CrashLogs.doing),
            "ProMotion\nKind: Kotlin exception\nDoing: ${CrashLogs.doing}", "${hu.aidstudio.promotion.library.errorLines(trace)}\n\n${trace.take(64 * 1024)}",
        )
    }
}

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun startApp(): IosAppState {
    setUnhandledExceptionHook { error ->
        IosHost.state?.keepUnsaved()
        reportCrash(error)
        terminateWithUnhandledException(error)
    }

    Scene.platform = "ios"
    val app = try {
        IosAppState().also { IosHost.state = it }
    } catch (e: Throwable) {
        platform.Foundation.NSLog(("AMStart " + e.causes()).replace("%", "%%"))
        throw e
    }
    val center = platform.Foundation.NSNotificationCenter.defaultCenter
    center.addObserverForName(platform.UIKit.UIApplicationDidReceiveMemoryWarningNotification, null, platform.Foundation.NSOperationQueue.mainQueue) { _ -> app.freeMemory() }
    center.addObserverForName(platform.UIKit.UIApplicationDidEnterBackgroundNotification, null, platform.Foundation.NSOperationQueue.mainQueue) { _ ->
        app.editor?.let { it.playing = false; app.engine.audio?.stop() }
    }
    app.begin()
    return app
}
