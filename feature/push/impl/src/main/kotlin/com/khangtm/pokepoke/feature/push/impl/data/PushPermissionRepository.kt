package com.khangtm.pokepoke.feature.push.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.common.asDataResult
import com.khangtm.pokepoke.core.common.dataResultOf
import com.khangtm.pokepoke.core.storage.api.KeyValueStoreFactory
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Owns the "the notification permission was asked once" flag (docs/design/contracts.md §9). */
internal interface PushPermissionRepository {
    /** Emits `false` while the flag was never written. */
    fun observeAsked(): Flow<DataResult<Boolean>>

    suspend fun markAsked(): DataResult<Unit>
}

internal class PushPermissionRepositoryImpl @Inject constructor(
    storeFactory: KeyValueStoreFactory,
) : PushPermissionRepository {

    private val store = storeFactory.create(STORE_NAME)

    override fun observeAsked(): Flow<DataResult<Boolean>> =
        store.observeBoolean(KEY_ASKED)
            .map { it ?: false }
            .asDataResult { DataError.Local.Read(it) }

    override suspend fun markAsked(): DataResult<Unit> =
        dataResultOf({ DataError.Local.Write(it) }) { store.putBoolean(KEY_ASKED, true) }

    internal companion object {
        const val STORE_NAME = "push"
        const val KEY_ASKED = "permission_asked"
    }
}
