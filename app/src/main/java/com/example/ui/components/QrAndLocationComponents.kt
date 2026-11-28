package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.BarbershopCatalog
import com.example.data.ShopLocation
import com.example.ui.AppLanguage
import com.example.ui.AppStrings.t
import com.example.ui.theme.CatrinCharcoal
import com.example.ui.theme.CatrinCream
import com.example.ui.theme.CatrinError
import com.example.ui.theme.CatrinGold
import com.example.ui.theme.CatrinGoldBright
import com.example.ui.theme.CatrinGoldLight
import com.example.ui.theme.CatrinInk
import com.example.ui.theme.CatrinLine
import com.example.ui.theme.CatrinMuted
import com.example.ui.theme.CatrinPanelElevated
import com.example.ui.theme.CatrinSuccess
import com.example.ui.theme.CatrinWarmGray
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun QrCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp
) {
    val matrix = remember(content) {
        try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        } catch (_: Exception) {
            null
        }
    }

    if (matrix != null) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(16.dp),
            color = CatrinCream,
            border = BorderStroke(1.5.dp, CatrinGoldBright)
        ) {
            Canvas(
                modifier = Modifier
                    .size(size)
                    .padding(10.dp)
            ) {
                val cols = matrix.width
                val rows = matrix.height
                val cellW = this.size.width / cols
                val cellH = this.size.height / rows
                for (y in 0 until rows) {
                    for (x in 0 until cols) {
                        if (matrix.get(x, y)) {
                            drawRect(
                                color = CatrinInk,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.4f, cellH + 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QrPassCard(
    payload: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    qrSize: Dp = 160.dp
) {
    CatrinGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColors = listOf(CatrinGoldBright, CatrinGold),
        alpha = 0.88f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatrinDynamicSvgBadge(
                    drawableRes = R.drawable.ic_catrin_qr_shield,
                    contentDescription = null,
                    badgeSize = 36.dp,
                    iconSize = 20.dp,
                    glowColors = listOf(CatrinGoldBright, CatrinGold)
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = CatrinGoldLight
                )
            }
            QrCodeCanvas(content = payload, size = qrSize)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CatrinMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

data class ResolvedUserLocation(
    val latitude: Double,
    val longitude: Double,
    val areaLabel: String
)

private fun hasConfiguredMapsKey(): Boolean {
    val raw = BuildConfig.MAPS_API_KEY.trim()
    return raw.isNotBlank() &&
        !raw.startsWith("YOUR_", ignoreCase = true) &&
        !raw.startsWith("MY_", ignoreCase = true)
}

fun buildGoogleMapsDirectionsUrl(
    shop: ShopLocation,
    userCoordinates: Pair<Double, Double>?
): String {
    val builder = StringBuilder("https://www.google.com/maps/dir/?api=1")
    if (userCoordinates != null) {
        builder.append("&origin=${userCoordinates.first},${userCoordinates.second}")
    }
    builder.append("&destination=${shop.latitude},${shop.longitude}&travelmode=driving")
    return builder.toString()
}

fun buildGoogleMapsDirectionsUri(
    shop: ShopLocation,
    userCoordinates: Pair<Double, Double>?
): Uri = Uri.parse(buildGoogleMapsDirectionsUrl(shop, userCoordinates))

fun launchDirectionsToShop(
    context: Context,
    shop: ShopLocation,
    userCoordinates: Pair<Double, Double>?
) {
    val dirUri = buildGoogleMapsDirectionsUri(shop, userCoordinates)
    val mapsAppIntent = Intent(Intent.ACTION_VIEW, dirUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (mapsAppIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapsAppIntent)
    } else {
        context.startActivity(Intent(Intent.ACTION_VIEW, dirUri))
    }
}

fun openShopInGoogleMaps(
    context: Context,
    shop: ShopLocation
) {
    val targetUrl = shop.mapsUrl.ifBlank {
        "https://www.google.com/maps/search/?api=1&query=${shop.latitude},${shop.longitude}"
    }
    val uri = Uri.parse(targetUrl)
    val mapsAppIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (mapsAppIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapsAppIntent)
    } else {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}

@Composable
fun ShopLocationMapCard(
    language: AppLanguage,
    selectedShop: ShopLocation,
    shops: List<ShopLocation> = BarbershopCatalog.flagshipLocations,
    userCoordinates: Pair<Double, Double>? = null,
    onSelectShop: (ShopLocation) -> Unit = {},
    onLocationResolved: (Double, Double) -> Unit = { _, _ -> },
    onAskMapsAi: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isFetching by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var resolvedLocation by remember {
        mutableStateOf(
            userCoordinates?.let { (lat, lng) -> ResolvedUserLocation(lat, lng, "") }
        )
    }

    val mapsKeyPresent = remember { hasConfiguredMapsKey() }
    val shopLatLng = remember(selectedShop.id) {
        LatLng(selectedShop.latitude, selectedShop.longitude)
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(shopLatLng, 15f)
    }

    LaunchedEffect(selectedShop.id, mapsKeyPresent) {
        if (mapsKeyPresent) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(selectedShop.latitude, selectedShop.longitude),
                    15f
                )
            )
        }
    }

    fun fetchCurrentLocation() {
        isFetching = true
        statusError = null
        permissionDenied = false
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        @SuppressLint("MissingPermission")
        val task = client.getCurrentLocation(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            tokenSource.token
        )
        task.addOnSuccessListener { location ->
            if (location == null) {
                isFetching = false
                statusError = t(
                    language,
                    "No se pudo obtener tu señal GPS. Activa la ubicación del dispositivo.",
                    "Could not read GPS signal. Please enable device location."
                )
            } else {
                scope.launch {
                    val area = reverseGeocodeCity(context, location.latitude, location.longitude)
                    resolvedLocation = ResolvedUserLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        areaLabel = area
                    )
                    onLocationResolved(location.latitude, location.longitude)
                    isFetching = false
                }
            }
        }.addOnFailureListener { err ->
            isFetching = false
            statusError = err.localizedMessage ?: t(
                language,
                "Error al leer la ubicación.",
                "Failed to fetch location."
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            fetchCurrentLocation()
        } else {
            permissionDenied = true
            isFetching = false
        }
    }

    fun requestOrFetchLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    CatrinGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColors = listOf(CatrinGoldBright, CatrinGold),
        alpha = 0.90f
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatrinDynamicSvgBadge(
                    drawableRes = R.drawable.ic_catrin_location_pin,
                    contentDescription = null,
                    badgeSize = 38.dp,
                    iconSize = 21.dp,
                    glowColors = listOf(CatrinGoldBright, CatrinGold)
                )
                Column {
                    Text(
                        text = t(language, "UBICACIÓN Y MAPA EN VIVO", "LIVE LOCATION & GOOGLE MAPS"),
                        style = MaterialTheme.typography.labelLarge,
                        color = CatrinGoldBright
                    )
                    Text(
                        text = selectedShop.cityLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinMuted
                    )
                }
            }

            if (shops.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    shops.forEach { shop ->
                        val selected = shop.id == selectedShop.id
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectShop(shop) }
                                .testTag("shop_chip_${shop.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CatrinGoldBright else CatrinPanelElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CatrinGoldBright else CatrinLine
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = t(language, shop.countryEs, shop.countryEn).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) CatrinInk else CatrinGoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = shop.cityLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) CatrinInk.copy(alpha = 0.85f) else CatrinMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (mapsKeyPresent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("google_map_container")
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            compassEnabled = true
                        )
                    ) {
                        key(selectedShop.id) {
                            Marker(
                                state = MarkerState(position = shopLatLng),
                                title = t(language, selectedShop.titleEs, selectedShop.titleEn),
                                snippet = selectedShop.address
                            )
                        }
                        resolvedLocation?.let { loc ->
                            key(loc.latitude, loc.longitude) {
                                Marker(
                                    state = MarkerState(position = LatLng(loc.latitude, loc.longitude)),
                                    title = t(language, "Tu ubicación GPS", "Your GPS location")
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CatrinCharcoal,
                    border = BorderStroke(1.dp, CatrinLine)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = CatrinGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = t(language, selectedShop.titleEs, selectedShop.titleEn),
                                style = MaterialTheme.typography.titleMedium,
                                color = CatrinGoldLight,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = selectedShop.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CatrinCream
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Lat %.4f, Lng %.4f · %s",
                                selectedShop.latitude,
                                selectedShop.longitude,
                                t(language, selectedShop.hoursEs, selectedShop.hoursEn)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinWarmGray
                        )
                        Text(
                            text = t(
                                language,
                                "Agrega MAPS_API_KEY en Secrets para mostrar el mapa interactivo dentro de la tarjeta. Tu ruta GPS en Google Maps ya funciona abajo.",
                                "Add MAPS_API_KEY in AI Studio Secrets to render interactive map tiles inline. GPS routing in Google Maps works right below."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinMuted
                        )
                    }
                }
            }

            // Address & hours box below map
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CatrinCharcoal,
                border = BorderStroke(1.dp, CatrinLine)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = t(language, selectedShop.titleEs, selectedShop.titleEn),
                        style = MaterialTheme.typography.titleMedium,
                        color = CatrinGoldLight,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = selectedShop.address,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CatrinCream
                    )
                    Text(
                        text = buildString {
                            append(selectedShop.phone)
                            append(" · ")
                            append(t(language, selectedShop.hoursEs, selectedShop.hoursEn))
                            if (selectedShop.ratingLabel.isNotBlank()) {
                                append(" · ")
                                append(selectedShop.ratingLabel)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CatrinMuted
                    )
                    val amenities = t(language, selectedShop.amenitiesEs, selectedShop.amenitiesEn)
                    if (amenities.isNotBlank()) {
                        Text(
                            text = amenities,
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinWarmGray
                        )
                    }
                }
            }

            resolvedLocation?.let { loc ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CatrinCharcoal,
                    border = BorderStroke(1.dp, CatrinSuccess.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = t(language, "Tu ubicación detectada (Origen de ruta)", "Detected GPS location (Route origin)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = CatrinSuccess
                        )
                        Text(
                            text = loc.areaLabel.ifBlank {
                                String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = CatrinCream,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "GPS: %.5f, %.5f",
                                loc.latitude,
                                loc.longitude
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CatrinWarmGray
                        )
                    }
                }
            }

            if (permissionDenied) {
                Text(
                    text = t(
                        language,
                        "Permiso de ubicación denegado. Puedes trazar la ruta en Google Maps igualmente o permitir el GPS en Ajustes.",
                        "Location permission denied. You can still launch Google Maps directions directly or allow GPS in Settings."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = CatrinError
                )
            }

            if (!statusError.isNullOrBlank()) {
                Text(
                    text = statusError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CatrinError
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatrinGhostButton(
                    text = if (isFetching) {
                        t(language, "Ubicando...", "Locating...")
                    } else {
                        t(language, "Mi GPS", "My GPS")
                    },
                    onClick = { if (!isFetching) requestOrFetchLocation() },
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("detect_gps_button"),
                    leadingIcon = {
                        if (isFetching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = CatrinGoldBright,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = CatrinGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )

                CatrinGoldButton(
                    text = t(language, "Obtener direcciones", "Get Directions"),
                    onClick = {
                        val origin = resolvedLocation?.let { it.latitude to it.longitude } ?: userCoordinates
                        launchDirectionsToShop(context, selectedShop, origin)
                    },
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("get_directions_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedShop.mapsUrl.isNotBlank()) {
                    CatrinGhostButton(
                        text = t(language, "Ficha Maps", "Maps Pin"),
                        onClick = { openShopInGoogleMaps(context, selectedShop) },
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("open_maps_pin_button"),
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
                    text = t(language, "Daniel + Maps", "Daniel + Maps"),
                    onClick = onAskMapsAi,
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("ask_maps_ai_button"),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = CatrinGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
    }
}

private suspend fun reverseGeocodeCity(
    context: Context,
    lat: Double,
    lng: Double
): String = withContext(Dispatchers.IO) {
    try {
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(lat, lng, 1)
        val first = addresses?.firstOrNull()
        listOfNotNull(first?.locality, first?.adminArea, first?.countryName)
            .distinct()
            .joinToString(", ")
    } catch (_: Exception) {
        ""
    }
}
