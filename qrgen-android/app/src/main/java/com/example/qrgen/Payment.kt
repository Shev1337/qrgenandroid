package com.example.qrgen

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

internal const val RECEIPT_AMOUNT_TENGE = 80

data class Ticket(
    val id: String = UUID.randomUUID().toString().take(8).uppercase(),
    val issuedAtMillis: Long? = System.currentTimeMillis(),
    val amountTenge: Int = RECEIPT_AMOUNT_TENGE,
    val token: String,
    val customCaption: String = "КОНТРОЛЛЕРУ №42",
    val title: String = "",
)

interface PaymentRepository {
    suspend fun pay(): Ticket
}

class FakePaymentRepository : PaymentRepository {
    override suspend fun pay(): Ticket {
        val id = UUID.randomUUID().toString().take(8).uppercase()
        return Ticket(
            id = id,
            issuedAtMillis = System.currentTimeMillis(),
            token = "https://avtobys.kz/ticket/$id?rnd=${UUID.randomUUID().toString().take(6)}",
            customCaption = "721BG04"
        )
    }
}

sealed interface UiState {
    object Idle : UiState
    object Loading : UiState
    data class Ready(val ticket: Ticket) : UiState
    data class Error(val message: String) : UiState
}

class TicketViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("qr_prefs", Context.MODE_PRIVATE)

    var state: UiState by mutableStateOf(UiState.Idle)
        private set

    var savedItems: List<SavedItem> by mutableStateOf(loadSavedItems())
        private set

    private fun loadSavedItems(): List<SavedItem> {
        val jsonStr = prefs.getString("saved_items_json", "[]") ?: "[]"
        val list = mutableListOf<SavedItem>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val link = obj.optString("link")
                if (link.isBlank()) continue
                list.add(
                    SavedItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        link = link,
                        caption = obj.optString("caption", ""),
                        title = obj.optString("title", ""),
                        fromScan = obj.optBoolean("from_scan"),
                        issuedAtMillis = obj.optLong("issued_at", 0L).takeIf { it > 0 },
                        qrPayload = obj.optString("payload").takeIf { !obj.isNull("payload") && it.isNotEmpty() },
                        pinnedAtMillis = obj.optLong("pinned_at", 0L).takeIf { it > 0 },
                    )
                )
            }
        } catch (_: Exception) {}
        return list.inHistoryOrder()
    }

    private fun persistItems(items: List<SavedItem>) {
        val arr = JSONArray()
        for (item in items) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("link", item.link)
                put("caption", item.caption)
                put("title", item.title)
                put("from_scan", item.fromScan)
                put("issued_at", item.issuedAtMillis)
                put("payload", item.qrPayload)
                put("pinned_at", item.pinnedAtMillis)
            }
            arr.put(obj)
        }
        prefs.edit().putString("saved_items_json", arr.toString()).apply()
        savedItems = items.inHistoryOrder()
    }

    fun deleteItem(id: String) {
        persistItems(savedItems.filter { it.id != id })
    }

    fun openSavedItem(item: SavedItem) {
        showTicket(item)
    }

    fun repeatSavedItem(item: SavedItem) {
        saveAndShow(item.copy(caption = item.caption.ifBlank { "721BG04" }.uppercase(Locale.ROOT)).repeated())
    }

    fun togglePin(id: String) {
        persistItems(savedItems.map { if (it.id == id) it.togglePin() else it })
    }

    internal fun confirmReceipt(draft: SavedItem) {
        saveAndShow(draft.copy(issuedAtMillis = System.currentTimeMillis()))
    }

    private fun saveAndShow(item: SavedItem) {
        persistItems(listOf(item) + savedItems)
        showTicket(item)
    }

    private fun showTicket(item: SavedItem) {
        state = UiState.Ready(
            Ticket(
                id = item.id.take(8).uppercase(Locale.ROOT),
                issuedAtMillis = item.issuedAtMillis,
                token = item.payload,
                customCaption = item.caption.ifBlank { "721BG04" }.uppercase(Locale.ROOT),
                title = item.title,
            )
        )
    }

    fun close() {
        state = UiState.Idle
    }
}
