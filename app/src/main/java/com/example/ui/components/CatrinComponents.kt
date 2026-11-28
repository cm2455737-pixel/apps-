package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.BarbershopCatalog
import com.example.data.Booking
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppStrings.t
import com.example.ui.DanielMessage
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldDeep
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinInputBg
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanel
import com.example.ui.theme.CatrinPanelElevated

@Composable
fun CatrinGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    accentColors: List<Color> = listOf(CatrinGoldBright, CatrinGold),
    alpha: Float = 0.88f,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val primaryAccent = accentColors.firstOrNull() ?: CatrinGoldBright
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            primaryAccent.copy(alpha = 0.42f),
            CatrinGold.copy(alpha = 0.20f)
        )
    )
    val glassBg = Brush.verticalGradient(
        colors = listOf(
            CatrinPanelElevated.copy(alpha = alpha),
            CatrinPanel.copy(alpha = (alpha + 0.08f).coerceAtMost(0.98f))
        )
    )
    val clickableModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = clickableModifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(0.9.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassBg),
            content = content
        )
    }
}

@Composable
fun CatrinDynamicSvgBadge(
    @DrawableRes drawableRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 42.dp,
    iconSize: Dp = 24.dp,
    glowColors: List<Color> = listOf(CatrinGoldBright, CatrinGold),
    animate: Boolean = false
) {
    val primary = glowColors.firstOrNull() ?: CatrinGoldBright

    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.16f),
                        CatrinCharcoal
                    )
                )
            )
            .border(1.dp, primary.copy(alpha = 0.48f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun CatrinEntranceMotion(
    visible: Boolean = true,
    content: @Composable () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) shown = true
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(340)) + slideInVertically(
            animationSpec = tween(380, easing = FastOutSlowInEasing),
            initialOffsetY = { it / 8 }
        )
    ) {
        content()
    }
}

@Composable
fun CatrinGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 440f),
        label = "gold_btn_scale"
    )

    val buttonBrush = Brush.linearGradient(
        colors = if (enabled) {
            listOf(CatrinGoldLight, CatrinGoldBright, CatrinGold)
        } else {
            listOf(CatrinGoldDeep.copy(alpha = 0.45f), CatrinGoldDeep.copy(alpha = 0.35f))
        }
    )

    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(buttonBrush),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = CatrinInk,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = CatrinMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = CatrinInk,
                strokeWidth = 2.2.dp
            )
        } else {
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CatrinGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 440f),
        label = "ghost_btn_scale"
    )

    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CatrinPanelElevated.copy(alpha = 0.78f),
            contentColor = CatrinCream
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CatrinEyebrowBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = CatrinPanelElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CatrinGoldBright)
            )
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = CatrinGoldLight
            )
        }
    }
}

@Composable
fun CatrinSectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    centered: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = CatrinGoldBright,
            letterSpacing = 2.4.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = CatrinCream,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinMuted,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start
            )
        }
    }
}

@Composable
fun CatrinTopBar(
    clientLabel: String?,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CatrinInk.copy(alpha = 0.94f)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                CatrinGoldBright.copy(alpha = 0.72f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_catrin_logo),
                            contentDescription = "Catrin Men's Barbershop",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column {
                        Text(
                            text = "CATRIN MEN'S",
                            style = MaterialTheme.typography.titleMedium,
                            color = CatrinCream,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_catrin_scissors),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "BARBERSHOP",
                                style = MaterialTheme.typography.labelSmall,
                                color = CatrinGoldBright,
                                letterSpacing = 2.0.sp
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clickable(onClick = onToggleLanguage)
                            .testTag("language_toggle_button"),
                        shape = RoundedCornerShape(50),
                        color = CatrinPanelElevated,
                        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES) "ES / EN" else "EN / ES",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatrinGoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    if (!clientLabel.isNullOrBlank()) {
                        Text(
                            text = clientLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = onSignOutClick,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = t(language, "Cerrar sesión", "Sign out"),
                            tint = CatrinGoldBright
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = CatrinLine
            )
        }
    }
}

@Composable
fun CatrinRemoteImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackLabel: String = "CM",
    @DrawableRes drawableRes: Int? = null
) {
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        return
    }
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(imageUrl)
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(CatrinPanelElevated, CatrinCharcoal))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_catrin_scissors),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CatrinPanelElevated, CatrinInk)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_catrin_scissors),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fallbackLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldLight
                    )
                }
            }
        }
    )
}

@Composable
fun BookingConfirmationDialog(
    language: AppLanguage,
    booking: Booking,
    onCopyDetails: (String) -> Unit,
    onOpenInstagram: () -> Unit,
    onViewAppointments: () -> Unit,
    onDismiss: () -> Unit
) {
    val summaryText = remember(booking) { booking.formatInstagramSummary() }
    val qrPayload = remember(booking) {
        "catrin://checkin?folio=${booking.id}&name=${booking.clientName}&service=${booking.serviceName}&barber=${booking.barber}&date=${booking.date}&time=${booking.time}"
    }
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CatrinPanel,
        titleContentColor = CatrinGoldLight,
        textContentColor = CatrinCream,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CatrinEyebrowBadge(text = t(language, "Cita guardada", "Appointment saved"))
                Text(
                    text = t(language, "Pase QR y solicitud", "QR Pass & Request"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CatrinCream
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QrCodeCanvas(content = qrPayload, size = 148.dp)
                Text(
                    text = t(
                        language,
                        "Presenta este QR al llegar. Folio: ${booking.id}",
                        "Show this QR code on arrival. Folio: ${booking.id}"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CatrinGoldLight,
                    textAlign = TextAlign.Center
                )
                if (booking.discountUsd > 0L) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CatrinGoldBright.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = t(
                                language,
                                "Descuento aplicado: -$${booking.discountUsd} · Total $${booking.price}",
                                "Discount applied: -$${booking.discountUsd} · Total $${booking.price}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = CatrinGoldLight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CatrinInk,
                    border = BorderStroke(1.dp, CatrinLine)
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatrinCream,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatrinGhostButton(
                    text = if (copied) {
                        t(language, "¡Detalles copiados!", "Details copied!")
                    } else {
                        t(language, "Copiar detalles", "Copy details")
                    },
                    onClick = {
                        onCopyDetails(summaryText)
                        copied = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_booking_details_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                CatrinGoldButton(
                    text = t(language, "Ir a Instagram", "Open Instagram"),
                    onClick = onOpenInstagram,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_instagram_dialog_button")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onViewAppointments) {
                        Text(t(language, "Ver mis citas", "My appointments"), color = CatrinGoldBright)
                    }
                    TextButton(onClick = onDismiss) {
                        Text(t(language, "Cerrar", "Close"), color = CatrinMuted)
                    }
                }
            }
        }
    )
}
