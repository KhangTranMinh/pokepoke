plugins {
    alias(pokepoke.plugins.pokepoke.android.feature.impl)
}

android {
    namespace = "com.khangtm.pokepoke.feature.favourite.impl"
}

dependencies {
    implementation(projects.feature.favourite.api)
    implementation(projects.business.domain)
    implementation(projects.feature.details.api)
    implementation(projects.feature.auth.api)
    implementation(projects.core.deeplink)
    testImplementation(testFixtures(projects.business.domain))
    testImplementation(testFixtures(projects.feature.auth.api))
}
