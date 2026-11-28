package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.example.data.local.CatrinLocalDatabase
import com.example.data.local.CatrinLocalRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class BookingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val localRepository: CatrinLocalRepository? = null
) {
    constructor(
        context: Context,
        localRepository: CatrinLocalRepository = CatrinLocalRepository(
            CatrinLocalDatabase.getInstance(context).catrinDao()
        )
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localRepository = localRepository
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeUserBookings(userId: String): Flow<List<Booking>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return auth.authStateFlow().flatMapLatest { firebaseUser ->
            val canUseCloud = firebaseUser != null && !userId.startsWith("phone_") && firebaseUser.uid == userId
            if (!canUseCloud) {
                localRepository?.observeLocalBookings(userId) ?: flowOf(emptyList())
            } else {
                flow {
                    val path = "bookings"
                    emitAll(
                        db.collection(path)
                            .whereEqualTo("userId", userId)
                            .snapshots()
                            .map { snapshot ->
                                snapshot.toObjects(
                                    Booking::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                ).sortedWith(
                                    compareBy<Booking> { it.bookingStatus() != BookingStatus.PENDING }
                                        .thenBy { it.date }
                                        .thenBy { it.time }
                                )
                            }
                            .catch { error ->
                                val firestoreError = generateSequence(error) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (firestoreError == null && error is CancellationException) throw error
                                val exceptionToLog = firestoreError ?: (error as? Exception)
                                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                                }
                                throw error
                            }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSlotsForDate(date: String): Flow<List<BookedSlot>> {
        if (date.length != 10) return flowOf(emptyList())
        return auth.authStateFlow().flatMapLatest { firebaseUser ->
            if (firebaseUser == null) {
                localRepository?.observePendingSlotsForDate(date) ?: flowOf(emptyList())
            } else {
                flow {
                    val path = "slots"
                    emitAll(
                        db.collection(path)
                            .whereEqualTo("date", date)
                            .snapshots()
                            .map { snapshot ->
                                snapshot.toObjects(
                                    BookedSlot::class.java,
                                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                                )
                            }
                            .catch { error ->
                                val firestoreError = generateSequence(error) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (firestoreError == null && error is CancellationException) throw error
                                val exceptionToLog = firestoreError ?: (error as? Exception)
                                if (exceptionToLog != null && auth.currentUser != null) {
                                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                                }
                                throw error
                            }
                    )
                }
            }
        }
    }

    suspend fun createBooking(
        clientName: String,
        clientPhone: String?,
        serviceName: String,
        requestedBarber: String,
        date: String,
        time: String,
        notes: String?,
        existingSlotsOnDate: List<BookedSlot>,
        localUserId: String = "",
        promoCodeUsed: String? = null,
        discountUsd: Long = 0L
    ): Result<Booking> {
        val rawPhone = clientPhone?.trim()?.takeIf { it.isNotEmpty() }
        val phoneDigits = rawPhone?.filter { it.isDigit() }.orEmpty()
        val effectiveName = clientName.trim().ifBlank {
            if (phoneDigits.length >= 7) "Cliente ${phoneDigits.takeLast(4)}" else ""
        }
        val trimmedNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPromo = promoCodeUsed?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        var docPath = "bookings"

        return try {
            require(effectiveName.length in 1..70) { "Escribe tu teléfono (al menos 7 dígitos) o nombre." }
            if (rawPhone != null) {
                require(phoneDigits.length >= 7 && rawPhone.length in 7..25) {
                    "Escribe un teléfono válido (7–25 dígitos)."
                }
            }
            val catalogService = BarbershopCatalog.serviceByName(serviceName)
                ?: throw IllegalArgumentException("Elige un servicio válido.")
            require(time in BarbershopCatalog.times) { "Selecciona un horario válido." }
            require(DateUtils.isValidBookableDate(date)) { "Elige una fecha válida de lunes a sábado." }
            if (trimmedNotes != null) {
                require(trimmedNotes.length <= 200) { "Las notas no pueden exceder 200 caracteres." }
            }

            val safeDiscount = discountUsd.coerceIn(0L, catalogService.priceUsd.toLong())
            val finalPrice = (catalogService.priceUsd.toLong() - safeDiscount).coerceAtLeast(0L)

            val bookedBarbersAtTime = existingSlotsOnDate
                .filter { it.time == time }
                .map { it.barber }
                .toSet()

            val anyBarber = requestedBarber == BarbershopCatalog.BARBER_ANY
            val assignedBarber = if (anyBarber) {
                BarbershopCatalog.barberNames.firstOrNull { it !in bookedBarbersAtTime }
                    ?: throw IllegalStateException("Todos los barberos están ocupados en ese horario. Elige otro.")
            } else {
                require(requestedBarber in BarbershopCatalog.barberNames) { "Barbero inválido." }
                if (requestedBarber in bookedBarbersAtTime) {
                    throw IllegalStateException("$requestedBarber ya tiene ocupado ese horario. Elige otro.")
                }
                requestedBarber
            }

            val slotId = CompanionJsonMapper.slotIdFor(date, time, assignedBarber)
            val cloudUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

            if (cloudUid != null && !localUserId.startsWith("phone_")) {
                val bookingRef = db.collection("bookings").document()
                val slotRef = db.collection("slots").document(slotId)
                docPath = bookingRef.path

                val bookingPayload = mutableMapOf<String, Any?>(
                    "userId" to cloudUid,
                    "clientName" to effectiveName,
                    "clientPhone" to rawPhone,
                    "serviceName" to catalogService.name,
                    "barber" to assignedBarber,
                    "anyBarber" to anyBarber,
                    "date" to date,
                    "time" to time,
                    "price" to finalPrice,
                    "duration" to catalogService.durationLabel,
                    "status" to BookingStatus.PENDING.raw,
                    "slotId" to slotId,
                    "notes" to trimmedNotes,
                    "promoCodeUsed" to cleanPromo,
                    "discountUsd" to safeDiscount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                val slotPayload = mapOf<String, Any>(
                    "userId" to cloudUid,
                    "bookingId" to bookingRef.id,
                    "date" to date,
                    "time" to time,
                    "barber" to assignedBarber,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                val batch = db.batch()
                batch.set(bookingRef, bookingPayload)
                batch.set(slotRef, slotPayload)
                batch.commit().await()

                val created = Booking(
                    id = bookingRef.id,
                    userId = cloudUid,
                    clientName = effectiveName,
                    clientPhone = rawPhone,
                    serviceName = catalogService.name,
                    barber = assignedBarber,
                    anyBarber = anyBarber,
                    date = date,
                    time = time,
                    price = finalPrice,
                    duration = catalogService.durationLabel,
                    status = BookingStatus.PENDING.raw,
                    slotId = slotId,
                    notes = trimmedNotes,
                    promoCodeUsed = cleanPromo,
                    discountUsd = safeDiscount
                )
                localRepository?.saveLocalBooking(cloudUid, created)
                Result.success(created)
            } else {
                val ownerId = localUserId.ifBlank {
                    if (phoneDigits.length >= 7) "phone_$phoneDigits" else "phone_local"
                }
                val localRepo = localRepository
                    ?: throw IllegalStateException("Almacenamiento local SQLite no disponible.")
                val localId = "cb-${UUID.randomUUID().toString().take(8)}"
                val created = Booking(
                    id = localId,
                    userId = ownerId,
                    clientName = effectiveName,
                    clientPhone = rawPhone,
                    serviceName = catalogService.name,
                    barber = assignedBarber,
                    anyBarber = anyBarber,
                    date = date,
                    time = time,
                    price = finalPrice,
                    duration = catalogService.durationLabel,
                    status = BookingStatus.PENDING.raw,
                    slotId = slotId,
                    notes = trimmedNotes,
                    promoCodeUsed = cleanPromo,
                    discountUsd = safeDiscount
                )
                localRepo.saveLocalBooking(ownerId, created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser != null) {
                handleFirestoreError(e, OperationType.CREATE, docPath)
            }
            val message = if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                "Ese horario acaba de ocuparse. Elige otro horario o barbero."
            } else {
                e.localizedMessage ?: "No se pudo guardar la cita."
            }
            Result.failure(IllegalStateException(message, e))
        }
    }

    suspend fun cancelBooking(booking: Booking): Result<Unit> {
        var docPath = "bookings/${booking.id}"
        return try {
            require(booking.id.isNotBlank()) { "ID de cita inválido." }
            check(booking.bookingStatus() != BookingStatus.CANCELLED) { "Esta cita ya fue cancelada." }

            val cloudUid = auth.currentUser?.uid
            if (cloudUid != null && booking.userId == cloudUid && !booking.userId.startsWith("phone_")) {
                val bookingRef = db.collection("bookings").document(booking.id)
                docPath = bookingRef.path
                val batch = db.batch()
                batch.update(
                    bookingRef,
                    mapOf(
                        "status" to BookingStatus.CANCELLED.raw,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (booking.slotId.isNotBlank()) {
                    val slotRef = db.collection("slots").document(booking.slotId)
                    batch.delete(slotRef)
                }
                batch.commit().await()
                localRepository?.markBookingCancelled(booking.id)
                Result.success(Unit)
            } else {
                localRepository?.markBookingCancelled(booking.id)
                    ?: throw IllegalStateException("Almacenamiento local SQLite no disponible.")
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser != null) {
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            Result.failure(e)
        }
    }
}

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val displayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE d MMM", Locale("es", "ES"))

    fun todayIso(): String = isoFormat.format(Calendar.getInstance().time)

    fun isSunday(dateIso: String): Boolean {
        return try {
            val parsed = isoFormat.parse(dateIso) ?: return false
            val cal = Calendar.getInstance().apply { time = parsed }
            cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        } catch (_: Exception) {
            false
        }
    }

    fun isValidBookableDate(dateIso: String): Boolean {
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(dateIso)) return false
        if (dateIso < todayIso()) return false
        return !isSunday(dateIso)
    }

    fun formatShortSpanish(dateIso: String): String {
        return try {
            val parsed = isoFormat.parse(dateIso) ?: return dateIso
            displayFormat.format(parsed).replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            dateIso
        }
    }

    fun upcomingOpenDates(daysAhead: Int = 14): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        val cal = Calendar.getInstance()
        var added = 0
        while (added < daysAhead) {
            if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
                val iso = isoFormat.format(cal.time)
                val label = displayFormat.format(cal.time).replaceFirstChar { it.uppercase() }
                list.add(iso to label)
                added++
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return list
    }

    fun availableTimesForDate(dateIso: String): List<String> {
        if (!isValidBookableDate(dateIso)) return emptyList()
        val today = todayIso()
        if (dateIso != today) return BarbershopCatalog.times
        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return BarbershopCatalog.times.filter { slot ->
            val hour = slot.substring(0, 2).toIntOrNull() ?: 0
            val min = slot.substring(3, 5).toIntOrNull() ?: 0
            hour * 60 + min > nowMinutes
        }
    }
}

class CompanionServerClient {
    suspend fun checkHealth(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val clean = baseUrl.trim().trimEnd('/')
            val url = URL("$clean/api/health")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
            }
            val code = conn.responseCode
            val body = BufferedReader(
                InputStreamReader(if (code in 200..299) conn.inputStream else conn.errorStream)
            ).use { it.readText() }
            conn.disconnect()
            if (code in 200..299) {
                val json = JSONObject(body)
                val runtime = when {
                    json.has("node") -> "Node.js ${json.optString("node")}"
                    json.has("python") -> "Python ${json.optString("python")}"
                    else -> "Servidor activo"
                }
                Result.success("Conectado ($runtime)")
            } else {
                Result.failure(IllegalStateException("HTTP $code: $body"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushBookingToCompanion(baseUrl: String, booking: Booking): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val clean = baseUrl.trim().trimEnd('/')
                val url = URL("$clean/api/bookings")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    doOutput = true
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val payload = JSONObject().apply {
                    put("name", booking.clientName)
                    if (!booking.clientPhone.isNullOrBlank()) put("phone", booking.clientPhone)
                    put("service", booking.serviceName)
                    put("barber", booking.barber)
                    put("date", booking.date)
                    put("time", booking.time)
                    if (!booking.notes.isNullOrBlank()) put("notes", booking.notes)
                }.toString()
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                val code = conn.responseCode
                val body = BufferedReader(
                    InputStreamReader(if (code in 200..299) conn.inputStream else conn.errorStream)
                ).use { it.readText() }
                conn.disconnect()
                if (code in 200..299) {
                    Result.success("Sincronizado con API REST")
                } else {
                    Result.failure(IllegalStateException("HTTP $code: $body"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
