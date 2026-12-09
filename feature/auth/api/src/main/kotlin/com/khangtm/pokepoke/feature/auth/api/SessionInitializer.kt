package com.khangtm.pokepoke.feature.auth.api

import com.khangtm.pokepoke.core.common.AppResult

/**
 * Extension point, the counterpart of [SessionCleaner]: other modules register one (Hilt `@IntoSet`) to load the user's
 * data right after a successful login (e.g. favourites). The login does not wait for it (it runs on the
 * application scope) and ignores its result: the user is signed in whatever the initializer says, and the data is loaded
 * again when it is next needed.
 */
fun interface SessionInitializer {
    suspend fun onLoggedIn(): AppResult<Unit>
}
