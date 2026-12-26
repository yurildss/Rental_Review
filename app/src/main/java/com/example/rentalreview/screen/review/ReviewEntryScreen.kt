package com.example.rentalreview.screen.review

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.rentalreview.model.AIRBNB
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State
import com.example.rentalreview.screen.search.LocationFields
import com.example.rentalreview.ui.components.PrimaryButton
import com.example.rentalreview.ui.components.SelectField
import com.example.rentalreview.ui.theme.RentalReviewTheme
import com.example.rentalreview.ui.theme.star
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun ReviewEntryScreen(
    onSaved: () -> Unit = {},
    viewModel: ReviewScreenViewModel = hiltViewModel(),
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()

    ReviewEntryForm(
        heading = "Rate your stay",
        saveLabel = "Publish review",
        uiState = uiState,
        onSaved = { viewModel.onSave(onSaved) },
        startDate = startDate,
        endDate = endDate,
        updateExpandedOptions = viewModel::updateExpandedOptions,
        typeRental = viewModel::typeRental,
        openDialog = viewModel::openDialog,
        closeDialog = viewModel::closeDialog,
        onRatingChanged = viewModel::onRatingChanged,
        updateReview = viewModel::updateReview,
        onDateRangeSelected = viewModel::onDateRangeSelected,
        onTitleChanged = viewModel::onTitleChanged,
        onPlatformChanged = viewModel::onPlatformChanged,
        onListingUrlChanged = viewModel::onListingUrlChanged,
        onStreetChanged = viewModel::onStreetChanged,
        onNumberChanged = viewModel::onNumberChanged,
        onCountrySelected = viewModel::onCountryChanged,
        onCountryExpandedOptions = viewModel::onCountryExpandedOptions,
        onStateExpandedOptions = viewModel::onStateExpandedOptions,
        onCityExpandedOptions = viewModel::onCityExpandedOptions,
        onStateSelected = viewModel::onStateSelected,
        onCitySelected = viewModel::onCitySelected,
        onImageSelect = viewModel::onImageSelect
    )
}

/** Form shared by the new review and edit review screens. */
@Composable
fun ReviewEntryForm(
    uiState: ReviewScreenState,
    startDate: LocalDate?,
    endDate: LocalDate?,
    saveLabel: String,
    modifier: Modifier = Modifier,
    heading: String? = null,
    canSave: Boolean = true,
    onStreetChanged: (String) -> Unit = {},
    onNumberChanged: (String) -> Unit = {},
    onCountryExpandedOptions: () -> Unit = {},
    onStateExpandedOptions: () -> Unit = {},
    onCityExpandedOptions: () -> Unit = {},
    onCountrySelected: (Country) -> Unit = {},
    onStateSelected: (State) -> Unit = {},
    onCitySelected: (City) -> Unit = {},
    updateExpandedOptions: (Boolean) -> Unit = {},
    typeRental: (String) -> Unit = {},
    openDialog: () -> Unit = {},
    closeDialog: () -> Unit = {},
    onRatingChanged: (Int) -> Unit = {},
    updateReview: (String) -> Unit = {},
    onDateRangeSelected: (Long?, Long?) -> Unit = { _, _ -> },
    onSaved: () -> Unit = {},
    onTitleChanged: (String) -> Unit = {},
    onPlatformChanged: (String) -> Unit = {},
    onListingUrlChanged: (String) -> Unit = {},
    onImageSelect: (List<Uri>) -> Unit = {}
){
    val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

    Box(
        modifier.fillMaxSize().imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 640.dp)
                .padding(16.dp)
                .testTag("reviewEntryScreen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            heading?.let { Text(it, style = MaterialTheme.typography.headlineMedium) }

            FormSection("Your review") {
                RatingInput(uiState.rating, onRatingChanged)
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChanged,
                    label = { Text("Title") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = sentences,
                    modifier = Modifier.fillMaxWidth().testTag("titleEntry")
                )
                OutlinedTextField(
                    value = uiState.review,
                    onValueChange = updateReview,
                    label = { Text(if (uiState.isAirbnb) "How was your stay?" else "What was it like to live there?") },
                    minLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = sentences,
                    modifier = Modifier.fillMaxWidth().testTag("reviewEntry")
                )
            }

            FormSection("Photos") {
                PropertyImageSelect(
                    imageGallery = uiState.imageGallery,
                    onImageSelected = onImageSelect,
                    onRemoveImage = { removed ->
                        onImageSelect(uiState.imageGallery.filterIndexed { index, _ -> index != removed })
                    }
                )
            }

            FormSection("Property") {
                PlatformSelector(uiState.platform, onPlatformChanged)
                SelectField(
                    label = "Property type",
                    options = uiState.options.filter { it.isNotBlank() },
                    selectedText = uiState.type,
                    optionText = { it },
                    expanded = uiState.expandedOptions,
                    onExpandedChange = updateExpandedOptions,
                    onSelected = typeRental,
                    testTag = "propertyType"
                )
                LocationFields(
                    countries = uiState.listOfCountries,
                    states = uiState.listOfStates,
                    cities = uiState.listOfCities,
                    country = uiState.selectedCountryItem,
                    state = uiState.selectedStateItem,
                    city = uiState.selectedCityItem,
                    countryExpanded = uiState.expandedCountryOptions,
                    stateExpanded = uiState.expandedStateOptions,
                    cityExpanded = uiState.expandedCityOptions,
                    onCountryExpanded = onCountryExpandedOptions,
                    onStateExpanded = onStateExpandedOptions,
                    onCityExpanded = onCityExpandedOptions,
                    onCountrySelected = onCountrySelected,
                    onStateSelected = onStateSelected,
                    onCitySelected = onCitySelected
                )
                if (uiState.isAirbnb) ListingField(uiState, onListingUrlChanged)
                else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.street,
                        onValueChange = onStreetChanged,
                        label = { Text("Street") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.weight(2f).testTag("streetEntry")
                    )
                    OutlinedTextField(
                        value = uiState.number,
                        onValueChange = onNumberChanged,
                        label = { Text("Number") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).testTag("numberEntry")
                    )
                }
            }

            FormSection("Rental period") {
                DateRangeSelector(
                    openDialog = uiState.openDialog,
                    onOpenDialog = openDialog,
                    onDismiss = closeDialog,
                    startDate = startDate,
                    endDate = endDate,
                    onDateRangeSelected = onDateRangeSelected
                )
            }

            PrimaryButton(
                saveLabel,
                onClick = onSaved,
                enabled = canSave,
                loading = uiState.buttonClick,
                modifier = Modifier.testTag("saveReview")
            )
        }
    }
}

@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlatformSelector(platform: String, onPlatformChanged: (String) -> Unit) {
    val options = listOf("" to "Regular rental", AIRBNB to "Airbnb stay")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = platform == value,
                onClick = { onPlatformChanged(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size)
            ) { Text(label) }
        }
    }
}

@Composable
private fun ListingField(uiState: ReviewScreenState, onListingUrlChanged: (String) -> Unit) {
    val valid = uiState.isListingValid()
    OutlinedTextField(
        value = uiState.listingUrl,
        onValueChange = onListingUrlChanged,
        label = { Text("Listing link (optional)") },
        supportingText = {
            Text(
                if (valid) "The exact address is not shown, to protect the host. RentalReview is not affiliated with Airbnb."
                else "Paste the link of an Airbnb listing"
            )
        },
        isError = !valid,
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth().testTag("listingEntry")
    )
}

@Composable
private fun RatingInput(rating: Int, onRatingChanged: (Int) -> Unit) {
    Row {
        for (i in 1..5) {
            IconButton(onClick = { onRatingChanged(i) }, modifier = Modifier.testTag(i.toString())) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "Rate $i out of 5",
                    modifier = Modifier.size(36.dp),
                    tint = if (i <= rating) MaterialTheme.colorScheme.star
                    else MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
fun DateRangeSelector(
    openDialog: Boolean = false,
    onOpenDialog: () -> Unit = {},
    onDismiss: () -> Unit = {},
    startDate: LocalDate? = null,
    endDate: LocalDate? = null,
    onDateRangeSelected: (Long?, Long?) -> Unit = { _, _ -> }
) {
    val formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
    // The ViewModels use these defaults to mean "not chosen yet"
    val chosen = startDate != null && endDate != null &&
            !(startDate == LocalDate.now() && endDate == LocalDate.of(2025, 12, 31))

    OutlinedButton(
        onClick = onOpenDialog,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("dateRangeSelector")
    ) {
        Icon(Icons.Default.DateRange, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
            if (chosen) "${startDate?.format(formatter)} – ${endDate?.format(formatter)}"
            else "Select dates"
        )
    }

    if (openDialog) {
        DateRangePickerModal(onDateRangeSelected = onDateRangeSelected, onDismiss = onDismiss)
    }
}

/** The picker returns midnight in UTC, but the ViewModels read the date in the device time zone. */
private fun Long.utcToLocalMidnight(): Long =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerModal(
    onDateRangeSelected: (Long?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDateRangePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val start = state.selectedStartDateMillis
                    val end = state.selectedEndDateMillis
                    if (start != null && end != null) {
                        onDateRangeSelected(start.utcToLocalMidnight(), end.utcToLocalMidnight())
                    }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text("Rental period", modifier = Modifier.padding(start = 24.dp, top = 16.dp))
            },
            showModeToggle = false,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun PropertyImageSelect(
    imageGallery: List<Uri>,
    onImageSelected: (List<Uri>) -> Unit,
    onRemoveImage: (index: Int) -> Unit = {}
){
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        // Empty means the picker was dismissed
        if (uris.isNotEmpty()) onImageSelected(uris)
    }

    if (imageGallery.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(imageGallery) { index, imageUri ->
                Box {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Photo ${index + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(140.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    FilledTonalIconButton(
                        onClick = { onRemoveImage(index) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Remove photo ${index + 1}")
                    }
                }
            }
        }
    }
    OutlinedButton(
        onClick = {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (imageGallery.isEmpty()) "Add photos" else "Replace photos")
    }
}

@Preview
@Composable
fun ReviewEntryScreenPreview(){
    RentalReviewTheme(darkTheme = false) {
        Surface { ReviewEntryForm(ReviewScreenState(rating = 3), null, null, "Publish review") }
    }
}

@Preview
@Composable
fun ReviewEntryDarkScreenPreview(){
    RentalReviewTheme(darkTheme = true) {
        Surface { ReviewEntryForm(ReviewScreenState(rating = 3), null, null, "Publish review") }
    }
}
