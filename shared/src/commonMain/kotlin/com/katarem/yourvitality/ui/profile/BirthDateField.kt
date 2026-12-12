package com.katarem.yourvitality.ui.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_calendar
import com.katarem.yourvitality.resources.profile_birth_date_format
import com.katarem.yourvitality.resources.profile_birth_date_label
import com.katarem.yourvitality.resources.profile_birth_date_pick
import com.katarem.yourvitality.resources.profile_date_picker_cancel
import com.katarem.yourvitality.resources.profile_date_picker_confirm
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** ISO text field (robust to type and to test) plus a Material 3 date picker for comfortable selection. */
@Composable
internal fun BirthDateField(
    value: String,
    error: ProfileFieldError?,
    picker: BirthDatePickerUiState?,
    onEvent: (ProfileEvent) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onEvent(ProfileEvent.BirthDateChanged(it)) },
        label = { Text(stringResource(Res.string.profile_birth_date_label)) },
        supportingText = { Text(stringResource(error?.let(::errorMessage) ?: Res.string.profile_birth_date_format)) },
        isError = error != null,
        singleLine = true,
        // Ascii instead of Number: some numeric keyboards have no '-' key, needed for the ISO format.
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
        trailingIcon = {
            IconButton(
                onClick = { onEvent(ProfileEvent.BirthDatePickerOpened) },
                modifier = Modifier.testTag(ProfileTags.BIRTH_DATE_PICKER_BUTTON),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_calendar),
                    contentDescription = stringResource(Res.string.profile_birth_date_pick),
                )
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(ProfileTags.BIRTH_DATE),
    )
    if (picker != null) {
        BirthDatePickerDialog(
            picker = picker,
            onDatePicked = { onEvent(ProfileEvent.BirthDatePicked(it)) },
            onDismiss = { onEvent(ProfileEvent.BirthDatePickerDismissed) },
        )
    }
}

/** Opens in text input mode (typing a birth date is faster than scrolling decades) and never allows future dates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDatePickerDialog(
    picker: BirthDatePickerUiState,
    onDatePicked: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectableDates =
        remember(picker.maxSelectableDateMillis, picker.maxSelectableYear) {
            UpToDateSelectableDates(picker.maxSelectableDateMillis, picker.maxSelectableYear)
        }
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = picker.initialSelectedDateMillis,
            initialDisplayMode = DisplayMode.Input,
            selectableDates = selectableDates,
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { pickerState.selectedDateMillis?.let(onDatePicked) },
                enabled = pickerState.selectedDateMillis != null,
            ) {
                Text(stringResource(Res.string.profile_date_picker_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.profile_date_picker_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

/** Allows any day up to [maxDateMillis] (UTC midnight), both values supplied by the ViewModel. */
@OptIn(ExperimentalMaterial3Api::class)
private class UpToDateSelectableDates(
    private val maxDateMillis: Long,
    private val maxYear: Int,
) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= maxDateMillis

    override fun isSelectableYear(year: Int): Boolean = year <= maxYear
}
