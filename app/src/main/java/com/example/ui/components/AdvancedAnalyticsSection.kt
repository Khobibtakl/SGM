package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CashPaymentEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.DebtRecordEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.model.AppLanguage
import com.example.model.CurrentUser
import com.example.model.StringsProvider
import com.example.model.UserRole
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

enum class AnalyticsTimeFilter {
    TODAY,
    YESTERDAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
    THIS_MONTH,
    LAST_MONTH,
    THIS_YEAR,
    ALL_TIME
}

data class DailyChartPoint(
    val dateLabel: String,
    val salesAmount: Double,
    val cashAmount: Double,
    val count: Int
)

@Composable
fun AdvancedAnalyticsSection(
    language: AppLanguage,
    currentUser: CurrentUser?,
    customers: List<CustomerEntity>,
    saleItems: List<SaleItemEntity>,
    cashPayments: List<CashPaymentEntity>,
    debts: List<DebtRecordEntity>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(AnalyticsTimeFilter.THIS_MONTH) }
    var showMonthlyReportDialog by remember { mutableStateOf(false) }
    var selectedBarIndex by remember { mutableStateOf<Int?>(null) }

    val isAdmin = currentUser?.role == UserRole.ADMIN

    // Filter computation
    val currentTime = System.currentTimeMillis()
    val calendar = Calendar.getInstance()

    val (startTime, endTime, prevStartTime, prevEndTime) = remember(selectedFilter, currentTime) {
        val cal = Calendar.getInstance()
        when (selectedFilter) {
            AnalyticsTimeFilter.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val end = currentTime
                val prevStart = start - 86400000L
                val prevEnd = start
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.YESTERDAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val end = cal.timeInMillis
                val start = end - 86400000L
                val prevEnd = start
                val prevStart = prevEnd - 86400000L
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.LAST_7_DAYS -> {
                val end = currentTime
                val start = end - (7L * 86400000L)
                val prevEnd = start
                val prevStart = prevEnd - (7L * 86400000L)
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.LAST_30_DAYS -> {
                val end = currentTime
                val start = end - (30L * 86400000L)
                val prevEnd = start
                val prevStart = prevEnd - (30L * 86400000L)
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val end = currentTime
                val duration = end - start
                val prevEnd = start
                val prevStart = max(0L, prevEnd - duration)
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.LAST_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val end = cal.timeInMillis
                cal.add(Calendar.MONTH, -1)
                val start = cal.timeInMillis
                val duration = end - start
                val prevEnd = start
                val prevStart = max(0L, prevEnd - duration)
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.THIS_YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                val end = currentTime
                val duration = end - start
                val prevEnd = start
                val prevStart = max(0L, prevEnd - duration)
                Tuple4(start, end, prevStart, prevEnd)
            }
            AnalyticsTimeFilter.ALL_TIME -> {
                Tuple4(0L, Long.MAX_VALUE, 0L, 0L)
            }
        }
    }

    // Filter data collections
    val currentSales = remember(saleItems, startTime, endTime) {
        if (selectedFilter == AnalyticsTimeFilter.ALL_TIME) saleItems
        else saleItems.filter { it.createdTimestamp in startTime..endTime }
    }

    val prevSales = remember(saleItems, prevStartTime, prevEndTime) {
        if (selectedFilter == AnalyticsTimeFilter.ALL_TIME || prevStartTime >= prevEndTime) emptyList()
        else saleItems.filter { it.createdTimestamp in prevStartTime..prevEndTime }
    }

    val currentCash = remember(cashPayments, startTime, endTime) {
        if (selectedFilter == AnalyticsTimeFilter.ALL_TIME) cashPayments
        else cashPayments.filter { it.timestamp in startTime..endTime }
    }

    val currentDebts = remember(debts, startTime, endTime) {
        if (selectedFilter == AnalyticsTimeFilter.ALL_TIME) debts
        else debts.filter { it.timestamp in startTime..endTime }
    }

    // Metrics Calculations
    val totalRevenue = currentSales.sumOf { it.itemPrice }
    val prevTotalRevenue = prevSales.sumOf { it.itemPrice }
    val growthPercentage = remember(totalRevenue, prevTotalRevenue) {
        if (prevTotalRevenue > 0) {
            ((totalRevenue - prevTotalRevenue) / prevTotalRevenue) * 100.0
        } else if (totalRevenue > 0) {
            100.0
        } else {
            0.0
        }
    }

    val directCashFromSales = currentSales.filter { it.status == "PAYMENT_RECEIVED" }.sumOf { it.itemPrice }
    val cashReceivedFromPayments = currentCash.sumOf { it.amount }
    val totalCashCollected = directCashFromSales + cashReceivedFromPayments

    val outstandingDebts = currentDebts.filter { !it.isSettled }.sumOf { it.debtAmount }
    val settledDebts = currentDebts.filter { it.isSettled }.sumOf { it.debtAmount }

    val transactionsCount = currentSales.size
    val averageOrderValue = if (transactionsCount > 0) totalRevenue / transactionsCount else 0.0

    val activeCustomerIds = remember(currentSales, currentCash, currentDebts) {
        val ids = mutableSetOf<Long>()
        currentSales.forEach { ids.add(it.customerId) }
        currentCash.forEach { ids.add(it.customerId) }
        currentDebts.forEach { ids.add(it.customerId) }
        ids.filter { it > 0 }.toSet()
    }
    val activeCustomersCount = activeCustomerIds.size

    val recoveryRate = remember(totalCashCollected, outstandingDebts) {
        val totalExpected = totalCashCollected + outstandingDebts
        if (totalExpected > 0) (totalCashCollected / totalExpected) * 100.0 else 100.0
    }

    // Daily Sales Chart Points (Last 7 Days or current intervals)
    val chartPoints = remember(currentSales, currentCash) {
        val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
        val groupedSales = currentSales.groupBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.createdTimestamp }
            sdf.format(c.time)
        }
        val groupedCash = currentCash.groupBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
            sdf.format(c.time)
        }

        val allDays = (groupedSales.keys + groupedCash.keys).toList().takeLast(7)
        if (allDays.isEmpty()) {
            listOf(
                DailyChartPoint("Day 1", 0.0, 0.0, 0),
                DailyChartPoint("Day 2", 0.0, 0.0, 0),
                DailyChartPoint("Day 3", 0.0, 0.0, 0),
                DailyChartPoint("Day 4", 0.0, 0.0, 0)
            )
        } else {
            allDays.map { day ->
                val salesAmt = groupedSales[day]?.sumOf { it.itemPrice } ?: 0.0
                val cashAmt = groupedCash[day]?.sumOf { it.amount } ?: 0.0
                val count = groupedSales[day]?.size ?: 0
                DailyChartPoint(day, salesAmt, cashAmt, count)
            }
        }
    }

    // Top active customer in this period
    val topCustomerInPeriod = remember(currentSales) {
        currentSales.groupBy { it.customerName }
            .mapValues { it.value.sumOf { item -> item.itemPrice } }
            .maxByOrNull { it.value }
    }

    // Top selling item in this period
    val topItemInPeriod = remember(currentSales) {
        currentSales.groupBy { it.itemName }
            .mapValues { it.value.size }
            .maxByOrNull { it.value }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HEADER & MONTHLY REPORT ACTION BUTTON
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        OfflineAnimatedIcon(
                            assetName = "icon_analytics_bars",
                            size = 28.dp,
                            contentDescription = StringsProvider.get("analytics_title", language)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = StringsProvider.get("analytics_title", language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = StringsProvider.get("tagline", language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Monthly Report Button
                Button(
                    onClick = { showMonthlyReportDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoEmerald,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = StringsProvider.get("monthly_report_title", language),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // TIME PERIOD FILTER CHIPS
            Text(
                text = StringsProvider.get("period_filter", language),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                val filters = listOf(
                    AnalyticsTimeFilter.TODAY to "filter_today",
                    AnalyticsTimeFilter.YESTERDAY to "filter_yesterday",
                    AnalyticsTimeFilter.LAST_7_DAYS to "filter_last_7_days",
                    AnalyticsTimeFilter.LAST_30_DAYS to "filter_last_30_days",
                    AnalyticsTimeFilter.THIS_MONTH to "filter_this_month",
                    AnalyticsTimeFilter.LAST_MONTH to "filter_last_month",
                    AnalyticsTimeFilter.THIS_YEAR to "filter_this_year",
                    AnalyticsTimeFilter.ALL_TIME to "filter_all_time"
                )

                items(filters) { (filter, labelKey) ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = StringsProvider.get(labelKey, language),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // BENTO METRICS GRID (KPIs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Total Revenue with Growth
            GlassCard(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = StringsProvider.get("kpi_total_revenue", language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${totalRevenue.toInt()} ${StringsProvider.get("afn", language)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Growth Pill
                    if (selectedFilter != AnalyticsTimeFilter.ALL_TIME) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (growthPercentage >= 0) BentoEmerald.copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (growthPercentage >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = if (growthPercentage >= 0) BentoEmerald else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "${if (growthPercentage >= 0) "+" else ""}${String.format(Locale.US, "%.1f", growthPercentage)}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (growthPercentage >= 0) BentoEmerald else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${StringsProvider.get("kpi_transactions", language)}: $transactionsCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Card 2: Cash Collected
            GlassCard(modifier = Modifier.weight(1f)) {
                Column {
                    Text(
                        text = StringsProvider.get("kpi_cash_collected", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${totalCashCollected.toInt()} ${StringsProvider.get("afn", language)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BentoEmerald
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${StringsProvider.get("kpi_recovery_rate", language)}: ${String.format(Locale.US, "%.0f", recoveryRate)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = BentoEmerald
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 3: Pending Debts
            GlassCard(modifier = Modifier.weight(1f)) {
                Column {
                    Text(
                        text = StringsProvider.get("kpi_pending_debt", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${outstandingDebts.toInt()} ${StringsProvider.get("afn", language)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (outstandingDebts > 0) Color(0xFFF59E0B) else BentoEmerald
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${StringsProvider.get("settled_debt_label", language)}: ${settledDebts.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Card 4: Average Order Value & Active Customers
            GlassCard(modifier = Modifier.weight(1f)) {
                Column {
                    Text(
                        text = StringsProvider.get("kpi_aov", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${averageOrderValue.toInt()} ${StringsProvider.get("afn", language)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${StringsProvider.get("kpi_active_customers", language)}: $activeCustomersCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = BentoBlueAccent
                    )
                }
            }
        }

        // SMART BUSINESS INSIGHTS (AI / SYSTEM PERSPECTIVE)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = StringsProvider.get("ai_insights_title", language),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF59E0B)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Insight 1: Sales Growth
                val insightGrowthText = when {
                    growthPercentage > 15.0 -> {
                        when (language) {
                            AppLanguage.PASHTO -> "د پلور حجم د تېرې دورې په پرتله خورا مثبت (+${String.format(Locale.US, "%.1f", growthPercentage)}%) روان دی او عواید مخ په زیاتیدو دي."
                            AppLanguage.DARI -> "حجم فروش نسبت به دوره قبلی رشد چشمگیر (+${String.format(Locale.US, "%.1f", growthPercentage)}%) داشته و درآمدها در حال افزایش است."
                            AppLanguage.ENGLISH -> "Gross revenue shows strong growth (+${String.format(Locale.US, "%.1f", growthPercentage)}%) compared to the prior period."
                        }
                    }
                    growthPercentage < -10.0 -> {
                        when (language) {
                            AppLanguage.PASHTO -> "پلور د تېرې دورې په پرتله راټیټ شوی (${String.format(Locale.US, "%.1f", growthPercentage)}%). د پلور هڅول او نوي وړاندیزونه سپارښتنه کیږي."
                            AppLanguage.DARI -> "فروش نسبت به دوره قبل کاهش یافته (${String.format(Locale.US, "%.1f", growthPercentage)}%). بازاریابی و تنوع اجناس پیشنهاد می‌گردد."
                            AppLanguage.ENGLISH -> "Sales dipped (${String.format(Locale.US, "%.1f", growthPercentage)}%) vs previous period. Re-engaging customers is recommended."
                        }
                    }
                    else -> {
                        when (language) {
                            AppLanguage.PASHTO -> "د دوکان پلور په معتدل او ثابت حالت کې دوام لري."
                            AppLanguage.DARI -> "فروشات دکان در وضعیت باثبات و متعادل به پیش می‌رود."
                            AppLanguage.ENGLISH -> "Sales pace remains steady and consistent."
                        }
                    }
                }

                Row(verticalAlignment = Alignment.Top) {
                    Text("💡 ", fontSize = 14.sp)
                    Text(
                        text = insightGrowthText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Insight 2: Cash vs Debt ratio
                val cashRatioText = if (recoveryRate >= 75.0) {
                    when (language) {
                        AppLanguage.PASHTO -> "د نغدو پیسو د وصولۍ کچه ${String.format(Locale.US, "%.0f", recoveryRate)}% ده، چې ستاسو مالي جریان او نغدي پیاوړې ښيي."
                        AppLanguage.DARI -> "نرخ دریافت نقدی ${String.format(Locale.US, "%.0f", recoveryRate)}% است که نشان‌دهنده چرخش مالی بسیار سالم است."
                        AppLanguage.ENGLISH -> "Cash recovery is at ${String.format(Locale.US, "%.0f", recoveryRate)}%, confirming very solid cash flow stability."
                    }
                } else {
                    when (language) {
                        AppLanguage.PASHTO -> "پاتې نا ادا شوي پورونه (${outstandingDebts.toInt()} افغانۍ) توجه غواړي. له پیرودونکو سره د حسابونو تصفیه پیل کړئ."
                        AppLanguage.DARI -> "قرضه‌های باز (${outstandingDebts.toInt()} افغانی) به توجه نیاز دارند. پیگیری طلبات از مشتریان پیشنهاد می‌شود."
                        AppLanguage.ENGLISH -> "Pending debts (${outstandingDebts.toInt()} AFN) require attention. Follow-up settlement is advised."
                    }
                }

                Row(verticalAlignment = Alignment.Top) {
                    Text("📊 ", fontSize = 14.sp)
                    Text(
                        text = cashRatioText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Insight 3: Top Item & Customer
                if (topItemInPeriod != null || topCustomerInPeriod != null) {
                    val highlightText = buildString {
                        if (topItemInPeriod != null) {
                            append(
                                when (language) {
                                    AppLanguage.PASHTO -> "ډېر پلورل شوی توکی: «${topItemInPeriod.key}» (${topItemInPeriod.value} دانې). "
                                    AppLanguage.DARI -> "پرفروش‌ترین کالا: «${topItemInPeriod.key}» (${topItemInPeriod.value} عدد). "
                                    AppLanguage.ENGLISH -> "Top product: \"${topItemInPeriod.key}\" (${topItemInPeriod.value} sold). "
                                }
                            )
                        }
                        if (topCustomerInPeriod != null) {
                            append(
                                when (language) {
                                    AppLanguage.PASHTO -> "تر ټولو فعال پیرودونکی: «${topCustomerInPeriod.key}» (${topCustomerInPeriod.value.toInt()} افغانۍ پلور)."
                                    AppLanguage.DARI -> "فعال‌ترین مشتری: «${topCustomerInPeriod.key}» (${topCustomerInPeriod.value.toInt()} افغانی خرید)."
                                    AppLanguage.ENGLISH -> "Top customer: \"${topCustomerInPeriod.key}\" (${topCustomerInPeriod.value.toInt()} AFN)."
                                }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.Top) {
                        Text("⭐ ", fontSize = 14.sp)
                        Text(
                            text = highlightText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // INTERACTIVE DAILY SALES & CASH FLOW CHART
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = StringsProvider.get("sales_trend_chart", language),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Chart Legend
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFF2563EB), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("sales_volume", language), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(BentoEmerald, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("paid_cash_label", language), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val maxVal = remember(chartPoints) {
                val m = chartPoints.maxOfOrNull { max(it.salesAmount, it.cashAmount) } ?: 1.0
                if (m <= 0) 1000.0 else m
            }

            // Canvas Bar Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(chartPoints) {
                            detectTapGestures { offset ->
                                val step = size.width / chartPoints.size
                                val index = (offset.x / step).toInt().coerceIn(0, chartPoints.size - 1)
                                selectedBarIndex = if (selectedBarIndex == index) null else index
                            }
                        }
                ) {
                    val width = size.width
                    val height = size.height
                    val barSpacing = width / chartPoints.size
                    val barWidth = barSpacing * 0.32f

                    // Horizontal grid lines
                    val gridLines = 4
                    for (i in 0..gridLines) {
                        val y = height - (i * height / gridLines)
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.15f),
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1f
                        )
                    }

                    // Draw bars
                    chartPoints.forEachIndexed { i, point ->
                        val centerX = (i * barSpacing) + (barSpacing / 2f)

                        // Sales bar
                        val salesBarHeight = ((point.salesAmount / maxVal) * (height - 30f)).toFloat()
                        val salesLeft = centerX - barWidth - 2f
                        val salesTop = height - 20f - salesBarHeight

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF60A5FA), Color(0xFF2563EB))
                            ),
                            topLeft = Offset(salesLeft, salesTop),
                            size = Size(barWidth, salesBarHeight.coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(6f, 6f)
                        )

                        // Cash bar
                        val cashBarHeight = ((point.cashAmount / maxVal) * (height - 30f)).toFloat()
                        val cashLeft = centerX + 2f
                        val cashTop = height - 20f - cashBarHeight

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF34D399), BentoEmerald)
                            ),
                            topLeft = Offset(cashLeft, cashTop),
                            size = Size(barWidth, cashBarHeight.coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }

            // Date labels under chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                chartPoints.forEachIndexed { index, pt ->
                    Text(
                        text = pt.dateLabel,
                        fontSize = 9.5.sp,
                        color = if (selectedBarIndex == index) BentoBlueAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selectedBarIndex == index) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedBarIndex = if (selectedBarIndex == index) null else index
                            }
                    )
                }
            }

            // Selected Bar Tooltip
            selectedBarIndex?.let { idx ->
                val point = chartPoints.getOrNull(idx)
                if (point != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, BentoBlueAccent.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📅 ${point.dateLabel}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "🛒 ${point.salesAmount.toInt()} AFN (${point.count})",
                                fontSize = 11.sp,
                                color = BentoBlueAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "💵 ${point.cashAmount.toInt()} AFN",
                                fontSize = 11.sp,
                                color = BentoEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // FINANCIAL FLOW STATUS (DONUT / PROGRESS SPLIT)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = StringsProvider.get("financial_distribution", language),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            val totalVolume = totalCashCollected + outstandingDebts + settledDebts
            val cashFraction = if (totalVolume > 0) (totalCashCollected / totalVolume).toFloat() else 0.7f
            val debtFraction = if (totalVolume > 0) (outstandingDebts / totalVolume).toFloat() else 0.2f
            val settledFraction = if (totalVolume > 0) (settledDebts / totalVolume).toFloat() else 0.1f

            // Multi-segment progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
            ) {
                if (cashFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(cashFraction)
                            .fillMaxHeight()
                            .background(BentoEmerald)
                    )
                }
                if (debtFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(debtFraction)
                            .fillMaxHeight()
                            .background(Color(0xFFF59E0B))
                    )
                }
                if (settledFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(settledFraction)
                            .fillMaxHeight()
                            .background(Color(0xFF2563EB))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend with exact values and percentages
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(BentoEmerald, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("paid_cash_label", language), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        text = "${totalCashCollected.toInt()} AFN (${(cashFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = BentoEmerald
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(Color(0xFFF59E0B), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("unpaid_debt_label", language), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        text = "${outstandingDebts.toInt()} AFN (${(debtFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFF59E0B)
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(Color(0xFF2563EB), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("settled_debt_label", language), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        text = "${settledDebts.toInt()} AFN (${(settledFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = BentoBlueAccent
                    )
                }
            }
        }
    }

    // MONTHLY REPORT GENERATOR DIALOG
    if (showMonthlyReportDialog) {
        MonthlyReportDialog(
            language = language,
            customers = customers,
            saleItems = currentSales,
            cashPayments = currentCash,
            debts = currentDebts,
            totalRevenue = totalRevenue,
            totalCashCollected = totalCashCollected,
            outstandingDebts = outstandingDebts,
            settledDebts = settledDebts,
            transactionsCount = transactionsCount,
            activeCustomersCount = activeCustomersCount,
            periodName = StringsProvider.get(
                when (selectedFilter) {
                    AnalyticsTimeFilter.TODAY -> "filter_today"
                    AnalyticsTimeFilter.YESTERDAY -> "filter_yesterday"
                    AnalyticsTimeFilter.LAST_7_DAYS -> "filter_last_7_days"
                    AnalyticsTimeFilter.LAST_30_DAYS -> "filter_last_30_days"
                    AnalyticsTimeFilter.THIS_MONTH -> "filter_this_month"
                    AnalyticsTimeFilter.LAST_MONTH -> "filter_last_month"
                    AnalyticsTimeFilter.THIS_YEAR -> "filter_this_year"
                    AnalyticsTimeFilter.ALL_TIME -> "filter_all_time"
                },
                language
            ),
            onDismiss = { showMonthlyReportDialog = false }
        )
    }
}

// MONTHLY REPORT DIALOG WITH SHARE, COPY, AND CSV EXPORT
@Composable
fun MonthlyReportDialog(
    language: AppLanguage,
    customers: List<CustomerEntity>,
    saleItems: List<SaleItemEntity>,
    cashPayments: List<CashPaymentEntity>,
    debts: List<DebtRecordEntity>,
    totalRevenue: Double,
    totalCashCollected: Double,
    outstandingDebts: Double,
    settledDebts: Double,
    transactionsCount: Int,
    activeCustomersCount: Int,
    periodName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentDateStr = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    }

    // Top 5 Customers in period
    val topCustomers = remember(saleItems) {
        saleItems.groupBy { it.customerName }
            .map { (name, items) ->
                Pair(name, items.sumOf { it.itemPrice })
            }
            .sortedByDescending { it.second }
            .take(5)
    }

    // Top 5 Products in period
    val topProducts = remember(saleItems) {
        saleItems.groupBy { it.itemName }
            .map { (name, items) ->
                Triple(name, items.size, items.sumOf { it.itemPrice })
            }
            .sortedByDescending { it.second }
            .take(5)
    }

    // Formatted Text Summary for WhatsApp / Clipboard
    val reportTextSummary = remember(totalRevenue, totalCashCollected, outstandingDebts, periodName) {
        buildString {
            append("═════════════════════════════\n")
            append("  ${StringsProvider.get("spin_ghar_title", language)}\n")
            append("  ${StringsProvider.get("report_summary_header", language)}\n")
            append("═════════════════════════════\n")
            append("📅 ${StringsProvider.get("period_filter", language)}: $periodName\n")
            append("⏰ ${StringsProvider.get("last_synced", language)}: $currentDateStr\n")
            append("─────────────────────────────\n")
            append("💰 ${StringsProvider.get("kpi_total_revenue", language)}: ${totalRevenue.toInt()} AFN\n")
            append("💵 ${StringsProvider.get("kpi_cash_collected", language)}: ${totalCashCollected.toInt()} AFN\n")
            append("⏳ ${StringsProvider.get("kpi_pending_debt", language)}: ${outstandingDebts.toInt()} AFN\n")
            append("✅ ${StringsProvider.get("settled_debt_label", language)}: ${settledDebts.toInt()} AFN\n")
            append("📦 ${StringsProvider.get("kpi_transactions", language)}: $transactionsCount\n")
            append("👥 ${StringsProvider.get("kpi_active_customers", language)}: $activeCustomersCount\n")
            append("─────────────────────────────\n")
            if (topProducts.isNotEmpty()) {
                append("🏆 ${StringsProvider.get("chart_top_items_title", language)}:\n")
                topProducts.forEachIndexed { i, (name, qty, rev) ->
                    append("  ${i + 1}. $name - $qty دانې (${rev.toInt()} AFN)\n")
                }
                append("─────────────────────────────\n")
            }
            if (topCustomers.isNotEmpty()) {
                append("👤 ${StringsProvider.get("top_customers_title", language)}:\n")
                topCustomers.forEachIndexed { i, (name, rev) ->
                    append("  ${i + 1}. $name (${rev.toInt()} AFN)\n")
                }
                append("─────────────────────────────\n")
            }
            append("📍 ${StringsProvider.get("shop_address_short", language)}\n")
            append("📞 +93 77 641 6466 | +93 74 444 4792\n")
        }
    }

    // CSV format generation for Microsoft Excel / Sheets
    val csvContent = remember(saleItems, totalRevenue, totalCashCollected) {
        buildString {
            append("Spin Ghar Mobile - Report Export ($periodName)\n")
            append("Generated: $currentDateStr\n\n")
            append("Financial Summary\n")
            append("Metric,Amount (AFN)\n")
            append("Total Gross Sales,${totalRevenue.toInt()}\n")
            append("Cash Collected,${totalCashCollected.toInt()}\n")
            append("Pending Debts,${outstandingDebts.toInt()}\n")
            append("Settled Debts,${settledDebts.toInt()}\n")
            append("Transactions Count,$transactionsCount\n")
            append("Active Customers,$activeCustomersCount\n\n")
            append("Item Sales Details\n")
            append("ID,Customer,Item,Price (AFN),Date\n")
            saleItems.take(100).forEach { item ->
                append("${item.id},\"${item.customerName}\",\"${item.itemName}\",${item.itemPrice},${item.year}-${item.month}-${item.day}\n")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Assessment,
                    contentDescription = null,
                    tint = BentoEmerald,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = StringsProvider.get("monthly_report_title", language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "$periodName • $currentDateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Key Financial Summary Table
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(StringsProvider.get("kpi_total_revenue", language), style = MaterialTheme.typography.bodySmall)
                            Text("${totalRevenue.toInt()} AFN", fontWeight = FontWeight.Bold, color = BentoBlueAccent, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(StringsProvider.get("kpi_cash_collected", language), style = MaterialTheme.typography.bodySmall)
                            Text("${totalCashCollected.toInt()} AFN", fontWeight = FontWeight.Bold, color = BentoEmerald, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(StringsProvider.get("kpi_pending_debt", language), style = MaterialTheme.typography.bodySmall)
                            Text("${outstandingDebts.toInt()} AFN", fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B), style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(StringsProvider.get("kpi_transactions", language), style = MaterialTheme.typography.bodySmall)
                            Text("$transactionsCount", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Top Products list
                if (topProducts.isNotEmpty()) {
                    Text(
                        text = "🏆 " + StringsProvider.get("chart_top_items_title", language),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = BentoBlueAccent
                    )
                    topProducts.take(3).forEach { (name, qty, rev) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• $name ($qty)", style = MaterialTheme.typography.bodySmall)
                            Text("${rev.toInt()} AFN", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Top Customers list
                if (topCustomers.isNotEmpty()) {
                    Text(
                        text = "👤 " + StringsProvider.get("top_customers_title", language),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = BentoEmerald
                    )
                    topCustomers.take(3).forEach { (name, rev) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• $name", style = MaterialTheme.typography.bodySmall)
                            Text("${rev.toInt()} AFN", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // EXPORT ACTION BUTTONS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Share Button (WhatsApp, Email, etc.)
                    Button(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, reportTextSummary)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, StringsProvider.get("share_report", language))
                            context.startActivity(shareIntent)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BentoEmerald, contentColor = Color.Black),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("share_report", language), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Copy Text Button
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Spin Ghar Report", reportTextSummary)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, StringsProvider.get("report_copied_toast", language), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(StringsProvider.get("copy_report", language), fontSize = 11.sp)
                    }
                }

                // CSV Export Button
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, csvContent)
                            type = "text/csv"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, StringsProvider.get("export_csv", language))
                        context.startActivity(shareIntent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BentoBlueAccent.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp), tint = BentoBlueAccent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = StringsProvider.get("export_csv", language),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoBlueAccent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(StringsProvider.get("close", language))
            }
        }
    )
}

data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
