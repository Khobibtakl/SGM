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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CashPaymentEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.model.AppLanguage
import com.example.model.CurrentUser
import com.example.model.ItemStatus
import com.example.model.StringsProvider
import com.example.model.UserRole
import com.example.ui.components.AnimatedEmptyState
import com.example.ui.components.BentoHeroCard
import com.example.ui.components.BentoMetricTile
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeader
import com.example.ui.components.OfflineAnimatedIcon
import com.example.ui.theme.*
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemDailyListScreen(
    language: AppLanguage,
    currentUser: CurrentUser?,
    customers: List<CustomerEntity>,
    saleItems: List<SaleItemEntity>,
    cashPayments: List<CashPaymentEntity> = emptyList(),
    onAddItem: (Long, String, String, Double, Int, Int, Int, Int, Int, Boolean, String) -> Unit,
    onStatusChange: (Long, ItemStatus, Boolean) -> Unit,
    onRecordPayment: (Long, String, Double, String, String) -> Unit,
    onUpdateItem: ((SaleItemEntity) -> Unit)? = null,
    onDeleteItem: (SaleItemEntity) -> Unit,
    onDeletePayment: ((CashPaymentEntity) -> Unit)? = null
) {
    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isManager = currentUser?.role == UserRole.MANAGER
    val isAdminOrManager = isAdmin || isManager
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    // Current date & time defaults
    val cal = Calendar.getInstance()
    var selectedCustomer by remember(customers) { mutableStateOf(customers.firstOrNull()) }
    var customerDropdownExpanded by remember { mutableStateOf(false) }

    var itemName by remember { mutableStateOf("") }
    var itemPriceText by remember { mutableStateOf("") }
    var detailsText by remember { mutableStateOf("") }

    // Date Selectors: Year (2026 to 2030), Month (1 to 12), Day (1 to 31)
    val availableYears = (2026..2030).toList()
    var selectedYear by remember { mutableIntStateOf(cal.get(Calendar.YEAR).coerceIn(2026, 2030)) }
    var selectedMonth by remember { mutableIntStateOf(cal.get(Calendar.MONTH) + 1) }
    var selectedDay by remember { mutableIntStateOf(cal.get(Calendar.DAY_OF_MONTH)) }

    // Time Section: Auto vs Manual 12-hour format
    var isAutoTime by remember { mutableStateOf(true) }
    var selectedHour by remember {
        val h = cal.get(Calendar.HOUR)
        mutableIntStateOf(if (h == 0) 12 else h)
    }
    var selectedMinute by remember { mutableIntStateOf(cal.get(Calendar.MINUTE)) }
    var isAm by remember { mutableStateOf(cal.get(Calendar.AM_PM) == Calendar.AM) }

    // Cash Payment Section
    var cashReceivedAmount by remember { mutableStateOf("") }
    var cashReceivedNote by remember { mutableStateOf("") }
    var paymentToDelete by remember { mutableStateOf<CashPaymentEntity?>(null) }

    // Selected item for status popup dialog, edit dialog, or delete confirm
    var itemForStatusDialog by remember { mutableStateOf<SaleItemEntity?>(null) }
    var itemForEditDialog by remember { mutableStateOf<SaleItemEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<SaleItemEntity?>(null) }

    val displayedSaleItems = remember(saleItems, currentUser) {
        if (currentUser?.role == UserRole.CUSTOMER) {
            saleItems.filter {
                (currentUser.id > 0L && it.customerId == currentUser.id) ||
                    it.customerName.equals(currentUser.name, ignoreCase = true)
            }
        } else {
            saleItems
        }
    }

    val totalDaySales = remember(displayedSaleItems) {
        displayedSaleItems.sumOf { it.itemPrice }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        GlassHeader(
            title = if (isAdminOrManager) StringsProvider.get("nav_add_daily", language) else StringsProvider.get("my_purchases_title", language),
            subtitle = when (currentUser?.role) {
                UserRole.ADMIN -> "${currentUser.name} • ${StringsProvider.get("role_admin_badge", language)}"
                UserRole.MANAGER -> "${currentUser.name} • ${StringsProvider.get("role_manager_badge", language)}"
                UserRole.CUSTOMER -> "${currentUser.name} • ${StringsProvider.get("role_customer_badge", language)}"
                null -> StringsProvider.get("app_name", language)
            },
            animatedAsset = "icon_sales_cart",
            userInitials = currentUser?.name?.take(2)?.uppercase() ?: "SG"
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Customer Notice if restricted
            if (!isAdminOrManager) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BentoBlueAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, BentoBlueAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = BentoBlueAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = StringsProvider.get("customer_no_add_permission", language),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            } else if (isManager) {
                // Assistant Manager Limited Access Banner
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

            // BENTO GRID HERO & STATS ROW
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoMetricTile(
                        title = if (isAdminOrManager) StringsProvider.get("total_sales", language).ifBlank { "Daily Sales" } else StringsProvider.get("my_total_purchases", language),
                        value = "%,.0f".format(totalDaySales),
                        unit = StringsProvider.get("afn_total", language),
                        badge = "▲ ${displayedSaleItems.size} " + StringsProvider.get("items_badge", language),
                        badgeColor = BentoEmerald,
                        valueColor = BentoEmerald,
                        modifier = Modifier.weight(1f)
                    )

                    if (isAdminOrManager) {
                        BentoMetricTile(
                            title = StringsProvider.get("registered_customers", language).ifBlank { "Customers" },
                            value = "${customers.size}",
                            unit = StringsProvider.get("active_accounts", language),
                            badge = StringsProvider.get("synced_badge", language),
                            badgeColor = BentoBlueAccent,
                            valueColor = BentoBlueAccent,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        BentoMetricTile(
                            title = StringsProvider.get("my_items_count", language),
                            value = "${displayedSaleItems.size}",
                            unit = StringsProvider.get("items_badge", language),
                            badge = StringsProvider.get("verified", language),
                            badgeColor = BentoBlueAccent,
                            valueColor = BentoBlueAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // SECTION 1: Item Details Entry Card (ADMIN & MANAGER ONLY)
            if (isAdminOrManager) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StringsProvider.get("select_customer", language).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 11.sp
                            ),
                            color = BentoBlueAccent
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = StringsProvider.get("step_1_2", language),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Customer Selector Dropdown
                    ExposedDropdownMenuBox(
                        expanded = customerDropdownExpanded,
                        onExpandedChange = { customerDropdownExpanded = !customerDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.name ?: StringsProvider.get("select_customer_hint", language),
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded) },
                            leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null, tint = BentoBlueAccent) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = customerDropdownExpanded,
                            onDismissRequest = { customerDropdownExpanded = false }
                        ) {
                            customers.forEach { cust ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(cust.name, fontWeight = FontWeight.Bold)
                                            Text(cust.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        selectedCustomer = cust
                                        customerDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Item Name (EditText)
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text(StringsProvider.get("item_name", language) + " *") },
                        leadingIcon = { Icon(Icons.Default.Smartphone, contentDescription = null, tint = BentoBlueAccent) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Item Price (EditText - Optional)
                    OutlinedTextField(
                        value = itemPriceText,
                        onValueChange = { itemPriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(StringsProvider.get("item_price", language) + " (AFN)") },
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = BentoEmerald) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Item Details / IMEI / Warranty Note (Previously missing UI field!)
                    OutlinedTextField(
                        value = detailsText,
                        onValueChange = { detailsText = it },
                        label = { Text(StringsProvider.get("item_details_hint", language)) },
                        leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null, tint = tertiary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // DATE SELECTION SECTION (2026 - 2030, Months 1..12, Days 1..31)
                    Text(
                        text = StringsProvider.get("date_section", language).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 11.sp
                        ),
                        color = BentoBlueAccent
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Year Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StringsProvider.get("year", language) + ": ",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.width(55.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(availableYears) { yr ->
                                FilterChip(
                                    selected = selectedYear == yr,
                                    onClick = { selectedYear = yr },
                                    label = { Text("$yr", fontSize = 12.sp, fontWeight = if (selectedYear == yr) FontWeight.Bold else FontWeight.Normal) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF2563EB),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Month Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StringsProvider.get("month", language) + ": ",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.width(55.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items((1..12).toList()) { m ->
                                FilterChip(
                                    selected = selectedMonth == m,
                                    onClick = { selectedMonth = m },
                                    label = { Text("M-$m", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF2563EB),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Day Selection (1 to 31)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StringsProvider.get("day", language) + ": ",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.width(55.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items((1..31).toList()) { d ->
                                FilterChip(
                                    selected = selectedDay == d,
                                    onClick = { selectedDay = d },
                                    label = { Text("$d", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // TIME & CLOCK SECTION (12-hour format, Auto / Manual)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StringsProvider.get("time_section", language).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 11.sp
                            ),
                            color = BentoBlueAccent
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isAutoTime) StringsProvider.get("auto_time", language) else StringsProvider.get("manual_time", language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = isAutoTime,
                                onCheckedChange = { isAutoTime = it },
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }

                    if (!isAutoTime) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Hour selector (1..12)
                            OutlinedTextField(
                                value = "$selectedHour",
                                onValueChange = {
                                    val v = it.toIntOrNull()
                                    if (v != null && v in 1..12) selectedHour = v
                                },
                                label = { Text(StringsProvider.get("hour", language)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Minute selector (0..59)
                            OutlinedTextField(
                                value = "$selectedMinute",
                                onValueChange = {
                                    val v = it.toIntOrNull()
                                    if (v != null && v in 0..59) selectedMinute = v
                                },
                                label = { Text(StringsProvider.get("minute", language)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // AM/PM Toggle
                            Button(
                                onClick = { isAm = !isAm },
                                modifier = Modifier.height(54.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAm) Color(0xFF2563EB) else Color(0xFF3B82F6)
                                )
                            ) {
                                Text(if (isAm) StringsProvider.get("am_label", language) else StringsProvider.get("pm_label", language), fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // ADD BUTTON (Bento Electric Blue)
                    Button(
                        onClick = {
                            if (itemName.isNotBlank() && selectedCustomer != null) {
                                val price = itemPriceText.toDoubleOrNull() ?: 0.0
                                val h = if (isAutoTime) {
                                    val nowH = Calendar.getInstance().get(Calendar.HOUR)
                                    if (nowH == 0) 12 else nowH
                                } else selectedHour

                                val m = if (isAutoTime) Calendar.getInstance().get(Calendar.MINUTE) else selectedMinute
                                val am = if (isAutoTime) Calendar.getInstance().get(Calendar.AM_PM) == Calendar.AM else isAm

                                onAddItem(
                                    selectedCustomer!!.id,
                                    selectedCustomer!!.name,
                                    itemName,
                                    price,
                                    selectedYear,
                                    selectedMonth,
                                    selectedDay,
                                    h,
                                    m,
                                    am,
                                    detailsText
                                )
                                itemName = ""
                                itemPriceText = ""
                                detailsText = ""
                            }
                        },
                        enabled = itemName.isNotBlank() && selectedCustomer != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2563EB),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = StringsProvider.get("add_item_btn", language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

            // SECTION 2: Cash Payment Entry & Account Deduction (ADMIN & MANAGER ONLY)
            if (isAdminOrManager) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = StringsProvider.get("cash_payment_section", language).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontSize = 11.sp
                                ),
                                color = BentoAmber
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BentoAmber.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = StringsProvider.get("deduction_badge", language),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                                    color = BentoAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = cashReceivedAmount,
                                onValueChange = { cashReceivedAmount = it },
                                label = { Text(StringsProvider.get("cash_amount_hint", language) + " (" + StringsProvider.get("afn", language) + ")") },
                                leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = BentoAmber) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = cashReceivedNote,
                            onValueChange = { cashReceivedNote = it },
                            label = { Text(StringsProvider.get("cash_note_hint", language)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val amt = cashReceivedAmount.toDoubleOrNull()
                                if (amt != null && amt > 0 && selectedCustomer != null) {
                                    val dateStr = "$selectedYear-$selectedMonth-$selectedDay"
                                    onRecordPayment(
                                        selectedCustomer!!.id,
                                        selectedCustomer!!.name,
                                        amt,
                                        cashReceivedNote.ifBlank { StringsProvider.get("deduct_payment_btn", language) },
                                        dateStr
                                    )
                                    cashReceivedAmount = ""
                                    cashReceivedNote = ""
                                }
                            },
                            enabled = cashReceivedAmount.isNotBlank() && selectedCustomer != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoAmber,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.PriceCheck, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = StringsProvider.get("deduct_payment_btn", language),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // SECTION 3: DAILY LIST HEADER
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = StringsProvider.get("daily_list_title", language).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 13.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF2563EB).copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, Color(0xFF3B82F6).copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${displayedSaleItems.size} " + StringsProvider.get("entries_count", language),
                            color = BentoBlueAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Recent Cash Payments History (Admin & Manager)
            if (isAdminOrManager && cashPayments.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = StringsProvider.get("recent_cash_payments", language).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp
                                ),
                                color = BentoEmerald
                            )
                            Text(
                                text = "${cashPayments.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = BentoEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        cashPayments.take(5).forEach { pay ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pay.customerName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${pay.dateString} • ${pay.note}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "-%,.0f %s".format(pay.amount, StringsProvider.get("afn", language)),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = BentoEmerald
                                    )
                                    if (isAdmin && onDeletePayment != null) {
                                        IconButton(onClick = { paymentToDelete = pay }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Payment",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        }
                    }
                }
            }

            if (displayedSaleItems.isEmpty()) {
                item {
                    AnimatedEmptyState(
                        message = StringsProvider.get("no_items_today", language),
                        assetName = "icon_empty_box"
                    )
                }
            } else {
                items(displayedSaleItems) { item ->
                    DailyItemCardButton(
                        item = item,
                        language = language,
                        canManage = isAdminOrManager,
                        canDelete = isAdmin,
                        onEdit = { itemForEditDialog = item },
                        onClickStatus = { itemForStatusDialog = item },
                        onDelete = { itemToDelete = item }
                    )
                }
            }
        }
    }

    // Delete Cash Payment Confirmation Dialog (Admin Only)
    if (paymentToDelete != null && isAdmin && onDeletePayment != null) {
        val targetPay = paymentToDelete!!
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = {
                Text(
                    text = StringsProvider.get("delete_confirm_title", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "${StringsProvider.get("delete_payment_confirm", language)}\n\n• ${targetPay.customerName}: ${"%,.0f".format(targetPay.amount)} ${StringsProvider.get("afn", language)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePayment(targetPay)
                        paymentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(StringsProvider.get("delete", language), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }

    // Delete Confirmation Dialog (Admin Only)
    if (itemToDelete != null && isAdmin) {
        val deletingItem = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = {
                Text(
                    text = StringsProvider.get("delete_confirm_title", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "${StringsProvider.get("delete_item_confirm", language)}\n\n• ${deletingItem.itemName} (${deletingItem.customerName})",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteItem(deletingItem)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(StringsProvider.get("delete", language), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }

    // Receipt Status 6-Options Selection Dialog
    if (itemForStatusDialog != null) {
        val targetItem = itemForStatusDialog!!
        AlertDialog(
            onDismissRequest = { itemForStatusDialog = null },
            title = {
                Text(
                    text = StringsProvider.get("receipt_status_title", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${StringsProvider.get("item_name", language)}: ${targetItem.itemName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Divider()

                    ItemStatus.entries.forEach { statusOption ->
                        val isSelected = targetItem.status == statusOption.code && targetItem.statusActive
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onStatusChange(targetItem.id, statusOption, !isSelected)
                                    itemForStatusDialog = null
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = statusOption.getTitle(language),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        onStatusChange(targetItem.id, statusOption, checked)
                                        itemForStatusDialog = null
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { itemForStatusDialog = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }
    // Edit Sale Item Dialog (ADMIN & MANAGER)
    if (itemForEditDialog != null && onUpdateItem != null) {
        val editingItem = itemForEditDialog!!
        var editItemName by remember { mutableStateOf(editingItem.itemName) }
        var editCustomerName by remember { mutableStateOf(editingItem.customerName) }
        var editPriceText by remember { mutableStateOf(editingItem.itemPrice.toString()) }
        var editDetails by remember { mutableStateOf(editingItem.details) }

        AlertDialog(
            onDismissRequest = { itemForEditDialog = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = BentoBlueAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = StringsProvider.get("edit_transaction_btn", language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editItemName,
                        onValueChange = { editItemName = it },
                        label = { Text(StringsProvider.get("item_name", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCustomerName,
                        onValueChange = { editCustomerName = it },
                        label = { Text(StringsProvider.get("customer_name", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPriceText,
                        onValueChange = { editPriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(StringsProvider.get("price_afn", language)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDetails,
                        onValueChange = { editDetails = it },
                        label = { Text(StringsProvider.get("details_note", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newPrice = editPriceText.toDoubleOrNull() ?: editingItem.itemPrice
                        onUpdateItem(
                            editingItem.copy(
                                itemName = editItemName,
                                customerName = editCustomerName,
                                itemPrice = newPrice,
                                details = editDetails
                            )
                        )
                        itemForEditDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White)
                ) {
                    Text(StringsProvider.get("save", language), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemForEditDialog = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }
}

@Composable
fun DailyItemCardButton(
    item: SaleItemEntity,
    language: AppLanguage,
    canManage: Boolean = true,
    canDelete: Boolean = false,
    onEdit: () -> Unit = {},
    onClickStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val currentStatusObj = ItemStatus.fromCode(item.status)
    val initials = item.customerName.take(2).uppercase().ifBlank { "AK" }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (canManage) onClickStatus else { {} }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Customer Initials Avatar Badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2563EB).copy(alpha = 0.15f))
                    .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = BentoBlueAccent,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.customerName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "📅 ${item.year}-${item.month}-${item.day}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "⏰ ${item.hour}:${if (item.minute < 10) "0${item.minute}" else item.minute} ${if (item.isAm) StringsProvider.get("am_label", language) else StringsProvider.get("pm_label", language)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Active Status Text Display
                if (item.statusActive && currentStatusObj != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BentoEmerald.copy(alpha = 0.15f),
                        border = BorderStroke(0.8.dp, BentoEmerald.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = BentoEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = currentStatusObj.getTitle(language),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BentoEmerald
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Price in Monospace Bento Badge + Checkbox + Delete
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                if (item.itemPrice > 0) {
                    Text(
                        text = "+%,.0f".format(item.itemPrice),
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

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canManage) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Checkbox(
                        checked = item.statusActive,
                        enabled = canManage,
                        onCheckedChange = { if (canManage) onClickStatus() }
                    )

                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

