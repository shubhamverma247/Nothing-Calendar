package com.dotfield.dotcal.data.provider

/** Null intent supports non-editor callers by comparing their original snapshot. */
internal fun shouldWriteProviderColor(
    updatingExisting: Boolean,
    colorEdited: Boolean?,
    requestedHex: String?,
    originalHex: String?,
): Boolean = !updatingExisting || (colorEdited ?: !requestedHex.equals(originalHex, ignoreCase = true))

data class ProviderEventColor(val key: String, val hex: String)

internal sealed interface ProviderColorWrite {
    data object Keep : ProviderColorWrite
    data object Default : ProviderColorWrite
    data class Key(val key: String) : ProviderColorWrite
    data object Unsupported : ProviderColorWrite
}

internal fun providerColorWrite(
    requestedHex: String?,
    currentDisplayHex: String?,
    colors: List<ProviderEventColor>,
): ProviderColorWrite {
    if (requestedHex == null) return ProviderColorWrite.Default
    if (requestedHex.equals(currentDisplayHex, ignoreCase = true)) return ProviderColorWrite.Keep
    return colors.firstOrNull { it.hex.equals(requestedHex, ignoreCase = true) }
        ?.let { ProviderColorWrite.Key(it.key) } ?: ProviderColorWrite.Unsupported
}

internal fun providerColorSyncVersion(baseHash: Int, eventHex: String?, calendarHex: String): Int =
    31 * baseHash + (eventHex ?: calendarHex).hashCode()

internal fun providerColorMatchesRequest(requestedHex: String?, writtenKey: String?, observed: ProviderColorSnapshot): Boolean {
    if (requestedHex == null) return observed.key == null && observed.color == null
    val observedHex = observed.color?.let { "#" + (it and 0xFFFFFF).toString(16).padStart(6, '0') }
    return writtenKey != null && observed.key == writtenKey && requestedHex.equals(observedHex, ignoreCase = true)
}

/** Provider snapshots are held only for the last in-memory bulk undo. */
data class ProviderColorSnapshot(val key: String?, val color: Int?)
data class ProviderColorUndo(
    val calendarId: Long,
    val eventId: Long,
    val before: ProviderColorSnapshot,
    val after: ProviderColorSnapshot,
)

internal fun providerColorGuard(calendarId: Long, snapshot: ProviderColorSnapshot): Pair<String, List<String>> {
    val predicates = mutableListOf("calendar_id = ?", "deleted = 0")
    val args = mutableListOf(calendarId.toString())
    fun addNullable(column: String, value: String?) {
        if (value == null) predicates += "$column IS NULL"
        else {
            predicates += "$column IS ?"
            args += value
        }
    }
    addNullable("eventColor_index", snapshot.key)
    addNullable("eventColor", snapshot.color?.toString())
    return predicates.joinToString(" AND ") to args
}

class ProviderColorUnavailableException : IllegalStateException("Calendar color is unavailable")
