plugins {
    alias(pokepoke.plugins.pokepoke.android.library)
    alias(pokepoke.plugins.pokepoke.android.compose)
    alias(pokepoke.plugins.pokepoke.hilt)
}

android {
    namespace = "com.khangtm.pokepoke.debugtool"
}

dependencies {
    implementation(projects.ui.designsystem)
    implementation(projects.ui.common)
    implementation(projects.core.commonKotlin)
    implementation(projects.core.network)
    implementation(projects.core.storage.api)
    implementation(projects.core.securestorage.api)
    implementation(projects.core.deeplink)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.startup)
    implementation(libs.androidx.activity.compose)
    implementation(pokepoke.androidx.lifecycle.runtime.compose)
    implementation(pokepoke.androidx.lifecycle.viewmodel.compose)
    implementation(pokepoke.androidx.hilt.lifecycle.viewmodel.compose)

    testImplementation(coreLibs.okhttp.mockwebserver)
    testImplementation(testFixtures(projects.core.storage.api))
    testImplementation(testFixtures(projects.core.securestorage.api))
}


// Roborazzi / Robolectric native rendering degrades inside one test JVM: after a few screenshots later pictures come
// out blank. Each screenshot class (3 screens) therefore runs in a fresh JVM.
tasks.withType<Test>().configureEach { forkEvery = 1 }
