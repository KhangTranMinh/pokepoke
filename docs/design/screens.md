# Screens

> Mọi screen theo pattern ở [plan.md](../plan.md) mục 7. Contract ở [contracts.md](contracts.md), layer ở [layers.md](layers.md), component ở [designsystem.md](designsystem.md), deeplink ở [deeplinks.md](deeplinks.md).

## 0. Quy ước file cho mỗi screen

```
feature/<x>/impl/src/main/kotlin/com/khangtm/pokepoke/feature/<x>/impl/
  data/            ← CHỈ feature có dữ liệu riêng (onboarding, auth): data source, Repository (interface + Impl)
  domain/          ← UseCase nội bộ (fun interface + Impl): dữ liệu riêng của feature, hoặc ghép use case của :business:domain cho màn hình
                     (Pokémon / Favourite: model + use case ở :business:domain, API / Room ở :business:data — contracts.md §8, §8b)
  presentation/<screen>/
    <Screen>UiState.kt
    <Screen>UiAction.kt
    <Screen>ViewModel.kt
    <Screen>Route.kt       ← chỉ chứa @Composable <Screen>Route(...) (excluded khỏi coverage)
    <Screen>Screen.kt      ← @Composable <Screen>Screen(state, onAction, modifier) + các composable con
    <Screen>Previews.kt    ← PreviewParameterProvider + @Preview
  navigation/      ← EntryProviderInstaller, TopLevelDestination, DeepLinkHandler, interceptor
  di/              ← Hilt module
```

- ViewModel nhận tham số từ key qua **assisted injection**: `@HiltViewModel(assistedFactory = X.Factory::class)` + `hiltViewModel<X, X.Factory>(creationCallback = { it.create(key.pokemonId) })`.
- Layer, kiểu kết quả, luật lỗi: [layers.md](layers.md). ViewModel chỉ inject UseCase + `Navigator` + tham số `@Assisted`.
- `Failure(e)` hiển thị dạng snackbar dùng `e.toUiMessage()` (ui:common), trừ khi screen nói khác.
- Route nhận `modifier` và ViewModel mặc định `hiltViewModel()`.
- Screen nhận thêm `snackbarHostState` nếu cần hiển thị `UiMessage`.
- Test mỗi screen: `<Screen>ViewModelTest` (unit, fake use case), `<UseCase>Test` cho mỗi use case nội bộ của feature (fake repository / fake use case), `<Repository>Test` cho mỗi repository của feature (data source thật trong môi trường test, phủ bảng lỗi layers.md §2) + `<Screen>ScreenTest` (Compose UI test Robolectric: hiển thị đúng theo state, click phát đúng action) + `<Screen>ScreenshotTest` (Roborazzi trên các state mẫu của Previews).

---

## 1. `:app` và `:feature:main` (shell)

### 1.1. `:app`

- `PokePokeApplication` (`@HiltAndroidApp`, implements `SingletonImageLoader.Factory`): Coil `ImageLoader` với `OkHttpNetworkFetcherFactory` dùng **OkHttpClient riêng** (không có interceptor debug), `crossfade(true)`.
- Hilt module của app: `@BaseUrl` = `BuildConfig.BASE_URL` (theo flavor, sinh từ `configs/env/config.toml`, build.md §4b; mỗi flavor một backend Pokepoke: `dev` = `https://pokepoke-dev.duckdns.org/`, `qa` và `stg` = `https://pokepoke-qa.duckdns.org/`, `prod` = `https://pokepoke-prod.duckdns.org/`; path API có tiền tố `v1/`), `DeepLinkConfig(setOf(BuildConfig.DEEPLINK_SCHEME), setOf(BuildConfig.DEEPLINK_HOST))` (theo flavor, deeplinks.md §1).
- `MainActivity : AppCompatActivity` (`@AndroidEntryPoint`; AppCompat cần để đổi ngôn ngữ trên Android 11–12):
  - `installSplashScreen().setKeepOnScreenCondition { navigator.backStack.isEmpty() }`, `enableEdgeToEdge()`.
  - `savedInstanceState == null && navigator.backStack.isEmpty()`: nếu `intent.data != null` → `deepLinkDispatcher.dispatch(uri)`; nếu không có hoặc dispatch trả `false` → `navigator.execute(ResetTo(listOf(HomeNavKey)))`.
  - `onNewIntent`: `intent.data?.let { deepLinkDispatcher.dispatch(it.toString()) }`.
  - `setContent { PokeTheme { MainShell(navigator, destinations) { NavDisplay(...) } } }`.
- `NavDisplay`:
  - `backStack = navigator.backStack`, `onBack = { if (!navigator.goBack()) finish() }`.
  - `entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator())`.
  - `sceneStrategies = listOf(rememberListDetailSceneStrategy())` (Navigation 3 1.2.2: overload `sceneStrategy` số ít đã `DeprecationLevel.HIDDEN`, decisions.md T14).
  - `entryProvider = entryProvider { installers.forEach { it.install(this) } }`.
- Manifest: `MainActivity` `launchMode="singleTask"`, `configChanges="orientation|screenSize|screenLayout|smallestScreenSize"`, theme `Theme.PokePoke.Starting`, intent-filter theo deeplinks.md; `android:enableOnBackInvokedCallback="true"`; service `androidx.appcompat.app.AppLocalesMetadataHolderService` (`enabled=false`, `exported=false`, meta-data `autoStoreLocales=true`).
- Locale: `res/resources.properties` chứa `unqualifiedResLocale=en`; `androidResources.generateLocaleConfig = true`.
- `app_name` = "PokePoke" trong `ui/translation/src/main/res/values/non-translation.xml` (không dịch; hiện là "Poke Poke" chuyển từ project gốc ở T07a — T14 đổi). Flavor `dev` / `qa` / `stg` override thành "PokePoke Dev" / "PokePoke QA" / "PokePoke STG" bằng `app/src/<flavor>/res/values/non-translation.xml` (build.md §4a, làm ở T13c).
- Theme XML: `Theme.PokePoke.Starting` (parent `Theme.SplashScreen`, `windowSplashScreenBackground` = primary light `#B8401F` / dark `#8F2A0B` trong `values-night`, `windowSplashScreenAnimatedIcon` = `@drawable/ic_launcher_foreground`, `postSplashScreenTheme` = `@style/Theme.PokePoke`).

### 1.2. `MainShell` (`:feature:main:impl`)

```kotlin
@Composable
fun MainShell(
    navigator: Navigator,
    destinations: Set<TopLevelDestination>,
    effects: Set<ShellEffect> = emptySet(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
)
```

- `NavigationSuiteScaffold`: item từ `destinations.sortedBy { it.order }`; label `stringResource(label)`; icon `selectedIcon` khi chọn.
- Tab được chọn = destination có `key == navigator.backStack.firstOrNull()`.
- Click tab: `navigator.execute(ResetTo(listOf(dest.key)))` (click lại tab đang chọn cũng reset về gốc tab).
- **Ẩn** thanh điều hướng khi `backStack.lastOrNull() is FullScreen` hoặc `backStack.firstOrNull()` không phải key của destination nào (vd. đang ở Onboarding).
- Kiểu thanh (bottom bar / rail) do `NavigationSuiteScaffold` tự chọn theo window size.
- **`effects`** (T26, `ShellEffect` ở `:feature:main:api`, contracts.md §12): mỗi effect được gọi `Content(isNavigationBarVisible)` một lần cạnh thanh điều hướng, không vẽ gì. Hiện có một effect, của push: xin quyền `POST_NOTIFICATIONS` (chỉ Android 13+; minSdk 30 nên dưới 13 không hỏi) **một lần**, khi thanh điều hướng đang hiện (gốc back stack là tab và đỉnh không phải `FullScreen`, tức đã xong Onboarding / Login), chưa có quyền và chưa từng hỏi. Có kết quả (đồng ý hay từ chối) thì ghi cờ đã hỏi (`push` / `permission_asked`); không màn giải thích, không hỏi lại (từ chối rồi thì bật trong Cài đặt hệ thống).

### 1.2a. Notification Pokémon ngẫu nhiên (`:feature:push:impl`, T26)

Không phải màn hình; không có screenshot. Dựng từ tin FCM chỉ có `data` (backend api.md §10.3).

| Thành phần | Giá trị |
|---|---|
| Channel | id `random_pokemon`, tên `push_channel_name` (en "Random Pokémon" / vi "Pokémon ngẫu nhiên"), mô tả `push_channel_description`, importance mặc định; tạo khi cần |
| Tiêu đề | `push_random_pokemon_title` (en "Pokémon of the moment" / vi "Pokémon của lúc này") |
| Nội dung | `push_random_pokemon_text` (en "Meet %1$s! Tap to see its details." / vi "Gặp %1$s nào! Bấm để xem chi tiết."), `%1$s` = `PokemonFormat.displayName(pokemonName)` như Home; thiếu tên thì `PokemonFormat.displayId(id)` (`#0025`) |
| Ngôn ngữ | Theo ngôn ngữ của app (service không có activity nên áp `AppCompatDelegate.getApplicationLocales()` thủ công; Android 13+ hệ thống tự áp) |
| Icon nhỏ | `push_ic_notification` (vector đơn sắc, hình Pokéball) |
| Ảnh | `imageUrl` qua Coil, giới hạn ~5 s; lỗi / quá hạn hoặc placeholder thì không có ảnh. Có ảnh: large icon + `BigPictureStyle` |
| Hành vi | `autoCancel`, một notification id cố định (tin mới thay tin cũ), hiện cả khi app đang mở; bấm → deeplink `pokemon/{id}` (deeplinks.md §1, §3) |

### 1.3. List-detail (điện thoại gập / tablet)

- Entry `HomeNavKey`, `FavouriteNavKey`: `metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { DetailPlaceholder() })`.
- Entry `DetailsNavKey`: `metadata = ListDetailSceneStrategy.detailPane()`.
- `DetailPlaceholder` (trong home và favourite impl, dùng `EmptyState` + icon Pokeball): `home_detail_placeholder` "Select a Pokémon to see details" / "Chọn một Pokémon để xem chi tiết".
- Mở Details từ list: nếu `backStack.last() is DetailsNavKey` → `ReplaceTop(DetailsNavKey(id))`, ngược lại `Push(DetailsNavKey(id))`.

---

## 2. Onboarding (`:feature:onboarding:impl`)

Key: `OnboardingNavKey(pending)` (FullScreen). Không có tab.

```kotlin
data class OnboardingUiState(val page: Int = 0, val pageCount: Int = 3, val isFinishing: Boolean = false) {
    val isLastPage get() = page == pageCount - 1
}
sealed interface OnboardingUiAction {
    data class PageChanged(val page: Int) : OnboardingUiAction
    data object Next : OnboardingUiAction      // trang cuối → Finish
    data object Skip : OnboardingUiAction      // = Finish
    data object Finish : OnboardingUiAction
}
```

- Layout: `HorizontalPager` 3 trang. Mỗi trang: icon minh họa 120.dp màu primary trong vòng tròn `primaryContainer` 200.dp, tiêu đề `headlineMedium`, mô tả `bodyLarge` căn giữa. Dưới: page indicator (3 chấm, chấm hiện tại dài 24.dp màu primary), nút chính "Next"/"Get started". Góc trên phải: "Skip" (ẩn ở trang cuối).
- Use case (internal): `CompleteOnboardingUseCase`, `IsOnboardingCompletedUseCase` (contracts.md §9).
- `Finish`: `isFinishing = true` → `completeOnboarding()` → (Success hoặc Failure, đều đi tiếp) `navigator.execute(key.pending)`.
- Back hệ thống ở onboarding: thoát app (stack chỉ có 1 key).

| Trang | Icon | Title (en / vi) | Body (en / vi) |
|---|---|---|---|
| 1 | Pokeball | Discover Pokémon / Khám phá Pokémon | Browse more than a thousand Pokémon with artwork and details. / Duyệt hơn một nghìn Pokémon kèm hình ảnh và thông tin chi tiết. |
| 2 | Search | Find them fast / Tìm kiếm nhanh | Search any Pokémon by its exact name or number. / Tìm Pokémon theo đúng tên hoặc số thứ tự. |
| 3 | FavouriteSelected | Keep your favourites / Lưu Pokémon yêu thích | Sign in to save Pokémon and come back to them anytime. / Đăng nhập để lưu Pokémon và xem lại bất cứ lúc nào. |

Nút: `onboarding_next` Next/Tiếp, `onboarding_skip` Skip/Bỏ qua, `onboarding_get_started` Get started/Bắt đầu.

---

## 3. Login (`:feature:auth:impl`)

Key: `LoginNavKey(pending)` (FullScreen).

```kotlin
data class LoginUiState(
    val isSubmitting: Boolean = false,        // từ lúc bấm nút Google tới khi backend trả lời: nút hiện `loading`
    val message: UiMessage? = null,
)

sealed interface LoginUiAction {
    data object GoogleClicked : LoginUiAction                        // isSubmitting = true; LoginRoute đi lấy Google ID token
    data class GoogleTokenReceived(val idToken: String) : LoginUiAction   // gọi LoginUseCase(idToken)
    data object GoogleCancelled : LoginUiAction                      // isSubmitting = false, không có message
    data object GoogleNoAccount : LoginUiAction                      // message auth_no_google_account
    data object GoogleFailed : LoginUiAction                         // message auth_google_failed
    data object Close : LoginUiAction                                // navigator.goBack()
    data object MessageShown : LoginUiAction
}
```

- Layout: `PokeTopAppBar(title = "", onBack = Close, icon Close)`. Nội dung căn giữa, rộng tối đa `maxContentWidth`: icon Pokeball 72.dp, `auth_title` "Sign in"/"Đăng nhập" (headlineMedium), `auth_subtitle` "Sign in to save your favourite Pokémon." / "Đăng nhập để lưu Pokémon yêu thích.", `PokePrimaryButton(auth_continue_with_google "Continue with Google" / "Tiếp tục với Google", loading = isSubmitting)`. Không còn ô nhập (T25c).
- Lấy Google ID token: ViewModel không biết `Context` / `Activity` (layers.md §5 luật 11) nên `LoginRoute` làm: nhận `GoogleClicked` (sau khi chuyển cho ViewModel) → `GoogleIdTokenSource.request(LocalActivity.current)` (lấy qua Hilt EntryPoint, contracts.md §10) → đưa `GoogleIdTokenResult` vào ViewModel bằng action tương ứng. Không có Activity → `GoogleFailed`.
- Đăng nhập: `GoogleTokenReceived(idToken)` → `isSubmitting = true` → `login(idToken)` (`LoginUseCase`, contracts.md §10):
  - `Success(LoginOutcome.LoggedIn)` → `navigator.goBack()` rồi `pending?.let(navigator::execute)`.
  - `Success(LoginOutcome.InvalidGoogleToken)` → `message = error_invalid_google_token_message`, `isSubmitting = false`.
  - `Failure(e)` → `message = e.toUiMessage()` (vd. `429 rate_limited`, `409 account_conflict`, mất mạng), `isSubmitting = false`.
- Màn có `SnackbarHost`.
- Back hệ thống = Close.

---

## 4. Home (`:feature:home:impl`)

Key: `HomeNavKey` (tab order 0, label `home_tab` Home/Trang chủ, icon Home).

### 4.1. Dữ liệu

Không có `data/`, `domain/`. Dùng `ObservePokemonListUseCase`, `LoadPokemonPageUseCase`, `SearchPokemonUseCase`, `PageResult`, `SearchOutcome`, `POKEMON_PAGE_SIZE` của `:business:domain` (contracts.md §8.1; API / DTO / mapper ở `:business:data`, §8.2; dữ liệu từ backend Pokepoke). Test ViewModel: fake use case bằng lambda.

### 4.2. State / action

```kotlin
data class HomeUiState(
    val items: List<PokemonSummary> = emptyList(),
    val initialLoad: InitialLoad = InitialLoad.Loading,
    val loadMore: LoadMoreState = LoadMoreState.Idle,
    val isOffline: Boolean = false,
    val isRefreshing: Boolean = false,
    val search: SearchUiState = SearchUiState(),
    val message: UiMessage? = null,
)
sealed interface InitialLoad { data object Loading; data object Done; data class Error(val error: AppError) }
data class SearchUiState(val query: String = "", val isActive: Boolean = false, val result: SearchResult = SearchResult.Idle)
sealed interface SearchResult {
    data object Idle; data object Loading
    data class Found(val pokemon: PokemonSummary, val isOffline: Boolean)
    data object NotFound
    data class Error(val error: AppError)
}

sealed interface HomeUiAction {
    data object Retry : HomeUiAction            // retry initial load
    data object Refresh : HomeUiAction          // pull-to-refresh
    data object ReachEnd : HomeUiAction
    data object RetryLoadMore : HomeUiAction
    data class QueryChanged(val query: String) : HomeUiAction
    data object SubmitSearch : HomeUiAction
    data object ClearSearch : HomeUiAction
    data class OpenDetails(val pokemonId: Int) : HomeUiAction
    data object MessageShown : HomeUiAction
}
```

### 4.3. Logic (ViewModel)

ViewModel inject: `ObservePokemonListUseCase`, `LoadPokemonPageUseCase`, `SearchPokemonUseCase`, `Navigator`.

- `visibleCount: MutableStateFlow(0)`. `items` = `visibleCount.flatMapLatest { observePokemonList(it) }`: `Success(list)` → `items = list`; `Failure(e)` → `message = e.toUiMessage()`.
- Áp `PageResult p`: `visibleCount = p.visibleCount`, `isOffline = p.isOffline`, `loadMore = if (p.endReached) EndReached else Idle`.
- **Init / Retry**: `initialLoad = Loading` → `loadPokemonPage(0)`: `Success(p)` → áp `p`, `initialLoad = Done`; `Failure(e)` → `initialLoad = Error(e)`.
- **Refresh**: `isRefreshing = true` → `loadPokemonPage(0)`: `Success(p)` → áp `p` (nếu `p.isOffline` thêm `message = UiMessage(R.string.ui_offline_banner)`); `Failure(e)` → `message = e.toUiMessage()`. Cuối cùng `isRefreshing = false`.
- **ReachEnd** (bỏ qua nếu `loadMore` là Loading/EndReached hoặc `initialLoad != Done`) / **RetryLoadMore**: `loadMore = Loading` → `loadPokemonPage(visibleCount)`: `Success(p)` → áp `p`; `Failure(e)` → `loadMore = Error(e)`.
- **QueryChanged**: cập nhật query; query rỗng (sau trim) → như ClearSearch.
- **SubmitSearch** (query sau trim không rỗng): `isActive = true`, `result = Loading` → `searchPokemon(query)`: `Success(SearchOutcome.Found(items, offline))` → `Found(items, offline)` (`items`: danh sách kết quả tìm gần đúng, theo thứ tự xếp hạng của server; offline theo id); `Success(SearchOutcome.NotFound)` → `NotFound`; `Failure(e)` → `Error(e)`.
- **ClearSearch**: `search = SearchUiState()` (về list hiện tại, giữ nguyên vị trí scroll).
- **OpenDetails**: theo screens §1.3.

### 4.4. Layout

- `Scaffold` + `SnackbarHost`. Phía trên: `PokeSearchField` (placeholder `home_search_hint` "Search by name or number" / "Tìm theo tên hoặc số"), padding `lg`. Có `isOffline` (list) hoặc kết quả search đọc từ cache (`Found.isOffline`) → `OfflineBanner` dưới search.
- Search active: thay list bằng kết quả — `Loading` → `LoadingState`; `Found` → `LazyVerticalGrid` y hệt list (cùng `GridCells.Adaptive`, cùng `MediaCard`; không phân trang, không pull-to-refresh); `NotFound` → `EmptyState(home_search_not_found "No Pokémon named \"%1$s\"" / "Không có Pokémon nào tên \"%1$s\"")`; `Error` → `ErrorState(onRetry = SubmitSearch)`. Back hệ thống khi search active → ClearSearch (`BackHandler`).
- List: `PullToRefreshBox` + `LazyVerticalGrid(GridCells.Adaptive(gridMinCellWidth))`, mỗi item `MediaCard(title = displayName, overline = displayId, imageUrl = thumbnailUrl)`, footer full span `LoadMoreFooter`. Gửi `ReachEnd` khi item cuối cùng hiển thị có index ≥ `items.size - 6`.
- `initialLoad`: Loading → `LoadingState`; Error → `ErrorState(onRetry = Retry)`.

### 4.5. Deeplink

`HomeDeepLinkHandler`: `[]` hoặc `["home"]` → `ResetTo(listOf(HomeNavKey))`.

---

## 5. Details (`:feature:details:impl`)

Key: `DetailsNavKey(pokemonId)` (`RequiresAuth`).

### 5.1. Dữ liệu

Không có `data/`, `domain/`. Dùng `ObservePokemonDetailUseCase` (`:business:domain`, contracts.md §8.1; một request detail gộp + mapper ở `:business:data`, §8.2) và `ObserveIsFavouriteUseCase`, `ToggleFavouriteUseCase` (`:business:domain`, §8b).

### 5.2. State / action

```kotlin
data class DetailsUiState(
    val content: LoadState<PokemonDetail> = LoadState.Loading,
    val isFavourite: Boolean = false,
    val message: UiMessage? = null,
)
sealed interface DetailsUiAction {
    data object Retry : DetailsUiAction
    data object Back : DetailsUiAction                         // navigator.goBack()
    data object ToggleFavourite : DetailsUiAction
    data class OpenEvolution(val pokemonId: Int) : DetailsUiAction   // id hiện tại → bỏ qua; khác → Push(DetailsNavKey(id))
    data object MessageShown : DetailsUiAction
}
```

ViewModel inject: `ObservePokemonDetailUseCase` (`:business:domain`), `ObserveIsFavouriteUseCase`, `ToggleFavouriteUseCase` (`:business:domain`), `Navigator`, `@Assisted pokemonId`.

- `content` = `retryTrigger.flatMapLatest { observePokemonDetail(id).map { it.toLoadState() }.onStart { emit(LoadState.Loading) } }` (`toLoadState()` ở ui:common); Retry → phát `retryTrigger`.
- `isFavourite` = `observeIsFavourite(id)`: `Success(b)` → `b`; `Failure` → `false` (không báo lỗi).
- ToggleFavourite → `toggleFavourite(id)` (`ToggleFavouriteUseCase`). `Failure(e)` → `message = e.toUiMessage()` (T25d: toggle đi qua server — `409 favourite_limit_reached` hiện text riêng của T25a, offline hiện text mất mạng, không đổi gì; không còn string `details_favourite_error`). `Success(true)` / `Success(false)` → `message` = `details_added_favourite` "Added to favourites" / "Đã thêm vào yêu thích" hoặc `details_removed_favourite` "Removed from favourites" / "Đã xóa khỏi yêu thích".

### 5.3. Layout

- `PokeTopAppBar(title = displayName (khi có data), onBack = Back, actions = IconButton favourite (FavouriteSelected màu primary / Favourite), contentDescription details_add_favourite / details_remove_favourite)`.
- Loading → `LoadingState`; Error → `ErrorState(onRetry = Retry)`; Content → `LazyColumn` (có `OfflineBanner` đầu nếu isOffline):
  1. **Header**: nền màu type đầu tiên alpha 0.2, bo góc dưới `extraLarge`; `RemoteImage` `detailImage`; `displayId` (titleMedium onSurfaceVariant); tên (headlineMedium); hàng `PokeChip` cho từng type (màu bảng dưới, chữ trắng nếu luminance < 0.5, ngược lại đen; text từ string `details_type_<key>`).
  2. **About** (`details_section_about` About/Thông tin): 3 cột — Height `%.1f m` (dm / 10), Weight `%.1f kg` (hg / 10), Base exp (hoặc "—").
  3. **Abilities** (`details_section_abilities` Abilities/Kỹ năng): mỗi dòng `PokemonFormat.displayName(name)`, ability ẩn có `PokeChip(details_hidden_ability "Hidden"/"Ẩn")`.
  4. **Base stats** (`details_section_stats` Base stats/Chỉ số cơ bản): mỗi stat: nhãn (`details_stat_<key>`: HP, Attack/Tấn công, Defense/Phòng thủ, Sp. Atk/Tấn công đặc biệt, Sp. Def/Phòng thủ đặc biệt, Speed/Tốc độ), giá trị, `LinearProgressIndicator(value / 255f)` màu primary.
  5. **Evolution** (`details_section_evolution` Evolution/Tiến hóa): cây đệ quy — mỗi stage là thẻ nhỏ (ảnh 64.dp + tên), stage hiện tại viền primary 2.dp; con nối bằng hàng gồm icon mũi tên + text điều kiện. Nhiều nhánh → các nhánh xếp dọc. Click stage → `OpenEvolution`. Chuỗi chỉ có 1 stage → text `details_no_evolution` "This Pokémon does not evolve." / "Pokémon này không tiến hóa.".
- Điều kiện tiến hóa: LEVEL_UP + minLevel → `details_evo_level` "Lv. %1$d"; USE_ITEM + item → `details_evo_item` "Use %1$s" / "Dùng %1$s" (item qua `displayName`); TRADE → `details_evo_trade` Trade/Trao đổi; còn lại → `details_evo_other` Special/Đặc biệt.
- Màn rộng (≥ 600.dp): About / Abilities / Stats chia 2 cột dưới header.

Bảng màu type (`TypeColors.kt` trong details:impl): normal `#A8A77A`, fire `#EE8130`, water `#6390F0`, electric `#F7D02C`, grass `#7AC74C`, ice `#96D9D6`, fighting `#C22E28`, poison `#A33EA1`, ground `#E2BF65`, flying `#A98FF3`, psychic `#F95587`, bug `#A6B91A`, rock `#B6A136`, ghost `#735797`, dragon `#6F35FC`, dark `#705746`, steel `#B7B7CE`, fairy `#D685AD`, unknown `#68A090`.

### 5.4. Deeplink

`DetailsDeepLinkHandler`: `["pokemon", "{id}"]` với id là số nguyên dương → `ResetTo(listOf(HomeNavKey, DetailsNavKey(id)))` (details:impl phụ thuộc `home:api`).

---

## 6. Favourite (`:feature:favourite:impl`)

Key: `FavouriteNavKey` (tab order 1, label `favourite_tab` Favourites/Yêu thích, icon Favourite). Danh sách hiển thị đọc từ cache local; server là nguồn sự thật nên màn **refresh từ server** (T25d, contracts.md §8b).

```kotlin
// message tách khỏi nội dung (T18a): xóa item cuối → Empty vẫn hiện snackbar "Đã xóa X".
data class FavouriteUiState(
    val content: FavouriteContent = FavouriteContent.Loading,
    val isRefreshing: Boolean = false,                          // đang refresh từ server (indicator pull-to-refresh)
    val isOffline: Boolean = false,                             // refresh cuối thất bại vì mất mạng, đang hiện list cache (OfflineBanner)
    val message: UiMessage? = null,
)
sealed interface FavouriteContent {
    data object Loading : FavouriteContent
    data object LoggedOut : FavouriteContent
    data object Empty : FavouriteContent
    data class Items(val items: List<PokemonSummary>) : FavouriteContent
    data class Error(val error: AppError) : FavouriteContent
}
sealed interface FavouriteUiAction {
    data object Login : FavouriteUiAction                       // Push(LoginNavKey(pending = null))
    data object Retry : FavouriteUiAction                       // subscribe lại observeFavouriteState() + refresh
    data object Refresh : FavouriteUiAction                     // pull-to-refresh
    data class OpenDetails(val pokemonId: Int) : FavouriteUiAction
    data class Remove(val pokemonId: Int) : FavouriteUiAction   // Success → message favourite_removed "Removed %1$s" / "Đã xóa %1$s" (tên lấy từ items); Failure(e) → e.toUiMessage() (server từ chối / mất mạng: không đổi gì, T25d)
    data object MessageShown : FavouriteUiAction
}
```

- ViewModel inject: `ObserveFavouriteStateUseCase` (internal, contracts.md §11), `RefreshFavouritesUseCase`, `RemoveFavouriteUseCase` (`:business:domain`), `Navigator`.
- **Refresh (T25d)**: `refreshFavourites()` chạy mỗi lần tab chuyển sang `LoggedIn` (mở tab, hoặc vừa login; list đổi khi đang LoggedIn không refresh lại), khi `Refresh` (pull-to-refresh) và khi `Retry`; bỏ qua nếu đang refresh (`isRefreshing`). Sau login thành công `FavouriteSessionInitializer` tải danh sách ở nền (T25f: màn Login đóng ngay, không chờ); nếu refresh đó còn chạy lúc tab mở thì refresh của tab chờ và dùng chung kết quả (không gọi API hai lần).
  - Cache rỗng và refresh đầu tiên chưa xong → `Loading` (không nháy "Chưa có yêu thích"); cache có dữ liệu → hiện cache ngay, refresh chạy ngầm và list tự cập nhật khi xong; refresh xong mà rỗng → `Empty`.
  - `Success` → cache đã được thay bằng danh sách server, `observeFavouriteState()` tự phát lại.
  - `Failure` khi **có** item trong cache: giữ list; `NoConnection` → `isOffline = true` (hiện `OfflineBanner` trên list, mất đi sau lần refresh thành công); lỗi khác → `message = favourite_sync_error` "Couldn't sync your favourites." / "Không đồng bộ được danh sách yêu thích.".
  - `Failure` khi cache **rỗng**: `content = Error(e)` → `ErrorState(onRetry = Retry)` (giữ qua các lần cache phát lại cho tới lần refresh sau).
- `content` = `observeFavouriteState()`: `Success(LoggedOut)` → `LoggedOut`; `Success(Items(empty))` → `Empty`; `Success(Items(list))` → `Items(list.map { it.pokemon })`; `Failure(e)` → `Error(e)` → `ErrorState(onRetry = Retry)`. Đổi `content` **không** đụng `message`.
- `message` (snackbar, `MessageEffect` ở mọi `content`): `Remove` → `Success` → `favourite_removed` (tên lấy từ `content` hiện tại **trước khi** gọi xóa, vì list có thể cập nhật trước khi lệnh xóa trả về); `Failure(e)` → `e.toUiMessage()`. `MessageShown` → `message = null`. `Scaffold` + `SnackbarHost` bọc mọi `content` để snackbar hiện cả khi `Empty`.
- Layout: `PokeTopAppBar(favourite_title "Favourites"/"Yêu thích")`; `OfflineBanner` (khi `isOffline`) rồi nội dung; `Items` và `Empty` bọc `PullToRefreshBox(isRefreshing, onRefresh = Refresh)` (Empty dùng một `LazyColumn` một item để kéo được). LoggedOut → `EmptyState(icon Lock, title favourite_login_title "Sign in to see your favourites" / "Đăng nhập để xem Pokémon yêu thích", actionText auth chung `favourite_login_action` "Sign in"/"Đăng nhập")`. Empty → `EmptyState(icon Favourite, favourite_empty_title "No favourites yet" / "Chưa có Pokémon yêu thích", favourite_empty_message "Tap the heart on a Pokémon to save it here." / "Bấm vào trái tim ở trang chi tiết để lưu Pokémon vào đây.")`. Items → grid giống Home, `MediaCard.action` = `IconButton(Delete, contentDescription favourite_remove "Remove from favourites"/"Xóa khỏi yêu thích")`.
- Mở Details: theo screens §1.3.
- Deeplink: `["favourite"]` → `ResetTo(listOf(FavouriteNavKey))`.

---

## 7. Profile — tab Me (`:feature:profile:impl`)

Key: `ProfileNavKey` (tab order 2, label `profile_tab` Me/Tôi, icon Profile).

```kotlin
enum class AppLanguage { SYSTEM, ENGLISH, VIETNAMESE }   // trong profile:impl
data class ProfileUiState(
    val auth: AuthState? = null,          // null = đang tải
    val language: AppLanguage = AppLanguage.SYSTEM,
    val appVersion: String = "",          // "1.0.0 (1)"
    val showLanguagePicker: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val message: UiMessage? = null,
)
sealed interface ProfileUiAction {
    data object Login : ProfileUiAction                 // Push(LoginNavKey(null))
    data object OpenSessions : ProfileUiAction          // Push(SessionsNavKey) (T25e)
    data object OpenLanguagePicker : ProfileUiAction
    data class SelectLanguage(val language: AppLanguage) : ProfileUiAction
    data object DismissLanguagePicker : ProfileUiAction
    data object Logout : ProfileUiAction                // showLogoutConfirm = true
    data object ConfirmLogout : ProfileUiAction         // đóng dialog → logout() (LogoutUseCase) → luôn ResetTo(listOf(ProfileNavKey)); Failure → message profile_logout_error "Signed out, but some data couldn't be cleared." / "Đã đăng xuất nhưng chưa xóa hết dữ liệu."
    data object DismissLogout : ProfileUiAction
    data object MessageShown : ProfileUiAction
}
```

- ViewModel inject: `ObserveAuthStateUseCase`, `LogoutUseCase`, `RefreshAccountUseCase` (từ `auth:api`), `GetAppLanguageUseCase`, `SetAppLanguageUseCase`, `GetAppVersionUseCase` (internal), `Navigator`.
- Domain (internal): `GetAppLanguageUseCase(): AppResult<AppLanguage>`, `SetAppLanguageUseCase(language): AppResult<Unit>`, `GetAppVersionUseCase(): AppResult<AppVersion>` (từ `AppInfo`). Các use case này dùng thẳng `AppLocaleController` / `AppInfo` (không ném lỗi, layers.md §1) và trả `Success`.
- Mỗi lần `auth` chuyển sang `LoggedIn` (cờ `accountRefreshed`, đặt lại khi `LoggedOut`; session đổi vì chính lần refresh không gọi lại) ViewModel gọi `refreshAccount()` ở nền, bỏ qua kết quả: lỗi thì vẫn hiện tên / email đã lưu (T25e).
- `auth` = `observeAuthState()`: `Success(s)` → `s`; `Failure` → `LoggedOut`. `language` = `getAppLanguage()` (Failure → SYSTEM). `appVersion` = `"${name} (${code})"` (Failure → "").
- SelectLanguage → `setAppLanguage(l)`: `Success` → `language = l`, đóng picker; `Failure(e)` → `message = UiMessage(R.string.profile_language_error)` "Couldn't change language." / "Không đổi được ngôn ngữ.".
- `auth == null` → nội dung phần tài khoản hiện `LoadingState` nhỏ (cao 72.dp).
- `interface AppLocaleController { fun current(): AppLanguage; fun set(language: AppLanguage) }` (internal trong impl) — bản thật: `AppCompatDelegate.getApplicationLocales()` rỗng → SYSTEM, tag `en` → ENGLISH, `vi` → VIETNAMESE; `set` gọi `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("" | "en" | "vi"))` trên main thread. Test dùng fake.
- Layout: `PokeTopAppBar(profile_title "Me"/"Tôi")`, nội dung `LazyColumn` rộng tối đa `maxContentWidth`:
  - LoggedIn: avatar tròn 72.dp nền `primaryContainer` chữ cái đầu `displayName` in hoa; `displayName` (titleLarge); `email` (bodyLarge, onSurfaceVariant); `profile_logged_in_at` "Signed in %1$s" / "Đăng nhập lúc %1$s" (format `DateFormat.getDateTimeInstance(MEDIUM, SHORT, locale hiện tại)`).
  - LoggedOut: `EmptyState(icon Person, profile_login_title "You're not signed in" / "Bạn chưa đăng nhập", actionText profile_login_action Sign in/Đăng nhập)` (không chiếm hết màn).
  - LoggedIn: `PokeListItem(leadingIcon Lock, headline profile_sessions_title "Signed-in devices" / "Thiết bị đã đăng nhập", trailing mũi tên Forward, onClick OpenSessions)`.
  - `PokeListItem(leadingIcon Language, headline profile_language Language/Ngôn ngữ, supporting = tên ngôn ngữ hiện tại, onClick OpenLanguagePicker)`. Tên: `profile_language_system` "System default"/"Theo hệ thống", `profile_language_en` "English" (cả 2 ngôn ngữ), `profile_language_vi` "Tiếng Việt" (cả 2 ngôn ngữ).
  - `PokeListItem(leadingIcon Info, headline profile_version Version/Phiên bản, supporting = appVersion)`.
  - LoggedIn: `PokeSecondaryButton(profile_logout "Sign out"/"Đăng xuất")` màu error.
  - Dialog: `PokeRadioDialog` chọn ngôn ngữ; `PokeDialog(profile_logout_confirm_title "Sign out?"/"Đăng xuất?", profile_logout_confirm_message "Your favourites will be removed from this device." / "Danh sách yêu thích sẽ bị xóa khỏi thiết bị.")`.
- Deeplink: `["me"]` → `ResetTo(listOf(ProfileNavKey))`; `["me","sessions"]` → `ResetTo(listOf(ProfileNavKey, SessionsNavKey))` (§7a).

### 7a. Sessions — thiết bị đã đăng nhập (`:feature:profile:impl`, T25e)

Key: `SessionsNavKey` (`profile:api`, `RequiresAuth`, **không** `FullScreen`: push trên tab Me nên thanh tab còn, Back về Me). Package `presentation/sessions`.

```kotlin
sealed interface SessionsContent { Loading; Error(error: AppError); Empty; Items(sessions: List<DeviceSession>) }
data class SessionsUiState(
    val content: SessionsContent = SessionsContent.Loading,
    val confirmRevoke: DeviceSession? = null,   // dialog xác nhận
    val revokingId: String? = null,             // DELETE đang chạy: hàng đó hiện spinner
    val message: UiMessage? = null,
)
sealed interface SessionsUiAction {
    data object Back; data object Retry
    data class Revoke(val session: DeviceSession)   // phiên hiện tại bị bỏ qua; mở dialog
    data object ConfirmRevoke; data object DismissRevoke; data object MessageShown
}
```

- ViewModel inject: `GetSessionsUseCase`, `RevokeSessionUseCase`, `ObserveAuthStateUseCase` (từ `auth:api`), `Navigator`. Tải khi tạo; `Retry` → `Loading` rồi tải lại. Rỗng → `Empty`; `Failure` → `Error`.
- `ConfirmRevoke`: đóng dialog, `revokingId = id` → `revokeSession(id)`. `Success` (kể cả `404 not_found`) → bỏ phiên đó khỏi list ngay rồi tải lại list từ server (im lặng: lỗi tải lại bỏ qua, list đã đúng); `Failure(e)` → `message = e.toUiMessage()`, list giữ nguyên.
- `Back` → `navigator.goBack()`. Khi `observeAuthState` thành `LoggedOut` (vd. backend trả 401, interceptor đã đăng xuất cục bộ, T25c) → `ResetTo(listOf(ProfileNavKey))`.
- Layout: `PokeTopAppBar(profile_sessions_title, onBack)`; `LazyColumn` rộng tối đa `maxContentWidth`, mỗi phiên một `PokeListItem`: headline `deviceName` (rỗng → `profile_sessions_unknown_device` "Unknown device" / "Thiết bị không rõ"), supporting `profile_sessions_last_active` "Last active %1$s" / "Hoạt động lần cuối %1$s" (`DateFormat.getDateTimeInstance(MEDIUM, SHORT, locale hiện tại)` của `lastUsedAt`, như "Signed in …"); trailing: phiên hiện tại = chữ `profile_sessions_this_device` "This device" / "Thiết bị này" (primary, không có nút); phiên khác = `PokeTextButton(profile_logout "Sign out" / "Đăng xuất")`, hoặc spinner khi `revokingId`. `Loading` = `LoadingState`; `Error` = `ErrorState` + Retry; `Empty` = `EmptyState(profile_sessions_empty "No signed-in devices" / "Chưa có thiết bị nào đăng nhập")`.
- Dialog `PokeDialog`: title `profile_sessions_revoke_title` "Sign out %1$s?" / "Đăng xuất %1$s?", message `profile_sessions_revoke_message` "%1$s will need to sign in again." / "%1$s sẽ cần đăng nhập lại." (`%1$s` = tên thiết bị), confirm `profile_logout`, cancel `designsystem_cancel`.
- Deeplink: `["me","sessions"]` (deeplinks.md §2).

---

## 8. Debugtool (`:debugtool`)

Package `com.khangtm.pokepoke.debugtool`. Điều hướng nội bộ bằng back stack riêng (`mutableStateListOf<DebugScreen>()`), **không** dùng Navigator của app. Text vẫn qua `strings.xml` riêng của `:debugtool` (không dùng `:ui:translation`, để không lọt vào release; chỉ cần `values/` English).

| Screen | Nội dung |
|---|---|
| `DebugHome` | `PokeListItem` tới: Network log, Database, Storage, Secure storage, Deeplink tester, Crash test; dòng thông tin app version. **Crash test** ném `RuntimeException("Crash test from the debug tool")` ngay (không phụ thuộc Firebase, T28): để kiểm bằng tay crash có lên Crashlytics không (chỉ có ở build `qa` / `stg` release gửi crash; `dev` và mọi bản debug tắt thu thập; `prodRelease` không có debugtool nên không có nút) |
| `NetworkLogList` | Mới nhất trước: method, status (màu theo 2xx/4xx/5xx/lỗi), path, thời gian (ms), giờ. Ô lọc theo URL; nút Clear |
| `NetworkLogDetail` | Tab Request / Response: URL, header, body (JSON pretty print, chọn được text, nút copy). Title top bar = `METHOD path` trên **một dòng**, quá dài thì cắt bằng `…` (`PokeTopAppBar`, designsystem.md); URL đầy đủ nằm ở thân màn hình |
| `DatabaseList` | `context.databaseList()` bỏ `-journal`, `-wal`, `-shm` |
| `TableList` | Bảng từ `sqlite_master WHERE type='table'`, bỏ `android_metadata`, `room_master_table`, `sqlite_sequence`; kèm số dòng |
| `TableRows` | Bảng cuộn 2 chiều, 100 dòng/trang (trước/sau), ô tìm kiếm (`WHERE` mọi cột `LIKE %q%`), ô nhập câu lệnh tùy ý — chỉ chấp nhận câu bắt đầu `SELECT` hoặc `PRAGMA` (không phân biệt hoa thường), còn lại báo lỗi |
| `StorageList` / `StorageEntries` | Store từ `KeyValueStoreFactory.storeNames()` → `observeAll()` (key, kiểu, giá trị) |
| `SecureStorageList` / `SecureEntries` | Store từ `SecureStorageFactory.storeNames()` → `observeKeys()`; giá trị hiện `••••••`, bấm từng dòng để hiện (`get`) |
| `DeeplinkTester` | Ô nhập URI + chip mẫu (deeplinks.md §3, scheme / host lấy từ `DeepLinkConfig` inject, không hardcode); nút "Open" (`Intent(ACTION_VIEW, uri).setPackage(packageName)`), nút "Send notification" (xin `POST_NOTIFICATIONS` nếu cần, channel `debugtool` , `DeepLinkIntentFactory.pendingIntent`) |

- Network log: `DebugNetworkInterceptor` (`@IntoSet @AppInterceptors`) ghi vào `NetworkLogStore` (singleton, ring buffer 500, `StateFlow<List<NetworkLogEntry>>`); body tối đa 250 KB (`peekBody`), chỉ body dạng text; header `Authorization`, `Cookie` hiện `••••`.
- DB mở bằng `SQLiteDatabase.openDatabase(path, null, OPEN_READONLY)`, đóng sau mỗi truy vấn, chạy trên `Dispatchers.IO`.
- Nút con bọ: `DebugToolInitializer : Initializer<Unit>` (khai báo trong manifest của debugtool qua `InitializationProvider` `tools:node="merge"`) đăng ký `ActivityLifecycleCallbacks.onActivityPostCreated`: activity là `ComponentActivity` và **không** phải `DebugToolActivity` → thêm `ComposeView` vào `android.R.id.content` (đặt `setViewTreeLifecycleOwner/ViewModelStoreOwner/SavedStateRegistryOwner` từ activity nếu thiếu). Nút: `SmallFloatingActionButton` 48.dp, icon `ic_bug_report`, kéo thả, khi thả bám mép trái/phải gần nhất, tránh system bars; vị trí lưu `KeyValueStoreFactory.create("debugtool")`; long press → ẩn đến khi activity tạo lại. Bấm → mở `DebugToolActivity`. Lấy dependency bằng `EntryPointAccessors.fromApplication`.
- `DebugToolActivity` (`@AndroidEntryPoint`, `ComponentActivity`, theme `Theme.Material3.DayNight.NoActionBar` hoặc theme Compose thuần), `taskAffinity` mặc định.
