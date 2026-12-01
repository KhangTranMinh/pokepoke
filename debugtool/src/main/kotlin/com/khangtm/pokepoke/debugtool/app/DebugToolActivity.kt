package com.khangtm.pokepoke.debugtool.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.khangtm.pokepoke.debugtool.DebugToolRoute
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import dagger.hilt.android.AndroidEntryPoint

/** Host of the debug tool screens, opened by the bug button. Not part of the app's navigation. */
@AndroidEntryPoint
internal class DebugToolActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PokeTheme { DebugToolRoute(onFinish = ::finish) }
        }
    }
}
