package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BarbershopCatalog
import com.example.data.ClientProfileStore
import com.example.ui.AppLanguage
import com.example.ui.AppStrings.t
import com.example.ui.components.CatrinDynamicSvgBadge
import com.example.ui.components.CatrinEntranceMotion
import com.example.ui.components.CatrinEyebrowBadge
import com.example.ui.components.CatrinGlassCard
import com.example.ui.components.CatrinGoldButton
import com.example.ui.components.openShopInGoogleMaps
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
import com.example.ui.theme.CatrinWarmGray

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val savedProfile = remember { ClientProfileStore.load(context) }

    var language by remember { mutableStateOf(AppLanguage.ES) }
    var phoneNumber by remember { mutableStateOf(savedProfile.phone) }
    var optionalName by remember { mutableStateOf(savedProfile.name) }
    var showOptionalName by remember { mutableStateOf(savedProfile.name.isNotBlank()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CatrinInk),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.catrin_shop_3),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.24f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CatrinInk.copy(alpha = 0.48f),
                            CatrinInk.copy(alpha = 0.80f),
                            CatrinInk.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        CatrinEntranceMotion {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        modifier = Modifier
                            .clickable {
                                language = if (language == AppLanguage.ES) AppLanguage.EN else AppLanguage.ES
                            }
                            .testTag("auth_language_toggle"),
                        shape = RoundedCornerShape(50),
                        color = CatrinGlass.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CatrinGoldBright.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES) "ES / EN" else "EN / ES",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatrinGoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            1.5.dp,
                            CatrinGoldBright,
                            RoundedCornerShape(26.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_catrin_logo),
                        contentDescription = "Emblema de Catrin Men's Barbershop",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                CatrinEyebrowBadge(
                    text = t(language, "Tradición · Estilo · Precisión", "Tradition · Style · Precision")
                )

                Text(
                    text = t(language, "Acceso rápido\ncon tu celular.", "Quick access\nwith your phone."),
                    style = MaterialTheme.typography.displayLarge,
                    color = CatrinCream,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = t(
                        language,
                        "Ingresa solo tu número telefónico para registrarte o entrar, reservar horarios reales y generar tu pase QR.",
                        "Enter just your phone number to register or sign in, reserve live chairs, and unlock your QR pass."
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = CatrinWarmGray,
                    textAlign = TextAlign.Center
                )

                CatrinGlassCard(
                    accentColors = listOf(CatrinGoldBright, CatrinGold),
                    alpha = 0.88f
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CatrinDynamicSvgBadge(
                                drawableRes = R.drawable.ic_catrin_phone_badge,
                                contentDescription = null,
                                badgeSize = 40.dp,
                                iconSize = 22.dp,
                                glowColors = listOf(CatrinGoldBright, CatrinGold)
                            )
                            Column {
                                Text(
                                    text = t(language, "REGISTRO CON TELÉFONO", "PHONE LOGIN & SIGN-UP"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CatrinGoldBright
                                )
                                Text(
                                    text = t(language, "Solo te toma 5 segundos", "Takes only 5 seconds"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CatrinMuted
                                )
                            }
                        }

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = {
                                phoneNumber = it.take(25)
                                errorMessage = null
                                ClientProfileStore.save(context, optionalName, phoneNumber)
                            },
                            label = { Text(t(language, "Número de teléfono", "Phone number")) },
                            placeholder = { Text("+52 638 690 0967", color = CatrinMuted.copy(alpha = 0.7f)) },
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
                                .testTag("auth_phone_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CatrinInputBg.copy(alpha = 0.85f),
                                unfocusedContainerColor = CatrinInputBg.copy(alpha = 0.70f),
                                focusedBorderColor = CatrinGoldBright,
                                unfocusedBorderColor = CatrinLine,
                                focusedTextColor = CatrinCream,
                                unfocusedTextColor = CatrinCream,
                                focusedLabelColor = CatrinGoldLight,
                                unfocusedLabelColor = CatrinMuted
                            )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOptionalName = !showOptionalName }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = t(
                                    language,
                                    "Agregar nombre personalizado (opcional)",
                                    "Add display name (optional)"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = CatrinGoldLight
                            )
                            Icon(
                                imageVector = if (showOptionalName) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = CatrinGoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = showOptionalName) {
                            OutlinedTextField(
                                value = optionalName,
                                onValueChange = {
                                    optionalName = it.take(70)
                                    ClientProfileStore.save(context, optionalName, phoneNumber)
                                },
                                label = { Text(t(language, "Nombre (opcional)", "Name (optional)")) },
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
                                    .testTag("auth_name_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CatrinInputBg.copy(alpha = 0.85f),
                                    unfocusedContainerColor = CatrinInputBg.copy(alpha = 0.70f),
                                    focusedBorderColor = CatrinGoldBright,
                                    unfocusedBorderColor = CatrinLine,
                                    focusedTextColor = CatrinCream,
                                    unfocusedTextColor = CatrinCream,
                                    focusedLabelColor = CatrinGoldLight,
                                    unfocusedLabelColor = CatrinMuted
                                )
                            )
                        }

                        Text(
                            text = t(
                                language,
                                "Solo necesitas tu número de teléfono. Sin correos ni contraseñas.",
                                "Only your phone number is needed. No email or passwords required."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinMuted
                        )
                    }
                }

                CatrinGlassCard(
                    accentColors = listOf(CatrinGoldBright, CatrinGold),
                    alpha = 0.84f
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuthFeatureRow(
                            drawableRes = R.drawable.ic_catrin_calendar_glow,
                            glowColors = listOf(CatrinGoldBright, CatrinGold),
                            text = t(
                                language,
                                "Disponibilidad en tiempo real sin empalmes",
                                "Real-time slot availability with zero double-booking"
                            )
                        )
                        AuthFeatureRow(
                            drawableRes = R.drawable.ic_catrin_scissors,
                            glowColors = listOf(CatrinGoldBright, CatrinGold),
                            text = t(
                                language,
                                "6 barberos expertos o asignación automática",
                                "6 master barbers or instant auto-assign"
                            )
                        )
                        val shop = BarbershopCatalog.flagshipLocations.first()
                        AuthFeatureRow(
                            drawableRes = R.drawable.ic_catrin_location_pin,
                            glowColors = listOf(CatrinGoldBright, CatrinGold),
                            text = t(
                                language,
                                "${shop.address} · Lun – Sáb 9:15 a. m. – 8:00 p. m.",
                                "${shop.address} · Mon – Sat 9:15 AM – 8:00 PM"
                            ),
                            modifier = Modifier
                                .clickable { openShopInGoogleMaps(context, shop) }
                                .testTag("auth_address_maps_link")
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CatrinError.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CatrinError.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinError,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                CatrinGoldButton(
                    text = t(language, "Entrar con teléfono", "Continue with phone"),
                    onClick = {
                        val digits = phoneNumber.filter { it.isDigit() }
                        if (digits.length < 7 || phoneNumber.trim().length > 25) {
                            errorMessage = t(
                                language,
                                "Escribe tu número de teléfono (al menos 7 dígitos) para entrar o registrarte.",
                                "Enter your phone number (at least 7 digits) to sign in or register."
                            )
                            return@CatrinGoldButton
                        }
                        ClientProfileStore.save(context, optionalName, phoneNumber)
                        ClientProfileStore.setPhoneSessionActive(context, true)
                        errorMessage = null
                        onAuthSuccess()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phone_sign_in_button")
                )

                Text(
                    text = "Catrin Men's Barbershop · @catrin_mens_barbershop",
                    style = MaterialTheme.typography.bodySmall,
                    color = CatrinMuted
                )
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    drawableRes: Int,
    glowColors: List<Color>,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CatrinDynamicSvgBadge(
            drawableRes = drawableRes,
            contentDescription = null,
            badgeSize = 34.dp,
            iconSize = 19.dp,
            glowColors = glowColors
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = CatrinCream
        )
    }
}
