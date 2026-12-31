package hu.aidstudio.promotion.pc

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import hu.aidstudio.promotion.R
import hu.aidstudio.promotion.desk.DeskAppState
import hu.aidstudio.promotion.export.ExportRun
import hu.aidstudio.promotion.ui.theme.Am
import hu.aidstudio.promotion.ui.theme.FollowSystemTheme
import hu.aidstudio.promotion.ui.theme.Palette
import hu.aidstudio.promotion.ui.theme.ThemeFadeHost
import hu.aidstudio.promotion.ui.theme.Themes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

@OptIn(ExperimentalTestApi::class)
class ThemeFollowTest {
    private fun fresh(name: String): DeskAppState {
        System.setProperty("am.data", File("build/$name-data").also { it.deleteRecursively(); it.mkdirs() }.absolutePath)
        System.setProperty("am.systemDark", "false")
        return DeskAppState()
    }

    @org.junit.After fun restore() {
        System.setProperty("am.systemDark", "false")
        Am.palette = Palette.ProMotion
    }

    @Test fun aNewInstallStartsOnSystemDefaultAndFollowsTheDevice() = runComposeUiTest {
        val settings = fresh("theme-follow").settings
        assertEquals(Themes.SYSTEM, settings.theme)
        assertEquals(Themes.SYSTEM, settings.themes.first().first)
        assertEquals(Palette.ProMotion, Am.palette)
        setContent { ThemeFadeHost { FollowSystemTheme(settings) } }
        System.setProperty("am.systemDark", "true")
        mainClock.advanceTimeBy(4000)
        waitForIdle()
        mainClock.advanceTimeBy(1000)
        assertEquals(Palette.Dark, Am.palette)
        System.setProperty("am.systemDark", "false")
        mainClock.advanceTimeBy(4000)
        waitForIdle()
        mainClock.advanceTimeBy(1000)
        assertEquals(Palette.ProMotion, Am.palette)
    }

    @Test fun theDeviceThemeWaitsForARunningExport() = runComposeUiTest {
        val app = fresh("theme-busy")
        val settings = app.settings
        setContent { ThemeFadeHost { FollowSystemTheme(settings) } }
        ExportRun.begin(app.context, R.string.export_running) {}
        try {
            System.setProperty("am.systemDark", "true")
            mainClock.advanceTimeBy(10000)
            waitForIdle()
            assertEquals(Palette.ProMotion, Am.palette)
        } finally {
            ExportRun.end(true)
        }
        mainClock.advanceTimeBy(2000)
        waitForIdle()
        mainClock.advanceTimeBy(1000)
        assertEquals(Palette.Dark, Am.palette)
    }

    @Test fun aChosenThemeIgnoresTheDevice() = runComposeUiTest {
        val settings = fresh("theme-fixed").settings
        settings.theme = Themes.DEFAULT
        setContent { ThemeFadeHost { FollowSystemTheme(settings) } }
        System.setProperty("am.systemDark", "true")
        mainClock.advanceTimeBy(5000)
        waitForIdle()
        assertEquals(Palette.ProMotion, Am.palette)
    }
}

@OptIn(ExperimentalTestApi::class)
class ThemeChosenDarkTest {
    @org.junit.After fun restore() {
        System.setProperty("am.systemDark", "false")
        Am.palette = Palette.ProMotion
    }

    @Test fun darkChosenInSettingsAppliesNowAndAfterARestartWhateverTheDeviceSays() = runComposeUiTest {
        System.setProperty("am.data", File("build/theme-dark-data").also { it.deleteRecursively(); it.mkdirs() }.absolutePath)
        System.setProperty("am.systemDark", "false")
        val desk = DeskAppState()
        val settings = desk.settings
        setContent { ThemeFadeHost { FollowSystemTheme(settings) } }
        waitForIdle()
        hu.aidstudio.promotion.ui.theme.ThemeFade.change { settings.theme = "Dark" }
        mainClock.advanceTimeBy(2000)
        waitForIdle()
        assertEquals(Palette.Dark, Am.palette)
        Am.palette = Palette.ProMotion
        assertEquals("Dark", hu.aidstudio.promotion.library.AppSettings(desk.context).theme)
        assertEquals(Palette.Dark, Am.palette)
    }
}
