package com.example.qrgen

import java.util.Locale
import java.util.UUID

data class SavedItem(
    val id: String = UUID.randomUUID().toString(),
    val link: String,
    val caption: String,
    val title: String = "",
    val fromScan: Boolean = false,
    val issuedAtMillis: Long? = null,
    val qrPayload: String? = null,
    val pinnedAtMillis: Long? = null,
) {
    val payload: String get() = qrPayload ?: link

    fun repeated(now: Long = System.currentTimeMillis()): SavedItem {
        val newId = UUID.randomUUID().toString().uppercase(Locale.ROOT)
        val token = if (fromScan) payload else {
            val address = link.substringBefore('#')
            val fragment = link.removePrefix(address)
            val separator = when {
                address.endsWith("?") || address.endsWith("&") -> ""
                address.contains("?") -> "&"
                else -> "?"
            }
            "${address}${separator}ticket_id=${newId}${fragment}"
        }
        return copy(id = newId, issuedAtMillis = now, qrPayload = token, pinnedAtMillis = null)
    }

    fun togglePin(now: Long = System.currentTimeMillis()): SavedItem =
        copy(pinnedAtMillis = if (pinnedAtMillis == null) now else null)
}

internal fun List<SavedItem>.inHistoryOrder(): List<SavedItem> = sortedWith(
    compareByDescending<SavedItem> { it.pinnedAtMillis }.thenByDescending { it.issuedAtMillis }
)
