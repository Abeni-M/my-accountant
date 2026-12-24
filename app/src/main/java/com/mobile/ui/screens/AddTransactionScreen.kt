package com.mobile.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.data.FinanceRepository
import com.mobile.data.SettingsRepository
import com.mobile.data.Transaction
import com.mobile.ui.components.FintechPrimaryButton
import com.mobile.ui.theme.LocalEthiopianColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private data class TxCategoryItem(
    val name: String,
    val shortLabel: String,
    val icon: ImageVector
)

private val EXPENSE_CATEGORIES = listOf(
    TxCategoryItem("Food & Dining", "Food & Dining", Icons.Default.Restaurant),
    TxCategoryItem("Shopping", "Shopping", Icons.Default.ShoppingBag),
    TxCategoryItem("Transport", "Transport", Icons.Default.DirectionsCar),
    TxCategoryItem("Bills & Utilities", "Bills & Utilities", Icons.Default.ReceiptLong),
    TxCategoryItem("Rent & Housing", "Rent & Housing", Icons.Default.Home),
    TxCategoryItem("Health", "Health", Icons.Default.MedicalServices),
    TxCategoryItem("Transfer", "Transfer", Icons.Default.SwapHoriz),
    TxCategoryItem("Other", "Other", Icons.Default.Category)
)

private val INCOME_CATEGORIES = listOf(
    TxCategoryItem("Salary", "Salary", Icons.Default.Work),
    TxCategoryItem("Freelance", "Freelance", Icons.Default.LaptopMac),
    TxCategoryItem("Business", "Business", Icons.Default.Storefront),
    TxCategoryItem("Investment", "Investment", Icons.Default.TrendingUp),
    TxCategoryItem("Transfer", "Transfer", Icons.Default.SwapHoriz),
    TxCategoryItem("Gift", "Gift", Icons.Default.CardGiftcard),
    TxCategoryItem("Other", "Other", Icons.Default.Category)
)

@Composable
fun AddTransactionScreen(
    initialType: String = "debit",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalEthiopianColors.current
    val banks by FinanceRepository.banks.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val currencySymbol = remember(currencyCode) { SettingsRepository.currencySymbol(currencyCode) }

    var isExpense by remember { mutableStateOf(initialType != "credit") }
    var amountText by remember { mutableStateOf("") }
    val categories = if (isExpense) EXPENSE_CATEGORIES else INCOME_CATEGORIES
    var selectedCategory by remember(isExpense) {
        mutableStateOf(if (isExpense) "Food & Dining" else "Salary")
    }

    val allAccounts = remember(banks) {
        banks.flatMap { bank -> bank.accounts.map { bank to it } }
    }
    var selectedAccountIndex by remember(allAccounts.size) { mutableIntStateOf(0) }
    val selectedPair = allAccounts.getOrNull(selectedAccountIndex)
    var accountDropdownExpanded by remember { mutableStateOf(false) }

    val calendar = remember { Calendar.getInstance() }
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    var selectedDateStr by remember { mutableStateOf(dateFormat.format(calendar.time)) }
    var titleText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun openDatePicker() {
        DatePickerDialog(
            context,
            { _, year, month, day ->
                calendar.set(year, month, day)
                selectedDateStr = dateFormat.format(calendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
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
                text = "Add Transaction",
                color = colors.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Segmented Expense / Income Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                val expBg = if (isExpense) colors.expense else Color.Transparent
                val incBg = if (!isExpense) colors.income else Color.Transparent

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(expBg)
                        .clickable { isExpense = true }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Expense",
                        color = if (isExpense) Color.White else colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(incBg)
                        .clickable { isExpense = false }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Income",
                        color = if (!isExpense) Color(0xFF061A14) else colors.textSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Large Centered Amount Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currencySymbol.trim(),
                    color = if (isExpense) colors.expense else colors.income,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(contentAlignment = Alignment.Center) {
                    if (amountText.isEmpty()) {
                        Text(
                            text = "0.00",
                            color = colors.textMuted,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    BasicTextField(
                        value = amountText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) {
                                amountText = filtered
                                errorMessage = null
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(colors.emeraldPrimary),
                        modifier = Modifier.widthIn(min = 100.dp, max = 240.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Category Section
            Text(
                text = "Category",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                categories.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { cat ->
                            val selected = selectedCategory == cat.name
                            val accent = if (isExpense) colors.expense else colors.income
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accent.copy(alpha = 0.14f) else colors.surfaceElevated)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) accent else colors.border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedCategory = cat.name }
                                    .padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.name,
                                    tint = if (selected) accent else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = cat.shortLabel,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Account Selector
            Text(
                text = "Account",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .clickable(enabled = allAccounts.isNotEmpty()) { accountDropdownExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (selectedPair != null) {
                            "${selectedPair.first.shortName} • ${selectedPair.second.label} (${selectedPair.second.accountNumber})"
                        } else {
                            "Cash / Default Account"
                        },
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                }

                DropdownMenu(
                    expanded = accountDropdownExpanded,
                    onDismissRequest = { accountDropdownExpanded = false },
                    modifier = Modifier.background(colors.surfaceElevated)
                ) {
                    allAccounts.forEachIndexed { idx, (bank, account) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${bank.shortName} - ${account.label} (${account.accountNumber})",
                                    color = colors.textPrimary
                                )
                            },
                            onClick = {
                                selectedAccountIndex = idx
                                accountDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Date Picker Row
            Text(
                text = "Date",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .clickable { openDatePicker() }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedDateStr,
                    color = colors.textPrimary,
                    fontSize = 14.sp
                )
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Select Date",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title / Merchant
            Text(
                text = "Title / Merchant",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                placeholder = { Text("e.g. Supermarket, Salary, Coffee", color = colors.textMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceElevated,
                    unfocusedContainerColor = colors.surfaceElevated,
                    focusedBorderColor = colors.emeraldPrimary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Notes
            Text(
                text = "Notes",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                placeholder = { Text("Optional description or memo", color = colors.textMuted) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceElevated,
                    unfocusedContainerColor = colors.surfaceElevated,
                    focusedBorderColor = colors.emeraldPrimary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    color = colors.expense,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Save Transaction CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            FintechPrimaryButton(
                text = "Save Transaction",
                onClick = {
                    val parsedAmount = amountText.toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        errorMessage = "Please enter a valid amount greater than 0."
                        return@FintechPrimaryButton
                    }
                    val chosenTitle = titleText.trim().ifBlank { selectedCategory }
                    val tx = Transaction(
                        id = "manual_${UUID.randomUUID()}",
                        title = chosenTitle,
                        amount = parsedAmount,
                        date = selectedDateStr,
                        type = if (isExpense) "debit" else "credit",
                        bankShortName = selectedPair?.first?.shortName ?: "CASH",
                        category = selectedCategory,
                        time = timeFormat.format(Calendar.getInstance().time),
                        reason = notesText.trim()
                    )
                    FinanceRepository.addManualTransaction(tx, selectedPair?.second?.id)
                    Toast.makeText(context, "Transaction saved", Toast.LENGTH_SHORT).show()
                    onBack()
                }
            )
        }
    }
}
