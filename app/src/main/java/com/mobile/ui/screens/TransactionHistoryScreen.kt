package com.mobile.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mobile.data.Data
import com.mobile.data.FinanceRepository
import com.mobile.data.SettingsRepository
import com.mobile.data.Transaction
import com.mobile.data.isSameCalendarDay
import com.mobile.data.isSameCalendarMonth
import com.mobile.data.isWithinRollingWindow
import com.mobile.data.parseTransactionDate
import com.mobile.ui.components.FintechFilterChip
import com.mobile.ui.components.TransactionDetailSheet
import com.mobile.ui.theme.LocalEthiopianColors
import com.mobile.ui.theme.categoryColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class TxSortOption(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    AMOUNT_HIGH("Amount: High to low"),
    AMOUNT_LOW("Amount: Low to high")
}

private enum class TxTypeFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSES("Expenses")
}

private enum class TxDateFilter(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    WEEK("This Week"),
    MONTH("This Month")
}

private val fullDateTimeFormat = ThreadLocal.withInitial { SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault()) }
private fun Transaction.timestampMillis(): Long =
    runCatching { fullDateTimeFormat.get()?.parse("$date $time")?.time }.getOrNull() ?: 0L

@Composable
fun TransactionHistoryScreen(
    onBack: () -> Unit,
    onNavigateToAddTransaction: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val colors = LocalEthiopianColors.current
    val transactions by FinanceRepository.transactions.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val currencySymbol = remember(currencyCode) { SettingsRepository.currencySymbol(currencyCode) }
    val autoHideBalances by SettingsRepository.autoHideBalances.collectAsState()

    var selectedTransactionId by remember { mutableStateOf<String?>(null) }
    val selectedTransaction = remember(transactions, selectedTransactionId) {
        transactions.find { it.id == selectedTransactionId }
    }

    var isSyncing by remember { mutableStateOf(false) }

    fun triggerSmsSync() {
        val readSmsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        if (readSmsGranted) {
            coroutineScope.launch {
                isSyncing = true
                try {
                    FinanceRepository.syncHistoricalSms(context)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    Toast.makeText(context, "SMS ledger sync complete", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Sync failed: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    isSyncing = false
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_SMS] == true) {
            triggerSmsSync()
        } else {
            Toast.makeText(context, "SMS permission required to scan bank messages", Toast.LENGTH_SHORT).show()
        }
    }

    var sortOption by remember { mutableStateOf(TxSortOption.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf(TxTypeFilter.ALL) }
    var dateFilter by remember { mutableStateOf(TxDateFilter.ALL) }
    var dateMenuExpanded by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val now = remember { Calendar.getInstance() }

    val availableCategories = remember(transactions) {
        transactions.map { it.category }.distinct().sorted()
    }

    val sortedTransactions = remember(transactions, sortOption) {
        when (sortOption) {
            TxSortOption.NEWEST -> transactions.sortedByDescending { it.timestampMillis() }
            TxSortOption.OLDEST -> transactions.sortedBy { it.timestampMillis() }
            TxSortOption.AMOUNT_HIGH -> transactions.sortedByDescending { it.amount }
            TxSortOption.AMOUNT_LOW -> transactions.sortedBy { it.amount }
        }
    }

    val filteredTransactions = remember(sortedTransactions, searchQuery, typeFilter, dateFilter, selectedCategoryFilter) {
        val query = searchQuery.trim()
        val normalizedAmountQuery = query.replace(",", "").removePrefix("+").removePrefix("-")
        sortedTransactions.filter { tx ->
            val matchesType = when (typeFilter) {
                TxTypeFilter.ALL -> true
                TxTypeFilter.INCOME -> tx.type == "credit"
                TxTypeFilter.EXPENSES -> tx.type == "debit"
            }
            val matchesDate = when (dateFilter) {
                TxDateFilter.ALL -> true
                TxDateFilter.TODAY -> parseTransactionDate(tx.date)?.let { isSameCalendarDay(it, now) } ?: false
                TxDateFilter.WEEK -> parseTransactionDate(tx.date)?.let { isWithinRollingWindow(now, it, 7 * 24 * 60 * 60 * 1000L) } ?: false
                TxDateFilter.MONTH -> parseTransactionDate(tx.date)?.let { isSameCalendarMonth(it, now) } ?: false
            }
            val matchesCat = selectedCategoryFilter == null || tx.category == selectedCategoryFilter
            val matchesQuery = query.isEmpty() ||
                tx.title.contains(query, ignoreCase = true) ||
                tx.bankShortName.contains(query, ignoreCase = true) ||
                tx.category.contains(query, ignoreCase = true) ||
                tx.reason.contains(query, ignoreCase = true) ||
                (normalizedAmountQuery.isNotEmpty() &&
                    Data.formatBalance(tx.amount).replace(",", "").contains(normalizedAmountQuery))
            matchesType && matchesDate && matchesCat && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Transactions",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.emeraldPrimary.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${filteredTransactions.size}",
                    color = colors.emeraldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.weight(1f))

            IconButton(onClick = onNavigateToAddTransaction) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = "Add Transaction",
                    tint = colors.emeraldPrimary
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val readSmsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                    if (!readSmsGranted) {
                        permissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
                    } else {
                        triggerSmsSync()
                    }
                }
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = colors.emeraldPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Sync SMS Transactions",
                        tint = colors.textSecondary
                    )
                }
            }

            Box {
                IconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort",
                        tint = colors.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                    modifier = Modifier.background(colors.surfaceElevated)
                ) {
                    TxSortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option.label,
                                    color = if (option == sortOption) colors.emeraldPrimary else colors.textPrimary,
                                    fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                sortOption = option
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            placeholder = { Text("Search transactions…", color = colors.textMuted, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textMuted) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = colors.textMuted)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceElevated,
                unfocusedContainerColor = colors.surfaceElevated,
                focusedBorderColor = colors.emeraldPrimary,
                unfocusedBorderColor = colors.border,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            ),
            shape = RoundedCornerShape(14.dp)
        )

        // Filter Chips Row (All, Income, Expenses, Categories)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TxTypeFilter.entries.forEach { filter ->
                FintechFilterChip(
                    label = filter.label,
                    selected = typeFilter == filter,
                    onClick = { typeFilter = filter }
                )
            }

            Box {
                FintechFilterChip(
                    label = selectedCategoryFilter ?: "Categories",
                    selected = selectedCategoryFilter != null,
                    onClick = { categoryMenuExpanded = true }
                )
                DropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false },
                    modifier = Modifier.background(colors.surfaceElevated)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "All Categories",
                                color = if (selectedCategoryFilter == null) colors.emeraldPrimary else colors.textPrimary
                            )
                        },
                        onClick = {
                            selectedCategoryFilter = null
                            categoryMenuExpanded = false
                        }
                    )
                    availableCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    cat,
                                    color = if (selectedCategoryFilter == cat) colors.emeraldPrimary else colors.textPrimary
                                )
                            },
                            onClick = {
                                selectedCategoryFilter = cat
                                categoryMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Box {
                FintechFilterChip(
                    label = dateFilter.label,
                    selected = dateFilter != TxDateFilter.ALL,
                    onClick = { dateMenuExpanded = true }
                )
                DropdownMenu(
                    expanded = dateMenuExpanded,
                    onDismissRequest = { dateMenuExpanded = false },
                    modifier = Modifier.background(colors.surfaceElevated)
                ) {
                    TxDateFilter.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option.label,
                                    color = if (dateFilter == option) colors.emeraldPrimary else colors.textPrimary
                                )
                            },
                            onClick = {
                                dateFilter = option
                                dateMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        val grouped = remember(filteredTransactions) {
            filteredTransactions.groupBy { it.date }
        }

        if (filteredTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No transactions matching \"$searchQuery\"" else "No transactions yet",
                        color = colors.textSecondary,
                        fontSize = 15.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { (date, txsForDate) ->
                    item(key = "header-$date") {
                        Text(
                            text = date,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 2.dp)
                        )
                    }
                    items(txsForDate, key = { it.id }) { tx ->
                        val isCredit = tx.type == "credit"
                        val catColor = colors.categoryColor(tx.category)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                .clickable { selectedTransactionId = tx.id }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(catColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCredit) Icons.Default.SouthWest else Icons.Default.NorthEast,
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${tx.bankShortName} • ${tx.category}",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (autoHideBalances) "••••" else "${if (isCredit) "+" else "-"}$currencySymbol${Data.formatBalance(tx.amount)}",
                                color = if (isCredit) colors.income else colors.expense,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }

    TransactionDetailSheet(
        transaction = selectedTransaction,
        onClose = { selectedTransactionId = null }
    )
}
