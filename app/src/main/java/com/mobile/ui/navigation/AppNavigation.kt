package com.mobile.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.data.FinanceRepository
import com.mobile.ui.screens.*
import com.mobile.ui.theme.LocalEthiopianColors

private data class NavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
)

private val NAV_ITEMS = listOf(
    NavItem("home", Icons.Default.Home, "Home"),
    NavItem("transactions", Icons.AutoMirrored.Filled.ReceiptLong, "Transactions"),
    NavItem("budget", Icons.Default.Savings, "Budgets"),
    NavItem("analytics", Icons.Default.BarChart, "Analytics"),
    NavItem("profile", Icons.Default.Person, "Profile")
)

private val MAIN_TAB_ROUTES = setOf("home", "transactions", "budget", "analytics", "profile")

@Composable
fun AppNavigation() {
    val colors = LocalEthiopianColors.current
    var currentRoute by remember { mutableStateOf("home") }
    var previousRoute by remember { mutableStateOf("home") }
    var addTransactionInitialType by remember { mutableStateOf("debit") }

    fun navigateTo(route: String) {
        previousRoute = currentRoute
        currentRoute = route
    }

    val pendingTransactionId by FinanceRepository.pendingTransactionId.collectAsState()
    LaunchedEffect(pendingTransactionId) {
        if (pendingTransactionId != null && currentRoute != "home") {
            navigateTo("home")
        }
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (currentRoute in MAIN_TAB_ROUTES) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            val tint = if (selected) colors.emeraldPrimary else colors.textSecondary
                            val interactionSource = remember { MutableInteractionSource() }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = { navigateTo(item.route) }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.label,
                                    color = tint,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentRoute) {
                "home" -> HomeScreen(
                    onNavigateToProfile = { navigateTo("profile") },
                    onNavigateToTransactionHistory = { navigateTo("transactions") },
                    onNavigateToAlerts = { navigateTo("alerts") },
                    onNavigateToAddTransaction = { type ->
                        addTransactionInitialType = type
                        navigateTo("add_transaction")
                    },
                    onNavigateToAccounts = { navigateTo("accounts") }
                )
                "transactions" -> TransactionHistoryScreen(
                    onBack = { navigateTo("home") },
                    onNavigateToAddTransaction = {
                        addTransactionInitialType = "debit"
                        navigateTo("add_transaction")
                    }
                )
                "add_transaction" -> AddTransactionScreen(
                    initialType = addTransactionInitialType,
                    onBack = { navigateTo(if (previousRoute in MAIN_TAB_ROUTES) previousRoute else "home") }
                )
                "accounts" -> AccountsScreen(
                    onBack = { navigateTo(if (previousRoute in MAIN_TAB_ROUTES) previousRoute else "home") }
                )
                "analytics" -> AnalyticsScreen(
                    onNavigateToExport = { navigateTo("export_financial_statement") }
                )
                "budget" -> BudgetScreen()
                "profile" -> ProfileScreen(onBack = { navigateTo("home") }, onNavigate = { navigateTo(it) })
                "tools" -> ToolsScreen(onNavigate = { navigateTo(it) })
                "settings" -> SettingsScreen(onNavigate = { navigateTo(it) })
                "transaction_history" -> TransactionHistoryScreen(
                    onBack = { navigateTo(previousRoute) },
                    onNavigateToAddTransaction = {
                        addTransactionInitialType = "debit"
                        navigateTo("add_transaction")
                    }
                )
                "alerts" -> AlertsScreen(onBack = { navigateTo(previousRoute) })
                "security" -> SecurityScreen(onBack = { navigateTo(previousRoute) })
                "payment_reminders" -> PaymentRemindersScreen(onBack = { navigateTo(previousRoute) })
                "export_data" -> ExportDataScreen(onBack = { navigateTo(previousRoute) })
                "export_financial_statement" -> ExportFinancialStatementScreen(onBack = { navigateTo(previousRoute) })
                "net_worth" -> NetWorthScreen(onBack = { navigateTo(previousRoute) })
                "notification_capture" -> NotificationCaptureScreen(onBack = { navigateTo(previousRoute) })
                "achievement_certificates" -> AchievementCertificatesScreen(onBack = { navigateTo(previousRoute) })
                "support" -> SupportScreen(onBack = { navigateTo(previousRoute) })
            }
        }
    }
}
