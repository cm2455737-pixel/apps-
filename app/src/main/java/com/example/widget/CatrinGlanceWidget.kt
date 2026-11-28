package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.Booking
import com.example.data.DateUtils
import com.example.ui.AppLanguage
import com.example.ui.AppStrings

class CatrinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CatrinGlanceWidget()
}

class CatrinGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(120.dp, 100.dp),
            DpSize(220.dp, 110.dp),
            DpSize(260.dp, 200.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val logoBitmap = decodeSmallLogoBitmap(context)
        val fallbackPrefs = context.getSharedPreferences(PREFS_CACHE_NAME, Context.MODE_PRIVATE)
        val fallbackLang = fallbackPrefs.getString(CACHE_LANG, "ES") ?: "ES"
        val fallbackHasBooking = fallbackPrefs.getBoolean(CACHE_HAS_BOOKING, false)
        val fallbackService = fallbackPrefs.getString(CACHE_SERVICE, "") ?: ""
        val fallbackBarber = fallbackPrefs.getString(CACHE_BARBER, "") ?: ""
        val fallbackDate = fallbackPrefs.getString(CACHE_DATE, "") ?: ""
        val fallbackTime = fallbackPrefs.getString(CACHE_TIME, "") ?: ""

        provideContent {
            val prefs = currentState<Preferences>()
            val langCode = prefs[KEY_LANGUAGE] ?: fallbackLang
            val isSpanish = langCode != "EN"
            val lang = if (isSpanish) AppLanguage.ES else AppLanguage.EN

            val hasBooking = prefs[KEY_HAS_BOOKING] ?: fallbackHasBooking
            val serviceRaw = prefs[KEY_SERVICE] ?: fallbackService
            val barber = prefs[KEY_BARBER] ?: fallbackBarber
            val date = prefs[KEY_DATE] ?: fallbackDate
            val time = prefs[KEY_TIME] ?: fallbackTime

            val size = LocalSize.current
            val isCompact = size.width < 190.dp || size.height < 130.dp

            GlanceTheme {
                CatrinWidgetContent(
                    lang = lang,
                    isCompact = isCompact,
                    logoBitmap = logoBitmap,
                    hasBooking = hasBooking,
                    serviceRaw = serviceRaw,
                    barber = barber,
                    date = date,
                    time = time
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Catrin Men's Barbershop")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    companion object {
        val KEY_LANGUAGE = stringPreferencesKey("widget_language")
        val KEY_HAS_BOOKING = booleanPreferencesKey("widget_has_booking")
        val KEY_SERVICE = stringPreferencesKey("widget_service")
        val KEY_BARBER = stringPreferencesKey("widget_barber")
        val KEY_DATE = stringPreferencesKey("widget_date")
        val KEY_TIME = stringPreferencesKey("widget_time")
        val KEY_FOLIO = stringPreferencesKey("widget_folio")

        val ACTION_TARGET_ROUTE = ActionParameters.Key<String>("catrin_target_route")

        const val PREFS_CACHE_NAME = "catrin_widget_cache"
        const val CACHE_LANG = "lang"
        const val CACHE_HAS_BOOKING = "has_booking"
        const val CACHE_SERVICE = "service"
        const val CACHE_BARBER = "barber"
        const val CACHE_DATE = "date"
        const val CACHE_TIME = "time"
        const val CACHE_FOLIO = "folio"
    }
}

@Composable
private fun CatrinWidgetContent(
    lang: AppLanguage,
    isCompact: Boolean,
    logoBitmap: Bitmap?,
    hasBooking: Boolean,
    serviceRaw: String,
    barber: String,
    date: String,
    time: String
) {
    val bgInk = Color(0xFF070705)
    val panelColor = Color(0xFF17130B)
    val goldColor = Color(0xFFE4CA88)
    val goldMuted = Color(0xFFBD9544)
    val creamColor = Color(0xFFF5F1E8)
    val mutedColor = Color(0xFFB4AB99)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(bgInk)
            .cornerRadius(R.dimen.catrin_widget_radius)
            .padding(10.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        if (isCompact) {
            // Compact launcher tile: Logo centerpiece + tap-to-book action
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(
                        actionStartActivity<MainActivity>(
                            actionParametersOf(CatrinGlanceWidget.ACTION_TARGET_ROUTE to "route_booking")
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (logoBitmap != null) {
                    Image(
                        provider = ImageProvider(logoBitmap),
                        contentDescription = "Catrin Men's Barbershop",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius(12.dp)
                    )
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            Button(
                text = if (hasBooking && time.isNotBlank()) {
                    "$date · $time"
                } else if (lang == AppLanguage.ES) {
                    "Reservar"
                } else {
                    "Book Now"
                },
                onClick = actionStartActivity<MainActivity>(
                    actionParametersOf(
                        CatrinGlanceWidget.ACTION_TARGET_ROUTE to if (hasBooking) "route_appointments" else "route_booking"
                    )
                ),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = ColorProvider(goldColor),
                    contentColor = ColorProvider(bgInk)
                ),
                modifier = GlanceModifier.fillMaxWidth()
            )
        } else {
            // Medium / Expanded widget: Prominent logo.png emblem on left + booking details & actions
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                if (logoBitmap != null) {
                    Image(
                        provider = ImageProvider(logoBitmap),
                        contentDescription = "Catrin Men's Barbershop",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .size(76.dp)
                            .cornerRadius(10.dp)
                            .clickable(
                                actionStartActivity<MainActivity>(
                                    actionParametersOf(CatrinGlanceWidget.ACTION_TARGET_ROUTE to "route_home")
                                )
                            )
                    )
                    Spacer(GlanceModifier.width(10.dp))
                }

                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(panelColor)
                        .cornerRadius(10.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = if (hasBooking) {
                                if (lang == AppLanguage.ES) "PRÓXIMA CITA" else "NEXT VISIT"
                            } else {
                                "CATRIN MEN'S"
                            },
                            style = TextStyle(
                                color = ColorProvider(goldMuted),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Box(
                            modifier = GlanceModifier
                                .background(bgInk)
                                .cornerRadius(10.dp)
                                .clickable(actionRunCallback<ToggleWidgetLanguageAction>())
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.ES) "ES" else "EN",
                                style = TextStyle(
                                    color = ColorProvider(goldColor),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(GlanceModifier.height(4.dp))

                    if (hasBooking && serviceRaw.isNotBlank()) {
                        Text(
                            text = AppStrings.serviceDisplayName(lang, serviceRaw),
                            style = TextStyle(
                                color = ColorProvider(creamColor),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "${DateUtils.formatShortSpanish(date)} · $time · $barber",
                            style = TextStyle(
                                color = ColorProvider(goldColor),
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = if (lang == AppLanguage.ES) "Barbershop · Lun–Sáb" else "Barbershop · Mon–Sat",
                            style = TextStyle(
                                color = ColorProvider(creamColor),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = if (lang == AppLanguage.ES) "10:00 – 20:00 · Toca Reservar" else "10:00 – 20:00 · Tap Book",
                            style = TextStyle(
                                color = ColorProvider(mutedColor),
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Button(
                    text = if (lang == AppLanguage.ES) "Reservar" else "Book",
                    onClick = actionStartActivity<MainActivity>(
                        actionParametersOf(CatrinGlanceWidget.ACTION_TARGET_ROUTE to "route_booking")
                    ),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(goldColor),
                        contentColor = ColorProvider(bgInk)
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(8.dp))
                Button(
                    text = if (lang == AppLanguage.ES) "Citas · QR" else "Citas · QR",
                    onClick = actionStartActivity<MainActivity>(
                        actionParametersOf(CatrinGlanceWidget.ACTION_TARGET_ROUTE to "route_appointments")
                    ),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(panelColor),
                        contentColor = ColorProvider(goldColor)
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

class ToggleWidgetLanguageAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val prefsCache = context.getSharedPreferences(
            CatrinGlanceWidget.PREFS_CACHE_NAME,
            Context.MODE_PRIVATE
        )
        val currentCached = prefsCache.getString(CatrinGlanceWidget.CACHE_LANG, "ES") ?: "ES"
        var nextLang = if (currentCached == "ES") "EN" else "ES"

        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[CatrinGlanceWidget.KEY_LANGUAGE] ?: currentCached
            nextLang = if (current == "ES") "EN" else "ES"
            prefs[CatrinGlanceWidget.KEY_LANGUAGE] = nextLang
        }
        prefsCache.edit().putString(CatrinGlanceWidget.CACHE_LANG, nextLang).apply()
        CatrinGlanceWidget().update(context, glanceId)
    }
}

object CatrinWidgetUpdater {
    suspend fun syncWidgetState(
        context: Context,
        nextBooking: Booking?,
        language: AppLanguage
    ) {
        val appContext = context.applicationContext
        val prefsCache = appContext.getSharedPreferences(
            CatrinGlanceWidget.PREFS_CACHE_NAME,
            Context.MODE_PRIVATE
        )
        prefsCache.edit()
            .putString(CatrinGlanceWidget.CACHE_LANG, language.code)
            .putBoolean(CatrinGlanceWidget.CACHE_HAS_BOOKING, nextBooking != null)
            .putString(CatrinGlanceWidget.CACHE_SERVICE, nextBooking?.serviceName.orEmpty())
            .putString(CatrinGlanceWidget.CACHE_BARBER, nextBooking?.barber.orEmpty())
            .putString(CatrinGlanceWidget.CACHE_DATE, nextBooking?.date.orEmpty())
            .putString(CatrinGlanceWidget.CACHE_TIME, nextBooking?.time.orEmpty())
            .putString(CatrinGlanceWidget.CACHE_FOLIO, nextBooking?.id.orEmpty())
            .apply()

        val manager = GlanceAppWidgetManager(appContext)
        val widget = CatrinGlanceWidget()
        val glanceIds = manager.getGlanceIds(CatrinGlanceWidget::class.java)
        for (glanceId in glanceIds) {
            updateAppWidgetState(appContext, glanceId) { prefs ->
                prefs[CatrinGlanceWidget.KEY_LANGUAGE] = language.code
                prefs[CatrinGlanceWidget.KEY_HAS_BOOKING] = nextBooking != null
                prefs[CatrinGlanceWidget.KEY_SERVICE] = nextBooking?.serviceName.orEmpty()
                prefs[CatrinGlanceWidget.KEY_BARBER] = nextBooking?.barber.orEmpty()
                prefs[CatrinGlanceWidget.KEY_DATE] = nextBooking?.date.orEmpty()
                prefs[CatrinGlanceWidget.KEY_TIME] = nextBooking?.time.orEmpty()
                prefs[CatrinGlanceWidget.KEY_FOLIO] = nextBooking?.id.orEmpty()
            }
            widget.update(appContext, glanceId)
        }
    }

    fun requestPinWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, CatrinWidgetReceiver::class.java)
        return if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
            true
        } else {
            false
        }
    }
}

private fun decodeSmallLogoBitmap(context: Context): Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(context.resources, R.drawable.img_catrin_logo, options)
    } catch (_: Exception) {
        null
    }
}
