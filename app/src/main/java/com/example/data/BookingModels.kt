package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

enum class BookingStatus(val raw: String, val displayLabel: String) {
    PENDING("pending", "Pendiente"),
    CANCELLED("cancelled", "Cancelada");

    companion object {
        fun fromRaw(raw: String): BookingStatus =
            entries.firstOrNull { it.raw == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientPhone: String? = null,
    val serviceName: String = "",
    val barber: String = "",
    val anyBarber: Boolean = false,
    val date: String = "",
    val time: String = "",
    val price: Long = 0L,
    val duration: String = "",
    val status: String = BookingStatus.PENDING.raw,
    val slotId: String = "",
    val notes: String? = null,
    val promoCodeUsed: String? = null,
    val discountUsd: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun bookingStatus(): BookingStatus = BookingStatus.fromRaw(status)

    fun formatInstagramSummary(): String = buildString {
        appendLine("Hola, quiero consultar disponibilidad para una cita:")
        appendLine("Nombre: $clientName")
        if (!clientPhone.isNullOrBlank()) {
            appendLine("Teléfono: $clientPhone")
        }
        appendLine("Servicio: $serviceName")
        appendLine("Barbero: ${if (anyBarber) "Sin preferencia ($barber)" else barber}")
        appendLine("Fecha: $date")
        appendLine("Hora: $time")
        if (discountUsd > 0L) {
            appendLine("Descuento: -$$discountUsd${promoCodeUsed?.let { " ($it)" } ?: ""}")
        }
        appendLine("Total: $$price")
        if (!notes.isNullOrBlank()) {
            appendLine("Notas: $notes")
        }
        if (id.isNotBlank()) {
            append("Folio: $id")
        }
    }.trim()
}

@Keep
@IgnoreExtraProperties
data class BookedSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookingId: String = "",
    val date: String = "",
    val time: String = "",
    val barber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object CompanionJsonMapper {
    fun slotIdFor(date: String, time: String, barber: String): String {
        val cleanTime = time.replace(":", "")
        return "${date}_${cleanTime}_${barber}"
    }

    fun bookingsToCompanionJson(bookings: List<Booking>): String {
        val array = JSONArray()
        bookings.forEach { booking ->
            val obj = JSONObject().apply {
                put("id", booking.id)
                put("name", booking.clientName)
                if (!booking.clientPhone.isNullOrBlank()) {
                    put("phone", booking.clientPhone)
                }
                put("service", booking.serviceName)
                put("barber", booking.barber)
                put("date", booking.date)
                put("time", booking.time)
                put("price", booking.price)
                if (!booking.promoCodeUsed.isNullOrBlank()) {
                    put("promoCode", booking.promoCodeUsed)
                }
                if (booking.discountUsd > 0L) {
                    put("discountUsd", booking.discountUsd)
                }
                put("duration", booking.duration)
                put("status", booking.status)
                if (!booking.notes.isNullOrBlank()) {
                    put("notes", booking.notes)
                }
                val ts = (booking.createdAt ?: Timestamp.now()).toDate().toInstant().toString()
                put("createdAt", ts)
            }
            array.put(obj)
        }
        return array.toString(2)
    }
}
