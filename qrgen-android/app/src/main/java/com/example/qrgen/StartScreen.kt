package com.example.qrgen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qrgen.BrandColors.Blush
import com.example.qrgen.BrandColors.Coral
import com.example.qrgen.BrandColors.Ink
import com.example.qrgen.BrandColors.Line
import com.example.qrgen.BrandColors.Muted
import com.example.qrgen.BrandColors.Paper

private data class PlannedSection(val title: String, val icon: ImageVector)

private val plannedSections = listOf(
    PlannedSection("Магазины", Icons.Outlined.Storefront),
    PlannedSection("Госуслуги", Icons.Outlined.AccountBalance),
    PlannedSection("Платежи", Icons.Outlined.Payments),
    PlannedSection("Переводы", Icons.Outlined.SwapHoriz),
    PlannedSection("Поездки", Icons.Outlined.FlightTakeoff),
    PlannedSection("Работа", Icons.Outlined.WorkOutline),
    PlannedSection("Банк", Icons.Outlined.AccountBalanceWallet),
    PlannedSection("Акции", Icons.Outlined.LocalOffer),
)

@Composable
internal fun StartScreen(onScan: () -> Unit, onServices: () -> Unit, error: String?, onSwitchAppearance: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    AppearanceMark(classic = true, onSwitch = onSwitchAppearance)
                    Column {
                        Text(stringResource(R.string.app_name), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Рабочее место контролёра", color = Muted, fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(16.dp)).padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                    Text("Поиск по разделам", modifier = Modifier.weight(1f), color = Muted, fontSize = 15.sp)
                    Text("Скоро", color = Coral, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF91344B), Color(0xFFCD5861))), RoundedCornerShape(24.dp))
                        .padding(vertical = 19.dp, horizontal = 17.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("QR и чеки", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("Сканирование и история", color = Color(0xFFFFEBEA), fontSize = 14.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(62.dp).border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(19.dp))
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(19.dp)),
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }

                if (error != null) Text(error, color = Coral, fontSize = 14.sp)

                Text("Будущие разделы", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plannedSections.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { section ->
                                Row(
                                    modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                                        .border(1.dp, Line, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(section.icon, contentDescription = null, tint = Coral, modifier = Modifier.size(21.dp))
                                    Text(section.title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Line)
        Row(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
            DashboardTab("Главная", Icons.Outlined.Home, Modifier.weight(1f), selected = true)
            DashboardTab("QR", Icons.Filled.QrCodeScanner, Modifier.weight(1f), emphasized = true, onClick = onScan)
            DashboardTab("Сервисы", Icons.Outlined.Dashboard, Modifier.weight(1f), onClick = onServices)
        }
    }
}

@Composable
private fun DashboardTab(
    title: String,
    icon: ImageVector,
    modifier: Modifier,
    selected: Boolean = false,
    emphasized: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    val tint = if (selected || emphasized) Coral else Ink
    val action = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Column(
        modifier = modifier.clip(shape).then(action).heightIn(min = 56.dp).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.background(if (emphasized) Blush else Color.Transparent, shape)
                .padding(horizontal = 11.dp, vertical = 4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(title, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
