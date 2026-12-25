package com.example.data.ai

import android.util.Log
import com.example.data.model.CameraMove
import com.example.data.model.EnvironmentType
import com.example.data.model.FULL_VIDEO_DURATION_SECONDS
import com.example.data.model.PropType
import com.example.data.model.SceneProp
import com.example.data.model.StickAccessory
import com.example.data.model.StickAction
import com.example.data.model.StickCharacter
import com.example.data.model.StickExpression
import com.example.data.model.StickScene
import com.example.data.model.StickSceneJsonCodec
import com.example.data.model.StickmanStyle
import com.example.data.model.StickmanVideo
import com.example.data.model.TimeOfDay
import com.example.data.model.TransitionType
import com.example.data.model.VideoAspect
import com.example.data.model.WeatherType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StickmanAiDirector"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GenerationProgress(
    val stageLabel: String,
    val estimatedScenes: Int,
    val charsReceived: Int,
    val fraction: Float,
)

class StickmanAiDirector {

    private val videoSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short catchy title for the 2-minute stickman video (max 6 words)"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based sequential scene number"),
                        "title" to Schema.string(description = "Short scene title (max 4 words)"),
                        "durationSeconds" to Schema.integer(description = "Scene length in seconds (6 to 12 seconds; all scenes sum close to 120)"),
                        "narration" to Schema.string(description = "Expressive concise subtitle/voiceover narration matching the user prompt language (max 140 chars)"),
                        "cameraMove" to Schema.enumeration(CameraMove.entries.map { it.name }),
                        "environment" to Schema.enumeration(EnvironmentType.entries.map { it.name }),
                        "timeOfDay" to Schema.enumeration(TimeOfDay.entries.map { it.name }),
                        "weather" to Schema.enumeration(WeatherType.entries.map { it.name }),
                        "transition" to Schema.enumeration(TransitionType.entries.map { it.name }),
                        "accentColorHex" to Schema.string(description = "6-digit hex color like #FF4F2B"),
                        "sfxTag" to Schema.enumeration(listOf("NONE", "WHOOSH", "PUNCH", "JUMP", "APPLAUSE", "SPARKLE", "FOOTSTEPS", "THUNDER", "BOOM", "CHIME")),
                        "characters" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "name" to Schema.string(description = "Stickman character short name"),
                                    "colorHex" to Schema.string(description = "High-contrast 6-digit hex color for this stickman"),
                                    "accessory" to Schema.enumeration(StickAccessory.entries.map { it.name }),
                                    "startX" to Schema.double(description = "Normalized horizontal start position 0.12 to 0.88"),
                                    "endX" to Schema.double(description = "Normalized horizontal end position 0.12 to 0.88"),
                                    "facingRight" to Schema.boolean(description = "True if facing right"),
                                    "scale" to Schema.double(description = "Character size 0.8 to 1.25"),
                                    "action" to Schema.enumeration(StickAction.entries.map { it.name }),
                                    "expression" to Schema.enumeration(StickExpression.entries.map { it.name }),
                                    "speed" to Schema.double(description = "Animation speed multiplier 0.7 to 1.8"),
                                )
                            ),
                            description = "1 to 3 animated stickman characters in this scene"
                        ),
                        "props" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "type" to Schema.enumeration(PropType.entries.map { it.name }),
                                    "x" to Schema.double(description = "Normalized horizontal position 0.08 to 0.92"),
                                    "y" to Schema.double(description = "Normalized vertical position 0.15 to 0.86"),
                                    "scale" to Schema.double(description = "Prop scale 0.6 to 1.5"),
                                    "colorHex" to Schema.string(description = "6-digit hex color"),
                                )
                            ),
                            description = "1 to 4 background/stage props for storytelling richness"
                        ),
                    )
                ),
                description = "Exactly 12 to 15 sequential stickman animation scenes totaling 120 seconds (2 minutes)"
            ),
        )
    )

    private val systemPrompt = content("system") {
        text(
            """
            You are StickReel AI Director, a master choreographer specializing EXCLUSIVELY in 2-minute (120-second) smooth 2D stickman animation videos.
            Rules:
            1. ALWAYS adapt the user's request into a pure stickman animation story. Every character is a stickman.
            2. Create EXACTLY 12 to 14 distinct, smoothly paced scenes whose durationSeconds sum to 120 seconds (2 full minutes). Give the video a clear beginning, rising action, twist/climax, and satisfying ending!
            3. Make EVERY scene visually lively: vary environments, camera moves, weather, transitions, props, expressions, accessories, and character actions across scenes so it feels like a real animated short film, never repetitive.
            4. Give characters meaningful motion (startX different from endX for walks, runs, jumps, chases, fights) and distinct colors/accessories so viewers immediately recognize each stickman consistently across scenes.
            5. Write narration in the SAME language/style as the user prompt (English, Roman Urdu, Urdu, Hindi, etc.) — keep each line punchy, emotional, natural for voiceover, and under 140 characters.
            6. Pick hex colors (#RRGGBB) with strong contrast against the requested visual style.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = videoSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateStickmanVideo(
        userPrompt: String,
        style: StickmanStyle,
        aspect: VideoAspect,
        onProgress: (GenerationProgress) -> Unit,
    ): StickmanVideo {
        val composedPrompt = buildString {
            appendLine("Create a complete 2-minute (120 seconds) stickman animation video for this prompt:")
            appendLine("\"${userPrompt.trim()}\"")
            appendLine()
            appendLine("Visual style: ${style.displayName} (dark canvas: ${style.isDark}, primary line: ${style.linePrimaryHex}, accent: ${style.accentHex}).")
            appendLine("Aspect ratio: ${aspect.label}.")
            appendLine("Produce 12 to 14 expressive scenes summing to 120 seconds with varied camera moves, props, smooth stickman actions, and memorable narration.")
        }

        onProgress(
            GenerationProgress(
                stageLabel = "Writing storyboard & scenes...",
                estimatedScenes = 0,
                charsReceived = 0,
                fraction = 0.08f,
            )
        )

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            var seenText = false
            model.generateContentStream(composedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    seenText = true
                    buffer.append(delta)
                    val len = buffer.length
                    val sceneCountEst = "\"sceneNumber\"".toRegex().findAll(buffer).count().coerceAtMost(14)
                    val progressFraction = (0.12f + (sceneCountEst / 14f) * 0.78f).coerceIn(0.12f, 0.90f)
                    val stage = when {
                        sceneCountEst < 3 -> "Designing stickman cast & opening..."
                        sceneCountEst < 7 -> "Choreographing mid-story motion..."
                        sceneCountEst < 11 -> "Directing climax & camera moves..."
                        else -> "Polishing finale & 2:00 timeline..."
                    }
                    onProgress(
                        GenerationProgress(
                            stageLabel = stage,
                            estimatedScenes = sceneCountEst,
                            charsReceived = len,
                            fraction = progressFraction,
                        )
                    )
                } else if (!seenText) {
                    onProgress(
                        GenerationProgress(
                            stageLabel = "Thinking through your animation...",
                            estimatedScenes = 0,
                            charsReceived = 0,
                            fraction = 0.10f,
                        )
                    )
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            error("AI director returned an empty script. Please try again.")
        }

        onProgress(
            GenerationProgress(
                stageLabel = "Building smooth 2:00 animation rig...",
                estimatedScenes = 12,
                charsReceived = rawJson.length,
                fraction = 0.95f,
            )
        )

        val root = JSONObject(rawJson)
        val title = root.optString("title", "Stickman Reel").trim().ifBlank { "Stickman Reel" }.take(44)
        val scenesJsonArray = root.getJSONArray("scenes")
        val decoded = StickSceneJsonCodec.decodeScenes(scenesJsonArray.toString())
        if (decoded.isEmpty()) {
            error("AI director generated zero scenes. Please refine your prompt.")
        }

        val finalScenes = StickSceneJsonCodec.normalizeDurationsToTwoMinutes(decoded)
        return StickmanVideo(
            title = title,
            prompt = userPrompt.trim(),
            style = style,
            aspect = aspect,
            durationSeconds = FULL_VIDEO_DURATION_SECONDS,
            scenes = finalScenes,
            createdAtMillis = System.currentTimeMillis(),
        )
    }
}
