package com.mobile.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.mobile.data.*
import com.mobile.ui.components.*
import com.mobile.ui.theme.LocalEthiopianColors
import com.mobile.ui.theme.categoryColor
import kotlinx.coroutines.launch
import java.util.Calendar

private const val RECENT_ACTIVITIES_PAGE_SIZE = 6

@Composable
fun HomeScreen(
    onNavigateToProfile: () -> Unit,
    onNavigateToTransactionHistory: () -> Unit,
    onNavigateToAlerts: () -> Unit,
    onNavigateToAddTransaction: (String) -> Unit = {},
    onNavigateToAccounts: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = LocalEthiopianColors.current

    val banks by FinanceRepository.banks.collectAsState()
    val transactions by FinanceRepository.transactions.collectAsState()
    val userName by SettingsRepository.userName.collectAsState()
    val profilePhotoUri by SettingsRepository.profilePhotoUri.collectAsState()
    val autoHideBalances by SettingsRepository.autoHideBalances.collectAsState()
    val hiddenAccountIds by SettingsRepository.hiddenAccountIds.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val currencySymbol = remember(currencyCode) { SettingsRepository.currencySymbol(currencyCode) }

    val userInitials = remember(userName) {
        userName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            .take(2).map { it.first().uppercaseChar() }.joinToString("").ifBlank { "MA" }
    }

    var selectedTransactionId by remember { mutableStateOf<String?>(null) }
    val selectedTransaction = remember(transactions, selectedTransactionId) {
        transactions.find { it.id == selectedTransactionId }
    }
    var isSyncing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val syncSpinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "syncSpinAngle"
    )

    suspend fun runSync(fullResync: Boolean = false) {
        if (isSyncing) return
        isSyncing = true
        try {
            val result = FinanceRepository.syncHistoricalSms(context, fullResync = fullResync)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val msg = if (result.newTransactionsAdded > 0) {
                "Synced ${result.newTransactionsAdded} new records (${result.bankCount} banks)"
            } else {
                "Up to date • ${result.smsScanned} messages checked"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Sync complete", Toast.LENGTH_SHORT).show()
        } finally {
            isSyncing = false
        }
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_SMS] == true) {
            SmsObserver.register(context)
            coroutineScope.launch { runSync() }
        }
    }

    LaunchedEffect(Unit) {
        val readSmsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        if (readSmsGranted) {
            SmsObserver.register(context)
            launch { FinanceRepository.syncHistoricalSms(context, fullResync = false) }
        }
    }

    val pendingTransactionId by FinanceRepository.pendingTransactionId.collectAsState()
    LaunchedEffect(pendingTransactionId, transactions) {
        val id = pendingTransactionId ?: return@LaunchedEffect
        if (transactions.any { it.id == id }) {
            selectedTransactionId = id
            FinanceRepository.setPendingTransaction(null)
        }
    }

    val totalBalance = remember(banks, hiddenAccountIds) {
        Data.getTotalBalance(banks, hiddenAccountIds)
    }

    val now = remember { Calendar.getInstance() }
    val monthlyTotals = remember(transactions) {
        var inc = 0.0
        var exp = 0.0
        transactions.forEach { tx ->
            val cal = parseTransactionDate(tx.date)
            if (cal != null && isSameCalendarMonth(cal, now)) {
                if (tx.type == "credit") inc += tx.amount else exp += tx.amount
            }
        }
        inc to exp
    }

    // Build 6-month overview series from actual transaction data
    val monthlyOverviewSeries = remember(transactions) {
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val labels = mutableListOf<String>()
        val incPoints = mutableListOf<Float>()
        val expPoints = mutableListOf<Float>()

        for (offset in 5 downTo 0) {
            val target = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
            labels += monthNames[target.get(Calendar.MONTH)]
            var mInc = 0f
            var mExp = 0f
            transactions.forEach { tx ->
                val cal = parseTransactionDate(tx.date)
                if (cal != null && isSameCalendarMonth(cal, target)) {
                    if (tx.type == "credit") mInc += tx.amount.toFloat()
                    else mExp += tx.amount.toFloat()
                }
            }
            incPoints += mInc
            expPoints += mExp
        }
        Triple(labels, incPoints, expPoints)
    }

    val recentTransactions = remember(transactions) {
        transactions.take(RECENT_ACTIVITIES_PAGE_SIZE)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // ── Top Bar: Avatar + Greeting + Notification/Sync ────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(1.5.dp, colors.emeraldPrimary, CircleShape)
                    .clickable { onNavigateToProfile() },
                contentAlignment = Alignment.Center
            ) {
                if (profilePhotoUri != null) {
                    AsyncImage(
                        model = profilePhotoUri,
                        contentDescription = "Profile",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = userInitials,
                        color = colors.emeraldPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hello,",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = userName,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = {
                    val readSmsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                    if (readSmsGranted) {
                        coroutineScope.launch { runSync() }
                    } else {
                        requestPermissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = "Sync SMS",
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .then(if (isSyncing) Modifier.rotate(syncSpinAngle) else Modifier)
                )
            }

            IconButton(onClick = onNavigateToAlerts) {
                Icon(
                    imageVector = Icons.Default.NotificationsNone,
                    contentDescription = "Notifications",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Total Available Balance Card ──────────────────────────────────────
        FintechCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Available Balance",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(
                    onClick = { SettingsRepository.setAutoHideBalances(!autoHideBalances) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (autoHideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle balance visibility",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (autoHideBalances) "$currencySymbol••••••" else "$currencySymbol${Data.formatBalance(totalBalance)}",
                color = colors.textPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Income vs Expense Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryStatPill(
                    label = "Income",
                    amount = if (autoHideBalances) "••••" else "$currencySymbol${Data.formatBalance(monthlyTotals.first)}",
                    accent = colors.income,
                    icon = Icons.Default.SouthWest,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatPill(
                    label = "Expenses",
                    amount = if (autoHideBalances) "••••" else "$currencySymbol${Data.formatBalance(monthlyTotals.second)}",
                    accent = colors.expense,
                    icon = Icons.Default.NorthEast,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Quick Actions Row (+ Income, - Expense, Accounts) ─────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionButton(
                label = "+ Income",
                accent = colors.income,
                onClick = { onNavigateToAddTransaction("credit") },
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "- Expense",
                accent = colors.expense,
                onClick = { onNavigateToAddTransaction("debit") },
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Accounts",
                accent = colors.goldAccent,
                onClick = onNavigateToAccounts,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Monthly Overview Chart Card ───────────────────────────────────────
        FintechCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly Overview",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChartLegendDot("Income", colors.income)
                    ChartLegendDot("Expenses", colors.expense)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            IncomeExpenseAreaChart(
                incomePoints = monthlyOverviewSeries.second,
                expensePoints = monthlyOverviewSeries.third,
                labels = monthlyOverviewSeries.first,
                height = 136.dp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Recent Transactions ───────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Transactions",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateToTransactionHistory() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "See All",
                    color = colors.emeraldPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = colors.emeraldPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (recentTransactions.isEmpty()) {
            FintechCard(cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No transactions yet",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap + Income or - Expense to record your first entry.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                recentTransactions.forEach { tx ->
                    DashboardTransactionRow(
                        transaction = tx,
                        currencySymbol = currencySymbol,
                        hideAmount = autoHideBalances,
                        onClick = { selectedTransactionId = tx.id }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }

    TransactionDetailSheet(
        transaction = selectedTransaction,
        onClose = { selectedTransactionId = null }
    )
}

@Composable
private fun SummaryStatPill(
    label: String,
    amount: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = LocalEthiopianColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 11.sp
            )
            Text(
                text = amount,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEthiopianColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    val colors = LocalEthiopianColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, color = colors.textSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun DashboardTransactionRow(
    transaction: Transaction,
    currencySymbol: String,
    hideAmount: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalEthiopianColors.current
    val isCredit = transaction.type == "credit"
    val amountColor = if (isCredit) colors.income else colors.expense
    val catColor = colors.categoryColor(transaction.category)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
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
                text = transaction.title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${transaction.category} • ${transaction.date}",
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (hideAmount) "••••" else "${if (isCredit) "+" else "-"}$currencySymbol${Data.formatBalance(transaction.amount)}",
            color = amountColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
