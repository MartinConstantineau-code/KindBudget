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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.StopScreenShare
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.AiInferenceSource
import com.example.ai.LocalAiStatus
import com.example.coach.ScreenGlanceService
import com.example.coach.ScreenGlanceSnapshot
import com.example.data.CoachActionType
import com.example.ui.CoachChatMessage
import com.example.ui.KindBudgetUiState
import com.example.ui.components.CoachContextMemoryBanner
import com.example.ui.components.ScreenGlanceAttachedCard
import com.example.ui.components.formatCurrency
import com.example.ui.theme.LocalKindBudgetColors
import java.util.Locale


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
    onSendMessage: (String, List<Uri>, ScreenGlanceSnapshot?) -> Unit,
    onClearScreenSnapshot: () -> Unit,
    onDismissScreenNotice: () -> Unit,
    onExecuteAction: (CoachChatMessage) -> Unit,
    onRetryMessage: (messageId: String, prompt: String) -> Unit,
    onStopResponse: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val starterPrompts = listOf(
        stringResource(R.string.coach_starter_budget),
        stringResource(R.string.coach_starter_receipt),
        stringResource(R.string.coach_starter_afford),
        stringResource(R.string.coach_starter_win)
    )
    val defaultScreenPrompt = stringResource(R.string.coach_default_screen_prompt)
    val defaultFilePrompt = stringResource(R.string.coach_default_file_prompt)
    val taxReceiptPrompt = stringResource(R.string.coach_tax_prompt)
    val extended = LocalKindBudgetColors.current
    val listState = rememberLazyListState()
    var inputText by rememberSaveable { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showContextDrawer by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var autoReadAloud by rememberSaveable { mutableStateOf(false) }
    var lastAutoSpokenId by remember { mutableStateOf<String?>(null) }

    val rememberedTurnCount = remember(messages) {
        messages.count { it.isPersisted && it.id != "coach_welcome" }
    }

    // On-device Android TextToSpeech for optional gentle voice read-aloud
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
        engine.language = Locale.getDefault()
        engine.setSpeechRate(0.96f)
        ttsEngine = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            ttsEngine = null
        }
    }

    val speakText: (String) -> Unit = { text ->
        if (ttsReady) {
            ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "coach_${System.nanoTime()}")
        }
    }

    // Auto-read newest completed Coach message if user turned on Read Aloud
    val latestCompletedCoach = messages.lastOrNull {
        !it.isUser && !it.isStreaming && !it.isError && it.id != "coach_welcome"
    }
    LaunchedEffect(latestCompletedCoach?.id, autoReadAloud) {
        if (autoReadAloud && latestCompletedCoach != null && latestCompletedCoach.id != lastAutoSpokenId) {
            lastAutoSpokenId = latestCompletedCoach.id
            speakText(latestCompletedCoach.text)
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenGlanceService.start(context, result.resultCode, data)
            showContextDrawer = true
        }
    }

    val screenUnsupportedText = stringResource(R.string.coach_screen_unsupported)
    val dictatePromptText = stringResource(R.string.coach_dictate_prompt)
    val dictateUnavailableText = stringResource(R.string.coach_dictate_unavailable)

    val launchScreenProjection: () -> Unit = {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (manager != null) {
            projectionLauncher.launch(manager.createScreenCaptureIntent())
        } else {
            micNotice = screenUnsupportedText
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Proceed with system MediaProjection consent regardless so user isn't blocked
        launchScreenProjection()
    }

    val requestStartScreenGlance: () -> Unit = {
        onDismissScreenNotice()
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
            pendingAttachments = (pendingAttachments + uris).distinct().take(4)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingAttachments = (pendingAttachments + uris).distinct().take(4)
        }
    }

    val lastMessageLength = messages.lastOrNull()?.text?.length ?: 0
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(messages.size, lastMessageLength, imeBottom > 0) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val sendCurrentInput = {
        val trimmed = inputText.trim()
        if ((trimmed.isNotEmpty() || pendingAttachments.isNotEmpty() || screenGlanceSnapshot != null) && !isResponding) {
            ttsEngine?.stop()
            val files = pendingAttachments
            val snap = screenGlanceSnapshot
            val prompt = when {
                trimmed.isNotEmpty() -> trimmed
                snap != null -> defaultScreenPrompt
                else -> defaultFilePrompt
            }
            onSendMessage(prompt, files, snap)
            inputText = ""
            pendingAttachments = emptyList()
            micNotice = null
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.coach_reset_title)) },
            text = {
                Text(
                    pluralStringResource(R.plurals.coach_reset_explanation, rememberedTurnCount, rememberedTurnCount)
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
            // Calm Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (onClose != null) 4.dp else 16.dp,
                        end = 4.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onClose != null) {
                    IconButton(
                        onClick = {
                            ttsEngine?.stop()
                            onClose()
                        },
                        modifier = Modifier.testTag("coach_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.coach_close),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.coach_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val aiBadge = when {
                        screenGlanceSnapshot != null -> stringResource(R.string.coach_ai_screen)
                        lastInferenceSource == AiInferenceSource.ON_DEVICE -> stringResource(R.string.coach_ai_last_device)
                        lastInferenceSource == AiInferenceSource.CLOUD -> stringResource(R.string.coach_ai_last_cloud)
                        preferOnDeviceAi && localAiStatus is LocalAiStatus.Ready -> stringResource(R.string.coach_ai_device)
                        preferOnDeviceAi && localAiStatus is LocalAiStatus.Downloading -> stringResource(R.string.coach_ai_downloading)
                        else -> stringResource(R.string.coach_ai_cloud)
                    }
                    Text(
                        text = if (state.confirmedEstimate) {
                            stringResource(R.string.coach_estimate_today, formatCurrency(state.safeToSpendToday)) + " • " + aiBadge
                        } else {
                            aiBadge
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        if (screenGlanceActive) {
                            ScreenGlanceService.stop(context)
                        } else {
                            requestStartScreenGlance()
                        }
                    },
                    modifier = Modifier.testTag("coach_screen_glance_toggle")
                ) {
                    Icon(
                        imageVector = if (screenGlanceActive) {
                            Icons.AutoMirrored.Rounded.StopScreenShare
                        } else {
                            Icons.AutoMirrored.Rounded.ScreenShare
                        },
                        contentDescription = stringResource(if (screenGlanceActive) R.string.coach_stop_sharing else R.string.coach_start_sharing),
                        tint = if (screenGlanceActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        autoReadAloud = !autoReadAloud
                        if (!autoReadAloud) ttsEngine?.stop()
                    },
                    modifier = Modifier.testTag("coach_read_aloud_toggle")
                ) {
                    Icon(
                        imageVector = if (autoReadAloud) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = stringResource(if (autoReadAloud) R.string.coach_read_off else R.string.coach_read_on),
                        tint = if (autoReadAloud) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        if (rememberedTurnCount > 0) {
                            showResetConfirm = true
                        } else {
                            ttsEngine?.stop()
                            onClearChat()
                        }
                    },
                    modifier = Modifier.testTag("coach_reset_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.coach_new_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expandable Context, Continuous Memory & Live Screen Glance Strip
            CoachContextMemoryBanner(
                state = state,
                rememberedTurnCount = rememberedTurnCount,
                screenGlanceActive = screenGlanceActive,
                screenGlanceCapturing = screenGlanceCapturing,
                expanded = showContextDrawer,
                onToggleExpanded = { showContextDrawer = !showContextDrawer },
                onStartScreenGlance = requestStartScreenGlance,
                onCaptureScreenNow = { ScreenGlanceService.captureNow(context, openCoachAfter = false) },
                onStopScreenGlance = { ScreenGlanceService.stop(context) }
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )

            // Message Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleRow(
                        message = msg,
                        onExecuteAction = { onExecuteAction(msg) },
                        onSpeakMessage = { speakText(msg.text) },
                        onRetry = {
                            val prompt = msg.retryPrompt
                            if (!prompt.isNullOrBlank()) {
                                onRetryMessage(msg.id, prompt)
                            }
                        }
                    )
                    if (msg.id == "coach_welcome" && rememberedTurnCount > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = stringResource(R.string.coach_conversation_continuing) + " • " + pluralStringResource(R.plurals.coach_remembered_messages, rememberedTurnCount, rememberedTurnCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Starter Prompt Chips (shown when chat is fresh and no screen snapshot is docked)
            if (messages.size <= 2 && !isResponding && screenGlanceSnapshot == null) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(starterPrompts) { prompt ->
                        SuggestionChip(
                            onClick = { onSendMessage(prompt, emptyList(), null) },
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
                Text(
                    text = combinedNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                )
            }

            // Live Screen Glance / Shared Screen Preview Card
            ScreenGlanceAttachedCard(
                snapshot = screenGlanceSnapshot,
                isCapturing = screenGlanceCapturing,
                isResponding = isResponding,
                onAskQuickPrompt = { quickPrompt ->
                    if (!isResponding) {
                        ttsEngine?.stop()
                        onSendMessage(quickPrompt, pendingAttachments, screenGlanceSnapshot)
                        pendingAttachments = emptyList()
                    }
                },
                onClearSnapshot = onClearScreenSnapshot
            )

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
                                        if (!isResponding) {
                                            ttsEngine?.stop()
                                            val files = pendingAttachments
                                            onSendMessage(
                                                taxReceiptPrompt,
                                                files,
                                                screenGlanceSnapshot
                                            )
                                            pendingAttachments = emptyList()
                                            inputText = ""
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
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
                                    text = {
                                        Text(stringResource(if (screenGlanceActive) R.string.coach_capture_screen else R.string.coach_start_sharing))
                                    },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ScreenShare, contentDescription = null) },
                                    onClick = {
                                        showAttachMenu = false
                                        if (screenGlanceActive) {
                                            ScreenGlanceService.captureNow(context, openCoachAfter = false)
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

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = when {
                                        screenGlanceSnapshot != null -> stringResource(R.string.coach_input_screen_optional)
                                        pendingAttachments.isNotEmpty() -> stringResource(R.string.coach_question_optional)
                                        else -> stringResource(R.string.coach_input_default)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                                .weight(1f)
                                .testTag("coach_message_input")
                        )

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
                                enabled = inputText.isNotBlank() || pendingAttachments.isNotEmpty() || screenGlanceSnapshot != null,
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
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (message.isError) extended.gentleAlertContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (message.isError) extended.gentleAlert else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        val bubbleShape = if (isUser) {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
        } else {
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
        }

        val containerColor = when {
            isUser -> MaterialTheme.colorScheme.primary
            message.isError -> extended.gentleAlertContainer
            else -> MaterialTheme.colorScheme.surface
        }

        val contentColor = when {
            isUser -> MaterialTheme.colorScheme.onPrimary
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
            tonalElevation = if (isUser) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 316.dp)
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

                    // Tap-to-confirm Action Card attached by Coach
                    val action = message.suggestedAction
                    if (action != null && !message.isStreaming) {
                        val (actionLabel, buttonLabel, actionIcon) = when (action.type) {
                            CoachActionType.LOG_SPEND -> Triple(
                                stringResource(R.string.coach_log_expense) + " • " + action.categoryName,
                                stringResource(R.string.coach_action_log_amount, formatCurrency(action.amount)),
                                Icons.Rounded.Add
                            )
                            CoachActionType.IMPULSE_PAUSE -> Triple(
                                stringResource(R.string.coach_action_impulse_shield) + " • " + action.categoryName,
                                stringResource(R.string.coach_action_pause_button),
                                Icons.Rounded.PauseCircle
                            )
                            CoachActionType.SAVINGS_DEPOSIT -> Triple(
                                stringResource(R.string.coach_action_savings_deposit),
                                stringResource(R.string.coach_action_deposit_amount, formatCurrency(action.amount)),
                                Icons.Rounded.Savings
                            )
                            CoachActionType.UPDATE_BUCKET_LIMIT -> Triple(
                                stringResource(R.string.coach_action_adjust_limit),
                                stringResource(R.string.coach_action_limit_amount, formatCurrency(action.amount, false)),
                                Icons.Rounded.Tune
                            )
                            CoachActionType.UPDATE_MONTHLY_BUDGET -> Triple(
                                stringResource(R.string.coach_action_monthly_plan),
                                stringResource(R.string.coach_action_plan_amount, formatCurrency(action.amount, false)),
                                Icons.Rounded.CalendarMonth
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = actionLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = action.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatCurrency(action.amount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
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
                                            text = stringResource(R.string.coach_action_done_synced),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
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
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Icon(actionIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = buttonLabel,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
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
