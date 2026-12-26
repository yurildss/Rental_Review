package com.example.rentalreview.screen.perfil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onMyReviewsClick: () -> Unit,
    onMyFavoritesClick: () -> Unit,
    navAfterLogOut: () -> Unit
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProfileMenu(
        userName = uiState.displayName,
        email = uiState.email,
        onLogOut = { viewModel.signOut(navAfterLogOut) },
        onMyReviewsClick = onMyReviewsClick,
        onFavorites = onMyFavoritesClick
    )
}

@Composable
fun ProfileMenu(
    userName: String,
    email: String,
    onLogOut: () -> Unit,
    onMyReviewsClick: () -> Unit,
    onFavorites: () -> Unit
){
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                Modifier
                    .size(88.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    userName.trim().take(1).uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                userName,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MenuCard(Modifier.padding(top = 24.dp)) {
                MenuItem("My reviews", Icons.AutoMirrored.Filled.List, onMyReviewsClick, Modifier.testTag("myReviewsTag"))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuItem("Favorites", Icons.Default.Favorite, onFavorites)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuItem("Settings", Icons.Default.Settings, onClick = null, supportingText = "Coming soon")
            }
            MenuCard(Modifier.padding(top = 12.dp)) {
                MenuItem("Log out", Icons.AutoMirrored.Filled.ExitToApp, onLogOut)
            }
            LocationDataCredit(Modifier.padding(top = 24.dp))
        }
    }
}

/** Notice required by the license of the files in `assets/locations`. */
@Composable
private fun LocationDataCredit(modifier: Modifier = Modifier) {
    val linkStyle = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    Text(
        buildAnnotatedString {
            append("Contains information from ")
            withLink(LinkAnnotation.Url("https://github.com/dr5hn/countries-states-cities-database", linkStyle)) {
                append("Countries States Cities Database")
            }
            append(", which is made available here under the ")
            withLink(LinkAnnotation.Url("https://opendatacommons.org/licenses/odbl/1-0/", linkStyle)) {
                append("Open Database License (ODbL)")
            }
            append(".")
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun MenuCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) { content() }
}

@Composable
private fun MenuItem(
    text: String,
    icon: ImageVector,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    supportingText: String? = null
) {
    ListItem(
        headlineContent = { Text(text) },
        supportingContent = supportingText?.let { { Text(it) } },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = {
            if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier
            .alpha(if (onClick == null) 0.6f else 1f)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
    )
}

@Composable
@Preview
fun PerfilScreenPreview(){
    RentalReviewTheme(darkTheme = false) {
        Surface { ProfileMenu("Maria Silva", "maria@example.com", {}, {}, {}) }
    }
}

@Composable
@Preview
fun PerfilBlackScreenPreview(){
    RentalReviewTheme(darkTheme = true) {
        Surface { ProfileMenu("Maria Silva", "maria@example.com", {}, {}, {}) }
    }
}
