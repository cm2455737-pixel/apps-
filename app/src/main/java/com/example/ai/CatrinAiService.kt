package com.example.ai

import android.Manifest
import androidx.annotation.RequiresPermission
import com.example.data.BarbershopCatalog
import com.example.ui.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.RetrievalConfig
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.retrievalConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class CatrinAiModelMode(
    val modelId: String,
    val labelEs: String,
    val labelEn: String
) {
    FLASH_FAST("gemini-3.5-flash-lite", "Lite 3.5", "Lite 3.5"),
    FLASH_BALANCED("gemini-3.8-flash", "Flash 3.8", "Flash 3.8"),
    ARGON_DEEP("gemini-4-argon", "Argon 4", "Argon 4")
}

enum class CatrinLiveVoice(val voiceName: String, val label: String) {
    FENRIR("FENRIR", "Fenrir (Barbero)"),
    PUCK("PUCK", "Puck (Ágil)"),
    CHARON("CHARON", "Charon (Profundo)"),
    AOEDE("AOEDE", "Aoede (Cálido)")
}

data class MapsGroundingSource(
    val title: String,
    val uri: String,
    val placeId: String? = null
)

data class AiStreamEvent(
    val accumulatedText: String,
    val mapsSources: List<MapsGroundingSource> = emptyList(),
    val isComplete: Boolean = false
)

class CatrinAiService {

    private fun buildSystemInstruction(language: AppLanguage): Content {
        val catalogText = BarbershopCatalog.services.joinToString("\n") { svc ->
            "- ${svc.name}: $${svc.priceUsd} USD, ${svc.durationLabel} (${svc.description})"
        }
        val barbersText = BarbershopCatalog.barbers.joinToString("\n") { b ->
            "- ${b.name} (${b.role}): ${b.specialty}, ${b.experience}, ${b.schedule}"
        }
        val langHint = if (language == AppLanguage.ES) "Spanish (Español)" else "English"
        return content {
            text(
                """
                You are Daniel, the expert virtual concierge for Catrin Men's Barbershop.
                Preferred reply language right now: $langHint (always match the user's message language if they switch).
                Be warm, concise, practical, and helpful about styling, grooming advice, scheduling, and shop information.
                Never invent prices or barbers not in the official catalog below.
                
                Official Services & Prices:
                $catalogText
                
                Official Barbers:
                $barbersText
                - Option "Sin preferencia" / "No preference" auto-assigns an available barber.
                
                Shop Details:
                - Mexico Flagship (Puerto Peñasco): Catrin Men's Barber Shop, Av. Coahuila 444, Benito Juárez, 83554 Puerto Peñasco, Son. · Phone: +52 638 690 0967 · Rating: 4.7/5 (11 reviews) · Google Maps: https://maps.app.goo.gl/pQAGbNZB6USnxyFR8.
                - Puerto Peñasco Hours: Monday to Saturday, 9:15 AM – 8:00 PM (page notes opening from 9:00 AM; closed Sundays).
                - Puerto Peñasco Services & Amenities: Scissor & clipper haircuts, fades (degradados), beard grooming; wheelchair-accessible entrance & parking, free parking, free Wi-Fi, debit card & NFC contactless payment.
                - Cancellation policy: Cancel at least 3 hours in advance; no-shows are charged the full service amount.
                - Instagram: ${BarbershopCatalog.INSTAGRAM_HANDLE}
                - Bookings generate an appointment + check-in QR code inside the Book / Citas tabs.
                """.trimIndent()
            )
        }
    }

    fun streamChatMessage(
        modelMode: CatrinAiModelMode,
        language: AppLanguage,
        priorHistory: List<Content>,
        userPrompt: String,
        useMapsGrounding: Boolean,
        userLatitude: Double? = null,
        userLongitude: Double? = null
    ): Flow<AiStreamEvent> = flow {
        val ai = Firebase.ai(backend = GenerativeBackend.googleAI())
        val systemInstruction = buildSystemInstruction(language)

        val responseFlow = if (useMapsGrounding) {
            val langCode = if (language == AppLanguage.ES) "es-MX" else "en-US"
            val toolConfig = if (userLatitude != null && userLongitude != null) {
                ToolConfig(
                    retrievalConfig = retrievalConfig {
                        latLng = LatLng(latitude = userLatitude, longitude = userLongitude)
                        languageCode = langCode
                    }
                )
            } else {
                ToolConfig(
                    retrievalConfig = retrievalConfig {
                        languageCode = langCode
                    }
                )
            }
            val model = ai.generativeModel(
                modelName = modelMode.modelId,
                systemInstruction = systemInstruction,
                tools = listOf(Tool.googleMaps()),
                toolConfig = toolConfig
            )
            val promptWithContext = if (priorHistory.isEmpty()) {
                listOf(content("user") { text(userPrompt) })
            } else {
                priorHistory.takeLast(6) + content("user") { text(userPrompt) }
            }
            model.generateContentStream(promptWithContext)
        } else {
            val model = ai.generativeModel(
                modelName = modelMode.modelId,
                systemInstruction = systemInstruction
            )
            val chat = model.startChat(history = priorHistory)
            chat.sendMessageStream(userPrompt)
        }

        val buffer = StringBuilder()
        val discoveredSources = linkedMapOf<String, MapsGroundingSource>()

        withTimeout(AI_TIMEOUT_MS) {
            responseFlow.collect { chunk ->
                val chunkText = chunk.text.orEmpty()
                if (chunkText.isNotEmpty()) {
                    buffer.append(chunkText)
                }
                val groundingChunks = chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks
                groundingChunks?.forEach { gc ->
                    val maps = gc.maps
                    val uri = maps?.uri.orEmpty()
                    val title = maps?.title.orEmpty()
                    if (uri.isNotBlank() && title.isNotBlank()) {
                        discoveredSources[uri] = MapsGroundingSource(
                            title = title,
                            uri = uri,
                            placeId = maps?.placeId
                        )
                    }
                }
                emit(
                    AiStreamEvent(
                        accumulatedText = buffer.toString(),
                        mapsSources = discoveredSources.values.toList(),
                        isComplete = false
                    )
                )
            }
        }

        val finalText = buffer.toString().trim()
        if (finalText.isBlank()) {
            throw IllegalStateException(
                if (language == AppLanguage.ES) {
                    "El modelo devolvió una respuesta vacía."
                } else {
                    "The model returned an empty response."
                }
            )
        }
        emit(
            AiStreamEvent(
                accumulatedText = finalText,
                mapsSources = discoveredSources.values.toList(),
                isComplete = true
            )
        )
    }

    fun streamAudioTranscription(
        audioBytes: ByteArray,
        mimeType: String,
        language: AppLanguage
    ): Flow<String> = flow {
        if (audioBytes.isEmpty()) {
            throw IllegalArgumentException(
                if (language == AppLanguage.ES) "La grabación está vacía." else "Audio recording is empty."
            )
        }
        if (audioBytes.size > MAX_INLINE_AUDIO_BYTES) {
            throw IllegalArgumentException(
                if (language == AppLanguage.ES) {
                    "El audio supera el límite de 18 MB."
                } else {
                    "Audio file exceeds the 18 MB inline limit."
                }
            )
        }

        val model = Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel("gemini-3.8-flash")
        val promptText = if (language == AppLanguage.ES) {
            "Transcribe con exactitud lo que se dice en este audio. Devuelve solo la transcripción limpia en el idioma hablado."
        } else {
            "Accurately transcribe what is spoken in this audio recording. Return only the clean transcript in the spoken language."
        }
        val prompt = content {
            inlineData(audioBytes, mimeType)
            text(promptText)
        }

        val sb = StringBuilder()
        withTimeout(AI_TIMEOUT_MS) {
            model.generateContentStream(prompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    sb.append(part)
                    emit(sb.toString())
                }
            }
        }
        if (sb.toString().trim().isBlank()) {
            throw IllegalStateException(
                if (language == AppLanguage.ES) {
                    "No se detectó voz clara en el audio."
                } else {
                    "No clear speech detected in the audio."
                }
            )
        }
    }

    @OptIn(PublicPreviewAPI::class)
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    suspend fun startLiveVoiceSession(
        language: AppLanguage,
        voice: CatrinLiveVoice
    ): LiveSession {
        val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = LIVE_VOICE_MODEL,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice(voice.voiceName))
            },
            systemInstruction = buildSystemInstruction(language)
        )
        val session = withTimeout(AI_TIMEOUT_MS) {
            liveModel.connect()
        }
        session.startAudioConversation()
        return session
    }

    companion object {
        const val LIVE_VOICE_MODEL = "gemini-3.1-flash-live-preview"
        private const val AI_TIMEOUT_MS = 60_000L
        private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024
    }
}
