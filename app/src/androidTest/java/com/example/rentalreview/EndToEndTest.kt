package com.example.rentalreview

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.app.LocaleManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.LocaleList
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBackUnconditionally
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import com.example.rentalreview.common.SnackbarManager
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Uses the whole app as a person would, against a local Firebase. Run with `e2e/run.sh`.
 *
 * Each test starts with no data, prepares what it needs and then calls [launchApp].
 */
@HiltAndroidTest
class EndToEndTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private var app: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        LocalFirebase.reset()
        SnackbarManager.clearSnackbarMessage()
    }

    @After
    fun tearDown() {
        app?.close()
        useLanguage("en-US")
    }

    @Test
    fun signUpLogInAndLogOut() {
        launchApp()
        click(hasTestTag("getStartedButton"))
        click(hasTestTag("signUpButton"))
        waitFor(hasTestTag("signUpScreen"))
        type("nameTextField", "Ana")
        type("emailTextField", "ana@example.com")
        type("passwordTextField", LocalFirebase.PASSWORD)
        type("repeatPasswordTextField", LocalFirebase.PASSWORD)
        click(hasTestTag("signUpButton"))
        waitFor(hasText("Accept the terms to create your account"))
        click(hasTestTag("acceptTerms"))
        click(hasTestTag("signUpButton"))

        waitFor(hasTestTag("loginScreen"))
        logIn("ana@example.com")
        waitFor(hasText("No reviews yet"))

        click(hasTestTag("accountScreen"))
        waitFor(hasText("Ana"))
        click(hasText("Log out"))
        waitFor(hasTestTag("loginScreen"))
        assertBackLeavesTheApp()
    }

    @Test
    fun wrongPasswordStaysOnLogin() {
        LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.signOut()
        launchApp()
        click(hasTestTag("getStartedButton"))
        logIn("ana@example.com", password = "wrong123yY")
        waitFor(hasText(text(R.string.credentials_error)))

        waitFor(hasTestTag("loginButton") and isEnabled())
        waitFor(hasTestTag("loginScreen"))
        assertFalse(exists(hasTestTag("accountScreen")))
    }

    @Test
    fun sessionIsKeptAndBackFromFeedLeavesTheApp() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.addReview("Seaside house", ana)
        launchApp()

        waitFor(hasText("Seaside house"))
        assertBackLeavesTheApp()
    }

    @Test
    fun feedShowsNewestFirstAndLoadsOlderPages() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        // More than two pages of six
        for (i in 1..14) LocalFirebase.addReview("Review number $i", ana, minutesAgo = i)
        launchApp()

        waitFor(hasText("Review number 1"))
        assertFalse(exists(hasText("Review number 14")))
        for (i in 1..14) {
            compose.waitUntil(TIMEOUT) {
                runCatching {
                    compose.onNode(hasTestTag("homeScreen") and hasScrollToNode).performScrollToNode(hasText("Review number $i"))
                }.isSuccess
            }
        }
    }

    @Test
    fun adsGoBetweenReviewsAndAreLabelled() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        for (i in 1..11) LocalFirebase.addReview("Review number $i", ana, minutesAgo = i)
        launchApp()

        waitFor(hasText("Review number 1"))
        assertAdBetween("homeScreen", "Review number 3", "Review number 4")
        // The cards after the second ad still act on their own review
        compose.waitUntil(TIMEOUT) { runCatching { scrollList("homeScreen", hasText("Review number 11")) }.isSuccess }
        click(hasText("Review number 11"))
        waitFor(hasContentDescription("Rental period"))
        assertTrue(exists(hasText("Review number 11")))
        waitForAd()
        onView(withText("Ad")).check(matches(isDisplayed()))
        scrollTo(hasText("No comments yet", substring = true))
        click(hasContentDescription("Back"))

        click(hasTestTag("searchScreen"))
        pick("Country", "Brazil")
        pick("State", "São Paulo")
        pick("City", "Campinas")
        click(hasTestTag("searchButton"))
        waitFor(hasTestTag("searchResults"))
        assertAdBetween("searchResults", "Review number 3", "Review number 4")
    }

    @Test
    fun publishWithPhotoThenFindInFeedAndSearch() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.addReview("Older review", ana, minutesAgo = 60)
        launchApp()
        waitFor(hasText("Older review"))

        click(hasTestTag("addScreen"))
        val dates = fillReview("Flat with a view", "Brazil", "São Paulo", "Campinas", photo = "file:///photos/view.jpg")
        click(hasTestTag("saveReview"))

        waitForCard("Flat with a view")
        assertTrue("Newest must come first", top("Flat with a view") < topOrBelow("Older review"))
        val saved = LocalFirebase.reviewTitled("Flat with a view")
        assertEquals(ana, saved["userId"])
        assertEquals(5L, saved["rating"])
        assertEquals("Apartment", saved["type"])
        assertEquals("Campinas", saved.address("city.name"))
        assertEquals("BR", saved.address("countryCode"))
        assertEquals(dates.first.toString(), saved["startDate"])
        assertEquals(dates.second.toString(), saved["endDate"])
        assertEquals(listOf("https://photos.invalid/view.jpg"), saved["imageUri"])
        assertEquals(listOf(saved - LocalFirebase.PRIVATE_FIELDS), LocalFirebase.publicCopies())

        click(hasTestTag("searchScreen"))
        pick("Country", "Brazil")
        pick("State", "São Paulo")
        pick("City", "Campinas")
        click(hasTestTag("searchButton"))
        waitFor(hasText("Flat with a view"))
    }

    @Test
    fun publishAndSearchWhereThereAreNoCities() {
        LocalFirebase.createUser("ana@example.com", "Ana")
        launchApp()
        click(hasTestTag("addScreen"))
        fillReview("Island cabin", "Aland Islands", "Eckerö", "Eckerö")
        click(hasTestTag("saveReview"))
        waitForCard("Island cabin")

        click(hasTestTag("searchScreen"))
        pick("Country", "Aland Islands")
        pick("State", "Eckerö")
        pick("City", "Eckerö")
        click(hasTestTag("searchButton"))
        waitFor(hasText("Island cabin"))
    }

    @Test
    fun editLocationKeepsLikesAndComments() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        val id = LocalFirebase.addReview("My old place", ana, likes = listOf("bia"), comments = listOf("Nice!"))
        launchApp()
        openMyReviews()
        click(hasContentDescription("Edit review"))

        waitFor(hasText("Campinas"))
        pick("Country", "Portugal")
        // Save stays blocked until the new state and city are chosen
        waitFor(hasTestTag("saveReview") and isNotEnabled())
        pick("State", "Lisbon")
        pick("City", "Sintra")
        click(hasTestTag("saveReview") and isEnabled())
        waitFor(hasText("My reviews"))
        waitFor(hasText("Sintra", substring = true))

        val saved = LocalFirebase.review(id)!!
        assertEquals("Portugal", saved.address("country.name"))
        assertEquals("Sintra", saved.address("city.name"))
        assertEquals("My old place", saved["title"])
        assertEquals("2024-01-10", saved["startDate"])
        assertEquals(listOf("bia"), saved["likesIds"])
        assertEquals(1, (saved["comments"] as List<*>).size)
        assertEquals(ana, saved["userId"])
        assertNull("Older reviews stay closed to visitors", LocalFirebase.publicCopy(id))
    }

    @Test
    fun authorOpensAndClosesTheReviewToVisitors() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        val id = LocalFirebase.addReview("My old place", ana, likes = listOf("bia"), comments = listOf("Nice!"))
        launchApp()
        openMyReviews()
        for (open in listOf(true, false)) {
            click(hasContentDescription("Edit review"))
            waitFor(hasText("Campinas"))
            click(hasTestTag("openToVisitors"))
            click(hasTestTag("saveReview") and isEnabled())
            waitFor(hasText("My reviews"))
            val expected = if (open) LocalFirebase.review(id)!! - LocalFirebase.PRIVATE_FIELDS else null
            waitForData { LocalFirebase.publicCopy(id) == expected }
        }
    }

    @Test
    fun deleteOnlyTheChosenReview() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        val removed = LocalFirebase.addReview("Delete me", ana)
        val kept = LocalFirebase.addReview("Someone else's", "bia", minutesAgo = 5)
        launchApp()
        openMyReviews()
        waitFor(hasText("Delete me"))
        assertFalse("Only my reviews are listed", exists(hasText("Someone else's")))

        click(hasContentDescription("Delete review"))
        click(hasText("Cancel"))
        assertTrue(LocalFirebase.review(removed) != null)

        click(hasContentDescription("Delete review"))
        click(hasText("Delete") and hasClickAction())
        waitUntilGone(hasText("Delete me"))
        assertNull(LocalFirebase.review(removed))
        assertTrue(LocalFirebase.review(kept) != null)
    }

    @Test
    fun tappingBackTwiceClosesOnlyOneScreen() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.addReview("Ana's house", ana)
        launchApp()
        openMyReviews()
        tapBackTwice()
        click(hasText("Favorites"))
        tapBackTwice()
        click(hasText("Settings"))
        tapBackTwice()

        click(hasTestTag("myReviewsTag"))
        click(hasText("Ana's house"))
        waitFor(hasContentDescription("Rental period"))
        tapBackTwice()
        click(hasContentDescription("Edit review"))
        waitFor(hasText("Edit review"))
        tapBackTwice()
        waitFor(hasContentDescription("Delete review"))
    }

    @Test
    fun likeCommentAndFavorite() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        val id = LocalFirebase.addReview("Bia's house", "bia")
        launchApp()
        waitFor(hasText("Bia's house"))

        click(hasContentDescription("Like"))
        waitFor(hasContentDescription("Unlike"))
        click(hasText("Save"))
        waitFor(hasText("Saved"))
        click(hasContentDescription("Comments"))
        waitFor(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput("Is it noisy?")
        click(hasContentDescription("Send comment"))
        waitForData { LocalFirebase.review(id)!!.comments().contains("Is it noisy?") }
        waitForData { LocalFirebase.review(id)!!["likesIds"] == listOf(ana) }
        waitForData { LocalFirebase.review(id)!!["favoriteIdsUsers"] == listOf(ana) }

        click(hasTestTag("accountScreen"))
        click(hasText("Favorites"))
        waitFor(hasText("Bia's house"))
        click(hasText("Saved"))
        waitForData { LocalFirebase.review(id)!!["favoriteIdsUsers"] == emptyList<String>() }

        click(hasText("Bia's house"))
        scrollTo(hasText("Is it noisy?"))
    }

    @Test
    fun othersSeeWhoCommented() {
        LocalFirebase.createUser("bia@example.com", "Bia")
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        // Saved before comments had the author's name
        val id = LocalFirebase.addReview("Garden house", "carla", comments = listOf("Old comment"))
        launchApp()
        click(hasText("Garden house"))
        waitFor(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("Loved the garden")
        click(hasContentDescription("Send comment"))
        waitForData { LocalFirebase.review(id)!!.comments().contains("Loved the garden") }
        scrollTo(hasText("You"))
        app!!.close()

        LocalFirebase.signIn("bia@example.com")
        launchApp()
        click(hasText("Garden house"))
        scrollTo(hasText("Loved the garden"))
        scrollTo(hasText("Ana"))
        scrollTo(hasText("User"))
        assertFalse(exists(hasText("You")))
        val saved = (LocalFirebase.review(id)!!["comments"] as List<*>).last() as Map<*, *>
        assertEquals(ana, saved["userId"])
    }

    @Test
    fun deleteAccountRemovesOnlyMyData() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        val mine = LocalFirebase.addReview("Ana's review", ana, openToVisitors = true)
        val other = LocalFirebase.addReview("Bia's review", "bia", openToVisitors = true)
        LocalFirebase.interact(other, ana)
        LocalFirebase.addReport("mine", ana)
        LocalFirebase.addReport("other", "bia")
        launchApp()
        click(hasTestTag("accountScreen"))
        click(hasText("Settings"))
        click(hasText("Delete account"))
        type("deleteAccountPassword", "wrong", scroll = false)
        click(hasTestTag("confirmDeleteAccount"), scroll = false)
        waitFor(hasTestTag("confirmDeleteAccount") and isEnabled())
        assertTrue("Wrong password deletes nothing", LocalFirebase.review(mine) != null)

        compose.onNodeWithTag("deleteAccountPassword").performTextClearance()
        type("deleteAccountPassword", LocalFirebase.PASSWORD, scroll = false)
        click(hasTestTag("confirmDeleteAccount"), scroll = false)
        waitFor(hasTestTag("loginScreen"))

        assertNull(LocalFirebase.review(mine))
        assertNull(LocalFirebase.publicCopy(mine))
        assertTrue(LocalFirebase.publicCopy(other) != null)
        assertFalse(LocalFirebase.profileExists(ana))
        assertEquals(listOf("bia"), LocalFirebase.reports().map { it["reporterId"] })
        val kept = LocalFirebase.review(other)!!
        assertEquals("Bia's review", kept["title"])
        assertEquals(listOf("carla"), kept["likesIds"])
        assertEquals(listOf("carla"), kept["favoriteIdsUsers"])
        assertEquals(listOf("Keep me"), kept.comments())

        logIn("ana@example.com")
        waitFor(hasTestTag("loginButton") and isEnabled())
        assertFalse("The account is gone", exists(hasTestTag("accountScreen")))
    }

    @Test
    fun airbnbStayHidesTheAddressAndCanBeFiltered() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.addReview("Regular house", "bia", minutesAgo = 5)
        launchApp()
        click(hasTestTag("addScreen"))
        type("streetEntry", "Host's street")
        click(hasText("Airbnb stay"))
        fillReview("Beach week", "Brazil", "São Paulo", "Campinas", address = false)
        type("listingEntry", "https://example.com/rooms/1")
        click(hasTestTag("saveReview"))
        waitFor(hasText("Paste the link of an Airbnb listing"))
        compose.onNodeWithTag("listingEntry").performTextClearance()
        type("listingEntry", "https://www.airbnb.com.br/rooms/123?unique_share_id=abc")
        click(hasTestTag("saveReview"))

        waitForCard("Beach week")
        val saved = LocalFirebase.reviewTitled("Beach week")
        assertEquals("Airbnb", saved["platform"])
        assertEquals("https://www.airbnb.com/rooms/123", saved["listingUrl"])
        assertEquals("", saved.address("street"))
        assertEquals("", saved.address("number"))

        click(hasTestTag("searchScreen"))
        pick("Country", "Brazil")
        pick("State", "São Paulo")
        pick("City", "Campinas")
        click(hasTestTag("searchButton"))
        click(hasText("Regular rentals"))
        waitUntilGone(hasText("Beach week"))
        assertTrue(exists(hasText("Regular house")))
        // First in the filtered list, but second in the whole list
        click(hasText("Save"))
        waitForData { LocalFirebase.reviewTitled("Regular house")["favoriteIdsUsers"] == listOf(ana) }
        assertEquals(emptyList<String>(), LocalFirebase.reviewTitled("Beach week")["favoriteIdsUsers"])
        click(hasText("Airbnb stays"))
        waitFor(hasText("Beach week"))
        assertFalse(exists(hasText("Regular house")))

        click(hasText("Beach week"))
        scrollTo(hasText("View listing on Airbnb"))
    }

    @Test
    fun reportAndBlockTheAuthorOfAReview() {
        val bia = LocalFirebase.createUser("bia@example.com", "Bia")
        // More than a page, so the feed has to look further to find something to show
        for (i in 1..8) LocalFirebase.addReview("Bia's house $i", bia, minutesAgo = i)
        LocalFirebase.addReview("Carla's house", "carla", minutesAgo = 20)
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        launchApp()

        waitForCard("Bia's house 1")
        click(hasContentDescription("Review options"))
        click(hasText("Report review"), scroll = false)
        click(hasText("False or misleading"))
        click(hasText("Send report"), scroll = false)
        waitUntilDialogCloses()
        val report = LocalFirebase.reports().single()
        assertEquals(listOf(ana, bia, "False or misleading"), listOf("reporterId", "reportedUserId", "reason").map(report::get))

        click(hasContentDescription("Review options"))
        click(hasText("Block author"), scroll = false)
        click(hasText("Block"), scroll = false)
        waitUntilDialogCloses()
        waitForCard("Carla's house")
        assertFalse(exists(hasText("Bia's house", substring = true)))
        assertEquals(setOf(bia), LocalFirebase.blockedBy(ana).keys)

        click(hasTestTag("accountScreen"))
        click(hasText("Settings"))
        click(hasText("Blocked people"))
        click(hasText("Unblock"))
        waitFor(hasText("You have not blocked anyone."))
        click(hasText("Close"), scroll = false)
        click(hasContentDescription("Back"))
        click(hasTestTag("homeScreen"))
        waitForCard("Bia's house 1")
    }

    @Test
    fun blockWhoCommentedAndThenTheAuthorFromTheOpenReview() {
        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        val review = LocalFirebase.addReview("Seaside house", "bia")
        LocalFirebase.interact(review, ana)
        launchApp()

        click(hasTestTag("reviewCard") and hasText("Seaside house"))
        scrollTo(hasText("Keep me"))
        // Only on the comment that is not mine
        click(hasContentDescription("Comment options"))
        click(hasText("Block user"), scroll = false)
        click(hasText("Block"), scroll = false)
        waitUntilDialogCloses()
        waitUntilGone(hasText("Keep me"))
        scrollTo(hasText("Second"))
        assertEquals("Only hidden", 3, (LocalFirebase.review(review)!!["comments"] as List<*>).size)

        click(hasContentDescription("Review options"))
        click(hasText("Block author"), scroll = false)
        click(hasText("Block"), scroll = false)
        waitUntilDialogCloses()
        waitFor(hasText("No reviews yet"))
        assertEquals(setOf("bia", "carla"), LocalFirebase.blockedBy(ana).keys)
    }

    @Test
    fun portuguese() {
        useLanguage("pt-BR")
        LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.addReview("Perto do metrô", "bia", minutesAgo = 5, fields = mapOf("type" to "House"))

        launchApp()
        waitForCard("Perto do metrô")
        waitFor(hasText("Avaliações recentes"))
        waitFor(hasTestTag("reviewCard") and hasText("Casa") and hasText("Rua A, 10, Campinas, São Paulo, Brasil"))

        // Shown in Portuguese, but saved as in English, or people would not find each other's reviews
        click(hasTestTag("addScreen"))
        click(hasContentDescription("Dar nota 5 de 5"))
        type("titleEntry", "Casa boa")
        pick("propertyType", "Apartamento")
        pick("Country", "Brasil")
        pick("State", "São Paulo", search = "sao paulo")
        pick("City", "Campinas")
        chooseDates()
        click(hasTestTag("saveReview"))
        waitForCard("Casa boa")
        val saved = LocalFirebase.reviewTitled("Casa boa")
        assertEquals("Apartment", saved["type"])
        assertEquals("Brazil", saved.address("country.name"))
    }

    /** Not a test: takes the pictures of the store page. See `store/README.md`. */
    @Test
    fun storeScreenshots() {
        val arguments = InstrumentationRegistry.getArguments()
        assumeTrue(arguments.getString("class").orEmpty().endsWith("#storeScreenshots"))
        val folder = File(arguments.getString("additionalTestOutputDir")!!)
        for (portuguese in listOf(false, true)) {
            LocalFirebase.reset()
            useLanguage(if (portuguese) "pt-BR" else "en-US")
            takePictures(folder, portuguese)
            app?.close()
        }
    }

    private fun takePictures(folder: File, portuguese: Boolean) {
        fun tr(english: String, other: String) = if (portuguese) other else english
        fun picture(name: String) {
            compose.waitForIdle()
            Thread.sleep(2000) // Photos fading in and the list settling
            val screen = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            var statusBar = 0
            app!!.onActivity {
                statusBar = ViewCompat.getRootWindowInsets(it.window.decorView)!!
                    .getInsets(WindowInsetsCompat.Type.statusBars()).top
            }
            val bitmap = Bitmap.createBitmap(screen, 0, statusBar, screen.width, screen.height - statusBar)
            File(folder, "${tr("en-US", "pt-BR")}-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        fun photo(name: String): String {
            val context = InstrumentationRegistry.getInstrumentation()
            val file = File(context.targetContext.cacheDir, name)
            context.context.assets.open(name).use { input -> file.outputStream().use(input::copyTo) }
            return "file://${file.path}"
        }
        fun comment(name: String, text: String) = mapOf("userId" to name, "userName" to name, "comment" to text)

        val ana = LocalFirebase.createUser("ana@example.com", "Ana")
        LocalFirebase.addReview(
            tr("Bright apartment near the park", "Apartamento claro perto do parque"), "marina", minutesAgo = 5, likes = listOf(ana, "leo", "rafa", "bia"),
            fields = mapOf(
                "review" to tr("Quiet building and quick repairs. The metro is a ten minute walk. Water pressure is weak on the top floors.", "Prédio silencioso e consertos rápidos. O metrô fica a dez minutos a pé. A água é fraca nos andares altos."),
                "type" to "Apartment", "imageUri" to listOf(photo("city.webp"), photo("room.webp")),
                "favoriteIdsUsers" to listOf(ana),
                "comments" to listOf(
                    comment("Leo", tr("Is it noisy at night?", "Tem muito barulho à noite?")),
                    comment("Marina", tr("Not at all, the street is calm after eight.", "Nada, a rua fica calma depois das oito.")),
                    comment("Rafa", tr("Thanks, this helped me decide!", "Valeu, isso me ajudou a decidir!"))
                )
            )
        )
        LocalFirebase.addReview(
            tr("Beach house for the holidays", "Casa de praia para as férias"), "leo", minutesAgo = 60, likes = listOf("bia", "rafa"),
            fields = mapOf(
                "review" to tr("Steps from the sand and a great kitchen. Bring insect repellent.", "A poucos passos da areia e com ótima cozinha. Leve repelente."), "rating" to 5,
                "platform" to "Airbnb", "imageUri" to listOf(photo("beach.webp")),
                // As the app saves these stays, without the street
                "address" to mapOf(
                    "city" to mapOf("id" to 1, "name" to "Campinas"), "state" to mapOf("name" to "São Paulo"),
                    "country" to mapOf("name" to "Brazil", "iso2" to "BR")
                )
            )
        )
        LocalFirebase.addReview(
            tr("Cozy place, small kitchen", "Lugar aconchegante, cozinha pequena"), "bia", minutesAgo = 120, likes = listOf("leo"),
            fields = mapOf(
                "review" to tr("The living room is lovely and the landlord answers fast.", "A sala é uma graça e respondem rápido a qualquer pedido."), "type" to "Apartment",
                "imageUri" to listOf(photo("room.webp"))
            )
        )
        FakeAdsService.enabled = false
        try {
            launchApp()
            waitForCard(tr("Bright apartment near the park", "Apartamento claro perto do parque"))
            picture("feed")
            click(hasTestTag("reviewCard") and hasText(tr("Bright apartment near the park", "Apartamento claro perto do parque")))
            scrollTo(hasText(tr("Thanks, this helped me decide!", "Valeu, isso me ajudou a decidir!")))
            picture("review")
            click(hasContentDescription(text(R.string.back)))
            click(hasTestTag("searchScreen"))
            pick("Country", tr("Brazil", "Brasil"))
            pick("State", "São Paulo")
            pick("City", "Campinas")
            picture("search")
            click(hasTestTag("searchButton"))
            click(hasText(text(R.string.filter_airbnb)) and !hasTestTag("reviewCard"))
            waitFor(hasText(tr("Beach house for the holidays", "Casa de praia para as férias")))
            picture("results")
            click(hasTestTag("addScreen"))
            click(hasContentDescription(text(R.string.rate_out_of, 4)))
            type("titleEntry", tr("Sunny flat with a view", "Apartamento ensolarado com vista"))
            type("reviewEntry", tr("Great light all day and friendly neighbors.", "Muita luz o dia todo e ótima vizinhança."))
            Espresso.closeSoftKeyboard()
            picture("write")
        } finally {
            FakeAdsService.enabled = true
        }
    }

    // Steps

    /** As if chosen in the Android settings. */
    private fun useLanguage(tag: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
        waitForData { Locale.getDefault().toLanguageTag() == tag }
    }

    private fun text(id: Int, vararg values: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext.getString(id, *values)

    private fun launchApp() {
        app = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun logIn(email: String, password: String = LocalFirebase.PASSWORD) {
        waitFor(hasTestTag("loginScreen"))
        type("emailTextField", email)
        type("passwordTextField", password)
        click(hasTestTag("loginButton"))
    }

    private fun openMyReviews() {
        click(hasTestTag("accountScreen"))
        click(hasTestTag("myReviewsTag"))
        waitFor(hasTestTag("reviewCard"))
    }

    /** Fills the form and returns the period chosen in the calendar. */
    private fun fillReview(
        title: String, country: String, state: String, city: String, photo: String? = null, address: Boolean = true
    ): Pair<LocalDate, LocalDate> {
        click(hasContentDescription("Rate 5 out of 5"))
        type("titleEntry", title)
        type("reviewEntry", "Written by the test")
        photo?.let(::choosePhoto)
        pick("propertyType", "Apartment")
        pick("Country", country)
        pick("State", state)
        pick("City", city)
        if (address) {
            type("streetEntry", "Rua B")
            type("numberEntry", "20")
        }

        return chooseDates().also { assertFalse("The keyboard does not come back", isKeyboardOpen()) }
    }

    private fun isKeyboardOpen(): Boolean {
        Thread.sleep(500) // It would take a moment to open
        var open = false
        app!!.onActivity {
            open = ViewCompat.getRootWindowInsets(it.window.decorView)!!.isVisible(WindowInsetsCompat.Type.ime())
        }
        return open
    }

    private fun chooseDates(): Pair<LocalDate, LocalDate> {
        click(hasTestTag("dateRangeSelector"))
        // The form takes today as "not chosen"
        val today = LocalDate.now()
        val (start, end) = listOf(8, 10, 12).map(today::withDayOfMonth).filter { it != today }
        val portuguese = Locale.getDefault().language == "pt"
        val calendarDay = DateTimeFormatter.ofPattern(if (portuguese) "d 'de' MMMM 'de' yyyy" else "MMMM d, yyyy")
        for (day in listOf(start, end)) {
            val text = day.format(calendarDay)
            click(hasText(text, substring = true) and hasClickAction(), scroll = false)
        }
        click(hasText("OK"), scroll = false)
        waitUntilGone(hasText("OK"))
        return start to end
    }

    /** Answers in place of the system photo picker, which is another app. */
    private fun choosePhoto(uri: String) {
        Intents.init()
        try {
            val result = Intent().setData(Uri.parse(uri))
            intending(hasAction("android.provider.action.PICK_IMAGES"))
                .respondWith(ActivityResult(Activity.RESULT_OK, result))
            click(hasText("photos", substring = true, ignoreCase = true) and hasClickAction())
            waitFor(hasContentDescription("Photo 1"))
        } finally {
            Intents.release()
        }
    }

    /** Opens a list and chooses an option, filtering first when the list has a search box. */
    private fun pick(field: String, option: String, search: String = option) {
        // Not touches: the keyboard may still be moving the form or the list, and they would miss
        val enabledField = hasTestTag(field) and isEnabled()
        waitFor(enabledField)
        compose.onNode(enabledField).performSemanticsAction(SemanticsActions.OnClick)
        val searchBox = hasSetTextAction() and hasText(text(R.string.search))
        waitFor(hasTestTag(option) or searchBox)
        if (exists(searchBox)) compose.onNode(searchBox).performTextInput(search)
        waitFor(hasTestTag(option))
        compose.onNodeWithTag(option).performSemanticsAction(SemanticsActions.OnClick)
        waitUntilGone(hasTestTag(option))
    }

    /** Finds something in the open review, which only has what fits on the screen. */
    private fun scrollTo(matcher: SemanticsMatcher) {
        waitFor(hasContentDescription(text(R.string.rental_period)) or matcher)
        // The first is the page; the photos also scroll
        compose.onAllNodes(hasScrollToNode).onFirst().performScrollToNode(matcher)
    }

    private fun scrollList(tag: String, matcher: SemanticsMatcher) {
        compose.onNode(hasTestTag(tag) and hasScrollToNode).performScrollToNode(matcher)
    }

    /** Ads load after the reviews, so the list may not have it at first. */
    private fun assertAdBetween(list: String, before: String, after: String) {
        compose.waitUntil(TIMEOUT) { runCatching { scrollList(list, hasTestTag("adCard")) }.isSuccess }
        onView(withText("Ad")).check(matches(isDisplayed()))
        val ad = compose.onAllNodes(hasTestTag("adCard")).onFirst().fetchSemanticsNode().positionInRoot.y
        placedTop(before)?.let { assertTrue("$before is above the ad", it < ad) }
        placedTop(after)?.let { assertTrue("$after is below the ad", it > ad) }
        // Otherwise nothing was compared
        assertTrue(placedTop(before) != null || placedTop(after) != null)
    }

    private fun waitForAd() =
        compose.waitUntil(TIMEOUT) { runCatching { scrollTo(hasTestTag("adCard")) }.isSuccess }

    /** The second tap lands before the screen has time to go away. */
    private fun tapBackTwice() {
        waitFor(hasContentDescription("Back"))
        compose.onNode(hasContentDescription("Back")).performSemanticsAction(SemanticsActions.OnClick) { it(); it() }
        compose.waitForIdle()
    }

    private fun assertBackLeavesTheApp() {
        pressBackUnconditionally()
        compose.waitUntil(TIMEOUT) { app!!.state != Lifecycle.State.RESUMED }
    }

    private fun type(tag: String, text: String, scroll: Boolean = true) {
        waitFor(hasTestTag(tag))
        val field = compose.onNodeWithTag(tag)
        if (scroll) field.performScrollTo()
        field.performTextInput(text)
    }

    private fun click(matcher: SemanticsMatcher, scroll: Boolean = true) {
        waitFor(matcher)
        val node = compose.onAllNodes(matcher).onFirst()
        // Not everything is inside a scrollable
        if (scroll) runCatching { node.performScrollTo() }
        node.performClick()
    }

    private fun exists(matcher: SemanticsMatcher) =
        compose.onAllNodes(matcher).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()

    private fun waitFor(matcher: SemanticsMatcher) =
        waitUntil("${matcher.description} is shown") { exists(matcher) }

    /** The title alone would also be found in the form that is still publishing the review. */
    private fun waitForCard(title: String) = waitFor(hasTestTag("reviewCard") and hasText(title))

    private fun waitUntilGone(matcher: SemanticsMatcher) =
        waitUntil("${matcher.description} is gone") { !exists(matcher) }

    /** Its confirm button is not enough: it turns into a progress indicator while sending. */
    private fun waitUntilDialogCloses() = waitUntilGone(hasText("Cancel"))

    /** On failure, tells what was on the screen: there is no one watching these tests. */
    private fun waitUntil(description: String, condition: () -> Boolean) {
        try {
            compose.waitUntil(description, TIMEOUT, condition)
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("${e.message}\nOn the screen:\n${compose.onAllNodes(isRoot()).printToString(maxDepth = 100)}", e)
        }
    }

    private fun waitForData(condition: () -> Boolean) = compose.waitUntil(TIMEOUT, condition)

    private fun top(text: String) = compose.onAllNodes(hasText(text)).onFirst().fetchSemanticsNode().positionInRoot.y

    /** Null outside the screen. The list also prepares the next card, whose position is still zero. */
    private fun placedTop(text: String) = compose.onAllNodes(hasText(text))
        .fetchSemanticsNodes(atLeastOneRootRequired = false)
        .firstOrNull { it.layoutInfo.isPlaced }?.positionInRoot?.y

    /** A card further down the list may not be composed yet. */
    private fun topOrBelow(text: String) = if (exists(hasText(text))) top(text) else Float.MAX_VALUE

    private fun Map<String, Any?>.comments() =
        (this["comments"] as List<*>).map { (it as Map<*, *>)["comment"] }

    private fun Map<String, Any?>.address(path: String): Any? =
        path.split(".").fold(this["address"]) { value, key -> (value as Map<*, *>)[key] }

    private companion object {
        const val TIMEOUT = 20_000L
        val hasScrollToNode = SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)
    }
}
