package com.example.qrgen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF1643BA)
private val Navy = Color(0xFF122863)
private val Canvas = Color(0xFFEEF3FC)
private val Ink = Color(0xFF15244D)
private val Muted = Color(0xFF4A5A78)
private val Line = Color(0xFFD7E1F5)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppearanceMark(classic: Boolean, onSwitch: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val background = colorResource(if (classic) R.color.ic_background else R.color.ic_background_blue)
    val foreground = painterResource(
        if (classic) R.drawable.ic_launcher_foreground else R.drawable.ic_launcher_blue_foreground,
    )
    Icon(
        painter = foreground,
        contentDescription = "Значок QRArest",
        tint = Color.Unspecified,
        modifier = Modifier.size(44.dp).clip(shape).background(background)
            .combinedClickable(onClick = {}, onLongClickLabel = "Сменить оформление", onLongClick = onSwitch),
    )
}

@Composable
internal fun BlueStartScreen(
    onScan: () -> Unit,
    onServices: () -> Unit,
    onHistory: () -> Unit,
    onSwitchAppearance: () -> Unit,
    error: String?,
) {
    Column(Modifier.fillMaxSize().background(Canvas).systemBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    AppearanceMark(classic = false, onSwitch = onSwitchAppearance)
                    Text("QRArest", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Navy, Blue)), RoundedCornerShape(24.dp))
                        .padding(19.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("QR и чеки", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Сканирование транспорта", color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp)
                    }
                    Box(
                        Modifier.size(58.dp).background(Color.White.copy(alpha = 0.13f), RoundedCornerShape(17.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
                Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White)) {
                    Shortcut("История чеков", Icons.Filled.History, onHistory)
                    HorizontalDivider(Modifier.padding(start = 58.dp), color = Line)
                    Shortcut("Ручной ввод", Icons.Filled.Edit, onServices)
                }
                if (error != null) Text(error, color = BrandColors.Error)
            }
        }
        HorizontalDivider(color = Line)
        Box(Modifier.fillMaxWidth().background(Color.White), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                TabLabel("Главная", Icons.Filled.Home, Blue, Modifier.weight(1f))
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onScan,
                        modifier = Modifier.size(62.dp).background(Blue, CircleShape),
                    ) {
                        Icon(
                            Icons.Filled.QrCodeScanner,
                            contentDescription = "Сканировать QR-код",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                TabLabel(
                    "Меню", Icons.Filled.Menu, Muted,
                    Modifier.weight(1f).clickable(role = Role.Button, onClick = onServices),
                )
            }
        }
    }
}

@Composable
private fun Shortcut(title: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).background(Canvas, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
        }
        Text(title, Modifier.weight(1f), color = Ink, fontWeight = FontWeight.SemiBold)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Muted)
    }
}

@Composable
private fun TabLabel(title: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier.heightIn(min = 48.dp).padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(title, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun BlueReceipt(
    ticket: Ticket,
    qr: ImageBitmap,
    date: String,
    onClose: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
) {
    var qrExpanded by rememberSaveable(ticket.id) { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize().background(Navy.copy(alpha = 0.55f)).systemBarsPadding()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 450.dp).fillMaxWidth().clip(RoundedCornerShape(23.dp))) {
                Column(
                    modifier = Modifier.fillMaxWidth().background(Navy).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Чек QRArest",
                            modifier = Modifier.weight(1f),
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = onClose, modifier = Modifier.background(Color.White.copy(alpha = 0.13f), CircleShape)) {
                            Icon(Icons.Filled.Close, contentDescription = "Закрыть чек", tint = Color.White)
                        }
                    }
                    Image(
                        bitmap = qr,
                        contentDescription = "QR-код билета",
                        modifier = Modifier.padding(top = 14.dp).widthIn(max = if (qrExpanded) 352.dp else 252.dp)
                            .fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
                            .clickable(
                                onClickLabel = if (qrExpanded) "Уменьшить QR-код" else "Увеличить QR-код",
                                role = Role.Button,
                                onClick = { qrExpanded = !qrExpanded },
                            )
                            .padding(16.dp),
                    )
                }
                Column(
                    Modifier.fillMaxWidth().background(Color.White).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (ticket.customCaption.isNotBlank()) {
                        Text("Номер транспорта", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        SelectionContainer {
                            Text(ticket.customCaption, color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (ticket.title.isNotBlank()) Text(ticket.title, color = Muted)
                    HorizontalDivider(color = Line)
                    ReceiptDetail("Создан", date)
                    ReceiptDetail("Сумма в чеке", "${ticket.amountTenge} ₸")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ReceiptAction("Квитанция", Icons.Outlined.Receipt, onPrint)
                        ReceiptAction("Поделиться", Icons.Filled.Share, onShare)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetail(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.weight(1f), color = Muted, fontSize = 14.sp)
        Text(
            value, modifier = Modifier.weight(1.45f), color = Ink, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun ReceiptAction(label: String, icon: ImageVector, action: () -> Unit) {
    Row(
        Modifier.clickable(role = Role.Button, onClick = action).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(16.dp))
        Text(label, color = Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
