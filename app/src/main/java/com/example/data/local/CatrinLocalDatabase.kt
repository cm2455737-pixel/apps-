package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.BarbershopCatalog
import com.example.data.BookedSlot
import com.example.data.Booking
import com.example.data.BookingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.absoluteValue

@Entity(tableName = "cached_bookings")
data class CachedBookingEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val clientName: String,
    val clientPhone: String?,
    val serviceName: String,
    val barber: String,
    val anyBarber: Boolean = false,
    val date: String,
    val time: String,
    val price: Long,
    val duration: String,
    val status: String,
    val slotId: String = "",
    val notes: String? = null,
    val promoCodeUsed: String? = null,
    val discountUsd: Long = 0L,
    val syncedAt: Long = System.currentTimeMillis()
) {
    fun toBooking(): Booking = Booking(
        id = id,
        userId = userId,
        clientName = clientName,
        clientPhone = clientPhone,
        serviceName = serviceName,
        barber = barber,
        anyBarber = anyBarber,
        date = date,
        time = time,
        price = price,
        duration = duration,
        status = status,
        slotId = slotId,
        notes = notes,
        promoCodeUsed = promoCodeUsed,
        discountUsd = discountUsd
    )
}

fun Booking.toCachedEntity(ownerId: String = userId): CachedBookingEntity = CachedBookingEntity(
    id = id,
    userId = ownerId,
    clientName = clientName,
    clientPhone = clientPhone,
    serviceName = serviceName,
    barber = barber,
    anyBarber = anyBarber,
    date = date,
    time = time,
    price = price,
    duration = duration,
    status = status,
    slotId = slotId,
    notes = notes,
    promoCodeUsed = promoCodeUsed,
    discountUsd = discountUsd
)

@Entity(tableName = "ai_history")
data class AiHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val kind: String,
    val prompt: String,
    val response: String,
    val modelId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "referral_profiles")
data class ReferralProfileEntity(
    @PrimaryKey val userId: String,
    val inviteCode: String,
    val pointsBalance: Int = 0,
    val totalInvites: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "referral_events")
data class ReferralEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val bookingId: String,
    val codeUsed: String,
    val pointsDelta: Int,
    val discountUsd: Long,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface CatrinLocalDao {
    @Query("SELECT COUNT(*) FROM cached_bookings WHERE userId = :userId")
    fun observeBookingsCount(userId: String): Flow<Int>

    @Query("SELECT * FROM cached_bookings WHERE userId = :userId ORDER BY date ASC, time ASC")
    fun observeCachedBookings(userId: String): Flow<List<CachedBookingEntity>>

    @Query("SELECT * FROM cached_bookings WHERE date = :date AND status = 'pending'")
    fun observePendingSlotsByDate(date: String): Flow<List<CachedBookingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(item: CachedBookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(items: List<CachedBookingEntity>)

    @Query("UPDATE cached_bookings SET status = :status WHERE id = :bookingId")
    suspend fun updateBookingStatus(bookingId: String, status: String)

    @Query("DELETE FROM cached_bookings WHERE userId = :userId")
    suspend fun deleteBookingsForUser(userId: String)

    @Transaction
    suspend fun replaceUserBookings(userId: String, items: List<CachedBookingEntity>) {
        deleteBookingsForUser(userId)
        if (items.isNotEmpty()) {
            insertBookings(items)
        }
    }

    @Query("SELECT * FROM ai_history WHERE userId = :userId ORDER BY createdAt DESC LIMIT 50")
    fun observeAiHistory(userId: String): Flow<List<AiHistoryEntity>>

    @Query("SELECT COUNT(*) FROM ai_history WHERE userId = :userId")
    fun observeAiHistoryCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiRecord(record: AiHistoryEntity)

    @Query("DELETE FROM ai_history WHERE userId = :userId")
    suspend fun clearAiHistory(userId: String)

    // Referral & Loyalty Points
    @Query("SELECT * FROM referral_profiles WHERE userId = :userId LIMIT 1")
    fun observeReferralProfile(userId: String): Flow<ReferralProfileEntity?>

    @Query("SELECT * FROM referral_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getReferralProfileOnce(userId: String): ReferralProfileEntity?

    @Query("SELECT * FROM referral_profiles WHERE inviteCode = :inviteCode LIMIT 1")
    suspend fun getReferralProfileByCode(inviteCode: String): ReferralProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferralProfile(profile: ReferralProfileEntity)

    @Query("SELECT * FROM referral_events WHERE userId = :userId ORDER BY createdAt DESC LIMIT 30")
    fun observeReferralEvents(userId: String): Flow<List<ReferralEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferralEvent(event: ReferralEventEntity)
}

@Database(
    entities = [
        CachedBookingEntity::class,
        AiHistoryEntity::class,
        ReferralProfileEntity::class,
        ReferralEventEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CatrinLocalDatabase : RoomDatabase() {
    abstract fun catrinDao(): CatrinLocalDao

    companion object {
        @Volatile
        private var instance: CatrinLocalDatabase? = null

        fun getInstance(context: Context): CatrinLocalDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CatrinLocalDatabase::class.java,
                    "catrin_local_sql.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

class CatrinLocalRepository(private val dao: CatrinLocalDao) {
    fun observeCachedBookingsCount(userId: String): Flow<Int> = dao.observeBookingsCount(userId)

    fun observeCachedBookings(userId: String): Flow<List<CachedBookingEntity>> =
        dao.observeCachedBookings(userId)

    fun observeLocalBookings(userId: String): Flow<List<Booking>> =
        dao.observeCachedBookings(userId).map { list ->
            list.map { it.toBooking() }.sortedWith(
                compareBy<Booking> { it.bookingStatus() != BookingStatus.PENDING }
                    .thenBy { it.date }
                    .thenBy { it.time }
            )
        }

    fun observePendingSlotsForDate(date: String): Flow<List<BookedSlot>> =
        dao.observePendingSlotsByDate(date).map { list ->
            list.map { entity ->
                BookedSlot(
                    id = entity.slotId.ifBlank { "${entity.date}_${entity.time.replace(":", "")}_${entity.barber}" },
                    userId = entity.userId,
                    bookingId = entity.id,
                    date = entity.date,
                    time = entity.time,
                    barber = entity.barber
                )
            }
        }

    suspend fun saveLocalBooking(userId: String, booking: Booking) {
        dao.insertBooking(booking.toCachedEntity(userId))
    }

    suspend fun markBookingCancelled(bookingId: String) {
        dao.updateBookingStatus(bookingId, BookingStatus.CANCELLED.raw)
    }

    fun observeAiHistory(userId: String): Flow<List<AiHistoryEntity>> =
        dao.observeAiHistory(userId)

    fun observeAiHistoryCount(userId: String): Flow<Int> =
        dao.observeAiHistoryCount(userId)

    suspend fun syncBookingsSnapshot(userId: String, bookings: List<Booking>) {
        val entities = bookings.map { it.toCachedEntity(userId) }
        dao.replaceUserBookings(userId, entities)
    }

    suspend fun saveAiInteraction(
        userId: String,
        kind: String,
        prompt: String,
        response: String,
        modelId: String
    ) {
        dao.insertAiRecord(
            AiHistoryEntity(
                userId = userId,
                kind = kind,
                prompt = prompt.take(500),
                response = response.take(4000),
                modelId = modelId
            )
        )
    }

    suspend fun clearAiHistory(userId: String) {
        dao.clearAiHistory(userId)
    }
}

sealed interface ReferralValidation {
    data class Valid(val normalizedCode: String, val discountUsd: Long) : ReferralValidation
    data class Invalid(val reasonEs: String, val reasonEn: String) : ReferralValidation
}

class ReferralRepository(private val dao: CatrinLocalDao) {
    fun generateInviteCode(userId: String, phone: String = ""): String {
        val digits = phone.filter { it.isDigit() }.ifBlank { userId.filter { it.isDigit() } }
        val suffix = if (digits.length >= 4) {
            digits.takeLast(4)
        } else {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            var hash = userId.hashCode().absoluteValue
            buildString {
                repeat(4) {
                    append(chars[hash % chars.length])
                    hash /= chars.length
                }
            }
        }
        return "CATRIN-$suffix"
    }

    fun observeProfile(userId: String): Flow<ReferralProfileEntity?> =
        dao.observeReferralProfile(userId)

    fun observeEvents(userId: String): Flow<List<ReferralEventEntity>> =
        dao.observeReferralEvents(userId)

    suspend fun ensureProfile(userId: String, phone: String = ""): ReferralProfileEntity {
        val existing = dao.getReferralProfileOnce(userId)
        if (existing != null) return existing
        val baseCode = generateInviteCode(userId, phone)
        val occupied = dao.getReferralProfileByCode(baseCode)
        val finalCode = if (occupied == null || occupied.userId == userId) {
            baseCode
        } else {
            val extra = (userId.hashCode().absoluteValue % 90) + 10
            "$baseCode$extra"
        }
        val created = ReferralProfileEntity(
            userId = userId,
            inviteCode = finalCode
        )
        dao.upsertReferralProfile(created)
        return created
    }

    suspend fun validateFriendCode(
        currentUserId: String,
        rawCode: String
    ): ReferralValidation {
        val normalized = rawCode.trim().uppercase()
        if (!Regex("""^CATRIN-[A-Z0-9]{4,8}$""").matches(normalized)) {
            return ReferralValidation.Invalid(
                reasonEs = "Usa un código válido tipo CATRIN-1234.",
                reasonEn = "Enter a valid invite code like CATRIN-1234."
            )
        }
        val ownProfile = dao.getReferralProfileOnce(currentUserId)
        if (ownProfile != null && ownProfile.inviteCode.equals(normalized, ignoreCase = true)) {
            return ReferralValidation.Invalid(
                reasonEs = "No puedes usar tu propio código de referido.",
                reasonEn = "You cannot apply your own referral invite code."
            )
        }
        return ReferralValidation.Valid(
            normalizedCode = normalized,
            discountUsd = BarbershopCatalog.REFERRAL_DISCOUNT_USD
        )
    }

    @Transaction
    suspend fun recordBookingRewards(
        currentUserId: String,
        phone: String,
        bookingId: String,
        friendCodeUsed: String?,
        redeemPoints: Boolean,
        discountUsd: Long
    ) {
        val currentProfile = ensureProfile(currentUserId, phone)
        val normalizedCode = friendCodeUsed?.trim()?.uppercase()?.takeIf { it.isNotBlank() }

        var newBalance = currentProfile.pointsBalance
        if (redeemPoints && currentProfile.pointsBalance >= BarbershopCatalog.POINTS_REDEMPTION_COST) {
            newBalance -= BarbershopCatalog.POINTS_REDEMPTION_COST
            dao.insertReferralEvent(
                ReferralEventEntity(
                    userId = currentUserId,
                    bookingId = bookingId,
                    codeUsed = "PTS-${BarbershopCatalog.POINTS_REDEMPTION_COST}",
                    pointsDelta = -BarbershopCatalog.POINTS_REDEMPTION_COST,
                    discountUsd = discountUsd,
                    summary = "Canje de ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts (-$$discountUsd)"
                )
            )
        } else if (normalizedCode != null && !normalizedCode.equals(currentProfile.inviteCode, ignoreCase = true)) {
            dao.insertReferralEvent(
                ReferralEventEntity(
                    userId = currentUserId,
                    bookingId = bookingId,
                    codeUsed = normalizedCode,
                    pointsDelta = 0,
                    discountUsd = discountUsd,
                    summary = "Descuento referido $normalizedCode (-$$discountUsd)"
                )
            )
            val referrer = dao.getReferralProfileByCode(normalizedCode)
            if (referrer != null && referrer.userId != currentUserId) {
                dao.upsertReferralProfile(
                    referrer.copy(
                        pointsBalance = referrer.pointsBalance + BarbershopCatalog.REFERRAL_POINTS_EARNED,
                        totalInvites = referrer.totalInvites + 1,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                dao.insertReferralEvent(
                    ReferralEventEntity(
                        userId = referrer.userId,
                        bookingId = bookingId,
                        codeUsed = normalizedCode,
                        pointsDelta = BarbershopCatalog.REFERRAL_POINTS_EARNED,
                        discountUsd = 0L,
                        summary = "+${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts por amigo invitado"
                    )
                )
            }
        }

        // Loyalty points earned for completing a booking
        newBalance += BarbershopCatalog.BOOKING_LOYALTY_POINTS
        dao.upsertReferralProfile(
            currentProfile.copy(
                pointsBalance = newBalance,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.insertReferralEvent(
            ReferralEventEntity(
                userId = currentUserId,
                bookingId = bookingId,
                codeUsed = currentProfile.inviteCode,
                pointsDelta = BarbershopCatalog.BOOKING_LOYALTY_POINTS,
                discountUsd = 0L,
                summary = "+${BarbershopCatalog.BOOKING_LOYALTY_POINTS} pts por cita reservada"
            )
        )
    }
}
