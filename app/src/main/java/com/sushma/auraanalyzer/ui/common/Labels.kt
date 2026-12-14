package com.sushma.auraanalyzer.ui.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.AuraColor
import com.sushma.auraanalyzer.data.model.AuraTip
import com.sushma.auraanalyzer.data.model.AuraTone
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.data.model.ScanType
import com.sushma.auraanalyzer.data.model.Trait
import com.sushma.auraanalyzer.ui.theme.AuraColors

val AuraColor.color: Color
    get() = when (this) {
        AuraColor.GOLD -> AuraColors.AuraGold
        AuraColor.GREEN -> AuraColors.AuraGreen
        AuraColor.BLUE -> AuraColors.AuraBlue
        AuraColor.VIOLET -> AuraColors.AuraViolet
        AuraColor.ORANGE -> AuraColors.AuraOrange
        AuraColor.RED -> AuraColors.AuraRed
        AuraColor.PINK -> AuraColors.AuraPink
        AuraColor.INDIGO -> AuraColors.AuraIndigo
        AuraColor.WHITE -> AuraColors.AuraWhite
    }

@get:StringRes
val AuraColor.label: Int
    get() = when (this) {
        AuraColor.GOLD -> R.string.aura_gold
        AuraColor.GREEN -> R.string.aura_green
        AuraColor.BLUE -> R.string.aura_blue
        AuraColor.VIOLET -> R.string.aura_violet
        AuraColor.ORANGE -> R.string.aura_orange
        AuraColor.RED -> R.string.aura_red
        AuraColor.PINK -> R.string.aura_pink
        AuraColor.INDIGO -> R.string.aura_indigo
        AuraColor.WHITE -> R.string.aura_white
    }

@get:StringRes
val AuraColor.meaning: Int
    get() = when (this) {
        AuraColor.GOLD -> R.string.aura_gold_meaning
        AuraColor.GREEN -> R.string.aura_green_meaning
        AuraColor.BLUE -> R.string.aura_blue_meaning
        AuraColor.VIOLET -> R.string.aura_violet_meaning
        AuraColor.ORANGE -> R.string.aura_orange_meaning
        AuraColor.RED -> R.string.aura_red_meaning
        AuraColor.PINK -> R.string.aura_pink_meaning
        AuraColor.INDIGO -> R.string.aura_indigo_meaning
        AuraColor.WHITE -> R.string.aura_white_meaning
    }

@get:StringRes
val AuraTone.label: Int
    get() = when (this) {
        AuraTone.POSITIVE -> R.string.tone_positive
        AuraTone.NEUTRAL -> R.string.tone_neutral
        AuraTone.LOW -> R.string.tone_low
    }

val AuraTone.color: Color
    get() = when (this) {
        AuraTone.POSITIVE -> AuraColors.Positive
        AuraTone.NEUTRAL -> AuraColors.Neutral
        AuraTone.LOW -> AuraColors.Low
    }

@get:StringRes
val Trait.label: Int
    get() = when (this) {
        Trait.CALM -> R.string.trait_calm
        Trait.JOY -> R.string.trait_joy
        Trait.ALERTNESS -> R.string.trait_alertness
        Trait.PRESENCE -> R.string.trait_presence
        Trait.INTENSITY -> R.string.trait_intensity
        Trait.WARMTH -> R.string.trait_warmth
        Trait.LIGHT -> R.string.trait_light
    }

@get:StringRes
val ScanType.label: Int
    get() = when (this) {
        ScanType.TOUCH -> R.string.mode_touch
        ScanType.CAMERA -> R.string.mode_camera
        ScanType.NEARBY -> R.string.mode_nearby
    }

val ScanType.icon: ImageVector
    get() = when (this) {
        ScanType.TOUCH -> Icons.Rounded.Fingerprint
        ScanType.CAMERA -> Icons.Rounded.Face
        ScanType.NEARBY -> Icons.Rounded.Sensors
    }

/** Label, unit and number of decimals for each physical measurement. */
data class MeasureInfo(@param:StringRes val label: Int, @param:StringRes val unit: Int, val decimals: Int)

val MeasureKey.info: MeasureInfo
    get() = when (this) {
        MeasureKey.CONTACT_TIME -> MeasureInfo(R.string.m_contact_time, R.string.unit_seconds, 1)
        MeasureKey.TOUCH_PRESSURE -> MeasureInfo(R.string.m_touch_pressure, R.string.unit_none, 2)
        MeasureKey.TOUCH_STEADINESS -> MeasureInfo(R.string.m_touch_steadiness, R.string.unit_percent, 0)
        MeasureKey.DEVICE_STILLNESS -> MeasureInfo(R.string.m_device_stillness, R.string.unit_percent, 0)
        MeasureKey.MAGNETIC_FIELD -> MeasureInfo(R.string.m_magnetic_field, R.string.unit_micro_tesla, 1)
        MeasureKey.MAGNETIC_VARIATION -> MeasureInfo(R.string.m_magnetic_variation, R.string.unit_micro_tesla, 2)
        MeasureKey.AMBIENT_LIGHT -> MeasureInfo(R.string.m_ambient_light, R.string.unit_lux, 0)
        MeasureKey.LIGHT_CHANGE -> MeasureInfo(R.string.m_light_change, R.string.unit_percent, 0)
        MeasureKey.FACE_PRESENCE -> MeasureInfo(R.string.m_face_presence, R.string.unit_percent, 0)
        MeasureKey.SMILE -> MeasureInfo(R.string.m_smile, R.string.unit_percent, 0)
        MeasureKey.EYES_OPEN -> MeasureInfo(R.string.m_eyes_open, R.string.unit_percent, 0)
        MeasureKey.HEAD_STILLNESS -> MeasureInfo(R.string.m_head_stillness, R.string.unit_percent, 0)
        MeasureKey.SCENE_BRIGHTNESS -> MeasureInfo(R.string.m_scene_brightness, R.string.unit_percent, 0)
        MeasureKey.LIGHT_WARMTH -> MeasureInfo(R.string.m_light_warmth, R.string.unit_percent, 0)
        MeasureKey.PROXIMITY_NEAR -> MeasureInfo(R.string.m_proximity_near, R.string.unit_percent, 0)
    }

fun formatValue(value: Float, decimals: Int): String = "%.${decimals}f".format(value)

@get:StringRes
val AuraVerdict.label: Int
    get() = when (this) {
        AuraVerdict.GOOD -> R.string.verdict_good
        AuraVerdict.BALANCED -> R.string.verdict_balanced
        AuraVerdict.BAD -> R.string.verdict_bad
    }

@get:StringRes
val AuraVerdict.description: Int
    get() = when (this) {
        AuraVerdict.GOOD -> R.string.verdict_good_desc
        AuraVerdict.BALANCED -> R.string.verdict_balanced_desc
        AuraVerdict.BAD -> R.string.verdict_bad_desc
    }

val AuraVerdict.color: Color
    get() = when (this) {
        AuraVerdict.GOOD -> AuraColors.Positive
        AuraVerdict.BALANCED -> AuraColors.Neutral
        AuraVerdict.BAD -> AuraColors.Low
    }

val AuraVerdict.gradient: List<Color>
    get() = when (this) {
        AuraVerdict.GOOD -> AuraColors.GoodGradient
        AuraVerdict.BALANCED -> AuraColors.BalancedGradient
        AuraVerdict.BAD -> AuraColors.BadGradient
    }

val AuraVerdict.icon: ImageVector
    get() = when (this) {
        AuraVerdict.GOOD -> Icons.Rounded.WbSunny
        AuraVerdict.BALANCED -> Icons.Rounded.Balance
        AuraVerdict.BAD -> Icons.Rounded.Thunderstorm
    }

@get:StringRes
val AuraTip.label: Int
    get() = when (this) {
        AuraTip.BREATHE -> R.string.tip_breathe
        AuraTip.SMILE -> R.string.tip_smile
        AuraTip.FOCUS -> R.string.tip_focus
        AuraTip.STAY_PRESENT -> R.string.tip_stay_present
        AuraTip.SLOW_DOWN -> R.string.tip_slow_down
        AuraTip.MORE_LIGHT -> R.string.tip_more_light
        AuraTip.KEEP_GOING -> R.string.tip_keep_going
    }
