package com.example.qrgen

import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.google.zxing.WriterException
import java.util.Locale

internal val ReceiptDraftSaver = Saver<SavedItem?, Bundle>(
    save = { draft ->
        draft?.let {
            Bundle().apply {
                putString("id", it.id)
                putString("link", it.link)
                putString("caption", it.caption)
                putString("title", it.title)
                putBoolean("fromScan", it.fromScan)
                putString("qrPayload", it.qrPayload)
            }
        }
    },
    restore = {
        SavedItem(
            id = requireNotNull(it.getString("id")),
            link = requireNotNull(it.getString("link")),
            caption = it.getString("caption").orEmpty(),
            title = it.getString("title").orEmpty(),
            fromScan = it.getBoolean("fromScan"),
            qrPayload = it.getString("qrPayload"),
        )
    },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReceiptConfirmation(
    draft: SavedItem,
    onDismiss: () -> Unit,
    onRescan: (() -> Unit)?,
    onConfirm: (SavedItem) -> Unit,
) {
    var number by rememberSaveable(draft.id) { mutableStateOf(draft.caption) }
    var title by rememberSaveable(draft.id) { mutableStateOf(draft.title) }
    val formattedNumber = normalizeBusNumber(number)
    val invalidNumber = draft.fromScan && formattedNumber == null
    val preview = remember(draft.payload) {
        try {
            QrGenerator.create(draft.payload, sizePx = 480).asImageBitmap()
        } catch (_: WriterException) {
            null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BrandColors.Paper,
        contentColor = BrandColors.Ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Подтверждение чека",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Отменить создание чека")
                }
            }

            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(17.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Сумма в чеке", modifier = Modifier.weight(1f))
                        Text("$RECEIPT_AMOUNT_TENGE ₸", fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = BrandColors.Line)
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Номер автобуса") },
                        placeholder = { Text("837AY04") },
                        supportingText = if (invalidNumber) {
                            { Text("Введите номер в формате 837AY04.") }
                        } else null,
                        isError = invalidNumber,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            autoCorrect = false,
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(11.dp),
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Текст на чеке (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(11.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(17.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Данные QR-кода", color = BrandColors.Muted, fontWeight = FontWeight.SemiBold)
                    SelectionContainer { Text(draft.payload, style = MaterialTheme.typography.bodySmall) }
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = "QR-код на чеке",
                            modifier = Modifier.size(112.dp).align(Alignment.CenterHorizontally),
                        )
                    } else {
                        Text("Эти данные не помещаются в QR-код чека.", color = BrandColors.Error)
                    }
                }
            }

            HorizontalDivider(color = BrandColors.Line)
            if (onRescan != null) {
                TextButton(
                    onClick = onRescan,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    colors = ButtonDefaults.textButtonColors(contentColor = BrandColors.Burgundy),
                ) { Text("Пересканировать") }
            }
            Button(
                onClick = { onConfirm(draft.copy(caption = formattedNumber ?: number.uppercase(Locale.ROOT), title = title)) },
                enabled = number.isNotBlank() && !invalidNumber && preview != null,
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.Burgundy, contentColor = Color.White),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 50.dp),
            ) { Text("Создать чек", fontWeight = FontWeight.SemiBold) }
        }
    }
}
