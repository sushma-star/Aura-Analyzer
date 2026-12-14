package com.sushma.auraanalyzer.domain

import com.sushma.auraanalyzer.data.model.AuraColor
import com.sushma.auraanalyzer.data.model.AuraReading
import com.sushma.auraanalyzer.data.model.AuraReason
import com.sushma.auraanalyzer.data.model.AuraTip
import com.sushma.auraanalyzer.data.model.AuraTone
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.data.model.Measurement
import com.sushma.auraanalyzer.data.model.Trait
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * Turns real sensor measurements into a SYMBOLIC aura reading.
 *
 * The rules are deterministic and transparent: every color is chosen because of a trait
 * score, and every trait comes from a physical measurement. Nothing here measures a
 * spiritual aura — it is a visualization of the measurements.
 */
object AuraEngine {

    const val TOUCH_TARGET_SECONDS = 8f

    fun traitsFrom(measurements: List<Measurement>): Map<Trait, Float> {
        val m = measurements.associate { it.key to it.value }

        fun avg(vararg values: Float?): Float? =
            values.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.toFloat()

        val lightLevel = m[MeasureKey.AMBIENT_LIGHT]?.let { lux ->
            (log10(lux + 1f) / log10(1001f) * 100f).coerceIn(0f, 100f)
        }
        val contact = m[MeasureKey.CONTACT_TIME]?.let { (it / TOUCH_TARGET_SECONDS * 100f).coerceIn(0f, 100f) }
        val pressure = m[MeasureKey.TOUCH_PRESSURE]?.let { (it * 100f).coerceIn(0f, 100f) }
        val field = m[MeasureKey.MAGNETIC_VARIATION]?.let { (it / 3f * 100f).coerceIn(0f, 100f) }
        val motion = m[MeasureKey.DEVICE_STILLNESS]?.let { 100f - it }

        val traits = mapOf(
            Trait.CALM to avg(m[MeasureKey.TOUCH_STEADINESS], m[MeasureKey.DEVICE_STILLNESS], m[MeasureKey.HEAD_STILLNESS]),
            Trait.JOY to m[MeasureKey.SMILE],
            Trait.ALERTNESS to m[MeasureKey.EYES_OPEN],
            Trait.PRESENCE to avg(m[MeasureKey.FACE_PRESENCE], m[MeasureKey.PROXIMITY_NEAR], contact),
            Trait.INTENSITY to avg(pressure, field, m[MeasureKey.LIGHT_CHANGE], motion),
            Trait.WARMTH to m[MeasureKey.LIGHT_WARMTH],
            Trait.LIGHT to avg(lightLevel, m[MeasureKey.SCENE_BRIGHTNESS]),
        )
        return traits.filterValues { it != null }.mapValues { it.value!!.coerceIn(0f, 100f) }
    }

    fun compute(measurements: List<Measurement>): AuraReading {
        val t = traitsFrom(measurements)

        /** Weighted average of the traits that exist; returns the strongest contributing trait too. */
        fun score(vararg parts: Pair<Float?, Float>): Float? {
            val present = parts.filter { it.first != null }
            if (present.isEmpty()) return null
            val weight = present.sumOf { it.second.toDouble() }
            return (present.sumOf { (it.first!! * it.second).toDouble() } / weight).toFloat()
        }

        val calm = t[Trait.CALM]
        val joy = t[Trait.JOY]
        val alert = t[Trait.ALERTNESS]
        val presence = t[Trait.PRESENCE]
        val intensity = t[Trait.INTENSITY]
        val warmth = t[Trait.WARMTH]
        val light = t[Trait.LIGHT]

        val balance = intensity?.let { 100f - abs(it - 50f) * 2f }
        val highTraits = listOfNotNull(calm, joy, alert, presence)
        val harmony = if (highTraits.size >= 3 && highTraits.all { it >= 78f }) highTraits.average().toFloat() else null

        val colorScores = mapOf(
            AuraColor.GOLD to ((if (joy != null) score(joy to 0.7f, presence to 0.3f) else null) to Trait.JOY),
            AuraColor.GREEN to (score(calm to 0.6f, balance to 0.4f) to Trait.CALM),
            AuraColor.BLUE to (score(calm to 0.5f, alert to 0.5f) to (if (alert != null) Trait.ALERTNESS else Trait.CALM)),
            AuraColor.VIOLET to (score(calm to 0.6f, intensity?.let { 100f - it } to 0.4f) to Trait.CALM),
            AuraColor.ORANGE to (score(warmth to 0.5f, intensity to 0.5f) to (if (warmth != null) Trait.WARMTH else Trait.INTENSITY)),
            AuraColor.RED to (score(intensity to 0.8f, calm?.let { 100f - it } to 0.2f) to Trait.INTENSITY),
            AuraColor.PINK to (score(joy to 0.5f, warmth to 0.5f) to (if (joy != null) Trait.JOY else Trait.WARMTH)),
            AuraColor.INDIGO to (score(light?.let { 100f - it } to 0.6f, calm to 0.4f) to Trait.LIGHT),
            AuraColor.WHITE to (harmony to Trait.PRESENCE),
        ).filterValues { it.first != null }

        val ranked = colorScores.entries.sortedByDescending { it.value.first!! }
        val primary = ranked.getOrNull(0)
        val secondary = ranked.getOrNull(1)

        val primaryScore = primary?.value?.first ?: 50f
        val strength = (primaryScore * 0.6f + (presence ?: 50f) * 0.4f).roundToInt().coerceIn(5, 99)
        val energy = (score(presence to 0.3f, alert to 0.2f, joy to 0.2f, intensity to 0.2f, light to 0.1f) ?: 50f)
            .roundToInt().coerceIn(1, 99)
        // ---- Positive vs negative energy (symbolic) ----
        // Positive: calm, smile, alertness, presence. Negative: agitation, restlessness, low focus, no smile.
        val positiveRaw = score(calm to 0.3f, joy to 0.3f, alert to 0.2f, presence to 0.2f) ?: 50f
        val negativeRaw = score(
            intensity to 0.4f,
            calm?.let { 100f - it } to 0.3f,
            alert?.let { 100f - it } to 0.15f,
            joy?.let { 100f - it } to 0.15f,
        ) ?: 50f
        val positiveEnergy = (positiveRaw / (positiveRaw + negativeRaw).coerceAtLeast(1f) * 100f).roundToInt().coerceIn(1, 99)
        val negativeEnergy = 100 - positiveEnergy

        val tone = when {
            positiveEnergy >= 55 -> AuraTone.POSITIVE
            positiveEnergy >= 45 -> AuraTone.NEUTRAL
            else -> AuraTone.LOW
        }
        val verdict = when {
            positiveEnergy >= 55 && strength >= 45 -> AuraVerdict.GOOD
            positiveEnergy < 45 -> AuraVerdict.BAD
            else -> AuraVerdict.BALANCED
        }
        val tips = tipsFor(t, verdict)

        val reasons = listOfNotNull(primary, secondary).map { entry ->
            val trait = entry.value.second
            val value = when (trait) {
                Trait.LIGHT -> 100f - (light ?: 50f)
                else -> t[trait] ?: entry.value.first!!
            }
            AuraReason(entry.key, trait, value.roundToInt())
        }

        return AuraReading(
            primary = primary?.key ?: AuraColor.VIOLET,
            secondary = secondary?.key ?: AuraColor.BLUE,
            strength = strength,
            energy = energy,
            tone = tone,
            traits = t.mapValues { it.value.roundToInt() },
            reasons = reasons,
            positiveEnergy = positiveEnergy,
            negativeEnergy = negativeEnergy,
            verdict = verdict,
            tips = tips,
        )
    }

    /** Up to three tips aimed at the weakest positive traits (or the strongest negative one). */
    private fun tipsFor(t: Map<Trait, Float>, verdict: AuraVerdict): List<AuraTip> {
        val needs = buildList {
            t[Trait.CALM]?.let { add(AuraTip.BREATHE to (100f - it)) }
            t[Trait.JOY]?.let { add(AuraTip.SMILE to (100f - it)) }
            t[Trait.ALERTNESS]?.let { add(AuraTip.FOCUS to (100f - it)) }
            t[Trait.PRESENCE]?.let { add(AuraTip.STAY_PRESENT to (100f - it)) }
            t[Trait.INTENSITY]?.let { add(AuraTip.SLOW_DOWN to it) }
            t[Trait.LIGHT]?.let { add(AuraTip.MORE_LIGHT to (100f - it)) }
        }.filter { it.second >= 30f }.sortedByDescending { it.second }.map { it.first }.take(3)
        return if (needs.isEmpty() || verdict == AuraVerdict.GOOD && needs.size < 2) listOf(AuraTip.KEEP_GOING) + needs.take(1) else needs
    }
}
