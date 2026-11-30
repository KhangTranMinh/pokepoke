plugins {
    alias(pokepoke.plugins.pokepoke.android.feature.api)
}

android {
    namespace = "com.khangtm.pokepoke.feature.auth.api"
}

dependencies {
    testFixturesApi(pokepoke.kotlinx.coroutines.core)
}
