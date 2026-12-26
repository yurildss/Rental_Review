package com.example.rentalreview.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.rentalreview.Screens
import com.example.rentalreview.screen.favorites.FavoritesScreen
import com.example.rentalreview.screen.home.FeedScreen
import com.example.rentalreview.screen.login.LoginScreen
import com.example.rentalreview.screen.myReviews.MyReviewsScreen
import com.example.rentalreview.screen.myReviews.ReviewEditEntryScreen
import com.example.rentalreview.screen.openScreen.OpenScree
import com.example.rentalreview.screen.perfil.ProfileScreen
import com.example.rentalreview.screen.review.OpenReviewScreen
import com.example.rentalreview.screen.review.ReviewEntryScreen
import com.example.rentalreview.screen.settings.SettingsScreen
import com.example.rentalreview.screen.signUp.SignUpScreen
import com.example.rentalreview.ui.components.AppSnackbarHost


@Composable
fun RentalReviewApp(
    navController: NavHostController = rememberNavController(),
    viewModel: StartViewModel = hiltViewModel()
) {

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = viewModel.startDestination.name
        ){
            composable(route = Screens.OPEN_SCREEN.name){
                OpenScree(
                    onGetStarted = {
                        navController.navigate(Screens.LOGIN_SCREEN.name)
                    }
                )
            }

            composable(route = Screens.LOGIN_SCREEN.name){
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigateAndClearBackStack(Screens.FEED_SCREEN.name)
                    },
                    onSignUpClick = {
                        navController.navigate(Screens.SIGN_UP_SCREEN.name)
                    }
                )
            }

            composable(route = Screens.SIGN_UP_SCREEN.name){
                SignUpScreen(
                    onSignUpSuccess = {
                        // Sign up is only opened from login
                        navController.popBackStack(Screens.LOGIN_SCREEN.name, inclusive = false)
                    },
                    onLoginClick = {
                        // Sign up is only opened from login
                        navController.popBackStack(Screens.LOGIN_SCREEN.name, inclusive = false)
                    }
                )
            }

            composable(route = Screens.FEED_SCREEN.name){
                FeedScreen(
                    onSave = {
                        navController.navigate(Screens.FEED_SCREEN.name) {
                            popUpTo(Screens.FEED_SCREEN.name) {
                                inclusive = true
                            }
                        }
                    },
                    onMyReviewsClick = {
                        navController.navigate(Screens.MY_REVIEWS_SCREEN.name)
                    },
                    onMyFavoritesClick = {
                        navController.navigate(Screens.FAVORITES_SCREEN.name)
                    },
                    onSettingsClick = {
                        navController.navigate(Screens.SETTINGS_SCREEN.name)
                    },
                    onReviewClick = {
                        navController.navigate("${Screens.REVIEW_DETAIL_SCREEN.name}/$it")
                    },
                    navAfterLogOut = {
                        navController.navigateAndClearBackStack(Screens.LOGIN_SCREEN.name)
                    }
                )
            }

            composable(route = Screens.PROFILE_SCREEN.name){
                ProfileScreen(
                    onMyReviewsClick = {
                        navController.navigate(Screens.MY_REVIEWS_SCREEN.name)
                    },
                    onMyFavoritesClick = {
                        navController.navigate(Screens.FAVORITES_SCREEN.name)
                    },
                    onSettingsClick = {
                        navController.navigate(Screens.SETTINGS_SCREEN.name)
                    },
                    navAfterLogOut = {
                        navController.navigateAndClearBackStack(Screens.LOGIN_SCREEN.name)
                    }
                )
            }

            composable(route = Screens.SETTINGS_SCREEN.name){ entry ->
                SettingsScreen(
                    onBackClick = { navController.close(entry) },
                    onAccountDeleted = {
                        navController.navigateAndClearBackStack(Screens.LOGIN_SCREEN.name)
                    }
                )
            }

            composable(route = Screens.REVIEW_ENTRY_SCREEN.name){
                ReviewEntryScreen()
            }

            composable(route = "${Screens.EDIT_REVIEW_SCREEN.name}/{reviewId}",
                arguments = listOf(navArgument("reviewId"){type = NavType.StringType})
            ) { entry ->
                ReviewEditEntryScreen(
                    onSaved = {
                        navController.close(entry)
                    },
                    onBackClick = { navController.close(entry) }
                )
            }

            composable(route = Screens.FAVORITES_SCREEN.name){ entry ->
                FavoritesScreen(
                    onReviewClick = {
                        navController.navigate("${Screens.REVIEW_DETAIL_SCREEN.name}/$it")
                    },
                    onBackClick = { navController.close(entry) }
                )
            }

            composable(route = Screens.MY_REVIEWS_SCREEN.name){ entry ->
                MyReviewsScreen(
                    onEditReviewClick = {
                        navController.navigate("${Screens.EDIT_REVIEW_SCREEN.name}/$it")
                    },
                    onReviewClick = {
                        navController.navigate("${Screens.REVIEW_DETAIL_SCREEN.name}/$it")
                    },
                    onBackClick = {
                        navController.close(entry)
                    }
                )
            }

            composable(route = "${Screens.REVIEW_DETAIL_SCREEN.name}/{idReview}",
                arguments = listOf(navArgument("idReview"){type = NavType.StringType})
            ) { entry ->
                OpenReviewScreen(
                    onBackClick = { navController.close(entry) }
                )
            }
        }

        // Above the bottom bar and the keyboard
        AppSnackbarHost(
            Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 80.dp)
        )
    }
}

/**
 * For login and logout: [route] becomes the only screen, so Back leaves the app. Pops the whole
 * graph because the bottom of the stack may be the welcome screen, login or the feed.
 */
internal fun NavController.navigateAndClearBackStack(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/**
 * Goes back from the screen in [entry]. A plain popBackStack() closes whatever is on top, so a second
 * tap while the screen was still going away also closed the feed, leaving the app empty.
 */
internal fun NavController.close(entry: NavBackStackEntry) {
    if (currentBackStackEntry?.id == entry.id) popBackStack()
}
