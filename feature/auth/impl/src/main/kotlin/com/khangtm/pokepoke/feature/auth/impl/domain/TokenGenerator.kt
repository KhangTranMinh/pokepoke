package com.khangtm.pokepoke.feature.auth.impl.domain

import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject

/** Makes the session token: 32 random bytes, Base64 URL-safe without padding. */
internal fun interface TokenGenerator {
    fun generate(): String
}

internal class TokenGeneratorImpl @Inject constructor() : TokenGenerator {

    private val random = SecureRandom()

    override fun generate(): String {
        val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    internal companion object {
        const val TOKEN_BYTES = 32
    }
}

/** Current time, injectable so tests do not depend on the real clock. */
internal fun interface Clock {
    fun nowMillis(): Long
}

internal class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
