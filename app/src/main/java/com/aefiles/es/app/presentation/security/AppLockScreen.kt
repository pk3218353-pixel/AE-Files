package com.aefiles.es.app.presentation.security

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.data.security.AppLockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppLockScreen(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    val canUseBiometrics = remember(biometricEnabled) {
        biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isBiometricAvailable(context)
    }

    val submitPin: () -> Unit = {
        if (!isVerifying && enteredPin.length >= AppLockRepository.MIN_PIN_LENGTH) {
            isVerifying = true
            errorMessage = null
            val candidate = enteredPin
            scope.launch {
                val ok = withContext(Dispatchers.Default) { onVerifyPin(candidate) }
                isVerifying = false
                if (ok) {
                    enteredPin = ""
                    onUnlocked()
                } else {
                    enteredPin = ""
                    errorMessage = "Incorrect PIN. Please try again."
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "AeFiles Locked",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Enter your PIN to unlock",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // PIN dots indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(24.dp)
            ) {
                val dotCount = maxOf(AppLockRepository.MIN_PIN_LENGTH, enteredPin.length)
                repeat(dotCount) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(if (filled) 14.dp else 12.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                when {
                    isVerifying -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    errorMessage != null -> Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    row.forEach { digit ->
                        KeypadCircleButton(
                            onClick = {
                                if (!isVerifying && enteredPin.length < AppLockRepository.MAX_PIN_LENGTH) {
                                    enteredPin += digit
                                    errorMessage = null
                                }
                            }
                        ) {
                            Text(
                                text = digit,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KeypadCircleButton(
                    onClick = {
                        if (enteredPin.isNotEmpty() && !isVerifying) {
                            enteredPin = enteredPin.dropLast(1)
                            errorMessage = null
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Backspace")
                }

                KeypadCircleButton(
                    onClick = {
                        if (!isVerifying && enteredPin.length < AppLockRepository.MAX_PIN_LENGTH) {
                            enteredPin += "0"
                            errorMessage = null
                        }
                    }
                ) {
                    Text(text = "0", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                }

                KeypadCircleButton(
                    isAccent = enteredPin.length >= AppLockRepository.MIN_PIN_LENGTH,
                    onClick = submitPin
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = "Unlock")
                }
            }

            if (canUseBiometrics) {
                Spacer(modifier = Modifier.height(20.dp))
                TextButton(
                    onClick = {
                        launchBiometricPrompt(
                            context = context,
                            onSuccess = onUnlocked,
                            onError = { msg -> errorMessage = msg }
                        )
                    }
                ) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock with Biometrics")
                }
            }
        }
    }
}

@Composable
private fun KeypadCircleButton(
    isAccent: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val bgColor = if (isAccent) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = if (isAccent) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(color = bgColor, contentColor = contentColor) {
            content()
        }
    }
}

@Composable
fun SetPinDialog(
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose a ${AppLockRepository.MIN_PIN_LENGTH}–${AppLockRepository.MAX_PIN_LENGTH} digit PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        if (input.length <= AppLockRepository.MAX_PIN_LENGTH && input.all { it in '0'..'9' }) {
                            pin = input
                            error = null
                        }
                    },
                    label = { Text("New PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { input ->
                        if (input.length <= AppLockRepository.MAX_PIN_LENGTH && input.all { it in '0'..'9' }) {
                            confirmPin = input
                            error = null
                        }
                    },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error!!,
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
                        !AppLockRepository.isValidPin(pin) -> {
                            error = "PIN must be ${AppLockRepository.MIN_PIN_LENGTH}–${AppLockRepository.MAX_PIN_LENGTH} digits."
                        }
                        pin != confirmPin -> {
                            error = "PINs do not match."
                        }
                        else -> onConfirm(pin)
                    }
                }
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun isBiometricAvailable(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val manager = context.getSystemService(BiometricManager::class.java) ?: return false
        manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    } else {
        true
    }
}

private fun launchBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val cancellationSignal = CancellationSignal()
    val prompt = BiometricPrompt.Builder(context)
        .setTitle("Unlock AeFiles")
        .setSubtitle("Verify your identity to access files")
        .setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> }
        .build()

    prompt.authenticate(
        cancellationSignal,
        context.mainExecutor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    onError(errString?.toString() ?: "Biometric authentication failed")
                }
            }
        }
    )
}
