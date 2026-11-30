package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.common.asDataResult
import com.khangtm.pokepoke.core.common.dataResultOf
import com.khangtm.pokepoke.core.securestorage.api.SecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.Session
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Owns the signed-in session, kept in encrypted storage (docs/design/contracts.md §10). */
internal interface AuthRepository {
    /** Emits `null` while nobody is signed in. */
    fun observeSession(): Flow<DataResult<Session?>>

    suspend fun saveSession(token: String, session: Session): DataResult<Unit>

    suspend fun clearSession(): DataResult<Unit>
}

internal class AuthRepositoryImpl @Inject constructor(
    storeFactory: SecureStorageFactory,
) : AuthRepository {

    private val store = storeFactory.create(STORE_NAME)

    /** A session exists only when both fields are present (and the time is a number); anything else is "signed out". */
    override fun observeSession(): Flow<DataResult<Session?>> =
        combine(store.observe(KEY_USERNAME), store.observe(KEY_LOGGED_IN_AT)) { username, loggedInAt ->
            val time = loggedInAt?.toLongOrNull()
            if (username != null && time != null) Session(username, time) else null
        }.distinctUntilChanged().asDataResult { DataError.Local.Read(it) }

    /** The username is written last, so observers never see a half-written session. */
    override suspend fun saveSession(token: String, session: Session): DataResult<Unit> =
        dataResultOf({ DataError.Local.Write(it) }) {
            store.put(KEY_TOKEN, token)
            store.put(KEY_LOGGED_IN_AT, session.loggedInAtEpochMillis.toString())
            store.put(KEY_USERNAME, session.username)
        }

    override suspend fun clearSession(): DataResult<Unit> =
        dataResultOf({ DataError.Local.Write(it) }) { store.clear() }

    internal companion object {
        const val STORE_NAME = "auth"
        const val KEY_TOKEN = "token"
        const val KEY_USERNAME = "username"
        const val KEY_LOGGED_IN_AT = "logged_in_at"
    }
}
