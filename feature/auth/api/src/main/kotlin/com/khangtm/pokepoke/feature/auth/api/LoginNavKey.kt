package com.khangtm.pokepoke.feature.auth.api

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.navigation.FullScreen
import com.khangtm.pokepoke.core.navigation.NavRequest

/** Sign-in screen. [pending] is the request to continue with after a successful login; `null` only closes the screen. */
data class LoginNavKey(val pending: NavRequest? = null) : NavKey, FullScreen
