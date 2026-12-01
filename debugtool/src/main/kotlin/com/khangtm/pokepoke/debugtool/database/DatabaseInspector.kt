package com.khangtm.pokepoke.debugtool.database

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.khangtm.pokepoke.core.common.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal data class TableInfo(val name: String, val rowCount: Long)

/** Cells are already text; `null` is shown as "NULL" by the UI. */
internal data class QueryResult(
    val columns: List<String>,
    val rows: List<List<String?>>,
    val hasMore: Boolean = false,
)

internal sealed interface DbOutcome<out T> {
    data class Ok<T>(val value: T) : DbOutcome<T>
    data class Failed(val message: String) : DbOutcome<Nothing>
}

/**
 * Reads the app's SQLite databases without knowing their entities. A database is opened read-only for each query and
 * closed right after, on the IO dispatcher.
 */
@Singleton
internal class DatabaseInspector @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {

    suspend fun databases(): List<String> = withContext(io) {
        context.databaseList().filterNot { name -> HIDDEN_SUFFIXES.any { name.endsWith(it) } }.sorted()
    }

    suspend fun tables(database: String): DbOutcome<List<TableInfo>> = read(database) { db ->
        val names = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name",
            null,
        ).use { cursor -> cursor.mapRows { it.getString(0) } }
        names.filterNot { it in HIDDEN_TABLES }.map { TableInfo(it, db.count(it)) }
    }

    /** One page of [table]; [search] keeps the rows where any column contains it. */
    suspend fun rows(database: String, table: String, page: Int, search: String): DbOutcome<QueryResult> =
        read(database) { db ->
            val quoted = quote(table)
            val columns = db.rawQuery("SELECT * FROM $quoted LIMIT 0", null).use { it.columnNames.toList() }
            val (where, args) = if (search.isBlank()) {
                "" to emptyArray()
            } else {
                val pattern = "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
                columns.joinToString(" OR ", prefix = " WHERE ") { "CAST(${quote(it)} AS TEXT) LIKE ? ESCAPE '\\'" } to
                    Array(columns.size) { pattern }
            }
            // One extra row tells whether a next page exists.
            val sql = "SELECT * FROM $quoted$where LIMIT ${PAGE_SIZE + 1} OFFSET ${page * PAGE_SIZE}"
            val result = db.rawQuery(sql, args).use { it.toResult() }
            result.copy(rows = result.rows.take(PAGE_SIZE), hasMore = result.rows.size > PAGE_SIZE)
        }

    /** Runs a free-form statement; only `SELECT` / `PRAGMA` are accepted. */
    suspend fun query(database: String, sql: String): DbOutcome<QueryResult> {
        if (!SqlGuard.isAllowed(sql)) return DbOutcome.Failed("Only SELECT or PRAGMA statements are allowed")
        return read(database) { db -> db.rawQuery(sql.trim().trimEnd(';'), null).use { it.toResult(limit = MAX_QUERY_ROWS) } }
    }

    private suspend fun <T> read(database: String, block: (SQLiteDatabase) -> T): DbOutcome<T> = withContext(io) {
        try {
            if (database !in context.databaseList()) return@withContext DbOutcome.Failed("Unknown database: $database")
            val path = context.getDatabasePath(database).path
            SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use { DbOutcome.Ok(block(it)) }
        } catch (e: Exception) {
            DbOutcome.Failed(e.message ?: e.toString())
        }
    }

    private fun SQLiteDatabase.count(table: String): Long =
        rawQuery("SELECT COUNT(*) FROM ${quote(table)}", null).use { if (it.moveToFirst()) it.getLong(0) else 0L }

    private fun Cursor.toResult(limit: Int = Int.MAX_VALUE): QueryResult {
        val rows = mutableListOf<List<String?>>()
        while (moveToNext() && rows.size < limit) {
            rows += List(columnCount) { cell(it) }
        }
        return QueryResult(columnNames.toList(), rows)
    }

    private fun Cursor.cell(index: Int): String? = when (getType(index)) {
        Cursor.FIELD_TYPE_NULL -> null
        Cursor.FIELD_TYPE_BLOB -> "<blob ${getBlob(index).size} bytes>"
        else -> getString(index)
    }

    private fun <T> Cursor.mapRows(transform: (Cursor) -> T): List<T> = buildList {
        while (moveToNext()) add(transform(this@mapRows))
    }

    companion object {
        const val PAGE_SIZE = 100
        const val MAX_QUERY_ROWS = 1000
        private val HIDDEN_SUFFIXES = listOf("-journal", "-wal", "-shm")
        private val HIDDEN_TABLES = setOf("android_metadata", "room_master_table", "sqlite_sequence")

        fun quote(identifier: String): String = "\"" + identifier.replace("\"", "\"\"") + "\""
    }
}
