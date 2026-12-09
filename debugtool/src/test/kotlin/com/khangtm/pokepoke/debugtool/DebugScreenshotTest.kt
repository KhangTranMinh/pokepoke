package com.khangtm.pokepoke.debugtool

import com.khangtm.pokepoke.core.testing.ScreenshotDevices
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.v2.runComposeUiTest
import com.khangtm.pokepoke.core.testing.RoborazziCapturer
import com.khangtm.pokepoke.debugtool.database.TableListScreen
import com.khangtm.pokepoke.debugtool.database.TableRowsScreen
import com.khangtm.pokepoke.debugtool.deeplink.DeeplinkScreen
import com.khangtm.pokepoke.debugtool.network.NetworkLogDetailScreen
import com.khangtm.pokepoke.debugtool.network.NetworkLogListScreen
import com.khangtm.pokepoke.debugtool.storage.SecureEntriesScreen
import com.khangtm.pokepoke.debugtool.storage.StorageEntriesScreen
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import java.util.Locale
import java.util.TimeZone
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.PHONE)
abstract class DebugScreenshotBase {

    /** `<name>_light.png` and `<name>_dark.png` of [content], both taken from one activity. */
    @OptIn(ExperimentalTestApi::class)
    protected fun capture(name: String, content: @Composable () -> Unit) = runComposeUiTest {
        var dark by mutableStateOf(false)
        setContent { PokeTheme(dark) { content() } }
        listOf(false to "light", true to "dark").forEach { (isDark, suffix) ->
            dark = isDark
            waitForIdle()
            mainClock.advanceTimeBy(FRAME_MS * FRAMES)
            waitForIdle()
            onRoot().captureToImage().asAndroidBitmap().captureRoboImage("${name}_$suffix.png")
        }
    }
}

private const val FRAMES = 5
private const val FRAME_MS = 16L

class DebugScreenshot1Test : DebugScreenshotBase() {
    @Test
    fun home() = capture("debug_home") { DebugHomeScreen("1.0.0", 1, onOpen = {}, onCrashTest = {}, onBack = {}) }

    @Test
    fun networkLog() = capture("debug_network_log") {
        NetworkLogListScreen(DebugSamples.networkLog, onAction = {}, onOpen = {}, onBack = {})
    }

    @Test
    fun networkLogFiltered() = capture("debug_network_log_filtered") {
        NetworkLogListScreen(DebugSamples.networkLogFiltered, onAction = {}, onOpen = {}, onBack = {})
    }

    @Test
    fun networkLogEmpty() = capture("debug_network_log_empty") {
        NetworkLogListScreen(DebugSamples.networkLogEmpty, onAction = {}, onOpen = {}, onBack = {})
    }
}

class DebugScreenshot2Test : DebugScreenshotBase() {
    @Test
    fun networkLogDetail() = capture("debug_network_detail") {
        NetworkLogDetailScreen(DebugSamples.okCall, onCopy = {}, onBack = {})
    }

    @Test
    fun networkLogDetailLongPath() = capture("debug_network_detail_long_path") {
        NetworkLogDetailScreen(DebugSamples.longPathCall, onCopy = {}, onBack = {})
    }

    @Test
    fun databaseList() = capture("debug_database_list") {
        NameListScreen("Database", DebugLoad.Loaded(listOf("pokemon.db", "favourite.db")), onOpen = {}, onBack = {})
    }
}

class DebugScreenshot3Test : DebugScreenshotBase() {
    @Test
    fun tableList() = capture("debug_table_list") {
        TableListScreen("pokemon.db", DebugSamples.tables, onOpen = {}, onBack = {})
    }

    @Test
    fun tableRows() = capture("debug_table_rows") {
        TableRowsScreen("pokemon", DebugSamples.rows, onAction = {}, onBack = {})
    }

    @Test
    fun tableRowsError() = capture("debug_table_rows_error") {
        TableRowsScreen("pokemon", DebugSamples.rowsError, onAction = {}, onBack = {})
    }
}

class DebugScreenshot4Test : DebugScreenshotBase() {
    @Test
    fun storageEntries() = capture("debug_storage_entries") {
        StorageEntriesScreen("app", DebugSamples.storageEntries, onBack = {})
    }

    @Test
    fun secureEntries() = capture("debug_secure_entries") {
        SecureEntriesScreen("auth", DebugSamples.secureRevealed, onAction = {}, onBack = {})
    }

    @Test
    fun deeplinkTester() = capture("debug_deeplink") {
        DeeplinkScreen(DebugSamples.deeplink, onAction = {}, onOpen = {}, onSendNotification = {}, onBack = {})
    }
}

class DebugScreenshot5Test : DebugScreenshotBase() {
    @Test
    fun deeplinkTesterDenied() = capture("debug_deeplink_denied") {
        DeeplinkScreen(DebugSamples.deeplinkDenied, onAction = {}, onOpen = {}, onSendNotification = {}, onBack = {})
    }
}

/** Alone in its class: as the 2nd test of a JVM its first capture came out blank (T23). */
class DebugScreenshot6Test : DebugScreenshotBase() {
    @Test
    fun networkLogDetailMissing() = capture("debug_network_detail_missing") {
        NetworkLogDetailScreen(null, onCopy = {}, onBack = {})
    }
}
