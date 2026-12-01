package com.khangtm.pokepoke.debugtool

/** Destinations of the debug tool's own back stack (not the app's `Navigator`). */
internal sealed interface DebugScreen {
    data object Home : DebugScreen
    data object NetworkLogList : DebugScreen
    data class NetworkLogDetail(val id: Long) : DebugScreen
    data object DatabaseList : DebugScreen
    data class TableList(val database: String) : DebugScreen
    data class TableRows(val database: String, val table: String) : DebugScreen
    data object StorageList : DebugScreen
    data class StorageEntries(val store: String) : DebugScreen
    data object SecureStorageList : DebugScreen
    data class SecureEntries(val store: String) : DebugScreen
    data object DeeplinkTester : DebugScreen
}
