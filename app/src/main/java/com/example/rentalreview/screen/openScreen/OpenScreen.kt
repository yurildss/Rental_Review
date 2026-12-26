package com.example.rentalreview.screen.openScreen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.rentalreview.R
import com.example.rentalreview.ui.components.PrimaryButton
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun OpenScree(
    onGetStarted: () -> Unit = {}
){
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            if (maxWidth > maxHeight) {
                Row(
                    Modifier.widthIn(max = 960.dp).padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HouseImage(Modifier.weight(1f))
                    Welcome(onGetStarted, Modifier.weight(1f).verticalScroll(rememberScrollState()))
                }
            } else {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(32.dp)
                ) {
                    HouseImage(Modifier.widthIn(max = 420.dp).fillMaxWidth())
                    Welcome(onGetStarted, Modifier.widthIn(max = 440.dp))
                }
            }
        }
    }
}

@Composable
private fun HouseImage(modifier: Modifier) {
    Image(
        painter = painterResource(id = R.drawable.chatgpt_image_12_de_mai__de_2025__21_11_19),
        contentDescription = null,
        modifier = modifier.aspectRatio(1f)
    )
}

@Composable
private fun Welcome(onGetStarted: () -> Unit, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.welcome),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp, bottom = 32.dp)
        )
        PrimaryButton(
            stringResource(R.string.get_started),
            onClick = onGetStarted,
            modifier = Modifier.testTag("getStartedButton")
        )
    }
}

@Composable
@Preview
fun OpenScreenPreview(){
    RentalReviewTheme(darkTheme = false) { OpenScree() }
}

@Composable
@Preview
fun OpenScreenDarkPreview(){
    RentalReviewTheme(darkTheme = true) { OpenScree() }
}
