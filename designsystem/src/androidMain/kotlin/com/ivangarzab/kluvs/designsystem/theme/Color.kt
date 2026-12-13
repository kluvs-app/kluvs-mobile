package com.ivangarzab.kluvs.designsystem.theme

import androidx.compose.ui.graphics.Color

// Synced from design-system/tokens.json — do not hardcode color values elsewhere.

// --- Brand ---
/** Copper — the only chromatic accent. One per view, on the primary CTA and active state only. */
val brandPrimary = Color(0xFFD16D30)
val brandPrimaryHover = Color(0xFFB85A22)
val brandPrimaryLight = Color(0xFFE8944D)
/** Teal-green — the accent in spot illustrations. Not for success; that is [statusSuccessDark]/[statusSuccessLight]. */
val brandSecondary = Color(0xFF48A480)
val brandSecondaryHover = Color(0xFF3A8A6A)
/** Blue-teal — admin role color, info accents. */
val brandTertiary = Color(0xFF006781)
val brandTertiaryHover = Color(0xFF005568)
/** Text/icon color on copper surfaces. Contrast vs primary: 3.53:1 — documented exception. */
val brandOnPrimary = Color(0xFFFFFFFF)

// --- Warm-dark surface scale (product, dark-by-default) ---
val warmDarkNav = Color(0xFF0F0D0A)
val warmDarkBase = Color(0xFF140F0D)
val warmDarkBar = Color(0xFF1A140F)
val warmDarkCard = Color(0xFF241C17)
val warmDarkCard2 = Color(0xFF332B24)
/** Tinted warm fill for the highlighted Next Discussion card. */
val warmDarkAccentFill = Color(0xFF382112)

// --- Foreground on warm-dark surfaces ---
/** Cream — label/variant/accent text on dark (wordmark, avatar initials, role label, input labels). NOT primary body text. */
val foregroundWarmPrimary = Color(0xFFF2EDE5)
val foregroundWarmTertiary = Color(0xFF8C8073)
val foregroundWarmPlaceholder = Color(0xFF6B5F52)
val foregroundWarmDisabled = Color(0xFF4D4033)
/** Primary body text on dark surfaces. */
val contentDarkPrimary = Color(0xFFFFFFFF)

// --- Light surfaces (auth / marketing) ---
val lightPage = Color(0xFFF2EDE5)
val lightBar = Color(0xFFF6F0E7)
val lightCard = Color(0xFFFAF6EF)
val lightDeep = Color(0xFFE8DECC)
val lightDivider = Color(0xFFE5DCCB)
/** Copper tinted fill (4% copper) — the highlighted card on light. */
val lightAccentFill = Color(0x0AD16D30)

// --- Modal backdrop (`color.overlay`) ---
val overlayDark = Color.Black.copy(alpha = 0.7f)
val overlayLight = Color.Black.copy(alpha = 0.5f)

// --- Foreground on light surfaces ---
val foregroundLightPrimary = Color(0xFF1A1A1A)
val foregroundLightSecondary = Color(0xFF666666)
/** Dark Chocolate — label/variant/accent text on light. Inverse of foregroundWarmPrimary. */
val foregroundLightLabelVariant = Color(0xFF140F0D)
val foregroundLightTertiary = Color(0xFF7A6C5E)
val foregroundLightPlaceholder = Color(0xFF9A8C7E)
val foregroundLightDisabled = Color(0xFFC2B6A8)

// --- Role colors ---
/** Mustard — Owner role badge. ~7:1 on dark, ~3:1 on light. Usable as graphical badge on both surfaces. */
val roleOwner = Color(0xFFC9900A)
/** Teal — Admin role badge/dot. Graphical indicator only — never body text on dark (2.95:1, known exception). */
val roleAdmin = Color(0xFF006781)
/** Lighter teal — Admin role *label text* on dark surfaces (roleAdmin fails AA as text on dark). */
val roleAdminOnDark = Color(0xFF7BA8B8)
/** Member role label text — cream on dark. */
val roleMemberLabel = Color(0xFFF2EDE5)

// --- Avatar hue palette — deterministic per-user background for initials avatars ---
val avatarHuesDark = listOf(
    Color(0xFF331F17), Color(0xFF38271A), Color(0xFF2B231D), Color(0xFF42251A),
    Color(0xFF261A14), Color(0xFF3D2E24), Color(0xFF4A2E1F), Color(0xFF2E2218),
    Color(0xFF3A1E16), Color(0xFF453325), Color(0xFF302018), Color(0xFF3D2115),
)
val avatarHuesLight = listOf(
    Color(0xFFF9EDE6), Color(0xFFF4EBD9), Color(0xFFEBE6E0), Color(0xFFF8E3D8),
    Color(0xFFF1EBE6), Color(0xFFF5E8DF), Color(0xFFF9E6D5), Color(0xFFEBE8D8),
    Color(0xFFF6E2DD), Color(0xFFEFE4D6), Color(0xFFEFE1D2), Color(0xFFF2E1DC),
)
/** Fill of the "+N" chip in an avatar stack on light (`component.avatar-stack.light-surface`). */
val lightAvatarOverflow = Color(0xFFF5F5F5)

// --- Status ---
/** The one red, per theme. Slightly under AA in a few spots on dark, accepted in design-system/docs/colors.md. */
val statusDangerDark = Color(0xFFDB4A41)
val statusDangerLight = Color(0xFFB0342D)
/** The one green, per theme. White on the dark value is 3.21:1: icons only, no white text. */
val statusSuccessDark = Color(0xFF7A9A48)
val statusSuccessLight = Color(0xFF4F6B2A)
/** Deep wine — the offline banner fill. Same on dark and light; a state, never used for danger. */
val statusWine = Color(0xFF4F000C)
/** Cream text on [statusWine] (13.5:1). Fixed on both themes — does not invert like foregroundWarmPrimary. */
val statusOnWine = Color(0xFFF2EDE5)
/** Success at 15% — pressed "yes" segment background in AttendanceControl. */
val statusSuccessSubtleDark = statusSuccessDark.copy(alpha = 0.15f)
val statusSuccessSubtleLight = statusSuccessLight.copy(alpha = 0.15f)
/** Danger at 8% — pressed "no" segment background in AttendanceControl, destructive warning boxes. */
val statusDangerSubtleDark = statusDangerDark.copy(alpha = 0.08f)
val statusDangerSubtleLight = statusDangerLight.copy(alpha = 0.08f)

// --- OAuth provider brand colors ---
val providerDiscordBg = Color(0xFF5865F2)
val providerDiscordText = Color(0xFFFFFFFF)
val providerGoogleBg = Color(0xFFF2F2F2)
val providerGoogleText = Color(0xFF1F1F1F)
val providerGoogleStroke = Color(0xFFD1D1D1)
val providerAppleBg = Color(0xFF0F0F0F)
val providerAppleText = Color(0xFFFFFFFF)
