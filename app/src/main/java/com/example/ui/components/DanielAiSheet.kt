package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.CatrinAiModelMode
import com.example.ai.CatrinLiveVoice
import com.example.ai.MapsGroundingSource
import com.example.data.BarbershopCatalog
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppStrings.t
import com.example.ui.DanielMessage
import com.example.ui.LiveVoiceUiState
import com.example.ui.UiState
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinError
import com.example.ui.theme.CatrinGlass
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinInputBg
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanel
import com.example.ui.theme.CatrinPanelElevated
import com.example.ui.theme.CatrinSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DanielChatSheet(
    language: AppLanguage,
    messages: List<DanielMessage>,
    selectedModel: CatrinAiModelMode,
    mapsGroundingEnabled: Boolean,
    chatUiState: UiState<Unit>,
    isRecordingAudio: Boolean,
    recordingAmplitude: Float,
    transcriptionState: UiState<String>?,
    liveVoiceState: LiveVoiceUiState,
    selectedLiveVoice: CatrinLiveVoice,
    onSelectModel: (CatrinAiModelMode) -> Unit,
    onToggleMapsGrounding: (Boolean) -> Unit,
    onResetThread: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStartMicRecording: () -> Unit,
    onStopMicAndTranscribe: () -> Unit,
    onTranscribeAudioFile: (ByteArray, String) -> Unit,
    onClearTranscription: () -> Unit,
    onSelectLiveVoice: (CatrinLiveVoice) -> Unit,
    onStartLiveVoice: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onCopyText: (String) -> Unit,
    onSelectServiceFromChat: (String) -> Unit,
    onGoToBooking: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    var showVoiceStudio by remember { mutableStateOf(false) }
    var pendingAudioAction by remember { mutableStateOf<String?>(null) }
    var micPermissionDenied by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            when (pendingAudioAction) {
                "transcribe" -> onStartMicRecording()
                "live" -> onStartLiveVoice()
            }
        } else {
            micPermissionDenied = true
        }
        pendingAudioAction = null
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val (bytes, mime) = withContext(Dispatchers.IO) {
                    val mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"
                    val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: ByteArray(0)
                    data to mimeType
                }
                onTranscribeAudioFile(bytes, mime)
            }
        }
    }

    fun requestMicThen(action: String) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionDenied = false
            if (action == "transcribe") onStartMicRecording() else onStartLiveVoice()
        } else {
            pendingAudioAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CatrinPanel.copy(alpha = 0.96f),
        contentColor = CatrinCream
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 640.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatrinDynamicSvgBadge(
                        drawableRes = R.drawable.ic_catrin_clipper,
                        contentDescription = "Daniel",
                        badgeSize = 44.dp,
                        iconSize = 26.dp,
                        glowColors = listOf(CatrinGoldBright, CatrinGoldLight)
                    )
                    Column {
                        Text(
                            text = "Daniel · Gemini AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = CatrinCream
                        )
                        Text(
                            text = t(
                                language,
                                "Chat, Voz Live, Mapas y Audio",
                                "Chat, Live Voice, Maps & Audio"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinGoldBright
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showVoiceStudio = !showVoiceStudio },
                        modifier = Modifier.testTag("daniel_live_voice_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = t(language, "Voz en vivo", "Live Voice"),
                            tint = if (showVoiceStudio || liveVoiceState is LiveVoiceUiState.Active) {
                                CatrinSuccess
                            } else {
                                CatrinGoldBright
                            }
                        )
                    }
                    IconButton(
                        onClick = onResetThread,
                        modifier = Modifier.testTag("daniel_reset_thread_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = t(language, "Nuevo hilo", "New thread"),
                            tint = CatrinGoldLight
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("daniel_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = t(language, "Cerrar chat", "Close chat"),
                            tint = CatrinGoldLight
                        )
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
            ) {
                items(CatrinAiModelMode.entries) { mode ->
                    val selected = selectedModel == mode
                    Surface(
                        modifier = Modifier
                            .clickable { onSelectModel(mode) }
                            .testTag("ai_model_${mode.name}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) CatrinGoldBright.copy(alpha = 0.2f) else CatrinGlass.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) CatrinGoldBright else CatrinLine
                        )
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES) mode.labelEs else mode.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CatrinGoldLight else CatrinMuted,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
                item {
                    Surface(
                        modifier = Modifier
                            .clickable { onToggleMapsGrounding(!mapsGroundingEnabled) }
                            .testTag("ai_maps_grounding_toggle"),
                        shape = RoundedCornerShape(50),
                        color = if (mapsGroundingEnabled) {
                            CatrinGoldBright.copy(alpha = 0.22f)
                        } else {
                            CatrinGlass.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (mapsGroundingEnabled) CatrinGoldBright else CatrinLine
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = if (mapsGroundingEnabled) CatrinGoldLight else CatrinMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Maps Data",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (mapsGroundingEnabled) CatrinGoldLight else CatrinMuted
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showVoiceStudio) {
                LiveVoiceConversationCard(
                    language = language,
                    liveVoiceState = liveVoiceState,
                    selectedVoice = selectedLiveVoice,
                    onSelectVoice = onSelectLiveVoice,
                    onStart = { requestMicThen("live") },
                    onStop = onStopLiveVoice
                )
            }

            if (micPermissionDenied) {
                Text(
                    text = t(
                        language,
                        "Permiso de micrófono denegado. Puedes usar el selector de archivos de audio o activarlo en Ajustes.",
                        "Microphone permission denied. You can still pick an audio file or enable mic permission in Settings."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = CatrinError,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            AnimatedVisibility(visible = transcriptionState != null) {
                AudioTranscriptBanner(
                    language = language,
                    state = transcriptionState,
                    onCopy = onCopyText,
                    onUseInInput = { transcript ->
                        inputText = transcript.take(300)
                        onClearTranscription()
                    },
                    onSendDirect = { transcript ->
                        onSendMessage(transcript)
                        onClearTranscription()
                    },
                    onDismiss = onClearTranscription
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = CatrinLine
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = if (msg.fromUser) 14.dp else 4.dp,
                                bottomEnd = if (msg.fromUser) 4.dp else 14.dp
                            ),
                            color = if (msg.fromUser) {
                                CatrinGoldBright.copy(alpha = 0.16f)
                            } else {
                                CatrinPanelElevated.copy(alpha = 0.90f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (msg.fromUser) CatrinGoldBright.copy(alpha = 0.55f) else CatrinLine
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                if (!msg.fromUser && !msg.modelLabel.isNullOrBlank()) {
                                    Text(
                                        text = msg.modelLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CatrinGoldBright,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                                if (msg.text.isBlank() && msg.isStreaming) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = CatrinGoldBright,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = t(language, "Pensando...", "Thinking..."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CatrinMuted
                                        )
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CatrinCream
                                    )
                                }
                            }
                        }

                        if (msg.mapsSources.isNotEmpty()) {
                            MapsGroundedSourcesBlock(
                                sources = msg.mapsSources,
                                onOpenSource = { uri ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                                    }
                                }
                            )
                        }

                        if (msg.showServicesShortcut) {
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                BarbershopCatalog.services.forEach { svc ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectServiceFromChat(svc.name)
                                                onDismiss()
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = CatrinCharcoal.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, CatrinLine)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${AppStrings.serviceDisplayName(language, svc.name)} · ${svc.durationLabel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CatrinCream
                                            )
                                            Text(
                                                text = "$${svc.priceUsd}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = CatrinGoldLight
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (msg.showBookingShortcut) {
                            Spacer(Modifier.height(6.dp))
                            CatrinGhostButton(
                                text = t(language, "Ir al formulario de reserva", "Go to booking form"),
                                onClick = {
                                    onGoToBooking()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }

            if (chatUiState is UiState.Error) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = CatrinError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CatrinError.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = chatUiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinError,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val quickPrompts = if (language == AppLanguage.ES) {
                listOf(
                    "Muéstrame los servicios y precios" to "Servicios",
                    "¿Qué lugares o estacionamiento hay cerca de una barbería céntrica?" to "Maps cerca",
                    "Recomiéndame un corte según tipo de cabello" to "Asesoría"
                )
            } else {
                listOf(
                    "Show services and pricing" to "Services",
                    "Find parking and transit near downtown barbershops" to "Maps nearby",
                    "Recommend a haircut style for thick hair" to "Style advice"
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(quickPrompts) { (prompt, label) ->
                    Surface(
                        modifier = Modifier.clickable { onSendMessage(prompt) },
                        shape = RoundedCornerShape(50),
                        color = CatrinGlass.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinGoldLight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (isRecordingAudio) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = CatrinSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CatrinSuccess.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((10 + recordingAmplitude * 8).dp)
                                    .clip(CircleShape)
                                    .background(CatrinSuccess)
                            )
                            Text(
                                text = t(language, "Grabando audio para transcribir...", "Recording audio to transcribe..."),
                                style = MaterialTheme.typography.bodySmall,
                                color = CatrinCream
                            )
                        }
                        TextButton(onClick = onStopMicAndTranscribe) {
                            Text(t(language, "Transcribir", "Transcribe"), color = CatrinGoldBright)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isRecordingAudio) onStopMicAndTranscribe() else requestMicThen("transcribe")
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isRecordingAudio) CatrinError.copy(alpha = 0.25f) else CatrinInputBg
                        )
                        .testTag("daniel_mic_transcribe_button")
                ) {
                    Icon(
                        imageVector = if (isRecordingAudio) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = t(language, "Grabar y transcribir", "Record and transcribe"),
                        tint = if (isRecordingAudio) CatrinError else CatrinGoldBright
                    )
                }

                IconButton(
                    onClick = { audioFilePicker.launch("audio/*") },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CatrinInputBg)
                        .testTag("daniel_pick_audio_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AudioFile,
                        contentDescription = t(language, "Subir audio", "Pick audio file"),
                        tint = CatrinGoldLight
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { if (it.length <= 300) inputText = it },
                    placeholder = {
                        Text(
                            t(language, "Escribe tu pregunta...", "Ask Gemini..."),
                            color = CatrinMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("daniel_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CatrinInputBg,
                        unfocusedContainerColor = CatrinInputBg,
                        focusedBorderColor = CatrinGoldBright,
                        unfocusedBorderColor = CatrinLine,
                        focusedTextColor = CatrinCream,
                        unfocusedTextColor = CatrinCream
                    )
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = chatUiState !is UiState.Loading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(CatrinGoldLight, CatrinGoldBright, CatrinGold))
                        )
                        .testTag("daniel_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = t(language, "Enviar mensaje", "Send message"),
                        tint = CatrinInk
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceConversationCard(
    language: AppLanguage,
    liveVoiceState: LiveVoiceUiState,
    selectedVoice: CatrinLiveVoice,
    onSelectVoice: (CatrinLiveVoice) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val orbScale by animateFloatAsState(
        targetValue = if (liveVoiceState is LiveVoiceUiState.Active) 1.06f else 1f,
        animationSpec = tween(220),
        label = "live_orb"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = CatrinCharcoal.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.55f))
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
                        text = t(language, "VOZ BIDIRECCIONAL LIVE API", "LIVE API VOICE CONVERSATION"),
                        style = MaterialTheme.typography.labelSmall,
                        color = CatrinGoldBright
                    )
                    Text(
                        text = when (liveVoiceState) {
                            LiveVoiceUiState.Idle -> t(
                                language,
                                "Habla en tiempo real con Daniel (gemini-3.1-flash-live-preview).",
                                "Talk in real time with Daniel (gemini-3.1-flash-live-preview)."
                            )
                            LiveVoiceUiState.Connecting -> t(language, "Conectando WebSocket de voz...", "Connecting voice stream...")
                            is LiveVoiceUiState.Active -> t(
                                language,
                                "En llamada en vivo · Voz ${liveVoiceState.voice.label}",
                                "Live call active · Voice ${liveVoiceState.voice.label}"
                            )
                            is LiveVoiceUiState.Error -> liveVoiceState.message
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (liveVoiceState is LiveVoiceUiState.Error) CatrinError else CatrinMuted
                    )
                }

                IconButton(
                    onClick = {
                        if (liveVoiceState is LiveVoiceUiState.Active || liveVoiceState is LiveVoiceUiState.Connecting) {
                            onStop()
                        } else {
                            onStart()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .scale(orbScale)
                        .clip(CircleShape)
                        .background(
                            if (liveVoiceState is LiveVoiceUiState.Active) CatrinError else CatrinGoldBright
                        )
                        .testTag("live_voice_call_button")
                ) {
                    if (liveVoiceState is LiveVoiceUiState.Connecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CatrinInk,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (liveVoiceState is LiveVoiceUiState.Active) {
                                Icons.Default.CallEnd
                            } else {
                                Icons.Default.GraphicEq
                            },
                            contentDescription = t(language, "Iniciar o detener voz en vivo", "Toggle live voice"),
                            tint = CatrinInk
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CatrinLiveVoice.entries) { voice ->
                    val active = selectedVoice == voice
                    Surface(
                        modifier = Modifier.clickable(enabled = liveVoiceState is LiveVoiceUiState.Idle || liveVoiceState is LiveVoiceUiState.Error) {
                            onSelectVoice(voice)
                        },
                        shape = RoundedCornerShape(50),
                        color = if (active) CatrinGoldBright.copy(alpha = 0.22f) else CatrinGlass,
                        border = BorderStroke(1.dp, if (active) CatrinGoldBright else CatrinLine)
                    ) {
                        Text(
                            text = voice.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) CatrinGoldLight else CatrinMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioTranscriptBanner(
    language: AppLanguage,
    state: UiState<String>?,
    onCopy: (String) -> Unit,
    onUseInInput: (String) -> Unit,
    onSendDirect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (state == null) return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = CatrinCharcoal.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t(language, "TRANSCRIPCIÓN DE AUDIO (GEMINI)", "AUDIO TRANSCRIPT (GEMINI)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = CatrinGoldBright
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = CatrinMuted, modifier = Modifier.size(16.dp))
                }
            }
            when (state) {
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CatrinGoldBright, strokeWidth = 2.dp)
                        Text(t(language, "Transcribiendo audio...", "Transcribing audio..."), style = MaterialTheme.typography.bodySmall, color = CatrinMuted)
                    }
                }
                is UiState.Error -> {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = CatrinError)
                }
                is UiState.Success -> {
                    Text(state.data, style = MaterialTheme.typography.bodyMedium, color = CatrinCream)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onCopy(state.data) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = CatrinGoldLight)
                            Spacer(Modifier.width(4.dp))
                            Text(t(language, "Copiar", "Copy"), color = CatrinGoldLight)
                        }
                        TextButton(onClick = { onUseInInput(state.data) }) {
                            Text(t(language, "Editar", "Edit"), color = CatrinGoldBright)
                        }
                        TextButton(onClick = { onSendDirect(state.data) }) {
                            Text(t(language, "Enviar a Daniel", "Send to Daniel"), color = CatrinSuccess)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapsGroundedSourcesBlock(
    sources: List<MapsGroundingSource>,
    onOpenSource: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Required Google Maps text attribution (exact casing, non-localized, 12-16sp sans-serif)
        Text(
            text = "Google Maps",
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            color = CatrinMuted,
            maxLines = 1
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sources, key = { it.uri }) { source ->
                Surface(
                    modifier = Modifier.clickable { onOpenSource(source.uri) },
                    shape = RoundedCornerShape(10.dp),
                    color = CatrinCharcoal.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = source.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinCream
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = CatrinGoldLight,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}
