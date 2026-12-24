package com.mobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.data.*
import com.mobile.ui.components.FintechCard
import com.mobile.ui.components.FintechPrimaryButton
import com.mobile.ui.theme.LocalEthiopianColors
import java.util.UUID

@Composable
fun AccountsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalEthiopianColors.current
    val banks by FinanceRepository.banks.collectAsState()
    val hiddenAccountIds by SettingsRepository.hiddenAccountIds.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val currencySymbol = remember(currencyCode) { SettingsRepository.currencySymbol(currencyCode) }

    val totalBalance = remember(banks, hiddenAccountIds) {
        Data.getTotalBalance(banks, hiddenAccountIds)
    }

    val allAccounts = remember(banks) {
        banks.flatMap { bank -> bank.accounts.map { bank to it } }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary
                )
            }
            Text(
                text = "My Accounts",
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = "Add Account",
                    tint = colors.emeraldPrimary
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Total Net Worth",
                color = colors.textSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$currencySymbol${Data.formatBalance(totalBalance)}",
                color = colors.textPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Horizontal Account Cards Carousel
        if (allAccounts.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allAccounts, key = { it.second.id }) { (bank, account) ->
                    val isHidden = account.id in hiddenAccountIds
                    val accent = when (account.type) {
                        AccountType.SAVINGS -> colors.emeraldPrimary
                        AccountType.INVESTMENT -> colors.goldAccent
                        AccountType.LOAN -> colors.expense
                        else -> colors.goldAccent
                    }
                    Column(
                        modifier = Modifier
                            .width(210.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bank.shortName,
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { SettingsRepository.toggleAccountVisibility(account.id) }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = account.label,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = account.accountNumber,
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isHidden) "Hidden" else "$currencySymbol${Data.formatBalance(account.balance)}",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Account List
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "All Accounts",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                allAccounts.forEach { (bank, account) ->
                    val icon: ImageVector = when (account.type) {
                        AccountType.SAVINGS -> Icons.Default.Savings
                        AccountType.MOBILE_WALLET, AccountType.DIGITAL_WALLET -> Icons.Default.AccountBalanceWallet
                        AccountType.INVESTMENT -> Icons.Default.TrendingUp
                        else -> Icons.Default.AccountBalance
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .clickable { editingAccount = account }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.goldAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.label,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bank.name} • ${account.accountNumber}",
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$currencySymbol${Data.formatBalance(account.balance)}",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                FinanceRepository.deleteAccount(account.id)
                                Toast.makeText(context, "Account removed", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Account",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FintechCard(
                cornerRadius = 16.dp,
                onClick = { showAddDialog = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colors.emeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add New Account",
                        color = colors.emeraldPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    if (showAddDialog) {
        var accountLabel by remember { mutableStateOf("") }
        var accountNumber by remember { mutableStateOf("") }
        var balanceText by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(AccountType.SAVINGS) }
        val accountTypes = listOf(
            AccountType.SAVINGS to "Savings",
            AccountType.CURRENT to "Bank / Checking",
            AccountType.MOBILE_WALLET to "Cash / Wallet",
            AccountType.INVESTMENT to "Investment"
        )

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Add New Account", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accountTypes.take(2).forEach { (type, label) ->
                            val selected = selectedType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.emeraldPrimary else colors.surface)
                                    .clickable { selectedType = type }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF061A14) else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accountTypes.drop(2).forEach { (type, label) ->
                            val selected = selectedType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.emeraldPrimary else colors.surface)
                                    .clickable { selectedType = type }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF061A14) else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = accountLabel,
                        onValueChange = { accountLabel = it },
                        label = { Text("Account Name", color = colors.textSecondary) },
                        placeholder = { Text("e.g. Main Checking", color = colors.textMuted) },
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
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = { Text("Account Number (Optional)", color = colors.textSecondary) },
                        placeholder = { Text("•••• 4820", color = colors.textMuted) },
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
                        value = balanceText,
                        onValueChange = { input -> balanceText = input.filter { it.isDigit() || it == '.' } },
                        label = { Text("Opening Balance ($currencyCode)", color = colors.textSecondary) },
                        placeholder = { Text("0.00", color = colors.textMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    text = "Save Account",
                    onClick = {
                        val bankId = banks.firstOrNull()?.id ?: "cbe"
                        val label = accountLabel.trim().ifBlank { "My Account" }
                        val num = accountNumber.trim().ifBlank { "•••• ${(1000..9999).random()}" }
                        val bal = balanceText.toDoubleOrNull() ?: 0.0
                        FinanceRepository.saveAccount(
                            Account(
                                id = "acc_${UUID.randomUUID()}",
                                bankId = bankId,
                                accountNumber = num,
                                label = label,
                                balance = bal,
                                currency = currencyCode,
                                type = selectedType
                            )
                        )
                        showAddDialog = false
                        Toast.makeText(context, "Account added", Toast.LENGTH_SHORT).show()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    val accountToEdit = editingAccount
    if (accountToEdit != null) {
        var editLabel by remember(accountToEdit.id) { mutableStateOf(accountToEdit.label) }
        var editNumber by remember(accountToEdit.id) { mutableStateOf(accountToEdit.accountNumber) }
        var editBalance by remember(accountToEdit.id) { mutableStateOf(accountToEdit.balance.toString()) }

        AlertDialog(
            onDismissRequest = { editingAccount = null },
            containerColor = colors.surfaceElevated,
            title = {
                Text("Edit Account", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editLabel,
                        onValueChange = { editLabel = it },
                        label = { Text("Account Name", color = colors.textSecondary) },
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
                        value = editNumber,
                        onValueChange = { editNumber = it },
                        label = { Text("Account Number", color = colors.textSecondary) },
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
                        value = editBalance,
                        onValueChange = { input -> editBalance = input.filter { it.isDigit() || it == '.' || it == '-' } },
                        label = { Text("Balance ($currencyCode)", color = colors.textSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    text = "Update Account",
                    onClick = {
                        val updated = accountToEdit.copy(
                            label = editLabel.trim().ifBlank { accountToEdit.label },
                            accountNumber = editNumber.trim().ifBlank { accountToEdit.accountNumber },
                            balance = editBalance.toDoubleOrNull() ?: accountToEdit.balance
                        )
                        FinanceRepository.saveAccount(updated)
                        editingAccount = null
                        Toast.makeText(context, "Account updated", Toast.LENGTH_SHORT).show()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { editingAccount = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
