package com.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.data.*
import com.mobile.ui.components.BudgetProgressRing
import com.mobile.ui.components.FintechCard
import com.mobile.ui.components.FintechPrimaryButton
import com.mobile.ui.theme.LocalEthiopianColors
import com.mobile.ui.theme.categoryColor
import java.util.Calendar

private val DEFAULT_BUDGETS = mapOf(
    "Daily" to 500.0,
    "Weekly" to 3500.0,
    "Monthly" to 15000.0,
    "Yearly" to 180000.0
)

private val BUDGET_CATEGORIES = listOf(
    "Food & Dining" to Icons.Default.Restaurant,
    "Rent & Housing" to Icons.Default.Home,
    "Shopping" to Icons.Default.ShoppingBag,
    "Transport" to Icons.Default.DirectionsCar,
    "Bills & Utilities" to Icons.Default.ReceiptLong,
    "Other" to Icons.Default.Category
)

@Composable
fun BudgetScreen() {
    val colors = LocalEthiopianColors.current
    val transactions by FinanceRepository.transactions.collectAsState()
    val budgets by FinanceRepository.budgets.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val currencySymbol = remember(currencyCode) { SettingsRepository.currencySymbol(currencyCode) }

    var selectedPeriod by remember { mutableStateOf("Monthly") }
    var editingCategory by remember { mutableStateOf<String?>(null) }
    var showEditModal by remember { mutableStateOf(false) }
    val periods = listOf("Daily", "Weekly", "Monthly", "Yearly")

    val now = Calendar.getInstance()
    val filteredExpenses = remember(transactions, selectedPeriod) {
        transactions.filter { tx ->
            if (tx.type != "debit") return@filter false
            val cal = parseTransactionDate(tx.date) ?: return@filter false
            when (selectedPeriod) {
                "Daily" -> isSameCalendarDay(cal, now)
                "Weekly" -> isWithinRollingWindow(now, cal, 7 * 24 * 60 * 60 * 1000L)
                "Monthly" -> isSameCalendarMonth(cal, now)
                "Yearly" -> isSameCalendarYear(cal, now)
                else -> true
            }
        }
    }

    val totalExpense = filteredExpenses.sumOf { it.amount }
    val currentBudget = remember(budgets, selectedPeriod) {
        budgets.find { it.period == selectedPeriod && it.category == null }?.limit
            ?: DEFAULT_BUDGETS[selectedPeriod]
            ?: 10000.0
    }
    val remaining = (currentBudget - totalExpense).coerceAtLeast(0.0)
    val budgetProgress = budgetProgressFraction(totalExpense, currentBudget)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Monthly Budget",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = {
                    editingCategory = null
                    showEditModal = true
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Edit Budget Limit",
                    tint = colors.emeraldPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Period Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            periods.forEach { period ->
                val isSelected = selectedPeriod == period
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.emeraldPrimary else Color.Transparent)
                        .clickable { selectedPeriod = period }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = period,
                        color = if (isSelected) Color(0xFF061A14) else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Progress Ring Card
        FintechCard(cornerRadius = 20.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BudgetProgressRing(
                    progress = budgetProgress,
                    spentText = "$currencySymbol${Data.formatBalance(totalExpense)}",
                    subtitleText = "of $currencySymbol${Data.formatBalance(currentBudget)}"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (totalExpense > currentBudget) {
                        "Over budget by $currencySymbol${Data.formatBalance(totalExpense - currentBudget)}"
                    } else {
                        "Remaining: $currencySymbol${Data.formatBalance(remaining)}"
                    },
                    color = if (totalExpense > currentBudget) colors.expense else colors.emeraldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Category Budgets",
            color = colors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        // 2-Column Category Grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BUDGET_CATEGORIES.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { (catName, icon) ->
                        val catSpent = filteredExpenses
                            .filter { it.category.equals(catName, ignoreCase = true) || (catName == "Food & Dining" && it.category == "Food") }
                            .sumOf { it.amount }
                        val catLimit = budgets.find { it.period == selectedPeriod && it.category == catName }?.limit
                            ?: (currentBudget * 0.25)
                        val catProgress = budgetProgressFraction(catSpent, catLimit)
                        val accent = colors.categoryColor(catName)

                        CategoryBudgetCard(
                            name = catName,
                            icon = icon,
                            spent = "$currencySymbol${Data.formatBalance(catSpent, short = true)}",
                            limit = "$currencySymbol${Data.formatBalance(catLimit, short = true)}",
                            progress = catProgress,
                            accent = accent,
                            onClick = {
                                editingCategory = catName
                                showEditModal = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    if (showEditModal) {
        val initialLimit = if (editingCategory == null) {
            currentBudget
        } else {
            budgets.find { it.period == selectedPeriod && it.category == editingCategory }?.limit
                ?: (currentBudget * 0.25)
        }
        var limitText by remember(editingCategory, selectedPeriod) {
            mutableStateOf(initialLimit.toLong().toString())
        }

        AlertDialog(
            onDismissRequest = { showEditModal = false },
            containerColor = colors.surfaceElevated,
            title = {
                Text(
                    text = if (editingCategory == null) "Set $selectedPeriod Budget" else "Set $editingCategory Limit",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter your target spending limit ($currencyCode)",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { input -> limitText = input.filter { it.isDigit() || it == '.' } },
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
                    text = "Save Limit",
                    onClick = {
                        val parsed = limitText.toDoubleOrNull()
                        if (parsed != null && parsed > 0) {
                            FinanceRepository.setBudget(selectedPeriod, editingCategory, parsed)
                            showEditModal = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditModal = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun CategoryBudgetCard(
    name: String,
    icon: ImageVector,
    spent: String,
    limit: String,
    progress: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEthiopianColors.current
    val barColor = if (progress >= 1f) colors.expense else accent

    FintechCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = name,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = spent, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = limit, color = colors.textMuted, fontSize = 11.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}
