import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
    alias(pokepoke.plugins.pokepoke.android.application)
    alias(pokepoke.plugins.pokepoke.android.compose)
    alias(pokepoke.plugins.pokepoke.hilt)
    // Đọc google-services.json theo flavor (app/src/prod/ trước, rồi app/) cho FCM (build.md §12.1).
    alias(libs.plugins.google.services)
    // Crashlytics (T28): chỉ nối mapping R8 với báo cáo crash; upload mapping tắt mặc định (build.md §12.6).
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "com.khangtm.pokepoke"

    defaultConfig {
        applicationId = "com.khangtm.pokepoke"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // Upload mapping R8 lên Crashlytics cần mạng + credential: mặc định tắt (build local / CI không cần);
            // chỉ lane distribute_* của fastlane bật bằng -PcrashlyticsMappingUpload=true (build.md §12.6).
            extensions.configure<CrashlyticsExtension>("firebaseCrashlytics") {
                mappingFileUploadEnabled = providers.gradleProperty("crashlyticsMappingUpload").map(String::toBoolean).getOrElse(false)
            }
        }
    }
}

dependencies {
    implementation(projects.core.commonKotlin)
    implementation(projects.ui.translation)
    implementation(projects.core.commonAndroid)
    implementation(projects.ui.designsystem)
    implementation(projects.ui.common)
    implementation(projects.core.network)
    implementation(projects.core.connectivity)
    implementation(projects.core.storage.api)
    implementation(projects.core.storage.impl)
    implementation(projects.core.securestorage.api)
    implementation(projects.core.securestorage.impl)
    implementation(projects.core.navigation)
    implementation(projects.core.deeplink)
    implementation(projects.business.domain)
    implementation(projects.business.data)
    implementation(projects.feature.onboarding.api)
    implementation(projects.feature.onboarding.impl)
    implementation(projects.feature.auth.api)
    implementation(projects.feature.auth.impl)
    implementation(projects.feature.main.api)
    implementation(projects.feature.main.impl)
    implementation(projects.feature.home.api)
    implementation(projects.feature.home.impl)
    implementation(projects.feature.details.api)
    implementation(projects.feature.details.impl)
    implementation(projects.feature.favourite.api)
    implementation(projects.feature.favourite.impl)
    implementation(projects.feature.profile.api)
    implementation(projects.feature.profile.impl)
    implementation(projects.feature.push.api)
    implementation(projects.feature.push.impl)
    implementation(projects.feature.heartbeat.api)
    implementation(projects.feature.heartbeat.impl)
    // The debug tool belongs to the dev / qa / stg environments, never to prod (docs/design/build.md §4a, §5).
    "devImplementation"(projects.debugtool)
    "qaImplementation"(projects.debugtool)
    "stgImplementation"(projects.debugtool)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(pokepoke.androidx.lifecycle.runtime.compose)
    implementation(pokepoke.androidx.lifecycle.viewmodel.navigation3)
    implementation(pokepoke.androidx.navigation3.runtime)
    implementation(pokepoke.androidx.navigation3.ui)
    implementation(pokepoke.androidx.compose.material3.adaptive.navigation3)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    testImplementation(libs.firebase.messaging)
    testImplementation(pokepoke.junit)
    testImplementation(pokepoke.robolectric)
    testImplementation(pokepoke.androidx.test.junit)
    testImplementation(projects.core.testing)
    testImplementation(coreLibs.okhttp.mockwebserver)
    testImplementation(testFixtures(projects.core.navigation))
    testImplementation(testFixtures(projects.core.commonKotlin))
    androidTestImplementation(pokepoke.androidx.test.junit)
    androidTestImplementation(libs.espresso.core)
}
