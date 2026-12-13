package com.ivangarzab.kluvs.designsystem.components.icons

/**
 * Every icon in active use across the app, named after its design-system registry entry
 * (`design-system/docs/icons.md`): `ic_<name>` for Kluvs icons, `brand_<name>` for other
 * companies' marks. Kept 1:1 with real call sites (no speculative entries) so this enum doubles
 * as a live audit of icon usage — add a member only when a screen actually needs it.
 *
 * Icons with a selected state come in pairs: `X` is the selected glyph, `XOutlined` the
 * unselected one.
 */
enum class IconType {
    Add,
    Back,
    Book,
    BookOutlined,
    Check,
    ChevronDown,
    ChevronRight,
    Close,
    Club,
    ClubOutlined,
    Edit,
    Email,
    Error,
    ExternalLink,
    Help,
    Info,
    Like,
    LikeOutlined,
    Link,
    Location,
    Lock,
    More,
    Offline,
    Profile,
    ProfileOutlined,
    Reading,
    ReadingOff,
    Schedule,
    Search,
    SignOut,
    Visibility,
    VisibilityOff,

    BrandDiscord,
    BrandGoogle,
}
