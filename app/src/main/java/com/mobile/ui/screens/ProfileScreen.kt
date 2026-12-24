package com.mobile.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mobile.data.SettingsRepository
import com.mobile.ui.components.FintechCard
import com.mobile.ui.components.FintechPrimaryButton
import com.mobile.ui.theme.LocalEthiopianColors

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = LocalEthiopianColors.current

    val savedName by SettingsRepository.userName.collectAsState()
    val savedEmail by SettingsRepository.userEmail.collectAsState()
    val savedProfilePhotoUri by SettingsRepository.profilePhotoUri.collectAsState()
    val currentTheme by SettingsRepository.theme.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val notificationsEnabled by SettingsRepository.notificationsEnabled.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var editName by remember(savedName) { mutableStateOf(savedName) }
    var editEmail by remember(savedEmail) { mutableStateOf(savedEmail) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            SettingsRepository.setProfilePhotoUri(uri.toString())
            Toast.makeText(context, "Profile photo updated", Toast.LENGTH_SHORT).show()
        }
    }

    val initials = remember(savedName) {
        savedName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            .take(2).map { it.first().uppercaseChar() }.joinToString("").ifBlank { "MA" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Profile Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(2.dp, colors.emeraldPrimary, CircleShape)
                    .clickable {
                        profilePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (savedProfilePhotoUri != null) {
                    AsyncImage(
                        model = savedProfilePhotoUri,
                        contentDescription = "Profile Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = initials,
                        color = colors.emeraldPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = savedName,
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = savedEmail.ifBlank { "Personal Account" },
                color = colors.textSecondary,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Settings Card
        FintechCard(cornerRadius = 20.dp) {
            ProfileNavRow(
                icon = Icons.Default.PersonOutline,
                title = "Account Information",
                subtitle = savedName,
                onClick = { showEditProfileDialog = true }
            )
            ProfileDivider()
            ProfileNavRow(
                icon = Icons.Default.AttachMoney,
                title = "Currency",
                subtitle = "$currencyCode (${SettingsRepository.currencySymbol(currencyCode).trim()})",
                onClick = { showCurrencyDialog = true }
            )
            ProfileDivider()
            ProfileToggleRow(
                icon = Icons.Default.NotificationsNone,
                title = "Push Notifications",
                checked = notificationsEnabled,
                onCheckedChange = { SettingsRepository.setNotifications(it) }
            )
            ProfileDivider()
            ProfileNavRow(
                icon = Icons.Default.Security,
                title = "Security & Biometrics",
                subtitle = "PIN, Fingerprint & Privacy Mode",
                onClick = { onNavigate("security") }
            )
            ProfileDivider()
            ProfileNavRow(
                icon = Icons.Default.AccountBalanceWallet,
                title = "Linked Accounts",
                subtitle = "Manage bank, cash & savings",
                onClick = { onNavigate("accounts") }
            )
            ProfileDivider()
            ProfileToggleRow(
                icon = Icons.Default.DarkMode,
                title = "Dark Theme",
                checked = currentTheme != "Light",
                onCheckedChange = { isDark ->
                    SettingsRepository.setTheme(if (isDark) "Dark" else "Light")
                }
            )
            ProfileDivider()
            ProfileNavRow(
                icon = Icons.Default.Build,
                title = "Tools & Statement Export",
                subtitle = "SMS sync, CSV & PDF reports",
                onClick = { onNavigate("tools") }
            )
            ProfileDivider()
            ProfileNavRow(
                icon = Icons.Default.HelpOutline,
                title = "Help & Support",
                subtitle = "FAQs & feedback",
                onClick = { onNavigate("support") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Logout Card
        FintechCard(
            cornerRadius = 16.dp,
            onClick = {
                SettingsRepository.signOut()
                Toast.makeText(context, "Signed out of MY ACCOUNTANT", Toast.LENGTH_SHORT).show()
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Log Out",
                    tint = colors.expense,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log Out",
                    color = colors.expense,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Account Information", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Full Name", color = colors.textSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.emeraldPrimary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email", color = colors.textSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.emeraldPrimary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                FintechPrimaryButton(
                    text = "Save",
                    onClick = {
                        SettingsRepository.setUserName(editName.trim().ifBlank { "Account Holder" })
                        SettingsRepository.setUserEmail(editEmail.trim())
                        showEditProfileDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showCurrencyDialog) {
        val currencies = listOf(
            "USD" to "US Dollar ($)",
            "ETB" to "Ethiopian Birr (ETB)",
            "EUR" to "Euro (€)",
            "GBP" to "British Pound (£)"
        )
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Select Currency", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currencies.forEach { (code, label) ->
                        val selected = currencyCode == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.emeraldPrimary.copy(alpha = 0.14f) else colors.surface)
                                .border(
                                    1.dp,
                                    if (selected) colors.emeraldPrimary else colors.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    SettingsRepository.setCurrency(code)
                                    showCurrencyDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = label, color = colors.textPrimary, fontSize = 14.sp)
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.emeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalEthiopianColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = colors.emeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ProfileToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalEthiopianColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = colors.emeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF061A14),
                checkedTrackColor = colors.emeraldPrimary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surface
            )
        )
    }
}

@Composable
private fun ProfileDivider() {
    val colors = LocalEthiopianColors.current
    HorizontalDivider(
        color = colors.border.copy(alpha = 0.6f),
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
