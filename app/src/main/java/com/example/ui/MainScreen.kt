package com.example.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.StringsProvider
import com.example.model.UserRole
import com.example.ui.components.CustomExitDialog
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassNavItem
import com.example.ui.components.OfflineAnimatedIcon
import com.example.ui.screens.*

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val currentTheme by viewModel.currentTheme.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val splashProgress by viewModel.splashProgress.collectAsStateWithLifecycle()
    val isSplashFinished by viewModel.isSplashFinished.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val inAppNotification by viewModel.inAppNotification.collectAsStateWithLifecycle()
    val isOnlineSync by viewModel.isOnlineSync.collectAsStateWithLifecycle()
    val isDeviceOnline by viewModel.isDeviceOnline.collectAsStateWithLifecycle()

    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val saleItems by viewModel.saleItems.collectAsStateWithLifecycle()
    val cashPayments by viewModel.cashPayments.collectAsStateWithLifecycle()
    val debts by viewModel.debts.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val lowStockInventory by viewModel.lowStockInventory.collectAsStateWithLifecycle()
    val topSoldInventory by viewModel.topSoldInventory.collectAsStateWithLifecycle()
    val leastSoldInventory by viewModel.leastSoldInventory.collectAsStateWithLifecycle()
    val supabaseSyncState by viewModel.supabaseSyncState.collectAsStateWithLifecycle()

    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (currentTab != 0) {
            viewModel.setTab(0)
        } else {
            showExitDialog = true
        }
    }

    if (showExitDialog) {
        CustomExitDialog(
            language = language,
            onConfirm = {
                showExitDialog = false
                (context as? Activity)?.finish()
            },
            onDismiss = { showExitDialog = false }
        )
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    GlassBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isSplashFinished) {
                SplashScreen(
                    progress = splashProgress,
                    language = language,
                    onProgressChange = { viewModel.setSplashProgressManual(it) },
                    onSkip = { viewModel.setSplashProgressManual(1.0f) }
                )
            } else if (currentUser == null) {
                LoginScreen(
                    language = language,
                    isOnline = isDeviceOnline,
                    onLogin = { name, code -> viewModel.loginWithCredentials(name, code) },
                    onDemoLogin = { role -> viewModel.loginDemo(role) },
                    onLanguageChange = { viewModel.setLanguage(it) }
                )
            } else {
                val isAdminOrManager = currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.MANAGER
                val effectiveTab = if (!isAdminOrManager && currentTab > 2) 0 else currentTab
                val isAdmin = currentUser?.role == UserRole.ADMIN

                val navItems = if (isAdminOrManager) {
                    listOf(
                        GlassNavItem(
                            label = StringsProvider.get("nav_add_daily", language),
                            icon = Icons.Default.AddShoppingCart,
                            selected = effectiveTab == 0,
                            onClick = { viewModel.setTab(0) }
                        ),
                        GlassNavItem(
                            label = StringsProvider.get("nav_debtors", language),
                            icon = Icons.Default.AccountBalanceWallet,
                            selected = effectiveTab == 1,
                            onClick = { viewModel.setTab(1) }
                        ),
                        GlassNavItem(
                            label = StringsProvider.get("nav_customers", language),
                            icon = Icons.Default.Groups,
                            selected = effectiveTab == 2,
                            onClick = { viewModel.setTab(2) }
                        ),
                        GlassNavItem(
                            label = if (isAdmin) StringsProvider.get("nav_admin", language) else StringsProvider.get("nav_manager_dashboard", language),
                            icon = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.ManageAccounts,
                            selected = effectiveTab == 3,
                            onClick = { viewModel.setTab(3) }
                        ),
                        GlassNavItem(
                            label = StringsProvider.get("nav_settings", language),
                            icon = Icons.Default.Settings,
                            selected = effectiveTab == 4,
                            onClick = { viewModel.setTab(4) }
                        )
                    )
                } else {
                    listOf(
                        GlassNavItem(
                            label = StringsProvider.get("nav_my_account", language),
                            icon = Icons.Default.ReceiptLong,
                            selected = effectiveTab == 0,
                            onClick = { viewModel.setTab(0) }
                        ),
                        GlassNavItem(
                            label = StringsProvider.get("nav_my_purchases", language),
                            icon = Icons.Default.ShoppingBag,
                            selected = effectiveTab == 1,
                            onClick = { viewModel.setTab(1) }
                        ),
                        GlassNavItem(
                            label = StringsProvider.get("nav_settings", language),
                            icon = Icons.Default.Settings,
                            selected = effectiveTab == 2,
                            onClick = { viewModel.setTab(2) }
                        )
                    )
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        FloatingGlassNavBar(items = navItems)
                    }
                ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    if (isAdminOrManager) {
                        when (effectiveTab) {
                            0 -> AddItemDailyListScreen(
                                language = language,
                                currentUser = currentUser,
                                customers = customers,
                                saleItems = saleItems,
                                cashPayments = cashPayments,
                                onAddItem = { cId, cName, name, price, yr, mo, day, hr, min, isAm, det ->
                                    viewModel.addSaleItem(cId, cName, name, price, yr, mo, day, hr, min, isAm, det)
                                },
                                onStatusChange = { itemId, status, active ->
                                    viewModel.updateItemStatus(itemId, status, active)
                                },
                                onRecordPayment = { cId, cName, amt, note, dateStr ->
                                    viewModel.recordCashPayment(cId, cName, amt, note, dateStr)
                                },
                                onUpdateItem = { viewModel.updateSaleItem(it) },
                                onDeleteItem = { viewModel.deleteSaleItem(it) },
                                onDeletePayment = { viewModel.deletePayment(it) }
                            )
                            1 -> DebtorsScreen(
                                language = language,
                                currentUser = currentUser,
                                customers = customers,
                                debts = debts,
                                onAddDebt = { name, amt, reason, dateStr, timeStr ->
                                    viewModel.addDebtRecord(name, amt, reason, dateStr, timeStr)
                                },
                                onToggleSettlement = { id, settled, reason ->
                                    viewModel.updateDebtSettlement(id, settled, reason)
                                },
                                onUpdateDebt = { viewModel.updateDebtRecord(it) },
                                onDeleteDebt = { viewModel.deleteDebt(it) }
                            )
                            2 -> CustomerManagementScreen(
                                language = language,
                                currentUser = currentUser,
                                customers = customers,
                                saleItems = saleItems,
                                cashPayments = cashPayments,
                                debts = debts,
                                onUpdateCustomer = { viewModel.updateCustomer(it) },
                                onDeleteCustomer = { viewModel.deleteCustomer(it) }
                            )
                            3 -> AdminDashboardScreen(
                                language = language,
                                currentUser = currentUser,
                                isDeviceOnline = isDeviceOnline,
                                customers = customers,
                                saleItems = saleItems,
                                cashPayments = cashPayments,
                                debts = debts,
                                inventory = inventory,
                                lowStockInventory = lowStockInventory,
                                topSoldInventory = topSoldInventory,
                                leastSoldInventory = leastSoldInventory,
                                supabaseSyncState = supabaseSyncState,
                                onSyncToSupabase = { viewModel.syncToSupabase() },
                                onSyncFromSupabase = { viewModel.syncFromSupabase() },
                                onTestSupabase = { cb -> viewModel.testSupabaseConnection(cb) },
                                onRegisterCustomer = { name, phone, addr, code ->
                                    viewModel.registerNewCustomer(name, phone, addr, code)
                                },
                                onAddInventory = { name, qty, min, price ->
                                    viewModel.addInventoryItem(name, qty, min, price)
                                },
                                onUpdateInventory = { viewModel.updateInventoryItem(it) },
                                onDeleteInventory = { viewModel.deleteInventoryItem(it) }
                            )
                            4 -> SettingsScreen(
                                language = language,
                                currentTheme = currentTheme,
                                isDarkMode = isDarkMode,
                                isOnlineSync = isOnlineSync,
                                currentUser = currentUser,
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setTheme(it) },
                                onToggleDarkMode = { viewModel.toggleDarkMode() },
                                onToggleSyncMode = { viewModel.toggleSyncMode() },
                                onBackupJson = { viewModel.createFullBackupJson() },
                                onSaveBackupFile = { ctx -> viewModel.saveBackupToStorage(ctx) },
                                onRestoreJson = { viewModel.restoreFromJson(it) },
                                onLogout = { viewModel.logout() }
                            )
                        }
                    } else {
                        when (effectiveTab) {
                            0 -> CustomerManagementScreen(
                                language = language,
                                currentUser = currentUser,
                                customers = customers,
                                saleItems = saleItems,
                                cashPayments = cashPayments,
                                debts = debts,
                                onUpdateCustomer = { viewModel.updateCustomer(it) },
                                onDeleteCustomer = { viewModel.deleteCustomer(it) }
                            )
                            1 -> AddItemDailyListScreen(
                                language = language,
                                currentUser = currentUser,
                                customers = customers,
                                saleItems = saleItems,
                                cashPayments = cashPayments,
                                onAddItem = { cId, cName, name, price, yr, mo, day, hr, min, isAm, det ->
                                    viewModel.addSaleItem(cId, cName, name, price, yr, mo, day, hr, min, isAm, det)
                                },
                                onStatusChange = { itemId, status, active ->
                                    viewModel.updateItemStatus(itemId, status, active)
                                },
                                onRecordPayment = { cId, cName, amt, note, dateStr ->
                                    viewModel.recordCashPayment(cId, cName, amt, note, dateStr)
                                },
                                onUpdateItem = { viewModel.updateSaleItem(it) },
                                onDeleteItem = { viewModel.deleteSaleItem(it) },
                                onDeletePayment = { viewModel.deletePayment(it) }
                            )
                            2 -> SettingsScreen(
                                language = language,
                                currentTheme = currentTheme,
                                isDarkMode = isDarkMode,
                                isOnlineSync = isOnlineSync,
                                currentUser = currentUser,
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setTheme(it) },
                                onToggleDarkMode = { viewModel.toggleDarkMode() },
                                onToggleSyncMode = { viewModel.toggleSyncMode() },
                                onBackupJson = { viewModel.createFullBackupJson() },
                                onSaveBackupFile = { ctx -> viewModel.saveBackupToStorage(ctx) },
                                onRestoreJson = { viewModel.restoreFromJson(it) },
                                onLogout = { viewModel.logout() }
                            )
                            else -> CustomerManagementScreen(
                                language = language,
                                currentUser = currentUser,
                                customers = customers,
                                saleItems = saleItems,
                                cashPayments = cashPayments,
                                debts = debts,
                                onUpdateCustomer = { viewModel.updateCustomer(it) },
                                onDeleteCustomer = { viewModel.deleteCustomer(it) }
                            )
                        }
                    }
                }
            }
        }

            // Animated Frosted Glass In-App Notification Banner
            AnimatedVisibility(
                visible = inAppNotification != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                val toastShape = RoundedCornerShape(22.dp)
                Surface(
                    shape = toastShape,
                    color = if (isDark) Color(0x38FFFFFF) else Color(0xB8FFFFFF),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDark) 0.58f else 0.98f),
                                primary.copy(alpha = 0.55f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .shadow(16.dp, toastShape, spotColor = primary.copy(alpha = 0.35f))
                        .clip(toastShape)
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    if (isDark) {
                                        listOf(Color(0x55122038), primary.copy(alpha = 0.22f))
                                    } else {
                                        listOf(Color.White.copy(alpha = 0.85f), primary.copy(alpha = 0.14f))
                                    }
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OfflineAnimatedIcon(
                            assetName = "icon_success_check",
                            size = 24.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = inAppNotification ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

