package com.billingpro.admin.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.NavyDeep
import com.billingpro.admin.core.ui.theme.NavySurface
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.AdminSession
import com.billingpro.admin.presentation.audit.AuditLogsScreen
import com.billingpro.admin.presentation.backup.BackupScreen
import com.billingpro.admin.presentation.customers.CustomersScreen
import com.billingpro.admin.presentation.dashboard.DashboardScreen
import com.billingpro.admin.presentation.invoices.InvoicesScreen
import com.billingpro.admin.presentation.products.ProductsScreen
import com.billingpro.admin.presentation.reports.ReportsScreen
import com.billingpro.admin.presentation.settings.SettingsScreen
import com.billingpro.admin.presentation.users.UsersScreen
import kotlinx.coroutines.launch

enum class AdminDestination(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val showInBottomBar: Boolean = false
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Dashboard, true),
    USERS("users", "Users", Icons.Rounded.Group, true),
    CUSTOMERS("customers", "Customers", Icons.Rounded.People, false),
    PRODUCTS("products", "Products", Icons.Rounded.Inventory2, true),
    INVOICES("invoices", "Invoices", Icons.Rounded.ReceiptLong, true),
    REPORTS("reports", "Reports", Icons.Rounded.Analytics, true),
    SETTINGS("settings", "Global Settings", Icons.Rounded.Settings, false),
    BACKUP("backup", "Backup & Restore", Icons.Rounded.Backup, false),
    AUDIT_LOGS("audit_logs", "Audit Logs", Icons.Rounded.History, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingProAdminShell(
    session: AdminSession,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AdminDestination.DASHBOARD.route
    val currentDestination = AdminDestination.entries.firstOrNull { it.route == currentRoute } ?: AdminDestination.DASHBOARD

    fun navigateTo(dest: AdminDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = NavySurface) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Billing Pro Admin",
                    style = MaterialTheme.typography.titleLarge,
                    color = AccentCyan,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Text(
                    text = session.email.ifBlank { session.uid },
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                AdminDestination.entries.forEach { dest ->
                    NavigationDrawerItem(
                        label = { Text(dest.title) },
                        selected = currentRoute == dest.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateTo(dest)
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.title) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                NavigationDrawerItem(
                    label = { Text("Sign Out", color = AccentRose) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onSignOut()
                    },
                    icon = { Icon(Icons.Rounded.Logout, contentDescription = "Sign Out", tint = AccentRose) },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    ) {
        Scaffold(
            containerColor = NavyDeep,
            topBar = {
                TopAppBar(
                    title = { Text(currentDestination.title, color = TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = AccentCyan)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = NavySurface)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = NavySurface) {
                    AdminDestination.entries.filter { it.showInBottomBar }.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateTo(dest) },
                            icon = { Icon(dest.icon, contentDescription = dest.title) },
                            label = { Text(dest.title, maxLines = 1) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AdminDestination.DASHBOARD.route
                ) {
                    composable(AdminDestination.DASHBOARD.route) {
                        DashboardScreen(
                            onNavigateToUsers = { navigateTo(AdminDestination.USERS) },
                            onNavigateToCustomers = { navigateTo(AdminDestination.CUSTOMERS) },
                            onNavigateToProducts = { navigateTo(AdminDestination.PRODUCTS) },
                            onNavigateToInvoices = { navigateTo(AdminDestination.INVOICES) }
                        )
                    }
                    composable(AdminDestination.USERS.route) { UsersScreen() }
                    composable(AdminDestination.CUSTOMERS.route) { CustomersScreen() }
                    composable(AdminDestination.PRODUCTS.route) { ProductsScreen() }
                    composable(AdminDestination.INVOICES.route) { InvoicesScreen() }
                    composable(AdminDestination.REPORTS.route) { ReportsScreen() }
                    composable(AdminDestination.SETTINGS.route) { SettingsScreen() }
                    composable(AdminDestination.BACKUP.route) { BackupScreen() }
                    composable(AdminDestination.AUDIT_LOGS.route) { AuditLogsScreen() }
                }
            }
        }
    }
}
