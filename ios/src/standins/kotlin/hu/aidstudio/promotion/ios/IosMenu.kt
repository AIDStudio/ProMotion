package hu.aidstudio.promotion.ios

import android.content.Context
import androidx.compose.ui.input.key.Key
import hu.aidstudio.promotion.desk.DeskMenuHost
import hu.aidstudio.promotion.desk.DeskMenuItem
import hu.aidstudio.promotion.desk.DeskShortcuts
import hu.aidstudio.promotion.desk.MenuKey
import hu.aidstudio.promotion.desk.ModifierKeys
import hu.aidstudio.promotion.desk.Shortcut
import hu.aidstudio.promotion.desk.ShortcutPlatform
import hu.aidstudio.promotion.desk.deskMenus
import hu.aidstudio.promotion.desk.shortcutText
import hu.aidstudio.promotion.editor.EditorState
import hu.aidstudio.promotion.i18n.AppText
import hu.aidstudio.promotion.ui.editor.MediaPicks
import hu.aidstudio.promotion.ui.home.HomeChrome
import hu.aidstudio.promotion.ui.home.Updates
import java.io.File

enum class MenuPage { Settings, Help, Shortcuts, About, CrashLogs }

class IosMenu(private val app: IosAppState, private val upload: () -> Unit) : DeskMenuHost {
    override val context: Context get() = app.context
    override val editor: EditorState? get() = app.editor
    override val canStartProject: Boolean get() = editor == null && app.firstRun == null && app.editingTemplate == null && app.exportingFromList == null && app.menuPage == null && !app.opening
    override val canImportLink: Boolean get() = canStartProject && app.projectLinkInput == null
    override val linkedFolders: List<Pair<String, () -> Unit>> get() = IosFolders.changes.let { IosFolders.folders() }.map { path -> File(path).name to { IosFolders.unlink(path) } }
    override fun newProject() { HomeChrome.newAsked = true }
    override fun openSettings() { app.menuPage = MenuPage.Settings }
    override fun importMedia() = MediaPicks.openFiles()
    override fun importProjects() = upload()
    override fun importLink() { app.projectLinkInput = "" }
    override fun closeProject() = app.leave()
    override fun openHelp() { app.menuPage = MenuPage.Help }
    override fun checkForUpdate() = Updates.check(context, app.settings, manual = true)
    override fun openShortcuts() { app.menuPage = MenuPage.Shortcuts }
    override fun openAbout() { app.menuPage = MenuPage.About }
    override fun openCrashLogs() { app.menuPage = MenuPage.CrashLogs }

    fun menus(): List<DeskMenuItem> = deskMenus(this)
    fun divides(item: DeskMenuItem): Boolean = item === DeskMenuItem.Separator
    fun keys(item: DeskMenuItem): String? = item.action?.let(DeskShortcuts::text)?.ifEmpty { null }
    fun run(item: DeskMenuItem) = Reads.together { item.run() }

    fun global(action: Shortcut): Boolean {
        when (action) {
            Shortcut.NewProject -> if (canStartProject && !HomeChrome.covered) newProject() else return false
            Shortcut.Settings -> if (app.menuPage == null && app.firstRun == null && !HomeChrome.covered) openSettings() else return false
            else -> return false
        }
        return true
    }
}

class ShortcutGroup(val name: String, val actions: List<Shortcut>)

object ShortcutEdit {
    private val idle = setOf(Shortcut.ZoomIn, Shortcut.ZoomOut, Shortcut.ActualSize)

    val groups: List<ShortcutGroup> get() = DeskShortcuts.shown.filter { it !in idle }.groupBy { it.group }.map { ShortcutGroup(AppText.get(it.key), it.value) }
    val changed: Boolean get() = DeskShortcuts.custom.isNotEmpty()
    fun changed(action: Shortcut): Boolean = action in DeskShortcuts.custom
    fun text(action: Shortcut): String = DeskShortcuts.text(action)
    fun chord(code: Long, command: Boolean, alt: Boolean, shift: Boolean, ctrl: Boolean): MenuKey? = Key(code).takeIf { it !in ModifierKeys }?.let { MenuKey(it, command, alt, shift, ctrl) }
    fun text(key: MenuKey): String = shortcutText(key, ShortcutPlatform.mac)
    fun clash(action: Shortcut, keys: List<MenuKey>): String? = DeskShortcuts.conflict(action, keys)?.text
    fun assign(action: Shortcut, keys: List<MenuKey>) = Reads.together { DeskShortcuts.assign(action, keys) }
    fun resetAll() = Reads.together { DeskShortcuts.resetAll() }
}
