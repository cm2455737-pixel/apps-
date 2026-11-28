package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.DateUtils
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppStrings.t
import com.example.ui.UiState
import com.example.ui.components.CatrinDynamicSvgBadge
import com.example.ui.components.CatrinGhostButton
import com.example.ui.components.CatrinGlassCard
import com.example.ui.components.CatrinGoldButton
import com.example.ui.components.CatrinSectionHeader
import com.example.ui.components.QrPassCard
import com.example.data.local.AiHistoryEntity
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinError
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInputBg
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanel
import com.example.ui.theme.CatrinSuccess
import com.example.ui.theme.CatrinWarmGray
import androidx.compose.material.icons.filled.Storage

@Composable
fun AppointmentsScreen(
    language: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    companionUrl: String,
    companionStatus: String?,
    cachedBookingsCount: Int = 0,
    aiHistoryRecords: List<AiHistoryEntity> = emptyList(),
    onClearAiHistory: () -> Unit = {},
    onUpdateCompanionUrl: (String) -> Unit,
    onTestCompanion: () -> Unit,
    onSyncBookingToCompanion: (Booking) -> Unit,
    onExportJson: (List<Booking>) -> String,
    onCancelBooking: (Booking) -> Unit,
    onCopySummary: (String) -> Unit,
    onOpenInstagram: () -> Unit,
    onGoToBooking: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bookingToCancel by remember { mutableStateOf<Booking?>(null) }

    bookingToCancel?.let { target ->
        AlertDialog(
            onDismissRequest = { bookingToCancel = null },
            containerColor = CatrinPanel.copy(alpha = 0.96f),
            titleContentColor = CatrinGoldLight,
            textContentColor = CatrinCream,
            title = {
                Text(t(language, "Cancelar cita", "Cancel appointment"))
            },
            text = {
                Text(
                    t(
                        language,
                        "¿Seguro que quieres cancelar ${AppStrings.serviceDisplayName(language, target.serviceName)} el ${target.date} a las ${target.time}? Se liberará el horario.",
                        "Are you sure you want to cancel ${AppStrings.serviceDisplayName(language, target.serviceName)} on ${target.date} at ${target.time}? The slot will be released."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelBooking(target)
                        bookingToCancel = null
                    },
                    modifier = Modifier.testTag("confirm_cancel_booking_button")
                ) {
                    Text(t(language, "Sí, cancelar", "Yes, cancel"), color = CatrinError)
                }
            },
            dismissButton = {
                TextButton(onClick = { bookingToCancel = null }) {
                    Text(t(language, "Volver", "Keep"), color = CatrinMuted)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            CatrinSectionHeader(
                eyebrow = t(language, "Mis citas", "My appointments"),
                title = t(language, "Historial y pases QR", "Bookings & QR passes"),
                subtitle = t(
                    language,
                    "Tus citas por teléfono con pase QR de llegada, base SQLite y exportación JSON.",
                    "Your phone bookings with check-in QR passes, SQLite storage, and JSON export."
                ),
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        when (bookingsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CatrinGoldBright)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 800.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CatrinError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CatrinError.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = bookingsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinError,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val bookings = bookingsState.data
                if (bookings.isEmpty()) {
                    item {
                        CatrinGlassCard(
                            modifier = Modifier
                                .widthIn(max = 800.dp)
                                .fillMaxWidth(),
                            accentColors = listOf(CatrinGoldBright, CatrinGold),
                            alpha = 0.88f
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CatrinDynamicSvgBadge(
                                    drawableRes = R.drawable.ic_catrin_calendar_glow,
                                    contentDescription = null,
                                    badgeSize = 54.dp,
                                    iconSize = 30.dp,
                                    glowColors = listOf(CatrinGoldBright, CatrinGold)
                                )
                                Text(
                                    text = t(
                                        language,
                                        "Aún no tienes citas reservadas.",
                                        "You have no appointments booked yet."
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CatrinCream,
                                    textAlign = TextAlign.Center
                                )
                                CatrinGoldButton(
                                    text = t(language, "Agendar primera cita", "Book first appointment"),
                                    onClick = onGoToBooking,
                                    modifier = Modifier.testTag("empty_book_cta")
                                )
                            }
                        }
                    }
                } else {
                    items(bookings, key = { it.id }) { booking ->
                        AppointmentCard(
                            language = language,
                            booking = booking,
                            onCopySummary = { onCopySummary(booking.formatInstagramSummary()) },
                            onOpenInstagram = onOpenInstagram,
                            onRequestCancel = { bookingToCancel = booking },
                            modifier = Modifier.widthIn(max = 800.dp)
                        )
                    }
                }

                item {
                    CompanionJsonCard(
                        language = language,
                        bookings = bookings,
                        companionUrl = companionUrl,
                        companionStatus = companionStatus,
                        onUpdateCompanionUrl = onUpdateCompanionUrl,
                        onTestCompanion = onTestCompanion,
                        onSyncBookingToCompanion = onSyncBookingToCompanion,
                        onExportJson = onExportJson,
                        onCopyJson = onCopySummary,
                        modifier = Modifier.widthIn(max = 800.dp)
                    )
                }

                item {
                    LocalSqliteCacheCard(
                        language = language,
                        cachedBookingsCount = cachedBookingsCount,
                        aiHistoryRecords = aiHistoryRecords,
                        onClearAiHistory = onClearAiHistory,
                        onCopyRecord = onCopySummary,
                        modifier = Modifier.widthIn(max = 800.dp)
                    )
                    Spacer(Modifier.height(72.dp))
                }
            }
        }
    }
}

@Composable
private fun AppointmentCard(
    language: AppLanguage,
    booking: Booking,
    onCopySummary: () -> Unit,
    onOpenInstagram: () -> Unit,
    onRequestCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showQr by remember { mutableStateOf(false) }
    val status = booking.bookingStatus()
    val isPending = status == BookingStatus.PENDING
    val qrPayload = remember(booking) {
        "catrin://checkin?folio=${booking.id}&name=${booking.clientName}&phone=${booking.clientPhone.orEmpty()}&service=${booking.serviceName}&barber=${booking.barber}&date=${booking.date}&time=${booking.time}"
    }

    CatrinGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("appointment_card_${booking.id}"),
        accentColors = if (isPending) {
            listOf(CatrinGoldBright, CatrinGold)
        } else {
            listOf(CatrinError, CatrinMuted)
        },
        alpha = 0.88f
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatrinDynamicSvgBadge(
                        drawableRes = R.drawable.ic_catrin_qr_shield,
                        contentDescription = null,
                        badgeSize = 38.dp,
                        iconSize = 20.dp,
                        glowColors = if (isPending) {
                            listOf(CatrinGoldBright, CatrinGold)
                        } else {
                            listOf(CatrinError, CatrinMuted)
                        },
                        animate = false
                    )
                    Column {
                        Text(
                            text = AppStrings.serviceDisplayName(language, booking.serviceName),
                            style = MaterialTheme.typography.titleLarge,
                            color = CatrinCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${DateUtils.formatShortSpanish(booking.date)} · ${booking.time} · ${booking.duration}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinGoldBright
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isPending) CatrinSuccess.copy(alpha = 0.16f) else CatrinError.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (isPending) CatrinSuccess.copy(alpha = 0.55f) else CatrinError.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = if (isPending) t(language, "Pendiente", "Pending") else t(language, "Cancelada", "Cancelled"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPending) CatrinSuccess else CatrinError,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = CatrinLine.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t(language, "Barbero: ", "Barber: ") + if (booking.anyBarber) {
                        "${booking.barber} (${t(language, "asignado", "assigned")})"
                    } else booking.barber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatrinWarmGray
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (booking.discountUsd > 0L) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CatrinSuccess.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CatrinSuccess.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "-$${booking.discountUsd}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CatrinSuccess,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "$${booking.price}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CatrinGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = CatrinGoldBright,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = buildString {
                        append(booking.clientName)
                        if (!booking.clientPhone.isNullOrBlank()) {
                            append(" · ")
                            append(booking.clientPhone)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatrinWarmGray
                )
            }

            if (!booking.notes.isNullOrBlank()) {
                Text(
                    text = t(language, "Notas: ", "Notes: ") + booking.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatrinMuted
                )
            }

            Text(
                text = if (!booking.promoCodeUsed.isNullOrBlank()) {
                    "Folio: ${booking.id} · ${booking.promoCodeUsed}"
                } else {
                    "Folio: ${booking.id}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = CatrinMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatrinGhostButton(
                    text = if (showQr) t(language, "Ocultar QR", "Hide QR") else t(language, "Pase QR", "QR Pass"),
                    onClick = { showQr = !showQr },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_qr_${booking.id}"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                CatrinGhostButton(
                    text = t(language, "Copiar IG", "Copy IG"),
                    onClick = onCopySummary,
                    modifier = Modifier.weight(1f),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = CatrinGoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatrinGhostButton(
                    text = "Instagram",
                    onClick = onOpenInstagram,
                    modifier = Modifier.weight(1f),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                if (isPending) {
                    CatrinGhostButton(
                        text = t(language, "Cancelar", "Cancel"),
                        onClick = onRequestCancel,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_booking_${booking.id}"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = null,
                                tint = CatrinError,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            AnimatedVisibility(visible = showQr) {
                QrPassCard(
                    payload = qrPayload,
                    title = t(language, "Pase QR de Llegada", "Check-In QR Pass"),
                    subtitle = "${booking.clientName} · ${booking.date} ${booking.time} · ${booking.barber}",
                    qrSize = 156.dp
                )
            }
        }
    }
}

@Composable
private fun CompanionJsonCard(
    language: AppLanguage,
    bookings: List<Booking>,
    companionUrl: String,
    companionStatus: String?,
    onUpdateCompanionUrl: (String) -> Unit,
    onTestCompanion: () -> Unit,
    onSyncBookingToCompanion: (Booking) -> Unit,
    onExportJson: (List<Booking>) -> String,
    onCopyJson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    CatrinGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColors = listOf(CatrinGoldBright, CatrinGold),
        alpha = 0.86f
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("companion_backend_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DataObject,
                        contentDescription = null,
                        tint = CatrinGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = t(language, "BACKEND JSON · NODE.JS / PYTHON", "JSON BACKEND · NODE.JS / PYTHON"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldLight
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = CatrinGoldBright
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = t(
                            language,
                            "Compatible con server.js (Node.js), app.py (Python Flask) y bookings.json incluidos en /companion-server.",
                            "Compatible with server.js (Node.js), app.py (Python Flask), and bookings.json included in /companion-server."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatrinMuted
                    )

                    CatrinGhostButton(
                        text = t(language, "Copiar bookings.json", "Copy bookings.json"),
                        onClick = { onCopyJson(onExportJson(bookings)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_bookings_json_button"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    OutlinedTextField(
                        value = companionUrl,
                        onValueChange = onUpdateCompanionUrl,
                        label = { Text(t(language, "URL del servidor local", "Companion server URL")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CatrinInputBg,
                            unfocusedContainerColor = CatrinInputBg,
                            focusedBorderColor = CatrinGoldBright,
                            unfocusedBorderColor = CatrinLine,
                            focusedTextColor = CatrinCream,
                            unfocusedTextColor = CatrinCream
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatrinGhostButton(
                            text = t(language, "Probar /api/health", "Test /api/health"),
                            onClick = onTestCompanion,
                            modifier = Modifier.weight(1f)
                        )
                        val latestPending = bookings.firstOrNull { it.bookingStatus() == BookingStatus.PENDING }
                        if (latestPending != null) {
                            CatrinGoldButton(
                                text = t(language, "Sincronizar", "Sync"),
                                onClick = { onSyncBookingToCompanion(latestPending) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (!companionStatus.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = CatrinSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = companionStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CatrinWarmGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalSqliteCacheCard(
    language: AppLanguage,
    cachedBookingsCount: Int,
    aiHistoryRecords: List<AiHistoryEntity>,
    onClearAiHistory: () -> Unit,
    onCopyRecord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    CatrinGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColors = listOf(CatrinGoldBright, CatrinGold),
        alpha = 0.86f
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("local_sqlite_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = CatrinGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = t(
                            language,
                            "BASE SQL LOCAL (ROOM SQLITE) · $cachedBookingsCount citas / ${aiHistoryRecords.size} IA",
                            "LOCAL SQL DB (ROOM SQLITE) · $cachedBookingsCount bookings / ${aiHistoryRecords.size} AI"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldLight
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = CatrinGoldBright
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = t(
                            language,
                            "Base SQLite local para citas por teléfono offline y registro de chats/transcripciones Gemini.",
                            "Local SQLite database for offline phone bookings and Gemini chat/transcription logs."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinMuted
                    )

                    if (aiHistoryRecords.isNotEmpty()) {
                        aiHistoryRecords.take(5).forEach { record ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCopyRecord(record.response) },
                                shape = RoundedCornerShape(10.dp),
                                color = CatrinPanel.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, CatrinLine)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${record.kind} · ${record.modelId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CatrinGoldBright
                                    )
                                    Text(
                                        text = record.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CatrinGoldLight,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = record.response,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CatrinCream,
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        CatrinGhostButton(
                            text = t(language, "Limpiar historial SQLite IA", "Clear SQLite AI history"),
                            onClick = onClearAiHistory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_sqlite_ai_history_button")
                        )
                    } else {
                        Text(
                            text = t(
                                language,
                                "Aún no hay conversaciones o transcripciones guardadas en SQLite.",
                                "No AI conversations or transcripts stored in SQLite yet."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinWarmGray
                        )
                    }
                }
            }
        }
    }
}
