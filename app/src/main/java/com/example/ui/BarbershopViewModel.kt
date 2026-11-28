package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CatrinAiModelMode
import com.example.ai.CatrinAiService
import com.example.ai.CatrinAudioRecorder
import com.example.ai.CatrinLiveVoice
import com.example.ai.MapsGroundingSource
import com.example.data.BarbershopCatalog
import com.example.data.BookedSlot
import com.example.data.Booking
import com.example.data.BookingRepository
import com.example.data.CompanionJsonMapper
import com.example.data.CompanionServerClient
import com.example.data.DateUtils
import com.example.data.ShopLocation
import com.example.data.local.AiHistoryEntity
import com.example.data.local.CatrinLocalRepository
import com.example.data.local.ReferralEventEntity
import com.example.data.local.ReferralProfileEntity
import com.example.data.local.ReferralRepository
import com.example.data.local.ReferralValidation
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object Connecting : LiveVoiceUiState
    data class Active(val voice: CatrinLiveVoice) : LiveVoiceUiState
    data class Error(val message: String) : LiveVoiceUiState
}

data class BookingFormState(
    val clientName: String = "",
    val clientPhone: String = "",
    val selectedService: String = "",
    val selectedBarber: String = BarbershopCatalog.BARBER_ANY,
    val selectedDate: String = DateUtils.upcomingOpenDates(1).firstOrNull()?.first ?: "",
    val selectedTime: String = "",
    val notes: String = "",
    val referralCodeInput: String = "",
    val appliedReferralCode: String? = null,
    val redeemPointsSelected: Boolean = false,
    val discountUsd: Long = 0L,
    val referralFeedback: String? = null,
    val referralError: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val confirmedBooking: Booking? = null
) {
    val stepCompletionCount: Int
        get() {
            val steps = listOf(
                selectedService.isNotBlank(),
                DateUtils.isValidBookableDate(selectedDate),
                DateUtils.isValidBookableDate(selectedDate) && selectedTime.isNotBlank(),
                clientPhone.filter { it.isDigit() }.length >= 7
            )
            val firstIncomplete = steps.indexOf(false)
            return if (firstIncomplete == -1) steps.size else firstIncomplete
        }
}

data class DanielMessage(
    val id: Long,
    val text: String,
    val fromUser: Boolean,
    val isStreaming: Boolean = false,
    val modelLabel: String? = null,
    val mapsSources: List<MapsGroundingSource> = emptyList(),
    val showServicesShortcut: Boolean = false,
    val showBookingShortcut: Boolean = false
)

@OptIn(PublicPreviewAPI::class)
class BarbershopViewModel(
    private val repository: BookingRepository,
    private val currentUserId: String,
    defaultDisplayName: String,
    defaultPhone: String = "",
    private val localRepository: CatrinLocalRepository? = null,
    private val referralRepository: ReferralRepository? = null,
    private val aiService: CatrinAiService = CatrinAiService()
) : ViewModel() {

    private val companionClient = CompanionServerClient()
    private val audioRecorder = CatrinAudioRecorder()

    private val _language = MutableStateFlow(AppLanguage.ES)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val bookingsState: StateFlow<UiState<List<Booking>>> = repository.observeUserBookings(currentUserId)
        .onEach { list ->
            if (!currentUserId.startsWith("phone_")) {
                localRepository?.let { repo ->
                    viewModelScope.launch {
                        try {
                            repo.syncBookingsSnapshot(currentUserId, list)
                        } catch (e: Exception) {
                            Log.w(TAG, "Local SQLite cache sync failed", e)
                        }
                    }
                }
            }
        }
        .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing bookings", rootError)
            emit(
                UiState.Error(
                    rootError.localizedMessage ?: AppStrings.t(
                        _language.value,
                        "No se pudieron cargar tus citas.",
                        "Could not load your appointments."
                    )
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val cachedBookingsCount: StateFlow<Int> = (
        localRepository?.observeCachedBookingsCount(currentUserId) ?: flowOf(0)
        ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0
    )

    val aiHistoryRecords: StateFlow<List<AiHistoryEntity>> = (
        localRepository?.observeAiHistory(currentUserId) ?: flowOf(emptyList())
        ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val referralProfile: StateFlow<ReferralProfileEntity?> = (
        referralRepository?.observeProfile(currentUserId) ?: flowOf(null)
        ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    val referralEvents: StateFlow<List<ReferralEventEntity>> = (
        referralRepository?.observeEvents(currentUserId) ?: flowOf(emptyList())
        ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private val _selectedShopLocation = MutableStateFlow(BarbershopCatalog.flagshipLocations.first())
    val selectedShopLocation: StateFlow<ShopLocation> = _selectedShopLocation.asStateFlow()

    private val _formState = MutableStateFlow(
        BookingFormState(
            clientName = defaultDisplayName.take(70),
            clientPhone = defaultPhone.take(25)
        )
    )
    val formState: StateFlow<BookingFormState> = _formState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val bookedSlotsForDate: StateFlow<List<BookedSlot>> = _formState
        .map { it.selectedDate }
        .flatMapLatest { date ->
            repository.observeSlotsForDate(date)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing slots for $date", firestoreError ?: error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _companionUrl = MutableStateFlow("http://10.0.2.2:6000")
    val companionUrl: StateFlow<String> = _companionUrl.asStateFlow()

    private val _companionStatus = MutableStateFlow<String?>(null)
    val companionStatus: StateFlow<String?> = _companionStatus.asStateFlow()

    private var messageCounter = 1L
    private val _chatMessages = MutableStateFlow(listOf(createWelcomeMessage(AppLanguage.ES)))
    val chatMessages: StateFlow<List<DanielMessage>> = _chatMessages.asStateFlow()

    private val _selectedAiModel = MutableStateFlow(CatrinAiModelMode.FLASH_BALANCED)
    val selectedAiModel: StateFlow<CatrinAiModelMode> = _selectedAiModel.asStateFlow()

    private val _mapsGroundingEnabled = MutableStateFlow(false)
    val mapsGroundingEnabled: StateFlow<Boolean> = _mapsGroundingEnabled.asStateFlow()

    private val _aiChatUiState = MutableStateFlow<UiState<Unit>>(UiState.Success(Unit))
    val aiChatUiState: StateFlow<UiState<Unit>> = _aiChatUiState.asStateFlow()

    private val _userCoordinates = MutableStateFlow<Pair<Double, Double>?>(null)
    val userCoordinates: StateFlow<Pair<Double, Double>?> = _userCoordinates.asStateFlow()

    private var userLatitude: Double? = null
    private var userLongitude: Double? = null

    val isRecordingAudio: StateFlow<Boolean> = audioRecorder.isRecording
    val recordingAmplitude: StateFlow<Float> = audioRecorder.amplitude

    private val _transcriptionState = MutableStateFlow<UiState<String>?>(null)
    val transcriptionState: StateFlow<UiState<String>?> = _transcriptionState.asStateFlow()

    private val _selectedLiveVoice = MutableStateFlow(CatrinLiveVoice.FENRIR)
    val selectedLiveVoice: StateFlow<CatrinLiveVoice> = _selectedLiveVoice.asStateFlow()

    private val _liveVoiceState = MutableStateFlow<LiveVoiceUiState>(LiveVoiceUiState.Idle)
    val liveVoiceState: StateFlow<LiveVoiceUiState> = _liveVoiceState.asStateFlow()

    private var chatJob: Job? = null
    private var transcribeJob: Job? = null
    private var liveSession: LiveSession? = null

    init {
        if (referralRepository != null) {
            viewModelScope.launch {
                try {
                    referralRepository.ensureProfile(currentUserId, defaultPhone)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to ensure referral profile", e)
                }
            }
        }
    }

    private fun createWelcomeMessage(lang: AppLanguage): DanielMessage = DanielMessage(
        id = messageCounter++,
        text = AppStrings.t(
            lang,
            "¡Hola! Soy Daniel con Gemini AI. Pregúntame sobre cortes, precios, barberos, mapas cercanos o dicta tu mensaje por voz.",
            "Hi! I'm Daniel powered by Gemini AI. Ask about cuts, pricing, barbers, nearby Maps spots, or dictate by voice."
        ),
        fromUser = false,
        modelLabel = "Gemini AI"
    )

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.ES) AppLanguage.EN else AppLanguage.ES
        _language.value = next
        if (_chatMessages.value.size == 1 && !_chatMessages.value.first().fromUser) {
            _chatMessages.value = listOf(createWelcomeMessage(next))
        }
    }

    fun selectAiModel(mode: CatrinAiModelMode) {
        _selectedAiModel.value = mode
    }

    fun setMapsGroundingEnabled(enabled: Boolean) {
        _mapsGroundingEnabled.value = enabled
    }

    fun selectShopLocation(location: ShopLocation) {
        _selectedShopLocation.value = location
    }

    fun updateUserCoordinates(lat: Double, lng: Double) {
        userLatitude = lat
        userLongitude = lng
        _userCoordinates.value = lat to lng
    }

    fun updateClientName(name: String) {
        _formState.update { it.copy(clientName = name.take(70), errorMessage = null) }
    }

    fun updateClientPhone(phone: String) {
        _formState.update { it.copy(clientPhone = phone.take(25), errorMessage = null) }
    }

    fun selectService(serviceName: String) {
        _formState.update { it.copy(selectedService = serviceName, errorMessage = null) }
    }

    fun selectBarber(barber: String) {
        _formState.update {
            it.copy(selectedBarber = barber, selectedTime = "", errorMessage = null)
        }
    }

    fun selectDate(dateIso: String) {
        _formState.update {
            it.copy(selectedDate = dateIso, selectedTime = "", errorMessage = null)
        }
    }

    fun selectTime(time: String) {
        _formState.update { it.copy(selectedTime = time, errorMessage = null) }
    }

    fun updateNotes(notes: String) {
        _formState.update { it.copy(notes = notes.take(200), errorMessage = null) }
    }

    fun updateReferralCodeInput(raw: String) {
        _formState.update {
            it.copy(
                referralCodeInput = raw.uppercase().take(24),
                referralError = null
            )
        }
    }

    fun applyReferralCode() {
        val raw = _formState.value.referralCodeInput
        val lang = _language.value
        val repo = referralRepository
        if (repo == null) {
            val clean = raw.trim().uppercase()
            if (!Regex("""^CATRIN-[A-Z0-9]{4,8}$""").matches(clean)) {
                _formState.update {
                    it.copy(
                        referralError = AppStrings.t(lang, "Usa un código válido tipo CATRIN-1234.", "Enter a valid invite code like CATRIN-1234."),
                        referralFeedback = null
                    )
                }
                return
            }
            _formState.update {
                it.copy(
                    appliedReferralCode = clean,
                    redeemPointsSelected = false,
                    discountUsd = BarbershopCatalog.REFERRAL_DISCOUNT_USD,
                    referralError = null,
                    referralFeedback = AppStrings.t(
                        lang,
                        "Código $clean aplicado (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD}).",
                        "Code $clean applied (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD})."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            when (val res = repo.validateFriendCode(currentUserId, raw)) {
                is ReferralValidation.Valid -> {
                    _formState.update {
                        it.copy(
                            referralCodeInput = res.normalizedCode,
                            appliedReferralCode = res.normalizedCode,
                            redeemPointsSelected = false,
                            discountUsd = res.discountUsd,
                            referralError = null,
                            referralFeedback = AppStrings.t(
                                lang,
                                "Código ${res.normalizedCode} aplicado (-$${res.discountUsd}). Tu amigo recibe +${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts.",
                                "Code ${res.normalizedCode} applied (-$${res.discountUsd}). Your friend earns +${BarbershopCatalog.REFERRAL_POINTS_EARNED} pts."
                            )
                        )
                    }
                }
                is ReferralValidation.Invalid -> {
                    _formState.update {
                        it.copy(
                            appliedReferralCode = null,
                            discountUsd = if (it.redeemPointsSelected) BarbershopCatalog.REFERRAL_DISCOUNT_USD else 0L,
                            referralFeedback = null,
                            referralError = AppStrings.t(lang, res.reasonEs, res.reasonEn)
                        )
                    }
                }
            }
        }
    }

    fun clearReferralDiscount() {
        _formState.update {
            it.copy(
                referralCodeInput = "",
                appliedReferralCode = null,
                redeemPointsSelected = false,
                discountUsd = 0L,
                referralFeedback = null,
                referralError = null
            )
        }
    }

    fun togglePointsRedemption() {
        val lang = _language.value
        val balance = referralProfile.value?.pointsBalance ?: 0
        val current = _formState.value.redeemPointsSelected
        if (!current && balance < BarbershopCatalog.POINTS_REDEMPTION_COST) {
            _formState.update {
                it.copy(
                    referralError = AppStrings.t(
                        lang,
                        "Necesitas ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts para canjear (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD}). Tienes $balance pts.",
                        "You need ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts to redeem (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD}). Balance: $balance pts."
                    )
                )
            }
            return
        }
        val next = !current
        _formState.update {
            it.copy(
                redeemPointsSelected = next,
                appliedReferralCode = if (next) null else it.appliedReferralCode,
                discountUsd = if (next) BarbershopCatalog.REFERRAL_DISCOUNT_USD else {
                    if (it.appliedReferralCode != null) BarbershopCatalog.REFERRAL_DISCOUNT_USD else 0L
                },
                referralError = null,
                referralFeedback = if (next) {
                    AppStrings.t(
                        lang,
                        "Canje de ${BarbershopCatalog.POINTS_REDEMPTION_COST} pts activado (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD}).",
                        "${BarbershopCatalog.POINTS_REDEMPTION_COST} pts reward active (-$${BarbershopCatalog.REFERRAL_DISCOUNT_USD})."
                    )
                } else null
            )
        }
    }

    fun dismissBookingConfirmation() {
        _formState.update { it.copy(confirmedBooking = null) }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun submitBooking() {
        val state = _formState.value
        val lang = _language.value
        if (state.isSubmitting) return

        val cleanPhone = state.clientPhone.trim()
        val phoneDigits = cleanPhone.filter { it.isDigit() }
        if (phoneDigits.length !in 7..25 || cleanPhone.length !in 7..25) {
            _formState.update {
                it.copy(
                    errorMessage = AppStrings.t(
                        lang,
                        "Escribe un teléfono válido (al menos 7 dígitos).",
                        "Enter a valid phone number (at least 7 digits)."
                    )
                )
            }
            return
        }
        val cleanName = state.clientName.trim().ifBlank { "Cliente ${phoneDigits.takeLast(4)}" }
        if (state.selectedService.isBlank()) {
            _formState.update {
                it.copy(errorMessage = AppStrings.t(lang, "Selecciona un servicio para continuar.", "Select a service to continue."))
            }
            return
        }
        if (!DateUtils.isValidBookableDate(state.selectedDate)) {
            _formState.update {
                it.copy(errorMessage = AppStrings.t(lang, "Elige una fecha válida de lunes a sábado.", "Choose a valid date (Mon–Sat)."))
            }
            return
        }
        if (state.selectedTime.isBlank()) {
            _formState.update {
                it.copy(errorMessage = AppStrings.t(lang, "Selecciona un horario disponible.", "Select an available time slot."))
            }
            return
        }

        val promoUsed = when {
            state.redeemPointsSelected -> "PTS-${BarbershopCatalog.POINTS_REDEMPTION_COST}"
            !state.appliedReferralCode.isNullOrBlank() -> state.appliedReferralCode
            else -> null
        }

        _formState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.createBooking(
                clientName = cleanName,
                clientPhone = cleanPhone,
                serviceName = state.selectedService,
                requestedBarber = state.selectedBarber,
                date = state.selectedDate,
                time = state.selectedTime,
                notes = state.notes,
                existingSlotsOnDate = bookedSlotsForDate.value,
                localUserId = currentUserId,
                promoCodeUsed = promoUsed,
                discountUsd = state.discountUsd
            )
            result.fold(
                onSuccess = { booking ->
                    try {
                        referralRepository?.recordBookingRewards(
                            currentUserId = currentUserId,
                            phone = cleanPhone,
                            bookingId = booking.id,
                            friendCodeUsed = state.appliedReferralCode,
                            redeemPoints = state.redeemPointsSelected,
                            discountUsd = booking.discountUsd
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Referral points ledger update failed", e)
                    }
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedTime = "",
                            notes = "",
                            referralCodeInput = "",
                            appliedReferralCode = null,
                            redeemPointsSelected = false,
                            discountUsd = 0L,
                            referralFeedback = null,
                            referralError = null,
                            errorMessage = null,
                            confirmedBooking = booking
                        )
                    }
                },
                onFailure = { error ->
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.localizedMessage ?: AppStrings.t(
                                lang,
                                "No se pudo guardar la cita.",
                                "Could not save appointment."
                            )
                        )
                    }
                }
            )
        }
    }

    fun cancelBooking(booking: Booking) {
        val lang = _language.value
        viewModelScope.launch {
            repository.cancelBooking(booking).fold(
                onSuccess = {
                    _actionMessage.value = AppStrings.t(
                        lang,
                        "Cita cancelada y horario liberado.",
                        "Appointment cancelled and time slot released."
                    )
                },
                onFailure = { error ->
                    _actionMessage.value = error.localizedMessage ?: AppStrings.t(
                        lang,
                        "No se pudo cancelar la cita.",
                        "Could not cancel appointment."
                    )
                }
            )
        }
    }

    fun updateCompanionUrl(url: String) {
        _companionUrl.value = url
    }

    fun testCompanionServer() {
        val url = _companionUrl.value
        val lang = _language.value
        _companionStatus.value = AppStrings.t(lang, "Probando conexión...", "Testing connection...")
        viewModelScope.launch {
            companionClient.checkHealth(url).fold(
                onSuccess = { status -> _companionStatus.value = status },
                onFailure = { err ->
                    _companionStatus.value = AppStrings.t(
                        lang,
                        "Sin conexión: ${err.localizedMessage ?: "verifica node server.js o python app.py"}",
                        "Disconnected: ${err.localizedMessage ?: "check node server.js or python app.py"}"
                    )
                }
            )
        }
    }

    fun syncLatestBookingToCompanion(booking: Booking) {
        val url = _companionUrl.value
        val lang = _language.value
        _companionStatus.value = AppStrings.t(lang, "Enviando JSON al servidor...", "Sending JSON to server...")
        viewModelScope.launch {
            companionClient.pushBookingToCompanion(url, booking).fold(
                onSuccess = { msg -> _companionStatus.value = msg },
                onFailure = { err ->
                    _companionStatus.value = AppStrings.t(
                        lang,
                        "Error al sincronizar: ${err.localizedMessage ?: "revisa la URL"}",
                        "Sync failed: ${err.localizedMessage ?: "check URL"}"
                    )
                }
            )
        }
    }

    fun exportBookingsJson(bookings: List<Booking>): String =
        CompanionJsonMapper.bookingsToCompanionJson(bookings)

    fun resetDanielThread() {
        chatJob?.cancel()
        _aiChatUiState.value = UiState.Success(Unit)
        _chatMessages.value = listOf(createWelcomeMessage(_language.value))
    }

    fun sendDanielMessage(rawText: String, forceMapsGrounding: Boolean = false) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        if (forceMapsGrounding) {
            _mapsGroundingEnabled.value = true
        }
        val lang = _language.value
        val mode = _selectedAiModel.value
        val useMaps = _mapsGroundingEnabled.value || forceMapsGrounding

        val priorHistory: List<Content> = _chatMessages.value
            .drop(1)
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(12)
            .map { msg ->
                content(if (msg.fromUser) "user" else "model") { text(msg.text) }
            }

        val userMsg = DanielMessage(id = messageCounter++, text = trimmed, fromUser = true)
        val streamingId = messageCounter++
        val placeholderReply = DanielMessage(
            id = streamingId,
            text = "",
            fromUser = false,
            isStreaming = true,
            modelLabel = if (useMaps) "${mode.modelId} + Google Maps" else mode.modelId
        )

        _chatMessages.update { it + userMsg + placeholderReply }
        _aiChatUiState.value = UiState.Loading

        val norm = normalizeText(trimmed)
        val wantsServices = Regex("""\b(servicios|services|menu|precios|precio|price|prices)\b""").containsMatchIn(norm)
        val wantsBooking = Regex("""\b(reservar|reserva|cita|agendar|agenda|book|booking|appointment)\b""").containsMatchIn(norm)

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            try {
                aiService.streamChatMessage(
                    modelMode = mode,
                    language = lang,
                    priorHistory = priorHistory,
                    userPrompt = trimmed,
                    useMapsGrounding = useMaps,
                    userLatitude = userLatitude,
                    userLongitude = userLongitude
                ).collect { event ->
                    _chatMessages.update { current ->
                        current.map { m ->
                            if (m.id == streamingId) {
                                m.copy(
                                    text = event.accumulatedText,
                                    isStreaming = !event.isComplete,
                                    mapsSources = event.mapsSources,
                                    showServicesShortcut = event.isComplete && wantsServices,
                                    showBookingShortcut = event.isComplete && wantsBooking
                                )
                            } else {
                                m
                            }
                        }
                    }
                    if (event.isComplete) {
                        _aiChatUiState.value = UiState.Success(Unit)
                        localRepository?.saveAiInteraction(
                            userId = currentUserId,
                            kind = if (useMaps) "MAPS" else "CHAT",
                            prompt = trimmed,
                            response = event.accumulatedText,
                            modelId = mode.modelId
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat timed out", e)
                removeStreamingPlaceholder(streamingId)
                _aiChatUiState.value = UiState.Error(
                    AppStrings.t(
                        lang,
                        "La respuesta de Gemini superó los 60 segundos.",
                        "Gemini response timed out after 60 seconds."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                removeStreamingPlaceholder(streamingId)
                _aiChatUiState.value = UiState.Error(
                    e.localizedMessage ?: AppStrings.t(
                        lang,
                        "No se pudo conectar con Firebase AI Logic.",
                        "Failed to reach Firebase AI Logic."
                    )
                )
            }
        }
    }

    private fun removeStreamingPlaceholder(streamingId: Long) {
        _chatMessages.update { list -> list.filterNot { it.id == streamingId && it.text.isBlank() } }
    }

    fun startMicRecording() {
        val lang = _language.value
        _transcriptionState.value = null
        audioRecorder.start(viewModelScope).onFailure { err ->
            Log.e(TAG, "Microphone start failed", err)
            _transcriptionState.value = UiState.Error(
                err.localizedMessage ?: AppStrings.t(
                    lang,
                    "No se pudo iniciar el micrófono.",
                    "Could not start microphone."
                )
            )
        }
    }

    fun stopMicAndTranscribe() {
        val lang = _language.value
        transcribeJob?.cancel()
        transcribeJob = viewModelScope.launch {
            _transcriptionState.value = UiState.Loading
            try {
                val wavBytes = audioRecorder.stopAndBuildWav()
                transcribeAudioBytesInternal(wavBytes, "audio/wav", lang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mic transcription failed", e)
                _transcriptionState.value = UiState.Error(
                    e.localizedMessage ?: AppStrings.t(lang, "Error al transcribir audio.", "Audio transcription failed.")
                )
            }
        }
    }

    fun transcribeAudioFile(bytes: ByteArray, mimeType: String) {
        val lang = _language.value
        transcribeJob?.cancel()
        transcribeJob = viewModelScope.launch {
            _transcriptionState.value = UiState.Loading
            transcribeAudioBytesInternal(bytes, mimeType, lang)
        }
    }

    private suspend fun transcribeAudioBytesInternal(
        bytes: ByteArray,
        mimeType: String,
        lang: AppLanguage
    ) {
        try {
            var latestTranscript = ""
            aiService.streamAudioTranscription(bytes, mimeType, lang).collect { text ->
                latestTranscript = text
                _transcriptionState.value = UiState.Success(text)
            }
            if (latestTranscript.isNotBlank()) {
                localRepository?.saveAiInteraction(
                    userId = currentUserId,
                    kind = "TRANSCRIPT",
                    prompt = "Audio ($mimeType, ${bytes.size / 1024} KB)",
                    response = latestTranscript,
                    modelId = "gemini-3.8-flash"
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Audio transcription timed out", e)
            _transcriptionState.value = UiState.Error(
                AppStrings.t(lang, "Tiempo de espera agotado al transcribir.", "Audio transcription timed out.")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio transcription failed", e)
            _transcriptionState.value = UiState.Error(
                e.localizedMessage ?: AppStrings.t(lang, "Error al transcribir.", "Transcription failed.")
            )
        }
    }

    fun clearTranscription() {
        _transcriptionState.value = null
    }

    fun selectLiveVoice(voice: CatrinLiveVoice) {
        _selectedLiveVoice.value = voice
    }

    @SuppressLint("MissingPermission")
    fun startLiveVoice(context: Context) {
        val lang = _language.value
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            _liveVoiceState.value = LiveVoiceUiState.Error(
                AppStrings.t(lang, "Se requiere permiso de micrófono.", "Microphone permission is required.")
            )
            return
        }
        if (_liveVoiceState.value is LiveVoiceUiState.Connecting || _liveVoiceState.value is LiveVoiceUiState.Active) {
            return
        }

        val voice = _selectedLiveVoice.value
        _liveVoiceState.value = LiveVoiceUiState.Connecting
        viewModelScope.launch {
            try {
                val session = aiService.startLiveVoiceSession(lang, voice)
                liveSession = session
                _liveVoiceState.value = LiveVoiceUiState.Active(voice)
                localRepository?.saveAiInteraction(
                    userId = currentUserId,
                    kind = "VOICE",
                    prompt = "Live Voice Session (${voice.voiceName})",
                    response = "Connected bidirectional audio stream",
                    modelId = CatrinAiService.LIVE_VOICE_MODEL
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Live connection timed out", e)
                _liveVoiceState.value = LiveVoiceUiState.Error(
                    AppStrings.t(lang, "Tiempo agotado al conectar voz en vivo.", "Live voice connection timed out.")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live connection failed", e)
                _liveVoiceState.value = LiveVoiceUiState.Error(
                    e.localizedMessage ?: AppStrings.t(
                        lang,
                        "No se pudo iniciar la conversación por voz Live.",
                        "Failed to start Live voice conversation."
                    )
                )
            }
        }
    }

    fun stopLiveVoice() {
        viewModelScope.launch {
            try {
                liveSession?.stopAudioConversation()
            } catch (_: Exception) {
            }
            try {
                liveSession?.close()
            } catch (_: Exception) {
            }
            liveSession = null
            _liveVoiceState.value = LiveVoiceUiState.Idle
        }
    }

    fun clearLocalAiHistory() {
        viewModelScope.launch {
            localRepository?.clearAiHistory(currentUserId)
            _actionMessage.value = AppStrings.t(
                _language.value,
                "Historial local SQLite limpiado.",
                "Local SQLite AI history cleared."
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.release()
        try {
            liveSession?.stopAudioConversation()
        } catch (_: Exception) {
        }
    }

    private fun normalizeText(input: String): String {
        val normalized = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return normalized.replace(Regex("[\\u0300-\\u036f]"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private companion object {
        const val TAG = "BarbershopVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
