package com.katarem.yourvitality.ui.profile

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.ic_calendar
import com.katarem.yourvitality.resources.profile_birth_date_format
import com.katarem.yourvitality.resources.profile_birth_date_label
import com.katarem.yourvitality.resources.profile_birth_date_pick
import com.katarem.yourvitality.resources.profile_date_picker_cancel
import com.katarem.yourvitality.resources.profile_date_picker_confirm
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeInsets = WindowInsets.ime
    val density = LocalDensity.current
    var openRequested by remember { mutableStateOf(false) }
    if (openRequested) {
        // Show the dialog only once the field's keyboard has finished closing: a dialog laid out while the keyboard
        // is still animating away gets re-positioned and visibly jumps.
        LaunchedEffect(Unit) {
            withTimeoutOrNull(KEYBOARD_HIDE_TIMEOUT) {
                snapshotFlow { imeInsets.getBottom(density) }.first { it == 0 }
            }
            onEvent(ProfileEvent.BirthDatePickerOpened)
            openRequested = false
        }
    }
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { onEvent(ProfileEvent.BirthDateChanged(it)) },
            label = { Text(stringResource(Res.string.profile_birth_date_label)) },
            supportingText = {
                Text(stringResource(error?.let(::errorMessage) ?: Res.string.profile_birth_date_format))
            },
            isError = error != null,
            singleLine = true,
            // Ascii instead of Number: some numeric keyboards have no '-' key, needed for the ISO format.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f).testTag(ProfileTags.BIRTH_DATE),
        )
        // Outside the text field on purpose: as a trailing icon, the tap also focused the field and opened its
        // keyboard.
        IconButton(
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                openRequested = true
            },
            modifier = Modifier.padding(top = PickerButtonTopPadding).testTag(ProfileTags.BIRTH_DATE_PICKER_BUTTON),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_calendar),
                contentDescription = stringResource(Res.string.profile_birth_date_pick),
            )
        }
    }
    if (picker != null) {
        BirthDatePickerDialog(
            picker = picker,
            onDatePicked = { onEvent(ProfileEvent.BirthDatePicked(it)) },
            onDismiss = { onEvent(ProfileEvent.BirthDatePickerDismissed) },
        )
    }
}

/** Centres the 48 dp button on the 56 dp field, which sits 8 dp below the top to leave room for its label. */
private val PickerButtonTopPadding = 12.dp

/** Upper bound to wait for the keyboard to close, so the dialog still opens if the insets never report it gone. */
private const val KEYBOARD_HIDE_TIMEOUT = 600L

/**
 * Calendar only, never allows future dates. There is no text input mode on purpose: a text field inside the dialog
 * brings up its own keyboard, and the dialog jumps every time that keyboard shows or hides. Typing stays available
 * in the ISO field; the year can be picked quickly from the month/year header.
 */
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
            initialDisplayMode = DisplayMode.Picker,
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
        DatePicker(
            state = pickerState,
            showModeToggle = false,
            modifier = Modifier.testTag(ProfileTags.BIRTH_DATE_PICKER),
        )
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
