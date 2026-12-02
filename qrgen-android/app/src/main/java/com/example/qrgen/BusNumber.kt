package com.example.qrgen

import java.util.Locale

private val busNumberPattern = Regex(
    """(?<![\p{L}\p{N}])([0-9]{3})[\p{Zs}\p{Pd}\t]*([A-Za-z]{2,3})[\p{Zs}\p{Pd}\t]*([0-9]{2})(?![\p{L}\p{N}])"""
)

internal fun findBusNumber(text: String): String? =
    busNumberPattern.findAll(text)
        .map { it.asBusNumber() }
        .distinct()
        .toList()
        .singleOrNull()

internal fun normalizeBusNumber(text: String): String? =
    busNumberPattern.matchEntire(text.trim())?.asBusNumber()

private fun MatchResult.asBusNumber(): String {
    val (digits, letters, region) = destructured
    return digits + letters.uppercase(Locale.ROOT) + region
}

internal class ScanNumberConsensus {
    private var lastReading: Pair<String, String>? = null
    private var lastReadAtMillis = 0L
    private var matchingFrames = 0

    fun isStable(payload: String, number: String, timestampMillis: Long): Boolean {
        val reading = payload to number
        matchingFrames = if (reading == lastReading && timestampMillis - lastReadAtMillis <= 1_500) {
            if (timestampMillis - lastReadAtMillis < 80) return false
            matchingFrames + 1
        } else {
            1
        }
        lastReading = reading
        lastReadAtMillis = timestampMillis
        return matchingFrames >= 2
    }
}
