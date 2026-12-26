# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

RentalReview is a native Android app (Kotlin, Jetpack Compose, single `:app` module) where users publish and browse reviews of rental properties by country/state/city. Backend is Firebase Auth + Firestore, images go to Cloudinary, and locations come from the Country State City API.

`AGENTS.md` covers similar ground. Where it disagrees with this file (e.g. Kotlin version, "Gradle 8.9.2"), trust this file and the build scripts.

## Commands

Requires JDK 17+ (`JAVA_HOME` must be the JDK root, not `bin/java`) and an Android SDK via `ANDROID_HOME` or `sdk.dir` in the untracked `local.properties`.

```bash
./gradlew assembleDebug            # build
./gradlew installDebug             # install on a connected device/emulator
./gradlew lintDebug                # Android lint
./gradlew testDebugUnitTest        # unit tests
./gradlew connectedDebugAndroidTest  # UI tests (device/emulator required)

# single unit test class / method
./gradlew testDebugUnitTest --tests "com.example.rentalreview.FeedScreenViewModelUnitTest"
./gradlew testDebugUnitTest --tests "com.example.rentalreview.FeedScreenViewModelUnitTest.like a review"

# single UI test
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.rentalreview.RentalReviewUiTest#login
```

UI tests run through `HiltTestRunner` but do not replace any service: they hit the real Firebase project, `register` and `review` create real data, and `login` depends on an existing account.

Unit test setup: call `Dispatchers.setMain(StandardTestDispatcher())` before creating the ViewModel. Service calls run on the real `Dispatchers.IO`, so inside `runTest` wait with `viewModel.awaitLaunched()` (`ViewModelTestUtils.kt`) before asserting. `android.net.Uri` is only a stub there: use `mock<Uri>()` or `mockStatic`.

## Architecture

**Flow:** Composable screen → `@HiltViewModel` → service interface (`service/`) → implementation (`service/impl/`) → Firebase/Cloudinary. Interfaces are bound in `service/module/ServiceModule.kt`; Firebase instances are provided in `FirebaseModule.kt`. The location API is injected as `GeoApiService` (`NetworkModule.kt`); ViewModels load options through `statesOf`/`citiesOf` (`network/LocationOptions.kt`), which offer the larger place when the API has no states or cities for it.

**ViewModels** extend `RentalReviewAppViewModel` and do async work inside `launchCatching { }`, wrapping service calls in `withContext(Dispatchers.IO)`. Uncaught exceptions are posted to the global `SnackbarManager`. Messages are shown by the single `AppSnackbarHost` above the `NavHost`; screens must not add their own host.

**Navigation has two levels.** `screen/RentalReviewApp.kt` holds the `NavHost`, with routes from the `Screens` enum. Inside `FEED_SCREEN`, `FeedScreen` hosts a bottom bar and `HorizontalPager` whose tabs (feed, search, new review, profile) are composables, not routes. So callbacks for those tabs must be passed through `FeedScreen`, even though `PROFILE_SCREEN` and `REVIEW_ENTRY_SCREEN` also exist as routes. Route arguments are read from `SavedStateHandle`, and the names differ: `reviewId` for edit, `idReview` for detail.

**UI building blocks** live in `ui/components/`: `ReviewCard` and `ReviewsGrid` are shared by every list (an action without a callback becomes read-only or hidden), and `SelectField` replaces dropdowns with a searchable bottom sheet. Layouts adapt by available width: `HomeScaffold` swaps the bottom bar for a rail at 600dp, the grid adds columns, and the detail screen splits in two at 720dp. Use `MaterialTheme` colors and typography, not hardcoded ones. Screens keep a stateless `...Content`/`...Form` composable so they can be previewed without Hilt.

**Data model:** each review is one document in the Firestore `reviews` collection, with likes (`likesIds`), favorites (`favoriteIdsUsers`) and comments embedded as arrays, changed with `arrayUnion`/`arrayRemove`. User profiles live in `users/{uid}`. Favorites are found by querying reviews, not stored on the user.

**Adding a field to `Review`** touches several hand-written mappings:
- `helper/ReviewMapper.kt` (Firestore → `Review`; also accepts the legacy format where `imageUri` was a single string)
- `toReviewUiState()`, duplicated in the feed, search, favorites and my reviews ViewModels
- `StorageServiceImpl.updateReview`, which updates only an explicit list of form fields so that likes, comments, favorites, author and timestamp survive an edit
- the `Review(...)` construction in both `ReviewScreenViewModel.onSave` and `EditReviewViewModel.onSave`

There are two different `ReviewUiState` classes: `screen/home` (shared by all list screens) and `screen/review` (detail screen only). Check the import.

**List interactions** (like, favorite, comment) are optimistic: UI state is updated by list index first, then the service is called, with no rollback on failure. Deleting (My Reviews only) is the opposite: the review leaves the list, by id, only after the service confirms.

**Review forms:** `ReviewScreenState` is shared by the create and edit ViewModels, which duplicate validation. "Date not chosen" is detected by comparing with the defaults (`LocalDate.now()` for start, 2025-12-31 for end). In edit, `imageGallery` mixes remote `http(s)` URIs (kept) and local URIs (uploaded).

Date code uses `java.time`, which reaches Android 7 (`minSdk` 24) through core library desugaring, so it needs no `@RequiresApi`.

## Known issues

Found by reading the code; remove entries as they are fixed.

- `UploadImageImpl.deleteImage` is a placeholder that returns `true` without deleting anything, so the image rollback in edit has no effect. Deleting a review also leaves its photos orphaned on Cloudinary.
- The location API key allows 100 requests per day (3000 per month) for all users together, and responses are not cached.
