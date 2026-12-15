# Contracts giữa các module

> **Nguồn chuẩn** cho mọi type public trong module `:api` và module không tách (`core:common-kotlin`, `ui:common`...). Implement đúng tên, package, chữ ký. Được phép thêm member `internal`/`private`; **không** đổi chữ ký public mà không ghi vào [`docs/decisions.md`](../decisions.md).
>
> Quy ước package = namespace module: `com.khangtm.pokepoke.<nhóm>.<tên>[.api|.impl]` (nhóm: `core`, `domain`, `data`, `feature`). Ví dụ `:core:storage:api` → `com.khangtm.pokepoke.core.storage.api`; module không tách như `:core:navigation` → `com.khangtm.pokepoke.core.navigation`.

---

## 1. `:core:common-kotlin` và `:core:common-android`

- `:core:common-kotlin` (Kotlin/JVM thuần, package `com.khangtm.pokepoke.core.common`): mọi type bên dưới trừ phần Hilt. Mọi module khác chỉ phụ thuộc module này.
- `:core:common-android` (Android library, package `com.khangtm.pokepoke.core.common.android`): `AppInfoImpl` (đọc `PackageManager`) và Hilt module cung cấp dispatchers, `@ApplicationScope`, `Clock`, binding `AppInfo`. `Clock` (`fun interface Clock { fun nowMillis(): Long }`) ở `:core:common-kotlin` (T29, dùng chung auth + heartbeat). Chỉ `:app` phụ thuộc để Hilt gom binding.
- `:core:storage:api`, `:core:securestorage:api` cũng là Kotlin/JVM thuần (không có `@Inject` class, không có Hilt module).

Kiểu kết quả của từng layer (luật dùng: [layers.md](layers.md)).

```kotlin
package com.khangtm.pokepoke.core.common

// ======== Layer data: Repository trả DataResult ========
sealed interface DataError {
    sealed interface Network : DataError {
        data object NoConnection : Network                    // IOException (không phải timeout), NetworkMonitor offline
        data object Timeout : Network                         // SocketTimeoutException
        data class Http(val code: Int, val errorCode: String? = null) : Network  // HTTP khác 2xx, khác 404; errorCode = `error.code` trong body lỗi của server (vd. "rate_limited"), null nếu không đọc được. Không giữ `error.message` của server (api.md §8: client dùng text đã dịch của mình) (T25a)
        data class Parse(val cause: Throwable) : Network      // SerializationException, lỗi map DTO → model
    }
    sealed interface Local : DataError {
        data class Read(val cause: Throwable) : Local         // Room / DataStore / Tink lỗi khi đọc
        data class Write(val cause: Throwable) : Local        // ... khi ghi
    }
    data object NotFound : DataError                          // HTTP 404, hoặc không có bản ghi trong storage
    data class Unexpected(val cause: Throwable) : DataError
}

sealed interface DataResult<out T> {
    data class Success<T>(val value: T) : DataResult<T>
    data class Failure(val error: DataError) : DataResult<Nothing>
}

/** Cách DUY NHẤT để Repository gọi data source: bắt mọi Throwable (trừ CancellationException — ném lại) → Failure(mapError(e)). */
suspend inline fun <T> dataResultOf(mapError: (Throwable) -> DataError, block: () -> T): DataResult<T>
/**
 * map mỗi giá trị → Success. Upstream ném lỗi → emit Failure(mapError(e)) rồi TỰ SUBSCRIBE LẠI upstream
 * (retryWhen, chờ backoff 1s, 2s, 4s… tối đa 30s; về lại 1s sau khi có Success). Flow trả về KHÔNG BAO GIỜ kết thúc vì lỗi.
 * CancellationException ném lại. Bản cài đặt: map { Success(it) }.retryWhen { e, _ -> emit(Failure(mapError(e))); delay(backoff); true }.
 */
fun <T> Flow<T>.asDataResult(mapError: (Throwable) -> DataError): Flow<DataResult<T>>
inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R>
inline fun <T, R> DataResult<T>.flatMap(transform: (T) -> DataResult<R>): DataResult<R>   // inline → gọi suspend được trong lambda

// ======== Layer domain: UseCase trả AppResult ========
sealed interface AppError {
    data object NoConnection : AppError          // không có mạng / timeout
    data object NotFound : AppError              // HTTP 404 hoặc không có dữ liệu
    data class Server(val code: Int, val errorCode: String? = null) : AppError  // HTTP khác 2xx/404; errorCode từ DataError.Network.Http; `:ui:common` map errorCode → text đã dịch (T25a)
    data class Unknown(val cause: Throwable? = null) : AppError  // parse lỗi, lỗi storage, lỗi khác
}

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

/** Network.NoConnection, Network.Timeout → NoConnection; NotFound → NotFound; Network.Http(c, e) → Server(c, e);
 *  Network.Parse(e), Local.Read(e), Local.Write(e), Unexpected(e) → Unknown(e). */
fun DataError.toAppError(): AppError
inline fun <T> DataResult<T>.toAppResult(mapError: (DataError) -> AppError = { it.toAppError() }): AppResult<T>
fun <T> Flow<DataResult<T>>.toAppResult(mapError: (DataError) -> AppError = { it.toAppError() }): Flow<AppResult<T>>
inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R>
inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T>
inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T>

// ======== Network-first (plan.md §5.2) — dùng trong UseCase ========
sealed interface FetchOutcome {
    data object Fetched : FetchOutcome                      // fetch + save thành công
    data object Offline : FetchOutcome                      // xác nhận không có mạng → dùng cache
    data class Failed(val error: DataError) : FetchOutcome  // lỗi khác → báo lỗi
}

/**
 * isOnline() == false → Offline (không gọi fetch).
 * fetch() → Success → Fetched; Failure(Network.NoConnection | Network.Timeout) → Offline; Failure(khác) → Failed(error).
 */
suspend fun runNetworkFirst(isOnline: () -> Boolean, fetch: suspend () -> DataResult<Unit>): FetchOutcome

/** Dữ liệu kèm nguồn: isOffline = true khi lấy từ cache vì không có mạng. */
data class DataSnapshot<out T>(val value: T, val isOffline: Boolean)

/**
 * runNetworkFirst → CHỈ SAU ĐÓ mới collect observe() (UI nhận đúng 1 lần emit đầu tiên cho mỗi lần tải):
 *  - Fetched: Success(v) → Success(DataSnapshot(v, false)); Failure(e) → Failure(e.toAppError())
 *  - Offline: Success(v) → Success(DataSnapshot(v, true)); Failure(NotFound) → Failure(AppError.NoConnection); Failure(e) khác → Failure(e.toAppError())
 *  - Failed(e): emit Failure(e.toAppError()), không đọc cache, không phát gì thêm (fetch là việc một lần, không phải luồng);
 *    tải lại = ViewModel gọi lại use case (Retry)
 * Sau lần emit đầu vẫn tiếp tục phát theo observe() (giữ nguyên cờ isOffline).
 */
fun <T> networkFirst(
    isOnline: () -> Boolean,
    fetch: suspend () -> DataResult<Unit>,
    observe: () -> Flow<DataResult<T>>,
): Flow<AppResult<DataSnapshot<T>>>

// ======== Dispatchers ========
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class IoDispatcher
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class DefaultDispatcher
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class ApplicationScope   // CoroutineScope sống theo app
// Hilt module trong core:common-android cung cấp: @IoDispatcher Dispatchers.IO, @DefaultDispatcher Dispatchers.Default,
// @ApplicationScope CoroutineScope(SupervisorJob() + Dispatchers.Default)

// ======== Thông tin app ========
data class AppVersion(val name: String, val code: Long)
interface AppInfo { val version: AppVersion }   // impl đọc PackageManager; Hilt binding trong core:common-android
```

### 1.1. `CrashReporter` (T28)

```kotlin
package com.khangtm.pokepoke.core.common
interface CrashReporter {
    fun setKey(key: String, value: String)      // gắn vào mọi báo cáo sau; cùng key thì thay giá trị
    fun log(message: String)                    // breadcrumb, hiện cùng báo cáo crash kế tiếp
    fun recordNonFatal(throwable: Throwable)    // lỗi đã xử lý; chưa nơi nào gọi (T28)
}
// testFixtures: FakeCrashReporter (keys, logs, nonFatals). Không có Firebase trong :core:*, feature, business.
```

- `:app` (package `com.khangtm.pokepoke.crash`, `di/CrashModule`) cung cấp `@Singleton CrashReporter`: `FirebaseCrashReporter` khi `crashCollectionEnabled(BuildConfig.CRASHLYTICS_ENABLED, BuildConfig.DEBUG)` (cờ flavor bật **và** không phải debug), còn lại `NoOpCrashReporter`. `FirebaseCrashReporter` bật thu thập trong code (manifest để tắt) và bỏ qua mọi lời gọi khi `FirebaseApp` chưa khởi tạo (Robolectric).
- Key: `flavor`, `versionName`, `versionCode` (đặt ở `PokePokeApplication.onCreate()`), `language` (`en` / `vi`, đặt ở `onCreate()` và mỗi lần `MainActivity` tạo lại). Breadcrumb: `logBackStackBreadcrumbs` ghi `screen: <tên class của NavKey trên cùng>` mỗi khi đổi, **không** kèm tham số (có thể chứa id). Không gửi dữ liệu cá nhân (username, token, nội dung request).

`LoadState` (trạng thái hiển thị Loading / Content / Error) là kiểu của UI → nằm ở `ui:common` (designsystem.md §2).

## 2. `:core:network` và `:core:connectivity`

Hai module Android library **không tách `api`/`impl`**: phần public là interface / helper, phần cài đặt là `internal` (feature không với tới), Hilt module `internal`. Chỉ `:app` cần phụ thuộc để Hilt gom binding. Nếu sau này có nhiều implementation hoặc cần contract trung lập thì mới tách `:api` (giữ nguyên package, feature chỉ đổi dòng dependency).

### 2.1. `:core:network`

`api(retrofit)` + `api(okhttp)` để module `:business:data` gọi API viết `interface XxxApi` (`@GET`...) và `:debugtool` viết OkHttp `Interceptor`; converter kotlinx-serialization là `implementation`.

```kotlin
package com.khangtm.pokepoke.core.network

/** Base URL do :app cung cấp theo flavor: @Provides @BaseUrl fun provideBaseUrl(): String = BuildConfig.BASE_URL (từ configs/env/config.toml, build.md §4b) */
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class BaseUrl

/** Interceptor bổ sung (vd. debugtool). Module khai báo @Multibinds Set<Interceptor> với qualifier này. */
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class AppInterceptors

interface ApiServiceFactory {
    fun <T : Any> create(service: Class<T>): T
}
inline fun <reified T : Any> ApiServiceFactory.create(): T = create(T::class.java)

/** Dùng trong Repository gọi Retrofit: dataResultOf({ it.toNetworkDataError(errorCodeParser) }) { api.xxx() }.
 *  SocketTimeoutException → Network.Timeout; IOException khác → Network.NoConnection; HttpException 404 → NotFound;
 *  HttpException khác → Network.Http(code, errorCode): errorCode do `parser` đọc từ tối đa 16 KB đầu của body lỗi (không có body / đọc lỗi / parser ném lỗi → null);
 *  SerializationException, IllegalArgumentException → Network.Parse(e); còn lại → Unexpected(e). */
fun Throwable.toNetworkDataError(parser: HttpErrorCodeParser = HttpErrorCodeParser.None): DataError

/** Hook trung lập: `:core:network` (dùng chung, sẽ publish) không biết format lỗi của backend nào. Repository inject parser của app và gọi
 *  dataResultOf({ it.toNetworkDataError(parser) }) { api.xxx() }. Bản của backend Pokepoke: `BackendErrorCodeParser` (`internal`, `:business:data`,
 *  đọc `{"error":{"code":...}}`, bind `@Binds HttpErrorCodeParser`; không đọc `message`). */
fun interface HttpErrorCodeParser {
    fun parse(body: String): String?   // trả null nếu body không có code
    companion object { val None: HttpErrorCodeParser }   // luôn null
}
```

Cài đặt (`internal`): OkHttpClient (connect 10s, read 15s, các interceptor từ `@AppInterceptors Set<Interceptor>`), `Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }`, Retrofit với `asConverterFactory("application/json".toMediaType())`, `@Multibinds @AppInterceptors abstract fun interceptors(): Set<Interceptor>`. Manifest khai báo `INTERNET`.

Header chung (T25a): `:app` đóng góp `ClientHeadersInterceptor` (`@IntoSet @AppInterceptors`, `NetworkHeadersModule`) thêm `Accept-Language` (`en` / `vi`: ngôn ngữ app đang chọn qua `AppCompatDelegate`, theo hệ thống → ngôn ngữ máy, không phải `vi` thì `en`; đọc mỗi request) và `X-Device-Name` (`Build.MANUFACTURER` + `Build.MODEL`, chỉ ASCII in được, ≤ 64 ký tự, rỗng → `Android`). `Authorization: Bearer` do `auth:impl` thêm (`BearerInterceptor`, §10, T25c).

testFixtures: `createTestApiServiceFactory(baseUrl: String, interceptors: Set<Interceptor> = emptySet()): ApiServiceFactory` — `ApiServiceFactory` thật, cùng cấu hình Json / OkHttp / Retrofit với production, dùng trong test Repository của `:business:data` với `MockWebServer`: `testImplementation(testFixtures(projects.core.network))`.

### 2.2. `:core:connectivity`

```kotlin
package com.khangtm.pokepoke.core.connectivity

interface NetworkMonitor {
    val isOnline: Flow<Boolean>   // phát trạng thái hiện tại khi collect, rồi mỗi thay đổi
    fun isOnlineNow(): Boolean    // NetworkCapabilities: INTERNET && VALIDATED
}
```

Cài đặt (`internal`): `NetworkMonitorImpl` (`callbackFlow` + `registerDefaultNetworkCallback`), Hilt `@Binds`. Manifest khai báo `ACCESS_NETWORK_STATE`. testFixtures: `FakeNetworkMonitor(var online: Boolean = true)`.

Tách khỏi `:core:network` để module chỉ cần biết trạng thái mạng (vd. sync, banner offline) không kéo theo Retrofit / OkHttp.

## 3. `:core:storage:api`

```kotlin
package com.khangtm.pokepoke.core.storage.api

interface KeyValueStoreFactory {
    /** Mỗi name là một file DataStore riêng ("<name>.preferences_pb"); cùng name trả cùng instance. */
    fun create(name: String): KeyValueStore
    /** Tên các store đang tồn tại trên disk (cho debugtool). */
    fun storeNames(): List<String>
}

interface KeyValueStore {
    val name: String
    fun observeString(key: String): Flow<String?>
    fun observeBoolean(key: String): Flow<Boolean?>
    fun observeLong(key: String): Flow<Long?>
    fun observeInt(key: String): Flow<Int?>
    suspend fun putString(key: String, value: String)
    suspend fun putBoolean(key: String, value: Boolean)
    suspend fun putLong(key: String, value: Long)
    suspend fun putInt(key: String, value: Int)
    suspend fun remove(key: String)
    suspend fun clear()
    fun observeAll(): Flow<Map<String, Any>>
}
```

Core storage / securestorage / Retrofit service / Room DAO là **data source**: được phép ném exception. Chỉ Repository gọi chúng, qua `dataResultOf` / `asDataResult` (layers.md).

Luật cài đặt (impl): mỗi key chỉ giữ một giá trị một kiểu (put kiểu khác thay giá trị cũ); `observeXxx` đọc theo tên key rồi ép kiểu (khác kiểu → `null`); tên store khớp `[A-Za-z0-9_.-]+` và không bắt đầu bằng `secure_`; file ở `filesDir/datastore/<name>.preferences_pb`.

testFixtures: `FakeKeyValueStoreFactory`, `FakeKeyValueStore` (in-memory `MutableStateFlow<Map<String, Any>>`, `hasBeenWritten` — `storeNames()` chỉ trả store đã ghi, `var failWith: Throwable?` → mọi thao tác ném lỗi để test nhánh `Local.*`), `KeyValueStoreContract` (bộ test chung chạy cho fake và impl).

## 4. `:core:securestorage:api`

```kotlin
package com.khangtm.pokepoke.core.securestorage.api

interface SecureStorageFactory {
    fun create(name: String): SecureStorage
    fun storeNames(): List<String>
}

interface SecureStorage {
    val name: String
    suspend fun get(key: String): String?
    fun observe(key: String): Flow<String?>
    suspend fun put(key: String, value: String)
    suspend fun remove(key: String)
    suspend fun clear()
    fun observeKeys(): Flow<Set<String>>
}
```

**impl**: DataStore Preferences file `secure_<name>.preferences_pb`; value lưu = Base64(`aead.encrypt(value.utf8, associatedData = key.utf8)`). `interface AeadProvider { fun aead(): Aead }` (internal trong impl) — bản thật: Tink `AeadConfig.register()`, `AndroidKeysetManager.Builder().withSharedPref(context, "pokepoke_tink_keyset", "pokepoke_tink_prefs").withKeyTemplate(KeyTemplates.get("AES256_GCM")).withMasterKeyUri("android-keystore://pokepoke_master_key").build().keysetHandle`. Unit test (Robolectric không có Android Keystore): `AeadProvider` test tạo keyset cleartext bằng `KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))`. `KeyValueStoreFactory.storeNames()` phải **loại** file có tiền tố `secure_`.

testFixtures: `FakeSecureStorageFactory`, `FakeSecureStorage` (`hasBeenWritten`, `var failWith: Throwable?` → mọi thao tác ném lỗi), `SecureStorageContract` (bộ test chung chạy cho fake và impl).

## 5. `:core:navigation`

Một module Android library **không tách `api`/`impl`** (cùng lý do `:core:network`, plan.md §4.3): cài đặt không kéo thêm thư viện nào ngoài Hilt và chỉ có một cài đặt. Contract bên dưới là public; `NavigatorImpl` và Hilt module là `internal`. Feature và `:app` đều `implementation(projects.core.navigation)`.

```kotlin
package com.khangtm.pokepoke.core.navigation

import androidx.navigation3.runtime.NavKey     // api(navigation3-runtime)

/** Key cần đăng nhập. Auth interceptor (feature:auth) xử lý. */
interface RequiresAuth
/** Key hiển thị toàn màn hình: shell ẩn bottom bar / navigation rail. */
interface FullScreen

sealed interface NavRequest {
    data class Push(val key: NavKey) : NavRequest
    data class ReplaceTop(val key: NavKey) : NavRequest   // thay key trên cùng; stack rỗng → như Push
    data class ResetTo(val keys: List<NavKey>) : NavRequest
}

interface Navigator {
    /** Back stack hiện tại (Compose state – đọc trong composition sẽ tự recompose). */
    val backStack: List<NavKey>
    /** Chạy interceptor rồi áp dụng. Không suspend; xử lý tuần tự trong scope nội bộ. */
    fun execute(request: NavRequest)
    /** Pop key trên cùng, không qua interceptor. Trả false nếu chỉ còn ≤ 1 key (activity tự finish). */
    fun goBack(): Boolean
}

sealed interface InterceptResult {
    data object Proceed : InterceptResult
    data class Redirect(val request: NavRequest) : InterceptResult
}

interface NavigationInterceptor {
    /** Nhỏ chạy trước. Onboarding = 0, Auth = 100. */
    val priority: Int
    /** currentStack: stack trước khi áp dụng request. */
    suspend fun intercept(request: NavRequest, currentStack: List<NavKey>): InterceptResult
}

/** Feature đăng ký màn hình của mình (Hilt @IntoSet). */
fun interface EntryProviderInstaller {
    fun install(scope: EntryProviderScope<NavKey>)    // androidx.navigation3.runtime.EntryProviderScope
}

/** Tab cấp cao nhất (Hilt @IntoSet). */
interface TopLevelDestination {
    val key: NavKey
    val order: Int
    @get:StringRes val label: Int
    val icon: ImageVector
    val selectedIcon: ImageVector
}
```

Luật của `Navigator` (`internal class NavigatorImpl`, `@ActivityRetainedScoped`, package `com.khangtm.pokepoke.core.navigation`, Hilt module ở `...core.navigation.di`):
- Interceptor sắp theo `priority`; chạy lần lượt; **Redirect đầu tiên thắng** và request redirect **không** bị intercept lại (tránh vòng lặp). Request được tiếp tục sau này (vd. sau login) đi qua `execute` lại nên vẫn bị intercept bình thường.
- `execute` xử lý tuần tự bằng `Mutex` trong `CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)` của retained component; `backStack` là `SnapshotStateList`.
- Stack chỉ giữ trong bộ nhớ (sống qua config change / đổi ngôn ngữ). Process death → mở lại từ đầu (chấp nhận).

testFixtures: `FakeNavigator` (ghi lại `requests: List<NavRequest>`, `backCount`, áp dụng request trực tiếp không interceptor), `NavigatorContract` (bộ test chung, chạy cho `FakeNavigator` và `NavigatorImpl`), `TestNavKey(id)`. Module khác dùng `testImplementation(testFixtures(projects.core.navigation))`.

## 6. `:core:deeplink`

Một module Android library **không tách `api`/`impl`** (tiêu chí plan.md §4.3): cài đặt chỉ dùng `java.net.URI` và Android framework (`PackageManager`, `PendingIntent` — vốn đã có trong chữ ký contract) + Hilt, chỉ có một cài đặt. Contract bên dưới là public; `DeepLinkDispatcherImpl`, `DeepLinkIntentFactoryImpl` và Hilt module (`...core.deeplink.di`) là `internal`. Phụ thuộc `api(projects.core.navigation)` (vì `NavRequest` nằm trong chữ ký). Feature, `:app` (và `:debugtool` nếu cần) `implementation(projects.core.deeplink)`.

```kotlin
package com.khangtm.pokepoke.core.deeplink

/** Link đã chuẩn hóa: pokepoke://pokemon/25 và https://pokepoke.com/pokemon/25 → segments ["pokemon","25"]. */
data class DeepLink(val segments: List<String>, val query: Map<String, String>)

/** :app cung cấp theo flavor: DeepLinkConfig(setOf(BuildConfig.DEEPLINK_SCHEME), setOf(BuildConfig.DEEPLINK_HOST)) — build.md §4b, deeplinks.md §1 */
data class DeepLinkConfig(val schemes: Set<String>, val hosts: Set<String>)

/** Feature đăng ký (Hilt @IntoSet). Trả null nếu không khớp. */
fun interface DeepLinkHandler {
    fun handle(link: DeepLink): NavRequest?
}

interface DeepLinkDispatcher {
    /** Parse → handler đầu tiên khớp → navigator.execute(request). Trả false nếu URI không hợp lệ / không handler nào khớp. */
    fun dispatch(uri: String): Boolean
}

/** Pattern dạng "pokemon/{id}". match trả map tham số, hoặc null nếu không khớp (số segment phải bằng nhau). */
class DeepLinkPattern(pattern: String) {
    fun match(link: DeepLink): Map<String, String>?
}

/** PendingIntent mở app với URI (dùng cho push notification / debugtool). */
interface DeepLinkIntentFactory {
    fun pendingIntent(uri: String, requestCode: Int): PendingIntent
}
```

- Parse bằng `java.net.URI` (test được trên JVM). Scheme custom: segments = `[host] + path segments`. Scheme `https`/`http`: host phải thuộc `hosts`, segments = path segments. Segment rỗng bị bỏ; `/` → `[]`.
- `DeepLinkIntentFactory` impl: `packageManager.getLaunchIntentForPackage(packageName)` + `action = VIEW`, `data = uri`, `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TOP`, `PendingIntent.FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT`.

## 7. `:ui:common` và `:ui:designsystem`

Xem [designsystem.md](designsystem.md) (chữ ký composable dùng chung).

## 8. Core business: `:business:domain` và `:business:data` — Pokémon

Một chỗ duy nhất cho business cốt lõi của app (Pokémon §8, Favourite §8b). Luật chung: [layers.md](layers.md) §1.1. Feature chỉ phụ thuộc `:business:domain`; chỉ `:app` phụ thuộc `:business:data` (để Hilt gom binding). Không tạo thêm module business khác; dữ liệu chỉ một feature dùng nằm trong feature đó.

### 8.1. `:business:domain` — model, repository interface, use case

**Kotlin/JVM thuần** (build.md §3), package gốc `com.khangtm.pokepoke.business.domain`, phần Pokémon ở sub-package `.pokemon`. Không Android, không Retrofit / Room / DTO, không biết `NetworkMonitor`. Use case `Impl` + Hilt module (`...business.domain.di`, `hilt-core`) là `internal`.

```kotlin
package com.khangtm.pokepoke.business.domain.pokemon

/** thumbnailUrl: list / grid / favourite / cây tiến hóa; imageUrl (artwork lớn): header Details. Cả hai là URL tuyệt đối do backend trả. */
data class PokemonSummary(val id: Int, val name: String, val imageUrl: String, val thumbnailUrl: String)

data class PokemonDetail(
    val summary: PokemonSummary,
    val heightDecimeters: Int,
    val weightHectograms: Int,
    val baseExperience: Int?,
    val types: List<PokemonType>,           // theo slot
    val abilities: List<PokemonAbility>,    // theo slot
    val stats: List<PokemonStat>,
    val evolutionChain: EvolutionStage,     // gốc của chuỗi
)

data class PokemonAbility(val name: String, val isHidden: Boolean)    // name: key API, vd "overgrow"
data class PokemonStat(val type: StatType, val baseValue: Int)

data class EvolutionStage(
    val pokemon: PokemonSummary,
    val condition: EvolutionCondition?,      // null ở gốc
    val evolvesTo: List<EvolutionStage>,
)
data class EvolutionCondition(val trigger: EvolutionTrigger, val minLevel: Int?, val item: String?)

enum class EvolutionTrigger { LEVEL_UP, USE_ITEM, TRADE, OTHER;
    companion object { fun fromKey(key: String): EvolutionTrigger }   // "level-up","use-item","trade", còn lại OTHER
}

enum class PokemonType(val key: String) {
    NORMAL("normal"), FIRE("fire"), WATER("water"), ELECTRIC("electric"), GRASS("grass"), ICE("ice"),
    FIGHTING("fighting"), POISON("poison"), GROUND("ground"), FLYING("flying"), PSYCHIC("psychic"),
    BUG("bug"), ROCK("rock"), GHOST("ghost"), DRAGON("dragon"), DARK("dark"), STEEL("steel"),
    FAIRY("fairy"), UNKNOWN("unknown");
    companion object { fun fromKey(key: String): PokemonType }        // không khớp → UNKNOWN
}

enum class StatType(val key: String) {
    HP("hp"), ATTACK("attack"), DEFENSE("defense"), SPECIAL_ATTACK("special-attack"),
    SPECIAL_DEFENSE("special-defense"), SPEED("speed"), UNKNOWN("unknown");
    companion object { fun fromKey(key: String): StatType }
}

// PokemonFormat.kt — format hiển thị dữ liệu (không phải text UI)
object PokemonFormat {
    fun displayId(id: Int): String = "#" + id.toString().padStart(4, '0')     // #0025, #1025, #10001
    fun displayName(apiName: String): String   // "mr-mime" → "Mr Mime", "pikachu" → "Pikachu"
}

/**
 * Repository (SSOT): observe* chỉ đọc local, refresh* gọi network rồi lưu (one-shot, layers.md §1.2).
 * Mọi hàm trả DataResult, không ném exception. "Không có dữ liệu" của observe một bản ghi → Failure(DataError.NotFound).
 * Cài đặt ở :business:data. Không có hàm save* public: cách lưu (luật merge) là việc của data.
 */
interface PokemonRepository {
    /** Các Pokémon có vị trí trong list, sắp theo vị trí, tối đa `limit` (rỗng nếu chưa có). */
    fun observeList(limit: Int): Flow<DataResult<List<PokemonSummary>>>
    /** null = chưa từng lưu trang nào. */
    fun observeTotalCount(): Flow<DataResult<Int?>>
    fun observeDetail(id: Int): Flow<DataResult<PokemonDetail>>
    /** Tìm offline trong storage: query đã chuẩn hóa (trim, lowercase) là một phần của name, hoặc toàn số và bằng id. Sắp theo id, tối đa `limit`, rỗng nếu không có. */
    fun observeSearchLocal(query: String, limit: Int): Flow<DataResult<List<PokemonSummary>>>
    /** Giữ thứ tự của `ids`, bỏ id không có trong storage. */
    fun observeSummaries(ids: List<Int>): Flow<DataResult<List<PokemonSummary>>>

    /** Tải trang [offset, offset + limit) từ API rồi lưu (gán vị trí offset + index, cập nhật totalCount; không đụng detail). */
    suspend fun refreshPage(offset: Int, limit: Int): DataResult<Unit>
    /** query đã chuẩn hóa. Tìm gần đúng trên server: lưu summary của từng kết quả (không đổi vị trí list, không đụng detail), trả id theo thứ tự xếp hạng của server (rỗng = không có). Đọc lại bằng observeSummaries. */
    suspend fun refreshSearch(query: String): DataResult<List<Int>>
    /** Tải detail gộp (một request) rồi lưu summary + detail trong một transaction (không đổi vị trí list). */
    suspend fun refreshDetail(id: Int): DataResult<Unit>
}

const val POKEMON_PAGE_SIZE = 20
const val POKEMON_SEARCH_LIMIT = 20   // backend cho 1..50
data class PageResult(val visibleCount: Int, val isOffline: Boolean, val endReached: Boolean)
sealed interface SearchOutcome {
    data class Found(val items: List<PokemonSummary>, val isOffline: Boolean) : SearchOutcome   // items không rỗng
    data object NotFound : SearchOutcome
}

fun interface ObservePokemonListUseCase { operator fun invoke(limit: Int): Flow<AppResult<List<PokemonSummary>>> }
fun interface LoadPokemonPageUseCase { suspend operator fun invoke(offset: Int): AppResult<PageResult> }
fun interface SearchPokemonUseCase { suspend operator fun invoke(query: String): AppResult<SearchOutcome> }
fun interface ObservePokemonDetailUseCase { operator fun invoke(id: Int): Flow<AppResult<DataSnapshot<PokemonDetail>>> }
```

Use case (`Impl` chỉ inject `PokemonRepository`). Kiểm tra offline nằm trong `refresh*` của data (trả `Network.NoConnection` ngay) nên use case gọi helper với `isOnline = { true }`:

- `ObservePokemonList(limit)` = `repository.observeList(limit).toAppResult()`.
- `LoadPokemonPage(offset)`: `runNetworkFirst({ true }) { repository.refreshPage(offset, POKEMON_PAGE_SIZE) }`; `target = offset + POKEMON_PAGE_SIZE`; `total` = `repository.observeTotalCount().first()` (Failure → trả Failure); `endReached = total != null && target >= total`:
  - `Fetched` → `Success(PageResult(target, isOffline = false, endReached))`.
  - `Offline` → `repository.observeList(target).first()`: `Success(list)` và `list.size > offset` → `Success(PageResult(target, isOffline = true, endReached))`; `Success` nhưng không có thêm item → `Failure(AppError.NoConnection)`; `Failure(e)` → `Failure(e.toAppError())`.
  - `Failed(e)` → `Failure(e.toAppError())`.
- `SearchPokemon(query)`: `q = query.trim().lowercase()` (rỗng → `Success(NotFound)`); `repository.refreshSearch(q)` (không dùng `runNetworkFirst` vì cần danh sách id):
  - `Success(ids)`: rỗng → `Success(NotFound)`; còn lại `observeSummaries(ids).first()` → `Success(Found(items, isOffline = false))` (đọc ra rỗng → `NotFound`; `Failure(e)` → `Failure(e.toAppError())`).
  - `Failure(Network.NoConnection | Network.Timeout)` (cùng luật `runNetworkFirst`) → `observeSearchLocal(q, POKEMON_SEARCH_LIMIT).first()`: có kết quả → `Success(Found(items, isOffline = true))`; rỗng → `Failure(NoConnection)` (không biết server có hay không); `Failure(e)` → `Failure(e.toAppError())`.
  - `Failure(NotFound)` → `Success(NotFound)`; `Failure(Http(400, "invalid_parameter"))` (query backend không nhận, vd. có dấu cách / ký tự lạ) → `Success(NotFound)`; lỗi khác → `Failure(e.toAppError())`.
- `ObservePokemonDetail(id)` = `networkFirst({ true }, fetch = { repository.refreshDetail(id) }, observe = { repository.observeDetail(id) })`.

testFixtures:
- `FakePokemonRepository` — in-memory, cùng luật merge với data. Có "server" giả do test cấu hình: `serverList: List<PokemonSummary>`, `serverDetails: Map<Int, PokemonDetail>`; `refreshPage` / `refreshDetail` chép từ server giả vào storage giả (detail không có trên server → `Failure(NotFound)`); `refreshSearch` trả `serverSearch[q]` (`Map<String, List<PokemonSummary>>`, có thứ tự xếp hạng) nếu có, không thì các Pokémon đã biết có name chứa `q` / id bằng `q`, và lưu summary; `var refreshError: DataError?` (khác null → mọi `refresh*` trả Failure đó, storage không đổi); `var failWith: DataError?` (khác null → mọi hàm trả Failure); seed storage trực tiếp: `seedList(items, offset, totalCount)`, `seedSummary(summary)`, `seedDetail(detail)`; đếm lời gọi `refreshCalls`.
- `PokemonFixtures` (bulbasaur/ivysaur/venusaur, eevee với 8 nhánh, pikachu; URL ảnh giống JSON mẫu thật, host dev).
- Use case là `fun interface` → ViewModel test fake bằng lambda.

### 8.2. `:business:data` — API, DTO, Room, cài đặt repository

Android library (`pokepoke.android.library` + `pokepoke.hilt` + `pokepoke.room` + `pokepoke.kotlin.serialization`), namespace `com.khangtm.pokepoke.business.data`, phần Pokémon ở sub-package `.pokemon`. **Mọi thứ `internal`**; Hilt module (`...business.data.di`) bind `PokemonRepository`, cung cấp `PokemonApi` (`apiServiceFactory.create()`) và `PokemonDatabase` (`@Singleton`). Phụ thuộc: `api(projects.business.domain)`, `implementation(projects.core.network)`, `implementation(projects.core.connectivity)`; test: `testFixtures(projects.core.network)` (`createTestApiServiceFactory`), `testFixtures(projects.core.connectivity)` (`FakeNetworkMonitor`), MockWebServer, JSON mẫu **thật** lấy từ backend dev (`curl` list / detail 1, 25, 133 / search `pikahcu`, không sửa) trong `src/test/resources/backend_*.json`.


```kotlin
// toàn bộ DTO là internal; hợp đồng: pokepoke-backend docs/api.md §2–§3. Json của :core:network: ignoreUnknownKeys.
internal interface PokemonApi {
    @GET("v1/pokemon") suspend fun list(@Query("offset") offset: Int, @Query("limit") limit: Int): PokemonListDto
    @GET("v1/pokemon/{id}") suspend fun detail(@Path("id") id: Int): PokemonDetailDto
    @GET("v1/pokemon/search") suspend fun search(@Query("q") query: String, @Query("limit") limit: Int): PokemonSearchDto
}
@Serializable data class PokemonItemDto(val id: Int, val name: String, val imageUrl: String, val thumbnailUrl: String)  // `types` bỏ qua
@Serializable data class PokemonListDto(val total: Int, val items: List<PokemonItemDto>)
@Serializable data class PokemonSearchDto(val items: List<PokemonItemDto>)
@Serializable data class PokemonDetailDto(
    val id: Int, val name: String, val imageUrl: String, val thumbnailUrl: String,
    val heightDecimeters: Int, val weightHectograms: Int, val baseExperience: Int? = null,
    val types: List<String>, val abilities: List<AbilityDto>, val stats: List<StatDto>, val evolutionChain: EvolutionNodeDto,
)
@Serializable data class AbilityDto(val name: String, val isHidden: Boolean)
@Serializable data class StatDto(val name: String, val baseValue: Int)
@Serializable data class EvolutionNodeDto(val pokemon: PokemonItemDto, val condition: EvolutionConditionDto? = null, val evolvesTo: List<EvolutionNodeDto> = emptyList())
@Serializable data class EvolutionConditionDto(val trigger: String, val minLevel: Int? = null, val item: String? = null)
```

Mapper:
- `PokemonItemDto` → `PokemonSummary(id, name, imageUrl, thumbnailUrl)` (không còn dựng URL ảnh hay tách id từ URL: `PokemonImageUrls` đã bỏ).
- Detail = **một** request (`api.detail(id)`) trong `refresh(...)`. `types` / `stats[].name` / `abilities[].name` / `condition.trigger` là key PokeAPI: map qua `PokemonType.fromKey` / `StatType.fromKey` / `EvolutionTrigger.fromKey` như cũ (key lạ → `UNKNOWN` / `OTHER`). Cây tiến hóa map đệ quy; `condition` của gốc luôn `null`.
- `refreshSearch(q)`: `api.search(q, POKEMON_SEARCH_LIMIT)` → `dao.saveSummaries(...)` (một transaction, không đổi vị trí list, không đụng detail) → trả id theo thứ tự server. Offline → `Network.NoConnection` ngay.

`internal class PokemonRepositoryImpl(api, dao, networkMonitor, @IoDispatcher)`:
- `refresh*`: `networkMonitor.isOnlineNow() == false` → `Failure(Network.NoConnection)` ngay, không gọi API (không chờ timeout); còn lại = `dataResultOf({ it.toNetworkDataError(errorCodeParser) }) { api… → map }.flatMap { dataResultOf({ DataError.Local.Write(it) }) { dao.save…(it) } }`: lỗi network / map → `Network.*` / `NotFound`, storage không đổi; lỗi ghi → `Local.Write`.
- `observe*` = Flow của DAO bọc `asDataResult { DataError.Local.Read(it) }` (Flow tạo lười trong `flow { emitAll(...) }`, decisions.md T13); `observeDetail` map `null` → `Failure(NotFound)`.
- DAO (`abstract class`) có `saveList(items, offset, totalCount)`, `saveSummary(...)`, `saveSummaries(items)`, `saveDetail(detail)` (đều `@Transaction`), `observeSearch(query, id, limit)` (`instr(name, :query) > 0 OR id = :id ORDER BY id`, dùng `instr` thay `LIKE` để `%` / `_` là ký tự thường) — luật merge bên dưới.

Room `PokemonDatabase` (`pokemon.db`, version 2 — T25b thêm `thumbnail_url`; schema xuất ở `business/data/schemas/`, `fallbackToDestructiveMigration(dropAllTables = true)` vì là cache):

| Bảng | Cột |
|---|---|
| `pokemon` | `id` INT PK, `name` TEXT, `image_url` TEXT, `thumbnail_url` TEXT, `list_position` INT NULL (index), index `name` |
| `pokemon_detail` | `pokemon_id` INT PK, `height` INT, `weight` INT, `base_experience` INT NULL, `types_json`, `abilities_json`, `stats_json`, `evolution_json` TEXT, `updated_at` INT |
| `list_meta` | `id` INT PK (luôn 0), `total_count` INT |

- JSON column dùng `@Serializable` record **internal** (không gắn `@Serializable` lên business model).
- `saveList` trong transaction: với mỗi item → `INSERT OR IGNORE` + `UPDATE name, image_url, thumbnail_url`; `UPDATE pokemon SET list_position = NULL WHERE list_position = :pos AND id != :id`; `UPDATE pokemon SET list_position = :pos WHERE id = :id`; upsert `list_meta`.
- `saveSummary` không đổi `list_position`, không đụng detail; `saveDetail` = `saveSummary(detail.summary)` + upsert detail, không đổi vị trí.

## 8b. Core business: Favourite (trong `:business:domain` / `:business:data`)

Favourite là business model riêng, dùng `PokemonSummary` của §8. Không biết gì về đăng nhập: chặn khi chưa login, tải lại sau login và xóa khi logout do `feature:favourite` lo (§11). **Nguồn sự thật = server** (backend `docs/api.md` §6), Room `FavouriteDatabase` chỉ là cache của nó (T25d).

### 8b.1. `:business:domain` — sub-package `.favourite`

Use case `Impl` + binding Hilt `internal` (cùng Hilt module của domain).

```kotlin
package com.khangtm.pokepoke.business.domain.favourite

data class FavouriteEntry(val pokemonId: Int, val addedAtEpochMillis: Long)
data class FavouritePokemon(val pokemon: PokemonSummary, val addedAtEpochMillis: Long)

/** Cài đặt ở :business:data. Mọi hàm trả DataResult. observe* đọc cache; refresh / toggle / remove đi qua server. */
interface FavouriteRepository {
    fun observeFavourites(): Flow<DataResult<List<FavouriteEntry>>>     // mới thêm trước
    fun observeIsFavourite(pokemonId: Int): Flow<DataResult<Boolean>>
    suspend fun refresh(): DataResult<Unit>                              // GET v1/me/favourites → thay cả bảng cache (+ lưu summary vào cache Pokémon); offline → Failure(Network.NoConnection) ngay
    suspend fun toggle(pokemonId: Int): DataResult<Boolean>              // lạc quan: offline → Failure(NoConnection) không đổi gì; ghi cache → PUT / DELETE; lỗi → hoàn tác cache + Failure. Trả trạng thái mới (true = vừa thêm)
    suspend fun remove(pokemonId: Int): DataResult<Unit>                 // cùng luật toggle (DELETE)
    suspend fun clear(): DataResult<Unit>                                // chỉ cache (logout / 401), server giữ nguyên
}

/** observeFavourites() flatMapLatest PokemonRepository.observeSummaries(ids) → ghép addedAt, giữ thứ tự mới nhất trước, bỏ id không có summary. Failure ở bất kỳ bước nào → Failure. */
fun interface ObserveFavouritePokemonUseCase { operator fun invoke(): Flow<AppResult<List<FavouritePokemon>>> }
fun interface ObserveIsFavouriteUseCase { operator fun invoke(pokemonId: Int): Flow<AppResult<Boolean>> }
/** Kéo danh sách favourite của user từ server về cache (`FavouriteRepository.refresh`). */
fun interface RefreshFavouritesUseCase { suspend operator fun invoke(): AppResult<Unit> }
/** Success(trạng thái SAU khi toggle: true = vừa thêm). Đi qua server: `409 favourite_limit_reached` → `Failure(Server(409, "favourite_limit_reached"))`, offline → `Failure(NoConnection)`. */
fun interface ToggleFavouriteUseCase { suspend operator fun invoke(pokemonId: Int): AppResult<Boolean> }
fun interface RemoveFavouriteUseCase { suspend operator fun invoke(pokemonId: Int): AppResult<Unit> }
fun interface ClearFavouritesUseCase { suspend operator fun invoke(): AppResult<Unit> }
```

testFixtures: `FakeFavouriteRepository` (in-memory, cùng luật, `var failWith: DataError?`); `FakeFavouriteRepository` có thêm `var serverFavourites: List<FavouriteEntry>?` (`refresh()` chép vào kho) và `refreshCount`; `FakeFavourites` giữ một trạng thái chung và **lộ 6 use case dạng property** `observeFavouritePokemon`, `observeIsFavourite`, `refresh` (đếm `refreshCount`), `toggle`, `remove`, `clear` (một class không implement được cả 6 `fun interface` vì `invoke` trùng chữ ký trên JVM; test truyền `fake.toggle`...): `val ids = MutableStateFlow<List<Int>>(emptyList())` (mới nhất trước), `val summaries: MutableMap<Int, PokemonSummary>`, `var failWith: AppError? = null` (khác null → mọi hàm trả Failure).

### 8b.2. `:business:data` — sub-package `.favourite`

Mọi thứ `internal`; Hilt bind `FavouriteRepository`, cung cấp `FavouriteApi` và `FavouriteDatabase` (`@Singleton`).

- `FavouriteApi` (Retrofit): `GET v1/me/favourites` → `FavouriteListDto(items: [{ pokemon: PokemonItemDto, addedAt: ISO-8601 }])`, `PUT` / `DELETE v1/me/favourites/{pokemonId}` → `204` (idempotent). Cần Bearer (interceptor của auth, §10); lỗi qua `toNetworkDataError(HttpErrorCodeParser)`; `addedAt` không đọc được → `Network.Parse`.
- Room `FavouriteDatabase` (`favourite.db`, bảng `favourite(pokemon_id INT PK, added_at INT)`, `exportSchema = true`, **không** destructive migration) = **cache** của server nhưng vẫn giữ luật không destructive (offline sau khi cập nhật app vẫn thấy favourite; T27). Schema giữ version 1.
- **Luật tăng `version` của `FavouriteDatabase`** (T27; test `RoomMigrationTest`): cùng một commit phải có (1) file schema mới ở `business/data/schemas/<DB>/<version>.json`, (2) `Migration` thêm vào `FAVOURITE_MIGRATIONS` (hoặc `AutoMigration`), (3) nhánh seed dữ liệu cho version cũ trong `seedFavourite` của test. Test lặp mọi version từ 1 tới `FavouriteDatabase.VERSION`: tạo DB cũ bằng `MigrationTestHelper` (Robolectric, schema nằm trong assets của test), `runMigrationsAndValidate` rồi mở bằng `buildFavouriteDatabase` (cùng `FAVOURITE_MIGRATIONS` với app) và đọc lại dữ liệu; `seedFavourite` ném lỗi nếu thiếu nhánh nên quên (3) thì test đỏ. Test bảo vệ: có schema cho version hiện tại của cả hai DB; mở file mới hơn app không bị xoá dữ liệu (không `fallbackToDestructiveMigration`). `PokemonDatabase` là cache nên không cần test mỗi lần đổi schema (test chỉ kiểm tra DB version cũ mở được và bị xoá).
- `refresh()` (T25f): lời gọi đến khi một refresh đang chạy **chờ và dùng chung kết quả** của nó (không gọi `GET` lần nữa; chạy `NonCancellable` để người gọi rời đi không làm hỏng người chờ); xong rồi lời gọi sau mới gọi lại. Mỗi lần chạy: offline (`NetworkMonitor`) → `Network.NoConnection` ngay; `GET` → `PokemonDao.saveSummaries` (summary của từng favourite vào cache Pokémon: không đổi vị trí list, không đụng detail) rồi `FavouriteDao.replaceAll` (bảng thay bằng danh sách server, `added_at` của server). Hai DB nên hai transaction, summary trước.
- `toggle` / `remove`: offline → `NoConnection` ngay, không đổi gì. Online: ghi cache (UI đổi ngay) → `PUT` / `DELETE` → lỗi thì hoàn tác cache (khôi phục `added_at` cũ khi bỏ favourite) và trả `Failure`; riêng `401` không hoàn tác (đăng xuất cục bộ của §10 sẽ xóa cache). Chạy `NonCancellable` (đã ghi cache thì phải gửi hoặc hoàn tác) và tuần tự với `refresh` bằng một `Mutex` (refresh không ghi đè thay đổi đang trên đường tới server). `clear()` cũng lấy `Mutex` này để một refresh đang bay không ghi lại dữ liệu sau khi logout đã xóa; ngoài ra `clear()` tăng một bộ đếm phiên và refresh bắt đầu trước đó không ghi gì nếu bộ đếm đã đổi. Không có hàng đợi offline.
- `added_at` tạm = `System.currentTimeMillis()` lúc thêm (lạc quan); lần `refresh` sau thay bằng giá trị server. Đọc bọc `asDataResult { Local.Read }`, ghi bọc `dataResultOf({ Local.Write })`.
- Mọi lệnh ghi của DAO (cả `:business:data` Pokémon) là `@Transaction`: trên DB đã đóng, query suspend thường của Room ném `CancellationException` (bị `dataResultOf` ném lại, không thành `Local.Write`), còn transaction ném `IllegalStateException` → `Local.Write` (decisions.md T13b).

## Quy tắc `:feature:*:api`

`:api` của feature chỉ được chứa:

1. `NavKey` (để module khác navigate tới).
2. **Use case interface** — chỉ khi có module khác thực sự cần.
3. Model / enum mà chữ ký use case cần (vd. `AuthState`, `Session`).
4. Extension point để module khác đóng góp vào (vd. `SessionCleaner`).

Repository, DAO, DTO, use case nội bộ, ViewModel luôn `internal` trong `:impl`. Thêm use case vào api = thay đổi contract → ghi `docs/decisions.md`.

Business model, repository interface và use case dùng chung **không** đặt ở `:feature:*:api` mà ở `:business:domain` (§8, §8b). Feature Pokémon / Favourite không có `data/`; onboarding, auth, profile vẫn tự giữ dữ liệu của mình trong `:impl` (ngoài phạm vi `:business:domain`).

Use case luôn trả `AppResult<T>` (suspend) hoặc `Flow<AppResult<T>>` (observe) — luật đầy đủ ở [layers.md](layers.md).

## 9. `:feature:onboarding:api`

```kotlin
package com.khangtm.pokepoke.feature.onboarding.api

data class OnboardingNavKey(val pending: NavRequest) : NavKey, FullScreen
```

Không module nào khác cần đọc trạng thái onboarding → api **chỉ có key**.

impl (`internal`):

```kotlin
internal interface OnboardingRepository {            // KeyValueStoreFactory.create("onboarding"), key "completed"
    fun observeCompleted(): Flow<DataResult<Boolean>>   // chưa có key → false
    suspend fun markCompleted(): DataResult<Unit>
}
internal fun interface IsOnboardingCompletedUseCase { suspend operator fun invoke(): AppResult<Boolean> }  // observeCompleted().first()
internal fun interface CompleteOnboardingUseCase { suspend operator fun invoke(): AppResult<Unit> }
```

Interceptor priority 0: request không chứa `OnboardingNavKey` → `isOnboardingCompleted()`: `Success(false)` → `Redirect(ResetTo(listOf(OnboardingNavKey(pending = request))))`; `Success(true)` hoặc `Failure` → `Proceed` (lỗi storage không được chặn app). Xong onboarding → `completeOnboarding()` → `navigator.execute(pending)` (kể cả khi Failure; lần mở sau sẽ thấy onboarding lại).

## 10. `:feature:auth:api`

```kotlin
package com.khangtm.pokepoke.feature.auth.api

/** pending: request tiếp tục sau khi đăng nhập thành công; null → chỉ đóng màn login. */
data class LoginNavKey(val pending: NavRequest? = null) : NavKey, FullScreen

/** Tài khoản đang đăng nhập (`User` của backend) và thời điểm máy này đăng nhập. Không chứa token. */
data class Session(val userId: String, val email: String, val displayName: String, val loggedInAtEpochMillis: Long)

sealed interface AuthState {
    data object LoggedOut : AuthState
    data class LoggedIn(val session: Session) : AuthState
}

/** Dùng bởi favourite, profile (và interceptor của auth). Phát lại mỗi khi login / logout. */
fun interface ObserveAuthStateUseCase { operator fun invoke(): Flow<AppResult<AuthState>> }

/**
 * Dùng bởi profile. Gọi `POST v1/auth/logout` (lỗi / offline bỏ qua), rồi xóa session + gọi mọi SessionCleaner.
 * Xóa session trước; dù bước nào lỗi vẫn chạy hết các bước còn lại; trả Failure(lỗi đầu tiên) nếu có (lỗi của API logout không tính).
 */
fun interface LogoutUseCase { suspend operator fun invoke(): AppResult<Unit> }

/** Một thiết bị đang đăng nhập (`GET v1/me/sessions`, T25e). Thời gian là epoch ms. `isCurrent` = phiên của máy này (không có nút "Sign out"). */
data class DeviceSession(val id: String, val deviceName: String, val createdAtEpochMillis: Long, val lastUsedAtEpochMillis: Long, val isCurrent: Boolean)

/** Dùng bởi profile khi tab Me chuyển sang "đã đăng nhập": `GET v1/me` rồi thay `displayName` / `email` đã lưu. Failure (offline, lỗi server) giữ dữ liệu đã lưu; người gọi bỏ qua. */
fun interface RefreshAccountUseCase { suspend operator fun invoke(): AppResult<Unit> }

/** Dùng bởi màn Sessions (profile). `GET v1/me/sessions`; phiên của máy này đứng đầu, rồi phiên dùng gần nhất. */
fun interface GetSessionsUseCase { suspend operator fun invoke(): AppResult<List<DeviceSession>> }

/** Dùng bởi màn Sessions. `DELETE v1/me/sessions/{id}`; `404 not_found` (phiên đã mất) cũng là `Success`. */
fun interface RevokeSessionUseCase { suspend operator fun invoke(sessionId: String): AppResult<Unit> }

/** Extension point: module khác đăng ký (Hilt @IntoSet) để dọn dữ liệu của user khi logout (và khi backend trả 401). */
fun interface SessionCleaner { suspend fun clear(): AppResult<Unit> }

/**
 * Extension point (T25d), ngược của SessionCleaner: module khác đăng ký (Hilt @IntoSet) để tải dữ liệu của user ngay sau khi
 * đăng nhập thành công (favourite đóng góp một cái gọi `RefreshFavouritesUseCase`). Login **không chờ** (T25f): `LoginUseCaseImpl` chạy từng
 * initializer trên `@ApplicationScope` rồi trả `LoggedIn` ngay; `Failure` / ngoại lệ bị bỏ qua, dữ liệu được tải lại khi cần.
 */
fun interface SessionInitializer { suspend fun onLoggedIn(): AppResult<Unit> }
```

impl (`internal`, trừ phần Google ghi rõ bên dưới):

```kotlin
internal interface AuthRepository {                  // SecureStorageFactory.create("auth"): token, expires_at, user_id, email, display_name, logged_in_at
    fun observeSession(): Flow<DataResult<Session?>>  // null = chưa login (thiếu bất kỳ khóa nào ngoài token / expires_at → null)
    suspend fun loginWithGoogle(idToken: String): DataResult<Session>   // POST v1/auth/google → lưu → Session (loggedInAt = core Clock)
    suspend fun logout(): DataResult<Unit>            // POST v1/auth/logout (204); không đụng session cục bộ
    suspend fun clearSession(): DataResult<Unit>      // xóa storage + cache token trong bộ nhớ
    suspend fun refreshAccount(): DataResult<Unit>    // GET v1/me → ghi email / display_name nếu user_id đang lưu vẫn là user của câu trả lời (đã logout / đổi tài khoản giữa chừng thì không ghi gì)
    suspend fun getSessions(): DataResult<List<DeviceSession>>   // GET v1/me/sessions; thời gian ISO-8601 sai → Network.Parse
    suspend fun revokeSession(sessionId: String): DataResult<Unit>   // DELETE v1/me/sessions/{id}; 404 → DataError.NotFound
}

/** Kết quả nghiệp vụ (layers.md §3): nằm trong Success. Failure chỉ khi lỗi kỹ thuật (mạng, server, storage). */
internal sealed interface LoginOutcome {
    data class LoggedIn(val session: Session) : LoginOutcome
    data object InvalidGoogleToken : LoginOutcome       // 401 invalid_google_token
}
internal fun interface LoginUseCase { suspend operator fun invoke(idToken: String): AppResult<LoginOutcome> }
/** Xóa session trên máy (không gọi API): session → từng SessionCleaner; dùng bởi logout và bởi 401. */
internal fun interface ClearSessionLocallyUseCase { suspend operator fun invoke(): AppResult<Unit> }
```

- `AuthApi` (Retrofit, `internal`): `POST v1/auth/google {idToken}` → `LoginResult`, `POST v1/auth/logout` → `204`, `GET v1/me` → `User`, `GET v1/me/sessions` → `{items}`, `DELETE v1/me/sessions/{id}` → `204` (T25e). DTO theo api.md §2 (`LoginResultDto(status, session?, user?)`).
- `loginWithGoogle`: lỗi đi qua `toNetworkDataError(HttpErrorCodeParser)` (parser do `:business:data` bind, `auth:impl` chỉ inject interface của `:core:network`). `status != "authenticated"` (hoặc thiếu `session` / `user`) → `Network.Parse` → `AppError.Unknown` (api.md §8: Phase 2 có thể trả `mfa_required`). Thứ tự ghi: `token`, `expires_at`, `email`, `display_name`, `logged_in_at`, `user_id` (cuối cùng, để observer không thấy session nửa vời), rồi cập nhật cache token.
- `LoginUseCaseImpl(repository, initializers: Set<@JvmSuppressWildcards SessionInitializer>)`: `Failure(Network.Http(401, "invalid_google_token"))` → `Success(InvalidGoogleToken)`; Failure khác → `Failure(e.toAppError())`; Success(session) → `launch` từng `SessionInitializer.onLoggedIn()` trên `@ApplicationScope` (session đã lưu nên request của chúng mang Bearer mới; kết quả bỏ qua; **không chờ**, initializer treo không làm treo login) rồi trả ngay `Success(LoggedIn(session))`. Initializer không chạy khi login lỗi.
- `ObserveAuthStateUseCaseImpl`: `observeSession().toAppResult().map { r -> r.map { it?.let(AuthState::LoggedIn) ?: AuthState.LoggedOut } }`.
- `ClearSessionLocallyUseCaseImpl(repository, cleaners: Set<@JvmSuppressWildcards SessionCleaner>)`: `clearSession()` trước, rồi từng cleaner; trả lỗi đầu tiên. `LogoutUseCaseImpl(repository, clearSessionLocally)`: `repository.logout()` (kết quả bỏ qua) rồi `clearSessionLocally()`.
- **Bearer + 401** (`BearerInterceptor`, OkHttp, đóng góp `@IntoSet @AppInterceptors`): đọc token từ `SessionTokenCache` (singleton, bộ nhớ; nạp từ secure storage lần đầu cần, `loginWithGoogle` / `clearSession` cập nhật) và thêm `Authorization: Bearer <token>`. Request đánh dấu header nội bộ `X-Skip-Auth` (chỉ `POST v1/auth/google`) không mang token; header này bị bỏ trước khi gửi. Response `401` của request **có** token → `cache.clearIfCurrent(token)` (nhiều 401 cùng lúc chỉ xử lý một lần) rồi `@ApplicationScope.launch { ClearSessionLocallyUseCase() }` (không gọi API logout; `Lazy` để tránh vòng phụ thuộc OkHttpClient → interceptor → repository → API → OkHttpClient). Response `401` của request không có token: không làm gì. Response `401` của `POST v1/heartbeat` (path kết thúc bằng `v1/heartbeat`) cũng không làm gì dù request có token: endpoint đó không bao giờ được làm app đăng xuất (xem §12b); backend vốn không trả 401 ở đó, đây là lớp bảo vệ thứ hai. Màn đang mở giữ nguyên; thao tác cần login sau đó đi qua `AuthInterceptor` và hỏi login lại.
- Interceptor điều hướng priority 100: chỉ xét khi request có key `RequiresAuth`; `observeAuthState().first()`: `Success(LoggedIn)` → `Proceed`; `Success(LoggedOut)` hoặc `Failure` → redirect:
  - `Push(k)`/`ReplaceTop(k)` → `Redirect(Push(LoginNavKey(pending = request)))`.
  - `ResetTo(keys)` có key `RequiresAuth` đầu tiên tại vị trí `i` → `Redirect(ResetTo(keys.take(i) + LoginNavKey(pending = request)))`.
- Login thành công: `navigator.goBack()` (bỏ LoginNavKey) rồi `pending?.let(navigator::execute)`.
- **Lấy Google ID token** (Credential Manager cần `Activity`, ViewModel không được biết `Context`): trong `auth:impl`, package `google`, **public** (phần còn lại của module `internal`) để e2e của `:app` thay bằng fake:

```kotlin
package com.khangtm.pokepoke.feature.auth.impl.google

@Qualifier annotation class GoogleWebClientId          // :app cung cấp = BuildConfig.GOOGLE_WEB_CLIENT_ID (configs/env, build.md §4b)

sealed interface GoogleIdTokenResult {
    data class Token(val idToken: String) : GoogleIdTokenResult
    data object Cancelled : GoogleIdTokenResult        // GetCredentialCancellationException
    data object NoAccount : GoogleIdTokenResult        // NoCredentialException
    data object Failed : GoogleIdTokenResult           // GetCredentialException khác, GoogleIdTokenParsingException, credential lạ
}
interface GoogleIdTokenSource { suspend fun request(activity: Activity): GoogleIdTokenResult }   // không ném lỗi
```

  Bản thật `CredentialManagerGoogleIdTokenSource(webClientId)`: `GetGoogleIdOption(serverClientId = webClientId, filterByAuthorizedAccounts = false)` → `CredentialManager.create(activity).getCredential(activity, request)` (mọi tài khoản Google trên máy được đề nghị, kể cả tài khoản chưa từng vào app). Hilt module công khai `GoogleIdTokenModule` (`@Provides @Singleton GoogleIdTokenSource`). `LoginRoute` lấy source bằng Hilt EntryPoint (`LoginEntryPoint`), gọi `request(LocalActivity.current)` khi nhận action `GoogleClicked` rồi đưa kết quả vào ViewModel bằng `GoogleTokenReceived(idToken)` / `GoogleCancelled` / `GoogleNoAccount` / `GoogleFailed` (screens.md §3). Test e2e thay `GoogleIdTokenModule` bằng module fake (`@TestInstallIn`).
- testFixtures (`auth:api`): `FakeAuthSession` implement `ObserveAuthStateUseCase` + `LogoutUseCase`: `val state = MutableStateFlow<AppResult<AuthState>>(Success(LoggedOut))`, `var logoutResult: AppResult<Unit> = Success(Unit)`, `var logoutCount = 0`; logout thành công → `state = Success(LoggedOut)`.

## 11. `:feature:home:api`, `:feature:favourite:api`, `:feature:profile:api`, `:feature:details:api`

```kotlin
package com.khangtm.pokepoke.feature.home.api
data object HomeNavKey : NavKey

package com.khangtm.pokepoke.feature.favourite.api
data object FavouriteNavKey : NavKey

package com.khangtm.pokepoke.feature.profile.api
data object ProfileNavKey : NavKey
/** T25e: thiết bị đã đăng nhập, push trên tab Me (không FullScreen, thanh tab còn). */
data object SessionsNavKey : NavKey, RequiresAuth

package com.khangtm.pokepoke.feature.details.api
data class DetailsNavKey(val pokemonId: Int) : NavKey, RequiresAuth
```

favourite impl (`internal`) — chỉ phần ghép với đăng nhập; dữ liệu favourite ở `:business:domain` / `:business:data` (§8b):

```kotlin
internal sealed interface FavouriteState {
    data object LoggedOut : FavouriteState
    data class Items(val items: List<FavouritePokemon>) : FavouriteState
}
/** ObserveAuthStateUseCase() flatMapLatest: LoggedOut → Success(LoggedOut); LoggedIn → ObserveFavouritePokemonUseCase() → Items. Failure ở bất kỳ bước nào → Failure. */
internal fun interface ObserveFavouriteStateUseCase { operator fun invoke(): Flow<AppResult<FavouriteState>> }
```

- ViewModel dùng `ObserveFavouriteStateUseCase` (internal) + `RefreshFavouritesUseCase`, `RemoveFavouriteUseCase` (`:business:domain`).
- `FavouriteSessionCleaner : SessionCleaner` (internal) = `ClearFavouritesUseCase()`; `FavouriteSessionInitializer : SessionInitializer` (internal) = `RefreshFavouritesUseCase()` (favourite của server về máy ngay sau login).
- Details dùng `ObserveIsFavouriteUseCase` / `ToggleFavouriteUseCase` từ `:business:domain` (không phụ thuộc `feature:favourite`); test bằng `FakeFavourites` (testFixtures của `:business:domain`).

## 12. `:feature:main:api`

Extension point của khung app (T26); `main:impl` cung cấp `MainShell` cho `:app` (xem screens.md §1.2) và `@Multibinds Set<ShellEffect>`:

```kotlin
package com.khangtm.pokepoke.feature.main.api
/** Hành vi gắn vào khung app (Hilt @IntoSet), không vẽ gì riêng. `MainShell` gọi mọi effect. */
interface ShellEffect {
    @Composable fun Content(isNavigationBarVisible: Boolean)   // true khi thanh tab / rail đang hiện
}
```

`ShellEffect` là `interface` thường, không `fun interface`: SAM-lambda của hàm `@Composable` không được trình biên dịch Compose hỗ trợ. Module api áp plugin compiler `kotlin-compose` (không có màn hình nên không dùng convention plugin Compose).

## 12a. `:feature:push:api` (T26)

```kotlin
package com.khangtm.pokepoke.feature.push.api
/** `:app` cung cấp từ `BuildConfig.PUSH_TOPIC` (configs/env/config.toml): `random-pokemon-dev` / `-qa` / `-stg` / `-prod`. */
data class PushConfig(val topic: String)
/** Đăng ký topic của PushConfig. `:app` gọi trong `PokePokeApplication.onCreate()` mỗi lần mở app (FCM tự xếp hàng / thử lại). */
fun interface PushTopicSubscriber { fun subscribe() }
```

`:feature:push:impl` (không feature / business nào khác import Firebase; chỉ `:app` phụ thuộc impl):
- `RandomPokemonMessagingService : FirebaseMessagingService` (`@AndroidEntryPoint`, manifest `exported=false`; class public chỉ để test `:app` khởi tạo được): `onNewToken` → `subscriber.subscribe()`; `onMessageReceived` → `RandomPokemonPushParser.parse(data)` (bỏ qua `type` lạ / `pokemonId` không phải số nguyên dương) → `RandomPokemonNotifier.show(push)` (`runBlocking`: FCM gọi ở thread nền và cần xong trước khi return).
- `RandomPokemonNotifier` (internal): channel `random_pokemon`, notification id cố định `2601`, ảnh qua `NotificationImageLoader` (Coil `SingletonImageLoader`, giới hạn 5 s, lỗi / quá hạn thì không ảnh), `contentIntent` = `DeepLinkIntentFactory.pendingIntent("<scheme>://pokemon/<id>", id)`. Không có quyền `POST_NOTIFICATIONS` (Android 13+) thì không đăng.
- Quyền: `PushPermissionShellEffect : ShellEffect` → `PushPermissionEffect` (Composable biết quyền hệ thống + launcher) → `PushPermissionViewModel` (chỉ inject `ShouldRequestNotificationPermissionUseCase`, `MarkNotificationPermissionAskedUseCase`) → `PushPermissionRepository` (`KeyValueStoreFactory.create("push")`, key `permission_asked`, đều internal).
- Hilt: `PushBindingsModule` (internal), `PushEffectModule` (`@IntoSet ShellEffect`), `PushTopicModule` (**public**, `@Provides PushTopicSubscriber` = `FirebasePushTopicSubscriber(config)`; public để test `:app` `@TestInstallIn(replaces = [PushTopicModule::class])` thay riêng cuộc gọi Firebase).

## 12b. `:feature:heartbeat:api` (T29)

Báo "thiết bị đang hoạt động" cho dashboard backend (backend `docs/api.md` §11, `POST v1/heartbeat`, không bắt buộc đăng nhập).

```kotlin
package com.khangtm.pokepoke.feature.heartbeat.api
data class HeartbeatDeviceInfo(flavor: String, appVersion: String, buildNumber: Long, osVersion: String,
                               deviceModel: String, locale: String, pushEnabled: Boolean)
/** `:app` cung cấp, đọc mỗi lần gửi: BuildConfig.FLAVOR / VERSION_NAME / VERSION_CODE, Build.VERSION.RELEASE,
 *  deviceNameOf(MANUFACTURER, MODEL) (= X-Device-Name), currentAppLanguage(), NotificationManagerCompat.areNotificationsEnabled(). */
fun interface HeartbeatDeviceInfoProvider { fun read(): HeartbeatDeviceInfo }
/** `:app` gọi một lần trong `PokePokeApplication.onCreate()` (main thread). */
fun interface HeartbeatStarter { fun start() }
```

`:feature:heartbeat:impl` (không có UI; phụ thuộc `auth:api`, `core:network`, `core:storage:api`, `lifecycle-process`; chỉ `:app` phụ thuộc impl):
- `HeartbeatApi` (`POST v1/heartbeat`, `204` không body) + `HeartbeatRequestDto` (đúng tên field api.md §11.1; `platform` luôn `android`) — internal.
- `HeartbeatRepository` (internal, `DataResult`, `dataResultOf`): `getLastSent()`, `send(info)`, `saveLastSent(record)`. Store `KeyValueStoreFactory.create("heartbeat")`: `installation_id` (UUID v4 `UUID.randomUUID()`, sinh lần đầu cần, một `Mutex`; không dùng ANDROID_ID), `last_sent_at` (Long, epoch ms), `last_sent_signature` (String). Lỗi mạng / 4xx / 5xx / lưu trữ đều thành `Failure`, không ném.
- `SendHeartbeatUseCase` (internal, `AppResult<Unit>`): tính `signature = "<userId|null>|<locale>|<pushEnabled>"` từ `ObserveAuthStateUseCase` + `HeartbeatDeviceInfoProvider`; **không gửi** (trả `Success`) khi bản ghi gần nhất có cùng signature và cách `Clock` hiện tại `[0, 15 phút)`; ngược lại gửi, thành công mới ghi `last_sent_*`. Đổi signature (đăng nhập / đăng xuất / đổi tài khoản / đổi ngôn ngữ / đổi quyền notification) = gửi ngay, nên mọi trigger chỉ cần gọi use case. `Clock` là `fun interface` của `:core:common-kotlin` (dùng chung với auth; `CommonModule` của `:core:common-android` cung cấp bản `System.currentTimeMillis()`, test dùng lambda). Không đọc được bản ghi = coi như chưa gửi.
- `HeartbeatStarterImpl`: gom trigger thành một luồng rồi `debounce(500 ms)` và gọi use case tuần tự trên `@ApplicationScope` + `@IoDispatcher` (UI không chờ; kết quả bỏ qua; không retry, lần trigger sau tự thử lại). Trigger: `ProcessLifecycleOwner` `ON_START` và `ON_RESUME` (resume bắt cả việc quay lại sau hộp thoại quyền / màn cài đặt notification), `ComponentCallbacks.onConfigurationChanged` của Application (đổi ngôn ngữ app trên Android 13+), và `userId` của `ObserveAuthStateUseCase` đổi (đăng nhập / đăng xuất).
- Bearer gắn bởi `BearerInterceptor` có sẵn (đăng nhập thì server gắn user). `401` từ `v1/heartbeat` không xóa phiên: `BearerInterceptor` bỏ qua 401 của path này (test ở auth:impl); backend cũng không trả 401 ở đây (api.md §11.1).
- Hilt: `HeartbeatBindingsModule` (internal; repository, clock, use case) và `HeartbeatProvidesModule` (internal; `HeartbeatApi`, `HeartbeatStarter` với `ProcessLifecycleOwner.get().lifecycle`). `:app` cung cấp `HeartbeatDeviceInfoProvider` ở `HeartbeatInfoModule` (tách khỏi `AppModule` để test e2e vẫn có).

## 13. Hilt multibinding tổng hợp

| Set | Đóng góp bởi |
|---|---|
| `Set<EntryProviderInstaller>` | onboarding, auth, home, details, favourite, profile (impl) |
| `Set<TopLevelDestination>` | home (order 0), favourite (1), profile (2) |
| `Set<NavigationInterceptor>` | onboarding (0), auth (100) |
| `Set<DeepLinkHandler>` | home, favourite, profile, details |
| `Set<ShellEffect>` | push (xin quyền `POST_NOTIFICATIONS`, T26) |
| `Set<SessionCleaner>` | favourite |
| `Set<SessionInitializer>` | favourite (T25d) |
| `@AppInterceptors Set<Interceptor>` | `:app` (header chung, T25a), auth (`Authorization: Bearer`, T25c), debugtool (chỉ debug) |

Mỗi set đều có `@Multibinds` ở module impl của core tương ứng để set rỗng vẫn hợp lệ.
