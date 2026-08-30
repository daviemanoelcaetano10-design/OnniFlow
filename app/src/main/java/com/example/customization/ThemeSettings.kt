package com.example.customization

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ThemePreset(
    val title: String,
    val description: String,
    val previewPrimary: Color,
    val previewBackground: Color,
    val isDark: Boolean
) {
    FROSTED_GLASS(
        title = "Frosted Glass",
        description = "Vidro fosco translúcido com gradientes profundos e brilho neon",
        previewPrimary = Color(0xFF6366F1),
        previewBackground = Color(0xFF0A0A0A),
        isDark = true
    ),
    NEON_CYBERPUNK(
        title = "Neon Cyberpunk",
        description = "Azul profundo com ciano vibrante e toques violeta",
        previewPrimary = Color(0xFF00E5FF),
        previewBackground = Color(0xFF070B14),
        isDark = true
    ),
    AMOLED_DARK(
        title = "AMOLED Puro",
        description = "Preto absoluto com verde esmeralda neon",
        previewPrimary = Color(0xFF00E676),
        previewBackground = Color(0xFF000000),
        isDark = true
    ),
    PURE_LIGHT(
        title = "Clean Light",
        description = "Interface clara elegante com azul safira",
        previewPrimary = Color(0xFF2563EB),
        previewBackground = Color(0xFFF8FAFC),
        isDark = false
    ),
    SOLAR_SUNSET(
        title = "Solar Sunset",
        description = "Tons escuros aveludados com coral e âmbar radiante",
        previewPrimary = Color(0xFFFF6B6B),
        previewBackground = Color(0xFF140A1A),
        isDark = true
    ),
    OCEAN_EMERALD(
        title = "Oceano Teal",
        description = "Profundezas marinhas com turquesa e esmeralda",
        previewPrimary = Color(0xFF14B8A6),
        previewBackground = Color(0xFF031418),
        isDark = true
    ),
    LAVENDER_DREAM(
        title = "Sonho Lavanda",
        description = "Violeta cósmico com lavanda suave e rosa",
        previewPrimary = Color(0xFFA78BFA),
        previewBackground = Color(0xFF0F0B1E),
        isDark = true
    )
}

enum class AccentColorOption(val title: String, val color: Color) {
    INDIGO_GLOW("Índigo Frost", Color(0xFF6366F1)),
    NEON_VIOLET("Violeta Neon", Color(0xFFA855F7)),
    CYBER_CYAN("Ciano Cyber", Color(0xFF00E5FF)),
    EMERALD_GREEN("Verde Esmeralda", Color(0xFF10B981)),
    ELECTRIC_BLUE("Azul Elétrico", Color(0xFF3B82F6)),
    SUNSET_CORAL("Coral Sunset", Color(0xFFFF6B6B)),
    GOLDEN_AMBER("Âmbar Dourado", Color(0xFFF59E0B)),
    ROSE_PINK("Rosa Magenta", Color(0xFFEC4899))
}

enum class ToolbarPosition(val title: String, val description: String) {
    BOTTOM("Barra Inferior (Recomendado)", "Ergonômica e rápida de alcançar com o polegar"),
    TOP("Barra Superior", "Posicionamento clássico dos navegadores tradicionais")
}

enum class WebSearchEngine(val displayName: String, val searchUrl: String, val suggestUrl: String) {
    GOOGLE("Google", "https://www.google.com/search?q=", "https://suggestqueries.google.com/complete/search?client=firefox&q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=", "https://duckduckgo.com/ac/?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q=", ""),
    BING("Bing", "https://www.bing.com/search?q=", ""),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=", ""),
    QWANT("Qwant", "https://www.qwant.com/?q=", "")
}

data class UserCustomization(
    val themePreset: ThemePreset = ThemePreset.FROSTED_GLASS,
    val customAccent: AccentColorOption = AccentColorOption.INDIGO_GLOW,
    val toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    val searchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    val isAdBlockEnabled: Boolean = true,
    val isTrackerBlockEnabled: Boolean = true,
    val isCosmeticFilterEnabled: Boolean = true,
    val isPopupBlockEnabled: Boolean = true,
    val isDesktopMode: Boolean = false,
    val isForceDarkModeWeb: Boolean = false,
    val isJavaScriptEnabled: Boolean = true,
    val totalBlockedAds: Long = 0L,
    val totalBlockedTrackers: Long = 0L
)

object ThemeColorFactory {
    fun createColorScheme(preset: ThemePreset, accent: AccentColorOption): ColorScheme {
        val primary = accent.color

        return when (preset) {
            ThemePreset.FROSTED_GLASS -> darkColorScheme(
                primary = primary,
                onPrimary = Color.White,
                primaryContainer = primary.copy(alpha = 0.22f),
                onPrimaryContainer = Color(0xFFE0E7FF),
                secondary = Color(0xFFA855F7),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFA855F7).copy(alpha = 0.22f),
                onSecondaryContainer = Color(0xFFF3E8FF),
                tertiary = Color(0xFF38BDF8),
                background = Color(0xFF0A0A0A),
                onBackground = Color(0xFFF8FAFC),
                surface = Color(0xFF121829),
                onSurface = Color(0xFFF1F5F9),
                surfaceVariant = Color(0xFF1E283D),
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0x33FFFFFF),
                outlineVariant = Color(0x1FFFFFFF)
            )
            ThemePreset.NEON_CYBERPUNK -> darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF00202B),
                primaryContainer = primary.copy(alpha = 0.2f),
                onPrimaryContainer = primary,
                secondary = Color(0xFF8B5CF6),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF2E1065),
                onSecondaryContainer = Color(0xFFDDD6FE),
                tertiary = Color(0xFFF43F5E),
                background = Color(0xFF070B14),
                onBackground = Color(0xFFF1F5F9),
                surface = Color(0xFF0F172A),
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = Color(0xFF1E293B),
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0xFF334155),
                outlineVariant = Color(0xFF1E293B)
            )
            ThemePreset.AMOLED_DARK -> darkColorScheme(
                primary = primary,
                onPrimary = Color.Black,
                primaryContainer = primary.copy(alpha = 0.2f),
                onPrimaryContainer = primary,
                secondary = Color(0xFF10B981),
                onSecondary = Color.Black,
                secondaryContainer = Color(0xFF064E3B),
                onSecondaryContainer = Color(0xFFA7F3D0),
                tertiary = Color(0xFF84CC16),
                background = Color(0xFF000000),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF0A0A0A),
                onSurface = Color(0xFFEEEEEE),
                surfaceVariant = Color(0xFF161616),
                onSurfaceVariant = Color(0xFFAAAAAA),
                outline = Color(0xFF262626),
                outlineVariant = Color(0xFF141414)
            )
            ThemePreset.PURE_LIGHT -> lightColorScheme(
                primary = primary,
                onPrimary = Color.White,
                primaryContainer = primary.copy(alpha = 0.12f),
                onPrimaryContainer = primary,
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF0369A1),
                tertiary = Color(0xFF8B5CF6),
                background = Color(0xFFF8FAFC),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFF475569),
                outline = Color(0xFFCBD5E1),
                outlineVariant = Color(0xFFE2E8F0)
            )
            ThemePreset.SOLAR_SUNSET -> darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF3B0000),
                primaryContainer = primary.copy(alpha = 0.2f),
                onPrimaryContainer = primary,
                secondary = Color(0xFFF59E0B),
                onSecondary = Color.Black,
                secondaryContainer = Color(0xFF78350F),
                onSecondaryContainer = Color(0xFFFDE68A),
                tertiary = Color(0xFFEC4899),
                background = Color(0xFF140A1A),
                onBackground = Color(0xFFFFF1F2),
                surface = Color(0xFF1F1027),
                onSurface = Color(0xFFFFF1F2),
                surfaceVariant = Color(0xFF2E183B),
                onSurfaceVariant = Color(0xFFE2C4D8),
                outline = Color(0xFF4A2A5E),
                outlineVariant = Color(0xFF2E183B)
            )
            ThemePreset.OCEAN_EMERALD -> darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF002824),
                primaryContainer = primary.copy(alpha = 0.2f),
                onPrimaryContainer = primary,
                secondary = Color(0xFF06B6D4),
                onSecondary = Color.Black,
                secondaryContainer = Color(0xFF164E63),
                onSecondaryContainer = Color(0xFFA5F3FC),
                tertiary = Color(0xFF10B981),
                background = Color(0xFF031418),
                onBackground = Color(0xFFE0F7FA),
                surface = Color(0xFF072127),
                onSurface = Color(0xFFE0F7FA),
                surfaceVariant = Color(0xFF0C3038),
                onSurfaceVariant = Color(0xFF80DEEA),
                outline = Color(0xFF154C58),
                outlineVariant = Color(0xFF0C3038)
            )
            ThemePreset.LAVENDER_DREAM -> darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF1E1038),
                primaryContainer = primary.copy(alpha = 0.2f),
                onPrimaryContainer = primary,
                secondary = Color(0xFFF472B6),
                onSecondary = Color(0xFF380720),
                secondaryContainer = Color(0xFF701A4B),
                onSecondaryContainer = Color(0xFFFBCFE8),
                tertiary = Color(0xFF38BDF8),
                background = Color(0xFF0F0B1E),
                onBackground = Color(0xFFF3E8FF),
                surface = Color(0xFF181230),
                onSurface = Color(0xFFF3E8FF),
                surfaceVariant = Color(0xFF231B45),
                onSurfaceVariant = Color(0xFFD8B4FE),
                outline = Color(0xFF3E3170),
                outlineVariant = Color(0xFF231B45)
            )
        }
    }
}
