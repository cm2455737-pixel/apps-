package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.BarbershopCatalog
import com.example.data.ShopLocation
import com.example.data.local.ReferralEventEntity
import com.example.data.local.ReferralProfileEntity
import com.example.ui.AppLanguage
import com.example.ui.AppStrings.t
import com.example.ui.components.CatrinDynamicSvgBadge
import com.example.ui.components.CatrinGhostButton
import com.example.ui.components.CatrinGlassCard
import com.example.ui.components.CatrinGoldButton
import com.example.ui.components.CatrinSectionHeader
import com.example.ui.components.ShopLocationMapCard
import com.example.ui.components.openShopInGoogleMaps
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanelElevated
import com.example.ui.theme.CatrinSuccess
import com.example.ui.theme.CatrinWarmGray

@Composable
fun ContactScreen(
    language: AppLanguage,
    selectedShop: ShopLocation,
    userCoordinates: Pair<Double, Double>?,
    referralProfile: ReferralProfileEntity?,
    referralEvents: List<ReferralEventEntity>,
    onSelectShop: (ShopLocation) -> Unit,
    onLocationResolved: (Double, Double) -> Unit,
    onAskMapsAi: () -> Unit,
    onOpenInstagram: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit,
    onGoToBooking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var zoomedPhotoRes by remember { mutableStateOf<Int?>(null) }

    zoomedPhotoRes?.let { resId ->
        Dialog(onDismissRequest = { zoomedPhotoRes = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CatrinCharcoal,
                border = BorderStroke(1.dp, CatrinGoldBright)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = t(language, "Foto de Catrin Men's Barber Shop", "Catrin Men's Barber Shop photo"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(
                        text = t(language, selectedShop.titleEs, selectedShop.titleEn),
                        style = MaterialTheme.typography.titleMedium,
                        color = CatrinGoldLight
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            CatrinSectionHeader(
                eyebrow = t(language, "Contacto & Sede", "Contact & Studio"),
                title = t(language, "Puerto Peñasco, Son.", "Puerto Peñasco Studio"),
                subtitle = t(
                    language,
                    "Visualiza nuestra ubicación exacta en Google Maps y traza tu ruta desde tu GPS.",
                    "View our live Google Maps pin in Puerto Peñasco and launch turn-by-turn GPS directions."
                ),
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        item {
            ShopLocationMapCard(
                language = language,
                selectedShop = selectedShop,
                userCoordinates = userCoordinates,
                onSelectShop = onSelectShop,
                onLocationResolved = onLocationResolved,
                onAskMapsAi = onAskMapsAi,
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        item {
            CatrinGlassCard(
                modifier = Modifier.widthIn(max = 800.dp),
                accentColors = listOf(CatrinGoldBright, CatrinGold),
                alpha = 0.88f
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = t(language, "FOTOS DEL LOCAL (PUERTO PEÑASCO)", "STUDIO PHOTOS (PUERTO PEÑASCO)"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldBright
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("contact_shop_photos_strip")
                    ) {
                        items(BarbershopCatalog.shopPhotos) { photoRes ->
                            Surface(
                                modifier = Modifier
                                    .width(144.dp)
                                    .height(104.dp)
                                    .clickable { zoomedPhotoRes = photoRes },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CatrinLine)
                            ) {
                                Image(
                                    painter = painterResource(id = photoRes),
                                    contentDescription = t(language, "Foto de Catrin Men's Barber Shop", "Catrin Men's Barber Shop photo"),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Studio Details & Direct Actions Card
        item {
            CatrinGlassCard(
                modifier = Modifier.widthIn(max = 800.dp),
                accentColors = listOf(CatrinGoldBright, CatrinGold),
                alpha = 0.88f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = t(language, "INFORMACIÓN DE LA SUCURSAL", "STUDIO INFORMATION"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldBright
                    )

                    ContactDetailRow(
                        icon = Icons.Default.LocationOn,
                        label = t(language, "Dirección", "Address"),
                        value = selectedShop.address,
                        onClick = { openShopInGoogleMaps(context, selectedShop) }
                    )
                    if (selectedShop.mapsUrl.isNotBlank()) {
                        ContactDetailRow(
                            icon = Icons.Default.OpenInNew,
                            label = "Google Maps",
                            value = selectedShop.mapsUrl,
                            onClick = { openShopInGoogleMaps(context, selectedShop) }
                        )
                    }
                    ContactDetailRow(
                        icon = Icons.Default.Schedule,
                        label = t(language, "Horario", "Hours"),
                        value = t(language, selectedShop.hoursEs, selectedShop.hoursEn)
                    )
                    ContactDetailRow(
                        icon = Icons.Default.Call,
                        label = t(language, "Teléfono", "Phone"),
                        value = selectedShop.phone,
                        onClick = {
                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${selectedShop.phone}"))
                            context.startActivity(dial)
                        }
                    )
                    if (selectedShop.ratingLabel.isNotBlank()) {
                        ContactDetailRow(
                            icon = Icons.Default.Star,
                            label = t(language, "Calificación", "Rating"),
                            value = selectedShop.ratingLabel
                        )
                    }
                    val amenitiesText = t(language, selectedShop.amenitiesEs, selectedShop.amenitiesEn)
                    if (amenitiesText.isNotBlank()) {
                        ContactDetailRow(
                            icon = Icons.Default.Verified,
                            label = t(language, "Comodidades y pagos", "Amenities & payments"),
                            value = amenitiesText
                        )
                    }

                    HorizontalDivider(color = CatrinLine)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CatrinGhostButton(
                            text = BarbershopCatalog.INSTAGRAM_HANDLE,
                            onClick = onOpenInstagram,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("contact_instagram_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    tint = CatrinGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        CatrinGoldButton(
                            text = t(language, "Reservar aquí", "Book Here"),
                            onClick = onGoToBooking,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("contact_book_button")
                        )
                    }
                }
            }
        }

        // Referral & Loyalty Card inside Contact
        item {
            val inviteCode = referralProfile?.inviteCode ?: "CATRIN-VIP"
            val pointsBalance = referralProfile?.pointsBalance ?: 0
            val totalInvites = referralProfile?.totalInvites ?: 0

            CatrinGlassCard(
                modifier = Modifier.widthIn(max = 800.dp),
                accentColors = listOf(CatrinGoldBright, CatrinGold),
                alpha = 0.90f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CatrinDynamicSvgBadge(
                                drawableRes = R.drawable.ic_catrin_qr_shield,
                                contentDescription = null,
                                badgeSize = 38.dp,
                                iconSize = 20.dp,
                                glowColors = listOf(CatrinGoldBright, CatrinGold)
                            )
                            Column {
                                Text(
                                    text = t(language, "INVITA Y GANA PUNTOS", "REFER A FRIEND & EARN"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CatrinGoldBright
                                )
                                Text(
                                    text = t(
                                        language,
                                        "-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD} para tu amigo · +${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts para ti",
                                        "-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD} off for your friend · +${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts for you"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CatrinMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CatrinGoldBright.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "$pointsBalance pts",
                                style = MaterialTheme.typography.titleMedium,
                                color = CatrinGoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CatrinCharcoal,
                        border = BorderStroke(1.dp, CatrinLine)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = t(language, "Tu código personal", "Your personal code"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CatrinMuted
                                )
                                Text(
                                    text = inviteCode,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = CatrinGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("contact_invite_code_text")
                                )
                            }
                            Text(
                                text = t(
                                    language,
                                    "$totalInvites invitados",
                                    "$totalInvites referred"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = CatrinSuccess
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CatrinGhostButton(
                            text = t(language, "Copiar código", "Copy Code"),
                            onClick = { onCopyCode(inviteCode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("contact_copy_invite_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = CatrinGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        CatrinGoldButton(
                            text = t(language, "Invitar amigo", "Share Invite"),
                            onClick = { onShareCode(inviteCode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("contact_share_invite_button")
                        )
                    }

                    if (referralEvents.isNotEmpty()) {
                        HorizontalDivider(color = CatrinLine)
                        Text(
                            text = t(language, "Actividad reciente de puntos", "Recent points activity"),
                            style = MaterialTheme.typography.labelSmall,
                            color = CatrinGoldBright
                        )
                        referralEvents.take(3).forEach { ev ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ev.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CatrinWarmGray,
                                    modifier = Modifier.weight(1f)
                                )
                                val deltaText = if (ev.pointsDelta >= 0) "+${ev.pointsDelta} pts" else "${ev.pointsDelta} pts"
                                Text(
                                    text = deltaText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ev.pointsDelta >= 0) CatrinSuccess else CatrinGoldBright,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cancellation policy
        item {
            CatrinGlassCard(
                modifier = Modifier.widthIn(max = 800.dp),
                accentColors = listOf(CatrinGoldBright, CatrinGold),
                alpha = 0.86f
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = t(language, "POLÍTICA DE RESERVACIÓN", "CANCELLATION POLICY"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldBright
                    )
                    Text(
                        text = t(
                            language,
                            "Quien no avise ni se presente pagará el monto total del servicio perdido. Cancela al menos 3 horas antes para reasignar tu cita.",
                            "No-shows without notice are charged the full service amount. Please cancel at least 3 hours in advance so we can reassign your slot."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatrinMuted
                    )
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun ContactDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    } else {
        Modifier.fillMaxWidth()
    }
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CatrinGoldBright,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = CatrinMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (onClick != null) CatrinGoldLight else CatrinCream
            )
        }
    }
}
