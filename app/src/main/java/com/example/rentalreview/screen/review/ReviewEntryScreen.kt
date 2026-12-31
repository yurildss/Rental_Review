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
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.rentalreview.R
import com.example.rentalreview.model.AIRBNB
import com.example.rentalreview.model.City
import com.example.rentalreview.model.Country
import com.example.rentalreview.model.State
import com.example.rentalreview.screen.search.LocationFields
import com.example.rentalreview.ui.components.PrimaryButton
import com.example.rentalreview.ui.components.SelectField
import com.example.rentalreview.ui.components.propertyTypeLabel
import com.example.rentalreview.ui.theme.RentalReviewTheme
import com.example.rentalreview.ui.theme.star
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun ReviewEntryScreen(
    onSaved: () -> Unit = {},
    viewModel: ReviewScreenViewModel = hiltViewModel(),
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val startDate by viewModel.startDate.collectAsStateWithLifecycle()
    val endDate by viewModel.endDate.collectAsStateWithLifecycle()

    ReviewEntryForm(
        heading = stringResource(R.string.rate_your_stay),
        saveLabel = stringResource(R.string.publish_review),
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
        onImageSelect = viewModel::onImageSelect,
        onOpenToVisitorsChanged = viewModel::onOpenToVisitorsChanged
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
    onImageSelect: (List<Uri>) -> Unit = {},
    onOpenToVisitorsChanged: (Boolean) -> Unit = {}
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

            FormSection(stringResource(R.string.your_review)) {
                RatingInput(uiState.rating, onRatingChanged)
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChanged,
                    label = { Text(stringResource(R.string.title_label)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = sentences,
                    modifier = Modifier.fillMaxWidth().testTag("titleEntry")
                )
                OutlinedTextField(
                    value = uiState.review,
                    onValueChange = updateReview,
                    label = { Text(if (uiState.isAirbnb) stringResource(R.string.airbnb_review_label) else stringResource(R.string.rental_review_label)) },
                    minLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = sentences,
                    modifier = Modifier.fillMaxWidth().testTag("reviewEntry")
                )
            }

            FormSection(stringResource(R.string.photos)) {
                PropertyImageSelect(
                    imageGallery = uiState.imageGallery,
                    onImageSelected = onImageSelect,
                    onRemoveImage = { removed ->
                        onImageSelect(uiState.imageGallery.filterIndexed { index, _ -> index != removed })
                    }
                )
            }

            FormSection(stringResource(R.string.property)) {
                PlatformSelector(uiState.platform, onPlatformChanged)
                val types = uiState.options.filter { it.isNotBlank() }.associateWith { propertyTypeLabel(it) }
                SelectField(
                    label = stringResource(R.string.property_type),
                    options = types.keys.toList(),
                    selectedText = propertyTypeLabel(uiState.type),
                    optionText = types::getValue,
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
                        label = { Text(stringResource(R.string.street)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.weight(2f).testTag("streetEntry")
                    )
                    OutlinedTextField(
                        value = uiState.number,
                        onValueChange = onNumberChanged,
                        label = { Text(stringResource(R.string.number)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).testTag("numberEntry")
                    )
                }
            }

            FormSection(stringResource(R.string.rental_period)) {
                DateRangeSelector(
                    openDialog = uiState.openDialog,
                    onOpenDialog = openDialog,
                    onDismiss = closeDialog,
                    startDate = startDate,
                    endDate = endDate,
                    onDateRangeSelected = onDateRangeSelected
                )
            }

            FormSection(stringResource(R.string.who_can_read)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(uiState.openToVisitors, role = Role.Switch, onValueChange = onOpenToVisitorsChanged)
                        .testTag("openToVisitors"),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.open_to_visitors))
                        Text(
                            stringResource(R.string.open_to_visitors_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(uiState.openToVisitors, onCheckedChange = null)
                }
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
    val options = listOf("" to stringResource(R.string.regular_rental), AIRBNB to stringResource(R.string.airbnb_stay))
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
        label = { Text(stringResource(R.string.listing_link)) },
        supportingText = {
            Text(
                if (valid) stringResource(R.string.listing_explanation)
                else stringResource(R.string.listing_hint)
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
                    contentDescription = stringResource(R.string.rate_out_of, i),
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
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    // The ViewModels use these defaults to mean "not chosen yet"
    val chosen = startDate != null && endDate != null &&
            !(startDate == LocalDate.now() && endDate == LocalDate.of(2025, 12, 31))

    val focusManager = LocalFocusManager.current
    OutlinedButton(
        onClick = {
            // Or the keyboard would come back after the calendar, over the publish button
            focusManager.clearFocus()
            onOpenDialog()
        },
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
            else stringResource(R.string.select_dates)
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
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(stringResource(R.string.rental_period), modifier = Modifier.padding(start = 24.dp, top = 16.dp))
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
                        contentDescription = stringResource(R.string.photo_number, index + 1),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(140.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    FilledTonalIconButton(
                        onClick = { onRemoveImage(index) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.remove_photo, index + 1))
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
        Text(if (imageGallery.isEmpty()) stringResource(R.string.add_photos) else stringResource(R.string.replace_photos))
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
