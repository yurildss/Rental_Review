package com.example.rentalreview

import com.example.rentalreview.model.Address
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Comments
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.Review
import com.example.rentalreview.model.State
import com.example.rentalreview.screen.home.FeedScreenViewModel
import com.example.rentalreview.service.AccountService
import com.example.rentalreview.service.StorageService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class FeedScreenViewModelUnitTest {

    private lateinit var viewModel: FeedScreenViewModel
    private lateinit var storageService: StorageService
    private lateinit var accountService: AccountService
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var listOfReviews: List<Review>
    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setup(){

        listOfReviews = listOf(
            Review(
                id = "review_1",
                title = "Ótimo apartamento",
                rating = 5,
                review = "Lugar limpo, bem localizado e confortável.",
                type = "Apartamento",
                startDate = "2025-01-10",
                endDate = "2025-01-15",
                address = Address(
                    street = "Av. Paulista",
                    number = "1000",
                    city = City(1, "São Paulo"),
                    state = State("SP", "São Paulo", "Brasil"),
                    zip = "01310-100",
                    country = Country("BR", "Brasil", "Brazil"),
                    countryCode = "BR"
                ),
                likesIds = mutableListOf("user_2", "user_3"),
                comments = mutableListOf(
                    Comments(
                        userId = "user_4",
                        comment = "Também gostei bastante!"
                    )
                ),
                favoriteIdsUsers = mutableListOf("user_5"),
                userId = "user_1"
            ),

            Review(
                id = "review_2",
                title = "Experiência mediana",
                rating = 3,
                review = "Atendeu o básico, mas poderia melhorar.",
                type = "Casa",
                startDate = "2024-12-01",
                endDate = "2024-12-05",
                address = Address(
                    street = "Rua das Flores",
                    number = "45",
                    city = City(2, "Curitiba"),
                    state = State("PR", "Paraná", "Brasil"),
                    zip = "80000-000",
                    country = Country("BR", "Brasil", "Brazil"),
                    countryCode = "BR"
                ),
                likesIds = mutableListOf(),
                comments = mutableListOf(),
                favoriteIdsUsers = mutableListOf(),
                userId = "user_2"
            ),

            Review(
                id = "review_3",
                title = "Não recomendo",
                rating = 1,
                review = "Problemas sérios de limpeza e barulho.",
                type = "Quarto",
                startDate = "2024-11-20",
                endDate = "2024-11-22",
                address = Address(
                    street = "Calle Florida",
                    number = "200",
                    city = City(3, "Buenos Aires"),
                    state = State("BA", "Buenos Aires", "Argentina"),
                    zip = "C1005",
                    country = Country("AR", "Argentina", "Argentina"),
                    countryCode = "AR"
                ),
                likesIds = mutableListOf("user_1"),
                comments = mutableListOf(
                    Comments(
                        userId = "user_3",
                        comment = "Minha experiência foi diferente."
                    )
                ),
                favoriteIdsUsers = mutableListOf(),
                userId = "user_6"
            )
        )



        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        storageService = mock<StorageService>()
        accountService = mock<AccountService>()

        runBlocking {
            whenever(accountService.currentUserId).thenReturn("user_1")
            whenever(accountService.currentUserName).thenReturn("Ana")

            whenever(storageService.getReviews()).thenReturn(listOfReviews)

            whenever(storageService.updateLikes("review_1", "user_1")).thenReturn(Unit)

            whenever(storageService.addFavorite("1", "1")).thenReturn(Unit)

            whenever(storageService.removeLike("review_1", "user_1")).thenReturn(Unit)
        }

        viewModel = FeedScreenViewModel(storageService, accountService)

    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun tearDown(){
        Dispatchers.resetMain()
    }

    @Test
    fun `Get initial reviews`() = runTest {
        viewModel.awaitLaunched()

        val state = viewModel.uiState.value
        assertEquals(
            listOf("Ótimo apartamento", "Experiência mediana", "Não recomendo"),
            state.reviews.map { it?.title }
        )
        assertEquals("user_1", state.userId)
    }

    @Test
    fun `blocking someone hides their reviews and comments already loaded`() = runTest {
        viewModel.awaitLaunched()
        val other = Review(id = "other", userId = "bia", comments = mutableListOf(Comments("carla", "Hi")))
        whenever(storageService.getReviews()).thenReturn(listOf(other))
        viewModel.getInitialReviews()
        viewModel.awaitLaunched()

        viewModel.hideBlocked(setOf("carla"))
        assertEquals(emptyList<Comments>(), viewModel.uiState.value.reviews.single()?.comments)

        whenever(storageService.getReviews()).thenReturn(emptyList())
        viewModel.hideBlocked(setOf("bia"))
        assertEquals(0, viewModel.uiState.value.reviews.size)
        // A list this short is loaded again
        viewModel.awaitLaunched()
        verify(storageService, times(3)).getReviews()
    }

    @Test
    fun `add comments`() = runTest {
        viewModel.awaitLaunched()
        viewModel.onCommentChange("test comment")

        viewModel.addNewComment("review_1", 0)
        viewModel.awaitLaunched()

        val comments = viewModel.uiState.value.reviews[0]?.comments
        assertEquals(2, comments?.size)
        assertEquals("test comment", comments?.last()?.comment)
        assertEquals("Ana", comments?.last()?.userName)
        assertEquals("", viewModel.uiState.value.comment)
        verify(storageService).comment("review_1", "user_1", "Ana", "test comment")
    }

    @Test
    fun `on show comment click`() = runTest {
        viewModel.awaitLaunched()
        viewModel.onShowCommentClick(0)
        assertEquals(true, viewModel.uiState.value.reviews[0]?.showComment)
    }

    @Test
    fun `like a review`() = runTest {
        viewModel.awaitLaunched()
        viewModel.likeReview("review_1", 0)
        viewModel.awaitLaunched()

        assertEquals(
            listOf("user_2", "user_3", "user_1"),
            viewModel.uiState.value.reviews[0]?.likesIds
        )
        verify(storageService).updateLikes("review_1", "user_1")
    }

    @Test
    fun `add reviews to favorites`() = runTest {
        viewModel.awaitLaunched()
        viewModel.addFavorite("review_1", 0)
        viewModel.awaitLaunched()

        assertEquals(true, viewModel.uiState.value.reviews[0]?.favoriteIds?.contains("user_1"))
        verify(storageService).addFavorite("review_1", "user_1")
    }

    @Test
    fun `remover a like from a review`() = runTest {
        viewModel.awaitLaunched()
        viewModel.likeReview("review_1", 0)
        viewModel.awaitLaunched()
        viewModel.unlikeReview("review_1", 0)
        viewModel.awaitLaunched()

        assertEquals(
            listOf("user_2", "user_3"),
            viewModel.uiState.value.reviews[0]?.likesIds
        )
        verify(storageService).removeLike("review_1", "user_1")
    }
}
