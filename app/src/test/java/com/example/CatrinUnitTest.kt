package com.example

import com.example.data.BarbershopCatalog
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.CompanionJsonMapper
import com.example.data.DateUtils
import com.example.data.local.AiHistoryEntity
import com.example.data.local.CachedBookingEntity
import com.example.data.local.CatrinLocalDao
import com.example.data.local.CatrinLocalRepository
import com.example.data.local.ReferralEventEntity
import com.example.data.local.ReferralProfileEntity
import com.example.data.local.ReferralRepository
import com.example.data.local.ReferralValidation
import com.example.ui.components.buildGoogleMapsDirectionsUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeCatrinLocalDao : CatrinLocalDao {
    private val bookingsFlow = MutableStateFlow<List<CachedBookingEntity>>(emptyList())
    private val aiHistoryFlow = MutableStateFlow<List<AiHistoryEntity>>(emptyList())
    private val referralProfilesFlow = MutableStateFlow<Map<String, ReferralProfileEntity>>(emptyMap())
    private val referralEventsFlow = MutableStateFlow<List<ReferralEventEntity>>(emptyList())
    private var nextEventId = 1L
    private var nextAiId = 1L

    override fun observeBookingsCount(userId: String): Flow<Int> =
        bookingsFlow.map { list -> list.count { it.userId == userId } }

    override fun observeCachedBookings(userId: String): Flow<List<CachedBookingEntity>> =
        bookingsFlow.map { list -> list.filter { it.userId == userId } }

    override fun observePendingSlotsByDate(date: String): Flow<List<CachedBookingEntity>> =
        bookingsFlow.map { list -> list.filter { it.date == date && it.status == "pending" } }

    override suspend fun insertBooking(item: CachedBookingEntity) {
        bookingsFlow.value = bookingsFlow.value.filterNot { it.id == item.id } + item
    }

    override suspend fun insertBookings(items: List<CachedBookingEntity>) {
        val ids = items.map { it.id }.toSet()
        bookingsFlow.value = bookingsFlow.value.filterNot { it.id in ids } + items
    }

    override suspend fun updateBookingStatus(bookingId: String, status: String) {
        bookingsFlow.value = bookingsFlow.value.map {
            if (it.id == bookingId) it.copy(status = status) else it
        }
    }

    override suspend fun deleteBookingsForUser(userId: String) {
        bookingsFlow.value = bookingsFlow.value.filterNot { it.userId == userId }
    }

    override fun observeAiHistory(userId: String): Flow<List<AiHistoryEntity>> =
        aiHistoryFlow.map { list -> list.filter { it.userId == userId } }

    override fun observeAiHistoryCount(userId: String): Flow<Int> =
        aiHistoryFlow.map { list -> list.count { it.userId == userId } }

    override suspend fun insertAiRecord(record: AiHistoryEntity) {
        aiHistoryFlow.value = listOf(record.copy(id = nextAiId++)) + aiHistoryFlow.value
    }

    override suspend fun clearAiHistory(userId: String) {
        aiHistoryFlow.value = aiHistoryFlow.value.filterNot { it.userId == userId }
    }

    override fun observeReferralProfile(userId: String): Flow<ReferralProfileEntity?> =
        referralProfilesFlow.map { it[userId] }

    override suspend fun getReferralProfileOnce(userId: String): ReferralProfileEntity? =
        referralProfilesFlow.value[userId]

    override suspend fun getReferralProfileByCode(inviteCode: String): ReferralProfileEntity? =
        referralProfilesFlow.value.values.firstOrNull {
            it.inviteCode.equals(inviteCode, ignoreCase = true)
        }

    override suspend fun upsertReferralProfile(profile: ReferralProfileEntity) {
        referralProfilesFlow.value = referralProfilesFlow.value + (profile.userId to profile)
    }

    override fun observeReferralEvents(userId: String): Flow<List<ReferralEventEntity>> =
        referralEventsFlow.map { list -> list.filter { it.userId == userId } }

    override suspend fun insertReferralEvent(event: ReferralEventEntity) {
        referralEventsFlow.value = listOf(event.copy(id = nextEventId++)) + referralEventsFlow.value
    }
}

class CatrinUnitTest {

    private lateinit var dao: FakeCatrinLocalDao
    private lateinit var localRepo: CatrinLocalRepository
    private lateinit var referralRepo: ReferralRepository

    @Before
    fun setup() {
        dao = FakeCatrinLocalDao()
        localRepo = CatrinLocalRepository(dao)
        referralRepo = ReferralRepository(dao)
    }

    @Test
    fun `ensureProfile generates deterministic CATRIN invite code from phone`() = runTest {
        val profile = referralRepo.ensureProfile(
            userId = "phone_5551234567",
            phone = "+52 55 5123 4567"
        )
        assertEquals("CATRIN-4567", profile.inviteCode)
        assertEquals(0, profile.pointsBalance)
        assertEquals(0, profile.totalInvites)
    }

    @Test
    fun `validateFriendCode rejects self referral and invalid codes, accepts friend code`() = runTest {
        referralRepo.ensureProfile("phone_1111", "5551111")

        val selfResult = referralRepo.validateFriendCode("phone_1111", "catrin-1111")
        assertTrue(selfResult is ReferralValidation.Invalid)

        val badResult = referralRepo.validateFriendCode("phone_1111", "INVALID-99")
        assertTrue(badResult is ReferralValidation.Invalid)

        val validResult = referralRepo.validateFriendCode("phone_1111", " catrin-9876 ")
        assertTrue(validResult is ReferralValidation.Valid)
        val valid = validResult as ReferralValidation.Valid
        assertEquals("CATRIN-9876", valid.normalizedCode)
        assertEquals(BarbershopCatalog.REFERRAL_DISCOUNT_USD, valid.discountUsd)
    }

    @Test
    fun `recordBookingRewards credits referrer, adds loyalty points, and redeems 200 pts`() = runTest {
        referralRepo.ensureProfile("phone_ref", "5551111")
        referralRepo.ensureProfile("phone_friend", "5552222")

        referralRepo.recordBookingRewards(
            currentUserId = "phone_friend",
            phone = "5552222",
            bookingId = "cb-001",
            friendCodeUsed = "CATRIN-1111",
            redeemPoints = false,
            discountUsd = BarbershopCatalog.REFERRAL_DISCOUNT_USD
        )

        val referrerAfter = referralRepo.observeProfile("phone_ref").first()
        assertEquals(100, referrerAfter?.pointsBalance)
        assertEquals(1, referrerAfter?.totalInvites)

        val friendAfter = referralRepo.observeProfile("phone_friend").first()
        assertEquals(50, friendAfter?.pointsBalance)

        dao.upsertReferralProfile(
            ReferralProfileEntity(
                userId = "phone_loyal",
                inviteCode = "CATRIN-3333",
                pointsBalance = 200,
                totalInvites = 2
            )
        )
        referralRepo.recordBookingRewards(
            currentUserId = "phone_loyal",
            phone = "5553333",
            bookingId = "cb-002",
            friendCodeUsed = null,
            redeemPoints = true,
            discountUsd = BarbershopCatalog.REFERRAL_DISCOUNT_USD
        )
        val loyalAfter = referralRepo.observeProfile("phone_loyal").first()
        assertEquals(50, loyalAfter?.pointsBalance)
    }

    @Test
    fun `localRepository and CompanionJsonMapper preserve discounted booking and promo metadata`() = runTest {
        val openDate = DateUtils.upcomingOpenDates(7).first().first
        val booking = Booking(
            id = "cb-promo-1",
            userId = "phone_5559998888",
            clientName = "Carlos Mendoza",
            clientPhone = "5559998888",
            serviceName = "Corte clásico",
            barber = "Catrin",
            anyBarber = false,
            date = openDate,
            time = "12:00",
            price = 20L,
            duration = "45 min",
            status = BookingStatus.PENDING.raw,
            slotId = CompanionJsonMapper.slotIdFor(openDate, "12:00", "Catrin"),
            notes = "Promo referido",
            promoCodeUsed = "CATRIN-1111",
            discountUsd = 5L
        )

        localRepo.saveLocalBooking("phone_5559998888", booking)
        val stored = localRepo.observeLocalBookings("phone_5559998888").first()
        assertEquals(1, stored.size)
        assertEquals(20L, stored.first().price)
        assertEquals(5L, stored.first().discountUsd)
        assertEquals("CATRIN-1111", stored.first().promoCodeUsed)

        val summary = stored.first().formatInstagramSummary()
        assertTrue(summary.contains("-$5 (CATRIN-1111)"))
        assertTrue(summary.contains("Total: $20"))

        val entityRoundTrip = stored.first().let {
            CachedBookingEntity(
                id = it.id,
                userId = it.userId,
                clientName = it.clientName,
                clientPhone = it.clientPhone,
                serviceName = it.serviceName,
                barber = it.barber,
                anyBarber = it.anyBarber,
                date = it.date,
                time = it.time,
                price = it.price,
                duration = it.duration,
                status = it.status,
                slotId = it.slotId,
                notes = it.notes,
                promoCodeUsed = it.promoCodeUsed,
                discountUsd = it.discountUsd
            ).toBooking()
        }
        assertEquals(stored.first(), entityRoundTrip)
    }

    @Test
    fun `directions URL builds Google Maps route for Puerto Penasco shop`() {
        assertEquals(1, BarbershopCatalog.flagshipLocations.size)
        val mexico = BarbershopCatalog.flagshipLocations.first { it.id == "mexico" }

        assertEquals(31.306705, mexico.latitude, 0.0001)
        assertEquals(-113.5394319, mexico.longitude, 0.0001)
        assertEquals("Av. Coahuila 444, Benito Juárez, 83554 Puerto Peñasco, Son.", mexico.address)
        assertEquals("https://maps.app.goo.gl/pQAGbNZB6USnxyFR8", mexico.mapsUrl)
        assertTrue(BarbershopCatalog.times.contains("09:15"))

        val mxWithOrigin = buildGoogleMapsDirectionsUrl(mexico, 31.31 to -113.54)
        assertTrue(mxWithOrigin.contains("origin=31.31,-113.54"))
        assertTrue(mxWithOrigin.contains("destination=${mexico.latitude},${mexico.longitude}"))
        assertTrue(mxWithOrigin.contains("travelmode=driving"))

        val mxNoOrigin = buildGoogleMapsDirectionsUrl(mexico, null)
        assertFalse(mxNoOrigin.contains("origin="))
        assertTrue(mxNoOrigin.contains("destination=${mexico.latitude},${mexico.longitude}"))
        assertTrue(mxNoOrigin.contains("travelmode=driving"))

        assertEquals(4, BarbershopCatalog.shopPhotos.size)
        assertEquals(4, BarbershopCatalog.galleryWorks.size)
        assertTrue(BarbershopCatalog.galleryWorks.all { it.drawableRes != null })
    }
}
