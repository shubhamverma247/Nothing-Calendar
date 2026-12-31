package com.dotfield.dotcal.ui

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.os.SystemClock
import android.widget.Toast
import android.util.Log
import android.util.Size
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.dotfield.dotcal.glyph.DotCalGlyphBridge
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings as SettingsGearIcon
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.ColumnScope
import com.dotfield.dotcal.R
import com.dotfield.dotcal.data.billing.ProManager
import com.dotfield.dotcal.presentation.datecalculator.DateCalculatorViewModel
import androidx.datastore.preferences.core.edit
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.dotfield.dotcal.data.CalendarAccount
import com.dotfield.dotcal.data.CalendarEvent
import com.dotfield.dotcal.data.DotCalRepository
import com.dotfield.dotcal.data.EventEditorData
import com.dotfield.dotcal.data.LinkedEventKitMovePreview
import com.dotfield.dotcal.data.EventReminder
import com.dotfield.dotcal.data.BulkEditResult
import com.dotfield.dotcal.data.ics.IcsExporter
import com.dotfield.dotcal.data.ics.IcsParser
import com.dotfield.dotcal.data.ics.ParsedIcsItem
import com.dotfield.dotcal.data.insights.OnThisDayMemory
import com.dotfield.dotcal.data.qr.QrEventDecodeResult
import com.dotfield.dotcal.data.qr.QrEventPayloadCodec
import com.dotfield.dotcal.data.countdown.CountdownPinResult
import com.dotfield.dotcal.data.nlp.QuickAddParser
import com.dotfield.dotcal.data.nlp.QuickAddResult
import com.dotfield.dotcal.data.nlp.SmartQuickAddCommand
import com.dotfield.dotcal.data.privacy.AppLockState
import com.dotfield.dotcal.data.recurrence.ByDay
import com.dotfield.dotcal.data.recurrence.RecurrenceFreq
import com.dotfield.dotcal.data.recurrence.RecurrenceRule
import com.dotfield.dotcal.data.baseEventId
import com.dotfield.dotcal.data.isRecurrenceOccurrence
import com.dotfield.dotcal.data.RecurringEditScope
import com.dotfield.dotcal.data.SyncMetadata
import com.dotfield.dotcal.data.TaskEditorData
import com.dotfield.dotcal.data.attachments.EventFileAttachment
import com.dotfield.dotcal.data.profiles.FocusProfile
import com.dotfield.dotcal.data.shifts.ShiftPattern
import com.dotfield.dotcal.data.shifts.ShiftType
import com.dotfield.dotcal.data.shifts.SHIFT_PLAN_QR_EVENT_LIMIT
import com.dotfield.dotcal.data.scheduling.FindTimeForThisMatcher
import com.dotfield.dotcal.data.provider.hasMeaningfulMeetingDetails
import com.dotfield.dotcal.data.tasks.RepairMyDayPreview
import com.dotfield.dotcal.data.templates.EventTemplate
import com.dotfield.dotcal.data.trash.DeletedSnapshot
import com.dotfield.dotcal.prefs.AppLanguage
import com.dotfield.dotcal.prefs.CalendarPreferences
import com.dotfield.dotcal.prefs.calendarPreferencesDataStore
import com.dotfield.dotcal.launcher.DailyLauncherIconScheduler
import com.dotfield.dotcal.launcher.DynamicLauncherIconManager
import com.dotfield.dotcal.review.ReviewUsageStore
import com.dotfield.dotcal.BOOT_LANGUAGE_KEY
import com.dotfield.dotcal.applyAppLanguage
import com.dotfield.dotcal.reminders.shouldOpenFullScreenReminderSettings
import com.dotfield.dotcal.sync.CalendarSyncWorkScheduler
import com.dotfield.dotcal.share.CardImageExporter
import com.dotfield.dotcal.share.QrEventImageExporter
import com.dotfield.dotcal.share.ShiftPlanShareExporter
import com.dotfield.dotcal.widget.WidgetUpdateWorker
import com.dotfield.dotcal.ui.theme.NBlack
import com.dotfield.dotcal.ui.theme.NWhite
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal val mono = FontFamily.SansSerif
private const val BOOT_PREFS = "dotcal_boot"
private const val BOOT_THEME_KEY = "theme_mode"
private const val BOOT_ACCENT_KEY = "accent_color"
private const val BOOT_DEFAULT_VIEW_KEY = "default_view"
private const val BULK_UNDO_SNACKBAR_MILLIS = 4_000L
private const val ICS_IMPORT_TAG = "DotCalIcsImport"

internal fun shareViewDate(
    activeCalendarTab: CalendarTab,
    month: LocalDate,
    selectedDate: LocalDate,
): LocalDate = if (activeCalendarTab == CalendarTab.Month) month else selectedDate

private enum class DeleteSource { Editor, Detail }
private enum class BulkEventSheet { Actions, Shift, Calendar, Color, MoveDate, CopyDate }
private data class PendingDelete(
    val event: CalendarEvent,
    val scope: RecurringEditScope,
    val source: DeleteSource,
)

internal fun detailDeleteScope(event: CalendarEvent): RecurringEditScope? {
    return event.takeIf { it.isRecurrenceOccurrence() }?.let { RecurringEditScope.ThisEvent }
}

private data class PendingEventDrag(
    val change: EventDragChange,
    val scope: RecurringEditScope,
)
private data class QrShareSession(
    val event: CalendarEvent,
    val payload: String,
    val sharedWithoutDescription: Boolean,
)
private data class PendingIcsImport(
    val icsText: String,
    val items: List<ParsedIcsItem>,
)
private data class PendingLinkedKitMove(
    val preview: LinkedEventKitMovePreview,
    val data: EventEditorData,
    val returnToDetail: Boolean,
)
private data class CalendarPeriodViewState(
    val key: LocalDate,
    val selectedDate: LocalDate,
    val eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    val onThisDayMemories: List<OnThisDayMemory> = emptyList(),
)

private fun Context.currentString(@StringRes id: Int, vararg formatArgs: Any): String =
    getString(id, *formatArgs)

private fun Context.currentQuantityString(
    @PluralsRes id: Int,
    quantity: Int,
    vararg formatArgs: Any,
): String = resources.getQuantityString(id, quantity, *formatArgs)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DotCalApp(
    viewModel: DotCalViewModel,
    initialEventId: String? = null,
    initialTaskId: String? = null,
    initialCalendarTab: String? = null,
    initialCalendarDate: String? = null,
    initialAddEvent: Boolean = false,
    initialAddEventDate: String? = null,
    initialQuickAdd: Boolean = false,
    initialAddTask: Boolean = false,
    initialSearch: Boolean = false,
    initialPaywall: Boolean = false,
    initialTasksTab: Boolean = false,
    initialIcsUri: String? = null,
    initialRouteToken: Long? = null,
    systemDark: Boolean = false,
) {
    val month by viewModel.month.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val yearEvents by viewModel.yearEvents.collectAsStateWithLifecycle()
    val agendaEvents by viewModel.agendaEvents.collectAsStateWithLifecycle()
    val dayDensityForecast by viewModel.dayDensityForecast.collectAsStateWithLifecycle()
    val onThisDayMemories by viewModel.onThisDayMemories.collectAsStateWithLifecycle()
    val punchCardState by viewModel.punchCardState.collectAsStateWithLifecycle()
    val countdownPins by viewModel.countdownPins.collectAsStateWithLifecycle()
    val availabilityState by viewModel.availabilityState.collectAsStateWithLifecycle()
    val deadTimeState by viewModel.deadTimeState.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val assignableAccounts by viewModel.assignableAccounts.collectAsStateWithLifecycle()
    val lastSelectedEventAccountId by viewModel.lastSelectedEventAccountId.collectAsStateWithLifecycle()
    val conflictWarnings by viewModel.conflictWarnings.collectAsStateWithLifecycle()
    val holidayCountries by viewModel.holidayCountries.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val reminderCenterItems by viewModel.reminderCenterItems.collectAsStateWithLifecycle()
    val syncMetadata by viewModel.syncMetadata.collectAsStateWithLifecycle()
    val detailEvent by viewModel.detailEvent.collectAsStateWithLifecycle()
    val shiftEventMetadata by viewModel.shiftEventMetadata.collectAsStateWithLifecycle()
    val eventFileAttachments by viewModel.eventFileAttachments.collectAsStateWithLifecycle()
    val eventReadiness by viewModel.eventReadiness.collectAsStateWithLifecycle()
    val providerMeetingMetadata by viewModel.providerMeetingMetadata.collectAsStateWithLifecycle()
    var screenTab by remember { mutableStateOf(ScreenTab.Calendar) }
    var previousScreenTab by remember { mutableStateOf(ScreenTab.Calendar) }
    var showSheet by remember { mutableStateOf(false) }
    var addSheet by remember { mutableStateOf(false) }
    var addStartTime by remember { mutableStateOf(defaultEventStartTime()) }
    var addEditorDateOverride by remember { mutableStateOf<LocalDate?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var pendingLinkedKitMove by remember { mutableStateOf<PendingLinkedKitMove?>(null) }
    var taskDetail by remember { mutableStateOf<CalendarEvent?>(null) }
    var lastTaskDetail by remember { mutableStateOf<CalendarEvent?>(null) }
    var editingTask by remember { mutableStateOf<CalendarEvent?>(null) }
    var showTaskEditor by remember { mutableStateOf(false) }
    var editorSessionKey by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var settingsScreen by remember { mutableStateOf(SettingsScreen.Root) }
    var showPaywall by remember { mutableStateOf(false) }
    var showDateCalculator by remember { mutableStateOf(false) }
    var showTimeInsights by remember { mutableStateOf(false) }
    var showAvailability by remember { mutableStateOf(false) }
    var findTimeTarget by remember { mutableStateOf<CalendarEvent?>(null) }
    var availabilityInitialDate by remember { mutableStateOf(LocalDate.now()) }
    var availabilityInitialEndDate by remember { mutableStateOf(LocalDate.now().plusDays(2)) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var showQuickShiftAdd by remember { mutableStateOf(false) }
    var showJumpToDatePicker by remember { mutableStateOf(false) }
    var showRecentlyDeleted by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showEveningReview by remember { mutableStateOf(false) }
    var eveningReviewReopenTaskId by remember { mutableStateOf<String?>(null) }
    var showRepairMyDay by remember { mutableStateOf(false) }
    var repairMyDayCandidates by remember { mutableStateOf(emptyList<CalendarEvent>()) }
    var repairMyDayPreview by remember { mutableStateOf<RepairMyDayPreview?>(null) }
    var repairMyDayLoading by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var showLinkedEventKits by remember { mutableStateOf(false) }
    var showFocusProfiles by remember { mutableStateOf(false) }
    var showShiftPatterns by remember { mutableStateOf(false) }
    var selectedBulkDates by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var selectedAgendaEventIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bulkEventSheet by remember { mutableStateOf<BulkEventSheet?>(null) }
    var pendingBulkDelete by remember { mutableStateOf(false) }
    var jumpHighlightDate by remember { mutableStateOf<LocalDate?>(null) }
    var showBulkTemplatePicker by remember { mutableStateOf(false) }
    var quickAddPrefill by remember { mutableStateOf<QuickAddResult?>(null) }
    var quickAddCommandContextEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var quickAddResolvedCandidates by remember { mutableStateOf<List<CalendarEvent>?>(null) }
    var quickAddResolutionToken by remember { mutableStateOf(0) }
    var duplicateDraftPrefill by remember { mutableStateOf<EventEditorData?>(null) }
    var pendingCopyToDateEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var pendingShareEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var qrShareSession by remember { mutableStateOf<QrShareSession?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }
    var pendingIcsImport by remember { mutableStateOf<PendingIcsImport?>(null) }
    var pendingCountdownLimitEvent by remember { mutableStateOf<Pair<CalendarEvent, String>?>(null) }
    var templatePrefill by remember { mutableStateOf<EventTemplate?>(null) }
    var taskTemplatePrefill by remember { mutableStateOf<EventTemplate?>(null) }
    val isPro by viewModel.isPro.collectAsStateWithLifecycle()
    val productDetails by viewModel.productDetails.collectAsStateWithLifecycle()
    val purchaseOffers by viewModel.purchaseOffers.collectAsStateWithLifecycle()
    val proPrice = purchaseOffers.firstOrNull()?.formattedPrice
        ?: productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
    val appLockState by viewModel.appLockState.collectAsStateWithLifecycle()
    val privateVaultIds by viewModel.privateVaultIds.collectAsStateWithLifecycle()
    val privateVaultEvents by viewModel.privateVaultEvents.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }
    var pendingDeleteScopeEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var pendingTaskDelete by remember { mutableStateOf<CalendarEvent?>(null) }
    var pendingDragScope by remember { mutableStateOf<EventDragChange?>(null) }
    var pendingDragConflict by remember { mutableStateOf<Pair<PendingEventDrag, Int>?>(null) }
    var appUnlocked by remember { mutableStateOf(false) }
    var handledTaskDeepLinkId by remember { mutableStateOf<String?>(null) }
    var handledRouteToken by remember { mutableStateOf<Long?>(null) }
    var routePending by remember(initialRouteToken) {
        mutableStateOf(
            initialRouteToken != null &&
                (
                    initialEventId != null ||
                        !initialTaskId.isNullOrBlank() ||
                        initialAddEvent ||
                        initialQuickAdd ||
                        initialAddTask ||
                        initialSearch ||
                        initialCalendarDate != null ||
                        initialPaywall ||
                        initialTasksTab ||
                        initialIcsUri != null
                    ),
        )
    }
    var isSyncing by remember { mutableStateOf(false) }
    var isRefreshingWidgets by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val hasCameraHardware = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    val scope = rememberCoroutineScope()
    val reviewUsageStore = remember(context, scope) { ReviewUsageStore(context.applicationContext, scope) }
    fun checkReviewEligibility() {
        context.findActivity()?.let { activity ->
            scope.launch { reviewUsageStore.maybeRequestReview(activity) }
        }
    }
    fun recordReviewAction(createdItem: Boolean = false) {
        scope.launch {
            if (createdItem) reviewUsageStore.recordCreatedItem()
            reviewUsageStore.recordMeaningfulAction()
            checkReviewEligibility()
        }
    }
    LaunchedEffect(Unit) {
        reviewUsageStore.recordSession()
        checkReviewEligibility()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    // Hoisted for the non-composable callbacks below (toasts, snackbars, share intents,
    // and the plural-backed bulk-edit results).
    val resources = context.resources
    val undoActionLabel = stringResource(R.string.bulk_undo)
    val bulkUndoneMessage = stringResource(R.string.bulk_edit_undone)
    val bulkFailedMessage = stringResource(R.string.bulk_edit_failed)
    val eventUpdatedMessage = stringResource(R.string.bulk_event_updated)
    val qrRejectInvalid = stringResource(R.string.qr_reject_invalid)
    val qrRejectNotCalendar = stringResource(R.string.qr_reject_not_calendar)
    val qrRejectUnsupported = stringResource(R.string.qr_reject_unsupported)
    val bootPreferences = remember(context) { context.getSharedPreferences(BOOT_PREFS, android.content.Context.MODE_PRIVATE) }
    val bootThemeMode = remember(bootPreferences) {
        DotCalThemeMode.fromStorage(bootPreferences.getString(BOOT_THEME_KEY, null))
    }
    val bootAccentColor = remember(bootPreferences) {
        AccentColor.fromStorage(bootPreferences.getString(BOOT_ACCENT_KEY, null))
    }
    val bootDefaultView = remember(bootPreferences) {
        CalendarTab.fromStorage(bootPreferences.getString(BOOT_DEFAULT_VIEW_KEY, null))
    }
    val bootAppLanguage = remember(bootPreferences) {
        AppLanguage.fromTag(bootPreferences.getString(BOOT_LANGUAGE_KEY, null))
    }
    val bootPalette = remember(bootAccentColor) {
        dotCalBootPalette(bootAccentColor)
    }
    val keyguardManager = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
    }
    val deviceCredentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) appUnlocked = true
    }
    val requestDeviceUnlock: () -> Unit = {
        val intent = keyguardManager.createConfirmDeviceCredentialIntent(
            context.currentString(R.string.unlock_device_title),
            context.currentString(R.string.unlock_device_subtitle),
        )
        if (intent != null) {
            deviceCredentialLauncher.launch(intent)
        } else {
            showDotCalToast(context, bootPalette, R.string.toast_device_lock_unavailable)
        }
    }

    // In-app update (Play Flexible). Silent-fails when not installed from Play Store.
    val appUpdateManager = remember(context) { AppUpdateManagerFactory.create(context) }
    var updateAvailable by remember { mutableStateOf(false) }
    var updateDownloaded by remember { mutableStateOf(false) }
    var updateCheckedThisSession by remember { mutableStateOf(false) }
    val updateFlowLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { /* download progress handled by InstallStateUpdatedListener */ }
    val checkForUpdates: (Boolean) -> Unit = { manual ->
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                val flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> updateDownloaded = true
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && flexibleAllowed -> updateAvailable = true
                    manual -> showDotCalToast(context, bootPalette, R.string.toast_up_to_date)
                }
            }
            .addOnFailureListener {
                if (manual) showDotCalToast(context, bootPalette, R.string.toast_update_check_failed)
            }
    }
    val startFlexibleUpdate: () -> Unit = {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                runCatching {
                    appUpdateManager.startUpdateFlowForResult(
                        info,
                        updateFlowLauncher,
                        AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE),
                    )
                }
            }
        }
    }
    DisposableEffect(appUpdateManager) {
        val listener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                updateDownloaded = true
            }
        }
        appUpdateManager.registerListener(listener)
        onDispose { appUpdateManager.unregisterListener(listener) }
    }
    val updateLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(updateLifecycleOwner, appUpdateManager, appLockState.enabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                    if (info.installStatus() == InstallStatus.DOWNLOADED) updateDownloaded = true
                }
            } else if (event == Lifecycle.Event.ON_STOP && appLockState.enabled) {
                appUnlocked = false
                // Bottom sheets and dialogs render in their own window, above the
                // AppLockScreen composable. Dismiss any that are open so event content
                // can't float over the PIN screen while the app is re-locked.
                showSheet = false
                showTaskEditor = false
                showEveningReview = false
                showRepairMyDay = false
                repairMyDayPreview = null
                showQuickShiftAdd = false
                editingTask = null
                pendingDelete = null
                pendingDeleteScopeEvent = null
                pendingTaskDelete = null
            }
        }
        updateLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { updateLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        if (!updateCheckedThisSession) {
            updateCheckedThisSession = true
            checkForUpdates(false)
        }
    }
    LaunchedEffect(detailEvent?.baseEventId()) {
        detailEvent?.baseEventId()?.let { eventId ->
            viewModel.refreshEventFileAttachments(eventId)
            viewModel.refreshEventReadiness(eventId)
        }
    }
    val themeMode by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            DotCalThemeMode.fromStorage(preferences[CalendarPreferences.KEY_THEME_MODE])
        }
    }.collectAsStateWithLifecycle(initialValue = bootThemeMode)
    val accentColor by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            AccentColor.fromStorage(preferences[CalendarPreferences.KEY_ACCENT_COLOR])
        }
    }.collectAsStateWithLifecycle(initialValue = bootAccentColor)
    val appFont by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            AppFont.fromId(preferences[CalendarPreferences.KEY_APP_FONT])
        }
    }.collectAsStateWithLifecycle(initialValue = AppFont.NDot)
    val appLanguage by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            AppLanguage.fromTag(preferences[CalendarPreferences.KEY_APP_LANGUAGE])
        }
    }.collectAsStateWithLifecycle(initialValue = bootAppLanguage)
    val storedCalendarTab by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            CalendarTab.fromStorage(preferences[CalendarPreferences.KEY_DEFAULT_VIEW])
        }
    }.collectAsStateWithLifecycle(initialValue = bootDefaultView)
    val storedSelectedDateValue by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_LAST_SELECTED_DATE].orEmpty()
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val syncEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_SYNC_ENABLED] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val syncIntervalMins by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_SYNC_INTERVAL_MINS] ?: CalendarSyncWorkScheduler.DEFAULT_SYNC_INTERVAL_MINS
        }
    }.collectAsStateWithLifecycle(initialValue = CalendarSyncWorkScheduler.DEFAULT_SYNC_INTERVAL_MINS)
    val lastWidgetRefreshMs by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_LAST_WIDGET_REFRESH_MS]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val lastSyncError by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_LAST_SYNC_ERROR]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val lastWidgetRefreshError by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_LAST_WIDGET_REFRESH_ERROR]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val configuredWidgetCount by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_WIDGET_CONFIGURED_ENTRIES]?.size ?: 0
        }
    }.collectAsStateWithLifecycle(initialValue = 0)
    val birthdayEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_BIRTHDAY_ENABLED] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val hiddenCalendarMenuActions by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            CalendarOverflowAction.hiddenFromStorage(preferences[CalendarPreferences.KEY_HIDDEN_CALENDAR_MENU_ACTIONS])
        }
    }.collectAsStateWithLifecycle(initialValue = emptySet())
    val hiddenCalendarViews by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            CalendarTab.hiddenFromStorage(preferences[CalendarPreferences.KEY_HIDDEN_CALENDAR_VIEWS])
        }
    }.collectAsStateWithLifecycle(initialValue = emptySet())
    val visibleCalendarTabs = remember(hiddenCalendarViews) {
        CalendarTab.visiblePickerEntries(hiddenCalendarViews)
    }
    val visibleCalendarMenuActions = remember(hiddenCalendarMenuActions) {
        CalendarOverflowAction.Defaults - hiddenCalendarMenuActions
    }
    val defaultReminderMinutes by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            val stored = preferences[CalendarPreferences.KEY_DEFAULT_REMINDER] ?: 5
            stored.takeIf { it >= 0 }
        }
    }.collectAsStateWithLifecycle(initialValue = 5)
    val defaultEventDurationMinutes by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            val stored = preferences[CalendarPreferences.KEY_DEFAULT_EVENT_DURATION] ?: 60
            stored.takeIf { it in defaultEventDurationOptions } ?: 60
        }
    }.collectAsStateWithLifecycle(initialValue = 60)
    val storedDefaultEventAccountId by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_DEFAULT_EVENT_ACCOUNT_ID]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val defaultEventAccountId = remember(storedDefaultEventAccountId, assignableAccounts) {
        resolveDefaultEventAccountId(storedDefaultEventAccountId, assignableAccounts)
    }
    val storedQuickAddContextEventId by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_SMART_QUICK_ADD_CONTEXT_EVENT_ID]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val autoBufferBeforeMinutes by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            (preferences[CalendarPreferences.KEY_AUTO_BUFFER_BEFORE_MINUTES] ?: 0).coerceIn(0, 240)
        }
    }.collectAsStateWithLifecycle(initialValue = 0)
    val autoBufferAfterMinutes by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            (preferences[CalendarPreferences.KEY_AUTO_BUFFER_AFTER_MINUTES] ?: 0).coerceIn(0, 240)
        }
    }.collectAsStateWithLifecycle(initialValue = 0)
    val reminderSoundUri by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_REMINDER_SOUND_URI].orEmpty()
        }
    }.collectAsStateWithLifecycle(initialValue = "")
    val reminderRepeatEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_REMINDER_REPEAT_ENABLED] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val reminderRepeatMinutes by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            (preferences[CalendarPreferences.KEY_REMINDER_REPEAT_MINUTES] ?: 5).coerceIn(5, 60)
        }
    }.collectAsStateWithLifecycle(initialValue = 5)
    val reminderVibrationEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_REMINDER_VIBRATION_ENABLED] ?: true
        }
    }.collectAsStateWithLifecycle(initialValue = true)
    val reminderFullScreenEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_REMINDER_FULL_SCREEN_ENABLED] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val defaultAllDayReminderTime by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            parseStoredTime(preferences[CalendarPreferences.KEY_DEFAULT_ALL_DAY_REMINDER_TIME]) ?: LocalTime.of(8, 0)
        }
    }.collectAsStateWithLifecycle(initialValue = LocalTime.of(8, 0))
    val use24HourFormat by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_24_HOUR_FORMAT] ?: true
        }
    }.collectAsStateWithLifecycle(initialValue = true)
    val freeTimeStartHour by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            (preferences[CalendarPreferences.KEY_FREE_TIME_START_HOUR] ?: 8).coerceIn(0, 22)
        }
    }.collectAsStateWithLifecycle(initialValue = 8)
    val freeTimeEndHour by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            (preferences[CalendarPreferences.KEY_FREE_TIME_END_HOUR] ?: 22).coerceIn(1, 23)
        }
    }.collectAsStateWithLifecycle(initialValue = 22)
    val weekStartOption by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            parseWeekStartOption(preferences[CalendarPreferences.KEY_WEEK_START])
        }
    }.collectAsStateWithLifecycle(initialValue = WeekStartOption.RegionDefault)
    val showWeekNumbers by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_SHOW_WEEK_NUMBERS] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val dailyDateIconEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_DAILY_DATE_ICON_ENABLED] ?: true
        }
    }.collectAsStateWithLifecycle(initialValue = true)
    val yearHeatmapEnabled by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_YEAR_HEATMAP] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val widgetTransparent by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_WIDGET_TRANSPARENT] ?: false
        }
    }.collectAsStateWithLifecycle(initialValue = false)
    val widgetOpacityPercent by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            val transparent = preferences[CalendarPreferences.KEY_WIDGET_TRANSPARENT] ?: false
            (preferences[CalendarPreferences.KEY_WIDGET_OPACITY_PERCENT] ?: if (transparent) 0 else 35).coerceIn(0, 100)
        }
    }.collectAsStateWithLifecycle(initialValue = 35)
    val widgetDotTexture by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_WIDGET_DOT_TEXTURE] ?: true
        }
    }.collectAsStateWithLifecycle(initialValue = true)
    val lastShiftTypeId by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_LAST_SHIFT_TYPE_ID]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val lastShiftAccountId by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_LAST_SHIFT_ACCOUNT_ID]
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val weekStartDay = remember(weekStartOption) { resolveWeekStartDay(weekStartOption) }
    val onboardingDone by remember(context) {
        context.calendarPreferencesDataStore.data.map { preferences ->
            preferences[CalendarPreferences.KEY_ONBOARDING_DONE] ?: false
        }
    }.collectAsStateWithLifecycle<Boolean?>(initialValue = null)
    val resolvedThemeMode = themeMode
    val resolvedAccentColor = accentColor
    val palette = remember(resolvedThemeMode, resolvedAccentColor, systemDark) {
        dotCalPalette(resolvedThemeMode, resolvedAccentColor, systemDark)
    }
    var hasCalendarPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    var hasContactsPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var onboardingPageIndex by remember { mutableStateOf(0) }
    fun finishOnboarding() {
        scope.launch {
            context.calendarPreferencesDataStore.edit { preferences ->
                preferences[CalendarPreferences.KEY_ONBOARDING_DONE] = true
            }
        }
    }
    fun advanceOnboarding() {
        if (onboardingPageIndex < onboardingPages.lastIndex) {
            onboardingPageIndex += 1
        } else {
            finishOnboarding()
        }
    }
    var calendarPermissionRequested by remember { mutableStateOf(false) }
    var pendingAddAccountAfterPermission by remember { mutableStateOf(false) }
    fun launchGoogleAddAccount() {
        val activity = context as? Activity ?: run {
            showDotCalToast(context, palette, R.string.toast_account_setup_unavailable)
            return
        }
        runCatching {
            AccountManager.get(context).addAccount(
                "com.google",
                null,
                null,
                null,
                activity,
                { future ->
                    runCatching { future.result }.onSuccess {
                        if (!isSyncing) {
                            isSyncing = true
                            viewModel.syncNow { result ->
                                isSyncing = false
                                if (result.isSuccess && result.getOrNull()?.permissionDenied != true) recordReviewAction()
                            }
                        }
                        settingsScreen = SettingsScreen.CalendarAccounts
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }.onFailure {
            showDotCalToast(context, palette, R.string.toast_account_setup_unavailable)
        }
    }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        hasCalendarPermission = grants[Manifest.permission.READ_CALENDAR] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        if (hasCalendarPermission) {
            if (pendingAddAccountAfterPermission) {
                pendingAddAccountAfterPermission = false
                launchGoogleAddAccount()
            } else {
                viewModel.syncNow { result ->
                    if (result.isSuccess && result.getOrNull()?.permissionDenied != true) recordReviewAction()
                }
            }
        } else {
            pendingAddAccountAfterPermission = false
        }
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPermission = granted ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        if (hasContactsPermission) {
            viewModel.setBirthdayCalendarEnabled(true) { result ->
                val imported = result.getOrNull()?.importedCount ?: 0
                showDotCalToastPlural(context, palette, R.plurals.birthdays_imported, imported)
            }
        } else {
            showDotCalToast(context, palette, R.string.contacts_access_needed)
        }
    }
    val onboardingCalendarPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        hasCalendarPermission = grants[Manifest.permission.READ_CALENDAR] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        if (hasCalendarPermission) {
            viewModel.syncNow { result ->
                if (result.isSuccess && result.getOrNull()?.permissionDenied != true) recordReviewAction()
            }
        }
        advanceOnboarding()
    }
    val onboardingNotificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotificationPermission = granted ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        advanceOnboarding()
    }
    val onboardingContactsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPermission = granted ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        advanceOnboarding()
    }
    var selectedDateRestored by remember { mutableStateOf(false) }

    fun openIcsPreview(icsText: String, errorMessage: String) {
        scope.launch {
            val items = withContext(Dispatchers.Default) { IcsParser.parse(icsText) }
            if (items.isEmpty()) {
                showDotCalToast(context, palette, errorMessage)
            } else {
                pendingIcsImport = PendingIcsImport(icsText, items)
            }
        }
    }

    LaunchedEffect(initialRouteToken, initialIcsUri) {
        if (initialRouteToken == null || handledRouteToken == initialRouteToken || initialIcsUri.isNullOrBlank()) return@LaunchedEffect
        val readResult = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(initialIcsUri))
                    ?.bufferedReader()
                    ?.use { it.readText() }
            }
        }
        val text = readResult.getOrNull()
        handledRouteToken = initialRouteToken
        routePending = false
        if (text.isNullOrBlank()) {
            readResult.exceptionOrNull()?.let { error ->
                Log.w(ICS_IMPORT_TAG, "Unable to read external calendar document", error)
            } ?: Log.w(ICS_IMPORT_TAG, "External calendar document was empty")
            showDotCalToast(context, palette, R.string.toast_file_read_failed)
        } else {
            openIcsPreview(text, context.currentString(R.string.toast_import_invalid_ics))
        }
    }

    // ----- ICS export / import (Free) -----
    val exportIcsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.exportIcs { result ->
            result.onSuccess { text ->
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
                showDotCalToast(context, palette, if (ok) R.string.toast_calendar_exported else R.string.toast_export_failed)
            }.onFailure {
                showDotCalToast(context, palette, R.string.toast_export_failed)
            }
        }
    }
    val importIcsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                showDotCalToast(context, palette, R.string.toast_file_read_failed)
            } else {
                openIcsPreview(text, context.currentString(R.string.toast_import_invalid_ics))
            }
        }
    }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.exportBackup { result ->
            result.onSuccess { text ->
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
                showDotCalToast(context, palette, if (ok) R.string.toast_backup_saved else R.string.toast_backup_failed)
            }.onFailure {
                showDotCalToast(context, palette, R.string.toast_backup_failed)
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            showDotCalToast(context, palette, R.string.toast_file_read_failed)
            return@rememberLauncherForActivityResult
        }
        viewModel.importBackup(text) { result ->
            result.onSuccess { summary ->
                showDotCalToast(
                    context,
                    palette,
                    context.currentString(
                        R.string.toast_restore_summary,
                        summary.eventsInserted,
                        summary.eventsUpdated,
                        summary.fileAttachmentsRestored,
                    ),
                    Toast.LENGTH_LONG,
                )
            }.onFailure {
                showDotCalToast(context, palette, R.string.toast_restore_invalid_backup)
            }
        }
    }
    var calendarTab by remember { mutableStateOf(storedCalendarTab) }
    LaunchedEffect(storedCalendarTab, visibleCalendarTabs) {
        calendarTab = storedCalendarTab.takeIf { it in visibleCalendarTabs } ?: visibleCalendarTabs.first()
    }
    val activeCalendarTab = calendarTab.takeIf { it in visibleCalendarTabs } ?: visibleCalendarTabs.first()
    SystemBarColorSync(palette)
    LaunchedEffect(resolvedThemeMode, resolvedAccentColor, storedCalendarTab, systemDark, weekStartDay) {
        bootPreferences.edit()
            .putString(BOOT_THEME_KEY, resolvedThemeMode.name)
            .putString(BOOT_ACCENT_KEY, resolvedAccentColor.storageValue)
            .putString(BOOT_DEFAULT_VIEW_KEY, storedCalendarTab.name)
            .apply()
        WidgetUpdateWorker.enqueue(context)
    }
    LaunchedEffect(storedSelectedDateValue, initialEventId, initialTaskId, initialCalendarDate) {
        val storedValue = storedSelectedDateValue ?: return@LaunchedEffect
        if (!selectedDateRestored) {
            selectedDateRestored = true
        }
    }
    LaunchedEffect(selectedDate, selectedDateRestored) {
        if (selectedDateRestored) {
            // Debounce: rapid Week/Day paging cancels this effect on each change, so
            // only the final date after a short idle is committed to disk.
            delay(400)
            context.calendarPreferencesDataStore.edit { preferences ->
                preferences[CalendarPreferences.KEY_LAST_SELECTED_DATE] = selectedDate.toString()
            }
        }
    }
    LaunchedEffect(initialRouteToken, initialEventId) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && !initialEventId.isNullOrBlank()) {
            DotCalGlyphBridge.eventOpened(context, initialEventId)
            routePending = true
            viewModel.closeEventDetail()
            settingsScreen = SettingsScreen.Root
            previousScreenTab = ScreenTab.Calendar
            screenTab = ScreenTab.Calendar
            viewModel.openEventDetailById(initialEventId) {
                handledRouteToken = initialRouteToken
                routePending = false
            }
        }
    }
    LaunchedEffect(initialRouteToken, initialTaskId, tasks) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && !initialTaskId.isNullOrBlank()) {
            routePending = true
            viewModel.closeEventDetail()
            settingsScreen = SettingsScreen.Root
            previousScreenTab = ScreenTab.Calendar
            screenTab = ScreenTab.Tasks
            tasks.firstOrNull { it.baseEventId() == initialTaskId || it.id == initialTaskId }?.let { task ->
                DotCalGlyphBridge.eventOpened(context, task.baseEventId())
                taskDetail = task
                handledTaskDeepLinkId = initialTaskId
                handledRouteToken = initialRouteToken
                routePending = false
            } ?: run {
                if (tasks.isNotEmpty()) routePending = false
            }
        }
    }
    LaunchedEffect(initialRouteToken, initialCalendarTab, initialCalendarDate) {
        val routedCalendarTab = CalendarTab.entries.firstOrNull { it.name.equals(initialCalendarTab, ignoreCase = true) }
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && routedCalendarTab != null) {
            viewModel.closeEventDetail()
            taskDetail = null
            settingsScreen = SettingsScreen.Root
            previousScreenTab = ScreenTab.Calendar
            screenTab = ScreenTab.Calendar
            calendarTab = if (routedCalendarTab == CalendarTab.ThreeDay) CalendarTab.Month else routedCalendarTab
            initialCalendarDate?.let { date ->
                runCatching { LocalDate.parse(date) }.getOrNull()?.let(viewModel::selectDate)
            }
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    LaunchedEffect(initialRouteToken, initialTasksTab) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && initialTasksTab) {
            viewModel.closeEventDetail()
            taskDetail = null
            settingsScreen = SettingsScreen.Root
            previousScreenTab = ScreenTab.Calendar
            screenTab = ScreenTab.Tasks
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    LaunchedEffect(taskDetail) {
        taskDetail?.let { lastTaskDetail = it }
    }
    LaunchedEffect(Unit) {
        hasCalendarPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        hasContactsPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        hasNotificationPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    LaunchedEffect(birthdayEnabled, hasContactsPermission) {
        if (birthdayEnabled && hasContactsPermission) {
            viewModel.refreshBirthdayCalendarIfEnabled()
        }
    }
    fun selectCalendarTab(
        tab: CalendarTab,
        source: CalendarTabSelectionSource = CalendarTabSelectionSource.TemporaryNavigation,
    ) {
        val resolvedTab = tab.takeIf { it in visibleCalendarTabs } ?: visibleCalendarTabs.first()
        calendarTab = resolvedTab
        if (source.shouldPersistDefaultView()) {
            bootPreferences.edit().putString(BOOT_DEFAULT_VIEW_KEY, resolvedTab.name).apply()
            scope.launch {
                context.calendarPreferencesDataStore.edit { preferences ->
                    preferences[CalendarPreferences.KEY_DEFAULT_VIEW] = resolvedTab.name
                }
            }
        }
    }
    fun jumpToDate(date: LocalDate) {
        showJumpToDatePicker = false
        showSheet = false
        viewModel.selectDate(date)
        jumpHighlightDate = date
    }
    LaunchedEffect(jumpHighlightDate) {
        if (jumpHighlightDate != null) {
            delay(500)
            jumpHighlightDate = null
        }
    }
    fun openAddEditor(startTime: LocalTime = defaultEventStartTime(), date: LocalDate? = null) {
        editorSessionKey = UUID.randomUUID().toString()
        quickAddPrefill = null
        duplicateDraftPrefill = null
        templatePrefill = null
        addStartTime = startTime
        addEditorDateOverride = date
        editingEvent = null
        addSheet = true
    }
    fun openQuickAddResult(result: QuickAddResult) {
        editorSessionKey = UUID.randomUUID().toString()
        quickAddPrefill = result
        duplicateDraftPrefill = null
        templatePrefill = null
        addStartTime = result.startTime ?: defaultEventStartTime()
        addEditorDateOverride = result.date
        editingEvent = null
        showQuickAdd = false
        addSheet = true
    }
    fun blockFromTask(task: CalendarEvent) {
        // Task Time Blocking (FREE): seed a brand-new calendar event from the task so the
        // user can place it on the timeline. Reuses the QuickAdd prefill path; the original
        // task is left untouched (non-destructive).
        val hasDate = task.hasTaskDate()
        val blockDate = if (hasDate) task.localDate() else selectedDate
        val timed = hasDate && task.isAllDay == 0
        val startTime = if (timed) task.startLocalTime() else defaultEventStartTime()
        val endTime = startTime.plusHours(1)
        val prefill = QuickAddResult(
            title = task.title,
            date = blockDate,
            endDate = blockDate,
            startTime = startTime,
            endTime = endTime,
            isAllDay = false,
            rrule = null,
        )
        taskDetail = null
        openQuickAddResult(prefill)
    }
    fun openFindTimeFor(item: CalendarEvent) {
        if (!isPro) {
            showPaywall = true
            return
        }
        val targetRange = FindTimeForThisMatcher.initialDateRange(item, LocalDate.now())
        taskDetail = null
        viewModel.closeEventDetail()
        findTimeTarget = item
        availabilityInitialDate = targetRange.first
        availabilityInitialEndDate = targetRange.second
        viewModel.clearAvailability()
        showAvailability = true
    }
    fun useTemplate(template: EventTemplate) {
        showTemplates = false
        if (template.isTask) {
            taskTemplatePrefill = template
            editingTask = null
            showTaskEditor = true
        } else {
            editorSessionKey = UUID.randomUUID().toString()
            quickAddPrefill = null
            duplicateDraftPrefill = null
            templatePrefill = template
            addStartTime = minuteOfDayToLocalTimeOrNull(template.startMinuteOfDay) ?: defaultEventStartTime()
            addEditorDateOverride = selectedDate
            editingEvent = null
            addSheet = true
        }
    }
    LaunchedEffect(initialRouteToken, initialAddEvent, initialAddEventDate) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && initialAddEvent) {
            viewModel.closeEventDetail()
            taskDetail = null
            settingsScreen = SettingsScreen.Root
            previousScreenTab = ScreenTab.Calendar
            screenTab = ScreenTab.Calendar
            val addDate = initialAddEventDate
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now()
            viewModel.selectDate(addDate)
            openAddEditor(date = addDate)
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    LaunchedEffect(initialRouteToken, initialQuickAdd) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && initialQuickAdd) {
            viewModel.closeEventDetail()
            taskDetail = null
            settingsScreen = SettingsScreen.Root
            showQuickAdd = true
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    LaunchedEffect(initialRouteToken, initialAddTask) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && initialAddTask) {
            viewModel.closeEventDetail()
            taskDetail = null
            editingTask = null
            settingsScreen = SettingsScreen.Root
            previousScreenTab = ScreenTab.Calendar
            screenTab = ScreenTab.Tasks
            showTaskEditor = true
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    LaunchedEffect(initialRouteToken, initialSearch) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && initialSearch) {
            viewModel.closeEventDetail()
            taskDetail = null
            settingsScreen = SettingsScreen.Root
            showSearch = true
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    LaunchedEffect(initialRouteToken, initialPaywall) {
        if (initialRouteToken != null && handledRouteToken != initialRouteToken && initialPaywall) {
            viewModel.closeEventDetail()
            taskDetail = null
            settingsScreen = SettingsScreen.Root
            showPaywall = true
            handledRouteToken = initialRouteToken
            routePending = false
        }
    }
    fun openEditEditor(event: CalendarEvent) {
        editorSessionKey = UUID.randomUUID().toString()
        quickAddPrefill = null
        duplicateDraftPrefill = null
        templatePrefill = null
        addEditorDateOverride = null
        viewModel.refreshEventFileAttachments(event.baseEventId())
        editingEvent = event
        addSheet = true
    }
    fun duplicateDraftFor(event: CalendarEvent, targetDate: LocalDate? = null): EventEditorData {
        val originalStartDate = event.localDate()
        val copyDate = targetDate ?: originalStartDate
        val originalEndDate = event.endLocalDateForEditor()
        val endDate = copyDate.plusDays(
            java.time.temporal.ChronoUnit.DAYS.between(originalStartDate, originalEndDate).coerceAtLeast(0),
        )
        val reminderMinutes = reminders
            .filter { it.eventId == event.baseEventId() }
            .map { it.minutesBefore }
            .distinct()
            .sorted()
        return EventEditorData(
            eventId = UUID.randomUUID().toString(),
            accountId = event.accountId,
            title = event.title,
            description = event.description,
            location = event.location,
            date = copyDate,
            endDate = endDate,
            startTime = event.startLocalTime(),
            endTime = event.endLocalTime(),
            isAllDay = event.isAllDay == 1,
            reminderMinutes = reminderMinutes.firstOrNull(),
            reminderMinutesList = reminderMinutes.takeIf { it.isNotEmpty() },
            rrule = event.rrule,
            imageUris = "[]",
            voiceNotePath = null,
            colorHex = event.colorHex,
            isGhost = event.isGhost,
        )
    }
    fun openDuplicateEditor(event: CalendarEvent, targetDate: LocalDate? = null) {
        val draft = duplicateDraftFor(event, targetDate)
        editorSessionKey = UUID.randomUUID().toString()
        quickAddPrefill = null
        duplicateDraftPrefill = draft
        templatePrefill = null
        addStartTime = draft.startTime
        addEditorDateOverride = draft.date
        editingEvent = null
        pendingCopyToDateEvent = null
        viewModel.closeEventDetail()
        addSheet = true
    }
    // Takes a plural resource rather than a pre-built string so the count agrees with the
    // locale's plural rules. Resolved via resources.getQuantityString because every call site
    // is a non-composable callback.
    fun showBulkResult(@PluralsRes messageRes: Int, count: Int, result: Result<BulkEditResult>) {
        result
            .onSuccess { summary ->
                selectedAgendaEventIds = emptySet()
                bulkEventSheet = null
                val message = resources.getQuantityString(messageRes, summary.changedCount, summary.changedCount)
                val suffix = if (summary.skippedCount > 0) {
                    resources.getQuantityString(
                        R.plurals.bulk_skipped_suffix,
                        summary.skippedCount,
                        summary.skippedCount,
                    )
                } else {
                    ""
                }
                scope.launch {
                    val dismissJob = launch {
                        delay(BULK_UNDO_SNACKBAR_MILLIS)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    val snackbarResult = snackbarHostState.showSnackbar(
                        message = "$message$suffix",
                        actionLabel = undoActionLabel,
                    )
                    dismissJob.cancel()
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                        viewModel.undoBulkEdit(summary.undoToken, onFailed = { showDotCalToast(context, palette, bulkFailedMessage) }) {
                            showDotCalToast(context, palette, bulkUndoneMessage)
                        }
                    }
                }
            }
            .onFailure {
                showDotCalToast(context, palette, bulkFailedMessage)
            }
    }
    fun showDragResult(result: Result<BulkEditResult>) {
        result
            .onSuccess { summary ->
                scope.launch {
                    val dismissJob = launch {
                        delay(BULK_UNDO_SNACKBAR_MILLIS)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    val snackbarResult = snackbarHostState.showSnackbar(
                        message = eventUpdatedMessage,
                        actionLabel = "UNDO",
                    )
                    dismissJob.cancel()
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                        viewModel.undoBulkEdit(summary.undoToken) {
                            showDotCalToast(context, palette, R.string.toast_change_undone)
                        }
                    }
                }
            }
            .onFailure {
                showDotCalToast(context, palette, R.string.toast_move_event_failed)
            }
    }
    fun commitEventDrag(request: PendingEventDrag) {
        viewModel.rescheduleEvent(
            event = request.change.event,
            targetStart = request.change.targetStart,
            targetEnd = request.change.targetEnd,
            recurringEditScope = request.scope,
            onDone = ::showDragResult,
        )
    }
    fun checkEventDrag(request: PendingEventDrag) {
        viewModel.checkDragConflicts(
            event = request.change.event,
            targetStart = request.change.targetStart,
            targetEnd = request.change.targetEnd,
        ) { conflicts ->
            if (conflicts.isEmpty()) {
                commitEventDrag(request)
            } else {
                pendingDragConflict = request to conflicts.size
            }
        }
    }
    fun requestEventDrag(change: EventDragChange) {
        when {
            !isPro -> showPaywall = true
            !change.event.rrule.isNullOrBlank() -> pendingDragScope = change
            else -> checkEventDrag(PendingEventDrag(change, RecurringEditScope.WholeSeries))
        }
    }
    fun resolveQuickAddCommand(command: SmartQuickAddCommand?) {
        val token = quickAddResolutionToken + 1
        quickAddResolutionToken = token
        quickAddResolvedCandidates = null
        viewModel.resolveSmartQuickAddCandidates(
            command,
            quickAddCommandContextEvent?.baseEventId() ?: storedQuickAddContextEventId,
        ) { candidates ->
            if (token == quickAddResolutionToken) quickAddResolvedCandidates = candidates
        }
    }
    fun rememberQuickAddContext(eventId: String?) {
        scope.launch {
            context.calendarPreferencesDataStore.edit { preferences ->
                if (eventId == null) {
                    preferences.remove(CalendarPreferences.KEY_SMART_QUICK_ADD_CONTEXT_EVENT_ID)
                } else {
                    preferences[CalendarPreferences.KEY_SMART_QUICK_ADD_CONTEXT_EVENT_ID] = eventId
                }
            }
        }
    }
    fun applyQuickAddCommand(command: SmartQuickAddCommand, event: CalendarEvent?) {
        if (event == null) {
            showDotCalToast(context, palette, R.string.quick_add_no_match)
            return
        }
        quickAddCommandContextEvent = event
        rememberQuickAddContext(event.baseEventId())
        quickAddResolutionToken += 1
        quickAddResolvedCandidates = null
        when (command) {
            is SmartQuickAddCommand.Query -> {
                showQuickAdd = false
                viewModel.openEventDetail(event)
            }
            is SmartQuickAddCommand.Delete -> {
                showQuickAdd = false
                pendingDelete = PendingDelete(event, RecurringEditScope.WholeSeries, DeleteSource.Detail)
                quickAddCommandContextEvent = null
                rememberQuickAddContext(null)
            }
            is SmartQuickAddCommand.Move -> {
                val durationMinutes = ((event.endTimeMs - event.startTimeMs) / 60_000L).coerceAtLeast(1L)
                val targetStart = command.targetDate.atTime(command.targetTime ?: event.startLocalTime())
                showQuickAdd = false
                requestEventDrag(
                    EventDragChange(
                        event = event,
                        targetStart = targetStart,
                        targetEnd = targetStart.plusMinutes(durationMinutes),
                    ),
                )
            }
            is SmartQuickAddCommand.AddPrep -> {
                val start = event.localDate().atTime(event.startLocalTime())
                val end = start.plusMinutes(((event.endTimeMs - event.startTimeMs) / 60_000L).coerceAtLeast(1L))
                val prepStart = if (command.before) start.minusMinutes(command.minutes) else end
                val prepEnd = if (command.before) start else end.plusMinutes(command.minutes)
                showQuickAdd = false
                openQuickAddResult(
                    QuickAddResult(
                        title = resources.getString(R.string.quick_add_prep_title, event.title),
                        date = prepStart.toLocalDate(),
                        endDate = prepEnd.toLocalDate(),
                        startTime = prepStart.toLocalTime(),
                        endTime = prepEnd.toLocalTime(),
                        isAllDay = false,
                        rrule = null,
                    ),
                )
            }
            is SmartQuickAddCommand.SetDuration -> {
                val targetStart = event.localDate().atTime(event.startLocalTime())
                showQuickAdd = false
                requestEventDrag(
                    EventDragChange(
                        event = event,
                        targetStart = targetStart,
                        targetEnd = targetStart.plusMinutes(command.minutes),
                    ),
                )
            }
            is SmartQuickAddCommand.Rename,
            is SmartQuickAddCommand.SetLocation,
            is SmartQuickAddCommand.SetReminder,
            -> {
                showQuickAdd = false
                viewModel.applySmartQuickAddEdit(event, command) { success ->
                    showDotCalToast(
                        context,
                        palette,
                        if (success) R.string.quick_add_command_applied else R.string.quick_add_command_failed,
                    )
                }
                quickAddCommandContextEvent = null
            }
        }
    }
    fun closeTopSurface() {
        when {
            showPaywall -> showPaywall = false
            bulkEventSheet != null -> bulkEventSheet = null
            pendingShareEvent != null -> pendingShareEvent = null
            qrShareSession != null -> qrShareSession = null
            pendingIcsImport != null -> pendingIcsImport = null
            showQrScanner -> showQrScanner = false
            showQuickShiftAdd -> showQuickShiftAdd = false
            pendingCountdownLimitEvent != null -> pendingCountdownLimitEvent = null
            pendingCopyToDateEvent != null -> pendingCopyToDateEvent = null
            showBulkTemplatePicker -> showBulkTemplatePicker = false
            showTemplates -> showTemplates = false
            showLinkedEventKits -> showLinkedEventKits = false
            showFocusProfiles -> showFocusProfiles = false
            showShiftPatterns -> showShiftPatterns = false
            showSearch -> showSearch = false
            showEveningReview -> showEveningReview = false
            showRepairMyDay -> {
                showRepairMyDay = false
                repairMyDayPreview = null
            }
            showRecentlyDeleted -> showRecentlyDeleted = false
            showDateCalculator -> showDateCalculator = false
            showTimeInsights -> showTimeInsights = false
            showAvailability -> {
                showAvailability = false
                viewModel.clearAvailability()
            }
            showQuickAdd -> showQuickAdd = false
            showJumpToDatePicker -> showJumpToDatePicker = false
            addSheet -> {
                editingEvent = null
                addEditorDateOverride = null
                quickAddPrefill = null
                duplicateDraftPrefill = null
                templatePrefill = null
                addSheet = false
            }
            showTaskEditor -> {
                editingTask = null
                taskTemplatePrefill = null
                showTaskEditor = false
            }
            taskDetail != null -> taskDetail = null
            detailEvent != null -> viewModel.closeEventDetail()
            screenTab == ScreenTab.Settings && settingsScreen != SettingsScreen.Root -> {
                settingsScreen = settingsScreen.parentScreen()
            }
            screenTab == ScreenTab.Settings -> {
                settingsScreen = SettingsScreen.Root
                screenTab = previousScreenTab
            }
            screenTab == ScreenTab.Tasks -> {
                screenTab = ScreenTab.Calendar
                previousScreenTab = ScreenTab.Calendar
            }
        }
    }
    fun runSyncNow(showToast: Boolean = true) {
        if (isSyncing) return
        isSyncing = true
        viewModel.syncNow { result ->
            isSyncing = false
            if (showToast) {
                val messageRes = when {
                    result.isSuccess && result.getOrNull()?.permissionDenied != true -> R.string.sync_success
                    result.getOrNull()?.permissionDenied == true -> R.string.sync_failed_permission
                    else -> R.string.sync_failed_retry
                }
                showDotCalToast(context, palette, messageRes)
            }
        }
    }
    val onboardingPreferenceLoaded = onboardingDone != null
    val showOnboarding = onboardingDone == false && initialRouteToken == null
    fun requestCurrentOnboardingPermission() {
        when (onboardingPages[onboardingPageIndex]) {
            OnboardingPage.CalendarPermission -> {
                if (!hasCalendarPermission) {
                    onboardingCalendarPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR,
                        ),
                    )
                } else {
                    advanceOnboarding()
                }
            }
            OnboardingPage.Notifications -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    onboardingNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    advanceOnboarding()
                }
            }
            OnboardingPage.Contacts -> {
                if (!hasContactsPermission) {
                    onboardingContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                } else {
                    advanceOnboarding()
                }
            }
            OnboardingPage.Welcome,
            OnboardingPage.Ready -> advanceOnboarding()
        }
    }
    BackHandler(enabled = showOnboarding) {
        if (onboardingPageIndex > 0) onboardingPageIndex -= 1 else finishOnboarding()
    }
    val isAppLocked = appLockState.enabled && !appUnlocked && !showOnboarding && onboardingPreferenceLoaded
    BackHandler(enabled = isAppLocked) {}
    BackHandler(enabled = !showOnboarding && (showPaywall || pendingShareEvent != null || qrShareSession != null || pendingIcsImport != null || showQrScanner || showQuickShiftAdd || pendingCountdownLimitEvent != null || pendingCopyToDateEvent != null || showTemplates || showLinkedEventKits || showFocusProfiles || showShiftPatterns || showSearch || showEveningReview || showRepairMyDay || showRecentlyDeleted || showDateCalculator || showTimeInsights || showAvailability || showQuickAdd || showJumpToDatePicker || detailEvent != null || taskDetail != null || addSheet || showTaskEditor || screenTab == ScreenTab.Settings || screenTab == ScreenTab.Tasks)) {
        closeTopSurface()
    }

    // Group events by day once at the top level so the buckets survive Calendar <-> Tasks
    // <-> Settings switches and every calendar view reuses them instead of re-deriving.
    val calendarDateWindow = remember(month, selectedDate, weekStartDay) {
        visibleCalendarDates(month, selectedDate, weekStartDay)
    }
    val eventsByDate = remember(events, calendarDateWindow) {
        eventsByVisibleDate(events, calendarDateWindow)
    }
    val shiftEventIds = remember(shiftEventMetadata) { shiftEventMetadata.keys }
    val appFontFamily = rememberAppFontFamily(appFont)
    CompositionLocalProvider(LocalHeadingFont provides appFontFamily) {
    Box(modifier = Modifier.fillMaxSize().background(palette.topBarSurface)) {
        val visibleMainTab = if (screenTab == ScreenTab.Settings) previousScreenTab else screenTab
        val calendarHeaderLabel = when (activeCalendarTab) {
            CalendarTab.Month -> "${month.year}/${month.monthValue}"
            CalendarTab.Week,
            CalendarTab.Day,
            CalendarTab.ThreeDay,
            CalendarTab.Agenda -> "${selectedDate.year}/${selectedDate.monthValue}"
            CalendarTab.Year -> selectedDate.year.toString()
        }
        Scaffold(
            containerColor = palette.background,
            bottomBar = {
                // Zero-height spacer: Scaffold's contentWindowInsets already adds the nav bar
                // height. Removing the 90dp extra here lets content extend to the nav bar edge
                // so LazyColumns can use their own 90dp contentPadding to clear the floating pill
                // (same approach as the Settings overlay).
                Box(Modifier.fillMaxWidth().height(0.dp))
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(palette.background),
            ) {
                AnimatedContent(
                    targetState = visibleMainTab,
                    transitionSpec = {
                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * direction } +
                            fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * -direction } +
                                fadeOut(tween(150)))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "tabContent",
                ) { tab ->
                    when (tab) {
                        ScreenTab.Calendar -> CalendarTabContainer(
                            title = calendarHeaderLabel,
                            activeCalendarTab = activeCalendarTab,
                            visibleCalendarTabs = visibleCalendarTabs,
                            palette = palette,
                            onTitleClick = { jumpToDate(LocalDate.now()) },
                            onTitleLongClick = { showJumpToDatePicker = true },
                            onAdd = { openAddEditor() },
                            onTemplates = {
                                if (isPro) {
                                    viewModel.refreshTemplates()
                                    showTemplates = true
                                } else {
                                    showPaywall = true
                                }
                            },
                            onQuickShiftAdd = {
                                if (isPro) {
                                    viewModel.refreshShiftPatterns()
                                    showQuickShiftAdd = true
                                } else {
                                    showPaywall = true
                                }
                            },
                            onQuickAdd = { showQuickAdd = true },
                            onSyncNow = { runSyncNow() },
                            onSearch = { showSearch = true },
                            canScanQr = hasCameraHardware,
                            onScanQr = { showQrScanner = true },
                            onJumpToDate = { showJumpToDatePicker = true },
                            onAvailability = {
                                if (isPro) {
                                    availabilityInitialDate = selectedDate
                                    availabilityInitialEndDate = selectedDate.plusDays(2)
                                    viewModel.clearAvailability()
                                    showAvailability = true
                                } else {
                                    showPaywall = true
                                }
                            },
                            onCalendarSets = {
                                if (isPro) {
                                    viewModel.refreshFocusProfiles()
                                    showFocusProfiles = true
                                } else {
                                    showPaywall = true
                                }
                            },
                            onShiftPatterns = {
                                if (isPro) {
                                    viewModel.refreshShiftPatterns()
                                    showShiftPatterns = true
                                } else {
                                    showPaywall = true
                                }
                            },
                            onShareView = if (activeCalendarTab == CalendarTab.Month || activeCalendarTab == CalendarTab.Week || activeCalendarTab == CalendarTab.Agenda) {
                                {
                                    scope.launch {
                                        runCatching {
                                            val bitmap = withContext(Dispatchers.Default) {
                                                CardImageExporter.renderCalendarViewShareBitmap(
                                                    context = context,
                                                    viewName = activeCalendarTab.name,
                                                    events = if (activeCalendarTab == CalendarTab.Agenda) agendaEvents else events,
                                                    viewDate = shareViewDate(activeCalendarTab, month, selectedDate),
                                                    weekStart = weekStartDay,
                                                    accentColor = palette.accent.toArgb(),
                                                    darkTheme = palette.isDark,
                                                )
                                            }
                                            withContext(Dispatchers.IO) {
                                                CardImageExporter.writeCalendarViewShareUri(context, activeCalendarTab.name, bitmap)
                                            }
                                        }.onSuccess { uri -> shareCalendarView(context, uri, palette)
                                        }.onFailure { showDotCalToast(context, palette, R.string.toast_view_share_failed) }
                                    }
                                }
                            } else null,
                            visibleOverflowActions = visibleCalendarMenuActions,
                            showProBadges = !isPro,
                            onCalendarTabSelected = {
                                screenTab = ScreenTab.Calendar
                                previousScreenTab = ScreenTab.Calendar
                                selectCalendarTab(it)
                            },
                        ) {
                            Crossfade(
                                targetState = activeCalendarTab,
                                animationSpec = tween(durationMillis = 150),
                                label = "calendarViewSwitch",
                            ) { calendarTab ->
                                val weekViewState = remember(selectedDate, weekStartDay, eventsByDate) {
                                    val key = weekTransitionKey(selectedDate, weekStartDay)
                                    val dates = List(7) { key.plusDays(it.toLong()) }
                                    CalendarPeriodViewState(
                                        key = key,
                                        selectedDate = selectedDate,
                                        eventsByDate = dates.associateWith { eventsByDate[it].orEmpty() },
                                    )
                                }
                                val dayViewState = remember(selectedDate, eventsByDate, onThisDayMemories) {
                                    CalendarPeriodViewState(
                                        key = selectedDate,
                                        selectedDate = selectedDate,
                                        eventsByDate = mapOf(selectedDate to eventsByDate[selectedDate].orEmpty()),
                                        onThisDayMemories = onThisDayMemories,
                                    )
                                }
                                val threeDayViewState = remember(selectedDate, eventsByDate) {
                                    val dates = List(3) { selectedDate.plusDays(it.toLong()) }
                                    CalendarPeriodViewState(
                                        key = selectedDate,
                                        selectedDate = selectedDate,
                                        eventsByDate = dates.associateWith { eventsByDate[it].orEmpty() },
                                    )
                                }
                                when (calendarTab) {
                                    CalendarTab.Month -> AnimatedContent(
                                        targetState = month,
                                        transitionSpec = {
                                            val direction = monthTransitionDirection(initialState, targetState)
                                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * direction } +
                                                fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * -direction } +
                                                    fadeOut(tween(150)))
                                        },
                                        label = "monthViewSwitch",
                                    ) { visibleMonth ->
                                        MonthView(
                                            month = visibleMonth,
                                            selectedDate = selectedDate,
                                            eventsByDate = eventsByDate,
                                            shiftEventIds = shiftEventIds,
                                            palette = palette,
                                            weekStart = weekStartDay,
                                            showWeekNumbers = showWeekNumbers,
                                            onPrevious = viewModel::previousMonth,
                                            onNext = viewModel::nextMonth,
                                            highlightDate = jumpHighlightDate,
                                            selectedBulkDates = selectedBulkDates,
                                            onBulkSelectionStart = { date ->
                                                if (!isPro) {
                                                    showPaywall = true
                                                } else {
                                                    selectedBulkDates = setOf(date)
                                                }
                                            },
                                            onBulkApply = {
                                                if (isPro) {
                                                    viewModel.refreshTemplates()
                                                    showBulkTemplatePicker = true
                                                } else {
                                                    showPaywall = true
                                                }
                                            },
                                            onBulkClear = { selectedBulkDates = emptySet() },
                                            onDateSelected = {
                                                if (selectedBulkDates.isNotEmpty()) {
                                                    selectedBulkDates = if (it in selectedBulkDates) selectedBulkDates - it else selectedBulkDates + it
                                                } else {
                                                    viewModel.selectDate(it)
                                                    showSheet = true
                                                }
                                            },
                                        )
                                    }
                                    CalendarTab.Week -> AnimatedContent(
                                        targetState = weekViewState,
                                        contentKey = { it.key },
                                        transitionSpec = {
                                            val direction = periodTransitionDirection(initialState.key, targetState.key)
                                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * direction } + fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * -direction } + fadeOut(tween(150)))
                                        },
                                        label = "weekViewSwitch",
                                    ) { visibleState ->
                                        WeekView(
                                            selectedDate = visibleState.selectedDate,
                                            eventsByDate = visibleState.eventsByDate,
                                            palette = palette,
                                            weekStart = weekStartDay,
                                            showWeekNumbers = showWeekNumbers,
                                            onPreviousWeek = { viewModel.selectDate(visibleState.selectedDate.minusWeeks(1)) },
                                            onNextWeek = { viewModel.selectDate(visibleState.selectedDate.plusWeeks(1)) },
                                            onJumpToday = { jumpToDate(LocalDate.now()) },
                                            onJumpPickerRequest = { showJumpToDatePicker = true },
                                            highlightDate = jumpHighlightDate,
                                            onDateSelected = viewModel::selectDate,
                                            onAddAtDate = { date, time ->
                                                viewModel.selectDate(date)
                                                openAddEditor(time)
                                            },
                                            onEventClick = viewModel::openEventDetail,
                                            onEventDrag = ::requestEventDrag,
                                            onAvailabilityRequest = { date ->
                                                if (isPro) {
                                                    availabilityInitialDate = date
                                                    availabilityInitialEndDate = date.plusDays(2)
                                                    viewModel.clearAvailability()
                                                    showAvailability = true
                                                } else {
                                                    showPaywall = true
                                                }
                                            },
                                            use24HourFormat = use24HourFormat,
                                        )
                                    }
                                    CalendarTab.Day -> AnimatedContent(
                                        targetState = dayViewState,
                                        contentKey = { it.key },
                                        transitionSpec = {
                                            val direction = periodTransitionDirection(initialState.key, targetState.key)
                                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * direction } + fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * -direction } + fadeOut(tween(150)))
                                        },
                                        label = "dayViewSwitch",
                                    ) { visibleState ->
                                        DayView(
                                            selectedDate = visibleState.selectedDate,
                                            eventsByDate = visibleState.eventsByDate,
                                            shiftEventIds = shiftEventIds,
                                            palette = palette,
                                            isDayPunched = punchCardState.isPunched(visibleState.selectedDate),
                                            punchStreak = punchCardState.streakEndingAt(visibleState.selectedDate),
                                            onThisDayMemories = visibleState.onThisDayMemories,
                                            onPreviousDay = { viewModel.selectDate(visibleState.selectedDate.minusDays(1)) },
                                            onNextDay = { viewModel.selectDate(visibleState.selectedDate.plusDays(1)) },
                                            onJumpToday = { jumpToDate(LocalDate.now()) },
                                            onJumpPickerRequest = { showJumpToDatePicker = true },
                                            onPunchDay = { viewModel.punchDay(visibleState.selectedDate) },
                                            onClearPunchDay = { viewModel.clearDayPunch(visibleState.selectedDate) },
                                            onMemoryClick = { viewModel.openMemoryById(it) },
                                            onMemoryDismiss = { viewModel.dismissOnThisDay(visibleState.selectedDate) },
                                            highlightDate = jumpHighlightDate,
                                            onAddAtDate = { date, time ->
                                                viewModel.selectDate(date)
                                                openAddEditor(time)
                                            },
                                            onEventClick = viewModel::openEventDetail,
                                            onEventDrag = ::requestEventDrag,
                                            use24HourFormat = use24HourFormat,
                                        )
                                    }
                                    CalendarTab.ThreeDay -> AnimatedContent(
                                        targetState = threeDayViewState,
                                        contentKey = { it.key },
                                        transitionSpec = {
                                            val direction = periodTransitionDirection(initialState.key, targetState.key)
                                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * direction } + fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (it * 0.25f).toInt() * -direction } + fadeOut(tween(150)))
                                        },
                                        label = "threeDayViewSwitch",
                                    ) { visibleState ->
                                        ThreeDayView(
                                            selectedDate = visibleState.selectedDate,
                                            eventsByDate = visibleState.eventsByDate,
                                            palette = palette,
                                            onPreviousRange = { viewModel.selectDate(visibleState.selectedDate.minusDays(3)) },
                                            onNextRange = { viewModel.selectDate(visibleState.selectedDate.plusDays(3)) },
                                            onJumpToday = { jumpToDate(LocalDate.now()) },
                                            onJumpPickerRequest = { showJumpToDatePicker = true },
                                            highlightDate = jumpHighlightDate,
                                            onDateSelected = viewModel::selectDate,
                                            onAddAtDate = { date, time ->
                                                viewModel.selectDate(date)
                                                openAddEditor(time)
                                            },
                                            onEventClick = viewModel::openEventDetail,
                                        )
                                    }
                                    CalendarTab.Agenda -> AgendaPreview(
                                        selectedDate = selectedDate,
                                        events = agendaEvents,
                                        forecast = dayDensityForecast,
                                        palette = palette,
                                        onThisDayMemories = onThisDayMemories,
                                        selectedEventIds = selectedAgendaEventIds,
                                        onAdd = { openAddEditor() },
                                        onDateSelected = viewModel::selectDate,
                                        onEventClick = viewModel::openEventDetail,
                                        onMemoryClick = { viewModel.openMemoryById(it) },
                                        onMemoryDismiss = { viewModel.dismissOnThisDay(selectedDate) },
                                        onSelectionStart = { event ->
                                            if (!isPro) {
                                                showPaywall = true
                                            } else if (event.source != "BIRTHDAY") {
                                                selectedAgendaEventIds = setOf(event.baseEventId())
                                            }
                                        },
                                        onSelectionToggle = { event ->
                                            val eventId = event.baseEventId()
                                            selectedAgendaEventIds = if (eventId in selectedAgendaEventIds) {
                                                selectedAgendaEventIds - eventId
                                            } else {
                                                selectedAgendaEventIds + eventId
                                            }
                                        },
                                        onSelectionClear = { selectedAgendaEventIds = emptySet() },
                                        onBulkActionClick = { bulkEventSheet = BulkEventSheet.Actions },
                                    )
                                    CalendarTab.Year -> YearView(
                                        selectedDate = selectedDate,
                                        eventsByDate = yearEvents.groupBy { it.localDate() },
                                        palette = palette,
                                        weekStart = weekStartDay,
                                        heatmapEnabled = yearHeatmapEnabled,
                                        onHeatmapToggle = { enabled ->
                                            if (!isPro) {
                                                showPaywall = true
                                            } else {
                                                scope.launch {
                                                    context.calendarPreferencesDataStore.edit { preferences ->
                                                        preferences[CalendarPreferences.KEY_YEAR_HEATMAP] = enabled
                                                    }
                                                }
                                            }
                                        },
                                        onPreviousYear = { viewModel.selectDate(selectedDate.minusYears(1)) },
                                        onNextYear = { viewModel.selectDate(selectedDate.plusYears(1)) },
                                        onJumpToday = { jumpToDate(LocalDate.now()) },
                                        onJumpPickerRequest = { showJumpToDatePicker = true },
                                        onMonthSelected = {
                                            viewModel.selectDate(it)
                                            selectCalendarTab(CalendarTab.Month)
                                        },
                                    )
                                }
                            }
                        }
                        ScreenTab.Tasks -> TasksScreen(
                            tasks = tasks,
                            reminders = reminders,
                            palette = palette,
                            onAddClick = {
                                editingTask = null
                                taskTemplatePrefill = null
                                showTaskEditor = true
                            },
                            onTaskClick = { taskDetail = it },
                            onCompleteTask = viewModel::completeTask,
                            onDeleteTask = viewModel::deleteTask,
                            onReviewClick = {
                                eveningReviewReopenTaskId = null
                                showEveningReview = true
                            },
                            onRepairClick = {
                                if (isPro) {
                                    repairMyDayLoading = true
                                    repairMyDayPreview = null
                                    viewModel.loadRepairMyDayCandidates(tasks) { result ->
                                        repairMyDayLoading = false
                                        result.onSuccess { candidates ->
                                            repairMyDayCandidates = candidates
                                            showRepairMyDay = true
                                        }.onFailure {
                                            showDotCalToast(context, palette, R.string.repair_my_day_failed)
                                        }
                                    }
                                } else {
                                    showPaywall = true
                                }
                            },
                            showRepairProBadge = !isPro,
                        )
                        ScreenTab.Settings -> Unit
                    }
                }
            }
        }
        if (routePending) {
            Box(modifier = Modifier.fillMaxSize().background(palette.background))
        }
        if (!onboardingPreferenceLoaded && initialRouteToken == null) {
            Box(modifier = Modifier.fillMaxSize().background(palette.background))
        }
        AnimatedVisibility(
            visible = showOnboarding,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            OnboardingScreen(
                page = onboardingPages[onboardingPageIndex],
                pageIndex = onboardingPageIndex,
                pageCount = onboardingPages.size,
                palette = palette,
                hasCalendarPermission = hasCalendarPermission,
                hasNotificationPermission = hasNotificationPermission,
                hasContactsPermission = hasContactsPermission,
                onBack = { if (onboardingPageIndex > 0) onboardingPageIndex -= 1 else finishOnboarding() },
                onSkip = ::finishOnboarding,
                onPrimary = ::requestCurrentOnboardingPermission,
                onSecondary = ::advanceOnboarding,
            )
        }
        AnimatedVisibility(
            visible = showEveningReview,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            EveningTaskReviewScreen(
                tasks = tasks,
                palette = palette,
                reopenTaskId = eveningReviewReopenTaskId,
                onBack = { showEveningReview = false },
                onReopenHandled = { eveningReviewReopenTaskId = null },
                onAction = { task, action, onDone ->
                    viewModel.reviewTask(task, action) { result ->
                        result.onSuccess { undoToken ->
                            onDone(true)
                            if (undoToken != null) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val snackbarResult = snackbarHostState.showSnackbar(
                                        message = context.currentString(R.string.evening_review_change_saved),
                                        actionLabel = context.currentString(R.string.bulk_undo),
                                        withDismissAction = true,
                                    )
                                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                                        viewModel.undoBulkEdit(undoToken) {
                                            eveningReviewReopenTaskId = task.id
                                            showDotCalToast(context, palette, R.string.toast_change_undone)
                                        }
                                    }
                                }
                            }
                        }.onFailure {
                            onDone(false)
                            showDotCalToast(context, palette, R.string.evening_review_action_failed)
                        }
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = showRepairMyDay,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            RepairMyDayScreen(
                candidates = repairMyDayCandidates,
                preview = repairMyDayPreview,
                isLoading = repairMyDayLoading,
                palette = palette,
                onBack = {
                    showRepairMyDay = false
                    repairMyDayPreview = null
                },
                onPreview = { selectedIds ->
                    repairMyDayLoading = true
                    viewModel.previewRepairMyDay(selectedIds) { result ->
                        repairMyDayLoading = false
                        result.onSuccess { repairMyDayPreview = it }
                            .onFailure { showDotCalToast(context, palette, R.string.repair_my_day_preview_failed) }
                    }
                },
                onClearPreview = { repairMyDayPreview = null },
                onConfirm = { preview ->
                    repairMyDayLoading = true
                    viewModel.applyRepairMyDay(preview) { result ->
                        repairMyDayLoading = false
                        result.onSuccess { undoToken ->
                            showRepairMyDay = false
                            repairMyDayPreview = null
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val snackbarResult = snackbarHostState.showSnackbar(
                                    message = context.currentString(R.string.repair_my_day_applied),
                                    actionLabel = context.currentString(R.string.bulk_undo),
                                    withDismissAction = true,
                                )
                                if (snackbarResult == SnackbarResult.ActionPerformed) {
                                    viewModel.undoRepairMyDay(undoToken) { undone ->
                                        showDotCalToast(
                                            context,
                                            palette,
                                            if (undone) R.string.toast_change_undone else R.string.repair_my_day_failed,
                                        )
                                    }
                                }
                            }
                        }.onFailure {
                            repairMyDayPreview = null
                            showDotCalToast(context, palette, R.string.repair_my_day_failed)
                        }
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = screenTab == ScreenTab.Settings,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.calendarSurface),
        ) {
            SettingsPreview(
                themeMode = resolvedThemeMode,
                accentColor = resolvedAccentColor,
                appFont = appFont,
                appLanguage = appLanguage,
                palette = palette,
                screen = settingsScreen,
                onBack = { closeTopSurface() },
                onScreenChange = { settingsScreen = it },
                onThemeSelected = { selectedTheme ->
                    bootPreferences.edit().putString(BOOT_THEME_KEY, selectedTheme.name).apply()
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_THEME_MODE] = selectedTheme.name
                        }
                        WidgetUpdateWorker.enqueue(context)
                    }
                },
                onAccentSelected = { selectedAccent ->
                    bootPreferences.edit().putString(BOOT_ACCENT_KEY, selectedAccent.storageValue).apply()
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_ACCENT_COLOR] = selectedAccent.storageValue
                        }
                        WidgetUpdateWorker.enqueue(context)
                    }
                },
                onAppFontSelected = { selectedFont ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_APP_FONT] = selectedFont.id
                        }
                    }
                },
                onAppLanguageSelected = { selectedLanguage ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_APP_LANGUAGE] = selectedLanguage.tag
                        }
                        // Committed synchronously: below API 33 the recreate() below restarts the
                        // activity immediately, and attachBaseContext reads this mirror on the way up.
                        bootPreferences.edit().putString(BOOT_LANGUAGE_KEY, selectedLanguage.tag).commit()
                        applyAppLanguage(context, selectedLanguage)
                    }
                },
                syncEnabled = syncEnabled,
                syncIntervalMins = syncIntervalMins,
                syncMetadata = syncMetadata,
                isSyncing = isSyncing,
                isRefreshingWidgets = isRefreshingWidgets,
                configuredWidgetCount = configuredWidgetCount,
                lastWidgetRefreshMs = lastWidgetRefreshMs,
                lastSyncError = lastSyncError,
                lastWidgetRefreshError = lastWidgetRefreshError,
                birthdayEnabled = birthdayEnabled,
                defaultReminderMinutes = defaultReminderMinutes,
                reminderCenterItems = reminderCenterItems,
                defaultEventDurationMinutes = defaultEventDurationMinutes,
                defaultEventAccountId = defaultEventAccountId,
                assignableAccounts = assignableAccounts,
                autoBufferBeforeMinutes = autoBufferBeforeMinutes,
                autoBufferAfterMinutes = autoBufferAfterMinutes,
                reminderSoundUri = reminderSoundUri,
                reminderRepeatEnabled = reminderRepeatEnabled,
                reminderRepeatMinutes = reminderRepeatMinutes,
                reminderVibrationEnabled = reminderVibrationEnabled,
                reminderFullScreenEnabled = reminderFullScreenEnabled,
                defaultCalendarTab = storedCalendarTab,
                hiddenCalendarViews = hiddenCalendarViews,
                hiddenCalendarMenuActions = hiddenCalendarMenuActions,
                showWeekNumbers = showWeekNumbers,
                dailyDateIconEnabled = dailyDateIconEnabled,
                defaultAllDayReminderTime = defaultAllDayReminderTime,
                weekStartOption = weekStartOption,
                widgetTransparent = widgetTransparent,
                widgetOpacityPercent = widgetOpacityPercent,
                widgetDotTexture = widgetDotTexture,
                appLockState = appLockState,
                privateVaultEvents = privateVaultEvents,
                holidayCountries = holidayCountries,
                accounts = accounts,
                hasCalendarPermission = hasCalendarPermission,
                onSyncNow = { runSyncNow(showToast = true) },
                onRefreshWidgets = {
                    if (!isRefreshingWidgets) {
                        isRefreshingWidgets = true
                        scope.launch {
                            val refreshStartedAt = SystemClock.elapsedRealtime()
                            val refreshResult = runCatching { WidgetUpdateWorker.updateNow(context) }
                            val elapsed = SystemClock.elapsedRealtime() - refreshStartedAt
                            if (elapsed < 900L) delay(900L - elapsed)
                            isRefreshingWidgets = false
                            showDotCalToast(
                                context,
                                palette,
                                if (refreshResult.isSuccess) {
                                    R.string.settings_sync_health_widgets_refreshed
                                } else {
                                    R.string.settings_sync_health_widget_failed_detail
                                },
                            )
                        }
                    }
                },
                onAccountVisibilityChange = { accountId, visible ->
                    viewModel.setAccountVisible(accountId, visible)
                    runSyncNow(showToast = false)
                },
                onSyncEnabledChange = { enabled ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_SYNC_ENABLED] = enabled
                        }
                        if (enabled) {
                            CalendarSyncWorkScheduler.schedulePeriodic(context, syncIntervalMins)
                            runSyncNow(showToast = false)
                        } else {
                            CalendarSyncWorkScheduler.cancelPeriodic(context)
                        }
                    }
                },
                onSyncIntervalSelected = { interval ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_SYNC_INTERVAL_MINS] = interval
                        }
                        if (syncEnabled && interval > 0) {
                            CalendarSyncWorkScheduler.cancelPeriodic(context)
                            CalendarSyncWorkScheduler.schedulePeriodic(context, interval)
                        } else {
                            CalendarSyncWorkScheduler.cancelPeriodic(context)
                        }
                    }
                },
                onDefaultReminderSelected = { minutes ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            if (minutes == null) {
                                preferences[CalendarPreferences.KEY_DEFAULT_REMINDER] = -1
                            } else {
                                preferences[CalendarPreferences.KEY_DEFAULT_REMINDER] = minutes
                            }
                        }
                    }
                },
                onDefaultEventDurationSelected = { minutes ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_DEFAULT_EVENT_DURATION] = minutes
                        }
                    }
                },
                onDefaultEventAccountSelected = { accountId ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_DEFAULT_EVENT_ACCOUNT_ID] = accountId
                        }
                    }
                },
                onDefaultViewSelected = { tab ->
                    selectCalendarTab(tab, CalendarTabSelectionSource.SettingsDefault)
                },
                onCalendarViewVisibleChange = { tab, visible ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            val current = CalendarTab.hiddenFromStorage(
                                preferences[CalendarPreferences.KEY_HIDDEN_CALENDAR_VIEWS],
                            )
                            val updated = updateHiddenCalendarViews(current, tab, visible)
                            val updatedVisibleTabs = CalendarTab.visiblePickerEntries(updated)
                            val savedDefault = CalendarTab.fromStorage(preferences[CalendarPreferences.KEY_DEFAULT_VIEW])
                            preferences[CalendarPreferences.KEY_HIDDEN_CALENDAR_VIEWS] =
                                CalendarTab.hiddenToStorage(updated)
                            if (savedDefault !in updatedVisibleTabs) {
                                val fallback = updatedVisibleTabs.first()
                                preferences[CalendarPreferences.KEY_DEFAULT_VIEW] = fallback.name
                                bootPreferences.edit().putString(BOOT_DEFAULT_VIEW_KEY, fallback.name).apply()
                            }
                        }
                    }
                },
                onCalendarMenuActionVisibleChange = { action, visible ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            val current = CalendarOverflowAction.hiddenFromStorage(
                                preferences[CalendarPreferences.KEY_HIDDEN_CALENDAR_MENU_ACTIONS],
                            )
                            val updated = if (visible) current - action else current + action
                            preferences[CalendarPreferences.KEY_HIDDEN_CALENDAR_MENU_ACTIONS] =
                                CalendarOverflowAction.hiddenToStorage(updated)
                        }
                    }
                },
                onAutoBufferBeforeSelected = { minutes ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_AUTO_BUFFER_BEFORE_MINUTES] = minutes
                        }
                    }
                },
                onAutoBufferAfterSelected = { minutes ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_AUTO_BUFFER_AFTER_MINUTES] = minutes
                        }
                    }
                },
                onReminderSoundSelected = { uri ->
                    if (!isPro) {
                        showPaywall = true
                    } else {
                        scope.launch {
                            context.calendarPreferencesDataStore.edit { preferences ->
                                preferences[CalendarPreferences.KEY_REMINDER_SOUND_URI] = uri
                            }
                        }
                    }
                },
                onReminderRepeatEnabledChange = { enabled ->
                    if (!isPro) showPaywall = true else scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_REMINDER_REPEAT_ENABLED] = enabled
                        }
                    }
                },
                onReminderRepeatMinutesSelected = { minutes ->
                    if (!isPro) showPaywall = true else scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_REMINDER_REPEAT_MINUTES] = minutes
                        }
                    }
                },
                onReminderVibrationEnabledChange = { enabled ->
                    if (!isPro) showPaywall = true else scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_REMINDER_VIBRATION_ENABLED] = enabled
                        }
                    }
                },
                onReminderFullScreenEnabledChange = { enabled ->
                    if (!isPro) showPaywall = true else scope.launch {
                        val notificationManager = context.getSystemService(NotificationManager::class.java)
                        val canUseFullScreenIntent = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                            notificationManager?.canUseFullScreenIntent() == true
                        if (shouldOpenFullScreenReminderSettings(
                                isEnabling = enabled,
                                sdkInt = Build.VERSION.SDK_INT,
                                canUseFullScreenIntent = canUseFullScreenIntent,
                            )
                        ) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    },
                                )
                            }.onFailure {
                                showDotCalToast(context, bootPalette, R.string.toast_permission_needed)
                            }
                            return@launch
                        }
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_REMINDER_FULL_SCREEN_ENABLED] = enabled
                        }
                    }
                },
                onResetCalendarMenuActions = {
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences.remove(CalendarPreferences.KEY_HIDDEN_CALENDAR_MENU_ACTIONS)
                        }
                    }
                },
                onResetCalendarViews = {
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences.remove(CalendarPreferences.KEY_HIDDEN_CALENDAR_VIEWS)
                        }
                    }
                },
                onShowWeekNumbersChange = { enabled ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_SHOW_WEEK_NUMBERS] = enabled
                        }
                    }
                },
                onReminderCenterDismiss = viewModel::dismissReminder,
                onReminderCenterCancel = viewModel::cancelReminder,
                onReminderCenterSnooze = viewModel::snoozeReminder,
                onDailyDateIconEnabledChange = { enabled ->
                    scope.launch(Dispatchers.IO) {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_DAILY_DATE_ICON_ENABLED] = enabled
                        }
                        val iconManager = DynamicLauncherIconManager(context)
                        val scheduler = DailyLauncherIconScheduler(context)
                        if (enabled) {
                            iconManager.updateIconForToday()
                            scheduler.scheduleNextRefresh()
                        } else {
                            iconManager.updateIconForFixedDay()
                            scheduler.cancelNextRefresh()
                        }
                    }
                },
                onDefaultAllDayReminderTimeSelected = { time ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_DEFAULT_ALL_DAY_REMINDER_TIME] = time.toString()
                        }
                    }
                },
                onWeekStartSelected = { option ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_WEEK_START] = option.storageKey
                        }
                    }
                },
                onWidgetTransparentChange = { enabled ->
                    if (!isPro) {
                        showPaywall = true
                    } else {
                        scope.launch {
                            context.calendarPreferencesDataStore.edit { preferences ->
                                preferences[CalendarPreferences.KEY_WIDGET_TRANSPARENT] = enabled
                                if (enabled && preferences[CalendarPreferences.KEY_WIDGET_OPACITY_PERCENT] == null) {
                                    preferences[CalendarPreferences.KEY_WIDGET_OPACITY_PERCENT] = 35
                                }
                            }
                            WidgetUpdateWorker.updateNow(context)
                        }
                    }
                },
                onWidgetOpacityChange = { opacityPercent ->
                    if (!isPro) {
                        showPaywall = true
                    } else {
                        scope.launch {
                            context.calendarPreferencesDataStore.edit { preferences ->
                                preferences[CalendarPreferences.KEY_WIDGET_OPACITY_PERCENT] = opacityPercent.coerceIn(0, 100)
                            }
                            WidgetUpdateWorker.updateNow(context)
                        }
                    }
                },
                onWidgetDotTextureChange = { enabled ->
                    if (!isPro) {
                        showPaywall = true
                    } else {
                        scope.launch {
                            context.calendarPreferencesDataStore.edit { preferences ->
                                preferences[CalendarPreferences.KEY_WIDGET_DOT_TEXTURE] = enabled
                            }
                            WidgetUpdateWorker.updateNow(context)
                        }
                    }
                },
                onBirthdayEnabledChange = { enabled ->
                    if (enabled) {
                        hasContactsPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                        if (hasContactsPermission) {
                            viewModel.setBirthdayCalendarEnabled(true) { result ->
                                val birthdayResult = result.getOrNull()
                                val message = if (result.isSuccess && birthdayResult?.permissionDenied != true) {
                                    val imported = birthdayResult?.importedCount ?: 0
                                    context.currentQuantityString(R.plurals.birthdays_imported, imported, imported)
                                } else {
                                    context.currentString(R.string.contacts_access_needed)
                                }
                                showDotCalToast(context, palette, message)
                            }
                        } else {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    } else {
                        viewModel.setBirthdayCalendarEnabled(false) {
                            showDotCalToast(context, palette, R.string.birthdays_disabled)
                        }
                    }
                },
                onAddHolidayCountry = { item ->
                    viewModel.addHolidayCountry(item) { result ->
                        if (result.isFailure) {
                            showDotCalToast(context, palette, R.string.toast_holidays_add_failed)
                        }
                    }
                },
                onRemoveHolidayCountry = { item ->
                    viewModel.removeHolidayCountry(item) { result ->
                        if (result.isFailure) {
                            showDotCalToast(context, palette, R.string.toast_holidays_remove_failed)
                        }
                    }
                },
                onRateDotCal = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.dotfield.dotcal")),
                        )
                    }
                },
                onCheckForUpdates = { checkForUpdates(true) },
                onMoreApps = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.dotfiles.app")),
                        )
                    }
                },
                onRequestCalendarAccess = {
                    if (hasCalendarPermission) {
                        runSyncNow(showToast = false)
                        settingsScreen = SettingsScreen.CalendarAccounts
                    } else {
                        if (calendarPermissionRequested) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    },
                                )
                            }
                        } else {
                            calendarPermissionRequested = true
                            calendarPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_CALENDAR,
                                    Manifest.permission.WRITE_CALENDAR,
                                ),
                            )
                        }
                    }
                },
                onAddAccount = {
                    if (hasCalendarPermission) {
                        launchGoogleAddAccount()
                    } else {
                        pendingAddAccountAfterPermission = true
                        calendarPermissionRequested = true
                        calendarPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR,
                            ),
                        )
                    }
                },
                isPro = isPro,
                proPrice = proPrice,
                onDotCalPro = {
                    if (isPro) {
                        showDotCalToast(context, palette, R.string.toast_already_pro)
                    } else {
                        showPaywall = true
                    }
                },
                onRestorePurchase = {
                    viewModel.restorePro { restored ->
                        showDotCalToast(
                            context,
                            palette,
                            if (restored) R.string.toast_purchase_restored else R.string.toast_no_previous_purchase,
                        )
                    }
                },
                onDateCalculator = {
                    if (isPro) showDateCalculator = true else showPaywall = true
                },
                onTimeInsights = {
                    if (isPro) showTimeInsights = true else showPaywall = true
                },
                onAppPrivacy = {
                    if (!isPro) {
                        showPaywall = true
                    } else {
                        viewModel.refreshPrivateVault()
                        settingsScreen = SettingsScreen.AppPrivacy
                    }
                },
                onSetAppLockPin = { pin, onResult ->
                    viewModel.setAppLockPin(pin) { result ->
                        if (result.isSuccess) appUnlocked = true
                        onResult(result)
                    }
                },
                onVerifyAppLockPin = viewModel::verifyAppLockPin,
                onSetAppLockEnabled = { enabled ->
                    viewModel.setAppLockEnabled(enabled) {
                        appUnlocked = enabled
                    }
                },
                onDisableAppLock = {
                    viewModel.disableAppLock {
                        appUnlocked = false
                        showDotCalToast(context, palette, R.string.toast_app_lock_disabled)
                    }
                },
                onClearAppLockPin = {
                    viewModel.clearAppLockPin {
                        appUnlocked = false
                        showDotCalToast(context, palette, R.string.toast_pin_removed)
                    }
                },
                onRestorePrivateEvent = { eventId ->
                    viewModel.restoreFromPrivateVault(eventId) {
                        showDotCalToast(context, palette, R.string.toast_restored_from_vault)
                    }
                },
                onRecentlyDeleted = {
                    viewModel.refreshRecentlyDeleted()
                    showRecentlyDeleted = true
                },
                onTemplates = {
                    if (isPro) {
                        viewModel.refreshTemplates()
                        showTemplates = true
                    } else {
                        showPaywall = true
                    }
                },
                onCalendarSets = {
                    if (isPro) {
                        viewModel.refreshFocusProfiles()
                        showFocusProfiles = true
                    } else {
                        showPaywall = true
                    }
                },
                onShiftPatterns = {
                    if (isPro) {
                        viewModel.refreshShiftPatterns()
                        showShiftPatterns = true
                    } else {
                        showPaywall = true
                    }
                },
                onExportIcs = {
                    // FREE feature (data portability): no Pro gate.
                    val stamp = java.time.LocalDate.now().toString()
                    exportIcsLauncher.launch("dotcal-$stamp.ics")
                },
                onImportIcs = {
                    // FREE feature (data portability): no Pro gate.
                    importIcsLauncher.launch(arrayOf("text/calendar", "application/octet-stream", "*/*"))
                },
                onBackup = {
                    // FREE feature (data safety): no Pro gate.
                    val stamp = java.time.LocalDate.now().toString()
                    backupLauncher.launch("dotcal-backup-$stamp.json")
                },
                onRestore = {
                    // FREE feature (data safety): never trap user data behind a paywall.
                    restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
            )
        }
        // Floating bottom nav - rendered AFTER Settings overlay so it appears on top of Settings,
        // but BEFORE full-screen overlays (EventDetail, AddEvent, etc.) so those cover it correctly.
        // Hidden on onboarding and on Settings sub-screens (non-Root).
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            if (!showOnboarding && (screenTab != ScreenTab.Settings || settingsScreen == SettingsScreen.Root))
            DotCalBottomNav(
                selected = screenTab,
                palette = palette,
                onCalendar = {
                    settingsScreen = SettingsScreen.Root
                    screenTab = ScreenTab.Calendar
                    previousScreenTab = ScreenTab.Calendar
                },
                onTasks = {
                    settingsScreen = SettingsScreen.Root
                    previousScreenTab = ScreenTab.Calendar
                    screenTab = ScreenTab.Tasks
                },
                onSettings = {
                    previousScreenTab = if (screenTab == ScreenTab.Settings) previousScreenTab else screenTab
                    settingsScreen = SettingsScreen.Root
                    screenTab = ScreenTab.Settings
                },
            )
        }
        // Light-black (or light-white) translucent scrim drawn ONLY behind the system
        // navigation buttons. Same on Calendar/Tasks/Settings so the phone buttons stay
        // readable with a "frosted transparent" feel instead of bleeding into content
        // (Calendar/Tasks were fully transparent, Settings was solid black - now unified).
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars)
                .background(
                    if (palette.isDark) Color.Black.copy(alpha = 0.45f)
                    else Color.White.copy(alpha = 0.55f),
                ),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp),
        ) { snackbarData ->
            Snackbar(
                snackbarData = snackbarData,
                containerColor = palette.dialogSurface,
                contentColor = palette.primaryText,
                actionColor = palette.accent,
                shape = RoundedCornerShape(18.dp),
            )
        }
        AnimatedVisibility(
            visible = detailEvent != null,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            detailEvent?.let { event ->
                EventDetailScreen(
                    event = event,
                    reminders = reminders.filter { it.eventId == event.baseEventId() },
                    account = accounts.firstOrNull { it.id == event.accountId },
                    palette = palette,
                    isPro = isPro,
                    isPrivate = event.baseEventId() in privateVaultIds,
                    isCountdownPinned = event.baseEventId() in countdownPins,
                    fileAttachments = eventFileAttachments[event.baseEventId()].orEmpty(),
                    readinessItems = eventReadiness[event.baseEventId()].orEmpty(),
                    providerMeetingMetadata = providerMeetingMetadata[event.baseEventId()],
                    onBack = viewModel::closeEventDetail,
                    onEdit = {
                        openEditEditor(event)
                    },
                    onShare = { pendingShareEvent = event },
                    onShareQr = {
                        val eventReminders = reminders.filter { it.eventId == event.baseEventId() }
                        scope.launch {
                            val result = withContext(Dispatchers.Default) {
                                runCatching {
                                    val remindersById = mapOf(
                                        event.id to eventReminders,
                                        event.baseEventId() to eventReminders,
                                    )
                                    val fullIcs = IcsExporter.export(listOf(event), remindersById)
                                    val compactEvent = event.copy(
                                        description = "",
                                        imageUris = "[]",
                                        voiceNotePath = null,
                                    )
                                    val compactIcs = IcsExporter.export(listOf(compactEvent), remindersById)
                                    QrEventPayloadCodec.encode(fullIcs, compactIcs)
                                }
                            }
                            result.onSuccess { encoded ->
                                qrShareSession = QrShareSession(
                                    event = event,
                                    payload = encoded.payload,
                                    sharedWithoutDescription = encoded.sharedWithoutDescription,
                                )
                                if (encoded.sharedWithoutDescription) {
                                    showDotCalToast(context, palette, R.string.toast_shared_without_description)
                                }
                            }.onFailure {
                                showDotCalToast(context, palette, R.string.toast_event_too_large_qr)
                            }
                        }
                    },
                    onPinCountdown = {
                        viewModel.pinCountdown(event, isPro) { result ->
                            when (result) {
                                CountdownPinResult.Pinned -> showDotCalToast(context, palette, R.string.toast_countdown_pinned)
                                is CountdownPinResult.FreeLimitReached -> pendingCountdownLimitEvent = event to result.activeEventId
                            }
                        }
                    },
                    onUnpinCountdown = {
                        viewModel.unpinCountdown(event) {
                            showDotCalToast(context, palette, R.string.toast_countdown_removed)
                        }
                    },
                    onShareCountdownImage = {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    CardImageExporter.createCountdownShareUri(
                                        context = context,
                                        event = event,
                                        accentColor = palette.accent.toArgb(),
                                        darkTheme = palette.isDark,
                                    )
                                }
                            }
                            result
                                .onSuccess { uri -> shareCountdownImage(context, event, uri, palette) }
                                .onFailure { showDotCalToast(context, palette, R.string.toast_countdown_share_failed) }
                        }
                    },
                    onDuplicate = { openDuplicateEditor(event) },
                    onCopyToDate = { pendingCopyToDateEvent = event },
                    onFindTime = if (
                        FindTimeForThisMatcher.canMove(
                            event,
                            hasSharedMeetingDetails = providerMeetingMetadata[event.baseEventId()]
                                ?.hasMeaningfulMeetingDetails() == true,
                        )
                    ) {
                        { openFindTimeFor(event) }
                    } else {
                        null
                    },
                    onMoveToPrivate = {
                        if (!isPro) {
                            showPaywall = true
                        } else {
                            viewModel.moveToPrivateVault(event) {
                                viewModel.closeEventDetail()
                                showDotCalToast(context, palette, R.string.toast_moved_to_vault)
                            }
                        }
                    },
                    onRestoreFromPrivate = {
                        viewModel.restoreFromPrivateVault(event.baseEventId()) {
                            showDotCalToast(context, palette, R.string.toast_restored_from_vault)
                        }
                    },
                    onOpenFileAttachment = { attachment ->
                        openEventFileAttachment(context, attachment, palette)
                    },
                    onAddReadinessItem = { title ->
                        viewModel.addEventReadinessItem(event.baseEventId(), title) { result ->
                            if (result.isFailure) {
                                showDotCalToast(context, palette, R.string.event_readiness_update_error)
                            }
                        }
                    },
                    onRenameReadinessItem = { itemId, title ->
                        viewModel.renameEventReadinessItem(event.baseEventId(), itemId, title) { result ->
                            if (result.isFailure) {
                                showDotCalToast(context, palette, R.string.event_readiness_update_error)
                            }
                        }
                    },
                    onSetReadinessItemCompleted = { itemId, completed ->
                        viewModel.setEventReadinessItemCompleted(event.baseEventId(), itemId, completed) { result ->
                            if (result.isFailure) {
                                showDotCalToast(context, palette, R.string.event_readiness_update_error)
                            }
                        }
                    },
                    onRemoveReadinessItem = { itemId ->
                        viewModel.removeEventReadinessItem(event.baseEventId(), itemId) { result ->
                            if (result.isFailure) {
                                showDotCalToast(context, palette, R.string.event_readiness_update_error)
                            }
                        }
                    },
                    onDelete = {
                        if (detailDeleteScope(event) != null) {
                            pendingDeleteScopeEvent = event
                        } else {
                            pendingDelete = PendingDelete(event, RecurringEditScope.WholeSeries, DeleteSource.Detail)
                        }
                    },
                )
            }
        }
        pendingDeleteScopeEvent?.let { event ->
            ApplyScopeChoiceSheet(
                selected = RecurringEditScope.ThisEvent,
                palette = palette,
                onDismiss = { pendingDeleteScopeEvent = null },
                onSelected = { selectedScope ->
                    pendingDeleteScopeEvent = null
                    pendingDelete = PendingDelete(event, selectedScope, DeleteSource.Detail)
                },
            )
        }
        pendingShareEvent?.let { event ->
            ModalBottomSheet(
                onDismissRequest = { pendingShareEvent = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = palette.dialogSurface,
                dragHandle = { BottomSheetDragHandle(palette) },
            ) {
                CompactActionSheetContent(
                    title = stringResource(R.string.share_event_title),
                    actions = ShareEventOption.entries.map { option ->
                        CompactActionItem(option.label) {
                            val eventReminders = reminders.filter { it.eventId == event.baseEventId() }
                            pendingShareEvent = null
                            when (option) {
                                ShareEventOption.Text -> shareEventText(context, event, use24HourFormat, palette)
                                ShareEventOption.Ics -> scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { createSingleEventIcsUri(context, event, eventReminders) }
                                    }
                                    result
                                        .onSuccess { uri -> shareEventIcs(context, event, uri, palette) }
                                        .onFailure { showDotCalToast(context, palette, R.string.toast_event_share_failed) }
                                }
                            }
                        }
                    },
                    palette = palette,
                )
            }
        }
        qrShareSession?.let { session ->
            AnimatedVisibility(
                visible = true,
                enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
                exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
                modifier = Modifier.modalOverlayModifier(palette.background),
            ) {
                QrEventShareScreen(
                    eventTitle = session.event.title,
                    eventDateTime = session.event.shareDateTimeLine(context, use24HourFormat),
                    eventMeta = session.event.qrShareMetaLine(),
                    payload = session.payload,
                    sharedWithoutDescription = session.sharedWithoutDescription,
                    palette = palette,
                    onBack = { qrShareSession = null },
                    onShare = { bitmap ->
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    QrEventImageExporter.createShareUri(
                                        context = context,
                                        bitmap = bitmap,
                                        eventId = session.event.baseEventId(),
                                    )
                                }
                            }
                            result
                                .onSuccess { uri -> shareQrEventImage(context, session.event, uri, palette) }
                                .onFailure { showDotCalToast(context, palette, R.string.toast_qr_share_failed) }
                        }
                    },
                )
            }
        }
        AnimatedVisibility(
            visible = showQrScanner && hasCameraHardware,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            QrEventScannerScreen(
                palette = palette,
                hasCameraHardware = hasCameraHardware,
                onBack = { showQrScanner = false },
                onCodeDetected = { rawValue ->
                    when (val decoded = QrEventPayloadCodec.decode(rawValue)) {
                        is QrEventDecodeResult.Success -> {
                            val parsedItems = IcsParser.parse(decoded.icsText)
                            if (parsedItems.isEmpty()) {
                                QrScanOutcome.Rejected(qrRejectInvalid)
                            } else {
                                showQrScanner = false
                                pendingIcsImport = PendingIcsImport(decoded.icsText, parsedItems)
                                QrScanOutcome.Accepted
                            }
                        }
                        QrEventDecodeResult.NotCalendar -> QrScanOutcome.Rejected(qrRejectNotCalendar)
                        QrEventDecodeResult.UnsupportedVersion -> QrScanOutcome.Rejected(qrRejectUnsupported)
                        QrEventDecodeResult.Malformed -> QrScanOutcome.Rejected(qrRejectInvalid)
                    }
                },
            )
        }
        pendingIcsImport?.let { pending ->
            AnimatedVisibility(
                visible = true,
                enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
                exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
                modifier = Modifier.modalOverlayModifier(palette.background),
            ) {
                IcsImportPreviewScreen(
                    items = pending.items,
                    palette = palette,
                    use24HourFormat = use24HourFormat,
                    onBack = { pendingIcsImport = null },
                    onImport = {
                        viewModel.importIcs(pending.icsText) { result ->
                            result.onSuccess { summary ->
                                pendingIcsImport = null
                                showDotCalToast(
                                    context,
                                    palette,
                                    context.currentString(R.string.toast_import_summary, summary.inserted, summary.updated),
                                    Toast.LENGTH_LONG,
                                )
                            }.onFailure {
                                showDotCalToast(context, palette, R.string.toast_import_invalid_ics)
                            }
                        }
                    },
                )
            }
        }
        bulkEventSheet?.let { sheet ->
            when (sheet) {
                BulkEventSheet.Actions -> {
                    ModalBottomSheet(
                        onDismissRequest = { bulkEventSheet = null },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = palette.dialogSurface,
                        dragHandle = { BottomSheetDragHandle(palette) },
                    ) {
                        CompactActionSheetContent(
                            title = stringResource(R.string.bulk_edit_title),
                            actions = listOf(
                                CompactActionItem(stringResource(R.string.bulk_move_to_date)) { bulkEventSheet = BulkEventSheet.MoveDate },
                                CompactActionItem(stringResource(R.string.bulk_copy_to_date)) { bulkEventSheet = BulkEventSheet.CopyDate },
                                CompactActionItem(stringResource(R.string.bulk_shift_by)) { bulkEventSheet = BulkEventSheet.Shift },
                                CompactActionItem(stringResource(R.string.bulk_move_to_calendar)) { bulkEventSheet = BulkEventSheet.Calendar },
                                CompactActionItem(stringResource(R.string.bulk_change_color)) { bulkEventSheet = BulkEventSheet.Color },
                                CompactActionItem(stringResource(R.string.bulk_toggle_ghost)) {
                                    viewModel.bulkToggleGhost(selectedAgendaEventIds) { result ->
                                        showBulkResult(R.plurals.events_updated, selectedAgendaEventIds.size, result)
                                    }
                                },
                                CompactActionItem(stringResource(R.string.bulk_delete_selected)) {
                                    bulkEventSheet = null
                                    pendingBulkDelete = true
                                },
                            ),
                            palette = palette,
                        )
                    }
                }
                BulkEventSheet.Shift -> {
                    ModalBottomSheet(
                        onDismissRequest = { bulkEventSheet = null },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = palette.dialogSurface,
                        dragHandle = { BottomSheetDragHandle(palette) },
                    ) {
                        CompactActionSheetContent(
                            title = stringResource(R.string.bulk_shift_title),
                            actions = listOf(
                                CompactActionItem(stringResource(R.string.bulk_shift_minus_7_days)) {
                                    viewModel.bulkShiftEvents(selectedAgendaEventIds, days = -7, hours = 0) { result ->
                                        showBulkResult(R.plurals.events_shifted, selectedAgendaEventIds.size, result)
                                    }
                                },
                                CompactActionItem(stringResource(R.string.bulk_shift_minus_1_day)) {
                                    viewModel.bulkShiftEvents(selectedAgendaEventIds, days = -1, hours = 0) { result ->
                                        showBulkResult(R.plurals.events_shifted, selectedAgendaEventIds.size, result)
                                    }
                                },
                                CompactActionItem(stringResource(R.string.bulk_shift_plus_1_day)) {
                                    viewModel.bulkShiftEvents(selectedAgendaEventIds, days = 1, hours = 0) { result ->
                                        showBulkResult(R.plurals.events_shifted, selectedAgendaEventIds.size, result)
                                    }
                                },
                                CompactActionItem(stringResource(R.string.bulk_shift_plus_7_days)) {
                                    viewModel.bulkShiftEvents(selectedAgendaEventIds, days = 7, hours = 0) { result ->
                                        showBulkResult(R.plurals.events_shifted, selectedAgendaEventIds.size, result)
                                    }
                                },
                                CompactActionItem(stringResource(R.string.bulk_shift_minus_1_hour)) {
                                    viewModel.bulkShiftEvents(selectedAgendaEventIds, days = 0, hours = -1) { result ->
                                        showBulkResult(R.plurals.events_shifted, selectedAgendaEventIds.size, result)
                                    }
                                },
                                CompactActionItem(stringResource(R.string.bulk_shift_plus_1_hour)) {
                                    viewModel.bulkShiftEvents(selectedAgendaEventIds, days = 0, hours = 1) { result ->
                                        showBulkResult(R.plurals.events_shifted, selectedAgendaEventIds.size, result)
                                    }
                                },
                            ),
                            palette = palette,
                        )
                    }
                }
                BulkEventSheet.Calendar -> {
                    ModalBottomSheet(
                        onDismissRequest = { bulkEventSheet = null },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = palette.dialogSurface,
                        dragHandle = { BottomSheetDragHandle(palette) },
                    ) {
                        CompactActionSheetContent(
                            title = stringResource(R.string.bulk_move_calendar_title),
                            actions = assignableAccounts.map { account ->
                                CompactActionItem(account.displayName.readableCalendarLabel()) {
                                    viewModel.bulkChangeCalendar(selectedAgendaEventIds, account.id) { result ->
                                        showBulkResult(R.plurals.events_moved, selectedAgendaEventIds.size, result)
                                    }
                                }
                            },
                            palette = palette,
                        )
                    }
                }
                BulkEventSheet.Color -> {
                    var availableColors by remember(selectedAgendaEventIds) {
                        mutableStateOf<List<com.dotfield.dotcal.data.provider.ProviderEventColor>>(emptyList())
                    }
                    var colorsLoaded by remember(selectedAgendaEventIds) { mutableStateOf(false) }
                    var providerPalette by remember(selectedAgendaEventIds) { mutableStateOf(true) }
                    LaunchedEffect(selectedAgendaEventIds) {
                        try {
                            val loaded = viewModel.getBulkEventColors(selectedAgendaEventIds)
                            providerPalette = loaded != null
                            availableColors = loaded.orEmpty()
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            availableColors = emptyList()
                        }
                        colorsLoaded = true
                    }
                    ModalBottomSheet(
                        onDismissRequest = { bulkEventSheet = null },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = palette.dialogSurface,
                        dragHandle = { BottomSheetDragHandle(palette) },
                    ) {
                        CompactActionSheetContent(
                            title = stringResource(R.string.bulk_change_color_title),
                            actions = (if (providerPalette) availableColors.map { color ->
                                CompactActionItem(stringResource(R.string.event_provider_color_label, color.hex)) {
                                    viewModel.bulkChangeColor(selectedAgendaEventIds, color.hex) { result ->
                                        showBulkResult(R.plurals.events_recolored, selectedAgendaEventIds.size, result)
                                    }
                                }
                            } else AccentColor.freePresets.map { preset ->
                                CompactActionItem(preset.label) {
                                    viewModel.bulkChangeColor(selectedAgendaEventIds, preset.hex) { result ->
                                        showBulkResult(R.plurals.events_recolored, selectedAgendaEventIds.size, result)
                                    }
                                }
                            }) + CompactActionItem(stringResource(R.string.bulk_use_calendar_color)) {
                                viewModel.bulkChangeColor(selectedAgendaEventIds, null) { result ->
                                    showBulkResult(R.plurals.events_recolored, selectedAgendaEventIds.size, result)
                                }
                            },
                            palette = palette,
                        )
                        if (!colorsLoaded) {
                            CircularProgressIndicator(modifier = Modifier.padding(20.dp), color = palette.accent)
                        } else if (providerPalette && availableColors.isEmpty()) {
                            Text(stringResource(R.string.event_provider_colors_unavailable), modifier = Modifier.padding(20.dp), color = palette.secondaryText)
                        }
                    }
                }
                BulkEventSheet.MoveDate -> {
                    DateTimeChoiceSheet(
                        title = stringResource(R.string.bulk_move_to_date_title),
                        selectedDate = selectedDate,
                        selectedTime = LocalTime.of(9, 0),
                        minDate = null,
                        includeTime = false,
                        palette = palette,
                        onDismiss = { bulkEventSheet = null },
                        onSelected = { pickedDate, _ ->
                            viewModel.bulkMoveToDate(selectedAgendaEventIds, pickedDate) { result ->
                                showBulkResult(R.plurals.events_moved, selectedAgendaEventIds.size, result)
                            }
                        },
                    )
                }
                BulkEventSheet.CopyDate -> {
                    DateTimeChoiceSheet(
                        title = stringResource(R.string.bulk_copy_to_date_title),
                        selectedDate = selectedDate,
                        selectedTime = LocalTime.of(9, 0),
                        minDate = null,
                        includeTime = false,
                        palette = palette,
                        onDismiss = { bulkEventSheet = null },
                        onSelected = { pickedDate, _ ->
                            viewModel.bulkCopyToDate(selectedAgendaEventIds, pickedDate) { result ->
                                showBulkResult(R.plurals.events_copied, selectedAgendaEventIds.size, result)
                            }
                        },
                    )
                }
            }
        }
        pendingCountdownLimitEvent?.let { (event, activeEventId) ->
            ModalBottomSheet(
                onDismissRequest = { pendingCountdownLimitEvent = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = palette.dialogSurface,
                dragHandle = { BottomSheetDragHandle(palette) },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.dialogSurface)
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 28.dp),
                ) {
                    Text(
                        pluralStringResource(R.plurals.countdown_active, 1, 1),
                        color = palette.primaryText,
                        fontFamily = LocalHeadingFont.current,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.countdown_limit_body),
                        color = palette.secondaryText,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = {
                            pendingCountdownLimitEvent = null
                            showPaywall = true
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                    ) {
                        Text(stringResource(R.string.countdown_unlock_unlimited), fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.countdown_swap_to_this),
                        color = palette.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                pendingCountdownLimitEvent = null
                                viewModel.swapCountdownPin(activeEventId, event) {
                                    showDotCalToast(context, palette, R.string.countdown_swapped)
                                }
                            }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
        pendingCopyToDateEvent?.let { event ->
            DateTimeChoiceSheet(
                title = stringResource(R.string.bulk_copy_to_date_title),
                selectedDate = event.localDate(),
                selectedTime = event.startLocalTime(),
                minDate = null,
                includeTime = false,
                palette = palette,
                onDismiss = { pendingCopyToDateEvent = null },
                onSelected = { pickedDate, _ -> openDuplicateEditor(event, pickedDate) },
            )
        }
        AnimatedVisibility(
            visible = taskDetail != null,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            lastTaskDetail?.let { task ->
                TaskDetailScreen(
                    task = task,
                    reminder = reminders.firstOrNull { it.eventId == task.baseEventId() },
                    palette = palette,
                    isPro = isPro,
                    isPrivate = task.baseEventId() in privateVaultIds,
                    onBack = { taskDetail = null },
                    onEdit = {
                        editingTask = task
                        taskTemplatePrefill = null
                        showTaskEditor = true
                    },
                    onTimeBlock = { blockFromTask(task) },
                    onFindTime = { openFindTimeFor(task) },
                    onMoveToPrivate = {
                        if (!isPro) {
                            showPaywall = true
                        } else {
                            viewModel.moveToPrivateVault(task) {
                                taskDetail = null
                                showDotCalToast(context, palette, R.string.toast_moved_to_vault)
                            }
                        }
                    },
                    onRestoreFromPrivate = {
                        viewModel.restoreFromPrivateVault(task.baseEventId()) {
                            showDotCalToast(context, palette, R.string.toast_restored_from_vault)
                        }
                    },
                    onComplete = {
                        if (task.isCompleted == 1) {
                            viewModel.reopenTask(task)
                        } else {
                            viewModel.completeTask(task) { recordReviewAction() }
                            DotCalGlyphBridge.taskCompleted(context, task.baseEventId())
                        }
                        taskDetail = null
                    },
                    onDelete = {
                        pendingTaskDelete = task
                    },
                )
            }
        }
        if (showTaskEditor) {
            TaskEditorSheet(
                task = editingTask,
                initialReminder = editingTask?.let { task -> reminders.firstOrNull { it.eventId == task.baseEventId() } },
                palette = palette,
                isPro = isPro,
                onRequestPro = { showPaywall = true },
                templatePrefill = taskTemplatePrefill,
                onSaveTemplate = { template -> viewModel.saveTemplate(template) },
                onDismiss = {
                    editingTask = null
                    taskTemplatePrefill = null
                    showTaskEditor = false
                },
                onSave = { data ->
                    val isNewTask = editingTask == null
                    viewModel.saveTask(editingTask, data) {
                        if (isNewTask) recordReviewAction(createdItem = true)
                        editingTask = null
                        taskTemplatePrefill = null
                        showTaskEditor = false
                    }
                },
                onDelete = editingTask?.let { task ->
                    {
                        pendingTaskDelete = task
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = addSheet,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            EventEditorScreen(
                event = editingEvent,
                loadProviderColors = viewModel::getProviderEventColors,
                saveFailed = viewModel.eventSaveFailed.collectAsStateWithLifecycle().value,
                onClearSaveFailure = viewModel::clearEventSaveFailure,
                editorSessionKey = editorSessionKey,
                selectedDate = addEditorDateOverride ?: selectedDate,
                selectedTime = addStartTime,
                initialReminderMinutes = if (editingEvent == null) {
                    duplicateDraftPrefill?.reminderMinutes ?: defaultReminderMinutes
                } else {
                    reminders.firstOrNull { it.eventId == editingEvent?.baseEventId() }?.minutesBefore
                },
                initialReminderMinutesList = if (editingEvent == null) {
                    duplicateDraftPrefill?.reminderMinutesList
                } else {
                    reminders.filter { it.eventId == editingEvent?.baseEventId() }
                        .map { it.minutesBefore }
                        .takeIf { it.isNotEmpty() }
                },
                defaultEventDurationMinutes = defaultEventDurationMinutes,
                accounts = assignableAccounts,
                defaultEventAccountId = defaultEventAccountId,
                lastSelectedAccountId = lastSelectedEventAccountId,
                palette = palette,
                isPro = isPro,
                conflictWarnings = conflictWarnings,
                use24HourFormat = use24HourFormat,
                initialFileAttachments = editingEvent?.baseEventId()?.let { eventFileAttachments[it] }.orEmpty(),
                onConflictRangeChanged = viewModel::refreshConflictWarnings,
                onImportFileAttachment = viewModel::importEventFileAttachment,
                onDiscardFileAttachment = viewModel::discardEventFileAttachment,
                onOpenFileAttachment = { attachment ->
                    openEventFileAttachment(context, attachment, palette)
                },
                prefill = quickAddPrefill,
                draftPrefill = duplicateDraftPrefill,
                templatePrefill = templatePrefill,
                onSaveTemplate = { template -> viewModel.saveTemplate(template) },
                onRequestPro = { showPaywall = true },
                onDismiss = {
                    editingEvent = null
                    addEditorDateOverride = null
                    quickAddPrefill = null
                    duplicateDraftPrefill = null
                    templatePrefill = null
                    viewModel.clearConflictWarnings()
                    addSheet = false
                },
                onSave = { data, scope ->
                    val shouldReturnToDetail = detailEvent != null && editingEvent != null
                    val isNewEvent = editingEvent == null
                    val finishSave: (String?) -> Unit = { savedEventId ->
                        if (isNewEvent && savedEventId != null) recordReviewAction(createdItem = true)
                        viewModel.selectDate(data.date)
                        editingEvent = null
                        addEditorDateOverride = null
                        quickAddPrefill = null
                        duplicateDraftPrefill = null
                        templatePrefill = null
                        viewModel.clearConflictWarnings()
                        addSheet = false
                        if (shouldReturnToDetail && savedEventId != null) viewModel.openEventDetailById(savedEventId)
                    }
                    val current = editingEvent
                    if (current != null && scope == RecurringEditScope.WholeSeries) {
                        viewModel.previewLinkedEventKitMove(current, data) { linkedPreview ->
                            if (linkedPreview == null) {
                                viewModel.saveEvent(current, data, scope, finishSave)
                            } else {
                                pendingLinkedKitMove = PendingLinkedKitMove(linkedPreview, data, shouldReturnToDetail)
                            }
                        }
                    } else {
                        viewModel.saveEvent(current, data, scope, finishSave)
                    }
                },
                onDelete = editingEvent?.let { eventToDelete ->
                    { scope ->
                        pendingDelete = PendingDelete(eventToDelete, scope, DeleteSource.Editor)
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = showPaywall,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            PaywallScreen(
                viewModel = viewModel,
                palette = palette,
                onDismiss = { showPaywall = false },
            )
        }
        AnimatedVisibility(
            visible = showDateCalculator,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            DateCalculatorScreen(
                palette = palette,
                onBack = { showDateCalculator = false },
            )
        }
        AnimatedVisibility(
            visible = showTimeInsights,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            TimeInsightsScreen(
                palette = palette,
                events = events,
                accounts = accounts,
                deadTimeState = deadTimeState,
                freeTimeStartHour = minOf(freeTimeStartHour, freeTimeEndHour - 1),
                freeTimeEndHour = maxOf(freeTimeEndHour, freeTimeStartHour + 1),
                use24HourFormat = use24HourFormat,
                onBack = { showTimeInsights = false },
                onRefreshDeadTime = viewModel::refreshDeadTime,
                onFreeTimeBoundsChange = { startHour, endHour ->
                    scope.launch {
                        context.calendarPreferencesDataStore.edit { preferences ->
                            preferences[CalendarPreferences.KEY_FREE_TIME_START_HOUR] = startHour
                            preferences[CalendarPreferences.KEY_FREE_TIME_END_HOUR] = endHour
                        }
                    }
                },
                onUseFreeSlot = { slot ->
                    showTimeInsights = false
                    openQuickAddResult(
                        QuickAddResult(
                            title = "",
                            date = slot.date,
                            endDate = slot.date,
                            startTime = slot.start,
                            endTime = slot.end,
                            isAllDay = false,
                            rrule = null,
                        ),
                    )
                },
                onShareFreeDay = { date ->
                    showTimeInsights = false
                    availabilityInitialDate = date
                    availabilityInitialEndDate = date
                    viewModel.clearAvailability()
                    showAvailability = true
                },
            )
        }
        AnimatedVisibility(
            visible = showAvailability,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            AvailabilityScreen(
                palette = palette,
                initialDate = availabilityInitialDate,
                initialEndDate = availabilityInitialEndDate,
                weekStart = weekStartDay,
                use24HourFormat = use24HourFormat,
                preferredStartHour = freeTimeStartHour,
                preferredEndHour = freeTimeEndHour,
                state = availabilityState,
                onBack = {
                    showAvailability = false
                    findTimeTarget = null
                    viewModel.clearAvailability()
                },
                onRefresh = { request -> viewModel.refreshAvailability(request, use24HourFormat) },
                findTimeTarget = findTimeTarget,
                onApplyTargetSlot = { slot, request ->
                    val target = findTimeTarget
                    if (target == null) {
                        Unit
                    } else {
                        viewModel.applyFindTimeForThis(target, slot, request) { result ->
                            result.onSuccess { summary ->
                                showAvailability = false
                                findTimeTarget = null
                                viewModel.clearAvailability()
                                scope.launch {
                                    val dismissJob = launch {
                                        delay(BULK_UNDO_SNACKBAR_MILLIS)
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                    }
                                    val snackbarResult = snackbarHostState.showSnackbar(
                                        message = resources.getString(
                                            if (target.isTask == 1) {
                                                R.string.find_time_block_created
                                            } else {
                                                R.string.find_time_moved
                                            },
                                        ),
                                        actionLabel = undoActionLabel,
                                    )
                                    dismissJob.cancel()
                                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                                        viewModel.undoFindTimeForThis(summary.undoToken) { undone ->
                                            showDotCalToast(
                                                context,
                                                palette,
                                                if (undone) {
                                                    R.string.toast_change_undone
                                                } else {
                                                    R.string.find_time_move_failed
                                                },
                                            )
                                        }
                                    }
                                }
                            }.onFailure {
                                showDotCalToast(
                                    context,
                                    palette,
                                    if (target.isTask == 1) {
                                        R.string.find_time_block_failed
                                    } else {
                                        R.string.find_time_move_failed
                                    },
                                )
                            }
                        }
                    }
                },
                onUseFreeSlot = { slot ->
                    showAvailability = false
                    findTimeTarget = null
                    openQuickAddResult(
                        QuickAddResult(
                            title = "",
                            date = slot.date,
                            endDate = slot.date,
                            startTime = slot.start,
                            endTime = slot.end,
                            isAllDay = false,
                            rrule = null,
                        ),
                    )
                },
                onCopy = { text ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("DotCal availability", text))
                    showDotCalToast(context, palette, R.string.availability_copied)
                },
                onShare = { text -> shareAvailabilityText(context, text) },
            )
        }
        AnimatedVisibility(
            visible = showQuickAdd,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            QuickAddScreen(
                palette = palette,
                onBack = { showQuickAdd = false },
                onContinue = { result -> openQuickAddResult(result) },
                eventCandidates = (events + agendaEvents + tasks).distinctBy { it.baseEventId() },
                resolvedCommandCandidates = quickAddResolvedCandidates,
                commandContextEvent = quickAddCommandContextEvent
                    ?: (events + agendaEvents + tasks).firstOrNull {
                        it.baseEventId() == storedQuickAddContextEventId
                    },
                onCommandDetected = ::resolveQuickAddCommand,
                onCommand = ::applyQuickAddCommand,
            )
        }
        if (showQuickShiftAdd) {
            val shiftTypes by viewModel.shiftTypes.collectAsStateWithLifecycle()
            QuickShiftAddSheet(
                palette = palette,
                shiftTypes = shiftTypes,
                accounts = assignableAccounts,
                initialDate = selectedDate,
                initialShiftTypeId = lastShiftTypeId,
                initialAccountId = lastShiftAccountId,
                onDismiss = { showQuickShiftAdd = false },
                onManageTypes = {
                    viewModel.refreshShiftPatterns()
                    showShiftPatterns = true
                },
                onAddShift = { shiftTypeId, date, accountId ->
                    viewModel.addShiftOnDate(shiftTypeId, date, accountId) { added ->
                        if (added) {
                            scope.launch {
                                context.calendarPreferencesDataStore.edit { preferences ->
                                    preferences[CalendarPreferences.KEY_LAST_SHIFT_TYPE_ID] = shiftTypeId
                                    accountId?.let { preferences[CalendarPreferences.KEY_LAST_SHIFT_ACCOUNT_ID] = it }
                                        ?: preferences.remove(CalendarPreferences.KEY_LAST_SHIFT_ACCOUNT_ID)
                                }
                            }
                            viewModel.selectDate(date)
                            showQuickShiftAdd = false
                            showDotCalToast(context, palette, R.string.shift_quick_added)
                        } else {
                            showDotCalToast(context, palette, R.string.shift_none_added)
                        }
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = showTemplates,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            val templateItems by viewModel.templates.collectAsStateWithLifecycle()
            TemplatesScreen(
                palette = palette,
                templates = templateItems,
                onBack = { showTemplates = false },
                onUse = { template -> useTemplate(template) },
                onDelete = { id -> viewModel.deleteTemplate(id) },
                onLinkedKits = {
                    showTemplates = false
                    showLinkedEventKits = true
                },
            )
        }
        AnimatedVisibility(
            visible = showLinkedEventKits,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            LinkedEventKitScreen(
                palette = palette,
                use24HourFormat = use24HourFormat,
                onBack = { showLinkedEventKits = false },
                onApply = { preview ->
                    viewModel.applyLinkedEventKit(preview) { result ->
                        result.onSuccess { token ->
                            showLinkedEventKits = false
                            scope.launch {
                                val snackbarResult = withDismissTimeout(
                                    timeoutMillis = BULK_UNDO_SNACKBAR_MILLIS,
                                    show = {
                                        snackbarHostState.showSnackbar(
                                            message = resources.getString(R.string.linked_kits_created),
                                            actionLabel = undoActionLabel,
                                            duration = SnackbarDuration.Indefinite,
                                        )
                                    },
                                    dismiss = { snackbarHostState.currentSnackbarData?.dismiss() },
                                )
                                if (snackbarResult == SnackbarResult.ActionPerformed) {
                                    viewModel.undoLinkedEventKit(token) { undone ->
                                        showDotCalToast(
                                            context,
                                            palette,
                                            if (undone) R.string.toast_change_undone else R.string.linked_kits_undo_blocked,
                                        )
                                    }
                                }
                            }
                        }.onFailure {
                            showDotCalToast(context, palette, R.string.linked_kits_failed)
                        }
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = showFocusProfiles,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            val focusProfileItems by viewModel.focusProfiles.collectAsStateWithLifecycle()
            FocusProfilesScreen(
                palette = palette,
                profiles = focusProfileItems,
                totalCalendars = accounts.size,
                onBack = { showFocusProfiles = false },
                onApply = { id ->
                    viewModel.applyFocusProfile(id) {
                        showDotCalToast(context, palette, R.string.calendar_set_applied)
                    }
                },
                onSaveCurrent = { name ->
                    val visibleIds = accounts.filter { it.isVisible == 1 }.map { it.id }.toSet()
                    viewModel.saveFocusProfile(
                        FocusProfile(
                            id = FocusProfile.newId(),
                            name = name,
                            accountIds = visibleIds,
                            createdAtMs = System.currentTimeMillis(),
                        ),
                    )
                    showDotCalToast(context, palette, R.string.calendar_set_saved)
                },
                onDelete = { id -> viewModel.deleteFocusProfile(id) },
            )
        }
        AnimatedVisibility(
            visible = showShiftPatterns,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            val shiftTypes by viewModel.shiftTypes.collectAsStateWithLifecycle()
            val shiftPatterns by viewModel.shiftPatterns.collectAsStateWithLifecycle()
            ShiftPatternsScreen(
                palette = palette,
                shiftTypes = shiftTypes,
                patterns = shiftPatterns,
                accounts = assignableAccounts,
                onBack = { showShiftPatterns = false },
                onSaveType = { type -> viewModel.saveShiftType(type) },
                onDeleteType = { id -> viewModel.deleteShiftType(id) },
                onSavePattern = { pattern -> viewModel.saveShiftPattern(pattern) },
                onDeletePattern = { id, removeGenerated ->
                    viewModel.deleteShiftPattern(id, removeGenerated) {
                        showDotCalToast(context, palette, R.string.shift_pattern_deleted)
                    }
                },
                onPreviewGenerate = { patternId, rangeStart, rangeEnd, accountId, onReady ->
                    viewModel.previewShiftPattern(patternId, rangeStart, rangeEnd, accountId, onReady)
                },
                onGenerate = { preview ->
                    viewModel.applyShiftPattern(preview) { result ->
                        val message = resources.getString(
                            R.string.shift_apply_summary,
                            result.createdCount,
                            result.updatedCount,
                            result.skippedCount,
                            result.removedCount,
                        )
                        val undoToken = result.undoToken
                        if (undoToken == null) {
                            showDotCalToast(context, palette, message, duration = Toast.LENGTH_LONG)
                        } else {
                            scope.launch {
                                val dismissJob = launch {
                                    delay(BULK_UNDO_SNACKBAR_MILLIS)
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                }
                                val snackbarResult = snackbarHostState.showSnackbar(
                                    message = message,
                                    actionLabel = undoActionLabel,
                                )
                                dismissJob.cancel()
                                if (snackbarResult == SnackbarResult.ActionPerformed) {
                                    viewModel.undoBulkEdit(undoToken) {
                                        showDotCalToast(context, palette, R.string.toast_change_undone)
                                    }
                                }
                            }
                        }
                    }
                },
                onPreviewCancel = { patternId, rangeStart, rangeEnd, onReady ->
                    viewModel.previewShiftCancellation(patternId, rangeStart, rangeEnd, onReady)
                },
                onCancelShifts = { preview ->
                    viewModel.applyShiftCancellation(preview) { result ->
                        val message = resources.getString(
                            R.string.shift_cancel_summary,
                            result.removedCount,
                            result.skippedCount,
                        )
                        val undoToken = result.undoToken
                        if (undoToken == null) {
                            showDotCalToast(context, palette, message, duration = Toast.LENGTH_LONG)
                        } else {
                            scope.launch {
                                val dismissJob = launch {
                                    delay(BULK_UNDO_SNACKBAR_MILLIS)
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                }
                                val snackbarResult = snackbarHostState.showSnackbar(
                                    message = message,
                                    actionLabel = undoActionLabel,
                                )
                                dismissJob.cancel()
                                if (snackbarResult == SnackbarResult.ActionPerformed) {
                                    viewModel.undoBulkEdit(undoToken) {
                                        showDotCalToast(context, palette, R.string.toast_change_undone)
                                    }
                                }
                            }
                        }
                    }
                },
                onSharePlan = { pattern, rangeStart, rangeEnd, format ->
                    viewModel.buildShiftPlanShareEvents(pattern.id, rangeStart, rangeEnd) { planEvents ->
                        if (planEvents.isEmpty()) {
                            showDotCalToast(context, palette, R.string.shift_share_no_shifts)
                            return@buildShiftPlanShareEvents
                        }
                        if (format == ShiftPlanShareFormat.Qr && planEvents.size > SHIFT_PLAN_QR_EVENT_LIMIT) {
                            showDotCalToast(context, palette, R.string.shift_share_qr_too_many, SHIFT_PLAN_QR_EVENT_LIMIT)
                            return@buildShiftPlanShareEvents
                        }
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    when (format) {
                                        ShiftPlanShareFormat.Image -> ShiftPlanShareExporter.createImageUri(context, pattern.name, planEvents, palette.accent.toArgb(), palette.isDark)
                                        ShiftPlanShareFormat.Pdf -> ShiftPlanShareExporter.createPdfUri(context, pattern.name, planEvents, palette.accent.toArgb(), palette.isDark)
                                        ShiftPlanShareFormat.Ics -> ShiftPlanShareExporter.createIcsUri(context, pattern.name, planEvents)
                                        ShiftPlanShareFormat.Qr -> ShiftPlanShareExporter.createQrImageUri(context, pattern.name, planEvents, palette.accent.toArgb(), palette.isDark)
                                    }
                                }
                            }
                            result
                                .onSuccess { uri -> shareShiftPlan(context, pattern.name, uri, format, palette) }
                                .onFailure { showDotCalToast(context, palette, R.string.shift_share_failed) }
                        }
                    }
                },
            )
        }
        if (showBulkTemplatePicker) {
            val templateItems by viewModel.templates.collectAsStateWithLifecycle()
            BulkTemplatePickerSheet(
                palette = palette,
                templates = templateItems.filterNot { it.isTask },
                onDismiss = { showBulkTemplatePicker = false },
                onTemplateSelected = { template ->
                    val dates = selectedBulkDates.toList()
                    viewModel.applyTemplateToDates(template.id, dates, template.accountId ?: assignableAccounts.firstOrNull()?.id) { count ->
                        showDotCalToastPlural(context, palette, R.plurals.events_added, count)
                        selectedBulkDates = emptySet()
                        showBulkTemplatePicker = false
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = showRecentlyDeleted,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            val deletedItems by viewModel.recentlyDeleted.collectAsStateWithLifecycle()
            RecentlyDeletedScreen(
                palette = palette,
                items = deletedItems,
                onBack = { showRecentlyDeleted = false },
                onRestore = { id -> viewModel.restoreDeleted(id) },
                onPurge = { id -> viewModel.purgeDeleted(id) },
                onEmptyAll = { viewModel.emptyRecentlyDeleted() },
            )
        }
        AnimatedVisibility(
            visible = showSearch,
            enter = slideInHorizontally(animationSpec = tween(220, easing = FastOutSlowInEasing), initialOffsetX = { it }),
            exit = slideOutHorizontally(animationSpec = tween(200, easing = FastOutSlowInEasing), targetOffsetX = { it }),
            modifier = Modifier.modalOverlayModifier(palette.background),
        ) {
            val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
            val smartViews by viewModel.smartViews.collectAsStateWithLifecycle()
            val searchAccounts by viewModel.assignableAccounts.collectAsStateWithLifecycle()
            SearchScreen(
                palette = palette,
                results = searchResults,
                accounts = searchAccounts,
                smartViews = smartViews,
                weekStart = weekStartDay,
                isPro = isPro,
                onQueryChange = viewModel::search,
                onRefreshViews = viewModel::refreshSmartViews,
                onSaveView = { view ->
                    viewModel.saveSmartView(view) { saved ->
                        if (!saved) showDotCalToast(context, palette, R.string.smart_view_save_failed)
                    }
                },
                onDeleteView = { id ->
                    viewModel.deleteSmartView(id) { deleted ->
                        if (!deleted) showDotCalToast(context, palette, R.string.smart_view_delete_failed)
                    }
                },
                onRequestPro = { showPaywall = true },
                onOpenEvent = { event ->
                    DotCalGlyphBridge.eventOpened(context, event.baseEventId())
                    showSearch = false
                    viewModel.clearSearch()
                    viewModel.openEventDetail(event)
                },
                onOpenTask = { task ->
                    DotCalGlyphBridge.eventOpened(context, task.baseEventId())
                    showSearch = false
                    viewModel.clearSearch()
                    taskDetail = task
                },
                onBack = {
                    showSearch = false
                    viewModel.clearSearch()
                },
            )
        }
        if (showJumpToDatePicker) {
            JumpToDateSheet(
                selectedDate = selectedDate,
                weekStart = weekStartDay,
                palette = palette,
                onDismiss = { showJumpToDatePicker = false },
                onSelected = ::jumpToDate,
            )
        }
        pendingDragScope?.let { change ->
            ApplyScopeChoiceSheet(
                selected = RecurringEditScope.ThisEvent,
                palette = palette,
                onDismiss = { pendingDragScope = null },
                onSelected = { selectedScope ->
                    pendingDragScope = null
                    checkEventDrag(PendingEventDrag(change, selectedScope))
                },
            )
        }
        pendingDragConflict?.let { (request, conflictCount) ->
            DragConflictDialog(
                conflictCount = conflictCount,
                palette = palette,
                onDismiss = { pendingDragConflict = null },
                onConfirm = {
                    pendingDragConflict = null
                    commitEventDrag(request)
                },
            )
        }
        if (pendingBulkDelete) {
            ConfirmDeleteDialog(
                title = stringResource(R.string.bulk_delete_confirm_title),
                confirmLabel = stringResource(R.string.bulk_delete_selected),
                palette = palette,
                onDismiss = { pendingBulkDelete = false },
                onConfirm = {
                    val count = selectedAgendaEventIds.size
                    pendingBulkDelete = false
                    viewModel.bulkDeleteEvents(selectedAgendaEventIds) { result ->
                        showBulkResult(R.plurals.events_deleted, count, result)
                    }
                },
            )
        }
        pendingLinkedKitMove?.let { request ->
            AlertDialog(
                onDismissRequest = { pendingLinkedKitMove = null },
                title = { Text(stringResource(R.string.linked_kits_move_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.linked_kits_move_body, request.preview.changedEvents.size))
                        request.preview.changedEvents.forEach { event ->
                            val start = Instant.ofEpochMilli(event.startTimeMs).atZone(ZoneId.systemDefault())
                            Text(
                                "${event.title}\n${start.toLocalDate().format(editorDateFormatter)} · ${start.toLocalTime().format(if (use24HourFormat) timeFormatter else editorTimeFormatter)}",
                                color = palette.secondaryText,
                                fontFamily = mono,
                                fontSize = 12.sp,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingLinkedKitMove = null
                        viewModel.applyLinkedEventKitMove(request.preview, request.data) { result ->
                            result.onSuccess { token ->
                                val anchorId = request.preview.replacementEvents.single { it.isTask == 0 }.id
                                viewModel.selectDate(request.data.date)
                                editingEvent = null
                                addEditorDateOverride = null
                                quickAddPrefill = null
                                duplicateDraftPrefill = null
                                templatePrefill = null
                                viewModel.clearConflictWarnings()
                                addSheet = false
                                if (request.returnToDetail) viewModel.openEventDetailById(anchorId)
                                scope.launch {
                                    val snackbarResult = snackbarHostState.showSnackbar(
                                        message = resources.getString(R.string.linked_kits_moved),
                                        actionLabel = undoActionLabel,
                                    )
                                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                                        viewModel.undoLinkedEventKitMove(token) { undone ->
                                            showDotCalToast(
                                                context, palette,
                                                if (undone) R.string.toast_change_undone else R.string.linked_kits_undo_blocked,
                                            )
                                        }
                                    }
                                }
                            }.onFailure { showDotCalToast(context, palette, R.string.linked_kits_failed) }
                        }
                    }) { Text(stringResource(R.string.linked_kits_move_confirm)) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingLinkedKitMove = null }) { Text(stringResource(R.string.action_cancel)) }
                },
            )
        }
        pendingDelete?.let { request ->
            ConfirmDeleteDialog(
                deleteSeries = request.scope == RecurringEditScope.WholeSeries && !request.event.rrule.isNullOrBlank(),
                palette = palette,
                onDismiss = { pendingDelete = null },
                onConfirm = {
                    viewModel.deleteEvent(request.event, request.scope)
                    when (request.source) {
                        DeleteSource.Editor -> {
                            editingEvent = null
                            addEditorDateOverride = null
                            addSheet = false
                        }
                        DeleteSource.Detail -> viewModel.closeEventDetail()
                    }
                    pendingDelete = null
                },
            )
        }
        pendingTaskDelete?.let { task ->
            ConfirmDeleteDialog(
                title = stringResource(
                    if (!task.rrule.isNullOrBlank()) {
                        R.string.task_delete_series_title
                    } else {
                        R.string.task_delete_title
                    },
                ),
                confirmLabel = stringResource(
                    if (!task.rrule.isNullOrBlank()) {
                        R.string.task_delete_series_confirm
                    } else {
                        R.string.task_delete_confirm
                    },
                ),
                palette = palette,
                onDismiss = { pendingTaskDelete = null },
                onConfirm = {
                    viewModel.deleteTask(task)
                    taskDetail = null
                    editingTask = null
                    showTaskEditor = false
                    pendingTaskDelete = null
                },
            )
        }
        if (isAppLocked) {
            AppLockScreen(
                palette = palette,
                canUseDeviceLock = keyguardManager.isKeyguardSecure,
                onUnlockWithPin = { pin, onResult ->
                    viewModel.verifyAppLockPin(pin) { ok ->
                        if (ok) appUnlocked = true
                        onResult(ok)
                    }
                },
                onDeviceUnlock = requestDeviceUnlock,
            )
        }
        if (updateAvailable) {
            UpdateAvailableDialog(
                palette = palette,
                onUpdate = {
                    updateAvailable = false
                    startFlexibleUpdate()
                },
                onDismiss = { updateAvailable = false },
            )
        }
        if (updateDownloaded) {
            UpdateReadyDialog(
                palette = palette,
                onRestart = {
                    updateDownloaded = false
                    appUpdateManager.completeUpdate()
                },
                onDismiss = { updateDownloaded = false },
            )
        }
        BackHandler(enabled = addSheet) {
            editingEvent = null
            addEditorDateOverride = null
            addSheet = false
        }
    }
    }

    if (showSheet) {
        EventListSheet(
            selectedDate = selectedDate,
            events = events.filter { it.localDate() == selectedDate },
            palette = palette,
            onDismiss = { showSheet = false },
            onAdd = {
                showSheet = false
                openAddEditor()
            },
            onAddShift = {
                showSheet = false
                if (isPro) {
                    viewModel.refreshShiftPatterns()
                    showQuickShiftAdd = true
                } else {
                    showPaywall = true
                }
            },
            showAddShiftProBadge = !isPro,
            onEdit = {
                showSheet = false
                viewModel.openEventDetail(it)
            },
        )
    }

}

private enum class ShareEventOption(@StringRes val labelRes: Int) {
    Text(R.string.share_event_as_text),
    Ics(R.string.share_event_as_ics),
    ;

    val label: String
        @Composable get() = stringResource(labelRes)
}

private fun shareEventText(
    context: Context,
    event: CalendarEvent,
    use24HourFormat: Boolean,
    palette: DotCalPalette,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, event.title)
        putExtra(Intent.EXTRA_TEXT, event.shareText(context, use24HourFormat))
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_event_title)))
    }.onFailure {
        showDotCalToast(context, palette, R.string.share_no_target)
    }
}

private fun shareEventIcs(
    context: Context,
    event: CalendarEvent,
    uri: Uri,
    palette: DotCalPalette,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/calendar"
        putExtra(Intent.EXTRA_SUBJECT, event.title)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_event_title)))
    }.onFailure {
        showDotCalToast(context, palette, R.string.share_no_target)
    }
}

private fun shareCountdownImage(
    context: Context,
    event: CalendarEvent,
    uri: Uri,
    palette: DotCalPalette,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_SUBJECT, event.title)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_countdown_chooser)))
    }.onFailure {
        showDotCalToast(context, palette, R.string.share_no_target)
    }
}

private fun shareQrEventImage(
    context: Context,
    event: CalendarEvent,
    uri: Uri,
    palette: DotCalPalette,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_SUBJECT, event.title)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_event_qr_chooser)))
    }.onFailure {
        showDotCalToast(context, palette, R.string.share_no_target)
    }
}

private fun shareShiftPlan(
    context: Context,
    planTitle: String,
    uri: Uri,
    format: ShiftPlanShareFormat,
    palette: DotCalPalette,
) {
    val mimeType = when (format) {
        ShiftPlanShareFormat.Image,
        ShiftPlanShareFormat.Qr -> "image/png"
        ShiftPlanShareFormat.Pdf -> "application/pdf"
        ShiftPlanShareFormat.Ics -> "text/calendar"
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_SUBJECT, planTitle)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.shift_share_chooser)))
    }.onFailure {
        showDotCalToast(context, palette, R.string.share_no_target)
    }
}

private fun openEventFileAttachment(context: Context, attachment: EventFileAttachment, palette: DotCalPalette) {
    val file = File(attachment.localPath)
    if (!file.exists()) {
        showDotCalToast(context, palette, R.string.toast_file_attachment_missing)
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, attachment.mimeType.ifBlank { "application/pdf" })
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, attachment.displayName))
    } catch (_: ActivityNotFoundException) {
        showDotCalToast(context, palette, R.string.toast_file_attachment_no_app)
    }
}

private fun createSingleEventIcsUri(
    context: Context,
    event: CalendarEvent,
    reminders: List<EventReminder>,
): Uri {
    val shareDir = File(context.cacheDir, "shared_events").apply { mkdirs() }
    val file = File(shareDir, "${event.title.safeShareFilename()}-${event.baseEventId().safeShareFilename()}.ics")
    val remindersById = mapOf(event.id to reminders, event.baseEventId() to reminders)
    file.writeText(IcsExporter.export(listOf(event), remindersById), Charsets.UTF_8)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun CalendarEvent.shareText(context: Context, use24HourFormat: Boolean): String {
    val lines = mutableListOf(title)
    lines += context.getString(R.string.share_field_date, shareDateTimeLine(context, use24HourFormat))
    if (location.isNotBlank()) lines += context.getString(R.string.share_field_location, location)
    if (description.isNotBlank()) lines += context.getString(R.string.share_field_notes, description)
    return lines.joinToString("\n")
}

private fun shareAvailabilityText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_availability_chooser)))
    }
}

private fun shareCalendarView(context: Context, uri: Uri, palette: DotCalPalette) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_view_chooser))) }
        .onFailure { showDotCalToast(context, palette, R.string.share_no_target) }
}

private fun CalendarEvent.shareDateTimeLine(context: Context, use24HourFormat: Boolean): String {
    val start = Instant.ofEpochMilli(startTimeMs).atZone(ZoneId.systemDefault())
    val end = Instant.ofEpochMilli(endTimeMs).atZone(ZoneId.systemDefault())
    val dateFormatter = localizedFormatter("EEE, d MMM yyyy")
    if (isAllDay == 1) {
        val startDate = start.toLocalDate()
        val endDate = end.minusNanos(1).toLocalDate()
        return if (startDate == endDate) {
            context.getString(R.string.share_date_all_day, startDate.format(dateFormatter))
        } else {
            context.getString(R.string.share_date_all_day_span, startDate.format(dateFormatter), endDate.format(dateFormatter))
        }
    }
    val timeFormatter = localizedFormatter(if (use24HourFormat) "HH:mm" else "h:mm a")
    val startText = "${start.toLocalDate().format(dateFormatter)} ${start.toLocalTime().format(timeFormatter)}"
    val endText = if (start.toLocalDate() == end.toLocalDate()) {
        end.toLocalTime().format(timeFormatter)
    } else {
        "${end.toLocalDate().format(dateFormatter)} ${end.toLocalTime().format(timeFormatter)}"
    }
    return "$startText - $endText"
}

private fun CalendarEvent.qrShareMetaLine(): String =
    location.takeIf { it.isNotBlank() }.orEmpty()

private fun String.safeShareFilename(): String {
    val cleaned = lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(48)
    return cleaned.ifBlank { "event" }
}
