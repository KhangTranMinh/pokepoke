plugins {
    alias(pokepoke.plugins.pokepoke.android.feature.impl)
}

android {
    namespace = "com.khangtm.pokepoke.feature.push.impl"
}

dependencies {
    implementation(projects.feature.push.api)
    implementation(projects.feature.main.api)
    implementation(projects.business.domain)
    implementation(projects.core.storage.api)
    implementation(projects.core.deeplink)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.coil.compose)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    testImplementation(testFixtures(projects.core.storage.api))
}
