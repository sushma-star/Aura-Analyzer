package com.sushma.auraanalyzer.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScanType { TOUCH, CAMERA, NEARBY }

@Serializable
enum class AuraTone { POSITIVE, NEUTRAL, LOW }

/** Overall symbolic verdict shown as Good / Balanced / Bad aura. */
@Serializable
enum class AuraVerdict { GOOD, BALANCED, BAD }

/** A tip for keeping a good aura, chosen from the weakest positive trait. */
@Serializable
enum class AuraTip { BREATHE, SMILE, FOCUS, STAY_PRESENT, SLOW_DOWN, MORE_LIGHT, KEEP_GOING }

@Serializable
enum class AuraColor { GOLD, GREEN, BLUE, VIOLET, ORANGE, RED, PINK, INDIGO, WHITE }

/** Symbolic traits the aura engine derives from physical measurements (0..100). */
@Serializable
enum class Trait { CALM, JOY, ALERTNESS, PRESENCE, INTENSITY, WARMTH, LIGHT }

/** Every physical value the phone can measure during a scan. */
@Serializable
enum class MeasureKey {
    CONTACT_TIME,       // seconds
    TOUCH_PRESSURE,     // raw 0..1 from touchscreen
    TOUCH_STEADINESS,   // %
    DEVICE_STILLNESS,   // %
    MAGNETIC_FIELD,     // µT
    MAGNETIC_VARIATION, // µT (std-dev)
    AMBIENT_LIGHT,      // lux
    LIGHT_CHANGE,       // % drop vs baseline
    FACE_PRESENCE,      // % of frames
    SMILE,              // %
    EYES_OPEN,          // %
    HEAD_STILLNESS,     // %
    SCENE_BRIGHTNESS,   // %
    LIGHT_WARMTH,       // % (50 = neutral)
    PROXIMITY_NEAR,     // % of scan time
}

@Serializable
data class Measurement(val key: MeasureKey, val value: Float)

@Serializable
data class AuraReason(val color: AuraColor, val trait: Trait, val value: Int)

@Serializable
data class AuraReading(
    val primary: AuraColor,
    val secondary: AuraColor,
    val strength: Int,
    val energy: Int,
    val tone: AuraTone,
    val traits: Map<Trait, Int>,
    val reasons: List<AuraReason>,
    // Added in v1.1 — defaults keep older saved scans readable (they are recomputed on load).
    val positiveEnergy: Int = -1,
    val negativeEnergy: Int = -1,
    val verdict: AuraVerdict = AuraVerdict.BALANCED,
    val tips: List<AuraTip> = emptyList(),
)

@Serializable
data class ScanRecord(
    val id: String,
    val name: String,
    val timestamp: Long,
    val type: ScanType,
    val durationMs: Long,
    val measurements: List<Measurement>,
    val aura: AuraReading,
    val photoPath: String? = null,
)
