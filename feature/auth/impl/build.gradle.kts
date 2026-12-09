plugins {
    alias(pokepoke.plugins.pokepoke.android.feature.impl)
    alias(pokepoke.plugins.pokepoke.kotlin.serialization)
}

android {
    namespace = "com.khangtm.pokepoke.feature.auth.impl"
}

dependencies {
    implementation(projects.feature.auth.api)
    implementation(projects.core.securestorage.api)
    implementation(projects.core.network)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    testImplementation(testFixtures(projects.core.securestorage.api))
    testImplementation(testFixtures(projects.core.network))
    testImplementation(coreLibs.okhttp.mockwebserver)
}
