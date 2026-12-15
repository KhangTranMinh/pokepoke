# Build setup chi tiết

> Đọc cùng [plan.md](../plan.md) mục 2–3. File này là **nguồn chuẩn** cho version thư viện, plugin, convention plugin.

## 1. Version (đã kiểm tra trên Maven ngày 2026-11-23, bản stable mới nhất)

```toml
[versions]
# SDK / JVM
compileSdk = "37"
compileSdkMinor = "1"   # compileSdk 37.1: Compose UI 1.13.0 (BOM 2026.11.01) yêu cầu; plugin dùng release(compileSdk) { minorApiLevel = compileSdkMinor }
minSdk = "30"
targetSdk = "37"
jvm = "21"

# Build
agp = "9.5.2"
kotlin = "2.4.21"
ksp = "2.3.14"
hilt = "2.60.1"
room = "2.8.5"
kover = "0.9.11"
roborazzi = "1.79.0"
tomlj = "2.2.0"          # build-logic: đọc configs/env/*.toml (§4b)

# AndroidX
coreKtx = "1.19.1"
coreSplashscreen = "1.2.0"
activityCompose = "1.13.0"
appcompat = "1.8.0"
lifecycle = "2.11.1"
composeBom = "2026.11.01"
materialIconsCore = "1.7.8"
material3Adaptive = "1.3.0"
navigation3 = "1.2.2"
hiltLifecycleViewmodelCompose = "1.4.0"
datastore = "1.3.0"
startup = "1.2.0"
credentials = "1.6.0"     # Credential Manager (đăng nhập Google, T25c; kiểm tra Maven 2026-12-09, bản stable mới nhất)

# Kotlin / network / image / security
coroutines = "1.11.0"
javaxInject = "1"        # @Qualifier / @Inject cho module Kotlin/JVM thuần (core:common-kotlin)
serialization = "1.13.0"
retrofit = "3.0.0"
okhttp = "5.5.1"
coil = "3.6.3"
googleid = "1.2.1"        # Sign in with Google cho Credential Manager (T25c; bản stable mới nhất 2026-12-09)
tink = "1.24.0"
firebaseBom = "35.2.0"    # Firebase BoM (push FCM, T26; kiểm tra Maven 2026-12-09, bản stable mới nhất); firebase-messaging lấy version từ BoM
googleServices = "4.6.0"  # plugin com.google.gms.google-services (T26; bản stable mới nhất 2026-12-09)
firebaseCrashlyticsPlugin = "3.0.8"  # plugin com.google.firebase.crashlytics (T28; bản stable mới nhất 2026-12-09); thư viện firebase-crashlytics lấy version từ BoM

# Test
junit = "4.13.2"
androidxTestJunit = "1.3.0"
espresso = "3.7.0"
turbine = "1.2.1"
mockk = "1.14.12"
robolectric = "4.18.1"
konsist = "0.18.1"        # test kiến trúc (module :konsist); 1.0.0 mới là beta
```

### 1.1. Thư viện (artifact)

Cột "Alias gợi ý" là alias trong catalog `pokepoke` hoặc `libs` — phân chia theo §1.4 (module dùng `pokepoke.<alias>` hoặc `libs.<alias>`; tên alias không đổi so với trước T15c).

| Alias gợi ý | Artifact |
|---|---|
| androidx-core-ktx | `androidx.core:core-ktx` |
| androidx-core-splashscreen | `androidx.core:core-splashscreen` |
| androidx-activity-compose | `androidx.activity:activity-compose` |
| androidx-appcompat | `androidx.appcompat:appcompat` |
| androidx-lifecycle-process | `androidx.lifecycle:lifecycle-process` (version `lifecycle`; catalog `pokepoke`, chỉ `:feature:heartbeat:impl`, cho `ProcessLifecycleOwner`, T29) |
| androidx-lifecycle-runtime-compose | `androidx.lifecycle:lifecycle-runtime-compose` |
| androidx-lifecycle-viewmodel-compose | `androidx.lifecycle:lifecycle-viewmodel-compose` |
| androidx-lifecycle-viewmodel-navigation3 | `androidx.lifecycle:lifecycle-viewmodel-navigation3` |
| androidx-compose-bom | `androidx.compose:compose-bom` |
| androidx-compose-ui / ui-graphics / ui-tooling / ui-tooling-preview / ui-test-junit4 / ui-test-manifest | `androidx.compose.ui:*` (version từ BOM) |
| androidx-compose-foundation | `androidx.compose.foundation:foundation` (BOM) |
| androidx-compose-material3 | `androidx.compose.material3:material3` (BOM) |
| androidx-compose-material3-navigation-suite | `androidx.compose.material3:material3-adaptive-navigation-suite` (BOM) |
| androidx-compose-material-icons-core | `androidx.compose.material:material-icons-core` (`materialIconsCore`) |
| androidx-compose-material3-adaptive | `androidx.compose.material3.adaptive:adaptive` |
| androidx-compose-material3-adaptive-layout | `androidx.compose.material3.adaptive:adaptive-layout` |
| androidx-compose-material3-adaptive-navigation3 | `androidx.compose.material3.adaptive:adaptive-navigation3` |
| androidx-navigation3-runtime / ui | `androidx.navigation3:navigation3-runtime`, `navigation3-ui` |
| androidx-hilt-lifecycle-viewmodel-compose | `androidx.hilt:hilt-lifecycle-viewmodel-compose` |
| androidx-datastore-preferences | `androidx.datastore:datastore-preferences` |
| androidx-startup | `androidx.startup:startup-runtime` |
| androidx-credentials / androidx-credentials-play-services-auth | `androidx.credentials:credentials`, `credentials-play-services-auth` (version `credentials`; catalog `libs`, chỉ `:feature:auth:impl`) |
| googleid | `com.google.android.libraries.identity.googleid:googleid` (catalog `libs`, chỉ `:feature:auth:impl`) |
| androidx-room-runtime / ktx / compiler / testing | `androidx.room:*` |
| hilt-android / hilt-compiler / hilt-android-testing | `com.google.dagger:*` |
| javax-inject | `javax.inject:javax.inject` |
| hilt-core | `com.google.dagger:hilt-core` (version `hilt`) — Hilt cho module Kotlin/JVM thuần (`:business:domain`) |
| kotlinx-coroutines-core / android / test | `org.jetbrains.kotlinx:kotlinx-coroutines-*` |
| kotlinx-serialization-json | `org.jetbrains.kotlinx:kotlinx-serialization-json` |
| retrofit / retrofit-converter-kotlinx-serialization | `com.squareup.retrofit2:retrofit`, `converter-kotlinx-serialization` |
| okhttp / okhttp-mockwebserver | `com.squareup.okhttp3:okhttp`, `mockwebserver3` |
| coil-compose / coil-network-okhttp | `io.coil-kt.coil3:*` |
| tink-android | `com.google.crypto.tink:tink-android` |
| firebase-bom | `com.google.firebase:firebase-bom` (version `firebaseBom`; catalog `libs`, `:feature:push:impl` + `:app` (T28, cho Crashlytics), qua `platform(...)`) |
| firebase-messaging | `com.google.firebase:firebase-messaging` (version từ BoM; catalog `libs`, chỉ `:feature:push:impl` + `testImplementation` của `:app`) |
| firebase-crashlytics | `com.google.firebase:firebase-crashlytics` (version từ BoM; catalog `libs`, chỉ `:app`, T28) |
| junit, androidx-test-junit, espresso-core, turbine, mockk, robolectric | như tên |
| roborazzi / roborazzi-compose / roborazzi-junit-rule | `io.github.takahirom.roborazzi:*` |
| konsist | `com.lemonappdev:konsist` — catalog `libs`, chỉ `:konsist` (`testImplementation`) |
| tomlj | `org.tomlj:tomlj` — chỉ `build-logic/convention` (`implementation`: chạy lúc build, khác các Gradle plugin `compileOnly`) |

### 1.2. Plugin

Tất cả nằm trong `[plugins]` của catalog `pokepoke` (module dùng `pokepoke.plugins.<alias>`, vd. `pokepoke.plugins.kotlin.compose`, `pokepoke.plugins.pokepoke.hilt`).

| Alias | Id | Version |
|---|---|---|
| android-application | `com.android.application` | agp |
| android-library | `com.android.library` | agp |
| kotlin-jvm | `org.jetbrains.kotlin.jvm` | kotlin |
| kotlin-compose | `org.jetbrains.kotlin.plugin.compose` | kotlin |
| kotlin-serialization | `org.jetbrains.kotlin.plugin.serialization` | kotlin |
| ksp | `com.google.devtools.ksp` | ksp |
| hilt | `com.google.dagger.hilt.android` | hilt |
| room | `androidx.room` | room |
| kover | `org.jetbrains.kotlinx.kover` | kover |
| roborazzi | `io.github.takahirom.roborazzi` | roborazzi |
| google-services | `com.google.gms.google-services` | googleServices (catalog `libs`, mục `[plugins]`; khai báo `apply false` ở root và áp trực tiếp ở `:app`, **không** qua `build-logic`) |
| firebase-crashlytics | `com.google.firebase.crashlytics` | firebaseCrashlyticsPlugin (catalog `libs`, mục `[plugins]`; `apply false` ở root, áp trực tiếp ở `:app`, **không** qua `build-logic`; T28) |
| pokepoke-* | convention plugin (mục 3) | `unspecified` |

### 1.3. Xử lý khi combo version không build được (không hỏi lại, làm theo thứ tự)

AGP 9 có Kotlin tích hợp sẵn (built-in Kotlin) với KGP đi kèm. Compose compiler plugin và serialization plugin **phải cùng version với KGP thực sự được dùng**.

1. Thử như bảng trên: khai báo `kotlin-compose`, `kotlin-serialization` (`apply false`) ở root `build.gradle.kts` để KGP 2.4.21 nằm trên classpath.
2. Nếu Gradle báo xung đột KGP / built-in Kotlin: thêm `buildscript { dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:<kotlin>") } }` ở root.
3. Nếu vẫn lỗi: hạ `kotlin` về version KGP mà AGP 9.5.2 đi kèm (xem `./gradlew buildEnvironment`), hạ các thư viện báo lỗi "compiled with newer Kotlin" về bản stable gần nhất tương thích.
4. Nếu API của một thư viện khác với mô tả trong docs (vd. Navigation 3, Material3 Adaptive): **theo API thật của version đã pin** (đọc sources jar / KDoc), giữ nguyên ý nghĩa thiết kế.
5. Ghi mọi thay đổi version / lệch API vào [`docs/decisions.md`](../decisions.md).

### 1.4. Ba version catalog: `pokepoke` (build-logic), `coreLibs` (core) và `libs` (app)

Bảng version ở §1 / §1.1 / §1.2 vẫn là nguồn chuẩn cho **giá trị** version; T15c / T15d chia chúng vào ba file đồng cấp:

| File | Catalog | Chứa | Ai dùng |
|---|---|---|---|
| `gradle/pokepoke.versions.toml` | `pokepoke` | Mọi thứ `build-logic` đọc hoặc tự thêm: version SDK / JVM (`compileSdk`, `compileSdkMinor`, `minSdk`, `targetSdk`, `jvm`); artifact Gradle plugin (AGP, KGP, compose compiler, KSP, Hilt, Room, Kover, Roborazzi) + `[plugins]` tương ứng + alias convention plugin `pokepoke-*`; thư viện plugin tự thêm (Compose BOM + ui / foundation / material3 / icons / tooling / test, hilt-android / compiler / testing, room-*, kotlinx-serialization-json, kotlinx-coroutines-core / test, lifecycle-runtime / viewmodel-compose, hilt-lifecycle-viewmodel-compose, navigation3-runtime, material3-adaptive*, junit, mockk, turbine, robolectric, androidx-test-junit, roborazzi*); `tomlj`; cùng họ version với các thư viện trên: `hilt-core`, `kotlinx-coroutines-android`, `androidx-navigation3-ui`, `androidx-lifecycle-viewmodel-navigation3`, `androidx-lifecycle-process` (để một version chỉ khai báo một lần) | `build-logic` (`Catalog.kt`, `build-logic/settings.gradle.kts`); module `:core:*` và module khác dùng trực tiếp khi cần (`pokepoke.junit`, `pokepoke.plugins.pokepoke.android.library`...) |
| `gradle/core.versions.toml` | `coreLibs` | Thư viện ngoài của module `:core:*` (từ T15d, mục 11): `javax-inject`, `retrofit`, `retrofit-converter-kotlinx-serialization`, `okhttp`, `okhttp-mockwebserver`, `androidx-datastore-preferences`, `tink-android` | `core/**`; module khác khi cần (vd. `coreLibs.retrofit` ở `:business:data`). `build-logic` **không** đọc |
| `gradle/libs.versions.toml` | `libs` | Thư viện riêng của app mà module tự khai báo: coil, startup, activity-compose, core-ktx, splashscreen, appcompat, credentials, credentials-play-services-auth, googleid, firebase-bom, firebase-messaging, firebase-crashlytics, plugin google-services, plugin firebase-crashlytics, material3-navigation-suite, espresso, konsist | Module ngoài `:core:*` (`:ui:*`, `:business:*`, `:feature:*`, `:app`, `:debugtool`); `core/**` không dùng |

- **Mỗi artifact (`group:name`) nằm ở đúng một catalog** (kể cả cùng version): trùng → Gradle âm thầm chọn bản cao hơn, khó phát hiện. Test `CatalogConsistencyTest` trong `build-logic` đọc cả ba file (tomlj), fail nếu trùng `group:name` (library) hoặc trùng plugin id giữa hai file bất kỳ, nếu `version.ref` trỏ ngoài `[versions]` của chính file, hoặc nếu alias / version / plugin id mà convention plugin dùng không có trong `pokepoke.versions.toml`. Version tham chiếu (`version.ref`) chỉ trỏ tới `[versions]` **cùng file**.
- Root `settings.gradle.kts` khai báo cả `pokepoke` và `coreLibs`: `versionCatalogs { create("pokepoke") { from(files("gradle/pokepoke.versions.toml")) }; create("coreLibs") { from(files("gradle/core.versions.toml")) } }` (`libs` vẫn được Gradle tự tạo từ `gradle/libs.versions.toml`).
- `build-logic/settings.gradle.kts`: chỉ `create("pokepoke") { from(files("../gradle/pokepoke.versions.toml")) }` — `build-logic` **không** đọc `libs` và `coreLibs`.
- `Catalog.kt`: `named("pokepoke")`; mọi `addDep` / `version(...)` trong plugin chỉ tra catalog này.
- Module: plugin `alias(pokepoke.plugins.pokepoke.android.library)`..., thư viện nền tảng `pokepoke.xxx`, thư viện ngoài của core `coreLibs.xxx`, thư viện riêng của app `libs.xxx`. **`build.gradle.kts` của `:core:*` chỉ dùng `pokepoke.*` và `coreLibs.*`, không dùng `libs.*`** (core publish cùng `coreLibs`; project dùng không có `libs` của repo này).
- Core cần thư viện ngoài mới (không phải thứ plugin tự thêm) → thêm vào `core.versions.toml`.
- **Khi tách / publish:** `build-logic` đi cùng `pokepoke`; core đi cùng `coreLibs`, dùng build-logic đã publish và có version riêng (mục 11).
- **Khi publish `build-logic` lên Maven** (chưa làm): publish catalog `pokepoke` (và `coreLibs` cho core) thành artifact riêng bằng plugin `version-catalog`, cùng version với plugin; project dùng khai báo `create("pokepoke") { from("com.khangtm.pokepoke:catalog:<version>") }` → plugin luôn chạy với bộ version đã được test, `libs` hoàn toàn của project. Các file cấu hình (`configs/build/structure.toml`, `configs/env/`, `configs/signing/`) được đọc theo `rootProject` của project dùng, không nằm trong jar, nên vẫn đúng sau khi publish.

## 2. `settings.gradle.kts`

```kotlin
pluginManagement {
    includeBuild("build-logic")
    repositories { google(); mavenCentral(); gradlePluginPortal() }   // giữ content filter của google() như hiện tại
}
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
// dependencyResolutionManagement giữ nguyên
rootProject.name = "PokePoke"     // đổi từ "Poke Poke" (dấu cách gây khó chịu cho một số tool)
include(":app", ":debugtool", ":core:common-kotlin", ":core:common-android", ...)  // đủ danh sách ở plan.md mục 4
```

## 3. Convention plugins (`build-logic/convention`)

- `build-logic/settings.gradle.kts` dùng catalog riêng `pokepoke` (§1.4): `versionCatalogs { create("pokepoke") { from(files("../gradle/pokepoke.versions.toml")) } }` (trước T15c: `libs`).
- `build-logic/convention/build.gradle.kts`: `kotlin-dsl`, `compileOnly` AGP, KGP, compose compiler gradle plugin, KSP, Room, Hilt, Kover, Roborazzi gradle plugins.
- Đọc version trong plugin: `extensions.getByType<VersionCatalogsExtension>().named("pokepoke")` (trước T15c: `"libs"`).
- Mỗi plugin là một class Kotlin; đăng ký trong `gradlePlugin { plugins { register(...) } }`; thêm alias vào `[plugins]` của catalog với `version = "unspecified"` hoặc dùng `id("pokepoke.xxx")`.

| Plugin id | Class | Áp dụng / cấu hình |
|---|---|---|
| `pokepoke.android.application` | `AndroidApplicationConventionPlugin` | `com.android.application`; SDK từ catalog; `jvmToolchain(jvm)`; version từ `version.properties` (mục 4); buildTypes `debug` (chỉ `versionNameSuffix = "-debug"`, không đổi applicationId từ T24) và `release` (giữ `optimization { enable = true }` hiện có); flavor `env` = `dev` / `qa` / `stg` / `prod`, tắt `devRelease`, signing theo mục 4a; `buildFeatures.buildConfig = true`; `androidResources.generateLocaleConfig = true`; task `verifyReleaseHasNoDebugTool` (mục 5) |
| `pokepoke.android.library` | `AndroidLibraryConventionPlugin` | `com.android.library`; SDK; `jvmToolchain(jvm)`; `testOptions.unitTests.isIncludeAndroidResources = true`; test deps chung (junit, mockk, turbine, coroutines-test, robolectric, androidx-test-junit, `testImplementation` các module trong `[library].testImplementation` của `structure.toml` (mục 3a; hiện `:core:testing`), trừ module trong `excludeAutoDependencies`); áp dụng `pokepoke.kover`; task `verifyModuleDependencies` (mục 5) |
| `pokepoke.android.compose` | `AndroidComposeConventionPlugin` | `org.jetbrains.kotlin.plugin.compose`; `buildFeatures.compose = true`; BOM cho implementation/testImplementation/androidTestImplementation; ui, ui-graphics, foundation, material3, material-icons-core, ui-tooling-preview; `debugImplementation` ui-tooling, ui-test-manifest; `testImplementation` ui-test-junit4; Roborazzi plugin + roborazzi, roborazzi-compose, roborazzi-junit-rule; `roborazzi { outputDir = file("src/test/screenshots") }` |
| `pokepoke.android.feature.api` | `AndroidFeatureApiConventionPlugin` | `pokepoke.android.library`; `android.testFixtures.enable = true`; `api` các module trong `[feature.api]` (mục 3a); `kotlinx-coroutines-core` |
| `pokepoke.android.feature.impl` | `AndroidFeatureImplConventionPlugin` | `pokepoke.android.library` + `pokepoke.android.compose` + `pokepoke.hilt`; `implementation` các module trong `[feature.impl]` (mục 3a) + lifecycle-runtime-compose, lifecycle-viewmodel-compose, hilt-lifecycle-viewmodel-compose, navigation3-runtime, material3-adaptive, material3-adaptive-layout, material3-adaptive-navigation3; `testImplementation(testFixtures(x))` cho mỗi x trong `[feature.impl].testFixtures` |
| `pokepoke.hilt` | `HiltConventionPlugin` | `com.google.devtools.ksp` + `com.google.dagger.hilt.android`; `implementation` hilt-android; `ksp` hilt-compiler; `testImplementation` hilt-android-testing; `kspTest` hilt-compiler |
| `pokepoke.room` | `RoomConventionPlugin` | `androidx.room` + ksp; `room { schemaDirectory("$projectDir/schemas") }` và thêm `$projectDir/schemas` vào assets của test source set (để `MigrationTestHelper` đọc schema đã export; đường dẫn là quy ước Room, không phải đường dẫn module); room-runtime, room-ktx, `ksp` room-compiler; `testImplementation` room-testing |
| `pokepoke.kotlin.serialization` | `KotlinSerializationConventionPlugin` | `org.jetbrains.kotlin.plugin.serialization`; `implementation` kotlinx-serialization-json |
| `pokepoke.jvm.library` | `JvmLibraryConventionPlugin` | `org.jetbrains.kotlin.jvm` + `java-test-fixtures`; `jvmToolchain(jvm)`; `pokepoke.kover`; task `verifyModuleDependencies`; junit, coroutines-test, turbine, mockk (không có `:core:testing` vì đó là Android library) |
| `pokepoke.kover` | `KoverConventionPlugin` | Kover; exclude generated (mục 6); verify rule cho module khớp `[kover].modules` (mục 3a) |

Ghi chú:
- AGP 9 built-in Kotlin: **không** apply `org.jetbrains.kotlin.android`.
- Nếu `testFixtures` Kotlin cần cờ: thêm `android.experimental.enableTestFixturesKotlinSupport=true` vào `gradle.properties`.
- Module `:api` là **Kotlin/JVM thuần** (`pokepoke.jvm.library`) khi không cần Android: `core:storage:api`, `core:securestorage:api`, `core:common-kotlin`. Các module này không được chứa `@Inject` class / Hilt module (KSP Hilt không chạy ở đây).
- **`:business:domain`** — Kotlin/JVM thuần, ngoại lệ có chủ đích của dòng trên: `pokepoke.jvm.library` + plugin `ksp`; `api(core:common-kotlin)`, `api(kotlinx-coroutines-core)`, `implementation(hilt-core)`, `ksp(hilt-compiler)` (Hilt hỗ trợ thư viện Java/Kotlin thuần qua `hilt-core`: `@Inject` + `@Module @InstallIn(SingletonComponent::class)`). Không phụ thuộc `core:connectivity` (Android). Phương án dự phòng nếu Hilt không gom được binding từ module JVM: bỏ Hilt khỏi domain, `Impl` để `public`, `@Binds` use case đặt trong Hilt module của `:business:data` (ghi decisions).
- **`:business:data`** — Android library không tách api/impl: `pokepoke.android.library` + `pokepoke.hilt` + `pokepoke.room` + `pokepoke.kotlin.serialization`; `api(business:domain)`, `implementation(core:network, core:connectivity)`.
- Giữ Android library cho `core:navigation` (`@StringRes`, `ImageVector`, Compose; không tách api/impl), `core:deeplink` (`PendingIntent`, phụ thuộc `core:navigation`; không tách api/impl) và `feature:*:api`.

## 3a. Cấu trúc module: `configs/build/structure.toml`

Convention plugin chỉ chứa **logic**. Mọi **đường dẫn module** mà plugin tự thêm làm dependency, luật kiến trúc (mục 5), danh sách module có ngưỡng Kover (mục 6) và module debugtool đều đọc từ `configs/build/structure.toml` (được commit). Mục đích: dùng lại `build-logic` cho project khác (cùng flavor dev / qa / prod, cùng plugin id `pokepoke.*`) bằng cách **chỉ sửa file này**. Thư viện ngoài (artifact của catalog như junit, mockk, lifecycle...) vẫn nằm trong plugin, vì đó là quy ước kỹ thuật chứ không phải cấu trúc project.

Nội dung hiện tại: xem thẳng [`configs/build/structure.toml`](../../configs/build/structure.toml) — mỗi section / luật có comment giải thích (không chép lại ở đây để khỏi lệch). Các section: `[library]` (`testImplementation`, `excludeAutoDependencies`), `[feature.api]` (`api`), `[feature.impl]` (`implementation`, `testFixtures`), `[app]` (`debugTool`), `[kover]` (`minLineCoverage`, `modules`), `[[rules]]` (`from`, `except`, `to`, `reason`).

**Pattern** (dùng cho `from`, `except`, `to`, `kover.modules`), so khớp theo từng đoạn của project path:
- `*` = đúng **một** đoạn (`:core:*:impl` khớp `:core:storage:impl`, không khớp `:core:a:b:impl`).
- `**` = **một hoặc nhiều** đoạn (`:core:**` khớp `:core:network`, `:core:storage:impl`; `:**:impl` khớp mọi module tên cuối `impl`; `**` đứng một mình = mọi module).
- Không có regex, không có `?`. Đường dẫn không có ký tự đại diện = khớp chính xác.

**Kiểm tra** (vi phạm → build fail, message chỉ rõ file + section + giá trị):
- Đọc qua `providers.fileContents(...)` ở pha 2 (input của configuration cache; sửa file là cache làm mới), parse **một lần** cho cả build (đọc từ root project, dùng chung cho mọi module).
- Section / key lạ, sai kiểu (không phải mảng chuỗi, `minLineCoverage` không phải số nguyên 0–100), `[[rules]]` thiếu `from` / `to` / `reason` → fail.
- Đường dẫn **không có ký tự đại diện** phải là project có trong `settings.gradle.kts` (bắt lỗi gõ sai); pattern có `*` phải khớp ít nhất một project (tránh luật chết).
- Dependency trỏ về chính nó được bỏ qua (như hiện nay); `testFixtures(project(X))` được tính như phụ thuộc vào X.

Code: `build-logic/convention/.../ModuleStructure.kt` (parse + kiểm tra + `matches(pattern, path)`, hàm thuần, có unit test); các plugin nhận `ModuleStructure` thay cho hằng số.

## 3b. `build-logic/README.md` (cho người dùng plugin)

Viết ở T15c. Khác `build.md` (thiết kế của repo này): README dành cho project **khác** dùng `build-logic` (hôm nay qua `includeBuild`, sau này qua Maven), nên phải **tự đọc hiểu được**, không trỏ sang `docs/`. Bằng tiếng Việt, ngắn, nhiều ví dụ copy được. Nội dung bắt buộc:

1. **Plugin có gì**: bảng plugin id `pokepoke.*` → áp dụng gì (một dòng mỗi plugin).
2. **Yêu cầu**: version Gradle / AGP / JDK; Gradle plugin ngoài project phải tự khai báo (`compileOnly` trong build-logic: AGP, KGP, compose compiler, KSP, Hilt, Room, Kover, Roborazzi).
3. **Setup từng bước**: catalog `pokepoke` trong `settings.gradle.kts` (`includeBuild` hiện tại; Maven khi publish); `configs/build/structure.toml` (file mẫu + pattern `*` / `**`); `configs/env/config.toml`, `secrets.example.toml`, `secrets.toml`; `configs/signing/debug.*` (lệnh `keytool` tạo khóa) + `release.*`; các dòng `.gitignore` bắt buộc.
4. **Quy ước cố định**: flavor dev / qa / stg / prod, tắt `devRelease`, chỉ `prodRelease` ký khóa release, BuildConfig + manifest placeholder từ `config.toml`.
5. **Task được thêm**: `verifyModuleDependencies`, `verifyReleaseHasNoDebugTool`, Kover verify — fail khi nào, sửa thế nào.
6. **Lỗi thường gặp**: thiếu `release.properties`, thiếu secret, path sai trong `structure.toml`, artifact trùng giữa hai catalog — message mẫu + cách sửa.
7. **Publish** (chưa làm): ghi "chưa hỗ trợ" + hướng đi (plugin + catalog `pokepoke` + module `:core:*` cùng version, build.md §1.4, §11); cập nhật khi làm thật.

## 4. `version.properties`

```properties
versionMajor=1
versionMinor=0
versionPatch=0
versionCode=1
```

Plugin application đọc qua `providers.fileContents(rootProject.layout.projectDirectory.file("version.properties")).asText` → parse `Properties`. Thiếu key → fail build với message rõ ràng. `versionName = "$major.$minor.$patch"`.

## 4a. Flavor & signing (chỉ `:app`)

Cấu hình trong `pokepoke.android.application` (module library **không** có flavor → lệnh của chúng không đổi).

| | dev | qa | stg (từ T15i) | prod |
|---|---|---|---|---|
| `applicationIdSuffix` | `.dev` | `.qa` | `.stg` | — |
| `versionNameSuffix` | `-dev` | `-qa` | `-stg` | — |
| `BuildConfig` (vd. `BASE_URL`, `GOOGLE_WEB_CLIENT_ID`) | `configs/env/` §4b | `configs/env/` §4b | `configs/env/` §4b | `configs/env/` §4b |
| Tên app | `src/dev/res/values/non-translation.xml`: `app_name` = "PokePoke Dev" | `src/qa/...`: "PokePoke QA" | `src/stg/...`: "PokePoke STG" | không override → `app_name` của `:ui:translation` |
| `:debugtool` | có | có | có | **không** |
| Khóa ký | debug | debug | debug | debug (`prodDebug`) / release (`prodRelease`) |

- Flavor dimension duy nhất `env`. Kết hợp build type → variant: `devDebug`, `qaDebug`, `qaRelease`, `stgDebug`, `stgRelease`, `prodDebug`, `prodRelease`. **Tắt `devRelease`**: `androidComponents { beforeVariants(selector().withFlavor("env" to "dev").withBuildType("release")) { it.enable = false } }`.
- applicationId (từ T24, build type không đổi applicationId; `devDebug` / `qaDebug` / `qaRelease` / `stgDebug` / `stgRelease` / `prodDebug` / `prodRelease`): `com.khangtm.pokepoke.dev`, `com.khangtm.pokepoke.qa` (qaDebug và qaRelease), `com.khangtm.pokepoke.stg`, `com.khangtm.pokepoke` (prodDebug và prodRelease). Các môi trường (flavor) cài song song được. versionName ví dụ `1.0.0-dev-debug`, `1.0.0-qa-debug`, `1.0.0-qa`, `1.0.0-stg`, `1.0.0-debug` (prodDebug), `1.0.0` (prodRelease).
- **Hệ quả của việc debug và release cùng package:** qa / stg debug và release cùng khóa ký (debug) nên cài đè lên nhau được và giữ dữ liệu; `prodDebug` (khóa debug) và `prodRelease` (khóa release) khác chữ ký nên muốn chạy bản này trên máy đang có bản kia phải gỡ app trước.
- **`stg` (staging, từ T15i)**: môi trường giữa qa và prod. Giống qa ở mọi điểm (khóa debug, có `:debugtool`, phát qua Firebase project của qa, chỉ từ branch `release/*`), khác: applicationId / tên app / deeplink riêng, nhóm tester `stg`, và **chỉ phát tay** (§12.2).
- `@BaseUrl` trong Hilt module của `:app` = `BuildConfig.BASE_URL`. Giá trị theo môi trường **không** nằm trong `build-logic`: đọc từ `configs/env/config.toml` (§4b). `BASE_URL` khai báo ở từng flavor (từ T25b): `dev` → `https://pokepoke-dev.duckdns.org/`, `qa` và `stg` → `https://pokepoke-qa.duckdns.org/`, `prod` → `https://pokepoke-prod.duckdns.org/` (backend Pokepoke, path API có tiền tố `v1/`; mọi môi trường đều HTTPS).
- **Override `app_name` theo flavor** (ngoại lệ duy nhất của luật "string chỉ ở `:ui:translation`", CLAUDE.md): file `app/src/<flavor>/res/values/non-translation.xml` chỉ được **override key đã có** trong `:ui:translation` (hiện chỉ `app_name`), không thêm key mới, không có `values-vi`. Resource của `:app` thắng resource của library khi merge nên không lỗi trùng; áp dụng cho launcher và mọi chỗ dùng `R.string.app_name`.

**Signing** — file ở `configs/signing/`:

| File | Git | Dùng cho |
|---|---|---|
| `debug.keystore`, `debug.properties` | **commit** (khóa debug dùng chung cả team / CI → cài đè được giữa các máy) | mọi variant trừ `prodRelease` |
| `release.keystore`, `release.properties` | **gitignore** (`configs/signing/release.*`) | chỉ `prodRelease` |

- `.properties` có 4 key: `storeFile` (đường dẫn **tương đối với thư mục `configs/signing/`**), `storePassword`, `keyAlias`, `keyPassword`. Thiếu key → fail với message rõ ràng.
- `sharedDebug`: `signingConfig` DSL đọc `debug.properties` (file luôn có), gán cho cả build type `debug` và `release` → mọi variant mặc định ký bằng debug key.
- `prodRelease` → release key: **không** khai báo DSL `signingConfigs.release` (DSL cần giá trị lúc cấu hình → máy thiếu file sẽ hỏng mọi variant); thay bằng `androidComponents.onVariants(selector().withName("prodRelease")) { it.signingConfig.from(provider) }` với `Provider<SigningConfigInfo>` đọc `release.properties` lười (decisions.md T13c).
- Đọc file qua `providers.fileContents(...)` (configuration cache). **Thiếu `release.properties` / `release.keystore` không được làm hỏng các variant khác**: chỉ task của `prodRelease` (`assembleProdRelease`, `bundleProdRelease`, `packageProdRelease`...) fail với message "Thiếu configs/signing/release.properties — chỉ cần cho prodRelease". CI sau này tạo file này từ secret.
- `.gitignore` (đã có): `/configs/signing/release.*` và ngoại lệ `!/configs/signing/debug.keystore` (luật `*.keystore` chặn mọi keystore khác).

#### 4a.1. Signing chạy thế nào trong vòng đời Gradle

Code: `build-logic/convention/.../AppSigning.kt` (`signingConfigInfo`) và `AndroidApplicationConventionPlugin.kt`.

Gradle build qua 3 pha; signing release được thiết kế để **chỉ đọc file ở pha 3, và chỉ khi cần**:

```
1. Initialization   settings.gradle.kts
2. Configuration    áp plugin → chạy build script → AGP tạo variant → cấu hình task
3. Execution        chạy các task trong task graph (compile, package, sign...)
```

| Code | Chạy khi nào | Làm gì |
|---|---|---|
| `signingConfigInfo("debug", …).get()` | Pha 2, lúc áp plugin | Đọc **ngay** `debug.properties` (luôn có vì được commit) → tạo DSL `signingConfigs.create("sharedDebug")` |
| `buildTypes { debug/release { signingConfig = sharedDebug } }` | Pha 2, lúc áp plugin | Mặc định **mọi** variant ký bằng khóa debug (kể cả `qaRelease`) |
| `signingConfigInfo("release", …)` (không `.get()`) | Pha 2, lúc áp plugin | Chỉ tạo `Provider<SigningConfigInfo>` — **chưa đọc file** |
| `extensions.configure<ApplicationAndroidComponentsExtension> { … }` | Pha 2, ngay lúc áp plugin | Lấy extension `androidComponents` (Variant API của AGP) và **chỉ đăng ký callback** |
| `beforeVariants(selector().withFlavor("env" to "dev").withBuildType("release")) { it.enable = false }` | Pha 2, sau khi `app/build.gradle.kts` chạy xong, lúc AGP **sắp tạo** variant | `selector()` khớp mọi variant → lọc flavor `dev` + build type `release` = `devRelease`; `it` là `VariantBuilder`, `enable = false` → AGP không tạo variant, không có task `assembleDevRelease` |
| `onVariants(selector().withFlavor("env" to "prod").withBuildType("release")) { variant -> … }` | Pha 2, ngay sau khi AGP **đã tạo** variant, trước khi tạo task | `variant` là `ApplicationVariant` đã gộp DSL (lúc này `signingConfig` = `sharedDebug`); mọi thuộc tính là `Property` / `Provider` |
| `variant.signingConfig.from(releaseSigning)` | Pha 2 | **Nối** provider release vào `prodRelease` (thay `sharedDebug`) — vẫn chưa đọc file |
| Thân provider (`providers.fileContents(...)` → parse → kiểm tra key / `storeFile` → `SigningConfigInfo` hoặc ném `GradleException`) | Khi Gradle cần giá trị thật: task của `prodRelease` (`validateSigningProdRelease`, `packageProdRelease`...) nằm trong task graph — lúc lưu configuration cache hoặc lúc task chạy | Đọc `release.properties`; thiếu file → "Thiếu configs/signing/release.properties — chỉ cần cho prodRelease"; thiếu key → "thiếu key '…'" |

Ví dụ:

| Lệnh | Task graph có task `prodRelease`? | Đọc `release.properties`? | Không có file release |
|---|---|---|---|
| `./gradlew :app:assembleDevDebug` / `:app:assembleQaRelease` | không | không | ✅ xanh |
| `./gradlew :app:assembleProdRelease` | có | có | ❌ fail, message rõ ràng |
| `./gradlew assembleRelease` (= `qaRelease` + `prodRelease`) | có | có | ❌ fail |

Vì sao không dùng cách "chuẩn" `signingConfigs.release { … }` trong DSL / gán signing ở flavor `prod`:
- DSL `signingConfigs` cần giá trị (mật khẩu) **lúc cấu hình**; Gradle cấu hình mọi variant mỗi lần build → máy không có `release.properties` sẽ hỏng cả `assembleDevDebug`.
- `signingConfig` của build type thắng của flavor → đặt ở flavor `prod` không có tác dụng với `prodRelease` (build type `release` đã gán `sharedDebug`).
- `providers.fileContents` là input của configuration cache: sửa file `.properties` → cache tự làm mới.

Thay khóa release: chỉ thay `configs/signing/release.keystore` + sửa `release.properties`, không sửa code; kiểm tra `./gradlew :app:assembleProdRelease` rồi `apksigner verify --print-certs` (SHA-256 phải khác bản `qaRelease`). `storeType = "jks"` vẫn đọc được keystore PKCS12 do `keytool` mới tạo.

**`:debugtool`** gắn theo **môi trường**, không theo build type: `:app` khai báo `"devImplementation"(projects.debugtool)` + `"qaImplementation"(projects.debugtool)` + `"stgImplementation"(projects.debugtool)` (configuration của flavor có sẵn từ khi khai báo flavor, gọi trực tiếp được) → có ở `devDebug`, `qaDebug`, `qaRelease`, `stgDebug`, `stgRelease`; **không bao giờ** có ở `prodDebug`, `prodRelease`.

## 4b. Config theo môi trường (`configs/env/`, chỉ `:app`)

Giá trị khác nhau giữa dev / qa / stg / prod (URL, cờ, secret) là **dữ liệu**, không nằm trong code `build-logic`. Plugin `pokepoke.android.application` đọc file TOML và sinh `BuildConfig` cho từng variant; thêm / sửa key **chỉ sửa file**, không sửa plugin.

| File | Git | Nội dung |
|---|---|---|
| `config.toml` | **commit** | giá trị không bí mật |
| `secrets.example.toml` | **commit** | danh sách key secret bắt buộc, giá trị `""` (mẫu cho người mới / CI) |
| `secrets.toml` | **gitignore** (`/configs/env/secrets.toml`), không bao giờ commit / in ra | giá trị secret thật. Máy mới: `cp configs/env/secrets.example.toml configs/env/secrets.toml` rồi điền giá trị |

```toml
# configs/env/config.toml
[common]                 # mọi flavor; flavor ghi đè key trùng tên (hiện để rỗng: BASE_URL khác nhau theo flavor)

# PUSH_TOPIC = topic FCM của flavor (T26; backend api.md §10.1): `random-pokemon-<flavor>`, mỗi flavor một topic dù chung Firebase project.
# CRASHLYTICS_ENABLED = cờ gửi crash lên Crashlytics (T28): dev = false, qa / stg / prod = true; chỉ có tác dụng ở build release (debug luôn tắt).
# Deeplink theo môi trường (deeplinks.md §1). Tạm thời: dev / qa / stg gắn tên môi trường vào scheme và host
# để cài song song không tranh link với nhau; prod giữ giá trị gốc.
# GOOGLE_WEB_CLIENT_ID = Web client ID (không bí mật) của project Google Cloud: dev / qa / stg = `pokepoke2026`,
# prod = `pokepoke2026-prod`. Là `serverClientId` của đăng nhập Google (T25c); backend phải có nó trong GOOGLE_CLIENT_IDS.
[dev]
BASE_URL = "https://pokepoke-dev.duckdns.org/"
GOOGLE_WEB_CLIENT_ID = "477109968891-l27b8p3qsflh5tjtehs2jpmvqashm6up.apps.googleusercontent.com"
DEEPLINK_SCHEME = "pokepoke-dev"
DEEPLINK_HOST = "dev.pokepoke.com"
PUSH_TOPIC = "random-pokemon-dev"
CRASHLYTICS_ENABLED = false

[qa]
BASE_URL = "https://pokepoke-qa.duckdns.org/"
GOOGLE_WEB_CLIENT_ID = "477109968891-l27b8p3qsflh5tjtehs2jpmvqashm6up.apps.googleusercontent.com"
DEEPLINK_SCHEME = "pokepoke-qa"
DEEPLINK_HOST = "qa.pokepoke.com"
PUSH_TOPIC = "random-pokemon-qa"
CRASHLYTICS_ENABLED = true

[stg]
BASE_URL = "https://pokepoke-qa.duckdns.org/"     # stg dùng chung backend qa
GOOGLE_WEB_CLIENT_ID = "477109968891-l27b8p3qsflh5tjtehs2jpmvqashm6up.apps.googleusercontent.com"
DEEPLINK_SCHEME = "pokepoke-stg"
DEEPLINK_HOST = "stg.pokepoke.com"
PUSH_TOPIC = "random-pokemon-stg"
CRASHLYTICS_ENABLED = true

[prod]
BASE_URL = "https://pokepoke-prod.duckdns.org/"
GOOGLE_WEB_CLIENT_ID = "702504399810-migqersqv7ipiuv8hc9a6mhhp8ff9tkv.apps.googleusercontent.com"
DEEPLINK_SCHEME = "pokepoke"
DEEPLINK_HOST = "pokepoke.com"
PUSH_TOPIC = "random-pokemon-prod"
CRASHLYTICS_ENABLED = true
```

```toml
# configs/env/secrets.example.toml  (secrets.toml cùng cấu trúc, có giá trị thật)
[common]

[dev]

[qa]

[stg]

[prod]
```

Luật (vi phạm → build fail với message chỉ rõ file, section, key):
- Section chỉ gồm `[common]`, `[dev]`, `[qa]`, `[stg]`, `[prod]`; đủ cả 5 (được rỗng). ⚠️ Thêm flavor = thêm section vào `secrets.toml` ở máy và GitHub Secret `ENV_SECRETS_TOML` **nếu chúng tồn tại** (file / secret có mà thiếu section → build fail; chưa có thì không sao). Không bảng con, không mảng.
- Giá trị flavor = `[common]` + phần ghi đè của flavor. Sau khi gộp, **mọi flavor phải có cùng bộ key** (tránh dev có key mà prod thiếu → crash lúc chạy).
- Tên key `UPPER_SNAKE_CASE` (định danh Java hợp lệ), vì thành tên field `BuildConfig`.
- **Một key không được nằm ở cả `config.toml` lẫn secret.**
- Kiểu `config.toml` lấy từ TOML: chuỗi → `String`, số nguyên → `long` (`BuildConfig` field `long`), `true` / `false` → `boolean`; kiểu khác (số thực, ngày, mảng, bảng) → fail. **Secret luôn là `String`**.
- Ghi đè trong flavor phải cùng kiểu với `[common]`.
- Bộ key secret bắt buộc = key trong `secrets.example.toml`; `secrets.toml` thiếu key bắt buộc, giá trị rỗng, hoặc có key thừa → fail (chỉ khi variant cần nó, xem dưới).

**Chạy lúc nào** (cùng ý tưởng với release signing, §4a.1):

| Phần | Khi nào đọc | Thiếu / sai |
|---|---|---|
| `config.toml`, `secrets.example.toml` | Pha 2 (cấu hình), qua `providers.fileContents(...)` → input của configuration cache, sửa file là cache làm mới | Fail ngay mọi lệnh (file được commit nên luôn phải đúng) |
| `secrets.toml` | **Lười**: `androidComponents.onVariants { variant.buildConfigFields?.put(key, provider) }` với `Provider<BuildConfigField>` chỉ được lấy giá trị khi task `generate<Variant>BuildConfig` của variant đó nằm trong task graph | Chỉ fail variant cần secret đó: "Thiếu secret 'KEY' cho flavor 'prod' trong configs/env/secrets.toml". `secrets.example.toml` không có key nào → không cần `secrets.toml` |

- **Manifest placeholder**: mọi key của `config.toml` (sau khi gộp) còn được đặt vào `variant.manifestPlaceholders` (giá trị `toString()`), dùng trong manifest dạng `${KEY}` (vd. `android:scheme="${DEEPLINK_SCHEME}"`). **Secret không bao giờ thành placeholder** (manifest đọc được bằng `aapt2 dump`).
- `buildConfig = true` cho `:app` (đã có); field sinh ra có comment `// from configs/env/config.toml` hoặc `// secret` (không có giá trị trong comment).
- Code: `build-logic/convention/.../AppEnvConfig.kt` (parse + gộp + kiểm tra, hàm thuần, có unit test trong `build-logic`) và `AndroidApplicationConventionPlugin.kt` (gắn vào variant).
- **CI**: GitHub Secret `ENV_SECRETS_TOML` (toàn bộ nội dung `secrets.toml`); bước "Write env secrets" ghi ra `configs/env/secrets.toml` **chỉ khi** secret có giá trị (dùng `env:` + `printf '%s'`, không `echo` / không in log). Chưa có secret → bước không làm gì.

⚠️ **"Secret" trong `BuildConfig` vẫn nằm trong APK** và dịch ngược được (R8 không che chuỗi). Tách `secrets.toml` chỉ để **giá trị không nằm trong git**, không giữ được bí mật trên máy người dùng. Key thật sự quan trọng (vd. HMAC ký request có giá trị) phải ký ở server, hoặc ít nhất kết hợp Play Integrity; không đặt secret phía server vào đây.

Thêm key mới: thêm vào `config.toml` (hoặc `secrets.example.toml` + `secrets.toml` + cập nhật GitHub Secret `ENV_SECRETS_TOML`), rồi dùng `BuildConfig.KEY` trong `:app` (chỉ `:app` có `BuildConfig` theo flavor; module khác nhận giá trị qua Hilt qualifier như `@BaseUrl`).

## 5. Check kiến trúc

**Task `verifyModuleDependencies`** (mọi module Android/JVM, hook vào `preBuild` và `check`). Input: danh sách project path mà module khai báo trong mọi configuration (`implementation`, `api`, `compileOnly`, `runtimeOnly`, `debugImplementation`, `releaseImplementation`, `testImplementation`, `testFixturesImplementation`, `testFixturesApi`, `androidTestImplementation`, `ksp`), thu thập lúc cấu hình thành `List<String>` (tương thích configuration cache). Luật đọc từ `[[rules]]` của `configs/build/structure.toml` (mục 3a), vi phạm → fail với message chỉ rõ module + dependency + `reason`. Bảng dưới là nội dung hiện tại của file (đổi luật: sửa file, rồi sửa bảng này cho khớp):

| Module hiện tại | Không được phụ thuộc |
|---|---|
| bất kỳ, trừ `:app` | `:*:impl`, `:debugtool`, `:business:data` |
| `:core:**` | `:ui:**`, `:business:**`, `:feature:**`, `:app`, `:debugtool` — core dùng chung / sẽ publish chỉ phụ thuộc core (mục 11) |
| `:business:**` | `:ui:**`, `:feature:**` (business không biết UI, kể cả string) |
| `:debugtool` | `:business:**`, `:feature:**` |
| `:ui:translation` | mọi module khác (chỉ chứa resource, không phụ thuộc gì) |
| `:konsist` | mọi module khác (test kiến trúc đọc source dạng file, không cần phụ thuộc module) |

Ngoại lệ: `testFixtures(project(X))` được tính như phụ thuộc vào X (áp luật bình thường).

**Task `verifyReleaseHasNoDebugTool`** (chỉ `:app`, hook vào `check` và assemble / bundle của mọi variant `prod`): duyệt `prodDebugRuntimeClasspath` và `prodReleaseRuntimeClasspath` `.incoming.resolutionResult.allComponents` (flavor `prod` không bao giờ có debugtool; dev / qa / stg cố ý có, mục 4a), fail nếu có `ProjectComponentIdentifier` với `projectPath` = `[app].debugTool` của `structure.toml` (hiện `:debugtool`).

## 6. Kover

- Áp dụng cho mọi module; root aggregate (`kover(project(":x"))` cho tất cả) → `./gradlew koverHtmlReport`.
- Exclude: `*_Factory`, `*_MembersInjector`, `*_HiltModules*`, `Hilt_*`, `*_Impl` (Room), `*_Impl$*`, `*ComposableSingletons*`, `*.BuildConfig`, `*Module` / `*Module$*` (Hilt module), `*RouteKt` (composable root — xem screens.md), `*PreviewKt`, `*.di.*`.
- **Verify rule** `minBound([kover].minLineCoverage)` (line, hiện 70) cho module khớp `[kover].modules` của `structure.toml` (mục 3a), hiện là: `:core:common-kotlin`, `:core:common-android`, `:core:network`, `:core:connectivity`, `:core:navigation`, `:core:deeplink`, `:core:*:impl`, `:business:domain`, `:business:data`, `:feature:*:impl`, `:debugtool`. Module khác không đặt ngưỡng.

## 7. Roborazzi / Robolectric

- `src/test/resources/robolectric.properties`: `sdk=36` (nếu Robolectric 4.18.1 báo không hỗ trợ, dùng mức cao nhất được hỗ trợ) và `graphicsMode=NATIVE`.
- Ghi ảnh: `./gradlew recordRoborazziDebug`; kiểm tra: `./gradlew verifyRoborazziDebug`. Ảnh commit vào `src/test/screenshots/` của từng module.
- Thiết bị mặc định: `@Config(qualifiers = "w411dp-h891dp-xxhdpi")`; ảnh tablet/foldable mở: `w841dp-h701dp-xhdpi`.

## 8. `gradle.properties`

Thêm:

```properties
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
ksp.incremental=false   # KSP 2.3.14 + AGP 9 lỗi "Number of loaded files in snapshots differs" (decisions.md, T08)
```

Giữ nguyên `org.gradle.configuration-cache=true` và `kotlin.code.style=official` có sẵn.

## 9. Lệnh kiểm tra chuẩn

| Mục đích | Lệnh |
|---|---|
| Build debug + release (mọi variant) | `./gradlew assembleDebug assembleRelease` (`assembleRelease` gồm `prodRelease` → cần `configs/signing/release.*`) |
| Build một variant | `./gradlew :app:assembleDevDebug`, `:app:assembleQaRelease`, `:app:assembleProdRelease` |
| Unit test `:app` | `./gradlew :app:testDevDebugUnitTest` |
| Test + check kiến trúc + lint một module | `./gradlew :<module>:check` |
| Toàn bộ | `./gradlew check verifyRoborazziDebug koverVerify` |
| Coverage report | `./gradlew koverHtmlReport` |
| Test `build-logic` (included build, `./gradlew check` ở root **không** chạy) | `./gradlew -p build-logic check` |
| Phát qa / prod cho tester (user; agent chỉ chạy với `dry_run:true`) | `bundle exec fastlane distribute_qa` / `distribute_prod` (§12.6) |
| Giống CI | `./gradlew :app:assembleQaDebug :app:assembleQaRelease check verifyRoborazziDebug koverVerify` + `./gradlew -p build-logic check` |

## 10. CI (GitHub Actions) & bảo vệ `main`

**Workflow `.github/workflows/ci.yml`** (tên hiển thị *CI · Build & Test*; tên workflow đổi thoải mái, chỉ tên **job** `build` là check bắt buộc) — job `build` (tên check bắt buộc trong ruleset):
- Chạy khi: **chỉ** `pull_request` (mở / cập nhật) vào `main` hoặc `release/**`; merge PR **không** chạy lại CI (bỏ trigger `push` từ 2026-11-30, theo yêu cầu: ruleset bắt PR cập nhật theo base nên commit merge đúng bằng code đã test). `concurrency` theo ref, hủy run cũ (`cancel-in-progress`).
- Runner **`macos-latest`** khi CI chạy thật: ảnh Roborazzi được ghi trên macOS; Robolectric render font trên Linux khác → `verifyRoborazziDebug` sẽ fail giả trên Ubuntu. Repo public nên runner macOS miễn phí. **Trong lúc `CI_SKIP` = `"true"` (2026-12-01): tạm dùng `ubuntu-latest`**, vì job chỉ `echo` mà runner macOS có thể xếp hàng nhiều phút, làm PR không merge được (`runs-on` không đọc được `env` nên không tự chọn theo `CI_SKIP`).
- Bước: `actions/checkout` → `actions/setup-java` (Temurin 21) → `gradle/actions/setup-gradle` (`cache-read-only: false`: mỗi PR tự ghi cache, chỉ PR đó dùng lại; PR mới chạy lần đầu không có cache — chậm hơn khoảng 5–10 phút. Khi bật lại CI mà thấy chậm: thêm `schedule` chạy mỗi đêm trên `main` để làm mới cache dùng chung) → lệnh "Giống CI" ở mục 9 → khi fail: upload artifact `**/build/reports/**`, `**/build/test-results/**`, ảnh diff Roborazzi (`**/build/outputs/roborazzi/**`).
- **Chỉ build `qaDebug` + `qaRelease`** (không cần khóa release; `qaRelease` kiểm tra R8 / minify). `check` vẫn chạy unit test mọi variant của `:app` và mọi module, `verifyReleaseHasNoDebugTool`, `verifyModuleDependencies`, lint.
- Secret: chỉ `ENV_SECRETS_TOML` (tùy chọn, §4b; hiện chưa đặt vì chưa có secret). Khi cần CI build `prodRelease`: tạo `configs/signing/release.*` từ GitHub Secrets trong một job riêng (chưa làm).

- ⏸ **Tạm tắt** (2026-11-26, theo yêu cầu): `env.CI_SKIP: "true"` trong `ci.yml` → job `build` chỉ in một dòng rồi xanh (ruleset vẫn thỏa). Trong lúc tắt, agent **bắt buộc** chạy lệnh "Giống CI" (mục 9) ở local trước khi push và ghi kết quả vào body PR. Bật lại (một PR): `CI_SKIP: "false"` **và** đổi `runs-on` về `macos-latest` (comment trong `ci.yml` ghi lý do).

**Hai nơi cấu hình, nối với nhau bằng tên check `build`:**

| Nơi | Ở đâu | Quyết định |
|---|---|---|
| `.github/workflows/ci.yml` | trong code | CI **chạy gì**, khi nào; mỗi lần chạy tạo check `build` (xanh / đỏ) trên commit / PR. Không tự chặn gì |
| Ruleset `protect-main` (id `28142956`) | GitHub: Settings → Rules → Rulesets | **Có được merge không**: bắt buộc PR, check `build` xanh... |
| Cài đặt merge | GitHub: Settings → General → Pull Requests | Chỉ Create a merge commit, tự xóa branch sau merge |

⚠️ **Đổi tên job `build` trong `ci.yml` → phải sửa ruleset cùng lúc**; nếu không, ruleset chờ một check không bao giờ xuất hiện → mọi PR bị khóa. Ruleset / cài đặt không nằm trong code: đổi qua web hoặc `gh api repos/KhangTranMinh/pokepoke-android/rulesets/28142956` (token cần quyền Administration).

**Ruleset `protect-main`** (đã tạo 2026-11-26 bằng GitHub API; từ 2026-11-27 áp dụng cho `main` **và `release/**`** (§12.5), `do_not_enforce_on_create` của check `build` = true để tạo được branch release):
- Bắt buộc PR, **0 approval** (PR do agent tạo bằng token của user → tác giả là user, GitHub không cho tự approve; "review" = user bấm merge).
- Bắt buộc status check `build` xanh, branch phải cập nhật theo `main` (strict).
- Cấm force push, cấm xóa branch; **không có bypass** (kể cả admin — token của agent mang quyền admin).
- Repo chỉ bật **Create a merge commit** (tắt squash, rebase); ruleset cho phép duy nhất cách `merge`, **không** bật *Require linear history*. Mỗi PR trên `main` = commit `Txx: …` (nguyên vẹn, giữ `Co-Authored-By`) + commit `Merge pull request #N from <branch>` → cây git thấy rõ từng task rẽ ra / nhập vào; `git log --first-parent main` chỉ hiện các commit merge (mỗi dòng một PR); gỡ cả task: `git revert -m 1 <merge>`.
- Branch phải cập nhật theo `main` trước khi merge (strict): agent `git rebase main` trên branch chưa merge rồi `--force-with-lease` (giữ branch 1 commit, bong bóng gọn).

## 11. Module dùng chung (`:core:*`) & publish

Mục tiêu: sau này publish lên Maven, để project khác dùng lại, các phần sau:
- `build-logic`, cùng catalog `pokepoke`; core cùng catalog `coreLibs`.
- `:core:common-kotlin`, `:core:common-android`, `:core:connectivity`, `:core:network`, `:core:storage:*`, `:core:securestorage:*`.
- `:core:deeplink`, `:core:navigation`, `:core:testing`.

**Ranh giới = thư mục** (từ T15d):

| Nhóm | Module | Publish |
|---|---|---|
| `:core:*` | hạ tầng generic ở trên | ✅ (sau này) |
| `:ui:*` | `designsystem` (theme, `PokeIcons`, component), `common` (composable dùng chung), `translation` (string) | ❌ riêng của app |
| `:business:*`, `:feature:*`, `:app`, `:debugtool` | | ❌ |

**Luật đã áp dụng ngay**, để code hôm nay luôn publish được:
1. `:core:**` chỉ phụ thuộc `:core:**`. Luật nằm trong `[[rules]]` của `structure.toml` (mục 5) và được build kiểm tra.
2. `build.gradle.kts` của `:core:*` chỉ dùng catalog `pokepoke` + `coreLibs`, không dùng `libs` (mục 1.4).
3. Core không chứa string, resource hay giá trị riêng của app (URL, scheme, tên app). Những giá trị đó do `:app` cấp qua Hilt (`@BaseUrl`, `DeepLinkConfig`...) từ `BuildConfig` (mục 4b).
4. Core có sẵn Hilt module (`@InstallIn`), nên project dùng core phải dùng Hilt. Đây là điều kiện chấp nhận được vì cùng stack, cần ghi rõ trong README khi publish.
5. Phụ thuộc phải đi kèm khi dùng:
   - `deeplink` cần `navigation`.
   - Plugin `pokepoke.android.library` tự thêm `:core:testing` (`structure.toml` `[library]`), nên `testing` phải được publish cùng.

**Hướng phụ thuộc:** core → build-logic, một chiều (qua plugin + version trong `pokepoke`). Code build-logic không biết gì về core: mọi path module nằm ở `structure.toml`.

**Khi publish thật (chưa làm, YAGNI).** Khi đó cần:
- Plugin `pokepoke.publish`: dùng `maven-publish`, groupId `com.khangtm.pokepoke`, artifactId theo path (`core-network`, `core-storage-api`...).
- Version: build-logic + `pokepoke` chung một version; core + `coreLibs` có version riêng, vòng đời độc lập; cả hai tách khỏi `version.properties` của app.
- `consumer-rules.pro` cho R8 (kotlinx-serialization, Retrofit, Tink).
- `explicitApi()` và kiểm tra tương thích nhị phân (binary-compatibility-validator).
- Publish `testFixtures` của `storage:api`, `securestorage:api`, `navigation` (fake cho test). Cần kiểm chứng với AGP.
- `structure.toml` của project dùng: dependency trong `[library]` / `[feature.*]` vẫn là project path, nên cần cơ chế cho phép khai báo artifact Maven. Thiết kế lúc làm.
- Tên trong `core:securestorage` (`pokepoke_tink_keyset`, `android-keystore://pokepoke_master_key`) giữ nguyên. Không gây lỗi, vì dữ liệu và Keystore là riêng của từng app.

## 12. CD — Firebase App Distribution

Mục tiêu: build `qaRelease` / `prodRelease` rồi tự đẩy APK cho tester qua Firebase App Distribution. CD **không** thay CI: CI (mục 10) kiểm tra PR; CD chỉ build + phát hành, chạy sau khi code đã vào `main`.

### 12.1. App trên Firebase

Hai Firebase project. Prod tách khỏi qa: tester, quyền và (sau này) Crashlytics / Analytics không lẫn nhau. `stg` (T15i) là **app thứ hai trong project của qa** (cùng khóa debug, cùng service account, nhóm tester riêng `stg`). `dev` là app thứ ba trong project của qa (từ T26, để nhận push); `dev` không phát hành. Crashlytics (T28) bật trong console của cả hai project.

| Firebase project | Android app (package) | Variant phát hành | Khóa ký | SHA-1 | SHA-256 |
|---|---|---|---|---|---|
| `pokepoke2026` | `com.khangtm.pokepoke.dev` | `devDebug` (không phát hành; app có để nhận push và Google Sign-In, T26) | debug (cùng khóa với qa → cùng SHA) | `AE:10:40:82:5F:C5:AA:68:23:95:A7:F4:B6:3F:28:BC:4D:0B:A8:C1` | `B7:A5:BA:D4:10:37:66:F2:7F:FF:9C:4F:BB:07:D1:E3:7F:B3:DC:8F:84:49:28:CF:57:85:F4:87:DD:18:42:9D` |
| `pokepoke2026` | `com.khangtm.pokepoke.qa` | `qaRelease` | debug (`configs/signing/debug.keystore`, commit) | `AE:10:40:82:5F:C5:AA:68:23:95:A7:F4:B6:3F:28:BC:4D:0B:A8:C1` | `B7:A5:BA:D4:10:37:66:F2:7F:FF:9C:4F:BB:07:D1:E3:7F:B3:DC:8F:84:49:28:CF:57:85:F4:87:DD:18:42:9D` |
| `pokepoke2026` | `com.khangtm.pokepoke.stg` | `stgRelease` | debug (cùng khóa với qa → cùng SHA) | `AE:10:40:82:5F:C5:AA:68:23:95:A7:F4:B6:3F:28:BC:4D:0B:A8:C1` | `B7:A5:BA:D4:10:37:66:F2:7F:FF:9C:4F:BB:07:D1:E3:7F:B3:DC:8F:84:49:28:CF:57:85:F4:87:DD:18:42:9D` |
| `pokepoke2026-prod` | `com.khangtm.pokepoke` | `prodRelease` | release (`configs/signing/release.keystore`, alias `pokepoke`, không commit) | `D5:64:D8:DC:F9:C1:F8:4C:F5:9E:EF:E3:C9:8C:07:2A:7C:95:7D:77` | `EC:B5:0F:C4:75:94:47:9C:BD:8F:B1:1B:F9:AA:76:B4:65:A0:AF:81:F8:65:37:F2:4E:61:3E:7C:D4:B9:71:6C` |

- **SHA** lấy bằng lệnh `keytool -list -v -keystore configs/signing/<debug|release>.keystore -alias <alias>`. Mật khẩu nằm trong `.properties`; truyền qua `-storepass:env`, không in ra.
- **App Distribution không cần SHA.** Khai báo SHA để sau này dùng Google Sign-In, App Check hoặc Dynamic Links thì khỏi phải thêm lại.
- **Đổi khóa release thì phải cập nhật SHA của `pokepoke-prod`** (Firebase `pokepoke2026-prod` → Project settings → app → *Add fingerprint*) và cập nhật bảng trên.
- **`qaDebug` / `prodDebug` không phát hành.** Từ T24 bản debug dùng chung package với bản release cùng flavor (`com.khangtm.pokepoke.qa`, `com.khangtm.pokepoke`) nên dùng chung app Firebase, không cần app riêng. Riêng prod: khóa debug khác khóa release, nên cần thêm SHA-1 của khóa debug vào app `com.khangtm.pokepoke` khi muốn Google Sign-In chạy trên `prodDebug` (việc của user).
- **SDK Firebase (từ T26, FCM):** plugin `com.google.gms.google-services` (build.md §1.2) đọc `google-services.json` theo flavor, ưu tiên `app/src/<flavor>/` rồi tới `app/`: `app/google-services.json` của `pokepoke2026` (chứa app `.dev`, `.qa`, `.stg`) và `app/src/prod/google-services.json` của `pokepoke2026-prod` (app `com.khangtm.pokepoke`). Hai file **được commit** (API key trong đó không phải bí mật, đã nằm sẵn trong APK; giới hạn key ở Google Cloud Console). Thêm app Firebase mới (flavor mới) = tải lại file của project đó. Topic FCM theo flavor: `PUSH_TOPIC` ở §4b; backend gửi tin tới topic (backend docs/api.md §10).
- **Crashlytics (từ T28):** plugin `com.google.firebase.crashlytics` + `firebase-crashlytics` (BoM) ở `:app`. Thu thập tắt trong manifest (`firebase_crashlytics_collection_enabled` = false); `FirebaseCrashReporter` bật lên trong code chỉ khi `BuildConfig.CRASHLYTICS_ENABLED` (§4b: dev = false) **và** build không phải debug, còn lại là `NoOpCrashReporter` (chọn ở `CrashModule`). Upload mapping R8 tắt mặc định (build local / CI không cần mạng), chỉ lane `distribute_*` bật (§12.6). Interface `CrashReporter` ở `:core:common-kotlin` (contracts.md §1).

### 12.2. Workflow `distribute-qa.yml` / `distribute-prod.yml` (từ T15h)

Mỗi lane fastlane (§12.6) có **một workflow cùng tên**, để bấm trên GitHub giống hệt gõ lệnh ở máy. Trước T15h là một file `cd.yml` có input `env`; T15h xoá file đó.

| Workflow (tên trên Actions) | File | Lane | Chạy khi | GitHub Environment |
|---|---|---|---|---|
| **Distribute · QA** | `.github/workflows/distribute-qa.yml` | `distribute_qa` | merge **PR bump version** vào `release/**` (gate bên dưới); hoặc *Run workflow*, chọn branch `release/vX.Y.Z` ở *Use workflow from* | `qa` (chỉ branch `release/*`) |
| **Distribute · STG** (T15i) | `.github/workflows/distribute-stg.yml` | `distribute_stg` | **chỉ** *Run workflow*, chọn branch `release/vX.Y.Z` (không tự chạy, không gate) | `stg` (chỉ branch `release/*`) |
| **Distribute · Prod** | `.github/workflows/distribute-prod.yml` | `distribute_prod` | push tag `v*`; hoặc *Run workflow*, chọn **tag** ở *Use workflow from* | `prod` (**bắt buộc user duyệt**; chỉ tag `v*`) |

**Trigger:**

```yaml
# distribute-qa.yml
on:
  push:
    branches: ['release/**']
    paths: ['version.properties']   # PR fix không đổi version.properties → workflow không chạy
  workflow_dispatch:

# distribute-stg.yml
on:
  workflow_dispatch:

# distribute-prod.yml
on:
  push:
    tags: ['v*']
  workflow_dispatch:
```

Không có input: workflow chạy theo ref được chọn, lane tự kiểm tra ref khớp version (§12.6).

**Gate của qa — chỉ build khi merge PR bump version.** `distribute-qa.yml` có 2 job:

1. **`gate`** (không Environment, không secret, vài giây). `workflow_dispatch` → `build=true`. `push` → tìm PR ứng với commit vừa push (`gh api repos/<repo>/commits/<sha>/pulls`, token `github.token`, chọn PR có `merge_commit_sha` = `GITHUB_SHA`):

   | Trường hợp | Kết quả |
   |---|---|
   | Không có PR nào (vd. push **tạo** branch `release/vX.Y.Z` kèm commit sửa version, §12.5) | `build=false`, job xanh, in lý do |
   | PR có base ≠ branch đang push (vd. cắt branch từ `main` không kèm commit: commit là merge của một PR vào `main`) | `build=false` |
   | PR base = branch đang push, head **không** bắt đầu `bump/` | `build=false`; nếu PR có đổi `version.properties` thì thêm `::warning::` (version chỉ đổi qua PR bump) |
   | PR base = branch đang push, head bắt đầu `bump/`, danh sách file của PR (`gh api repos/<repo>/pulls/<n>/files --paginate`) **chỉ có** `version.properties` | `build=true` |
   | Như trên nhưng PR sửa thêm file khác | **fail** (đỏ) với message liệt kê file thừa; không build |

   Logic gate là logic của **sự kiện GitHub**, nên nằm trong workflow (bash), không nằm trong lane. Ở máy không có gate: user tự quyết lúc chạy lane.
2. **`distribute`**: `needs: gate`, `if: needs.gate.outputs.build == 'true'`. Dùng Environment `qa`, gọi lane `distribute_qa`.

Vì sao gate kiểm tra trên event `push` (commit merge) chứ không dùng `pull_request: closed`: với `push`, ref là `refs/heads/release/vX.Y.Z`, nên luật branch của Environment `qa` và `GITHUB_REF_NAME` trong lane chạy đúng như ở máy; với event PR, ref là `refs/pull/<n>/merge`.

| Sự kiện trên `release/vX.Y.Z` | Kết quả |
|---|---|
| Push tạo branch, kèm commit sửa version | gate: không có PR → **không build** |
| Merge PR `fix/...` (không đổi `version.properties`) | workflow không chạy (`paths`) |
| Merge PR `bump/...` chỉ sửa `version.properties` | **build qa** |
| Merge PR `bump/...` sửa thêm file khác | gate đỏ, không build |
| *Run workflow* | build qa (lane kiểm tra branch khớp version) |

Prod không có gate: tag `v*` do user push chính là lệnh phát, và Environment `prod` bắt user duyệt.

**Setup chung — composite action `.github/actions/setup-release/action.yml`:** `ruby/setup-ruby@v1` (`bundler-cache: true`, version theo `.ruby-version`), "Write env secrets" (§4b; composite action không đọc được `secrets`, nên nhận giá trị qua input `env-secrets-toml`, workflow truyền `${{ secrets.ENV_SECRETS_TOML }}`), Temurin 21, `setup-gradle` (`cache-read-only: true`), chấp nhận license SDK. Chạy sau `actions/checkout` (action nằm trong repo).

**Các bước của job `distribute`** (cả hai workflow):
1. `actions/checkout@v4` với `fetch-depth: 0` (ghi chú phát hành, kiểm tra tag).
2. `./.github/actions/setup-release`.
3. **Write credentials:** ghi secret ra đúng đường dẫn lane đọc (bảng §12.3) bằng `printf '%s'` qua `env:`, không echo; thiếu secret → fail rõ ràng. QA chỉ ghi file của qa; Prod ghi thêm `configs/signing/release.*`.
4. `bundle exec fastlane distribute_qa` / `distribute_prod`.
5. Lưu APK làm artifact (`actions/upload-artifact`, 14 ngày, `if: always()`, `if-no-files-found: ignore`): Firebase lỗi vẫn tải được bản đã build.
6. Remove secret files (`if: always()`): xoá mọi file ghi ở bước 3 và `configs/env/secrets.toml`.

**Khác:**
- Runner `ubuntu-latest`; chỉ build, không chạy test hay screenshot.
- `permissions`: QA `contents: read` + `pull-requests: read` (gate); Prod `contents: read`.
- `concurrency`: QA `distribute-qa-${{ github.ref }}`, `cancel-in-progress: true`; Prod `distribute-prod-${{ github.ref }}`, `cancel-in-progress: false`.
- Không chạy trên event `pull_request` (secret không lộ cho code chưa review). Không bị `CI_SKIP` ảnh hưởng (chỉ có trong `ci.yml`).
- Logic phát hành (kiểm tra version, ghi chú, build, upload) **chỉ** nằm trong lane; workflow chỉ có gate, setup, ghi / xoá file secret.
- **GitHub chạy workflow theo file trên chính ref được build.** Branch `release/*` cắt trước T15h (vd. `release/v1.0.0`, có `cd.yml` bash của T15f) vẫn dùng workflow cũ của nó, và *Run workflow* của *Distribute · QA* không chọn được branch đó (file chưa có). Workflow mới áp dụng cho branch release cắt từ `main` sau T15h; bản cũ thì phát bằng lane ở máy.

### 12.3. Cấu hình & secret

**Không bí mật → commit trong `fastlane/Fastfile`** (bảng cấu hình theo môi trường, §12.6; trước T15g nằm trong `env:` của `cd.yml`): App ID (`1:<số>:android:<hash>`) và alias nhóm tester chỉ là định danh. App ID đã nằm sẵn trong mọi APK có SDK Firebase; không có service account thì không làm được gì.

| Môi trường | Firebase App ID | Nhóm tester (alias) |
|---|---|---|
| qa | App ID của `com.khangtm.pokepoke.qa` trong `pokepoke2026`: `1:477109968891:android:a2888a4fc232aa4c26355e` | `qa` |
| stg | App ID của `com.khangtm.pokepoke.stg` trong `pokepoke2026`: `1:477109968891:android:f01249442119387026355e` | `stg` |
| prod | App ID của `com.khangtm.pokepoke` trong `pokepoke2026-prod`: `1:702504399810:android:b4dada09372e4efd8d1c5b` | `prod` |

Nhóm tester là **alias** của nhóm (Firebase → App Distribution → Testers & Groups → tên nhóm → alias), không phải tên hiển thị.

**Bí mật → GitHub → Settings → Environments.** Mỗi Environment có bộ giá trị riêng nhưng **cùng tên**, nên workflow không phải phân nhánh theo môi trường.

| Secret | `qa` | `stg` | `prod` | CI ghi ra file (= file có sẵn ở máy user, lane đọc) |
|---|---|---|---|---|
| `FIREBASE_SERVICE_ACCOUNT` | JSON key của service account `github-cd` thuộc `pokepoke2026` | **cùng JSON với `qa`** (cùng project) | JSON key của service account `github-cd` thuộc `pokepoke2026-prod` | qa, stg: `configs/credentials/github-cd.json`; prod: `configs/credentials/prod-github-cd.json` |
| `RELEASE_KEYSTORE_BASE64` | — | — | `base64 -i configs/signing/release.keystore` | `configs/signing/release.keystore` (`base64 -d`) |
| `RELEASE_PROPERTIES` | — | — | nội dung `configs/signing/release.properties` | `configs/signing/release.properties` |
| `ENV_SECRETS_TOML` (secret của repo, đã có, §4b) | dùng chung | dùng chung | dùng chung | `configs/env/secrets.toml` |

Mọi đường dẫn trên đều đã nằm trong `.gitignore` (`/configs/credentials/`, `/configs/signing/release.*`, `/configs/env/secrets.toml`). Ở máy user, các file này có sẵn; trên CI, chúng được ghi từ secret trước khi gọi lane và xoá ở bước cuối (§12.2).

- **Environment `prod`:** bật *Required reviewers* (user) và *Deployment branches and tags* chỉ cho tag `v*`.
- **Environment `stg`** (T15i): giống `qa` — chỉ cho branch `release/*`, không cần duyệt.
- **Environment `qa`:** chỉ cho branch `release/*` (*Selected branches and tags* → luật Branch `release/*`). Bản qa luôn build từ branch release, không build từ `main`; chạy tay từ `main` sẽ bị Environment từ chối.
- **Service account riêng `github-cd`, chỉ có role Firebase App Distribution Admin** (Google Cloud Console → IAM & Admin → Service accounts), mỗi project một cái. Tạo key JSON, dán vào secret, và giữ một bản ở `configs/credentials/` (tên file theo bảng trên) để chạy lane ở máy (§12.6).
- **Không dùng `firebase-adminsdk-…`:** service account này có quyền quản trị toàn bộ Firebase (Auth, Firestore, Storage, cấu hình...). Lộ key thì mất cả project. CD chỉ cần quyền phát bản.
- **Không bao giờ commit hay in ra** JSON key, keystore, mật khẩu (CLAUDE.md). Agent không đọc nội dung các file này, chỉ kiểm tra file có tồn tại.

### 12.4. Việc user làm tay (một lần, trước khi workflow chạy được)

1. ✅ **Firebase Console:** tạo 2 project `pokepoke2026` (qa) và `pokepoke2026-prod`.
2. ✅ **Thêm Android app vào mỗi project** (package và SHA theo bảng 12.1). Ghi **App ID** vào bảng 12.3.
3. **App Distribution** (mỗi project):
   - Mở *Get started*.
   - ✅ Tab *Testers & Groups*: nhóm `qa` (project qa) / `prod` (project prod), có email tester.
4. **Google Cloud Console** (mỗi project): tạo service account `github-cd`, role *Firebase App Distribution Admin*, tạo key JSON.
5. **GitHub → Settings → Environments:**
   - ✅ Tạo `qa` và `prod`, thêm secret theo bảng 12.3.
   - `prod`: bật Required reviewers và giới hạn tag `v*`.
6. ✅ **Đặt 2 file key JSON ở máy:** `configs/credentials/github-cd.json` (qa) và `configs/credentials/prod-github-cd.json` (prod), dùng cho lane fastlane (§12.6).
7. **Thêm stg (T15i):**
   - Firebase `pokepoke2026` → *Add app* → Android, package `com.khangtm.pokepoke.stg`, SHA giống qa (bảng 12.1). Ghi **App ID** vào bảng 12.3 / 12.6 (trước khi Sonnet làm T15i).
   - App Distribution của `pokepoke2026` → *Testers & Groups* → tạo nhóm alias `stg`, thêm email tester.
   - GitHub → Environments → tạo `stg`: *Deployment branches and tags* chỉ `release/*`; secret `FIREBASE_SERVICE_ACCOUNT` = cùng JSON với Environment `qa` (`configs/credentials/github-cd.json`). Service account `github-cd` của `pokepoke2026` có quyền trên cả project nên không cần key mới.
   - Thêm section `[stg]` (rỗng được) vào `configs/env/secrets.toml` ở máy (file có mà thiếu section → build fail) — làm **cùng lúc merge T15i**. GitHub Secret `ENV_SECRETS_TOML` **hiện chưa tạo** (run CD ghi `ENV_SECRETS_TOML:` rỗng; chưa có secret nào nên không cần, §4b) → không phải làm gì; khi nào tạo thì phải đủ 5 section.
8. **Chạy thử:** tạo `release/v1.0.0` từ `main` (§12.5; `version.properties` phải là 1.0.0), rồi Actions → *Distribute · QA* → *Run workflow* → branch `release/vX.Y.Z` (branch cắt sau T15h, §12.2), hoặc ở máy `bundle exec fastlane distribute_qa` (§12.6); hoặc merge một PR bump version vào branch đó. Tester nhận email mời và cài bằng app *Firebase App Tester*.

### 12.5. Quy trình release (mỗi version một branch `release/vX.Y.Z`)

Quy ước: **một branch cho một version**. Tên branch `release/vX.Y.Z` phải bằng tag `vX.Y.Z` và `version.properties`. Nhìn tên branch là biết đang test version nào, và hai kiểm tra của §12.2 chỉ là so sánh chuỗi.

```
main ──●──●──●───────────────────────────●(merge về)──●──
            \                            /
   release/v1.2.0 ●version──●fix──●fix──●bump──●tag v1.2.0
                   │không build          │qa    │prod (user duyệt)
```

Luồng của user:

1. Tạo `release/vX.Y.Z` **ở máy** từ `main` (hotfix thì từ tag `vX.Y.(Z-1)`, không từ `main`, để tính năng chưa phát hành không lẫn vào).
2. Commit sửa `versionName` + `versionCode` trong `version.properties` cho khớp tên branch.
3. Push branch **mới** (`git push -u origin release/vX.Y.Z`). **Không build**: push tạo branch bị bỏ qua (§12.2).
4. Các PR fix vào branch: không đụng `version.properties` nên không build.
5. PR bump cuối cùng (tăng `versionCode`): merge xong thì build qa.

| Việc | Branch / PR | Ai làm | Build |
|---|---|---|---|
| **Cắt release** (mới hoặc hotfix) | tạo `release/vX.Y.Z` ở máy, commit sửa version, `git push -u origin release/vX.Y.Z` | user | — |
| **Fix bug của bản release** | branch `fix/<slug>` từ `release/vX.Y.Z`, PR vào `release/vX.Y.Z` (1 commit, như task) | agent | — |
| **Bump version** (PR đổi `version.properties`) | branch `bump/vX.Y.Z-<versionCode>` từ `release/vX.Y.Z`, **chỉ** sửa `version.properties` (`versionName` / `versionCode` sửa tay); PR vào `release/vX.Y.Z`. Chỉ PR này kích hoạt build qa (gate §12.2: head `bump/`, chỉ đổi `version.properties`; sửa thêm file khác → gate đỏ). Lệch tên branch thì lane fail | agent hoặc user | qa |
| **Build tay** (qa / stg) | Actions → *Distribute · QA* (hoặc *Distribute · STG*) → *Run workflow*, chọn branch `release/vX.Y.Z`; stg ở máy: `bundle exec fastlane distribute_stg`; hoặc ở máy: `bundle exec fastlane distribute_qa` trên `release/vX.Y.Z` (§12.6) | user | qa |
| **Phát prod** | `git tag vX.Y.Z <commit trên release/vX.Y.Z> && git push origin vX.Y.Z`; hoặc ở máy: `git switch --detach vX.Y.Z` rồi `bundle exec fastlane distribute_prod` (tag đã push; **không** qua bước duyệt của Environment `prod`, §12.6) | user | prod |
| **Đưa fix về `main`** (lúc nào cũng được, nên làm sớm để ít conflict) | branch `merge/release-vX.Y.Z-<ngày>` tạo từ `release/vX.Y.Z` rồi `git merge origin/main` (giải conflict ở đây); PR vào `main` | agent hoặc user | — |

- **`versionName` / `versionCode` do user sửa tay** (commit cắt release và PR bump). CD không kiểm tra `versionCode`; user tự chịu trách nhiệm tăng nó (store không nhận `versionCode` không tăng).
- **Đã kiểm chứng (2026-11-30, `release/v1.1.0`):** ruleset `protect-main` (áp dụng cho `release/**`) **chấp nhận** push tạo branch release kèm commit sửa version không có trên `main`; *Distribute · QA* chạy, gate trả `build=false` (không có PR), không build.
- **Version chỉ đổi trên `release/*`:**
  - Không bump version trên `main`. `main` nhận version mới qua lần merge release về, và release sau cắt từ `main` thì bump tiếp.
  - Hai branch không cùng sửa `version.properties` nên khi merge về hầu như không conflict ở file này.
- **Không mở PR thẳng `release/vX.Y.Z` → `main`, phải đi qua branch `merge/...`.**
  - Ruleset bắt PR phải cập nhật theo base (strict). Sau khi cắt release, `main` thường đã có commit mới, nên PR thẳng sẽ báo *out-of-date*.
  - Muốn hết báo thì phải merge `main` vào `release/vX.Y.Z`: bằng nút *Update branch*, hoặc giải conflict trên web. Làm vậy là đẩy code chưa test vào release, và ruleset cũng cấm push thẳng vào `release/**`, nên bị kẹt.
  - Branch `merge/...` nhận `main` thay cho release: release giữ nguyên, conflict được giải ở đó.
  - Chỉ khi `main` chưa có commit mới kể từ lần đồng bộ trước thì PR thẳng mới merge được; trường hợp này hiếm nên không dùng.
- **PR merge về `main` chứa nhiều commit**, gồm các fix và bump. Đây là ngoại lệ duy nhất của luật "mỗi PR một commit" (CLAUDE.md). Commit merge vẫn tạo một bong bóng trên `main`.
- **Ruleset `protect-main` áp dụng cho cả `release/**`** (§10): bắt buộc PR, check `build` xanh, cấm push thẳng, force push và xoá branch.

### 12.6. Fastlane (từ T15g)

Logic phát hành nằm ở **một chỗ** (`fastlane/Fastfile`) và chạy giống hệt ở máy user và trên GitHub. Khác biệt duy nhất: trên GitHub, job phải ghi file service account (và khóa ký với prod) từ secret trước khi gọi lane (§12.2); ở máy user, các file này có sẵn.

**File:**

| File | Nội dung | Commit |
|---|---|---|
| `Gemfile` + `Gemfile.lock` | `source "https://rubygems.org"`; `gem "fastlane"`, ghim version bằng lock (bản stable mới nhất lúc làm T15g); nạp plugin bằng `eval_gemfile("fastlane/Pluginfile")` | có |
| `.ruby-version` | Ruby dùng chung cho máy và CI (xem "Ruby" bên dưới) | có |
| `fastlane/Appfile` | `package_name("com.khangtm.pokepoke")`, không chứa secret | có |
| `fastlane/Pluginfile` | `gem "fastlane-plugin-firebase_app_distribution"` (plugin chính chủ của Firebase) | có |
| `fastlane/Fastfile` | các lane + bảng cấu hình theo môi trường | có |
| `fastlane/report.xml`, `fastlane/README.md`, `fastlane/test_output/` | fastlane tự sinh | không (`.gitignore`) |

**Cấu hình theo môi trường** (hằng số đầu `Fastfile`; không bí mật, lý do ở §12.3):

| | qa | stg (T15i) | prod |
|---|---|---|---|
| Gradle task | `:app:assembleQaRelease` | `:app:assembleStgRelease` | `:app:assembleProdRelease` |
| APK | `app/build/outputs/apk/qa/release/app-qa-release.apk` | `app/build/outputs/apk/stg/release/app-stg-release.apk` | `app/build/outputs/apk/prod/release/app-prod-release.apk` |
| Firebase App ID | `1:477109968891:android:a2888a4fc232aa4c26355e` | `1:477109968891:android:f01249442119387026355e` | `1:702504399810:android:b4dada09372e4efd8d1c5b` |
| Nhóm tester (alias) | `qa` | `stg` | `prod` |
| File service account | `configs/credentials/github-cd.json` | `configs/credentials/github-cd.json` (cùng project với qa) | `configs/credentials/prod-github-cd.json` |
| Khóa ký | debug (`configs/signing/debug.*`, đã commit) | debug | `configs/signing/release.keystore` + `release.properties` |
| Kiểm tra version / ghi chú phát hành | branch `release/v<version>`; ghi chú từ lần đổi `version.properties` trước | **giống qa** | tag; ghi chú từ tag trước |

**Lane** (`platform :android`):

| Lane | Loại | Việc |
|---|---|---|
| `distribute_qa` | public | `distribute(env: :qa, dry_run:)` |
| `distribute_stg` | public | `distribute(env: :stg, dry_run:)` — điều kiện, kiểm tra, ghi chú phát hành giống `distribute_qa` (T15i) |
| `distribute_prod` | public | `distribute(env: :prod, dry_run:)` |
| `distribute` | private | gọi lần lượt 5 lane dưới, dừng ở lane đầu tiên fail |
| `check_version` | private | qa: branch = `release/v<version>`; prod: HEAD có tag `v<version>` và commit nằm trên `origin/release/v<version>` |
| `check_inputs` | private | có file service account; prod: có `configs/signing/release.*`; ở máy: working tree sạch và đã push |
| `release_notes` | private | ghi `build/cd/notes.txt` |
| `build` | private | `gradle(task: ...)` rồi kiểm tra APK tồn tại |
| `upload` | private | in tóm tắt (vd. `qa · 1.0.0 (1) · a1b2c3d → nhóm qa`), rồi `firebase_app_distribution(app:, groups:, android_artifact_type: "APK", android_artifact_path:, release_notes_file:, service_credentials_file:)` |

- **Mapping Crashlytics (T28):** lane `build` truyền `-PcrashlyticsMappingUpload=true`; `app/build.gradle.kts` đọc property này (mặc định `false`) vào `firebaseCrashlytics { mappingFileUploadEnabled }` của build type `release`. Chạy Gradle tay / CI (`ci.yml`) không truyền nên không upload và không cần mạng; bản `qaRelease` / `stgRelease` / `prodRelease` phát qua lane có mapping để crash đọc được tên class / dòng.
- **`dry_run:true`** (mọi lane public): chạy hết, kể cả build và in tóm tắt, chỉ bỏ qua upload. Dùng để thử ở máy và cho DoD.
- **Không hỏi xác nhận.** Gõ `distribute_qa` / `distribute_prod` đã là xác nhận; các check đã chặn mọi trường hợp phát sai; lane chạy cả trên CI, nơi không có ai trả lời. Thấy tóm tắt sai thì Ctrl+C.
- Mọi lỗi dùng `UI.user_error!` với message rõ ràng, vd. "branch main nhưng version.properties là 1.0.0 (cần branch release/v1.0.0)".
- Lệnh git gọi qua `sh` với **mảng tham số** (không ghép chuỗi shell).

**Điều kiện chạy.** `version` = `<versionMajor>.<versionMinor>.<versionPatch>` đọc từ `version.properties` ở HEAD. Ở máy, lane tự chạy `git fetch origin --tags` trước khi kiểm tra.

| Điều kiện | `distribute_qa` | `distribute_prod` |
|---|---|---|
| Vị trí code | branch hiện tại = `release/v<version>` | HEAD có tag `v<version>` |
| Lấy branch / tag từ đâu | CI (`is_ci`): `GITHUB_REF_NAME`; máy: `git branch --show-current` | CI: `GITHUB_REF_NAME`; máy: `git tag --points-at HEAD`, tìm `v<version>` |
| Nằm trên đúng release | (đúng sẵn nhờ tên branch) | commit của tag nằm trên `origin/release/v<version>` (`git branch -r --contains HEAD`) |
| Đã push (chỉ ở máy) | HEAD = `origin/release/v<version>` | tag có trên origin và trỏ đúng commit HEAD (`git ls-remote origin refs/tags/v<version>`) |
| Working tree sạch (chỉ ở máy) | bắt buộc | bắt buộc |
| File service account | `configs/credentials/github-cd.json` | `configs/credentials/prod-github-cd.json` |
| Khóa ký | không cần | `configs/signing/release.keystore` + `release.properties` |

Trên CI, "đã push" luôn đúng (checkout lấy đúng ref). Không kiểm tra tree sạch vì job vừa ghi file secret vào working tree (đều đã gitignore, nhưng không cần kiểm tra). Điều kiện riêng của GitHub (trigger, Environment `qa` / `prod`, bước duyệt) nằm ở §12.2, §12.3; lane không biết.

**Ghi chú phát hành** (giữ nguyên logic của T15f):
- Dòng đầu: `<versionName> (<versionCode>) · <7 ký tự SHA của HEAD>`, rồi một dòng trống, rồi danh sách commit `git log --no-merges --pretty='- %s'`.
- qa: commit từ lần đổi `version.properties` trước đó tới HEAD (`git log -n 2 --format=%H -- version.properties`, dòng thứ hai là mốc), tối đa 30. Chưa có mốc → 30 commit gần nhất.
- prod: commit từ tag `v*` trước (`git describe --tags --abbrev=0 --match 'v*' <tag>^`) tới tag hiện tại. Chưa có tag trước → 30 commit gần nhất.

**Xác thực Firebase:** `service_credentials_file` trỏ tới file service account ở bảng trên, cùng service account `github-cd` (chỉ role App Distribution Admin, §12.3) cho cả máy và CI. Không dùng `firebase login` / `firebase_cli_token`, không cần Node hay firebase-tools.

**Ruby:** kiểm tra fastlane (bản đã ghim) chạy được với Ruby của máy user (4.0.x). Được → `.ruby-version` ghi đúng bản đó, CI dùng cùng bản qua `setup-ruby`. Không được → ghim bản Ruby 3.x mới nhất mà fastlane hỗ trợ, ghi `decisions.md`, và thêm hướng dẫn cài (`mise` / `rbenv`) vào mục "Ở máy" bên dưới.

**Ở máy user:**

```sh
bundle config set --local path vendor/bundle     # một lần: gem cài trong repo (gitignore), không ghi vào thư mục gem của Homebrew
bundle install                                    # một lần (và sau mỗi lần Gemfile.lock đổi)

# qa
git switch release/vX.Y.Z && git pull --ff-only
bundle exec fastlane distribute_qa                # thử trước: distribute_qa dry_run:true

# prod (tag đã push)
git switch --detach vX.Y.Z
bundle exec fastlane distribute_prod
```

Cần có sẵn: JDK 21 + Android SDK, 2 file service account (§12.3), `configs/signing/release.*` (prod), `configs/env/secrets.toml` nếu có (§4b).

- **Phát prod từ máy bỏ qua bước duyệt của Environment `prod`** (user đã chấp nhận). Bù lại, lane vẫn chặn khi tag sai hoặc không có ở HEAD, commit không nằm trên `release/<tag>`, tree chưa sạch, hoặc tag chưa push.
- **Agent** chỉ chạy `distribute_*` với `dry_run:true` (phát cho tester thật là việc của user), không đọc hay in nội dung `configs/credentials/*.json`, chỉ kiểm tra file có tồn tại.
