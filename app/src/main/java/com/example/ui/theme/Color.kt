package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Defines a developer-friendly dark glassmorphism theme palette.
 * Only dark themes are supported as requested for Pinotebook.
 */
data class PinotebookPalette(
    val id: String,
    val name: String,
    val tagline: String,
    val background: Color,
    val backgroundDeep: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val warning: Color,
    val danger: Color,
    val success: Color
)

object PinotebookThemes {
    val MidnightGlass = PinotebookPalette(
        id = "midnight_glass",
        name = "Midnight Glass",
        tagline = "Obsidian base with crisp cyan frost",
        background = Color(0xFF0A0F1A),
        backgroundDeep = Color(0xFF05080F),
        orbPrimary = Color(0xFF0EA5E9),
        orbSecondary = Color(0xFF6366F1),
        surface = Color(0xFF101829),
        surfaceElevated = Color(0xFF162138),
        glassFill = Color(0xFF152036).copy(alpha = 0.68f),
        glassFillStrong = Color(0xFF1A2844).copy(alpha = 0.84f),
        glassBorderTop = Color(0xFF93C5FD).copy(alpha = 0.28f),
        glassBorderBottom = Color(0xFF1E293B).copy(alpha = 0.20f),
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF041A29),
        primaryContainer = Color(0xFF0C3A57),
        secondary = Color(0xFF818CF8),
        onSecondary = Color(0xFF101136),
        tertiary = Color(0xFF34D399),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFFB4C3D8),
        textMuted = Color(0xFF7B8FA8),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFF87171),
        success = Color(0xFF34D399)
    )

    val DraculaSlate = PinotebookPalette(
        id = "dracula_slate",
        name = "Dracula Slate",
        tagline = "Deep plum charcoal with orchid neon",
        background = Color(0xFF161420),
        backgroundDeep = Color(0xFF0F0D16),
        orbPrimary = Color(0xFFBD93F9),
        orbSecondary = Color(0xFF50FA7B),
        surface = Color(0xFF201C2E),
        surfaceElevated = Color(0xFF2A253B),
        glassFill = Color(0xFF262138).copy(alpha = 0.70f),
        glassFillStrong = Color(0xFF302A47).copy(alpha = 0.85f),
        glassBorderTop = Color(0xFFBD93F9).copy(alpha = 0.30f),
        glassBorderBottom = Color(0xFF44475A).copy(alpha = 0.22f),
        primary = Color(0xFFBD93F9),
        onPrimary = Color(0xFF1B102E),
        primaryContainer = Color(0xFF3B2C5C),
        secondary = Color(0xFF50FA7B),
        onSecondary = Color(0xFF0B2914),
        tertiary = Color(0xFFFF79C6),
        textPrimary = Color(0xFFF8F8F2),
        textSecondary = Color(0xFFC5C4D6),
        textMuted = Color(0xFF8C8AA6),
        warning = Color(0xFFFFB86C),
        danger = Color(0xFFFF5555),
        success = Color(0xFF50FA7B)
    )

    val TokyoNight = PinotebookPalette(
        id = "tokyo_night",
        name = "Tokyo Night",
        tagline = "Late-night navy ink & sapphire glow",
        background = Color(0xFF121420),
        backgroundDeep = Color(0xFF0B0C14),
        orbPrimary = Color(0xFF7AA2F7),
        orbSecondary = Color(0xFFBB9AF7),
        surface = Color(0xFF1A1E2F),
        surfaceElevated = Color(0xFF22273D),
        glassFill = Color(0xFF1E2336).copy(alpha = 0.70f),
        glassFillStrong = Color(0xFF262D45).copy(alpha = 0.86f),
        glassBorderTop = Color(0xFF7AA2F7).copy(alpha = 0.30f),
        glassBorderBottom = Color(0xFF292E42).copy(alpha = 0.24f),
        primary = Color(0xFF7AA2F7),
        onPrimary = Color(0xFF0C1838),
        primaryContainer = Color(0xFF23325C),
        secondary = Color(0xFFBB9AF7),
        onSecondary = Color(0xFF20103D),
        tertiary = Color(0xFF7DCFFF),
        textPrimary = Color(0xFFE0E6FA),
        textSecondary = Color(0xFFA9B1D6),
        textMuted = Color(0xFF737AA2),
        warning = Color(0xFFE0AF68),
        danger = Color(0xFFF7768E),
        success = Color(0xFF9ECE6A)
    )

    val NordFrost = PinotebookPalette(
        id = "nord_frost",
        name = "Nord Frost",
        tagline = "Arctic slate with calm glacier blue",
        background = Color(0xFF1A2029),
        backgroundDeep = Color(0xFF12171E),
        orbPrimary = Color(0xFF88C0D0),
        orbSecondary = Color(0xFF5E81AC),
        surface = Color(0xFF242B37),
        surfaceElevated = Color(0xFF2E3746),
        glassFill = Color(0xFF2B3442).copy(alpha = 0.68f),
        glassFillStrong = Color(0xFF343F50).copy(alpha = 0.85f),
        glassBorderTop = Color(0xFF88C0D0).copy(alpha = 0.28f),
        glassBorderBottom = Color(0xFF434C5E).copy(alpha = 0.20f),
        primary = Color(0xFF88C0D0),
        onPrimary = Color(0xFF0F262E),
        primaryContainer = Color(0xFF2B4654),
        secondary = Color(0xFF81A1C1),
        onSecondary = Color(0xFF102030),
        tertiary = Color(0xFFA3BE8C),
        textPrimary = Color(0xFFECEFF4),
        textSecondary = Color(0xFFD0D8E4),
        textMuted = Color(0xFF8F9CB0),
        warning = Color(0xFFEBCB8B),
        danger = Color(0xFFBF616A),
        success = Color(0xFFA3BE8C)
    )

    val CatppuccinMocha = PinotebookPalette(
        id = "catppuccin_mocha",
        name = "Catppuccin Mocha",
        tagline = "Velvet espresso with mauve & peach",
        background = Color(0xFF13131E),
        backgroundDeep = Color(0xFF0C0C14),
        orbPrimary = Color(0xFFCBA6F7),
        orbSecondary = Color(0xFFFAB387),
        surface = Color(0xFF1E1E2E),
        surfaceElevated = Color(0xFF27273A),
        glassFill = Color(0xFF242436).copy(alpha = 0.72f),
        glassFillStrong = Color(0xFF2E2E44).copy(alpha = 0.86f),
        glassBorderTop = Color(0xFFCBA6F7).copy(alpha = 0.26f),
        glassBorderBottom = Color(0xFF45475A).copy(alpha = 0.22f),
        primary = Color(0xFFCBA6F7),
        onPrimary = Color(0xFF211238),
        primaryContainer = Color(0xFF3E2D5C),
        secondary = Color(0xFFFAB387),
        onSecondary = Color(0xFF301A0C),
        tertiary = Color(0xFF94E2D5),
        textPrimary = Color(0xFFCDD6F4),
        textSecondary = Color(0xFFB4BFE0),
        textMuted = Color(0xFF7F849C),
        warning = Color(0xFFF9E2AF),
        danger = Color(0xFFF38BA8),
        success = Color(0xFFA6E3A1)
    )

    val GruvboxCarbon = PinotebookPalette(
        id = "gruvbox_carbon",
        name = "Gruvbox Carbon",
        tagline = "Warm matte carbon with amber gold",
        background = Color(0xFF171615),
        backgroundDeep = Color(0xFF0F0E0D),
        orbPrimary = Color(0xFFFABD2F),
        orbSecondary = Color(0xFFB8BB26),
        surface = Color(0xFF22201E),
        surfaceElevated = Color(0xFF2C2926),
        glassFill = Color(0xFF292623).copy(alpha = 0.72f),
        glassFillStrong = Color(0xFF34302C).copy(alpha = 0.86f),
        glassBorderTop = Color(0xFFFABD2F).copy(alpha = 0.26f),
        glassBorderBottom = Color(0xFF504945).copy(alpha = 0.22f),
        primary = Color(0xFFFABD2F),
        onPrimary = Color(0xFF261A00),
        primaryContainer = Color(0xFF4F3B0F),
        secondary = Color(0xFFB8BB26),
        onSecondary = Color(0xFF1E2000),
        tertiary = Color(0xFF83A598),
        textPrimary = Color(0xFFEBDBB2),
        textSecondary = Color(0xFFCBBFA2),
        textMuted = Color(0xFF928374),
        warning = Color(0xFFFE8019),
        danger = Color(0xFFFB4934),
        success = Color(0xFFB8BB26)
    )

    val all: List<PinotebookPalette> = listOf(
        MidnightGlass,
        DraculaSlate,
        TokyoNight,
        NordFrost,
        CatppuccinMocha,
        GruvboxCarbon
    )

    fun byId(id: String): PinotebookPalette =
        all.firstOrNull { it.id == id } ?: MidnightGlass
}
