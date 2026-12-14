package com.dotfield.dotcal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotfield.dotcal.R
import com.dotfield.dotcal.data.CalendarEvent
import com.dotfield.dotcal.data.baseEventId
import com.dotfield.dotcal.data.insights.OnThisDayMemory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sheetDateFormatter: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("EEEE, dd MMM", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventListSheet(
    selectedDate: LocalDate,
    events: List<CalendarEvent>,
    palette: DotCalPalette,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onAddShift: (() -> Unit)? = null,
    showAddShiftProBadge: Boolean = false,
    onEdit: (CalendarEvent) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.dialogSurface,
        contentColor = palette.primaryText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDragHandle(palette) },
    ) {
        Column(modifier = Modifier.fillMaxWidth().background(palette.dialogSurface).padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(selectedDate.format(sheetDateFormatter), fontFamily = mono, fontSize = 16.sp, color = palette.primaryText)
            Spacer(modifier = Modifier.height(16.dp))
            if (events.isEmpty()) {
                Text(stringResource(R.string.agenda_no_events), modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), fontFamily = mono, fontSize = 14.sp, color = palette.dimText, textAlign = TextAlign.Center)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    lazyItems(events, key = { it.id }) { event ->
                        EventRow(
                            event = event,
                            palette = palette,
                            onClick = { onEdit(event) },
                            modifier = Modifier.animateItem(),
                            showCalendarColor = true,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 24.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        stringResource(R.string.agenda_add_event),
                        fontFamily = mono,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onAddShift != null) {
                    val shiftButtonShape = RoundedCornerShape(16.dp)
                    Button(
                        onClick = onAddShift,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .border(1.dp, palette.accent.copy(alpha = 0.45f), shiftButtonShape),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(0.dp),
                        shape = shiftButtonShape,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.menu_add_shift),
                                    fontFamily = mono,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (showAddShiftProBadge) {
                                Text(
                                    stringResource(R.string.badge_pro),
                                    color = Color.White,
                                    fontFamily = mono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 5.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .border(1.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EventRow(
    event: CalendarEvent,
    palette: DotCalPalette,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    showCalendarColor: Boolean = false,
) {
    val calendarMarkerColor = eventRowCalendarMarkerColor(event, palette, showCalendarColor)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.eventCardSurface)
            .then(if (event.isGhost) Modifier.ghostDottedCardBorder(palette, 16f) else Modifier.border(1.dp, palette.eventCardBorder, RoundedCornerShape(16.dp)))
            .graphicsLayer { alpha = if (event.isGhost) 0.72f else 1f }
            .noRippleClickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (calendarMarkerColor != null) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(calendarMarkerColor),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(event.timeRange(), color = palette.secondaryText, fontFamily = mono, fontSize = 12.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(event.title, color = palette.primaryText, fontFamily = mono, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (event.location.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        event.location,
                        color = palette.secondaryText,
                        fontFamily = mono,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (onClick != null) {
            Spacer(modifier = Modifier.width(12.dp))
            EventCardChevron(tint = palette.eventCardChevron)
        }
    }
}

@Composable
internal fun EventCardChevron(tint: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val strokeWidth = 2.dp.toPx()
        val startX = 9.dp.toPx()
        val midX = 15.dp.toPx()
        val topY = 7.dp.toPx()
        val midY = 12.dp.toPx()
        val bottomY = 17.dp.toPx()
        drawLine(tint, Offset(startX, topY), Offset(midX, midY), strokeWidth = strokeWidth)
        drawLine(tint, Offset(midX, midY), Offset(startX, bottomY), strokeWidth = strokeWidth)
    }
}

@Composable
internal fun AgendaPreview(
    selectedDate: LocalDate,
    events: List<CalendarEvent>,
    forecast: List<DayDensityForecastItem>,
    palette: DotCalPalette,
    onThisDayMemories: List<OnThisDayMemory> = emptyList(),
    selectedEventIds: Set<String> = emptySet(),
    onAdd: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onEventClick: (CalendarEvent) -> Unit,
    onMemoryClick: (String) -> Unit = {},
    onMemoryDismiss: () -> Unit = {},
    onSelectionStart: (CalendarEvent) -> Unit = {},
    onSelectionToggle: (CalendarEvent) -> Unit = {},
    onSelectionClear: () -> Unit = {},
    onBulkActionClick: () -> Unit = {},
) {
    val agendaStartDate = LocalDate.now()
    val selectionMode = selectedEventIds.isNotEmpty()
    val visibleEvents = remember(events, agendaStartDate) {
        events
            .filter { it.isTask == 0 && !it.localDate().isBefore(agendaStartDate) }
            .sortedBy { it.startTimeMs }
    }
    val eventsByDate = remember(visibleEvents) { visibleEvents.groupBy { it.localDate() } }
    val dateIndex = remember(eventsByDate) {
        buildMap {
            var index = 0
            eventsByDate.forEach { (date, dateEvents) ->
                put(date, index)
                index += 1 + dateEvents.size
            }
        }
    }
    val listState = rememberLazyListState()
    // The "On This Day" card occupies index 0 when present, pushing the date headers down by one.
    val headerOffset = if (onThisDayMemories.isNotEmpty()) 1 else 0
    LaunchedEffect(selectedDate, dateIndex, headerOffset) {
        val targetIndex = (dateIndex[selectedDate] ?: 0) + headerOffset
        listState.animateScrollToItem(targetIndex)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.calendarSurface),
    ) {
        if (selectionMode) {
            AgendaSelectionBar(
                count = selectedEventIds.size,
                palette = palette,
                onClear = onSelectionClear,
                onActions = onBulkActionClick,
            )
        }
        DayDensityForecastStrip(
            forecast = forecast,
            selectedDate = selectedDate,
            palette = palette,
            onDateSelected = onDateSelected,
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 0.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onThisDayMemories.isNotEmpty()) {
                item(key = "on-this-day") {
                    OnThisDayCard(
                        memories = onThisDayMemories,
                        palette = palette,
                        onMemoryClick = onMemoryClick,
                        onDismiss = onMemoryDismiss,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
            }
            if (visibleEvents.isEmpty()) {
                item {
                    AgendaEndOfDayState(
                        palette = palette,
                        modifier = Modifier.fillParentMaxHeight(0.82f),
                        onAdd = onAdd,
                    )
                }
            } else {
                eventsByDate.forEach { (date, dateEvents) ->
                    item(key = "agenda-header-$date") {
                        AgendaDateHeader(
                            date = date,
                            isFirst = date == agendaStartDate,
                            palette = palette,
                        )
                    }
                    lazyItems(dateEvents, key = { it.id }) { event ->
                        AgendaEventCard(
                            event = event,
                            palette = palette,
                            selected = event.baseEventId() in selectedEventIds,
                            selectionMode = selectionMode,
                            onClick = {
                                if (selectionMode) onSelectionToggle(event) else onEventClick(event)
                            },
                            onLongClick = { onSelectionStart(event) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                item {
                    AgendaEndOfDayState(
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        onAdd = onAdd,
                    )
                }
            }
        }
    }
}

@Composable
private fun AgendaSelectionBar(
    count: Int,
    palette: DotCalPalette,
    onClear: () -> Unit,
    onActions: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.topBarSurface)
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClear) {
            Icon(Icons.Default.Close, contentDescription = "Clear selection", tint = palette.primaryText)
        }
        Text(
            pluralStringResource(R.plurals.count_selected, count, count),
            color = palette.primaryText,
            fontFamily = LocalHeadingFont.current,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onActions) {
            Icon(Icons.Default.MoreVert, contentDescription = "Bulk actions", tint = palette.primaryText)
        }
    }
}

@Composable
private fun DayDensityForecastStrip(
    forecast: List<DayDensityForecastItem>,
    selectedDate: LocalDate,
    palette: DotCalPalette,
    onDateSelected: (LocalDate) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.calendarSurface)
            .padding(start = 13.dp, end = 13.dp, top = 4.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        forecast.forEach { item ->
            DayDensityDot(
                item = item,
                selected = item.date == selectedDate,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = { onDateSelected(item.date) },
            )
        }
    }
}

@Composable
private fun DayDensityDot(
    item: DayDensityForecastItem,
    selected: Boolean,
    palette: DotCalPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dotSize = when (item.intensity) {
        0 -> 7.dp
        1 -> 11.dp
        2 -> 15.dp
        else -> 19.dp
    }
    val fillColor = when (item.intensity) {
        0 -> Color.Transparent
        1 -> palette.accent.copy(alpha = 0.32f)
        2 -> palette.accent.copy(alpha = 0.62f)
        else -> palette.accent
    }
    val outlineColor = if (selected) palette.primaryText else palette.line
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            item.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, locale),
            color = if (selected) palette.primaryText else palette.secondaryText,
            fontFamily = mono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .border(if (selected) 1.5.dp else 0.dp, outlineColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(fillColor)
                    .border(1.dp, if (item.intensity == 0) palette.line else Color.Transparent, CircleShape),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AgendaEventCard(
    event: CalendarEvent,
    palette: DotCalPalette,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardBg = if (palette.isDark) palette.dialogSurface else palette.eventCardSurface
    val accentStrip = event.displayColor(palette)
    val cardShape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .drawBehind {
                drawRect(cardBg)
                drawRect(accentStrip.copy(alpha = if (event.isGhost) 0.42f else 1f), topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height))
            }
            .then(if (event.isGhost) Modifier.ghostDottedCardBorder(palette, 16f) else Modifier.border(1.dp, palette.eventCardBorder, cardShape))
            .graphicsLayer { alpha = if (event.isGhost) 0.74f else 1f }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 16.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (selectionMode) {
            AgendaSelectionDot(selected = selected, palette = palette)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                event.agendaTimeRange(),
                color = palette.secondaryText,
                fontFamily = mono,
                fontSize = 12.sp,
                letterSpacing = 0.2.sp,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                event.title,
                color = palette.primaryText,
                fontFamily = mono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (event.location.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryText),
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        event.location,
                        color = palette.secondaryText,
                        fontFamily = mono,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun Modifier.ghostDottedCardBorder(palette: DotCalPalette, radiusDp: Float): Modifier = drawBehind {
    drawRoundRect(
        color = palette.primaryText.copy(alpha = if (palette.isDark) 0.60f else 0.44f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusDp.dp.toPx(), radiusDp.dp.toPx()),
        style = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())),
        ),
    )
}

@Composable
private fun AgendaSelectionDot(selected: Boolean, palette: DotCalPalette) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) palette.accent else Color.Transparent)
            .border(1.dp, if (selected) palette.accent else palette.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
internal fun AgendaDateHeader(date: LocalDate, isFirst: Boolean, palette: DotCalPalette) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 0.dp else 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            date.dayOfMonth.toString().padStart(2, '0'),
            color = palette.primaryText,
            fontFamily = LocalHeadingFont.current,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 26.sp,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, locale),
                color = palette.accent,
                fontFamily = mono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
            Text(
                date.month.getDisplayName(java.time.format.TextStyle.SHORT, locale),
                color = palette.secondaryText,
                fontFamily = mono,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.5.dp)
                .background(palette.line),
        )
    }
}

@Composable
private fun AgendaEndOfDayState(
    palette: DotCalPalette,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AgendaCalendarOutlineIcon(tint = palette.dimText)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            stringResource(R.string.agenda_all_caught_up),
            color = palette.dimText,
            fontFamily = mono,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            stringResource(R.string.agenda_add_event),
            color = palette.accent,
            fontFamily = mono,
            fontSize = 16.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAdd)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun AgendaCalendarOutlineIcon(tint: Color) {
    Canvas(modifier = Modifier.size(38.dp)) {
        val stroke = 1.6.dp.toPx()
        val radius = 5.dp.toPx()
        val left = 3.dp.toPx()
        val top = 6.dp.toPx()
        val right = size.width - 3.dp.toPx()
        val bottom = size.height - 3.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            style = Stroke(width = stroke),
        )
        drawLine(tint, Offset(left, 15.dp.toPx()), Offset(right, 15.dp.toPx()), strokeWidth = stroke)
        drawLine(tint, Offset(12.dp.toPx(), 3.dp.toPx()), Offset(12.dp.toPx(), 9.dp.toPx()), strokeWidth = stroke)
        drawLine(tint, Offset(26.dp.toPx(), 3.dp.toPx()), Offset(26.dp.toPx(), 9.dp.toPx()), strokeWidth = stroke)
        val dotRadius = 1.4.dp.toPx()
        listOf(12.dp, 19.dp, 26.dp).forEach { x ->
            drawCircle(tint, radius = dotRadius, center = Offset(x.toPx(), 23.dp.toPx()))
        }
    }
}

@Composable
private fun CalendarEvent.timeRange(): String {
    if (isAllDay == 1) return stringResource(R.string.event_all_day)
    val start = Instant.ofEpochMilli(startTimeMs).atZone(ZoneId.systemDefault()).toLocalTime()
    val end = Instant.ofEpochMilli(endTimeMs).atZone(ZoneId.systemDefault()).toLocalTime()
    return stringResource(R.string.time_range, start.format(timeFormatter), end.format(timeFormatter))
}

@Composable
private fun CalendarEvent.agendaTimeRange(): String {
    if (isAllDay == 1) return stringResource(R.string.event_all_day)
    val start = Instant.ofEpochMilli(startTimeMs).atZone(ZoneId.systemDefault()).toLocalTime()
    val end = Instant.ofEpochMilli(endTimeMs).atZone(ZoneId.systemDefault()).toLocalTime()
    return stringResource(R.string.time_range, start.format(timeFormatter), end.format(timeFormatter))
}
