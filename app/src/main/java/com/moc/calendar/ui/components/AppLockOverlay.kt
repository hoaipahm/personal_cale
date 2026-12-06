package com.moc.calendar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.core.security.AppLockHelper
import com.moc.calendar.ui.theme.LocalMocColors

@Composable
fun AppLockOverlay(
    expectedPinHash: String,
    useBiometric: Boolean,
    reduceMotion: Boolean,
    onUnlocked: () -> Unit
) {
    val colors = LocalMocColors.current
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    val bioTitle = stringResource(R.string.lock_title)
    val bioCancel = stringResource(R.string.btn_back)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.appBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        BrutalistCard(
            containerColor = colors.sheetPaper,
            shadowColor = colors.ink,
            shadowOffset = 6.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.redOrangeInk, modifier = Modifier.size(40.dp))
                Text(
                    text = stringResource(R.string.lock_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                RubberStampBadge(text = "SEALED ARCHIVE", stampColor = colors.redOrangeInk)

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter(Char::isDigit).take(8)
                        wrongPin = false
                    },
                    label = { Text(stringResource(R.string.lock_enter_pin)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.ink,
                        unfocusedBorderColor = colors.ink,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (wrongPin) {
                    Text(
                        text = stringResource(R.string.lock_wrong_pin),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.redOrangeInk
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrutalistButton(
                        text = stringResource(R.string.lock_unlock),
                        onClick = {
                            if (AppLockHelper.verifyPin(pinInput, expectedPinHash)) {
                                onUnlocked()
                            } else {
                                wrongPin = true
                            }
                        },
                        containerColor = colors.mustard,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f)
                    )
                    if (useBiometric && AppLockHelper.isBiometricAvailable(context)) {
                        BrutalistButton(
                            text = stringResource(R.string.lock_biometric),
                            onClick = {
                                AppLockHelper.promptBiometric(
                                    context = context,
                                    title = bioTitle,
                                    negativeButtonText = bioCancel,
                                    onSuccess = onUnlocked,
                                    onFailure = {}
                                )
                            },
                            containerColor = colors.mossTeal,
                            reduceMotion = reduceMotion,
                            leadingIcon = { Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = colors.ink) }
                        )
                    }
                }
            }
        }
    }
}
