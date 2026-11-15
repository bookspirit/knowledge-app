package io.github.bookspirit.knowledge.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.bookspirit.knowledge.R

@Composable
fun LoginRequiredDialog(
    message: String,
    onDismiss: () -> Unit,
    onLogin: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.login_required)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onLogin) {
                Text(stringResource(R.string.login_required_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
