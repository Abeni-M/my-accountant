package com.mobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.data.SettingsRepository
import com.mobile.ui.components.FintechPrimaryButton
import com.mobile.ui.components.MyAccountantLogo
import com.mobile.ui.theme.LocalEthiopianColors

private enum class AuthMode { SIGN_IN, SIGN_UP, FORGOT_PASSWORD }

@Composable
fun AuthScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalEthiopianColors.current
    val hasRegistered by SettingsRepository.hasRegisteredAccount.collectAsState()

    var mode by remember { mutableStateOf(if (hasRegistered) AuthMode.SIGN_IN else AuthMode.SIGN_UP) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        MyAccountantLogo(size = 52.dp)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = when (mode) {
                AuthMode.SIGN_IN -> "Welcome Back"
                AuthMode.SIGN_UP -> "Create Account"
                AuthMode.FORGOT_PASSWORD -> "Reset Password"
            },
            color = colors.textPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (mode) {
                AuthMode.SIGN_IN -> "Sign in to access your finances"
                AuthMode.SIGN_UP -> "Set up your local MY ACCOUNTANT profile"
                AuthMode.FORGOT_PASSWORD -> "Enter your registered email and new password"
            },
            color = colors.textSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (mode == AuthMode.SIGN_UP) {
            AuthFieldLabel("Full Name")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; errorMessage = null },
                placeholder = { Text("David Smith", color = colors.textMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = authTextFieldColors()
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        AuthFieldLabel("Email")
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            placeholder = { Text("you@example.com", color = colors.textMuted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = authTextFieldColors()
        )

        Spacer(modifier = Modifier.height(14.dp))

        AuthFieldLabel(if (mode == AuthMode.FORGOT_PASSWORD) "New Password" else "Password")
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            placeholder = { Text("Password", color = colors.textMuted) },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = colors.textSecondary
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = authTextFieldColors()
        )

        if (mode == AuthMode.SIGN_IN) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Forgot Password?",
                    color = colors.goldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        errorMessage = null
                        mode = AuthMode.FORGOT_PASSWORD
                    }
                )
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage!!,
                color = colors.expense,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        FintechPrimaryButton(
            text = when (mode) {
                AuthMode.SIGN_IN -> "Sign In"
                AuthMode.SIGN_UP -> "Create Account"
                AuthMode.FORGOT_PASSWORD -> "Update Password"
            },
            onClick = {
                val cleanEmail = email.trim()
                if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                    errorMessage = "Please enter a valid email address."
                    return@FintechPrimaryButton
                }
                if (password.length < 4) {
                    errorMessage = "Password must be at least 4 characters."
                    return@FintechPrimaryButton
                }

                when (mode) {
                    AuthMode.SIGN_UP -> {
                        SettingsRepository.registerAccount(fullName, cleanEmail, password)
                        onAuthenticated()
                    }
                    AuthMode.SIGN_IN -> {
                        if (SettingsRepository.signInAccount(cleanEmail, password)) {
                            onAuthenticated()
                        } else {
                            errorMessage = if (!hasRegistered) {
                                "No local account registered yet. Please Sign Up first."
                            } else {
                                "Invalid email or password."
                            }
                        }
                    }
                    AuthMode.FORGOT_PASSWORD -> {
                        if (SettingsRepository.resetAccountPassword(cleanEmail, password)) {
                            Toast.makeText(context, "Password updated. You can now sign in.", Toast.LENGTH_SHORT).show()
                            mode = AuthMode.SIGN_IN
                        } else {
                            errorMessage = "No local account matches that email."
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Or continue with",
            color = colors.textMuted,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Offline / Guest access (honest local-first alternative since no remote Google OAuth backend is configured)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .clickable {
                    SettingsRepository.continueAsGuest()
                    onAuthenticated()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Continue Offline (Local Vault)",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (mode) {
                    AuthMode.SIGN_IN -> "Don't have an account? "
                    AuthMode.SIGN_UP -> "Already have an account? "
                    AuthMode.FORGOT_PASSWORD -> "Remembered your password? "
                },
                color = colors.textSecondary,
                fontSize = 13.sp
            )
            Text(
                text = when (mode) {
                    AuthMode.SIGN_IN -> "Sign Up"
                    AuthMode.SIGN_UP, AuthMode.FORGOT_PASSWORD -> "Sign In"
                },
                color = colors.emeraldPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    errorMessage = null
                    mode = if (mode == AuthMode.SIGN_IN) AuthMode.SIGN_UP else AuthMode.SIGN_IN
                }
            )
        }
    }
}

@Composable
private fun AuthFieldLabel(label: String) {
    val colors = LocalEthiopianColors.current
    Text(
        text = label,
        color = colors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun authTextFieldColors(): TextFieldColors {
    val colors = LocalEthiopianColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceElevated,
        unfocusedContainerColor = colors.surfaceElevated,
        focusedBorderColor = colors.emeraldPrimary,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )
}
