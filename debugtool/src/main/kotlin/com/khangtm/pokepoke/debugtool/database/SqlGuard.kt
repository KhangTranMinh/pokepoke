package com.khangtm.pokepoke.debugtool.database

/** The free-form SQL box accepts only statements that read: `SELECT` or `PRAGMA`, case-insensitive. */
internal object SqlGuard {
    private val allowed = Regex("^(select|pragma)(\\s|\\(|$)", RegexOption.IGNORE_CASE)

    fun isAllowed(sql: String): Boolean = allowed.containsMatchIn(sql.trim())
}
