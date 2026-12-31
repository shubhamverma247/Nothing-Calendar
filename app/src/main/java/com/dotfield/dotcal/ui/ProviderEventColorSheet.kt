package com.dotfield.dotcal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dotfield.dotcal.R
import com.dotfield.dotcal.data.provider.ProviderEventColor
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderEventColorSheet(
    accountId: String,
    selectedColorHex: String?,
    calendarColorHex: String?,
    palette: DotCalPalette,
    loadColors: suspend (String) -> List<ProviderEventColor>,
    onDismiss: () -> Unit,
    onSelected: (String?) -> Unit,
) {
    var colors by remember(accountId) { mutableStateOf<List<ProviderEventColor>?>(null) }
    var failed by remember(accountId) { mutableStateOf(false) }
    LaunchedEffect(accountId) {
        try {
            colors = loadColors(accountId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.dialogSurface,
        contentColor = palette.primaryText,
    ) {
        LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding(), contentPadding = PaddingValues(20.dp)) {
            item {
                Text(stringResource(R.string.event_color), fontFamily = LocalHeadingFont.current, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(if (failed || colors?.isEmpty() == true) R.string.event_provider_colors_unavailable else R.string.event_provider_colors_hint), color = palette.secondaryText)
                Spacer(Modifier.height(12.dp))
                ProviderColorRow(stringResource(R.string.bulk_use_calendar_color), calendarColorHex, selectedColorHex == null, palette) { onSelected(null) }
                if (colors == null && !failed) CircularProgressIndicator(Modifier.padding(16.dp), color = palette.accent)
            }
            items(colors.orEmpty(), key = { it.key }) { color ->
                ProviderColorRow(stringResource(R.string.event_provider_color_label, color.hex), color.hex, color.hex.equals(selectedColorHex, true), palette) { onSelected(color.hex) }
            }
        }
    }
}

@Composable
private fun ProviderColorRow(label: String, hex: String?, selected: Boolean, palette: DotCalPalette, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).background(hex?.let { Color(parseColor(it)) } ?: palette.accent, CircleShape))
        Text(label, Modifier.weight(1f).padding(horizontal = 16.dp), color = palette.primaryText)
        RadioButton(selected = selected, onClick = onClick, colors = RadioButtonDefaults.colors(selectedColor = palette.accent))
    }
}
