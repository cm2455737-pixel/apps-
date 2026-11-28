package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarbershopCatalog
import com.example.data.BookedSlot
import com.example.data.DateUtils
import com.example.data.local.ReferralProfileEntity
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppStrings.t
import com.example.ui.BookingFormState
import com.example.ui.components.CatrinDynamicSvgBadge
import com.example.ui.components.CatrinGhostButton
import com.example.ui.components.CatrinGlassCard
import com.example.ui.components.CatrinGoldButton
import com.example.ui.components.CatrinRemoteImage
import com.example.ui.components.CatrinSectionHeader
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinError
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val bookingGoldPalette = listOf(CatrinGoldBright, CatrinGold)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingScreen(
    language: AppLanguage,
    formState: BookingFormState,
    bookedSlots: List<BookedSlot>,
    referralProfile: ReferralProfileEntity? = null,
    onUpdateName: (String) -> Unit,
    onUpdatePhone: (String) -> Unit,
    onSelectService: (String) -> Unit,
    onSelectBarber: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onSelectTime: (String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateReferralCode: (String) -> Unit = {},
    onApplyReferralCode: () -> Unit = {},
    onClearReferralDiscount: () -> Unit = {},
    onTogglePointsRedemption: () -> Unit = {},
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val openDates = remember { DateUtils.upcomingOpenDates(14) }
    val availableTimes = remember(formState.selectedDate) {
        DateUtils.availableTimesForDate(formState.selectedDate)
    }

    fun openCalendarPicker() {
        val cal = Calendar.getInstance()
        try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(formState.selectedDate)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
        }
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(pickedCal.time)
                onSelectDate(iso)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis() - 1000L
        dialog.show()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CatrinSectionHeader(
                    eyebrow = t(language, "Reservación", "Booking"),
                    title = t(language, "Agenda tu cita", "Schedule your visit"),
                    subtitle = t(
                        language,
                        "Disponibilidad en tiempo real. Los horarios ocupados se bloquean automáticamente.",
                        "Real-time chair availability. Booked slots lock automatically."
                    )
                )

                val progress = formState.stepCompletionCount / 4f
                CatrinGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColors = bookingGoldPalette,
                    alpha = 0.88f
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = t(
                                    language,
                                    "Progreso de reserva: ${formState.stepCompletionCount}/4",
                                    "Booking progress: ${formState.stepCompletionCount}/4"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = CatrinGoldLight
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = CatrinGoldBright
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = CatrinGoldBright,
                            trackColor = CatrinCharcoal
                        )
                    }
                }
            }
        }

        // Step 1: Service
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepLabelRow(
                    step = "1",
                    title = t(language, "Elige tu servicio", "Choose your service"),
                    drawableRes = R.drawable.ic_catrin_scissors
                )
                BarbershopCatalog.services.forEach { svc ->
                    val selected = formState.selectedService == svc.name
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) CatrinPanelElevated else CatrinPanel.copy(alpha = 0.84f),
                        animationSpec = tween(220),
                        label = "svc_bg"
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectService(svc.name) }
                            .testTag("booking_service_${svc.name}"),
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) CatrinGoldBright else CatrinLine
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = AppStrings.serviceDisplayName(language, svc.name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CatrinCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${svc.durationLabel} · ${AppStrings.serviceTagline(language, svc.name)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CatrinMuted
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "$${svc.priceUsd}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CatrinGoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(CatrinGoldBright),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = CatrinInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Barber
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepLabelRow(
                    step = "2",
                    title = t(language, "Elige tu barbero", "Choose your barber"),
                    drawableRes = R.drawable.ic_catrin_clipper
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        val selected = formState.selectedBarber == BarbershopCatalog.BARBER_ANY
                        Surface(
                            modifier = Modifier
                                .width(148.dp)
                                .clickable { onSelectBarber(BarbershopCatalog.BARBER_ANY) }
                                .testTag("booking_barber_any"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) CatrinPanelElevated else CatrinPanel.copy(alpha = 0.84f),
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) CatrinGoldBright else CatrinLine
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(CatrinGoldBright.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EventAvailable,
                                        contentDescription = null,
                                        tint = CatrinGoldBright,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Text(
                                    text = t(language, "Sin preferencia", "No preference"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CatrinCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = t(language, "Primer silla libre", "First open chair"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CatrinMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    items(BarbershopCatalog.barbers, key = { it.name }) { barber ->
                        val selected = formState.selectedBarber == barber.name
                        Surface(
                            modifier = Modifier
                                .width(148.dp)
                                .clickable { onSelectBarber(barber.name) }
                                .testTag("booking_barber_${barber.name}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) CatrinPanelElevated else CatrinPanel.copy(alpha = 0.84f),
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) CatrinGoldBright else CatrinLine
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CatrinRemoteImage(
                                    imageUrl = barber.imageUrl,
                                    contentDescription = barber.name,
                                    fallbackLabel = barber.name.take(2).uppercase(),
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = barber.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CatrinCream,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = AppStrings.barberRole(language, barber.name),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CatrinGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Step 3: Date
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepLabelRow(
                        step = "3",
                        title = t(language, "Fecha (Lun – Sáb)", "Date (Mon – Sat)"),
                        drawableRes = R.drawable.ic_catrin_calendar_glow
                    )
                    CatrinGhostButton(
                        text = t(language, "Calendario", "Calendar"),
                        onClick = ::openCalendarPicker,
                        modifier = Modifier.testTag("booking_date_picker_button")
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(openDates, key = { it.first }) { (iso, label) ->
                        val selected = formState.selectedDate == iso
                        Surface(
                            modifier = Modifier
                                .clickable { onSelectDate(iso) }
                                .testTag("booking_date_$iso"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CatrinGoldBright else CatrinPanelElevated,
                            border = BorderStroke(1.dp, if (selected) CatrinGoldBright else CatrinLine)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CatrinInk else CatrinCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = iso,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) CatrinPanel else CatrinMuted
                                )
                            }
                        }
                    }
                }

                if (DateUtils.isSunday(formState.selectedDate)) {
                    Text(
                        text = t(
                            language,
                            "Los domingos la barbería permanece cerrada. Elige de lunes a sábado.",
                            "The barbershop is closed on Sundays. Please pick Monday through Saturday."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatrinError
                    )
                }
            }
        }

        // Step 4: Time slots
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepLabelRow(
                    step = "4",
                    title = t(language, "Horarios disponibles", "Available times"),
                    drawableRes = R.drawable.ic_catrin_calendar_glow
                )

                if (availableTimes.isEmpty()) {
                    CatrinGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColors = bookingGoldPalette,
                        alpha = 0.86f
                    ) {
                        Text(
                            text = t(
                                language,
                                "No quedan horarios disponibles para esta fecha. Selecciona otro día.",
                                "No remaining time slots for this date. Please select another day."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTimes.forEach { slotTime ->
                            val takenBarbers = bookedSlots
                                .filter { it.time == slotTime }
                                .map { it.barber }
                                .toSet()
                            val openCount = (BarbershopCatalog.barberNames.size - takenBarbers.size)
                                .coerceAtLeast(0)
                            val isAvailable = if (formState.selectedBarber == BarbershopCatalog.BARBER_ANY) {
                                openCount > 0
                            } else {
                                formState.selectedBarber !in takenBarbers
                            }
                            val isSelected = formState.selectedTime == slotTime && isAvailable

                            Surface(
                                modifier = Modifier
                                    .clickable(enabled = isAvailable) { onSelectTime(slotTime) }
                                    .testTag("booking_slot_$slotTime"),
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSelected -> CatrinGoldBright
                                    isAvailable -> CatrinPanelElevated
                                    else -> CatrinCharcoal.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isSelected -> CatrinGoldBright
                                        isAvailable -> CatrinLine
                                        else -> Color.White.copy(alpha = 0.08f)
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = slotTime,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (!isAvailable) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = when {
                                            isSelected -> CatrinInk
                                            isAvailable -> CatrinCream
                                            else -> CatrinMuted.copy(alpha = 0.5f)
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when {
                                            !isAvailable -> t(language, "Ocupado", "Taken")
                                            formState.selectedBarber == BarbershopCatalog.BARBER_ANY ->
                                                t(language, "$openCount sillas", "$openCount open")
                                            else -> t(language, "Libre", "Open")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isSelected -> CatrinPanel
                                            isAvailable -> CatrinSuccess
                                            else -> CatrinError.copy(alpha = 0.7f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 5: Client details, Referral/Points Discount & Summary
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepLabelRow(
                    step = "5",
                    title = t(language, "Tus datos, referidos y confirmación", "Your details, referral & confirmation"),
                    drawableRes = R.drawable.ic_catrin_phone_badge
                )

                OutlinedTextField(
                    value = formState.clientName,
                    onValueChange = onUpdateName,
                    label = { Text(t(language, "Tu nombre (opcional)", "Your name (optional)")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = CatrinGoldBright
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CatrinInputBg,
                        unfocusedContainerColor = CatrinInputBg,
                        focusedBorderColor = CatrinGoldBright,
                        unfocusedBorderColor = CatrinLine,
                        focusedTextColor = CatrinCream,
                        unfocusedTextColor = CatrinCream,
                        focusedLabelColor = CatrinGoldLight,
                        unfocusedLabelColor = CatrinMuted
                    )
                )

                OutlinedTextField(
                    value = formState.clientPhone,
                    onValueChange = onUpdatePhone,
                    label = { Text(t(language, "Número de teléfono", "Phone number")) },
                    placeholder = { Text("+52 55 1234 5678", color = CatrinMuted.copy(alpha = 0.7f)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = CatrinGoldBright
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_phone_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CatrinInputBg,
                        unfocusedContainerColor = CatrinInputBg,
                        focusedBorderColor = CatrinGoldBright,
                        unfocusedBorderColor = CatrinLine,
                        focusedTextColor = CatrinCream,
                        unfocusedTextColor = CatrinCream,
                        focusedLabelColor = CatrinGoldLight,
                        unfocusedLabelColor = CatrinMuted
                    )
                )

                OutlinedTextField(
                    value = formState.notes,
                    onValueChange = onUpdateNotes,
                    label = { Text(t(language, "Notas o estilo deseado (opcional)", "Notes or preferred style (optional)")) },
                    supportingText = {
                        Text(
                            text = "${formState.notes.length}/200",
                            color = CatrinMuted
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_notes_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CatrinInputBg,
                        unfocusedContainerColor = CatrinInputBg,
                        focusedBorderColor = CatrinGoldBright,
                        unfocusedBorderColor = CatrinLine,
                        focusedTextColor = CatrinCream,
                        unfocusedTextColor = CatrinCream,
                        focusedLabelColor = CatrinGoldLight,
                        unfocusedLabelColor = CatrinMuted
                    )
                )

                // Referral Code & Loyalty Points Redemption Card
                val pointsBalance = referralProfile?.pointsBalance ?: 0
                CatrinGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColors = bookingGoldPalette,
                    alpha = 0.88f
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = CatrinGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = t(language, "CÓDIGO DE REFERIDO O PUNTOS", "REFERRAL CODE OR POINTS"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CatrinGoldBright
                                )
                            }
                            Text(
                                text = "$pointsBalance pts",
                                style = MaterialTheme.typography.labelMedium,
                                color = CatrinGoldLight,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = formState.referralCodeInput,
                                onValueChange = onUpdateReferralCode,
                                label = { Text(t(language, "Código amigo (CATRIN-XXXX)", "Friend code (CATRIN-XXXX)")) },
                                singleLine = true,
                                enabled = !formState.redeemPointsSelected,
                                trailingIcon = {
                                    if (formState.appliedReferralCode != null || formState.referralCodeInput.isNotBlank()) {
                                        IconButton(onClick = onClearReferralDiscount) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = t(language, "Limpiar código", "Clear code"),
                                                tint = CatrinMuted
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("booking_referral_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CatrinInputBg,
                                    unfocusedContainerColor = CatrinInputBg,
                                    focusedBorderColor = CatrinGoldBright,
                                    unfocusedBorderColor = CatrinLine,
                                    focusedTextColor = CatrinCream,
                                    unfocusedTextColor = CatrinCream,
                                    focusedLabelColor = CatrinGoldLight,
                                    unfocusedLabelColor = CatrinMuted
                                )
                            )
                            CatrinGhostButton(
                                text = t(language, "Aplicar", "Apply"),
                                onClick = onApplyReferralCode,
                                modifier = Modifier.testTag("apply_referral_button")
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePointsRedemption() }
                                .testTag("redeem_points_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (formState.redeemPointsSelected) CatrinGoldBright.copy(alpha = 0.16f) else CatrinCharcoal,
                            border = BorderStroke(
                                1.dp,
                                if (formState.redeemPointsSelected) CatrinGoldBright else CatrinLine
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stars,
                                        contentDescription = null,
                                        tint = CatrinGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = t(
                                            language,
                                            "Canjear ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD})",
                                            "Redeem ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD})"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CatrinCream
                                    )
                                }
                                Text(
                                    text = if (formState.redeemPointsSelected) {
                                        t(language, "Activo", "Active")
                                    } else {
                                        "$pointsBalance/${BarbershopCatalog.POINTS_REDEMPTION_COST}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (formState.redeemPointsSelected) CatrinSuccess else CatrinGoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!formState.referralFeedback.isNullOrBlank()) {
                            Text(
                                text = formState.referralFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = CatrinSuccess
                            )
                        }
                        if (!formState.referralError.isNullOrBlank()) {
                            Text(
                                text = formState.referralError,
                                style = MaterialTheme.typography.bodySmall,
                                color = CatrinError
                            )
                        }
                    }
                }

                // Booking Summary Card
                val selectedCatalogService = BarbershopCatalog.serviceByName(formState.selectedService)
                val basePrice = selectedCatalogService?.priceUsd?.toLong() ?: 0L
                val effectiveDiscount = if (selectedCatalogService != null) {
                    formState.discountUsd.coerceIn(0L, basePrice)
                } else 0L
                val finalTotal = (basePrice - effectiveDiscount).coerceAtLeast(0L)

                CatrinGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColors = bookingGoldPalette,
                    alpha = 0.90f
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t(language, "RESUMEN DE CITA", "BOOKING SUMMARY"),
                            style = MaterialTheme.typography.labelLarge,
                            color = CatrinGoldLight
                        )
                        SummaryRow(
                            label = t(language, "Teléfono", "Phone"),
                            value = formState.clientPhone.ifBlank { t(language, "Sin capturar", "Missing") }
                        )
                        SummaryRow(
                            label = t(language, "Servicio", "Service"),
                            value = selectedCatalogService?.let {
                                "${AppStrings.serviceDisplayName(language, it.name)} ($${it.priceUsd} · ${it.durationLabel})"
                            } ?: t(language, "Sin seleccionar", "Not selected")
                        )
                        SummaryRow(
                            label = t(language, "Barbero", "Barber"),
                            value = if (formState.selectedBarber == BarbershopCatalog.BARBER_ANY) {
                                t(language, "Sin preferencia", "No preference")
                            } else formState.selectedBarber
                        )
                        SummaryRow(
                            label = t(language, "Fecha y hora", "Date & time"),
                            value = "${DateUtils.formatShortSpanish(formState.selectedDate)} · ${
                                formState.selectedTime.ifBlank { "--:--" }
                            }"
                        )
                        if (effectiveDiscount > 0L) {
                            val labelTag = formState.appliedReferralCode
                                ?: if (formState.redeemPointsSelected) "PTS-${BarbershopCatalog.POINTS_REDEMPTION_COST}" else ""
                            SummaryRow(
                                label = t(language, "Descuento ($labelTag)", "Discount ($labelTag)"),
                                value = "-$$effectiveDiscount",
                                valueColor = CatrinSuccess
                            )
                        }
                        if (selectedCatalogService != null) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = CatrinLine
                            )
                            SummaryRow(
                                label = t(language, "Total a pagar", "Final Total"),
                                value = "$$finalTotal",
                                valueColor = CatrinGoldLight,
                                bold = true
                            )
                        }
                    }
                }

                if (!formState.errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CatrinError.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CatrinError.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = formState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinError,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                CatrinGoldButton(
                    text = t(language, "Confirmar cita y generar QR", "Confirm booking & generate QR"),
                    onClick = onSubmit,
                    loading = formState.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_submit_button")
                )

                Spacer(Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun StepLabelRow(
    step: String,
    title: String,
    @DrawableRes drawableRes: Int
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(CatrinGoldBright.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelLarge,
                color = CatrinGoldLight,
                fontWeight = FontWeight.Bold
            )
        }
        CatrinDynamicSvgBadge(
            drawableRes = drawableRes,
            contentDescription = null,
            badgeSize = 30.dp,
            iconSize = 17.dp,
            glowColors = bookingGoldPalette,
            animate = false
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = CatrinCream
        )
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = CatrinCream,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = CatrinMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
