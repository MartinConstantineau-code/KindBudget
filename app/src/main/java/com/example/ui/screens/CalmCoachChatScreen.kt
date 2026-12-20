package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.material.icons.rounded.MoreVert
import com.example.R
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.AiInferenceSource
import com.example.ai.LocalAiStatus
import com.example.coach.ScreenGlanceService
import com.example.coach.ScreenGlanceSnapshot
import com.example.data.CoachActionType
import com.example.data.CoachConfirmation
import com.example.ui.resolveCoachAction
import com.example.ui.CoachChatMessage
import com.example.ui.KindBudgetUiState
import com.example.ui.components.CoachContextMemoryBanner
import com.example.ui.components.ScreenGlanceAttachedCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.LocalKindBudgetColors
import java.util.Locale

private val STARTER_PROMPTS = listOf(
    R.string.coach_starter_budget, R.string.coach_starter_receipt,
    R.string.coach_starter_afford, R.string.coach_starter_win
)

@Composable
fun CalmCoachChatScreen(
    state: KindBudgetUiState.Ready,
    messages: List<CoachChatMessage>,
    isResponding: Boolean,
    localAiStatus: LocalAiStatus,
    preferOnDeviceAi: Boolean,
    lastInferenceSource: AiInferenceSource?,
    screenGlanceActive: Boolean,
    screenGlanceCapturing: Boolean,
    screenGlanceSnapshot: ScreenGlanceSnapshot?,
    screenGlanceNotice: String?,
    onSendMessage: (String, List<Uri>, ScreenGlanceSnapshot?) -> Boolean,
    onClearScreenSnapshot: () -> Unit,
    onDismissScreenNotice: () -> Unit,
    onExecuteAction: (CoachChatMessage, CoachConfirmation) -> Unit,
    onRetryMessage: (messageId: String, prompt: String) -> Unit,
    onStopResponse: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
    clearingChat: Boolean = false,
    historyUnavailable: Boolean = false,
    hasEarlier: Boolean = false,
    onLoadEarlier: () -> Unit = {},
    onRetryHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val extended = LocalKindBudgetColors.current
    val localVoiceUnavailableText = stringResource(R.string.coach_local_voice_unavailable)
    val screenStartFailedText = stringResource(R.string.coach_screen_start_failed)
    val screenNotificationRequiredText = stringResource(R.string.coach_screen_notification_required)
    val screenUnsupportedText = stringResource(R.string.coach_screen_unsupported)
    val attachmentLimitText = stringResource(R.string.coach_attachment_limit)
    val attachmentSeparateText = stringResource(R.string.coach_attachment_separate)
    val defaultScreenPromptText = stringResource(R.string.coach_default_screen_prompt)
    val defaultFilePromptText = stringResource(R.string.coach_default_file_prompt)
    val taxPromptText = stringResource(R.string.coach_tax_prompt)
    val dictatePromptText = stringResource(R.string.coach_dictate_prompt)
    val dictateUnavailableText = stringResource(R.string.coach_dictate_unavailable)
    val listState = rememberLazyListState()
    var inputText by rememberSaveable { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showCoachMenu by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val nearLatest by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    var showContextDrawer by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var autoReadAloud by remember { mutableStateOf(false) }
    var lastAutoSpokenId by remember { mutableStateOf<String?>(null) }
    var observedStreamingId by remember { mutableStateOf<String?>(null) }

    val rememberedTurnCount = remember(messages) {
        messages.count { it.isPersisted && it.id != "coach_welcome" }
    }

    // On-device Android TextToSpeech for optional gentle voice read-aloud
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, lifecycleOwner) {
        var disposed = false
        val engine = TextToSpeech(context.applicationContext) { status ->
            if (!disposed) ttsReady = status == TextToSpeech.SUCCESS
        }
        ttsEngine = engine
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                engine.stop()
                autoReadAloud = false
                observedStreamingId = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            disposed = true
            lifecycleOwner.lifecycle.removeObserver(observer)
            engine.stop()
            engine.shutdown()
            ttsEngine = null
        }
    }

    var localVoiceReady by remember { mutableStateOf(false) }
    LaunchedEffect(ttsReady, ttsEngine) {
        val engine = ttsEngine
        if (ttsReady && engine != null) {
            val locale = Locale.getDefault()
            val voice = engine.voices.orEmpty().filter {
                !it.isNetworkConnectionRequired && it.locale.language == locale.language
            }.sortedByDescending { it.locale == locale }.firstOrNull()
            localVoiceReady = voice != null && engine.setVoice(voice) == TextToSpeech.SUCCESS
            engine.setSpeechRate(0.96f)
        } else localVoiceReady = false
    }

    val speakText: (String) -> Unit = { text ->
        val engine = ttsEngine
        if (localVoiceReady && engine != null && engine.voice?.isNetworkConnectionRequired == false) {
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "coach_${System.nanoTime()}") == TextToSpeech.ERROR)
                micNotice = localVoiceUnavailableText
        } else micNotice = localVoiceUnavailableText
    }

    // Auto-read newest completed Coach message if user turned on Read Aloud
    val latestCompletedCoach = messages.lastOrNull {
        !it.isUser && !it.isStreaming && !it.isError && it.id != "coach_welcome"
    }
    val latestStreamingId = messages.lastOrNull { !it.isUser && it.isStreaming }?.id
    LaunchedEffect(latestStreamingId, latestCompletedCoach?.id, autoReadAloud, localVoiceReady) {
        if (!autoReadAloud) {
            observedStreamingId = null
        } else if (latestStreamingId != null) {
            observedStreamingId = latestStreamingId
        } else if (latestCompletedCoach != null && latestCompletedCoach.id == observedStreamingId &&
            latestCompletedCoach.id != lastAutoSpokenId) {
            lastAutoSpokenId = latestCompletedCoach.id
            observedStreamingId = null
            speakText(latestCompletedCoach.text)
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            runCatching { ScreenGlanceService.start(context, result.resultCode, data) }
                .onFailure { micNotice = screenStartFailedText }
            showContextDrawer = false
        }
    }

    val launchScreenProjection: () -> Unit = {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (!ScreenGlanceService.notificationsAvailable(context)) {
            micNotice = screenNotificationRequiredText
        } else if (manager != null) {
            projectionLauncher.launch(manager.createScreenCaptureIntent())
        } else {
            micNotice = screenUnsupportedText
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchScreenProjection()
        else micNotice = screenNotificationRequiredText
    }

    val requestStartScreenGlance: () -> Unit = {
        onDismissScreenNotice()
        micNotice = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchScreenProjection()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                micNotice = null
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val selected = (pendingAttachments + uris).distinct()
            if (selected.size > 4) micNotice = attachmentLimitText
            else { pendingAttachments = selected; micNotice = null }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val selected = (pendingAttachments + uris).distinct()
            if (selected.size > 4) micNotice = attachmentLimitText
            else { pendingAttachments = selected; micNotice = null }
        }
    }

    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    // Latest-first list anchors the streaming reply at the bottom without forcing
    // users away from earlier messages while they're reading or expanding context.
    val sendAndFollow: (String, List<Uri>, ScreenGlanceSnapshot?) -> Boolean = { prompt, files, snapshot ->
        if (files.isNotEmpty() && snapshot != null) {
            micNotice = attachmentSeparateText
            false
        } else if (!clearingChat && prompt.length <= 3800 && onSendMessage(prompt, files, snapshot)) {
            scope.launch { if (messages.isNotEmpty()) listState.scrollToItem(0) }
            true
        } else false
    }

    val sendCurrentInput = {
        val trimmed = inputText.trim()
        if ((trimmed.isNotEmpty() || pendingAttachments.isNotEmpty() || screenGlanceSnapshot != null) && !isResponding && !screenGlanceCapturing) {
            ttsEngine?.stop()
            val files = pendingAttachments
            val snap = screenGlanceSnapshot
            val prompt = when {
                trimmed.isNotEmpty() -> trimmed
                snap != null -> defaultScreenPromptText
                else -> defaultFilePromptText
            }
            if (sendAndFollow(prompt, files, snap)) {
                inputText = ""
                pendingAttachments = emptyList()
                micNotice = null
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.coach_reset_title)) },
            text = {
                Text(
                    stringResource(R.string.coach_reset_all)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        ttsEngine?.stop()
                        onClearChat()
                    },
                    modifier = Modifier.testTag("coach_confirm_clear_button")
                ) {
                    Text(stringResource(R.string.coach_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.coach_reset_cancel))
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            if (!keyboardOpen) Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.coach_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    val aiLabel = when {
                        screenGlanceSnapshot != null -> stringResource(R.string.coach_ai_screen)
                        pendingAttachments.isNotEmpty() -> stringResource(R.string.coach_ai_attachment)
                        lastInferenceSource == AiInferenceSource.ON_DEVICE -> stringResource(R.string.coach_ai_last_device)
                        lastInferenceSource == AiInferenceSource.CLOUD -> stringResource(R.string.coach_ai_last_cloud)
                        preferOnDeviceAi && localAiStatus is LocalAiStatus.Ready -> stringResource(R.string.coach_ai_device)
                        preferOnDeviceAi && localAiStatus is LocalAiStatus.Downloading -> stringResource(R.string.coach_ai_downloading)
                        else -> stringResource(R.string.coach_ai_cloud)
                    }
                    Text(aiLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.coach_cloud_disclosure), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { showCoachMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.coach_more))
                    }
                    DropdownMenu(expanded = showCoachMenu, onDismissRequest = { showCoachMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(if (autoReadAloud) R.string.coach_read_off else R.string.coach_read_on)) },
                            leadingIcon = {
                                Icon(if (autoReadAloud) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, null)
                            },
                            onClick = {
                                showCoachMenu = false
                                autoReadAloud = !autoReadAloud
                                if (!autoReadAloud) ttsEngine?.stop()
                            },
                            modifier = Modifier.testTag("coach_read_aloud_toggle")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.coach_new_chat)) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                            onClick = {
                                showCoachMenu = false
                                showResetConfirm = true
                            },
                            enabled = !isResponding && !clearingChat && messages.none { it.isExecutingAction },
                            modifier = Modifier.testTag("coach_reset_chat_button")
                        )
                    }
                }
            }

            if (!keyboardOpen || screenGlanceActive || showContextDrawer) CoachContextMemoryBanner(
                state = state,
                rememberedTurnCount = rememberedTurnCount,
                screenGlanceActive = screenGlanceActive,
                screenGlanceCapturing = screenGlanceCapturing,
                expanded = showContextDrawer,
                onToggleExpanded = { showContextDrawer = !showContextDrawer },
                onStartScreenGlance = requestStartScreenGlance,
                onCaptureScreenNow = {
                    runCatching { ScreenGlanceService.captureNow(context, openCoachAfter = false) }
                        .onFailure { micNotice = screenStartFailedText }
                },
                onStopScreenGlance = { ScreenGlanceService.stop(context) }
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )

            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages.asReversed().filterNot { hasEarlier && it.id == "coach_welcome" }, key = { it.id }) { msg ->
                    val confirmation = if (clearingChat) null else resolveCoachAction(msg, state)
                    ChatBubbleRow(
                        message = msg,
                        confirmation = confirmation,
                        actionUnavailableReason = if (state.syncStatus != com.example.data.FinancialSyncStatus.CONFIRMED)
                            stringResource(R.string.coach_action_sync)
                        else if (msg.suggestedAction?.type == CoachActionType.UPDATE_MONTHLY_BUDGET && state.budgets.isNotEmpty())
                            stringResource(R.string.coach_action_custom_plan)
                        else stringResource(R.string.coach_action_unavailable),
                        canRetry = !isResponding && !clearingChat,
                        onExecuteAction = { confirmation?.let { onExecuteAction(msg, it) } },
                        onSpeakMessage = { speakText(msg.text) },
                        onRetry = { msg.retryPrompt?.takeIf { it.isNotBlank() }?.let { onRetryMessage(msg.id, it) } }
                    )
                }
                if (hasEarlier) item(key = "coach_older") {
                    TextButton(onClick = onLoadEarlier, enabled = !clearingChat,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.coach_load_earlier))
                    }
                }
            }

            if (historyUnavailable || clearingChat) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (clearingChat) R.string.coach_clearing else R.string.coach_history_unavailable),
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!clearingChat) TextButton(onClick = onRetryHistory) { Text(stringResource(R.string.coach_retry)) }
                }
            }
            if (!nearLatest) {
                TextButton(
                    onClick = { scope.launch { listState.scrollToItem(0) } },
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.coach_latest)) }
            }

            // Starter Prompt Chips (shown when chat is fresh and no screen snapshot is docked)
            if (messages.size == 1 && !historyUnavailable && !clearingChat && !keyboardOpen && !isResponding && inputText.isBlank() && pendingAttachments.isEmpty() && screenGlanceSnapshot == null && !screenGlanceCapturing) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(STARTER_PROMPTS) { promptId ->
                        val prompt = stringResource(promptId)
                        SuggestionChip(
                            onClick = { sendAndFollow(prompt, emptyList(), null) },
                            label = {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("coach_starter_chip")
                        )
                    }
                }
            }

            val combinedNotice = screenGlanceNotice ?: micNotice
            if (combinedNotice != null) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = combinedNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    IconButton(onClick = { if (screenGlanceNotice != null) onDismissScreenNotice() else micNotice = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.coach_dismiss_notice))
                    }
                }
            }

            // Live Screen Glance / Shared Screen Preview Card
            ScreenGlanceAttachedCard(
                snapshot = screenGlanceSnapshot,
                isCapturing = screenGlanceCapturing,
                isResponding = isResponding,
                showQuickPrompts = !keyboardOpen,
                onAskQuickPrompt = { quickPrompt ->
                    if (!isResponding) {
                        ttsEngine?.stop()
                        // A screen-specific prompt must not silently send unrelated files.
                        sendAndFollow(quickPrompt, emptyList(), screenGlanceSnapshot)
                    }
                },
                onClearSnapshot = onClearScreenSnapshot
            )

            if (inputText.length > 3800) {
                Text(stringResource(R.string.coach_input_too_long), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            }

            // Native Composer Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    if (pendingAttachments.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "tax_qa_quick_chip") {
                                SuggestionChip(
                                    onClick = {
                                        if (!isResponding && !screenGlanceCapturing) {
                                            ttsEngine?.stop()
                                            val files = pendingAttachments
                                            if (sendAndFollow(
                                                taxPromptText,
                                                files,
                                                null
                                            )) {
                                                pendingAttachments = emptyList()
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.coach_tax_qa),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("coach_tax_qa_chip")
                                )
                            }
                            items(pendingAttachments.indices.toList()) { idx ->
                                val uri = pendingAttachments[idx]
                                val mime = context.contentResolver.getType(uri).orEmpty()
                                val isImage = mime.startsWith("image/")
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        pendingAttachments = pendingAttachments.filterIndexed { i, _ -> i != idx }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isImage) Icons.Rounded.Image else Icons.Rounded.Description,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.coach_remove_attachment),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(if (isImage) R.string.coach_image_num else R.string.coach_doc_num, idx + 1),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = when {
                                    screenGlanceSnapshot != null || pendingAttachments.isNotEmpty() -> stringResource(R.string.coach_question_optional)
                                    else -> stringResource(R.string.coach_message_placeholder)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { sendCurrentInput() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("coach_message_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box {
                            IconButton(
                                onClick = { showAttachMenu = true },
                                modifier = Modifier.testTag("coach_attach_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = stringResource(R.string.coach_attach),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            DropdownMenu(
                                expanded = showAttachMenu,
                                onDismissRequest = { showAttachMenu = false }
                            ) {
                                DropdownMenuItem(
                                    enabled = !screenGlanceCapturing,
                                    text = {
                                        Text(stringResource(if (screenGlanceActive) R.string.coach_capture_screen else R.string.coach_start_sharing))
                                    },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ScreenShare, contentDescription = null) },
                                    onClick = {
                                        showAttachMenu = false
                                        if (screenGlanceActive) {
                                            runCatching { ScreenGlanceService.captureNow(context, openCoachAfter = false) }
                                                .onFailure { micNotice = screenStartFailedText }
                                        } else {
                                            requestStartScreenGlance()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.coach_photos)) },
                                    leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                    onClick = {
                                        showAttachMenu = false
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.coach_documents)) },
                                    leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                    onClick = {
                                        showAttachMenu = false
                                        documentPickerLauncher.launch(
                                            arrayOf("application/pdf", "text/csv", "text/comma-separated-values", "text/plain", "image/*")
                                        )
                                    }
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                ttsEngine?.stop()
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, dictatePromptText)
                                }
                                try {
                                    voiceLauncher.launch(intent)
                                } catch (_: Exception) {
                                    micNotice = dictateUnavailableText
                                }
                            },
                            modifier = Modifier.testTag("coach_mic_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.coach_dictate),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        if (isResponding) {
                            FilledIconButton(
                                onClick = onStopResponse,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = extended.gentleAlertContainer,
                                    contentColor = extended.onGentleAlertContainer
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("coach_stop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = stringResource(R.string.coach_stop_reply)
                                )
                            }
                        } else {
                            FilledIconButton(
                                onClick = sendCurrentInput,
                                enabled = !clearingChat && inputText.length <= 3800 && !screenGlanceCapturing && (inputText.isNotBlank() || pendingAttachments.isNotEmpty() || screenGlanceSnapshot != null),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("coach_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.coach_send)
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
private fun ChatBubbleRow(
    message: CoachChatMessage,
    confirmation: CoachConfirmation?,
    actionUnavailableReason: String,
    canRetry: Boolean,
    onExecuteAction: () -> Unit,
    onSpeakMessage: () -> Unit,
    onRetry: () -> Unit
) {
    val extended = LocalKindBudgetColors.current
    val isUser = message.isUser

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        val bubbleShape = if (isUser) {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
        } else {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
        }

        val containerColor = when {
            isUser -> MaterialTheme.colorScheme.primaryContainer
            message.isError -> extended.gentleAlertContainer
            else -> MaterialTheme.colorScheme.surface
        }

        val contentColor = when {
            isUser -> MaterialTheme.colorScheme.onPrimaryContainer
            message.isError -> extended.onGentleAlertContainer
            else -> MaterialTheme.colorScheme.onSurface
        }

        val border = if (!isUser && !message.isError) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        }

        val showSpeakButton = !isUser && !message.isStreaming && !message.isError && message.id != "coach_welcome"

        Surface(
            shape = bubbleShape,
            color = containerColor,
            border = border,
            tonalElevation = 0.dp,
            modifier = Modifier.widthIn(max = if (isUser) 440.dp else 540.dp)
        ) {
            Column(
                modifier = Modifier.padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = 11.dp,
                    bottom = if (showSpeakButton) 2.dp else 11.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser) {
                    Text(stringResource(R.string.coach_title), style = MaterialTheme.typography.labelMedium,
                        color = contentColor, fontWeight = FontWeight.SemiBold)
                }
                if (message.isStreaming && message.text.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.coach_thinking),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val formattedText = remember(message.text, isUser) {
                        if (isUser) AnnotatedString(message.text) else formatCalmMarkdown(message.text)
                    }
                    Text(
                        text = formattedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor
                    )

                    if (message.isStreaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.coach_writing),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (message.saveUnconfirmed && !message.isStreaming) {
                        Text(stringResource(R.string.coach_save_unconfirmed),
                            style = MaterialTheme.typography.labelSmall, color = contentColor)
                    }
                    // Tap-to-confirm Action Card attached by Coach
                    val action = message.suggestedAction
                    if (action != null && !message.isStreaming) {
                        val (actionLabel, buttonLabel, actionIcon) = when (action.type) {
                            CoachActionType.LOG_SPEND -> Triple(
                                stringResource(R.string.coach_log_expense),
                                stringResource(R.string.coach_log_expense),
                                Icons.Rounded.Add
                            )
                            CoachActionType.IMPULSE_PAUSE -> Triple(
                                stringResource(R.string.coach_start_pause),
                                stringResource(R.string.coach_start_pause),
                                Icons.Rounded.PauseCircle
                            )
                            CoachActionType.SAVINGS_DEPOSIT -> Triple(
                                stringResource(R.string.coach_add_deposit),
                                stringResource(R.string.coach_add_deposit),
                                Icons.Rounded.Savings
                            )
                            CoachActionType.UPDATE_BUCKET_LIMIT -> Triple(
                                stringResource(R.string.coach_set_limit),
                                stringResource(R.string.coach_set_limit),
                                Icons.Rounded.Tune
                            )
                            CoachActionType.UPDATE_MONTHLY_BUDGET -> Triple(
                                stringResource(R.string.coach_income_baseline),
                                stringResource(R.string.coach_income_baseline),
                                Icons.Rounded.CalendarMonth
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(actionLabel, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(action.title, style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text(formatCurrency(action.amount), style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                if (message.actionExecuted) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.coach_action_done),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else if (!message.isPersisted) {
                                    Text(stringResource(R.string.coach_action_unsaved),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else if (confirmation == null) {
                                    Text(actionUnavailableReason, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    if (confirmation.type != CoachActionType.UPDATE_MONTHLY_BUDGET)
                                        Text(stringResource(R.string.coach_destination_label, confirmation.target.name),
                                            style = MaterialTheme.typography.bodyMedium)
                                    if (confirmation.type == CoachActionType.IMPULSE_PAUSE)
                                        Text(stringResource(R.string.coach_pause_duration, confirmation.coolingHours),
                                            style = MaterialTheme.typography.bodyMedium)
                                    confirmation.target.expectedCents?.let { cents ->
                                        val after = if (confirmation.type == CoachActionType.SAVINGS_DEPOSIT) cents + confirmation.amountCents else confirmation.amountCents
                                        Text(stringResource(R.string.coach_amount_change,
                                            formatCurrency(com.example.finance.BudgetMoney.dollars(cents)),
                                            formatCurrency(com.example.finance.BudgetMoney.dollars(after))),
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = onExecuteAction,
                                        enabled = !message.isExecutingAction,
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("coach_action_confirm_button")
                                    ) {
                                        if (message.isExecutingAction) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.coach_saving),
                                                maxLines = 3
                                            )
                                        } else {
                                            Icon(actionIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = buttonLabel,
                                                maxLines = 3
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Subtle on-demand Read Aloud icon on completed Coach messages
                    if (showSpeakButton) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onSpeakMessage,
                                modifier = Modifier.testTag("coach_speak_bubble_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.coach_speak),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (message.isError && !message.retryPrompt.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = onRetry,
                        enabled = canRetry,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("coach_retry_button")
                    ) {
                        Text(stringResource(R.string.coach_retry), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

private val MARKDOWN_TOKEN_REGEX = Regex("(\\*\\*(.+?)\\*\\*|`([^`]+)`|\\*(?!\\s)(.+?)(?<!\\s)\\*)")

private fun formatCalmMarkdown(raw: String): AnnotatedString {
    val normalized = raw
        .replace(Regex("(?m)^\\s*[\\*-]\\s+"), "• ")
    return buildAnnotatedString {
        var cursor = 0
        for (match in MARKDOWN_TOKEN_REGEX.findAll(normalized)) {
            if (match.range.first > cursor) {
                append(normalized.substring(cursor, match.range.first))
            }
            val boldText = match.groups[2]?.value
            val codeText = match.groups[3]?.value
            val italicText = match.groups[4]?.value
            when {
                boldText != null -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(boldText)
                    pop()
                }
                codeText != null -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                    append(codeText)
                    pop()
                }
                italicText != null -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(italicText)
                    pop()
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < normalized.length) {
            append(normalized.substring(cursor))
        }
    }
}
