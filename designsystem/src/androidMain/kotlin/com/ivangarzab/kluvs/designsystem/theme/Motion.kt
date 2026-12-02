package com.ivangarzab.kluvs.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing

// Synced from design-system/tokens.json § motion — do not hardcode durations or easing elsewhere.

/** motion.easing.default — the house identity easing, used for all transitions. */
val motionEasingDefault = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** motion.duration.fast — hover, press feedback. */
const val motionDurationFastMs = 120
/** motion.duration.base — standard UI transitions. */
const val motionDurationBaseMs = 180
/** motion.duration.screen — screen and page transitions, and Board entries coming and going. */
const val motionDurationScreenMs = 260
