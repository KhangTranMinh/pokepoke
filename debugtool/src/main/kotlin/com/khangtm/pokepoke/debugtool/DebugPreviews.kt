package com.khangtm.pokepoke.debugtool

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.khangtm.pokepoke.debugtool.database.DatabaseUiState
import com.khangtm.pokepoke.debugtool.database.QueryResult
import com.khangtm.pokepoke.debugtool.database.TableInfo
import com.khangtm.pokepoke.debugtool.database.TableListScreen
import com.khangtm.pokepoke.debugtool.database.TableRowsScreen
import com.khangtm.pokepoke.debugtool.deeplink.DeeplinkScreen
import com.khangtm.pokepoke.debugtool.deeplink.DeeplinkUiState
import com.khangtm.pokepoke.debugtool.network.NetworkLogDetailScreen
import com.khangtm.pokepoke.debugtool.network.NetworkLogEntry
import com.khangtm.pokepoke.debugtool.network.NetworkLogListScreen
import com.khangtm.pokepoke.debugtool.network.NetworkLogUiState
import com.khangtm.pokepoke.debugtool.storage.SecureEntriesScreen
import com.khangtm.pokepoke.debugtool.storage.SecureStorageUiState
import com.khangtm.pokepoke.debugtool.storage.StorageEntriesScreen
import com.khangtm.pokepoke.debugtool.storage.StorageEntry
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample data shared by the previews and the screenshot tests (preview data only, not app UI). */
internal object DebugSamples {
    /** 2026-01-02 03:04:00 UTC. */
    const val TIME = 1_767_323_040_000L

    val okCall = NetworkLogEntry(
        id = 3,
        method = "GET",
        url = "https://pokeapi.co/api/v2/pokemon/25",
        path = "/api/v2/pokemon/25",
        requestHeaders = listOf("Accept" to "application/json", "Authorization" to "••••"),
        requestBody = null,
        responseCode = 200,
        responseHeaders = listOf("Content-Type" to "application/json"),
        responseBody = """{"id":25,"name":"pikachu","types":["electric"]}""",
        error = null,
        durationMs = 120,
        timestampMs = TIME,
    )
    val notFoundCall = okCall.copy(id = 2, url = "https://pokeapi.co/api/v2/pokemon/0", path = "/api/v2/pokemon/0", responseCode = 404, responseBody = "Not Found", durationMs = 80)
    /** A long path with a query string: its top-bar title must stay on one line (Fix T21). */
    val longPathCall = okCall.copy(
        url = "https://pokepoke-dev.duckdns.org/v1/pokemon/search?q=pikachu&limit=20&offset=0&sort=name&include=types,abilities,stats",
        path = "/v1/pokemon/search?q=pikachu&limit=20&offset=0&sort=name&include=types,abilities,stats",
    )
    val serverErrorCall = okCall.copy(id = 4, method = "POST", responseCode = 503, responseBody = null, durationMs = 950)
    val failedCall = okCall.copy(id = 1, responseCode = null, responseBody = null, error = "java.net.SocketTimeoutException: timeout", durationMs = 10_000)

    val networkLog = NetworkLogUiState(entries = listOf(failedCall, notFoundCall, okCall, serverErrorCall))
    val networkLogFiltered = networkLog.copy(filter = "pokemon/25")
    val networkLogEmpty = NetworkLogUiState()

    val tables = DebugLoad.Loaded(listOf(TableInfo("favourite", 3), TableInfo("pokemon", 151)))

    val rows = DatabaseUiState(
        rows = DebugLoad.Loaded(
            QueryResult(
                columns = listOf("id", "name", "types", "image"),
                rows = listOf(
                    listOf("1", "bulbasaur", "grass,poison", null),
                    listOf("25", "pikachu", "electric", "<blob 2 bytes>"),
                    listOf("133", "eevee", "normal", null),
                ),
                hasMore = true,
            ),
        ),
        page = 1,
        sql = "SELECT * FROM pokemon",
    )
    val rowsError = rows.copy(rows = DebugLoad.Failed("Only SELECT or PRAGMA statements are allowed"), isCustomQuery = true)

    val storageEntries = listOf(
        StorageEntry("language", "String", "vi"),
        StorageEntry("onboarded", "Boolean", "true"),
        StorageEntry("signed_in_at", "Long", "1767323040000"),
    )
    val secureMasked = SecureStorageUiState(keys = listOf("refresh_token", "token"))
    val secureRevealed = secureMasked.copy(revealed = mapOf("token" to "abc.def.ghi"))

    val deeplink = DeeplinkUiState(
        uri = "pokepoke-dev://pokemon/25",
        samples = listOf("pokepoke-dev://home", "pokepoke-dev://me", "pokepoke-dev://pokemon/25", "https://dev.pokepoke.com/pokemon/6"),
    )
    val deeplinkDenied = deeplink.copy(notificationDenied = true)
}

@PreviewLightDark
@Composable
private fun HomePreview() = PokeTheme { DebugHomeScreen("1.0.0", 1, onOpen = {}, onCrashTest = {}, onBack = {}) }

@PreviewLightDark
@Composable
private fun NetworkLogPreview() = PokeTheme {
    NetworkLogListScreen(DebugSamples.networkLog, onAction = {}, onOpen = {}, onBack = {})
}

@PreviewLightDark
@Composable
private fun NetworkLogDetailPreview() = PokeTheme {
    NetworkLogDetailScreen(DebugSamples.okCall, onCopy = {}, onBack = {})
}

@PreviewLightDark
@Composable
private fun TableListPreview() = PokeTheme { TableListScreen("pokemon.db", DebugSamples.tables, onOpen = {}, onBack = {}) }

@PreviewLightDark
@Composable
private fun TableRowsPreview() = PokeTheme { TableRowsScreen("pokemon", DebugSamples.rows, onAction = {}, onBack = {}) }

@PreviewLightDark
@Composable
private fun StorageEntriesPreview() = PokeTheme { StorageEntriesScreen("app", DebugSamples.storageEntries, onBack = {}) }

@PreviewLightDark
@Composable
private fun SecureEntriesPreview() = PokeTheme { SecureEntriesScreen("auth", DebugSamples.secureRevealed, onAction = {}, onBack = {}) }

@PreviewLightDark
@Composable
private fun DeeplinkPreview() = PokeTheme {
    DeeplinkScreen(DebugSamples.deeplink, onAction = {}, onOpen = {}, onSendNotification = {}, onBack = {})
}
