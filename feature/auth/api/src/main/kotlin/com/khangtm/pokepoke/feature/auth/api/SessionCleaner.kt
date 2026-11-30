package com.khangtm.pokepoke.feature.auth.api

import com.khangtm.pokepoke.core.common.AppResult

/** Extension point: other modules register one (Hilt `@IntoSet`) to remove the user's data on logout. */
fun interface SessionCleaner {
    suspend fun clear(): AppResult<Unit>
}
