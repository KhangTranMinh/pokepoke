package com.khangtm.pokepoke.feature.auth.impl.network

import com.khangtm.pokepoke.core.common.ApplicationScope
import com.khangtm.pokepoke.feature.auth.impl.data.SessionTokenCache
import com.khangtm.pokepoke.feature.auth.impl.domain.ClearSessionLocallyUseCase
import dagger.Lazy
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds `Authorization: Bearer <token>` while a session exists (backend `docs/api.md` §8, T25c). The token comes from
 * [SessionTokenCache], not from the encrypted storage.
 *
 * A `401` to a request that carried the token means the backend no longer knows the session: the local session is
 * removed and every `SessionCleaner` runs, once, on the application scope (no logout call: the token is already
 * invalid). The open screen stays as it is; the next action that needs sign-in asks for it again. A `401` to a request
 * without the token (signed out, or [SKIP_AUTH_HEADER]) does nothing, and neither does a `401` to `v1/heartbeat`: that
 * endpoint ignores a wrong token and must never sign the user out (backend `docs/api.md` §11.1), so this stays true even if
 * the backend ever answers it.
 *
 * [clearSession] is `Lazy`: it ends up at the repository, which needs the `OkHttpClient` this interceptor belongs to.
 */
internal class BearerInterceptor @Inject constructor(
    private val tokenCache: SessionTokenCache,
    private val clearSession: Lazy<ClearSessionLocallyUseCase>,
    @ApplicationScope private val scope: CoroutineScope,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(SKIP_AUTH_HEADER) != null) {
            return chain.proceed(request.newBuilder().removeHeader(SKIP_AUTH_HEADER).build())
        }
        val token = tokenCache.current() ?: return chain.proceed(request)
        val response = chain.proceed(request.newBuilder().header(AUTHORIZATION, "$BEARER $token").build())
        if (response.code == UNAUTHORIZED && !request.url.encodedPath.endsWith(HEARTBEAT_PATH) && tokenCache.clearIfCurrent(token)) {
            scope.launch { clearSession.get()() }
        }
        return response
    }

    internal companion object {
        const val AUTHORIZATION = "Authorization"
        const val BEARER = "Bearer"

        /** Set by a request that must not carry the token (login); removed before the request is sent. */
        const val SKIP_AUTH_HEADER = "X-Skip-Auth"
        const val UNAUTHORIZED = 401

        /** Last segments of the heartbeat endpoint; a `401` from it never ends the session. */
        const val HEARTBEAT_PATH = "v1/heartbeat"
    }
}
