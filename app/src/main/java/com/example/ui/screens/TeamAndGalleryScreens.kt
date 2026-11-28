package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BarberProfile
import com.example.data.BarbershopCatalog
import com.example.data.GalleryWork
import com.example.ui.AppLanguage
import com.example.ui.AppStrings
import com.example.ui.AppStrings.t
import com.example.ui.components.CatrinGlassCard
import com.example.ui.components.CatrinGoldButton
import com.example.ui.components.CatrinRemoteImage
import com.example.ui.components.CatrinSectionHeader
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanel
import com.example.ui.theme.CatrinPanelElevated
import com.example.ui.theme.CatrinWarmGray

private val studioGoldPalette = listOf(CatrinGoldBright, CatrinGold)

@Composable
fun StudioScreen(
    language: AppLanguage,
    onReserveWithBarber: (String) -> Unit,
    onBookNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                t(language, "Barberos", "Barbers") to "studio_tab_barbers",
                t(language, "Galería y Opiniones", "Gallery & Reviews") to "studio_tab_gallery"
            ).forEachIndexed { idx, (label, tag) ->
                val active = selectedTab == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = idx }
                        .testTag(tag),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) CatrinGoldBright else CatrinPanelElevated,
                    border = BorderStroke(1.dp, if (active) CatrinGoldBright else CatrinLine)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) CatrinInk else CatrinGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            TeamScreen(
                language = language,
                onReserveWithBarber = onReserveWithBarber,
                modifier = Modifier.weight(1f)
            )
        } else {
            GalleryScreen(
                language = language,
                onBookNow = onBookNow,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TeamScreen(
    language: AppLanguage,
    onReserveWithBarber: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            CatrinSectionHeader(
                eyebrow = t(language, "Equipo", "Team"),
                title = t(language, "Conoce a nuestros barberos", "Meet our barbers"),
                subtitle = t(
                    language,
                    "Seis especialistas en navaja, degradados, barba y corte tradicional.",
                    "Six specialists in straight-razor shaves, fades, beard sculpting, and classic cuts."
                ),
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        items(BarbershopCatalog.barbers, key = { it.name }) { barber ->
            BarberProfileCard(
                language = language,
                barber = barber,
                onReserveClick = { onReserveWithBarber(barber.name) },
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun BarberProfileCard(
    language: AppLanguage,
    barber: BarberProfile,
    onReserveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    CatrinGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("barber_card_${barber.name}"),
        accentColors = studioGoldPalette,
        alpha = 0.88f,
        onClick = { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .border(1.6.dp, CatrinGoldBright, CircleShape)
                ) {
                    CatrinRemoteImage(
                        imageUrl = barber.imageUrl,
                        contentDescription = barber.name,
                        fallbackLabel = barber.name.take(2).uppercase(),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = barber.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CatrinCream
                    )
                    Text(
                        text = AppStrings.barberRole(language, barber.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatrinGoldBright
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = CatrinGoldBright
                )
            }

            Text(
                text = AppStrings.barberBio(language, barber.name),
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinWarmGray
            )

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CatrinCharcoal,
                    border = BorderStroke(1.dp, CatrinLine)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BarberSpecRow(t(language, "Especialidad", "Specialty"), barber.specialty)
                        BarberSpecRow(t(language, "Experiencia", "Experience"), barber.experience)
                        BarberSpecRow(t(language, "Horario", "Schedule"), barber.schedule)
                    }
                }
            }

            CatrinGoldButton(
                text = t(language, "Reservar con ${barber.name}", "Book with ${barber.name}"),
                onClick = onReserveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reserve_barber_${barber.name}")
            )
        }
    }
}

@Composable
private fun BarberSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = CatrinMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = CatrinGoldLight,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun GalleryScreen(
    language: AppLanguage,
    onBookNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedWork by remember { mutableStateOf<GalleryWork?>(null) }

    selectedWork?.let { work ->
        Dialog(onDismissRequest = { selectedWork = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CatrinPanel,
                border = BorderStroke(1.dp, CatrinGoldBright)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CatrinRemoteImage(
                        imageUrl = work.imageUrl,
                        contentDescription = work.title,
                        drawableRes = work.drawableRes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(text = work.title, style = MaterialTheme.typography.titleLarge, color = CatrinGoldLight)
                    Text(text = work.subtitle, style = MaterialTheme.typography.bodyMedium, color = CatrinWarmGray)
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            CatrinSectionHeader(
                eyebrow = t(language, "Galería", "Gallery"),
                title = t(language, "Trabajos recientes", "Recent work"),
                subtitle = t(
                    language,
                    "Toca cualquier fotografía para verla en grande.",
                    "Tap any photograph to zoom in."
                ),
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        items(BarbershopCatalog.galleryWorks, key = { it.title }) { work ->
            CatrinGlassCard(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth()
                    .testTag("gallery_card_${work.title}"),
                accentColors = studioGoldPalette,
                alpha = 0.88f,
                onClick = { selectedWork = work }
            ) {
                CatrinRemoteImage(
                    imageUrl = work.imageUrl,
                    contentDescription = work.title,
                    drawableRes = work.drawableRes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = work.title, style = MaterialTheme.typography.titleLarge, color = CatrinCream)
                    Text(text = work.subtitle, style = MaterialTheme.typography.bodyMedium, color = CatrinGoldBright)
                }
            }
        }

        item {
            CatrinSectionHeader(
                eyebrow = t(language, "Opiniones", "Reviews"),
                title = t(language, "Clientes satisfechos", "Client reviews"),
                modifier = Modifier.widthIn(max = 800.dp)
            )
        }

        items(BarbershopCatalog.reviews, key = { "${it.author}_${it.dateLabel}" }) { review ->
            CatrinGlassCard(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth(),
                accentColors = studioGoldPalette,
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
                            Text(text = review.author, style = MaterialTheme.typography.titleMedium, color = CatrinCream)
                            Text(text = review.dateLabel, style = MaterialTheme.typography.bodySmall, color = CatrinMuted)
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

        item {
            CatrinGoldButton(
                text = t(language, "Reservar cita ahora", "Book appointment now"),
                onClick = onBookNow,
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxWidth()
            )
            Spacer(Modifier.height(72.dp))
        }
    }
}
