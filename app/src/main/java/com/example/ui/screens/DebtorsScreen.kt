package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DebtRecordEntity
import com.example.model.AppLanguage
import com.example.model.CurrentUser
import com.example.model.StringsProvider
import com.example.model.UserRole
import com.example.ui.components.AnimatedEmptyState
import com.example.ui.components.BentoMetricTile
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHeader
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DebtorsScreen(
    language: AppLanguage,
    currentUser: CurrentUser?,
    customers: List<CustomerEntity>,
    debts: List<DebtRecordEntity>,
    onAddDebt: (String, Double, String, String, String) -> Unit,
    onToggleSettlement: (Long, Boolean, String) -> Unit,
    onUpdateDebt: ((DebtRecordEntity) -> Unit)? = null,
    onDeleteDebt: (DebtRecordEntity) -> Unit
) {
    val isAdmin = currentUser?.role == UserRole.ADMIN
    val isManager = currentUser?.role == UserRole.MANAGER
    val isAdminOrManager = isAdmin || isManager
    var customerName by remember { mutableStateOf("") }
    var debtAmountText by remember { mutableStateOf("") }
    var debtReason by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var editDebtDialog by remember { mutableStateOf<DebtRecordEntity?>(null) }
    var debtToDelete by remember { mutableStateOf<DebtRecordEntity?>(null) }

    val baseDebtsList = remember(debts, currentUser) {
        if (currentUser?.role == UserRole.CUSTOMER) {
            debts.filter {
                (currentUser.id > 0L && it.customerId == currentUser.id) ||
                    it.customerName.equals(currentUser.name, ignoreCase = true)
            }
        } else {
            debts
        }
    }

    val totalUnsettled = remember(baseDebtsList) {
        baseDebtsList.filter { !it.isSettled }.sumOf { it.debtAmount }
    }

    val settledCount = remember(baseDebtsList) {
        baseDebtsList.count { it.isSettled }
    }

    val filteredDebts = remember(baseDebtsList, searchQuery) {
        if (searchQuery.isBlank()) baseDebtsList
        else baseDebtsList.filter { it.customerName.contains(searchQuery, ignoreCase = true) || it.reasonDescription.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        GlassHeader(
            title = StringsProvider.get("debtors_title", language),
            subtitle = when (currentUser?.role) {
                UserRole.ADMIN -> "${currentUser.name} • ${StringsProvider.get("role_admin_badge", language)}"
                UserRole.MANAGER -> "${currentUser.name} • ${StringsProvider.get("role_manager_badge", language)}"
                UserRole.CUSTOMER -> "${currentUser.name} • ${StringsProvider.get("role_customer_badge", language)}"
                null -> StringsProvider.get("app_name", language)
            },
            animatedAsset = "icon_wallet_debt",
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

            // BENTO GRID METRICS ROW
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoMetricTile(
                        title = StringsProvider.get("unsettled_label", language).ifBlank { "Unsettled" },
                        value = "%,.0f".format(totalUnsettled),
                        unit = StringsProvider.get("afn_outstanding", language),
                        badge = "▲ " + StringsProvider.get("active_debts_badge", language),
                        badgeColor = BentoAmber,
                        valueColor = BentoAmber,
                        modifier = Modifier.weight(1f)
                    )

                    BentoMetricTile(
                        title = StringsProvider.get("settled_label", language).ifBlank { "Settled" },
                        value = "$settledCount",
                        unit = StringsProvider.get("cleared_accounts", language),
                        badge = "✓ " + StringsProvider.get("reconciled_badge", language),
                        badgeColor = BentoEmerald,
                        valueColor = BentoEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // INPUT CARD: Record Debt in Bento Style (ADMIN & MANAGER ONLY)
            if (isAdminOrManager) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = StringsProvider.get("debtors_title", language).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontSize = 11.sp
                                ),
                                color = BentoBlueAccent
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BentoBlueAccent.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = StringsProvider.get("new_entry", language),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
                                    color = BentoBlueAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Customer Name (EditText)
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text(StringsProvider.get("debt_customer_name", language) + " *") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = BentoBlueAccent) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick customer selector chips (scrollable across all customers)
                        if (customers.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(customers) { c ->
                                    FilterChip(
                                        selected = customerName == c.name,
                                        onClick = { customerName = c.name },
                                        label = { Text(c.name, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Debt Amount (AFN)
                        OutlinedTextField(
                            value = debtAmountText,
                            onValueChange = { debtAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(StringsProvider.get("debt_amount", language) + " (" + StringsProvider.get("afn", language) + ") *") },
                            leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = BentoAmber) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Reason / Description
                        OutlinedTextField(
                            value = debtReason,
                            onValueChange = { debtReason = it },
                            label = { Text(StringsProvider.get("debt_reason", language)) },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = BentoBlueAccent) },
                            placeholder = { Text(StringsProvider.get("debt_reason_placeholder", language)) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val amt = debtAmountText.toDoubleOrNull()
                                if (customerName.isNotBlank() && amt != null && amt > 0) {
                                    val curDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                                    val curTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                    onAddDebt(
                                        customerName,
                                        amt,
                                        debtReason.ifBlank { "Mobile repair & parts debt" },
                                        curDate,
                                        curTime
                                    )
                                    customerName = ""
                                    debtAmountText = ""
                                    debtReason = ""
                                }
                            },
                            enabled = customerName.isNotBlank() && debtAmountText.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2563EB),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = StringsProvider.get("upload_debt_btn", language),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // LIST HEADER & SEARCH
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = StringsProvider.get("recorded_debts_list", language).uppercase(),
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
                            text = "${filteredDebts.size} " + StringsProvider.get("records_count", language),
                            color = BentoBlueAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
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

            // COMPREHENSIVE LIST OF RECORDED DEBTS
            if (filteredDebts.isEmpty()) {
                item {
                    AnimatedEmptyState(
                        message = StringsProvider.get("no_debts_found", language),
                        assetName = "icon_empty_box"
                    )
                }
            } else {
                items(filteredDebts) { debt ->
                    DebtItemCard(
                        debt = debt,
                        language = language,
                        canManage = isAdminOrManager,
                        canDelete = isAdmin,
                        onEdit = { editDebtDialog = debt },
                        onToggleSettled = { settled ->
                            val reason = if (settled) StringsProvider.get("payment_received_reason", language) else ""
                            onToggleSettlement(debt.id, settled, reason)
                        },
                        onDelete = { debtToDelete = debt }
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog (Admin Only)
    if (debtToDelete != null && isAdmin) {
        val deletingDebt = debtToDelete!!
        AlertDialog(
            onDismissRequest = { debtToDelete = null },
            title = {
                Text(
                    text = StringsProvider.get("delete_confirm_title", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "${StringsProvider.get("delete_debt_confirm", language)}\n\n• ${deletingDebt.customerName}: ${deletingDebt.debtAmount} ${StringsProvider.get("afn", language)} (${deletingDebt.reasonDescription})",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDebt(deletingDebt)
                        debtToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(StringsProvider.get("delete", language), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { debtToDelete = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }

    // Edit Debt Modal Dialog (Admin / Manager)
    if (editDebtDialog != null && onUpdateDebt != null) {
        val editingDebt = editDebtDialog!!
        var editName by remember { mutableStateOf(editingDebt.customerName) }
        var editAmtText by remember { mutableStateOf(editingDebt.debtAmount.toString()) }
        var editReason by remember { mutableStateOf(editingDebt.reasonDescription) }
        var editSettled by remember { mutableStateOf(editingDebt.isSettled) }

        AlertDialog(
            onDismissRequest = { editDebtDialog = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = BentoAmber)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = StringsProvider.get("edit_debt_btn", language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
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
                        value = editAmtText,
                        onValueChange = { editAmtText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(StringsProvider.get("amount_afn", language)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editReason,
                        onValueChange = { editReason = it },
                        label = { Text(StringsProvider.get("reason_label", language)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(checked = editSettled, onCheckedChange = { editSettled = it })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editSettled) StringsProvider.get("settled_label", language) else StringsProvider.get("unsettled_label", language),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newAmt = editAmtText.toDoubleOrNull() ?: editingDebt.debtAmount
                        onUpdateDebt(
                            editingDebt.copy(
                                customerName = editName,
                                debtAmount = newAmt,
                                reasonDescription = editReason,
                                isSettled = editSettled
                            )
                        )
                        editDebtDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BentoAmber, contentColor = Color.Black)
                ) {
                    Text(StringsProvider.get("save", language), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editDebtDialog = null }) {
                    Text(StringsProvider.get("cancel", language))
                }
            }
        )
    }
}

@Composable
fun DebtItemCard(
    debt: DebtRecordEntity,
    language: AppLanguage,
    canManage: Boolean = true,
    canDelete: Boolean = false,
    onEdit: () -> Unit,
    onToggleSettled: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val initials = debt.customerName.take(2).uppercase().ifBlank { "DB" }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Customer initials avatar badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (debt.isSettled) BentoEmerald.copy(alpha = 0.15f)
                        else BentoAmber.copy(alpha = 0.15f)
                    )
                    .border(
                        1.dp,
                        if (debt.isSettled) BentoEmerald.copy(alpha = 0.35f)
                        else BentoAmber.copy(alpha = 0.35f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = if (debt.isSettled) BentoEmerald else BentoAmber,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = debt.customerName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (debt.isSettled) BentoEmerald.copy(alpha = 0.15f) else BentoAmber.copy(alpha = 0.15f),
                        border = BorderStroke(0.8.dp, if (debt.isSettled) BentoEmerald.copy(alpha = 0.4f) else BentoAmber.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (debt.isSettled) StringsProvider.get("settled_label", language) else StringsProvider.get("unsettled_label", language),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (debt.isSettled) BentoEmerald else BentoAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📝 ${debt.reasonDescription}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📅 ${debt.dateString} • ⏰ ${debt.timeString}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )

                if (debt.isSettled && debt.settlementReason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "✓ " + debt.settlementReason,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BentoEmerald
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Debt Amount in Monospace + Settlement Checkbox + Admin Edit/Delete
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "%,.0f".format(debt.debtAmount),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    ),
                    color = if (debt.isSettled) BentoEmerald else BentoAmber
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

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canManage) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = BentoAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Checkbox(
                        checked = debt.isSettled,
                        enabled = canManage,
                        onCheckedChange = if (canManage) onToggleSettled else { _ -> }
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
