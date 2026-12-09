package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.common.dataResultOf
import com.khangtm.pokepoke.core.securestorage.api.SecureStorageFactory
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking

/**
 * The session token in memory, so the OkHttp interceptor does not read the encrypted storage on every request
 * (T25c). Loaded from the storage on first use; [AuthRepositoryImpl] updates it on login / logout.
 * Read by the interceptor on an OkHttp thread, never on the main thread, so the first read may block.
 */
@Singleton
internal class SessionTokenCache @Inject constructor(storeFactory: SecureStorageFactory) {

    private val store = storeFactory.create(AuthRepositoryImpl.STORE_NAME)
    private val lock = Any()
    private var loaded = false
    private var token: String? = null

    /** `null` when signed out (or when the storage cannot be read: then the next call tries again). */
    fun current(): String? = synchronized(lock) {
        if (!loaded) {
            val result = runBlocking { dataResultOf({ DataError.Local.Read(it) }) { store.get(AuthRepositoryImpl.KEY_TOKEN) } }
            if (result is DataResult.Success) {
                token = result.value
                loaded = true
            }
        }
        token
    }

    fun set(value: String?) = synchronized(lock) {
        token = value
        loaded = true
    }

    /** Forgets [expected] only if it is still the current token: of several 401s at once, only the first one wins. */
    fun clearIfCurrent(expected: String): Boolean = synchronized(lock) {
        if (loaded && token == expected) {
            token = null
            true
        } else {
            false
        }
    }
}
