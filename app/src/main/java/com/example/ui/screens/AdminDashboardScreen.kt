package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CashPaymentEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DebtRecordEntity
import com.example.data.local.entity.InventoryEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.data.remote.supabase.SupabaseSyncState
import com.example.model.AppLanguage
import com.example.model.CurrentUser
import com.example.model.StringsProvider
import com.example.model.UserRole
import com.example.ui.components.AdvancedAnalyticsSection
import com.example.ui.components.AnimatedEmptyState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeader
import com.example.ui.components.OfflineAnimatedIcon
import com.example.ui.components.TopSellingInventoryChart
import com.example.ui.theme.BentoAmber
import com.example.ui.theme.BentoEmerald
import java.util.Calendar
import kotlin.random.Random

@Composable
fun AdminDashboardScreen(
    language: AppLanguage,
    currentUser: CurrentUser?,
    customers: List<CustomerEntity>,
    saleItems: List<SaleItemEntity>,
    cashPayments: List<CashPaymentEntity> = emptyList(),
    debts: List<DebtRecordEntity> = emptyList(),
    inventory: List<InventoryEntity>,
    lowStockInventory: List<InventoryEntity>,
    topSoldInventory: List<InventoryEntity>,
    leastSoldInventory: List<InventoryEntity>,
    supabaseSyncState: SupabaseSyncState = SupabaseSyncState.Idle,
    isDeviceOnline: Boolean = true,
    onSyncToSupabase: () -> Unit = {},
    onSyncFromSupabase: () -> Unit = {},
    onTestSupabase: ((Boolean) -> Unit) -> Unit = {},
    onRegisterCustomer: (String, String, String, String) -> Unit,
    onAddInventory: (String, Int, Int, Double) -> Unit,
    onUpdateInventory: ((InventoryEntity) -> Unit)? = null,
    onDeleteInventory: ((InventoryEntity) -> Unit)? = null
) {
    var newCustName by remember { mutableStateOf("") }
    var newCustPhone by remember { mutableStateOf("") }
    var newCustAddress by remember { mutableStateOf("") }
    var newCustCode by remember { mutableStateOf("SGM-${Random.nextInt(1000, 9999)}") }

    // Inventory dialogs
    var showAddInventoryDialog by remember { mutableStateOf(false) }
    var editingInventory by remember { mutableStateOf<InventoryEntity?>(null) }
    var deletingInventory by remember { mutableStateOf<InventoryEntity?>(null) }

    // Supabase test state
    var testResultText by remember { mutableStateOf<String?>(null) }
    var isTestingConnection by remember { mutableStateOf(false) }

    // Accurate Today's Sales Analytics Computation
    val todaySales = remember(saleItems) {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        saleItems
            .filter { it.year == year && it.month == month && it.day == day }
            .sumOf { it.itemPrice }
    }
    val avgDailySales = 8500.0
    val performanceText = if (todaySales >= 12000.0) {
        StringsProvider.get("sales_performance_high", language)
    } else if (todaySales >= 5000.0) {
        StringsProvider.get("sales_performance_normal", language)
    } else {
        StringsProvider.get("sales_performance_low", language)
    }

    val performanceColor = if (todaySales >= 12000.0) {
        BentoEmerald
    } else if (todaySales >= 5000.0) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }

    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isManager = currentUser?.role == UserRole.MANAGER
    val isAdminOrManager = isAdmin || isManager
    if (!isAdminOrManager) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = StringsProvider.get("access_denied_customer", language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        GlassHeader(
            title = if (isAdmin) StringsProvider.get("admin_dashboard_title", language) else StringsProvider.get("nav_manager_dashboard", language),
            subtitle = when (currentUser?.role) {
                UserRole.ADMIN -> "${currentUser.name} • ${StringsProvider.get("role_admin_badge", language)}"
                UserRole.MANAGER -> "${currentUser.name} • ${StringsProvider.get("role_manager_badge", language)}"
                else -> currentUser?.name ?: "System Administrator"
            },
            icon = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.ManageAccounts,
            animatedAsset = "icon_analytics_bars",
            userInitials = currentUser?.name?.take(2)?.uppercase() ?: "AD"
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ROLE-AWARE ACCESS SCOPE BANNER
            item {
                if (isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = StringsProvider.get("admin_full_access_desc", language),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BentoAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, BentoAmber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = BentoAmber,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = StringsProvider.get("manager_limited_access_desc", language),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // SUPABASE CLOUD SYNC BENTO CARD
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        (if (isDeviceOnline) BentoEmerald else BentoAmber).copy(alpha = 0.16f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                OfflineAnimatedIcon(
                                    assetName = if (isDeviceOnline) "icon_cloud_sync" else "icon_offline_shield",
                                    size = 28.dp,
                                    contentDescription = StringsProvider.get("supabase_title", language)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = StringsProvider.get("supabase_title", language),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (supabaseSyncState) {
                                        is SupabaseSyncState.Syncing -> StringsProvider.get("syncing_status", language)
                                        is SupabaseSyncState.Success -> "${StringsProvider.get("last_synced", language)}: ${supabaseSyncState.result.message}"
                                        is SupabaseSyncState.Error -> "${StringsProvider.get("sync_error", language)}: ${supabaseSyncState.errorMessage}"
                                        is SupabaseSyncState.Idle -> if (isDeviceOnline) {
                                            StringsProvider.get("supabase_ready_check", language)
                                        } else {
                                            StringsProvider.get("offline_status_local", language)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (supabaseSyncState) {
                                        is SupabaseSyncState.Error -> MaterialTheme.colorScheme.error
                                        is SupabaseSyncState.Syncing -> MaterialTheme.colorScheme.primary
                                        is SupabaseSyncState.Success -> BentoEmerald
                                        is SupabaseSyncState.Idle -> if (isDeviceOnline) MaterialTheme.colorScheme.primary else BentoAmber
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (supabaseSyncState is SupabaseSyncState.Syncing) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = BentoEmerald,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncToSupabase,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BentoEmerald, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                StringsProvider.get("supabase_push_btn", language),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onSyncFromSupabase,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                StringsProvider.get("supabase_pull_btn", language),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                isTestingConnection = true
                                testResultText = null
                                onTestSupabase { isOk ->
                                    isTestingConnection = false
                                    testResultText = if (isOk) {
                                        StringsProvider.get("supabase_connected", language)
                                    } else {
                                        StringsProvider.get("supabase_offline", language)
                                    }
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Sensors, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isTestingConnection) StringsProvider.get("testing", language) else (testResultText ?: StringsProvider.get("supabase_test_conn", language)),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // ADVANCED ANALYTICS & MONTHLY REPORTS SECTION
            item {
                AdvancedAnalyticsSection(
                    language = language,
                    currentUser = currentUser,
                    customers = customers,
                    saleItems = saleItems,
                    cashPayments = cashPayments,
                    debts = debts
                )
            }

            // FLAGSHIP TOP-SELLING INVENTORY CHART COMPONENT
            item {
                TopSellingInventoryChart(
                    saleItems = saleItems,
                    inventory = inventory,
                    language = language
                )
            }

            // REGISTER NEW CUSTOMER (Admin & Manager Only - 4 Fields)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = StringsProvider.get("add_new_customer", language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Field 1: Name
                    OutlinedTextField(
                        value = newCustName,
                        onValueChange = { newCustName = it },
                        label = { Text("1. " + StringsProvider.get("username_or_name", language) + " *") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Field 2: Phone Number
                    OutlinedTextField(
                        value = newCustPhone,
                        onValueChange = { newCustPhone = it },
                        label = { Text("2. " + StringsProvider.get("phone_label", language) + " *") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Field 3: Address
                    OutlinedTextField(
                        value = newCustAddress,
                        onValueChange = { newCustAddress = it },
                        label = { Text("3. " + StringsProvider.get("address_label", language) + " *") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Field 4: Unique Application Login Code + Generate Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCustCode,
                            onValueChange = { newCustCode = it },
                            label = { Text("4. " + StringsProvider.get("customer_code", language) + " *") },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedButton(
                            onClick = { newCustCode = "SGM-${Random.nextInt(1000, 9999)}" },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text(StringsProvider.get("gen_code", language), fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            if (newCustName.isNotBlank() && newCustPhone.isNotBlank() && newCustCode.isNotBlank()) {
                                onRegisterCustomer(
                                    newCustName,
                                    newCustPhone,
                                    newCustAddress.ifBlank { "Spin Ghar Mobile Customer" },
                                    newCustCode
                                )
                                newCustName = ""
                                newCustPhone = ""
                                newCustAddress = ""
                                newCustCode = "SGM-${Random.nextInt(1000, 9999)}"
                            }
                        },
                        enabled = newCustName.isNotBlank() && newCustPhone.isNotBlank() && newCustCode.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = StringsProvider.get("save", language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Daily Sales Comparison
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = StringsProvider.get("daily_comparison", language),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${StringsProvider.get("todays_volume", language)}: ${todaySales.toInt()} ${StringsProvider.get("afn", language)} (${StringsProvider.get("target_label", language)}: ${avgDailySales.toInt()} ${StringsProvider.get("afn", language)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = performanceText,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = performanceColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(performanceColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (todaySales >= avgDailySales) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = performanceColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Inventory & Low Stock Alerts (Full list with quick adjust, edit, and Admin delete)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            OfflineAnimatedIcon(
                                assetName = "icon_inventory_box",
                                size = 26.dp,
                                contentDescription = StringsProvider.get("inventory_status", language)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = StringsProvider.get("inventory_status", language),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${StringsProvider.get("all_inventory_items", language)}: ${inventory.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { showAddInventoryDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(StringsProvider.get("add_item_short", language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (lowStockInventory.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OfflineAnimatedIcon(
                                        assetName = "icon_warning_alert",
                                        size = 22.dp,
                                        contentDescription = StringsProvider.get("low_stock_warning", language)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = StringsProvider.get("low_stock_warning", language),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                lowStockInventory.forEach { l ->
                                    Text(
                                        text = "• ${l.name}: ${l.stockQuantity} ${StringsProvider.get("only_left_warning", language)} (${StringsProvider.get("low_stock_threshold", language)}: ${l.minThreshold})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (inventory.isEmpty()) {
                        AnimatedEmptyState(
                            assetName = "icon_empty_box",
                            message = StringsProvider.get("inventory_empty", language),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    } else {
                        inventory.forEachIndexed { idx, inv ->
                            val isLow = inv.stockQuantity <= inv.minThreshold
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inv.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${inv.unitPrice.toInt()} ${StringsProvider.get("afn", language)} • ${StringsProvider.get("sold_count_label", language)}: ${inv.soldCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Badge(
                                        containerColor = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            "${inv.stockQuantity} ${StringsProvider.get("in_stock_label", language)}",
                                            color = if (isLow) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onUpdateInventory != null) {
                                        IconButton(
                                            onClick = {
                                                val nextQty = (inv.stockQuantity - 1).coerceAtLeast(0)
                                                onUpdateInventory(inv.copy(stockQuantity = nextQty))
                                            },
                                            enabled = inv.stockQuantity > 0
                                        ) {
                                            Icon(
                                                Icons.Default.RemoveCircleOutline,
                                                contentDescription = "Decrease stock",
                                                tint = if (inv.stockQuantity > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onUpdateInventory(inv.copy(stockQuantity = inv.stockQuantity + 1))
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.AddCircleOutline,
                                                contentDescription = "Increase stock",
                                                tint = BentoEmerald,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(onClick = { editingInventory = inv }) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = StringsProvider.get("edit_inventory_item", language),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (isAdmin && onDeleteInventory != null) {
                                        IconButton(onClick = { deletingInventory = inv }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = StringsProvider.get("delete", language),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < inventory.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = StringsProvider.get("shop_address", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showAddInventoryDialog) {
        var invName by remember { mutableStateOf("") }
        var invQty by remember { mutableStateOf("10") }
        var invMin by remember { mutableStateOf("5") }
        var invPrice by remember { mutableStateOf("500") }

        AlertDialog(
            onDismissRequest = { showAddInventoryDialog = false },
            title = { Text(StringsProvider.get("add_inventory_item", language)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = invName, onValueChange = { invName = it }, label = { Text(StringsProvider.get("item_name", language)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = invQty, onValueChange = { invQty = it.filter { ch -> ch.isDigit() } }, label = { Text(StringsProvider.get("stock_quantity", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = invMin, onValueChange = { invMin = it.filter { ch -> ch.isDigit() } }, label = { Text(StringsProvider.get("low_stock_threshold", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = invPrice, onValueChange = { invPrice = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text(StringsProvider.get("price_afn", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (invName.isNotBlank()) {
                        onAddInventory(
                            invName.trim(),
                            invQty.toIntOrNull() ?: 10,
                            invMin.toIntOrNull() ?: 5,
                            invPrice.toDoubleOrNull() ?: 0.0
                        )
                        showAddInventoryDialog = false
                    }
                }) {
                    Text(StringsProvider.get("save", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddInventoryDialog = false }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }

    editingInventory?.let { item ->
        var editName by remember(item.id) { mutableStateOf(item.name) }
        var editQty by remember(item.id) { mutableStateOf(item.stockQuantity.toString()) }
        var editMin by remember(item.id) { mutableStateOf(item.minThreshold.toString()) }
        var editSold by remember(item.id) { mutableStateOf(item.soldCount.toString()) }
        var editPrice by remember(item.id) { mutableStateOf(item.unitPrice.toInt().toString()) }

        AlertDialog(
            onDismissRequest = { editingInventory = null },
            title = { Text(StringsProvider.get("edit_inventory_item", language)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text(StringsProvider.get("item_name", language)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editQty, onValueChange = { editQty = it.filter { ch -> ch.isDigit() } }, label = { Text(StringsProvider.get("stock_quantity", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editMin, onValueChange = { editMin = it.filter { ch -> ch.isDigit() } }, label = { Text(StringsProvider.get("low_stock_threshold", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editSold, onValueChange = { editSold = it.filter { ch -> ch.isDigit() } }, label = { Text(StringsProvider.get("sold_count_label", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPrice, onValueChange = { editPrice = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text(StringsProvider.get("price_afn", language)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editName.isNotBlank()) {
                        onUpdateInventory?.invoke(
                            item.copy(
                                name = editName.trim(),
                                stockQuantity = editQty.toIntOrNull() ?: item.stockQuantity,
                                minThreshold = editMin.toIntOrNull() ?: item.minThreshold,
                                soldCount = editSold.toIntOrNull() ?: item.soldCount,
                                unitPrice = editPrice.toDoubleOrNull() ?: item.unitPrice
                            )
                        )
                        editingInventory = null
                    }
                }) {
                    Text(StringsProvider.get("save", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingInventory = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }

    deletingInventory?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingInventory = null },
            title = { Text(StringsProvider.get("delete", language), fontWeight = FontWeight.Bold) },
            text = {
                Text("${StringsProvider.get("delete_inventory_confirm", language)}\n\n${item.name}")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInventory?.invoke(item)
                        deletingInventory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(StringsProvider.get("delete", language), color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingInventory = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }
}

