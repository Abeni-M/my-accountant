package com.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.data.*
import com.mobile.ui.components.*
import com.mobile.ui.theme.LocalEthiopianColors
import com.mobile.ui.theme.categoryColor
import java.util.Calendar
import kotlin.math.roundToInt

private enum class ReportPeriod(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

@Composable
fun AnalyticsScreen(onNavigateToExport: () -> Unit = {}) {
    val colors = LocalEthiopianColors.current
    val transactions by FinanceRepository.transactions.collectAsState()
    val currencyCode by SettingsRepository.currency.collectAsState()
    val currencySymbol = remember(currencyCode) { SettingsRepository.currencySymbol(currencyCode) }

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTH) }
    val now = remember { Calendar.getInstance() }

    val periodTransactions = remember(transactions, selectedPeriod) {
        transactions.filter { tx ->
            val cal = parseTransactionDate(tx.date) ?: return@filter false
            when (selectedPeriod) {
                ReportPeriod.WEEK -> isWithinRollingWindow(now, cal, 7 * 24 * 60 * 60 * 1000L)
                ReportPeriod.MONTH -> isSameCalendarMonth(cal, now)
                ReportPeriod.YEAR -> isSameCalendarYear(cal, now)
            }
        }
    }

    val totalIncome = remember(periodTransactions) {
        periodTransactions.filter { it.type == "credit" }.sumOf { it.amount }
    }
    val totalExpense = remember(periodTransactions) {
        periodTransactions.filter { it.type == "debit" }.sumOf { it.amount }
    }
    val netSavings = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0) ((netSavings / totalIncome) * 100.0).roundToInt().coerceIn(-100, 100) else 0

    // Trend series for Income vs Expenses chart
    val chartSeries = remember(transactions, selectedPeriod) {
        val labels = mutableListOf<String>()
        val inc = mutableListOf<Float>()
        val exp = mutableListOf<Float>()
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        when (selectedPeriod) {
            ReportPeriod.WEEK -> {
                for (d in 6 downTo 0) {
                    val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -d) }
                    labels += "D-${d}"
                    var dInc = 0f
                    var dExp = 0f
                    transactions.forEach { tx ->
                        val cal = parseTransactionDate(tx.date)
                        if (cal != null && isSameCalendarDay(cal, day)) {
                            if (tx.type == "credit") dInc += tx.amount.toFloat() else dExp += tx.amount.toFloat()
                        }
                    }
                    inc += dInc
                    exp += dExp
                }
            }
            ReportPeriod.MONTH, ReportPeriod.YEAR -> {
                val count = if (selectedPeriod == ReportPeriod.MONTH) 6 else 12
                for (m in (count - 1) downTo 0) {
                    val target = Calendar.getInstance().apply { add(Calendar.MONTH, -m) }
                    labels += monthNames[target.get(Calendar.MONTH)]
                    var mInc = 0f
                    var mExp = 0f
                    transactions.forEach { tx ->
                        val cal = parseTransactionDate(tx.date)
                        if (cal != null && isSameCalendarMonth(cal, target)) {
                            if (tx.type == "credit") mInc += tx.amount.toFloat() else mExp += tx.amount.toFloat()
                        }
                    }
                    inc += mInc
                    exp += mExp
                }
            }
        }
        Triple(labels, inc, exp)
    }

    // Category Breakdown Donut Slices
    val categorySlices = remember(periodTransactions, colors) {
        val expenses = periodTransactions.filter { it.type == "debit" }
        expenses.groupBy { it.category }
            .map { (cat, list) ->
                DonutSlice(
                    label = cat,
                    value = list.sumOf { it.amount },
                    color = colors.categoryColor(cat)
                )
            }
            .sortedByDescending { it.value }
            .take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Analytics & Reports",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onNavigateToExport) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = "Export Report",
                    tint = colors.emeraldPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Period Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            ReportPeriod.entries.forEach { period ->
                val selected = selectedPeriod == period
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.emeraldPrimary else Color.Transparent)
                        .clickable { selectedPeriod = period }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = period.label,
                        color = if (selected) Color(0xFF061A14) else colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // KPI Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsKpiCard(
                label = "Income",
                value = "$currencySymbol${Data.formatBalance(totalIncome, short = true)}",
                accent = colors.income,
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiCard(
                label = "Expenses",
                value = "$currencySymbol${Data.formatBalance(totalExpense, short = true)}",
                accent = colors.expense,
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiCard(
                label = "Savings",
                value = "$savingsRate%",
                accent = colors.goldAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Income vs Expenses Chart Card
        FintechCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Income vs Expenses",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.income))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Income", color = colors.textSecondary, fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.expense))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Expenses", color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            IncomeExpenseAreaChart(
                incomePoints = chartSeries.second,
                expensePoints = chartSeries.third,
                labels = chartSeries.first.take(6),
                height = 148.dp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Category Spending Breakdown Donut Card
        FintechCard(cornerRadius = 20.dp) {
            Text(
                text = "Category Spending Breakdown",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (categorySlices.isEmpty()) {
                Text(
                    text = "No expense records for this period yet.",
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryDonutChart(
                        slices = categorySlices,
                        size = 124.dp
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val totalCat = categorySlices.sumOf { it.value }.coerceAtLeast(1.0)
                        categorySlices.forEach { slice ->
                            val pct = ((slice.value / totalCat) * 100.0).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = slice.label,
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$pct%",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Savings Performance Banner
        FintechCard(cornerRadius = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background((if (netSavings >= 0) colors.income else colors.expense).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (netSavings >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = if (netSavings >= 0) colors.income else colors.expense,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (netSavings >= 0) "Positive Cash Flow" else "Expenses Exceeded Income",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Net ${selectedPeriod.label.lowercase()} balance: ${if (netSavings >= 0) "+" else "-"}$currencySymbol${Data.formatBalance(kotlin.math.abs(netSavings))}",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalEthiopianColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(text = label, color = colors.textSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
