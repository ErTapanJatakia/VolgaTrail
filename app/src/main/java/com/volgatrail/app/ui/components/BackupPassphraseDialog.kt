package com.volgatrail.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.volgatrail.app.ui.localization.AppStrings.tr

@Composable
fun BackupPassphraseDialog(
    english: Boolean,
    isExport: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .imePadding(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isExport) {
                    tr(english, "Пароль для шифрования", "Encryption passphrase")
                } else {
                    tr(english, "Пароль резервной копии", "Backup passphrase")
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isExport) {
                        tr(
                            english,
                            "Файл шифруется локально (AES-256-GCM). Восстановление без этого пароля невозможно.",
                            "Backup is encrypted locally (AES-256-GCM). It cannot be restored without this passphrase."
                        )
                    } else {
                        tr(
                            english,
                            "Введите пароль, заданный при создании зашифрованной резервной копии.",
                            "Enter the passphrase used when creating the encrypted backup."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_passphrase_input"),
                    label = { Text(tr(english, "Пароль", "Passphrase")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isExport) ImeAction.Next else ImeAction.Done
                    )
                )
                if (isExport) {
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it; error = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backup_passphrase_confirm_input"),
                        label = { Text(tr(english, "Повторите пароль", "Confirm passphrase")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        )
                    )
                }
                error?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        passphrase.length < 6 -> error = tr(
                            english,
                            "Используйте пароль длиной не менее 6 символов",
                            "Use a passphrase of at least 6 characters"
                        )
                        isExport && passphrase != confirm -> error = tr(
                            english,
                            "Пароли не совпадают",
                            "Passphrases do not match"
                        )
                        else -> {
                            val chars = passphrase.toCharArray()
                            passphrase = ""
                            confirm = ""
                            onConfirm(chars)
                        }
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_passphrase_confirm_button")
            ) {
                Text(
                    if (isExport) tr(english, "Выбрать файл", "Choose file")
                    else tr(english, "Продолжить", "Continue")
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    passphrase = ""
                    confirm = ""
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr(english, "Отмена", "Cancel"))
            }
        }
    )
}
