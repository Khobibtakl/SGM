package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.InventoryEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.model.AppLanguage
import com.example.model.StringsProvider
import com.example.ui.theme.*

data class TopProductStats(
    val rank: Int,
    val name: String,
    val unitsSold: Int,
    val totalRevenue: Double,
    val currentStock: Int,
    val minThreshold: Int,
    val unitPrice: Double,
    val percentageOfTop: Float
)

enum class ChartMetricType {
    UNITS_SOLD,
    REVENUE
}

@Composable
fun TopSellingInventoryChart(
    saleItems: List<SaleItemEntity>,
    inventory: List<InventoryEntity>,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    var selectedMetric by remember { mutableStateOf(ChartMetricType.UNITS_SOLD) }
    var selectedItemDetail by remember { mutableStateOf<TopProductStats?>(null) }

    val topProducts = remember(saleItems, inventory, selectedMetric) {
        val statsMap = mutableMapOf<String, TopProductStats>()

        inventory.forEach { inv ->
            val key = inv.name.trim().lowercase()
            val existing = statsMap[key]
            val count = (existing?.unitsSold ?: 0) + inv.soldCount
            val rev = (existing?.totalRevenue ?: 0.0) + (inv.soldCount * inv.unitPrice)
            statsMap[key] = TopProductStats(
                rank = 0,
                name = inv.name,
                unitsSold = count,
                totalRevenue = rev,
                currentStock = inv.stockQuantity,
                minThreshold = inv.minThreshold,
                unitPrice = inv.unitPrice,
                percentageOfTop = 0f
            )
        }

        saleItems.forEach { sale ->
            if (sale.itemName.isNotBlank()) {
                val key = sale.itemName.trim().lowercase()
                val existing = statsMap[key]
                if (existing != null) {
                    statsMap[key] = existing.copy(
                        unitsSold = existing.unitsSold + 1,
                        totalRevenue = existing.totalRevenue + sale.itemPrice
                    )
                } else {
                    statsMap[key] = TopProductStats(
                        rank = 0,
                        name = sale.itemName,
                        unitsSold = 1,
                        totalRevenue = sale.itemPrice,
                        currentStock = 10,
                        minThreshold = 3,
                        unitPrice = sale.itemPrice,
                        percentageOfTop = 0f
                    )
                }
            }
        }

        val sortedList = if (selectedMetric == ChartMetricType.UNITS_SOLD) {
            statsMap.values.sortedByDescending { it.unitsSold }
        } else {
            statsMap.values.sortedByDescending { it.totalRevenue }
        }.take(5)

        val maxVal = if (selectedMetric == ChartMetricType.UNITS_SOLD) {
            sortedList.firstOrNull()?.unitsSold?.toFloat() ?: 1f
        } else {
            sortedList.firstOrNull()?.totalRevenue?.toFloat() ?: 1f
        }.coerceAtLeast(1f)

        sortedList.mapIndexed { index, item ->
            val curVal = if (selectedMetric == ChartMetricType.UNITS_SOLD) {
                item.unitsSold.toFloat()
            } else {
                item.totalRevenue.toFloat()
            }
            item.copy(
                rank = index + 1,
                percentageOfTop = (curVal / maxVal).coerceIn(0.05f, 1f)
            )
        }
    }

    val totalSoldSum = remember(topProducts) { topProducts.sumOf { it.unitsSold } }
    val totalRevenueSum = remember(topProducts) { topProducts.sumOf { it.totalRevenue } }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(primary.copy(alpha = 0.16f))
                        .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    OfflineAnimatedIcon(
                        assetName = "icon_analytics_bars",
                        size = 30.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = StringsProvider.get("top_selling_chart_title", language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.3).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = StringsProvider.get("top_selling_chart_subtitle", language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Theme-aware Metric Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDark) MaterialTheme.colorScheme.background.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isQty = selectedMetric == ChartMetricType.UNITS_SOLD
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { selectedMetric = ChartMetricType.UNITS_SOLD },
                shape = RoundedCornerShape(10.dp),
                color = if (isQty) primary else Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = if (isQty) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = StringsProvider.get("metric_units_sold", language),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isQty) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isQty) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isRev = selectedMetric == ChartMetricType.REVENUE
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { selectedMetric = ChartMetricType.REVENUE },
                shape = RoundedCornerShape(10.dp),
                color = if (isRev) BentoEmerald else Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = if (isRev) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = StringsProvider.get("metric_revenue", language),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isRev) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isRev) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // KPI Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(primary.copy(alpha = if (isDark) 0.14f else 0.08f))
                .border(0.8.dp, primary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🔥 ${topProducts.firstOrNull()?.name ?: "N/A"}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) tertiary else primary,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (selectedMetric == ChartMetricType.UNITS_SOLD) {
                    "$totalSoldSum ${StringsProvider.get("units_total", language)}"
                } else {
                    "%,.0f ${StringsProvider.get("afn", language)}".format(totalRevenueSum)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = if (selectedMetric == ChartMetricType.UNITS_SOLD) (if (isDark) tertiary else primary) else BentoEmerald
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (topProducts.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OfflineAnimatedIcon(assetName = "icon_empty_box", size = 54.dp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = StringsProvider.get("no_sales_chart", language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                topProducts.forEach { item ->
                    TopProductBarRow(
                        item = item,
                        metricType = selectedMetric,
                        language = language,
                        isDark = isDark,
                        onClick = { selectedItemDetail = item }
                    )
                }
            }
        }
    }

    selectedItemDetail?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItemDetail = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when (item.rank) {
                            1 -> "🥇 "
                            2 -> "🥈 "
                            3 -> "🥉 "
                            else -> "#${item.rank} "
                        }
                    )
                    Text(item.name, fontWeight = FontWeight.Bold, maxLines = 2)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• ${StringsProvider.get("units_sold_label", language)}: ${item.unitsSold} ${StringsProvider.get("units_abbr", language)}", fontWeight = FontWeight.SemiBold)
                    Text("• ${StringsProvider.get("total_revenue_label", language)}: ${"%,.0f".format(item.totalRevenue)} ${StringsProvider.get("afn", language)}", fontWeight = FontWeight.SemiBold, color = BentoEmerald)
                    Text("• ${StringsProvider.get("unit_price_label", language)}: ${"%,.0f".format(item.unitPrice)} ${StringsProvider.get("afn", language)}")
                    Text("• ${StringsProvider.get("stock_left_label", language)}: ${item.currentStock} ${StringsProvider.get("units_abbr", language)}")
                    if (item.currentStock <= item.minThreshold) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ " + StringsProvider.get("low_stock_warning", language),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedItemDetail = null },
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) {
                    Text(StringsProvider.get("close", language))
                }
            }
        )
    }
}

@Composable
private fun TopProductBarRow(
    item: TopProductStats,
    metricType: ChartMetricType,
    language: AppLanguage,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val animatedProgress by animateFloatAsState(
        targetValue = item.percentageOfTop,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "barProgress"
    )

    val rankColor = when (item.rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> tertiary
    }

    val gradientColors = when (item.rank) {
        1 -> listOf(Color(0xFFF59E0B), Color(0xFFD97706))
        2 -> listOf(tertiary, primary)
        3 -> listOf(Color(0xFF10B981), Color(0xFF047857))
        4 -> listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9))
        else -> listOf(Color(0xFF06B6D4), Color(0xFF0891B2))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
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
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(rankColor.copy(alpha = 0.16f))
                        .border(1.dp, rankColor.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${item.rank}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = rankColor,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                if (item.currentStock <= item.minThreshold) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.18f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            StringsProvider.get("low_badge", language),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = if (metricType == ChartMetricType.UNITS_SOLD) {
                    "${item.unitsSold} ${StringsProvider.get("units_abbr", language)}"
                } else {
                    "${"%,.0f".format(item.totalRevenue)} ${StringsProvider.get("afn", language)}"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = if (metricType == ChartMetricType.UNITS_SOLD) (if (isDark) tertiary else primary) else BentoEmerald
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (isDark) Color.White.copy(alpha = 0.08f) else primary.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(gradientColors))
            )
        }
    }
}
