package com.example.qrgen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TicketBackdrop = Color(0xFFD9DBE0)
private val TicketSuccess = Color(0xFF34C759)
private val TicketHint = Color(0xFF737373)

@Composable
fun QRGenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = BrandColors.Coral,
            onPrimary = Color.White,
            secondary = BrandColors.Coral,
            secondaryContainer = BrandColors.Blush,
            onSecondaryContainer = BrandColors.Ink,
            background = Color.White,
            onBackground = BrandColors.Ink,
            surface = Color.White,
            onSurface = BrandColors.Ink,
            surfaceVariant = BrandColors.Paper,
            onSurfaceVariant = BrandColors.Muted,
            surfaceContainer = BrandColors.Paper,
            surfaceContainerHigh = BrandColors.Paper,
            outline = BrandColors.Outline,
            outlineVariant = BrandColors.Line,
            error = BrandColors.Error,
        ),
        content = content,
    )
}

@Composable
fun TicketApp(vm: TicketViewModel = viewModel()) {
    val state = vm.state
    var inputLink by remember { mutableStateOf("https://avtobys.kz") }
    var inputCaption by remember {
        mutableStateOf(TextFieldValue(text = "04", selection = TextRange(0)))
    }
    var inputTitle by remember { mutableStateOf("") }
    var showServices by rememberSaveable { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var pendingReceipt by rememberSaveable(stateSaver = ReceiptDraftSaver) { mutableStateOf<SavedItem?>(null) }
    var scannedLink by remember { mutableStateOf<String?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var classicAppearance by remember(context) { mutableStateOf(AppAppearance.isClassic(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionDenied = !granted
        if (granted) showScanner = true
    }
    val fromScan = scannedLink == inputLink
    val scannedNumber = if (fromScan) normalizeBusNumber(inputCaption.text) else null
    val error = if (cameraPermissionDenied) "Для сканирования нужен доступ к камере."
        else (state as? UiState.Error)?.message

    fun beginScan() {
        cameraPermissionDenied = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            showScanner = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun switchAppearance() {
        val nextIsClassic = !classicAppearance
        runCatching { AppAppearance.update(context, nextIsClassic) }
            .onSuccess { classicAppearance = nextIsClassic }
            .onFailure {
                Toast.makeText(context, "Не удалось сменить системную иконку.", Toast.LENGTH_SHORT).show()
            }
    }

    BackHandler(enabled = showServices && !showScanner && pendingReceipt == null && state !is UiState.Ready) {
        showServices = false
    }

    fun fillFromHistory(item: SavedItem) {
        inputLink = item.link
        scannedLink = item.link.takeIf { item.fromScan }
        inputCaption = TextFieldValue(item.caption, TextRange(item.caption.length))
        inputTitle = item.title
    }

    Box(Modifier.fillMaxSize().background(Color.White)) {
        if (showServices) {
            HomeScreen(
                loading = state is UiState.Loading,
                error = error,
                onBack = { showServices = false },
                link = inputLink,
                onLinkChange = {
                    inputLink = it
                    scannedLink = null
                },
                caption = inputCaption,
                onCaptionChange = { inputCaption = it },
                title = inputTitle,
                onTitleChange = { inputTitle = it },
                savedItems = vm.savedItems,
                canGenerate = inputLink.isNotBlank() && (!fromScan || scannedNumber != null),
                onReview = {
                    pendingReceipt = SavedItem(
                        link = inputLink,
                        caption = (scannedNumber ?: inputCaption.text).ifBlank { "721BG04" }.uppercase(Locale.ROOT),
                        title = inputTitle,
                        fromScan = fromScan,
                    ).repeated()
                },
                onScanClick = ::beginScan,
                onSelectItem = { item ->
                    fillFromHistory(item)
                    vm.openSavedItem(item)
                },
                onRepeatItem = { item ->
                    fillFromHistory(item)
                    vm.repeatSavedItem(item)
                },
                onTogglePin = vm::togglePin,
                onDeleteItem = vm::deleteItem,
            )
        } else if (classicAppearance) {
            StartScreen(
                onScan = ::beginScan,
                onServices = { showServices = true },
                error = error,
                onSwitchAppearance = ::switchAppearance,
            )
        } else {
            BlueStartScreen(
                onScan = ::beginScan,
                onServices = { showServices = true },
                onHistory = { showServices = true },
                error = error,
                onSwitchAppearance = ::switchAppearance,
            )
        }

        if (state is UiState.Ready) {
            TicketOverlay(ticket = state.ticket, classic = classicAppearance, onClose = vm::close)
        }

        if (showScanner) {
            ScannerView(
                onScanResult = { payload, number ->
                    showScanner = false
                    pendingReceipt = SavedItem(
                        link = payload,
                        caption = number.orEmpty(),
                        title = inputTitle,
                        fromScan = true,
                    ).repeated()
                },
                onClose = { showScanner = false }
            )
        }

        pendingReceipt?.let { draft ->
            val rescan: (() -> Unit)? = if (draft.fromScan) {
                {
                    pendingReceipt = null
                    showScanner = true
                }
            } else null
            ReceiptConfirmation(
                draft = draft,
                onDismiss = { pendingReceipt = null },
                onRescan = rescan,
                onConfirm = { confirmed ->
                    if (pendingReceipt?.id == confirmed.id) {
                        pendingReceipt = null
                        fillFromHistory(confirmed)
                        vm.confirmReceipt(confirmed)
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeScreen(
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    link: String,
    onLinkChange: (String) -> Unit,
    caption: TextFieldValue,
    onCaptionChange: (TextFieldValue) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    savedItems: List<SavedItem>,
    canGenerate: Boolean,
    onReview: () -> Unit,
    onScanClick: () -> Unit,
    onSelectItem: (SavedItem) -> Unit,
    onRepeatItem: (SavedItem) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 10.dp),
        ) {
            IconButton(onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "На главный экран", tint = BrandColors.Coral)
            }
            Text(
                "Генератор билетов",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = BrandColors.Ink,
                modifier = Modifier.weight(1f),
            )
        }

        if (savedItems.isNotEmpty()) {
            Text("История чеков", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandColors.Ink, modifier = Modifier.padding(top = 4.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(savedItems, key = { it.id }) { item ->
                    SavedRow(
                        item = item,
                        onOpen = { onSelectItem(item) },
                        onRepeat = { onRepeatItem(item) },
                        onTogglePin = { onTogglePin(item.id) },
                        onDelete = { onDeleteItem(item.id) },
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = link,
                    onValueChange = onLinkChange,
                    label = { Text("Ссылка / данные QR-кода") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onScanClick()
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .background(BrandColors.Blush, RoundedCornerShape(14.dp))
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Сканировать QR", tint = BrandColors.Coral)
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = onCaptionChange,
                label = { Text("Номер автобуса") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("Текст сверху (необязательно)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            Button(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onReview()
                },
                enabled = !loading && canGenerate,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandColors.Coral,
                    contentColor = Color.White,
                    disabledContainerColor = BrandColors.Disabled,
                ),
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Сформировать билет", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (error != null) Text(error, color = BrandColors.Error, fontSize = 14.sp)
        }
    }
}

@Composable
private fun SavedRow(
    item: SavedItem,
    onOpen: () -> Unit,
    onRepeat: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    var showActions by remember { mutableStateOf(false) }
    val primary = item.caption.ifBlank { item.title.ifBlank { item.link } }
    val date = remember(item.issuedAtMillis) { formatTicketDate(item.issuedAtMillis) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BrandColors.Blush)
            .clickable(onClick = onOpen, onClickLabel = "Открыть чек")
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (item.pinnedAtMillis != null) {
                    Icon(Icons.Filled.PushPin, contentDescription = "Закреплён", tint = BrandColors.Muted, modifier = Modifier.size(15.dp))
                }
                Text(primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(date, fontSize = 12.sp, color = BrandColors.Muted)
            if (primary != item.link) {
                Text(item.link, fontSize = 12.sp, color = BrandColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box {
            IconButton(onClick = { showActions = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Действия с чеком", tint = BrandColors.Muted)
            }
            DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                DropdownMenuItem(text = { Text("Открыть оригинал") }, onClick = { showActions = false; onOpen() })
                DropdownMenuItem(text = { Text("Повторить с текущим временем") }, onClick = { showActions = false; onRepeat() })
                DropdownMenuItem(
                    text = { Text(if (item.pinnedAtMillis == null) "Закрепить" else "Открепить") },
                    onClick = { showActions = false; onTogglePin() },
                )
                DropdownMenuItem(text = { Text("Удалить") }, onClick = { showActions = false; onDelete() })
            }
        }
    }
}

private fun formatTicketDate(millis: Long?): String {
    if (millis == null) return "Дата создания не сохранена"
    return SimpleDateFormat("d MMMM yyyy HH:mm", Locale("ru", "RU")).format(Date(millis))
}

@Composable
private fun TicketOverlay(ticket: Ticket, classic: Boolean, onClose: () -> Unit) {
    MaxBrightnessEffect()
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val qrBitmap = remember(ticket.token) { QrGenerator.create(ticket.token) }
    val qrImage: ImageBitmap = remember(qrBitmap) { qrBitmap.asImageBitmap() }
    val dateText = remember(ticket.issuedAtMillis) { formatTicketDate(ticket.issuedAtMillis) }

    val printTicket = { printReceipt(context, ticket, dateText, qrBitmap) }
    val shareTicket = {
        val label = if (classic) "Билет Avtobys" else "Чек QRArest"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$label №${ticket.id}: ${ticket.token}")
        }
        context.startActivity(Intent.createChooser(send, null))
    }

    if (!classic) {
        BlueReceipt(ticket, qrImage, dateText, onClose, printTicket, shareTicket)
        return
    }

    var expanded by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(0f) }

    BoxWithConstraints(Modifier.fillMaxSize().background(TicketBackdrop)) {
        val full = maxHeight
        val width = maxWidth
        val collapsedH = full * 0.8f
        val baseH = if (expanded) full else collapsedH
        val dragDp = with(LocalDensity.current) { dragOffset.toDp() }
        val targetH = (baseH - dragDp).coerceIn(full * 0.5f, full)
        val h by animateDpAsState(
            targetValue = if (dragging) targetH else baseH,
            animationSpec = if (dragging) snap() else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
            label = "cardHeight",
        )
        val t = ((h - collapsedH) / (full - collapsedH)).coerceIn(0f, 1f)

        Column(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Билет Avtobys. Оплата проезда", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TicketSuccess, modifier = Modifier.size(60.dp))
            Text("Ваш платеж принят", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
        }

        val cardShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(h)
                .shadow(12.dp, cardShape)
                .background(Color.White, cardShape)
                .pointerInput(expanded) {
                    detectVerticalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = {
                            dragging = false
                            val dy = dragOffset
                            if (expanded) {
                                if (dy > 100.dp.toPx()) expanded = false
                            } else if (dy < -50.dp.toPx()) {
                                expanded = true
                            } else if (dy > 130.dp.toPx()) {
                                onClose()
                            }
                            dragOffset = 0f
                        },
                        onDragCancel = { dragging = false; dragOffset = 0f },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount
                        },
                    )
                }
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .padding(top = 8.dp, bottom = 2.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .background(Color(0xFFCCCCCC), CircleShape)
                    .clickable { expanded = !expanded },
            )

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ticket.title.ifBlank { "Покажите QR-код контроллеру" },
                    fontSize = lerp(16.sp, 20.sp, t),
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.Black)
                }
            }

            Spacer(Modifier.weight(1f))

            Image(
                bitmap = qrImage,
                contentDescription = "QR-код билета",
                modifier = Modifier
                    .size(lerp(200.dp, minOf(300.dp, width - 56.dp), t))
                    .background(Color.White),
            )

            Text(
                text = "Покажите QR-код контроллеру",
                fontSize = lerp(12.sp, 14.sp, t),
                color = TicketHint,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )

            Text(
                text = ticket.customCaption,
                fontSize = lerp(18.sp, 24.sp, t),
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp),
            )

            Column(
                Modifier.padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(dateText, fontSize = lerp(12.sp, 14.sp, t), color = Color.Black)
                Text("Сумма ${ticket.amountTenge} ₸", fontSize = lerp(12.sp, 14.sp, t), fontWeight = FontWeight.Light, color = Color.Black)
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ActionButton(Icons.Outlined.Receipt, "Квитанция", printTicket)
                ActionButton(Icons.Filled.Share, "Поделиться", shareTicket)
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        Modifier.clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.Black, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 12.sp, color = Color.Black)
    }
}

@Composable
private fun MaxBrightnessEffect() {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val window = activity?.window
        val original = window?.attributes?.screenBrightness
        if (window != null) {
            window.attributes = window.attributes.also { it.screenBrightness = 1f }
        }
        onDispose {
            if (window != null) {
                window.attributes = window.attributes.also {
                    it.screenBrightness = original ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
