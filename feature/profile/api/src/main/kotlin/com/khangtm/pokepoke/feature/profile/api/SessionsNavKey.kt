package com.khangtm.pokepoke.feature.profile.api

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.navigation.RequiresAuth

/** The signed-in devices of the account. Pushed on top of the Me tab (the tab bar stays); needs a signed-in user. */
data object SessionsNavKey : NavKey, RequiresAuth
