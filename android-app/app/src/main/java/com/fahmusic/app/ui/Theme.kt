package com.fahmusic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.fahmusic.app.R
import com.fahmusic.app.data.AppTheme

data class FahPalette(
    val logoRes: Int,
    val isLight: Boolean,
    val black: Color,
    val bg: Color,
    val bgTop: Color,
    val surface: Color,
    val elevated: Color,
    val elevatedSoft: Color,
    val border: Color,
    val borderBright: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color,
    val brandBrush: Brush,
    val glassSurfaceBrush: Brush,
    val glassStrongBrush: Brush,
    val glassBorderBrush: Brush,
    val auroraBgBrush: Brush,
    val tile1: Brush,
    val tile2: Brush,
    val tile3: Brush,
    val tile4: Brush,
)

fun paletteFor(theme: AppTheme, lightMode: Boolean = false): FahPalette {
    val dark = when (theme) {
        AppTheme.CORAL_SUNSET -> FahPalette(
            logoRes = R.drawable.fahmusic_mark_coral_sunset,
            isLight = false,
            black = Color(0xFF080406),
            bg = Color(0xFF0B0608),
            bgTop = Color(0xFF1A0C12),
            surface = Color(0x1CFFB085),
            elevated = Color(0xE6221117),
            elevatedSoft = Color(0x28FF9E68),
            border = Color(0x33FFD2C3),
            borderBright = Color(0x55FFD2C3),
            text = Color(0xFFFFF8F5),
            muted = Color(0xADF5DAD2),
            accent = Color(0xFFFF6B6B),
            accentDeep = Color(0xFFF43F5E),
            accentSoft = Color(0xFFFFB085),
            orb1 = Color(0x55FF6B6B),
            orb2 = Color(0x40FF8E53),
            orb3 = Color(0x38F43F5E),
            brandBrush = Brush.linearGradient(listOf(Color(0xFFF43F5E), Color(0xFFFF6B6B), Color(0xFFFF9E68))),
            glassSurfaceBrush = Brush.linearGradient(listOf(Color(0x22FFFFFF), Color(0x0FFFB085), Color(0x05FFFFFF))),
            glassStrongBrush = Brush.linearGradient(listOf(Color(0x50FFFFFF), Color(0xEA2A141C), Color(0xF20F070B))),
            glassBorderBrush = Brush.verticalGradient(listOf(Color(0x60FFFFFF), Color(0x2AFFD2C3), Color(0x18FF6B6B))),
            auroraBgBrush = Brush.verticalGradient(listOf(Color(0xFF1A0C12), Color(0xFF10070B), Color(0xFF0B0608))),
            tile1 = Brush.linearGradient(listOf(Color(0xFFF43F5E), Color(0xFFFF9E68))),
            tile2 = Brush.linearGradient(listOf(Color(0xFFC2410C), Color(0xFFFF6B6B))),
            tile3 = Brush.linearGradient(listOf(Color(0xFF9F1239), Color(0xFFFB7185))),
            tile4 = Brush.linearGradient(listOf(Color(0xFFFF6B6B), Color(0xFFFBBF24))),
        )
        AppTheme.ELECTRIC_INDIGO -> FahPalette(
            logoRes = R.drawable.fahmusic_mark_electric_indigo,
            isLight = false,
            black = Color(0xFF040408),
            bg = Color(0xFF07070C),
            bgTop = Color(0xFF0B0B15),
            surface = Color(0x1AC7D2FE),
            elevated = Color(0xE6141424),
            elevatedSoft = Color(0x28A5B4FC),
            border = Color(0x2EC7D2FE),
            borderBright = Color(0x4FC7D2FE),
            text = Color(0xFFF5F6FF),
            muted = Color(0xAACBD0EB),
            accent = Color(0xFF6366F1),
            accentDeep = Color(0xFF4F46E5),
            accentSoft = Color(0xFFA5B4FC),
            orb1 = Color(0x556366F1),
            orb2 = Color(0x404F46E5),
            orb3 = Color(0x36818CF8),
            brandBrush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF6366F1), Color(0xFF818CF8))),
            glassSurfaceBrush = Brush.linearGradient(listOf(Color(0x20FFFFFF), Color(0x0DA5B4FC), Color(0x05FFFFFF))),
            glassStrongBrush = Brush.linearGradient(listOf(Color(0x50FFFFFF), Color(0xEA18182C), Color(0xF2090912))),
            glassBorderBrush = Brush.verticalGradient(listOf(Color(0x5EFFFFFF), Color(0x26C7D2FE), Color(0x146366F1))),
            auroraBgBrush = Brush.verticalGradient(listOf(Color(0xFF0E0E1D), Color(0xFF090912), Color(0xFF07070C))),
            tile1 = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF818CF8))),
            tile2 = Brush.linearGradient(listOf(Color(0xFF312E81), Color(0xFF6366F1))),
            tile3 = Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4338CA))),
            tile4 = Brush.linearGradient(listOf(Color(0xFF4338CA), Color(0xFFA5B4FC))),
        )
        AppTheme.SUNSET_AMBER -> FahPalette(
            logoRes = R.drawable.fahmusic_mark_sunset_amber,
            isLight = false,
            black = Color(0xFF080502),
            bg = Color(0xFF0C0804),
            bgTop = Color(0xFF1C1206),
            surface = Color(0x1CFCD34D),
            elevated = Color(0xE6221608),
            elevatedSoft = Color(0x28FBBF24),
            border = Color(0x33FDE68A),
            borderBright = Color(0x55FDE68A),
            text = Color(0xFFFFFBF0),
            muted = Color(0xADF2E0BA),
            accent = Color(0xFFF59E0B),
            accentDeep = Color(0xFFD97706),
            accentSoft = Color(0xFFFCD34D),
            orb1 = Color(0x52F59E0B),
            orb2 = Color(0x3DD97706),
            orb3 = Color(0x33FBBF24),
            brandBrush = Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFFFCD34D))),
            glassSurfaceBrush = Brush.linearGradient(listOf(Color(0x20FFFFFF), Color(0x0DFCD34D), Color(0x05FFFFFF))),
            glassStrongBrush = Brush.linearGradient(listOf(Color(0x50FFFFFF), Color(0xEA2A1C0C), Color(0xF2100A04))),
            glassBorderBrush = Brush.verticalGradient(listOf(Color(0x5EFFFFFF), Color(0x28FDE68A), Color(0x16F59E0B))),
            auroraBgBrush = Brush.verticalGradient(listOf(Color(0xFF1C1206), Color(0xFF120B04), Color(0xFF0C0804))),
            tile1 = Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFFFCD34D))),
            tile2 = Brush.linearGradient(listOf(Color(0xFF92400E), Color(0xFFF59E0B))),
            tile3 = Brush.linearGradient(listOf(Color(0xFF78350F), Color(0xFFEA580C))),
            tile4 = Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFFDE047))),
        )
        AppTheme.COBALT_TANGERINE -> FahPalette(
            logoRes = R.drawable.fahmusic_mark_cobalt_tangerine,
            isLight = false,
            black = Color(0xFF03060F),
            bg = Color(0xFF050814),
            bgTop = Color(0xFF0B1633),
            surface = Color(0x1A60A5FA),
            elevated = Color(0xE6101933),
            elevatedSoft = Color(0x283B82F6),
            border = Color(0x33BFDBFE),
            borderBright = Color(0x55FDBA74),
            text = Color(0xFFF8FBFF),
            muted = Color(0xADD6E2F8),
            accent = Color(0xFF3B82F6),
            accentDeep = Color(0xFFF97316),
            accentSoft = Color(0xFFFDBA74),
            orb1 = Color(0x553B82F6),
            orb2 = Color(0x40F97316),
            orb3 = Color(0x362563EB),
            brandBrush = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF3B82F6), Color(0xFFF97316))),
            glassSurfaceBrush = Brush.linearGradient(listOf(Color(0x22FFFFFF), Color(0x0D60A5FA), Color(0x06FB923C))),
            glassStrongBrush = Brush.linearGradient(listOf(Color(0x50FFFFFF), Color(0xEA121C38), Color(0xF2080C18))),
            glassBorderBrush = Brush.verticalGradient(listOf(Color(0x60FFFFFF), Color(0x28BFDBFE), Color(0x18F97316))),
            auroraBgBrush = Brush.verticalGradient(listOf(Color(0xFF0B1633), Color(0xFF070E22), Color(0xFF050814))),
            tile1 = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF60A5FA))),
            tile2 = Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFFB923C))),
            tile3 = Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFFF97316))),
            tile4 = Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFFFDBA74))),
        )
    }
    if (!lightMode) return dark
    return dark.copy(
        isLight = true,
        black = Color(0xFF0F172A),
        bg = Color(0xFFF5F6FA),
        bgTop = Color(0xFFFFFFFF),
        surface = Color(0xCCFFFFFF),
        elevated = Color(0xF2FFFFFF),
        elevatedSoft = Color(0x1A0F172A),
        border = Color(0x220F172A),
        borderBright = Color(0x440F172A),
        text = Color(0xFF0F172A),
        muted = Color(0xFF475569),
        accentSoft = dark.accentDeep,
        orb1 = dark.accent.copy(alpha = 0.24f),
        orb2 = dark.accentDeep.copy(alpha = 0.18f),
        orb3 = dark.accent.copy(alpha = 0.14f),
        glassSurfaceBrush = Brush.linearGradient(listOf(Color(0xE8FFFFFF), Color(0xC2FFFFFF))),
        glassStrongBrush = Brush.linearGradient(listOf(Color(0xF5FFFFFF), Color(0xEAF8FAFC))),
        glassBorderBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x240F172A))),
        auroraBgBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF4F6FB), Color(0xFFECEFF7))),
    )
}

object SpotifyColors {
    var current by mutableStateOf(paletteFor(AppTheme.CORAL_SUNSET, lightMode = false))
        private set

    fun apply(theme: AppTheme, lightMode: Boolean) {
        val next = paletteFor(theme, lightMode)
        if (current.bg != next.bg || current.accent != next.accent || current.isLight != next.isLight) {
            current = next
        }
    }

    val isLight: Boolean get() = current.isLight
    val Black: Color get() = current.black
    val Bg: Color get() = current.bg
    val Surface: Color get() = current.surface
    val Elevated: Color get() = current.elevated
    val ElevatedSoft: Color get() = current.elevatedSoft
    val Border: Color get() = current.border
    val BorderBright: Color get() = current.borderBright
    val Text: Color get() = current.text
    val Muted: Color get() = current.muted
    val Green: Color get() = current.accent
    val Cyan: Color get() = current.accentDeep
    val GreenBright: Color get() = current.accentSoft
    val Danger: Color = Color(0xFFE11D48)

    val BrandBrush: Brush get() = current.brandBrush
    val GlassSurfaceBrush: Brush get() = current.glassSurfaceBrush
    val GlassStrongBrush: Brush get() = current.glassStrongBrush
    val GlassBorderBrush: Brush get() = current.glassBorderBrush
    val AuroraBgBrush: Brush get() = current.auroraBgBrush
}

fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(18.dp),
    strong: Boolean = false,
): Modifier = this
    .clip(shape)
    .background(if (strong) SpotifyColors.GlassStrongBrush else SpotifyColors.GlassSurfaceBrush)
    .border(1.dp, SpotifyColors.GlassBorderBrush, shape)

@Composable
fun FahmusicTheme(
    theme: AppTheme = AppTheme.CORAL_SUNSET,
    lightMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    SpotifyColors.apply(theme, lightMode)
    val p = SpotifyColors.current
    val scheme = if (lightMode) {
        lightColorScheme(
            primary = p.accent,
            onPrimary = Color.White,
            secondary = p.accentDeep,
            onSecondary = Color.White,
            background = p.bg,
            onBackground = p.text,
            surface = p.elevated,
            onSurface = p.text,
            surfaceVariant = p.elevatedSoft,
            onSurfaceVariant = p.muted,
            error = SpotifyColors.Danger,
        )
    } else {
        darkColorScheme(
            primary = p.accent,
            onPrimary = Color.White,
            secondary = p.accentDeep,
            onSecondary = Color.White,
            background = p.bg,
            onBackground = p.text,
            surface = p.elevated,
            onSurface = p.text,
            surfaceVariant = p.elevatedSoft,
            onSurfaceVariant = p.muted,
            error = SpotifyColors.Danger,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content,
    )
}
