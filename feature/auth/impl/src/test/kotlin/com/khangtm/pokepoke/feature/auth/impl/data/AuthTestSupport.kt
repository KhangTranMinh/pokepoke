package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.network.HttpErrorCodeParser
import mockwebserver3.MockResponse

/** Same format as the backend parser of `:business:data`: `{"error":{"code":"..."}}`. */
internal val TestErrorCodeParser = HttpErrorCodeParser { body ->
    Regex("\"code\"\\s*:\\s*\"([a-z_]+)\"").find(body)?.groupValues?.get(1)
}

internal fun json(code: Int, body: String): MockResponse =
    MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

internal fun errorJson(code: Int, errorCode: String): MockResponse =
    json(code, """{"error":{"code":"$errorCode","message":"never shown","requestId":"r1"}}""")

/** A real `LoginResult` of the backend (api.md §2). */
internal fun loginResultJson(
    token: String = "q8V-token",
    id: String = "0190d0f2-aaaa",
    email: String = "ash@example.com",
    displayName: String = "Ash",
): String = """
    {"status":"authenticated",
     "session":{"token":"$token","expiresAt":"2027-01-30T08:00:00Z"},
     "user":{"id":"$id","email":"$email","emailVerified":true,"displayName":"$displayName","hasPassword":false,
             "linkedProviders":["google"],"twoFactorEnabled":false,"createdAt":"2026-12-01T08:00:00Z"}}
""".trimIndent()
