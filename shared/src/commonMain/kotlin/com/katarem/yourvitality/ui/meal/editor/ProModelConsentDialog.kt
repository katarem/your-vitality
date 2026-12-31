package com.katarem.yourvitality.ui.meal.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.katarem.yourvitality.domain.food.pro.ProFoodModelSpec
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.meal_pro_consent_accept
import com.katarem.yourvitality.resources.meal_pro_consent_later
import com.katarem.yourvitality.resources.meal_pro_consent_message
import com.katarem.yourvitality.resources.meal_pro_consent_title
import com.katarem.yourvitality.resources.meal_pro_download_failed
import com.katarem.yourvitality.resources.meal_pro_downloading
import com.katarem.yourvitality.ui.meal.MealTags
import org.jetbrains.compose.resources.stringResource

/**
 * Asks before the Pro model is downloaded, shows the progress of the download and offers to try again after a failure.
 * Nothing is downloaded unless the user accepts. The dialog cannot be dismissed while the download runs.
 */
@Composable
fun ProModelConsentDialog(
    consent: ProModelConsentUiState,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    when (consent) {
        ProModelConsentUiState.Hidden -> {}

        ProModelConsentUiState.Asking -> {
            ConsentDialog(
                message = stringResource(Res.string.meal_pro_consent_message),
                onEvent = onEvent,
            )
        }

        ProModelConsentUiState.Failed -> {
            ConsentDialog(
                message = stringResource(Res.string.meal_pro_download_failed),
                onEvent = onEvent,
            )
        }

        is ProModelConsentUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(Res.string.meal_pro_consent_title)) },
                text = {
                    Column(modifier = Modifier.testTag(MealTags.PRO_DOWNLOADING)) {
                        Text(stringResource(Res.string.meal_pro_downloading))
                        LinearProgressIndicator(
                            progress = { downloadFraction(consent.downloadedBytes) },
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        )
                    }
                },
                confirmButton = {},
                modifier = Modifier.testTag(MealTags.PRO_CONSENT_DIALOG),
            )
        }
    }
}

@Composable
private fun ConsentDialog(
    message: String,
    onEvent: (MealEntryEditorEvent) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onEvent(MealEntryEditorEvent.ProModelDownloadDismissed) },
        title = { Text(stringResource(Res.string.meal_pro_consent_title)) },
        text = { Text(message, color = MaterialTheme.colorScheme.onSurface) },
        confirmButton = {
            TextButton(
                onClick = { onEvent(MealEntryEditorEvent.ProModelDownloadAccepted) },
                modifier = Modifier.testTag(MealTags.PRO_CONSENT_ACCEPT),
            ) {
                Text(stringResource(Res.string.meal_pro_consent_accept))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onEvent(MealEntryEditorEvent.ProModelDownloadDismissed) },
                modifier = Modifier.testTag(MealTags.PRO_CONSENT_LATER),
            ) {
                Text(stringResource(Res.string.meal_pro_consent_later))
            }
        },
        modifier = Modifier.testTag(MealTags.PRO_CONSENT_DIALOG),
    )
}

/** How much of the model has arrived, from 0 to 1. */
private fun downloadFraction(downloadedBytes: Long): Float =
    (downloadedBytes.toFloat() / ProFoodModelSpec.SIZE_BYTES).coerceIn(0f, 1f)
