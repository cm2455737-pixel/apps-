package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarberService
import com.example.data.BarbershopCatalog
import com.example.data.ShopLocation
import com.example.data.local.ReferralProfileEntity
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppStrings.t
import com.example.ui.components.CatrinDynamicSvgBadge
import com.example.ui.components.CatrinEntranceMotion
import com.example.ui.components.CatrinEyebrowBadge
import com.example.ui.components.CatrinGhostButton
import com.example.ui.components.CatrinGlassCard
import com.example.ui.components.CatrinGoldButton
import com.example.ui.components.CatrinRemoteImage
import com.example.ui.components.CatrinSectionHeader
import com.example.ui.components.QrPassCard
import com.example.ui.components.launchDirectionsToShop
import com.example.ui.components.openShopInGoogleMaps
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanel
import com.example.ui.theme.CatrinWarmGray
import com.example.widget.CatrinWidgetUpdater

private val obsidianGoldPalette = listOf(CatrinGoldBright, CatrinGold)

@Composable
fun HomeScreen(
    language: AppLanguage,
    selectedShop: ShopLocation,
    userCoordinates: Pair<Double, Double>?,
    referralProfile: ReferralProfileEntity?,
    onBookNowClick: () -> Unit,
    onSelectServiceToBook: (String) -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToContact: () -> Unit,
    onOpenInstagram: () -> Unit,
    onCopyReferralCode: (String) -> Unit,
    onShareReferralCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            CatrinEntranceMotion {
                HeroBannerCard(
                    language = language,
                    selectedShop = selectedShop,
                    onBookNowClick = onBookNowClick,
                    onNavigateToStudio = onNavigateToStudio,
                    onOpenInstagram = onOpenInstagram,
                    onOpenMaps = { openShopInGoogleMaps(context, selectedShop) },
                    modifier = Modifier.widthIn(max = 800.dp)
                )
            }
        }

        item {
            CatrinSectionHeader(
                eyebrow = t(language, "Servicios", "Services"),
                title = t(language, "Descubre tu estilo insignia", "Discover your signature style"),
                subtitle = t(
                    language,
                    "Cada corte combina precisión, estilo y expresión personal. Elige tu servicio y reserva tu momento.",
                    "Every cut blends precision, style, and personal expression. Choose your service and book your slot."
                ),
                centered = true,
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        items(BarbershopCatalog.services, key = { it.name }) { service ->
            ServiceFeatureCard(
                language = language,
                service = service,
                onBookService = { onSelectServiceToBook(service.name) },
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        // Referral & Loyalty Banner Card
        item {
            HomeReferralPromoCard(
                language = language,
                referralProfile = referralProfile,
                onCopyCode = onCopyReferralCode,
                onShareCode = onShareReferralCode,
                onBookNowClick = onBookNowClick,
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        item {
            QrPassCard(
                payload = BarbershopCatalog.INSTAGRAM_URL,
                title = t(language, "QR de la Barbería", "Barbershop Share QR"),
                subtitle = t(
                    language,
                    "Escanea para abrir @catrin_mens_barbershop o compartir la barbería.",
                    "Scan to open @catrin_mens_barbershop or share with friends."
                ),
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        item {
            HomeWidgetPinCard(
                language = language,
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CatrinSectionHeader(
                    eyebrow = t(language, "Opiniones", "Reviews"),
                    title = t(language, "Lo que dicen los clientes", "What our clients say"),
                    centered = true
                )
                BarbershopCatalog.reviews.take(3).forEach { review ->
                    CatrinGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColors = obsidianGoldPalette,
                        alpha = 0.86f
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = review.author,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CatrinCream
                                    )
                                    Text(
                                        text = review.dateLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CatrinMuted
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(review.rating) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = CatrinGoldBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "“${review.quote}”",
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = CatrinWarmGray
                            )
                        }
                    }
                }
            }
        }

        // Contact & Directions Footer Card (quick link to Contact map tab & instant route)
        item {
            HomeContactFooterCard(
                language = language,
                selectedShop = selectedShop,
                onNavigateToContact = onNavigateToContact,
                onGetDirections = {
                    launchDirectionsToShop(context, selectedShop, userCoordinates)
                },
                onOpenInstagram = onOpenInstagram,
                modifier = Modifier.widthIn(max = 800.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun HeroBannerCard(
    language: AppLanguage,
    selectedShop: ShopLocation,
    onBookNowClick: () -> Unit,
    onNavigateToStudio: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.52f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CatrinInk)
        ) {
            Image(
                painter = painterResource(id = R.drawable.catrin_shop_2),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CatrinInk.copy(alpha = 0.48f),
                                CatrinPanel.copy(alpha = 0.78f),
                                CatrinInk.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.4.dp, CatrinGoldBright, RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_catrin_logo),
                            contentDescription = "Emblema Catrin Men's Barbershop",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    CatrinEyebrowBadge(
                        text = t(language, "Tradición · Estilo · Precisión", "Tradition · Style · Precision")
                    )
                    Text(
                        text = t(language, "Tu estilo merece\nsu momento.", "Your style deserves\nits moment."),
                        style = MaterialTheme.typography.displayLarge,
                        color = CatrinCream,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = t(
                            language,
                            "Cortes clásicos, estilo impecable y atención personalizada. Elige tu servicio, encuentra el horario ideal y prepárate para salir impecable.",
                            "Classic cuts, impeccable style, and personalized care. Pick your service, find the ideal slot, and walk out sharp."
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = CatrinWarmGray,
                        textAlign = TextAlign.Center
                    )

                    CatrinGoldButton(
                        text = t(language, "Reservar cita ahora", "Book appointment now"),
                        onClick = onBookNowClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hero_book_button")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CatrinGhostButton(
                            text = t(language, "Estudio", "Studio"),
                            onClick = onNavigateToStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_team_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = CatrinGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        CatrinGhostButton(
                            text = "Instagram",
                            onClick = onOpenInstagram,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hero_instagram_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    tint = CatrinGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = t(
                                language,
                                "Lun – Sáb · 9:15 a. m. – 8:00 p. m. · ${BarbershopCatalog.INSTAGRAM_HANDLE}",
                                "Mon – Sat · 9:15 AM – 8:00 PM · ${BarbershopCatalog.INSTAGRAM_HANDLE}"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinMuted
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenMaps)
                            .testTag("hero_address_maps_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = CatrinCharcoal.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CatrinLine)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = CatrinGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = selectedShop.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = CatrinCream,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = t(language, "Abrir en Google Maps", "Open in Google Maps"),
                                tint = CatrinGoldLight,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceFeatureCard(
    language: AppLanguage,
    service: BarberService,
    onBookService: () -> Unit,
    modifier: Modifier = Modifier
) {
    CatrinGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_card_${service.name}"),
        accentColors = obsidianGoldPalette,
        alpha = 0.88f,
        onClick = onBookService
    ) {
        CatrinRemoteImage(
            imageUrl = service.imageUrl,
            contentDescription = AppStrings.serviceDisplayName(language, service.name),
            fallbackLabel = service.name.uppercase(),
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
        )
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        drawableRes = R.drawable.ic_catrin_scissors,
                        contentDescription = null,
                        badgeSize = 36.dp,
                        iconSize = 20.dp,
                        glowColors = obsidianGoldPalette,
                        animate = false
                    )
                    Text(
                        text = AppStrings.serviceDisplayName(language, service.name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CatrinCream
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CatrinGoldBright.copy(alpha = 0.14f))
                        .border(1.dp, CatrinGoldBright.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "$${service.priceUsd}",
                        style = MaterialTheme.typography.titleLarge,
                        color = CatrinGoldLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${service.durationLabel} · ${AppStrings.serviceTagline(language, service.name)}",
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinGoldBright
            )
            Text(
                text = AppStrings.serviceDescription(language, service.name),
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinWarmGray
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_catrin_calendar_glow),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = t(language, "RESERVAR ESTE SERVICIO", "BOOK THIS SERVICE"),
                    style = MaterialTheme.typography.labelLarge,
                    color = CatrinGoldLight
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = CatrinGoldBright,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeReferralPromoCard(
    language: AppLanguage,
    referralProfile: ReferralProfileEntity?,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit,
    onBookNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inviteCode = referralProfile?.inviteCode ?: "CATRIN-VIP"
    val points = referralProfile?.pointsBalance ?: 0

    CatrinGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_referral_card"),
        accentColors = obsidianGoldPalette,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t(language, "INVITA Y GANA -$${BarbershopCatalog.REFERRAL_DISCOUNT_USD}", "REFER A FRIEND · GET -$${BarbershopCatalog.REFERRAL_DISCOUNT_USD}"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldBright
                    )
                    Text(
                        text = t(
                            language,
                            "Comparte tu código y recibe +${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts por cada amigo que reserve.",
                            "Share your invite code and earn +${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts whenever a friend books."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CatrinGoldBright.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "$points pts",
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CatrinCharcoal,
                border = BorderStroke(1.dp, CatrinLine)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = inviteCode,
                        style = MaterialTheme.typography.titleLarge,
                        color = CatrinGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = t(language, "Canjeable a los ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts", "Redeem at ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts"),
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatrinGhostButton(
                    text = t(language, "Copiar", "Copy"),
                    onClick = { onCopyCode(inviteCode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_copy_referral_button"),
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
                    text = t(language, "Compartir", "Share"),
                    onClick = { onShareCode(inviteCode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_share_referral_button")
                )
            }
        }
    }
}

@Composable
private fun HomeContactFooterCard(
    language: AppLanguage,
    selectedShop: ShopLocation,
    onNavigateToContact: () -> Unit,
    onGetDirections: () -> Unit,
    onOpenInstagram: () -> Unit,
    modifier: Modifier = Modifier
) {
    CatrinGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_contact_card"),
        accentColors = obsidianGoldPalette,
        alpha = 0.88f
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatrinDynamicSvgBadge(
                    drawableRes = R.drawable.ic_catrin_location_pin,
                    contentDescription = null,
                    badgeSize = 36.dp,
                    iconSize = 20.dp,
                    glowColors = obsidianGoldPalette
                )
                Column {
                    Text(
                        text = t(language, "CONTACTO Y UBICACIÓN", "CONTACT & DIRECTIONS"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldBright
                    )
                    Text(
                        text = t(language, "Puerto Peñasco, Son., México", "Puerto Peñasco, Son., Mexico"),
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinMuted
                    )
                }
            }

            Text(
                text = "${t(language, selectedShop.titleEs, selectedShop.titleEn)} — ${selectedShop.address}",
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinWarmGray
            )
            Text(
                text = "${selectedShop.phone} · ${t(language, selectedShop.hoursEs, selectedShop.hoursEn)}",
                style = MaterialTheme.typography.bodySmall,
                color = CatrinMuted
            )
            val footerAmenities = t(language, selectedShop.amenitiesEs, selectedShop.amenitiesEn)
            if (footerAmenities.isNotBlank()) {
                Text(
                    text = "${if (selectedShop.ratingLabel.isNotBlank()) "${selectedShop.ratingLabel} · " else ""}$footerAmenities",
                    style = MaterialTheme.typography.bodySmall,
                    color = CatrinGoldLight
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatrinGhostButton(
                    text = t(language, "Ver mapa", "Open Map"),
                    onClick = onNavigateToContact,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_contact_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                CatrinGoldButton(
                    text = t(language, "Direcciones", "Directions"),
                    onClick = onGetDirections,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_get_directions_button")
                )
            }

            if (selectedShop.mapsUrl.isNotBlank()) {
                val context = LocalContext.current
                CatrinGhostButton(
                    text = t(language, "Abrir en Google Maps", "Open in Google Maps"),
                    onClick = { openShopInGoogleMaps(context, selectedShop) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_open_google_maps_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            CatrinGhostButton(
                text = t(
                    language,
                    "Confirmar en ${BarbershopCatalog.INSTAGRAM_HANDLE}",
                    "Confirm via ${BarbershopCatalog.INSTAGRAM_HANDLE}"
                ),
                onClick = onOpenInstagram,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HomeWidgetPinCard(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pinFeedback by remember { mutableStateOf<String?>(null) }

    CatrinGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColors = obsidianGoldPalette,
        alpha = 0.88f
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatrinDynamicSvgBadge(
                    drawableRes = R.drawable.ic_catrin_clipper,
                    contentDescription = null,
                    badgeSize = 38.dp,
                    iconSize = 22.dp,
                    glowColors = obsidianGoldPalette
                )
                Text(
                    text = t(language, "WIDGET DE PANTALLA DE INICIO", "HOME SCREEN WIDGET"),
                    style = MaterialTheme.typography.labelLarge,
                    color = CatrinGoldLight
                )
            }
            Text(
                text = t(
                    language,
                    "Coloca el widget de Catrin en tu pantalla de inicio para ver tu próxima cita, cambiar ES/EN y abrir Reservar o tu Pase QR con un toque.",
                    "Add the Catrin widget to your Android home screen to view your next booking, toggle ES/EN, and jump straight to Book or QR Passes."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinMuted
            )
            CatrinGhostButton(
                text = t(language, "Fijar widget en inicio", "Pin Home Screen Widget"),
                onClick = {
                    val requested = CatrinWidgetUpdater.requestPinWidget(context)
                    pinFeedback = if (requested) {
                        t(
                            language,
                            "Solicitud enviada al launcher. También puedes mantener presionada la pantalla de inicio → Widgets → Catrin Barber.",
                            "Pin prompt sent to your launcher. You can also long-press the home screen → Widgets → Catrin Barber."
                        )
                    } else {
                        t(
                            language,
                            "Mantén presionada tu pantalla de inicio → Widgets → Catrin Barber para añadirlo.",
                            "Long-press your home screen → Widgets → Catrin Barber to place the widget."
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_home_widget_button"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = CatrinGoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            if (!pinFeedback.isNullOrBlank()) {
                Text(
                    text = pinFeedback!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CatrinGoldLight
                )
            }
        }
    }
}
