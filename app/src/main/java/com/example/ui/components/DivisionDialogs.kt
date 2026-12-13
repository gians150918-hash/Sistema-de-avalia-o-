package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BgCard
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted

@Composable
fun NewDivisionDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var divisionName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = "NOVA DIVISÃO OPERACIONAL",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            TacticalTextField(
                label = "NOME DA DIVISÃO",
                value = divisionName,
                onValueChange = { divisionName = it },
                placeholder = "Ex.: OP ÁGUIA, GARRA, BOPE",
                testTag = "new_division_name_input",
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (divisionName.trim().length >= 2) {
                        onConfirm(divisionName)
                    }
                },
            ) {
                Text("CRIAR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}

@Composable
fun DeleteDivisionConfirmDialog(
    divisionName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = "EXCLUIR DIVISÃO",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            Text(
                text = "Deseja excluir a divisão \"$divisionName\"? As avaliações já registradas no histórico serão mantidas.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("EXCLUIR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}

@Composable
fun AdminUnlockDialog(
    onDismiss: () -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    subtitle: String = "Digite o PIN tático do administrador para continuar.",
) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = {
            Text(
                text = "DESBLOQUEAR ADMIN",
                style = MaterialTheme.typography.titleLarge,
                color = TextMain,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                TacticalTextField(
                    label = "PIN TÁTICO",
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    placeholder = "Digite o PIN",
                    visualTransformation = PasswordVisualTransformation(),
                    testTag = "unlock_pin_dialog_input",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onUnlockAdmin(pinInput)) {
                        onDismiss()
                    }
                },
            ) {
                Text("DESBLOQUEAR", color = RedPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = TextMuted)
            }
        },
    )
}
