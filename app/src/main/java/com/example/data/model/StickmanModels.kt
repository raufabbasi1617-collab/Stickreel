package com.example.data.model

import android.graphics.Color as AndroidColor
import org.json.JSONArray
import org.json.JSONObject

const val FULL_VIDEO_DURATION_SECONDS = 120f
const val DAILY_FREE_VIDEO_LIMIT = 10

enum class StickmanStyle(
    val displayName: String,
    val tagline: String,
    val skyTopHex: String,
    val skyBottomHex: String,
    val groundHex: String,
    val linePrimaryHex: String,
    val lineSecondaryHex: String,
    val accentHex: String,
    val gridHex: String? = null,
    val isDark: Boolean = false,
) {
    PAPER_INK(
        displayName = "Paper Ink",
        tagline = "Classic warm flipbook",
        skyTopHex = "#FAF6EE",
        skyBottomHex = "#EFE8D8",
        groundHex = "#E1D6C1",
        linePrimaryHex = "#1A1B20",
        lineSecondaryHex = "#4D505C",
        accentHex = "#FF4F2B",
        isDark = false,
    ),
    BLUEPRINT(
        displayName = "Blueprint",
        tagline = "Drafting studio grid",
        skyTopHex = "#0E2D4C",
        skyBottomHex = "#0A2037",
        groundHex = "#071829",
        linePrimaryHex = "#E9F6FF",
        lineSecondaryHex = "#78C2F0",
        accentHex = "#FFD166",
        gridHex = "#1F4F7A",
        isDark = true,
    ),
    NEON_CYBER(
        displayName = "Neon Cyber",
        tagline = "Glowing night action",
        skyTopHex = "#090B17",
        skyBottomHex = "#1A1033",
        groundHex = "#110B24",
        linePrimaryHex = "#F4F7FF",
        lineSecondaryHex = "#24E3FF",
        accentHex = "#FF3D81",
        gridHex = "#2B1E52",
        isDark = true,
    ),
    CINEMA_NOIR(
        displayName = "Cinema Noir",
        tagline = "Dramatic ink contrast",
        skyTopHex = "#1E2129",
        skyBottomHex = "#111318",
        groundHex = "#0A0B0F",
        linePrimaryHex = "#FAF6EF",
        lineSecondaryHex = "#9EA4B3",
        accentHex = "#FF4F2B",
        isDark = true,
    ),
    SUNSET_WARM(
        displayName = "Sunset Story",
        tagline = "Golden hour cinema",
        skyTopHex = "#2E1C3F",
        skyBottomHex = "#E87A48",
        groundHex = "#2A1829",
        linePrimaryHex = "#FFF7EC",
        lineSecondaryHex = "#FFCD8A",
        accentHex = "#FF4F2B",
        isDark = true,
    ),
    COMIC_POP(
        displayName = "Comic Pop",
        tagline = "Vibrant bold energy",
        skyTopHex = "#FFF4D2",
        skyBottomHex = "#FFE39C",
        groundHex = "#F4C24D",
        linePrimaryHex = "#16141F",
        lineSecondaryHex = "#2D47C9",
        accentHex = "#FF3355",
        isDark = false,
    );

    fun skyTop(): Int = AndroidColor.parseColor(skyTopHex)
    fun skyBottom(): Int = AndroidColor.parseColor(skyBottomHex)
    fun ground(): Int = AndroidColor.parseColor(groundHex)
    fun linePrimary(): Int = AndroidColor.parseColor(linePrimaryHex)
    fun lineSecondary(): Int = AndroidColor.parseColor(lineSecondaryHex)
    fun accent(): Int = AndroidColor.parseColor(accentHex)
    fun gridColor(): Int? = gridHex?.let { AndroidColor.parseColor(it) }

    companion object {
        fun fromName(name: String?): StickmanStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: PAPER_INK
    }
}

enum class VideoAspect(val label: String, val ratioWidth: Int, val ratioHeight: Int) {
    LANDSCAPE_16_9("16:9", 16, 9),
    PORTRAIT_9_16("9:16", 9, 16);

    val aspectFloat: Float get() = ratioWidth.toFloat() / ratioHeight.toFloat()

    companion object {
        fun fromName(name: String?): VideoAspect =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LANDSCAPE_16_9
    }
}

enum class CameraMove {
    STATIC, PAN_LEFT, PAN_RIGHT, ZOOM_IN, ZOOM_OUT, SHAKE, TRACKING;
    companion object {
        fun from(raw: String?): CameraMove =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STATIC
    }
}

enum class EnvironmentType {
    CITY, DOJO, FOREST, SPACE, STAGE, CLASSROOM, MOUNTAIN, OFFICE, STREET, VOID, LAB, ARENA;
    companion object {
        fun from(raw: String?): EnvironmentType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STREET
    }
}

enum class TimeOfDay {
    DAY, SUNSET, NIGHT, DAWN;
    companion object {
        fun from(raw: String?): TimeOfDay =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DAY
    }
}

enum class WeatherType {
    NONE, RAIN, SNOW, SPARKS, WIND, STARS, CONFETTI;
    companion object {
        fun from(raw: String?): WeatherType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class TransitionType {
    CUT, FADE, WIPE, FLASH;
    companion object {
        fun from(raw: String?): TransitionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: FADE
    }
}

enum class StickAction {
    IDLE, WALK, RUN, JUMP, WAVE, DANCE, FIGHT_PUNCH, FIGHT_KICK,
    CLIMB, SIT, THINK, CELEBRATE, FALL, TYPE, PLAY_MUSIC, FLY,
    PUSH, MEDITATE, POINT, SPEAK, BOW, BACKFLIP, LAUGH, CRY;
    companion object {
        fun from(raw: String?): StickAction =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: WALK
    }
}

enum class StickExpression {
    HAPPY, NEUTRAL, ANGRY, SURPRISED, SAD, COOL, DETERMINED, SLEEPY;
    companion object {
        fun from(raw: String?): StickExpression =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: HAPPY
    }
}

enum class StickAccessory {
    NONE, NINJA_HEADBAND, CROWN, CAPE, SWORD, BRIEFCASE,
    GLASSES, GUITAR, WIZARD_HAT, SHIELD, MIC, BALL;
    companion object {
        fun from(raw: String?): StickAccessory =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class PropType {
    TREE, CAR, ROCK, DESK, LAPTOP, DOOR, BUILDING, SUN, MOON,
    MOUNTAIN, CLOUD, LAMP, FLAG, STAR_BURST, SPEECH_BUBBLE,
    LIGHTNING, FIRE, EXPLOSION, TABLE, TROPHY, PORTAL, ARROW,
    HEART, IDEA_BULB, BALL, SIGNPOST;
    companion object {
        fun from(raw: String?): PropType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TREE
    }
}

data class StickCharacter(
    val name: String,
    val colorHex: String,
    val accessory: StickAccessory,
    val startX: Float,
    val endX: Float,
    val facingRight: Boolean,
    val scale: Float,
    val action: StickAction,
    val expression: StickExpression,
    val speed: Float,
)

data class SceneProp(
    val type: PropType,
    val x: Float,
    val y: Float,
    val scale: Float,
    val colorHex: String,
)

data class StickScene(
    val sceneNumber: Int,
    val title: String,
    val durationSeconds: Float,
    val narration: String,
    val cameraMove: CameraMove,
    val environment: EnvironmentType,
    val timeOfDay: TimeOfDay,
    val weather: WeatherType,
    val transition: TransitionType,
    val accentColorHex: String,
    val sfxTag: String,
    val characters: List<StickCharacter>,
    val props: List<SceneProp>,
) {
    val safeAccentHex: String get() = sanitizeHex(accentColorHex, "#FF4F2B")
}

data class StickmanVideo(
    val id: Long = 0L,
    val title: String,
    val prompt: String,
    val style: StickmanStyle,
    val aspect: VideoAspect,
    val durationSeconds: Float = FULL_VIDEO_DURATION_SECONDS,
    val scenes: List<StickScene>,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val exportedUri: String? = null,
) {
    fun sceneAtTime(timeSec: Float): Pair<StickScene, Float> {
        if (scenes.isEmpty()) error("Video contains no scenes")
        val clamped = timeSec.coerceIn(0f, durationSeconds)
        var elapsed = 0f
        for (scene in scenes) {
            val end = elapsed + scene.durationSeconds
            if (clamped <= end || scene === scenes.last()) {
                val localProgress = if (scene.durationSeconds > 0f) {
                    ((clamped - elapsed) / scene.durationSeconds).coerceIn(0f, 1f)
                } else {
                    0f
                }
                return scene to localProgress
            }
            elapsed = end
        }
        return scenes.last() to 1f
    }

    fun startTimeOfScene(index: Int): Float {
        var sum = 0f
        for (i in 0 until index.coerceIn(0, scenes.size)) {
            sum += scenes[i].durationSeconds
        }
        return sum
    }

    fun indexOfSceneAt(timeSec: Float): Int {
        var elapsed = 0f
        val clamped = timeSec.coerceIn(0f, durationSeconds)
        scenes.forEachIndexed { index, scene ->
            elapsed += scene.durationSeconds
            if (clamped <= elapsed) return index
        }
        return (scenes.size - 1).coerceAtLeast(0)
    }
}

data class PromptTemplate(
    val id: String,
    val category: String,
    val title: String,
    val description: String,
    val prompt: String,
    val recommendedStyle: StickmanStyle,
    val recommendedAspect: VideoAspect,
)

object StickmanTemplates {
    val items: List<PromptTemplate> = listOf(
        PromptTemplate(
            id = "ninja_rooftop",
            category = "Action",
            title = "Rooftop Ninja Duel",
            description = "Two rival stickman ninjas clash under moonlight.",
            prompt = "A fast-paced 2-minute stickman ninja battle on city rooftops at night during light rain. A red headband hero defends a golden scroll against a shadow rival with backflips, flying kicks, lightning flashes, a dramatic dojo finale, and a respectful bow.",
            recommendedStyle = StickmanStyle.CINEMA_NOIR,
            recommendedAspect = VideoAspect.LANDSCAPE_16_9,
        ),
        PromptTemplate(
            id = "chai_comedy",
            category = "Desi Humor",
            title = "Chai aur Dost",
            description = "Funny Roman Urdu stickman comedy about tea time.",
            prompt = "A hilarious 2-minute stickman comedy in Roman Urdu narration about two friends going out for chai on a sunny street, arguing over who pays the bill, running away playfully when the bill arrives, dancing after finding change, and ending with laughs and celebration.",
            recommendedStyle = StickmanStyle.COMIC_POP,
            recommendedAspect = VideoAspect.PORTRAIT_9_16,
        ),
        PromptTemplate(
            id = "zero_to_hero",
            category = "Motivation",
            title = "One Step Every Day",
            description = "From struggling student to mountain champion.",
            prompt = "An inspiring 2-minute stickman motivational story showing a tired student falling asleep at a desk, getting an idea bulb moment, training daily through rain and sunrise, climbing a steep mountain step by step, and raising a trophy at the summit with confetti.",
            recommendedStyle = StickmanStyle.SUNSET_WARM,
            recommendedAspect = VideoAspect.LANDSCAPE_16_9,
        ),
        PromptTemplate(
            id = "space_odyssey",
            category = "Sci-Fi",
            title = "Portal to Mars",
            description = "Glowing stickman explorer discovers a cosmic gate.",
            prompt = "A thrilling 2-minute neon stickman sci-fi adventure where an astronaut scientist opens a glowing portal inside a lab, floats through deep space past twinkling stars, encounters a friendly dancing alien stickman, and returns home as a hero.",
            recommendedStyle = StickmanStyle.NEON_CYBER,
            recommendedAspect = VideoAspect.LANDSCAPE_16_9,
        ),
        PromptTemplate(
            id = "exam_night",
            category = "Student Life",
            title = "Exam Se Pehle Raat",
            description = "Relatable late-night cramming stickman reel.",
            prompt = "A relatable funny 2-minute stickman video in Roman Urdu narration about exam night panic: typing furiously on a laptop, crying over huge books, meditating to calm down, a sudden lightbulb memory flash, running to the classroom, and celebrating an A+ result.",
            recommendedStyle = StickmanStyle.PAPER_INK,
            recommendedAspect = VideoAspect.PORTRAIT_9_16,
        ),
        PromptTemplate(
            id = "blueprint_inventor",
            category = "Explainer",
            title = "How Ideas Become Reality",
            description = "Clean blueprint stickman explainer story.",
            prompt = "A crisp 2-minute drafting blueprint stickman explainer showing how a single tiny idea grows through sketching, building prototypes, pushing heavy obstacles, teamwork between three stickmen, and launching a successful product on stage.",
            recommendedStyle = StickmanStyle.BLUEPRINT,
            recommendedAspect = VideoAspect.LANDSCAPE_16_9,
        ),
        PromptTemplate(
            id = "street_concert",
            category = "Music",
            title = "Midnight Street Band",
            description = "Guitarist & singer turn a quiet street into a show.",
            prompt = "An uplifting 2-minute stickman musical story where a lonely guitarist starts playing under a street lamp at dusk, a singer with a microphone joins in, crowds gather dancing under glowing sparks, and everyone cheers with confetti.",
            recommendedStyle = StickmanStyle.SUNSET_WARM,
            recommendedAspect = VideoAspect.PORTRAIT_9_16,
        ),
        PromptTemplate(
            id = "wizard_arena",
            category = "Fantasy",
            title = "Wizard vs Dragon Bot",
            description = "Epic stickman spells, shields, and portal twists.",
            prompt = "A dramatic 2-minute stickman fantasy arena duel between a stickman wizard with a glowing hat and a fiery armored champion. Features energy lightning clashes, shields, jumps, backflips, explosion bursts, and a triumphant crown finale.",
            recommendedStyle = StickmanStyle.NEON_CYBER,
            recommendedAspect = VideoAspect.LANDSCAPE_16_9,
        ),
    )
}

fun sanitizeHex(raw: String?, fallback: String): String {
    if (raw.isNullOrBlank()) return fallback
    val cleaned = raw.trim()
    val candidate = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
    return if (Regex("^#[0-9a-fA-F]{6}$").matches(candidate)) {
        candidate.uppercase()
    } else {
        fallback
    }
}

fun parseHexColor(raw: String?, fallback: Int): Int = try {
    AndroidColor.parseColor(sanitizeHex(raw, "#FFFFFF"))
} catch (_: IllegalArgumentException) {
    fallback
}

object StickSceneJsonCodec {
    fun encodeScenes(scenes: List<StickScene>): String {
        val arr = JSONArray()
        scenes.forEach { scene ->
            val obj = JSONObject().apply {
                put("sceneNumber", scene.sceneNumber)
                put("title", scene.title)
                put("durationSeconds", scene.durationSeconds.toDouble())
                put("narration", scene.narration)
                put("cameraMove", scene.cameraMove.name)
                put("environment", scene.environment.name)
                put("timeOfDay", scene.timeOfDay.name)
                put("weather", scene.weather.name)
                put("transition", scene.transition.name)
                put("accentColorHex", scene.safeAccentHex)
                put("sfxTag", scene.sfxTag)

                val chars = JSONArray()
                scene.characters.forEach { c ->
                    chars.put(
                        JSONObject().apply {
                            put("name", c.name)
                            put("colorHex", sanitizeHex(c.colorHex, "#1A1B20"))
                            put("accessory", c.accessory.name)
                            put("startX", c.startX.toDouble())
                            put("endX", c.endX.toDouble())
                            put("facingRight", c.facingRight)
                            put("scale", c.scale.toDouble())
                            put("action", c.action.name)
                            put("expression", c.expression.name)
                            put("speed", c.speed.toDouble())
                        }
                    )
                }
                put("characters", chars)

                val props = JSONArray()
                scene.props.forEach { p ->
                    props.put(
                        JSONObject().apply {
                            put("type", p.type.name)
                            put("x", p.x.toDouble())
                            put("y", p.y.toDouble())
                            put("scale", p.scale.toDouble())
                            put("colorHex", sanitizeHex(p.colorHex, "#FF4F2B"))
                        }
                    )
                }
                put("props", props)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeScenes(jsonString: String): List<StickScene> {
        val arr = JSONArray(jsonString)
        val result = mutableListOf<StickScene>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val charsArr = obj.optJSONArray("characters") ?: JSONArray()
            val characters = mutableListOf<StickCharacter>()
            for (cIdx in 0 until charsArr.length()) {
                val c = charsArr.getJSONObject(cIdx)
                characters.add(
                    StickCharacter(
                        name = c.optString("name", "Hero").take(18),
                        colorHex = sanitizeHex(c.optString("colorHex"), "#FF4F2B"),
                        accessory = StickAccessory.from(c.optString("accessory")),
                        startX = c.optDouble("startX", 0.25).toFloat().coerceIn(0.08f, 0.92f),
                        endX = c.optDouble("endX", 0.72).toFloat().coerceIn(0.08f, 0.92f),
                        facingRight = c.optBoolean("facingRight", true),
                        scale = c.optDouble("scale", 1.0).toFloat().coerceIn(0.65f, 1.35f),
                        action = StickAction.from(c.optString("action")),
                        expression = StickExpression.from(c.optString("expression")),
                        speed = c.optDouble("speed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    )
                )
            }
            if (characters.isEmpty()) {
                characters.add(
                    StickCharacter(
                        name = "Hero",
                        colorHex = "#FF4F2B",
                        accessory = StickAccessory.NONE,
                        startX = 0.25f,
                        endX = 0.7f,
                        facingRight = true,
                        scale = 1.0f,
                        action = StickAction.WALK,
                        expression = StickExpression.HAPPY,
                        speed = 1.0f,
                    )
                )
            }

            val propsArr = obj.optJSONArray("props") ?: JSONArray()
            val props = mutableListOf<SceneProp>()
            for (pIdx in 0 until propsArr.length()) {
                val p = propsArr.getJSONObject(pIdx)
                props.add(
                    SceneProp(
                        type = PropType.from(p.optString("type")),
                        x = p.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                        y = p.optDouble("y", 0.75).toFloat().coerceIn(0.12f, 0.92f),
                        scale = p.optDouble("scale", 1.0).toFloat().coerceIn(0.4f, 1.8f),
                        colorHex = sanitizeHex(p.optString("colorHex"), "#FF4F2B"),
                    )
                )
            }

            result.add(
                StickScene(
                    sceneNumber = obj.optInt("sceneNumber", i + 1),
                    title = obj.optString("title", "Scene ${i + 1}").take(36),
                    durationSeconds = obj.optDouble("durationSeconds", 10.0).toFloat().coerceAtLeast(3f),
                    narration = obj.optString("narration", "").take(220),
                    cameraMove = CameraMove.from(obj.optString("cameraMove")),
                    environment = EnvironmentType.from(obj.optString("environment")),
                    timeOfDay = TimeOfDay.from(obj.optString("timeOfDay")),
                    weather = WeatherType.from(obj.optString("weather")),
                    transition = TransitionType.from(obj.optString("transition")),
                    accentColorHex = sanitizeHex(obj.optString("accentColorHex"), "#FF4F2B"),
                    sfxTag = obj.optString("sfxTag", "NONE"),
                    characters = characters,
                    props = props,
                )
            )
        }
        return normalizeDurationsToTwoMinutes(result)
    }

    /** Guarantees every generated StickReel video plays for exactly 2:00 (120 seconds). */
    fun normalizeDurationsToTwoMinutes(rawScenes: List<StickScene>): List<StickScene> {
        if (rawScenes.isEmpty()) return emptyList()
        val total = rawScenes.sumOf { it.durationSeconds.toDouble() }.toFloat().coerceAtLeast(1f)
        val factor = FULL_VIDEO_DURATION_SECONDS / total
        val scaled = rawScenes.mapIndexed { idx, scene ->
            val rawDur = (scene.durationSeconds * factor).coerceAtLeast(4f)
            scene.copy(sceneNumber = idx + 1, durationSeconds = rawDur)
        }
        val scaledSum = scaled.sumOf { it.durationSeconds.toDouble() }.toFloat()
        val finalFactor = FULL_VIDEO_DURATION_SECONDS / scaledSum
        val adjusted = scaled.map { it.copy(durationSeconds = it.durationSeconds * finalFactor) }.toMutableList()
        val sumExceptLast = adjusted.dropLast(1).sumOf { it.durationSeconds.toDouble() }.toFloat()
        adjusted[adjusted.lastIndex] = adjusted.last().copy(
            durationSeconds = (FULL_VIDEO_DURATION_SECONDS - sumExceptLast).coerceAtLeast(1f)
        )
        return adjusted
    }
}

fun formatTimecode(seconds: Float): String {
    val total = seconds.coerceAtLeast(0f).toInt()
    val mins = total / 60
    val secs = total % 60
    return "%02d:%02d".format(mins, secs)
}
