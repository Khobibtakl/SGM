package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CashPaymentEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DebtRecordEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.model.AppLanguage
import com.example.model.CurrentUser
import com.example.model.ItemStatus
import com.example.model.StringsProvider
import com.example.model.UserRole
import com.example.service.DocumentExportHelper
import com.example.ui.components.AnimatedEmptyState
import com.example.ui.components.BentoMetricTile
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeader
import com.example.ui.theme.*

@Composable
fun CustomerManagementScreen(
    language: AppLanguage,
    currentUser: CurrentUser?,
    customers: List<CustomerEntity>,
    saleItems: List<SaleItemEntity>,
    cashPayments: List<CashPaymentEntity>,
    debts: List<DebtRecordEntity>,
    onUpdateCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit
) {
    val context = LocalContext.current
    var selectedCustomerId by remember(customers) { mutableStateOf(customers.firstOrNull()?.id) }
    var searchQuery by remember { mutableStateOf("") }
    var editCustomerDialog by remember { mutableStateOf<CustomerEntity?>(null) }
    var statementTab by remember { mutableIntStateOf(0) } // 0=Items, 1=Payments, 2=Debts

    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isManager = currentUser?.role == UserRole.MANAGER
    val isCustomer = currentUser?.role == UserRole.CUSTOMER
    val isAdminOrManager = isAdmin || isManager
    var customerToDelete by remember { mutableStateOf<CustomerEntity?>(null) }

    val filteredCustomers = remember(customers, searchQuery, isCustomer, currentUser) {
        if (isCustomer) {
            emptyList()
        } else if (searchQuery.isBlank()) {
            customers
        } else {
            customers.filter { it.name.contains(searchQuery, ignoreCase = true) || it.phone.contains(searchQuery) }
        }
    }

    val activeCustomer = remember(customers, selectedCustomerId, isCustomer, currentUser) {
        if (isCustomer) {
            customers.firstOrNull { it.id == currentUser?.id }
                ?: customers.firstOrNull { it.loginCode.isNotBlank() && it.loginCode.equals(currentUser?.loginCode, ignoreCase = true) }
                ?: customers.firstOrNull { it.name.equals(currentUser?.name, ignoreCase = true) }
        } else {
            customers.firstOrNull { it.id == selectedCustomerId } ?: customers.firstOrNull()
        }
    }

    val customerItems = remember(saleItems, activeCustomer) {
        if (activeCustomer == null) emptyList()
        else saleItems.filter { it.customerId == activeCustomer.id }
    }

    val customerPayments = remember(cashPayments, activeCustomer) {
        if (activeCustomer == null) emptyList()
        else cashPayments.filter { it.customerId == activeCustomer.id }
    }

    val customerDebts = remember(debts, activeCustomer) {
        if (activeCustomer == null) emptyList()
        else debts.filter { it.customerName.equals(activeCustomer.name, ignoreCase = true) }
    }

    val totalSpent = remember(customerItems) { customerItems.sumOf { it.itemPrice } }
    val totalPaid = remember(customerPayments) { customerPayments.sumOf { it.amount } }
    val totalOutstandingDebt = remember(customerDebts) { customerDebts.filter { !it.isSettled }.sumOf { it.debtAmount } }
    val remainingBalance = remember(totalSpent, totalPaid, totalOutstandingDebt) {
        (totalSpent - totalPaid) + totalOutstandingDebt
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        GlassHeader(
            title = if (isAdminOrManager) StringsProvider.get("customer_mgmt_title", language) else StringsProvider.get("my_account_title", language),
            subtitle = when (currentUser?.role) {
                UserRole.ADMIN -> "${activeCustomer?.name ?: currentUser.name} • ${StringsProvider.get("role_admin_badge", language)}"
                UserRole.MANAGER -> "${activeCustomer?.name ?: currentUser.name} • ${StringsProvider.get("role_manager_badge", language)}"
                UserRole.CUSTOMER -> "${activeCustomer?.name ?: currentUser.name} • ${StringsProvider.get("role_customer_badge", language)}"
                null -> activeCustomer?.name ?: StringsProvider.get("app_name", language)
            },
            animatedAsset = "icon_customers_group",
            userInitials = activeCustomer?.name?.take(2)?.uppercase() ?: (currentUser?.name?.take(2)?.uppercase() ?: "CU")
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Customer Selector & Search (ADMIN & MANAGER ONLY)
            if (isAdminOrManager) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(StringsProvider.get("search", language)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = StringsProvider.get("clear_search", language))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                // Scrollable Customer Chips List
                item {
                    if (filteredCustomers.isEmpty()) {
                        Text(
                            text = StringsProvider.get("no_customers_found", language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredCustomers) { cust ->
                                val isSelected = cust.id == activeCustomer?.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCustomerId = cust.id },
                                    label = { Text(cust.name, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Assistant Manager Limited Access Banner
            if (isManager) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BentoAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, BentoAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BentoAmber)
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

            if (activeCustomer != null) {
                // CUSTOMER PROFILE CARD (BENTO STYLE)
                item {
                    val initials = activeCustomer.name.take(2).uppercase().ifBlank { "CU" }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2563EB).copy(alpha = 0.15f))
                                        .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = BentoBlueAccent,
                                        fontSize = 16.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = activeCustomer.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.3).sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = activeCustomer.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BentoBlueAccent
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isAdminOrManager) {
                                    IconButton(onClick = { editCustomerDialog = activeCustomer }) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Customer",
                                            tint = BentoBlueAccent
                                        )
                                    }
                                }
                                if (isAdmin) {
                                    IconButton(onClick = { customerToDelete = activeCustomer }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete Customer",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "📍 " + activeCustomer.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Privacy Rule: Customer code and username visible ONLY to Admin and Manager accounts
                        Spacer(modifier = Modifier.height(10.dp))
                        if (isAdminOrManager) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "🔑 " + StringsProvider.get("customer_code", language) + ": ${activeCustomer.loginCode}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BentoBlueAccent
                                    )
                                    Text(
                                        text = "👤 @${activeCustomer.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "🔒 " + StringsProvider.get("privacy_protected", language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(14.dp))

                        // TOTAL EXPENSES SUMMARY SECTION (2x2 BENTO TILES)
                        Text(
                            text = StringsProvider.get("financial_summary", language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 11.sp
                            ),
                            color = BentoBlueAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BentoMetricTile(
                                title = StringsProvider.get("total_spent", language),
                                value = "%,.0f".format(totalSpent),
                                unit = StringsProvider.get("afn", language),
                                badge = StringsProvider.get("total_badge", language),
                                badgeColor = BentoBlueAccent,
                                valueColor = BentoBlueAccent,
                                modifier = Modifier.weight(1f)
                            )
                            BentoMetricTile(
                                title = StringsProvider.get("total_paid", language),
                                value = "%,.0f".format(totalPaid),
                                unit = StringsProvider.get("afn", language),
                                badge = StringsProvider.get("paid_badge", language),
                                badgeColor = BentoEmerald,
                                valueColor = BentoEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BentoMetricTile(
                                title = StringsProvider.get("total_debt", language),
                                value = "%,.0f".format(totalOutstandingDebt),
                                unit = StringsProvider.get("afn", language),
                                badge = StringsProvider.get("unsettled_badge", language),
                                badgeColor = BentoAmber,
                                valueColor = BentoAmber,
                                modifier = Modifier.weight(1f)
                            )
                            BentoMetricTile(
                                title = StringsProvider.get("remaining_balance", language),
                                value = "%,.0f".format(remainingBalance),
                                unit = StringsProvider.get("afn", language),
                                badge = if (remainingBalance > 0) StringsProvider.get("due_badge", language) else StringsProvider.get("clear_badge", language),
                                badgeColor = if (remainingBalance > 0) BentoAmber else BentoEmerald,
                                valueColor = if (remainingBalance > 0) BentoAmber else BentoEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // DATA SHARING FEATURES: Word, PDF, Image Buttons
                        Text(
                            text = StringsProvider.get("export_statement", language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 11.sp
                            ),
                            color = BentoBlueAccent
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Word Button (.doc)
                            Button(
                                onClick = {
                                    DocumentExportHelper.shareWordInvoice(
                                        context,
                                        activeCustomer,
                                        customerItems,
                                        totalPaid,
                                        remainingBalance
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1E40AF),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(StringsProvider.get("share_word_btn", language), fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Bold)
                            }

                            // PDF Button (.pdf)
                            Button(
                                onClick = {
                                    DocumentExportHelper.sharePdfInvoice(
                                        context,
                                        activeCustomer,
                                        customerItems,
                                        totalPaid,
                                        remainingBalance
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFDC2626),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(StringsProvider.get("share_pdf_btn", language), fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Bold)
                            }

                            // Image Button (Branded visual receipt)
                            Button(
                                onClick = {
                                    DocumentExportHelper.shareImageInvoice(
                                        context,
                                        activeCustomer,
                                        customerItems,
                                        totalPaid,
                                        remainingBalance
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(StringsProvider.get("share_image_btn", language), fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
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

                // STATEMENT SECTION TABS (Purchases / Payments / Debts)
                item {
                    TabRow(
                        selectedTabIndex = statementTab,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    ) {
                        Tab(
                            selected = statementTab == 0,
                            onClick = { statementTab = 0 },
                            text = { Text("${StringsProvider.get("tab_items", language)} (${customerItems.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                        Tab(
                            selected = statementTab == 1,
                            onClick = { statementTab = 1 },
                            text = { Text("${StringsProvider.get("tab_payments", language)} (${customerPayments.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                        Tab(
                            selected = statementTab == 2,
                            onClick = { statementTab = 2 },
                            text = { Text("${StringsProvider.get("tab_debts", language)} (${customerDebts.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                    }
                }

                when (statementTab) {
                    0 -> {
                        if (customerItems.isEmpty()) {
                            item {
                                AnimatedEmptyState(
                                    message = StringsProvider.get("no_purchases_customer", language),
                                    assetName = "icon_empty_box"
                                )
                            }
                        } else {
                            items(customerItems) { item ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.itemName,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = (-0.3).sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (item.details.isNotBlank()) {
                                                Text(
                                                    text = item.details,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "📅 ${item.year}-${item.month}-${item.day} • ⏰ ${item.hour}:${if (item.minute < 10) "0${item.minute}" else item.minute} ${if (item.isAm) StringsProvider.get("am_label", language) else StringsProvider.get("pm_label", language)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (item.statusActive) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = BentoEmerald.copy(alpha = 0.15f),
                                                    border = BorderStroke(0.8.dp, BentoEmerald.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        text = "${StringsProvider.get("status_label", language)}: ${ItemStatus.fromCode(item.status)?.getTitle(language) ?: item.status}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = BentoEmerald,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "%,.0f".format(item.itemPrice),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = (-0.5).sp
                                                ),
                                                color = BentoEmerald
                                            )
                                            Text(
                                                text = StringsProvider.get("afn", language),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.5.sp,
                                                    fontSize = 9.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (customerPayments.isEmpty()) {
                            item {
                                AnimatedEmptyState(
                                    message = StringsProvider.get("no_cash_payments", language),
                                    assetName = "icon_wallet_debt"
                                )
                            }
                        } else {
                            items(customerPayments) { pay ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pay.note.ifBlank { StringsProvider.get("payments_history", language) },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "📅 ${pay.dateString}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "-%,.0f".format(pay.amount),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                                color = BentoEmerald
                                            )
                                            Text(
                                                text = StringsProvider.get("afn", language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (customerDebts.isEmpty()) {
                            item {
                                AnimatedEmptyState(
                                    message = StringsProvider.get("no_debts_customer", language),
                                    assetName = "icon_success_check"
                                )
                            }
                        } else {
                            items(customerDebts) { debt ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = debt.reasonDescription,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "📅 ${debt.dateString} • ⏰ ${debt.timeString}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (debt.isSettled) BentoEmerald.copy(alpha = 0.14f) else BentoAmber.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = if (debt.isSettled) StringsProvider.get("settled_label", language) else StringsProvider.get("unsettled_label", language),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (debt.isSettled) BentoEmerald else BentoAmber,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "%,.0f".format(debt.debtAmount),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                                color = if (debt.isSettled) BentoEmerald else BentoAmber
                                            )
                                            Text(
                                                text = StringsProvider.get("afn", language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Customer Modal (Admin / Manager Only)
    if (editCustomerDialog != null) {
        var editName by remember { mutableStateOf(editCustomerDialog!!.name) }
        var editPhone by remember { mutableStateOf(editCustomerDialog!!.phone) }
        var editAddress by remember { mutableStateOf(editCustomerDialog!!.address) }
        var editCode by remember { mutableStateOf(editCustomerDialog!!.loginCode) }

        AlertDialog(
            onDismissRequest = { editCustomerDialog = null },
            title = {
                Text(
                    text = StringsProvider.get("edit_customer_title", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(StringsProvider.get("customer_name", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text(StringsProvider.get("phone_number", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it },
                        label = { Text(StringsProvider.get("address", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCode,
                        onValueChange = { editCode = it },
                        label = { Text(StringsProvider.get("login_code_label", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateCustomer(
                        editCustomerDialog!!.copy(
                            name = editName,
                            phone = editPhone,
                            address = editAddress,
                            loginCode = editCode
                        )
                    )
                    editCustomerDialog = null
                }) {
                    Text(StringsProvider.get("save", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { editCustomerDialog = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }

    // Delete Customer Confirmation Dialog (Admin Only)
    if (customerToDelete != null && isAdmin) {
        val deletingCust = customerToDelete!!
        AlertDialog(
            onDismissRequest = { customerToDelete = null },
            title = {
                Text(
                    text = StringsProvider.get("delete_confirm_title", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "${StringsProvider.get("delete_customer_confirm", language)}\n\n• ${deletingCust.name} (${deletingCust.phone})",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer(deletingCust)
                        customerToDelete = null
                        if (selectedCustomerId == deletingCust.id) {
                            selectedCustomerId = customers.firstOrNull { it.id != deletingCust.id }?.id
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(StringsProvider.get("delete", language), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { customerToDelete = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }
}

