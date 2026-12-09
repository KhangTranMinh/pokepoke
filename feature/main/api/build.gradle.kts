plugins {
    alias(pokepoke.plugins.pokepoke.android.feature.api)
    // Compiler plugin only: ShellEffect.Content is @Composable (no screens, so no Roborazzi / Compose convention plugin).
    alias(pokepoke.plugins.kotlin.compose)
}

android {
    namespace = "com.khangtm.pokepoke.feature.main.api"
}

dependencies {
    // ShellEffect.Content is @Composable: Compose is part of the signature.
    api(platform(pokepoke.androidx.compose.bom))
    api(pokepoke.androidx.compose.ui)
}
