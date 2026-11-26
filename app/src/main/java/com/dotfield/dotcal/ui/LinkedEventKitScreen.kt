package com.dotfield.dotcal.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotfield.dotcal.R
import com.dotfield.dotcal.data.kits.LinkedEventKitPlanner
import com.dotfield.dotcal.data.kits.LinkedEventKitPreview
import com.dotfield.dotcal.data.kits.LinkedEventKitTemplate
import com.dotfield.dotcal.data.kits.LinkedEventKitTemplates
import com.dotfield.dotcal.data.kits.LinkedKitRole
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
internal fun LinkedEventKitScreen(
    palette: DotCalPalette,
    use24HourFormat: Boolean,
    onBack: () -> Unit,
    onApply: (LinkedEventKitPreview) -> Unit,
) {
    val context = LocalContext.current
    val templates = listOf(
        LinkedEventKitTemplates.meeting.copy(
            name = stringResource(R.string.linked_kits_meeting_name),
            preparationTitle = stringResource(R.string.linked_kits_meeting_prep),
            followUpTitle = stringResource(R.string.linked_kits_meeting_follow_up),
        ),
        LinkedEventKitTemplates.travel.copy(
            name = stringResource(R.string.linked_kits_travel_name),
            preparationTitle = stringResource(R.string.linked_kits_travel_prep),
            followUpTitle = stringResource(R.string.linked_kits_travel_follow_up),
        ),
        LinkedEventKitTemplates.deadline.copy(
            name = stringResource(R.string.linked_kits_deadline_name),
            preparationTitle = stringResource(R.string.linked_kits_deadline_prep),
            followUpTitle = stringResource(R.string.linked_kits_deadline_follow_up),
        ),
    )
    var templateId by remember { mutableStateOf(LinkedEventKitTemplates.meeting.id) }
    val template = templates.first { it.id == templateId }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(1)) }
    var time by remember { mutableStateOf(LocalTime.of(9, 0)) }
    var pendingPreview by remember { mutableStateOf<LinkedEventKitPreview?>(null) }
    val preview = remember(template, title, date, time) {
        LinkedEventKitPlanner.preview(
            template,
            title,
            date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        Box(modifier = Modifier.fillMaxWidth().height(56.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), tint = palette.primaryText)
            }
            Text(
                stringResource(R.string.linked_kits_title),
                color = palette.primaryText,
                fontFamily = LocalHeadingFont.current,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            HorizontalDivider(color = palette.line.copy(alpha = 0.55f), modifier = Modifier.align(Alignment.BottomCenter))
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.linked_kits_blurb), color = palette.secondaryText, fontFamily = mono, fontSize = 13.sp, lineHeight = 18.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                templates.forEach { option ->
                    KitChoice(option, option.id == templateId, palette) { templateId = option.id }
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.linked_kits_anchor_title)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.primaryText,
                    unfocusedTextColor = palette.primaryText,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.line,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.secondaryText,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KitValueButton(date.format(editorDateFormatter), palette, Modifier.weight(1f)) {
                    DatePickerDialog(context, { _, year, month, day -> date = LocalDate.of(year, month + 1, day) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                }
                KitValueButton(time.format(if (use24HourFormat) timeFormatter else editorTimeFormatter), palette, Modifier.weight(1f)) {
                    TimePickerDialog(context, { _, hour, minute -> time = LocalTime.of(hour, minute) }, time.hour, time.minute, use24HourFormat).show()
                }
            }
            Text(stringResource(R.string.linked_kits_preview), color = palette.primaryText, fontFamily = LocalHeadingFont.current, fontWeight = FontWeight.SemiBold)
            if (preview == null) {
                Text(stringResource(R.string.linked_kits_enter_title), color = palette.secondaryText, fontFamily = mono, fontSize = 13.sp)
            } else {
                preview.items.forEach { item ->
                    val start = Instant.ofEpochMilli(item.startTimeMs).atZone(ZoneId.systemDefault())
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.eventCardSurface).padding(16.dp),
                    ) {
                        Text(
                            stringResource(
                                when (item.role) {
                                    LinkedKitRole.Preparation -> R.string.linked_kits_preparation
                                    LinkedKitRole.Anchor -> R.string.linked_kits_anchor
                                    LinkedKitRole.FollowUp -> R.string.linked_kits_follow_up
                                },
                            ),
                            color = palette.accent,
                            fontFamily = mono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(item.title, color = palette.primaryText, fontFamily = mono, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${start.toLocalDate().format(editorDateFormatter)} · ${start.toLocalTime().format(if (use24HourFormat) timeFormatter else editorTimeFormatter)}",
                            color = palette.secondaryText,
                            fontFamily = mono,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            Button(
                onClick = { pendingPreview = preview },
                enabled = preview != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
            ) {
                Text(stringResource(R.string.linked_kits_create), fontFamily = mono, fontWeight = FontWeight.Bold)
            }
        }
    }

    pendingPreview?.let { confirmedPreview ->
        AlertDialog(
            onDismissRequest = { pendingPreview = null },
            title = { Text(stringResource(R.string.linked_kits_confirm_title)) },
            text = { Text(stringResource(R.string.linked_kits_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { pendingPreview = null; onApply(confirmedPreview) }) {
                    Text(stringResource(R.string.linked_kits_create))
                }
            },
            dismissButton = { TextButton(onClick = { pendingPreview = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun KitChoice(option: LinkedEventKitTemplate, selected: Boolean, palette: DotCalPalette, onClick: () -> Unit) {
    Text(
        option.name,
        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (selected) palette.accent else palette.eventCardSurface).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        color = if (selected) Color.White else palette.primaryText,
        fontFamily = mono,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun KitValueButton(label: String, palette: DotCalPalette, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label,
        modifier = modifier.clip(RoundedCornerShape(20.dp)).background(palette.eventCardSurface).clickable(onClick = onClick).padding(16.dp),
        color = palette.primaryText,
        fontFamily = mono,
        fontWeight = FontWeight.SemiBold,
    )
}
