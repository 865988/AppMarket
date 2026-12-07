package top.app.market.ui.theme

import androidx.compose.ui.graphics.Color
import top.app.market.domain.model.theme.MorandiThemePreset

/**
 * 柔和莫兰迪 + 马卡龙色卡定义（对齐 ChronoDay 拾光日历视觉体系）。
 */
data class MorandiThemeSpec(
    val preset: MorandiThemePreset,
    val primaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val secondaryLight: Color,
    val secondaryContainerLight: Color,
    val onSecondaryContainerLight: Color,
    val lightBgGradient: List<Color>,
    val lightOrbA: Color,
    val lightOrbB: Color,
    val primaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val secondaryDark: Color,
    val secondaryContainerDark: Color,
    val onSecondaryContainerDark: Color,
    val darkBgGradient: List<Color>,
    val darkOrbA: Color,
    val darkOrbB: Color,
    val darkGlassBase: Color,
    val swatchA: Color,
    val swatchB: Color,
)

object MorandiPalettes {
    val MIST_BLUE = MorandiThemeSpec(
        preset = MorandiThemePreset.MIST_BLUE,
        primaryLight = Color(0xFF5E819D),
        primaryContainerLight = Color(0xFFDCE7F0),
        onPrimaryContainerLight = Color(0xFF284257),
        secondaryLight = Color(0xFF7B9A92),
        secondaryContainerLight = Color(0xFFDFECE8),
        onSecondaryContainerLight = Color(0xFF2B4640),
        lightBgGradient = listOf(Color(0xFFEAF0F6), Color(0xFFE4ECF4), Color(0xFFF3EFEA)),
        lightOrbA = Color(0xFFB7CDE0),
        lightOrbB = Color(0xFFD9C7C2),
        primaryDark = Color(0xFF93B7D4),
        primaryContainerDark = Color(0xFF2B4256),
        onPrimaryContainerDark = Color(0xFFDDEBF6),
        secondaryDark = Color(0xFF9BC0B7),
        secondaryContainerDark = Color(0xFF28433D),
        onSecondaryContainerDark = Color(0xFFDDF0EB),
        darkBgGradient = listOf(Color(0xFF131922), Color(0xFF1A2431), Color(0xFF1F212B)),
        darkOrbA = Color(0xFF314C66),
        darkOrbB = Color(0xFF433847),
        darkGlassBase = Color(0xFF1C2634),
        swatchA = Color(0xFF6B8BA4),
        swatchB = Color(0xFFCBDCE8),
    )

    val SAGE_GREEN = MorandiThemeSpec(
        preset = MorandiThemePreset.SAGE_GREEN,
        primaryLight = Color(0xFF648773),
        primaryContainerLight = Color(0xFFDCEDE3),
        onPrimaryContainerLight = Color(0xFF254233),
        secondaryLight = Color(0xFF8E9B7C),
        secondaryContainerLight = Color(0xFFE9EEDF),
        onSecondaryContainerLight = Color(0xFF39432B),
        lightBgGradient = listOf(Color(0xFFECF3EE), Color(0xFFE7EFE9), Color(0xFFF5F3EC)),
        lightOrbA = Color(0xFFBDD6C5),
        lightOrbB = Color(0xFFDFD8C5),
        primaryDark = Color(0xFF94BA9F),
        primaryContainerDark = Color(0xFF264032),
        onPrimaryContainerDark = Color(0xFFDDF0E4),
        secondaryDark = Color(0xFFB2C09E),
        secondaryContainerDark = Color(0xFF36402B),
        onSecondaryContainerDark = Color(0xFFEAF0E0),
        darkBgGradient = listOf(Color(0xFF111A16), Color(0xFF192620), Color(0xFF1E241E)),
        darkOrbA = Color(0xFF2E4D3E),
        darkOrbB = Color(0xFF424735),
        darkGlassBase = Color(0xFF1A2821),
        swatchA = Color(0xFF6E8F7B),
        swatchB = Color(0xFFCDE0D4),
    )

    val BLUSH_ROSE = MorandiThemeSpec(
        preset = MorandiThemePreset.BLUSH_ROSE,
        primaryLight = Color(0xFFB27583),
        primaryContainerLight = Color(0xFFF3DFE4),
        onPrimaryContainerLight = Color(0xFF562C37),
        secondaryLight = Color(0xFFA98B7C),
        secondaryContainerLight = Color(0xFFF0E4DD),
        onSecondaryContainerLight = Color(0xFF4D392E),
        lightBgGradient = listOf(Color(0xFFF7EEF0), Color(0xFFF4E8EC), Color(0xFFF7F1EA)),
        lightOrbA = Color(0xFFE5C2CB),
        lightOrbB = Color(0xFFE8D3C2),
        primaryDark = Color(0xFFD9A3B0),
        primaryContainerDark = Color(0xFF4E2D36),
        onPrimaryContainerDark = Color(0xFFF6E2E7),
        secondaryDark = Color(0xFFCFB3A5),
        secondaryContainerDark = Color(0xFF46362E),
        onSecondaryContainerDark = Color(0xFFF2E6DF),
        darkBgGradient = listOf(Color(0xFF1C1418), Color(0xFF281D22), Color(0xFF261F1E)),
        darkOrbA = Color(0xFF593540),
        darkOrbB = Color(0xFF523E35),
        darkGlassBase = Color(0xFF281D22),
        swatchA = Color(0xFFB87D8A),
        swatchB = Color(0xFFEDD2D9),
    )

    val LAVENDER_MIST = MorandiThemeSpec(
        preset = MorandiThemePreset.LAVENDER_MIST,
        primaryLight = Color(0xFF8175A1),
        primaryContainerLight = Color(0xFFE7E2F3),
        onPrimaryContainerLight = Color(0xFF382F52),
        secondaryLight = Color(0xFF9C829B),
        secondaryContainerLight = Color(0xFFEEE4EE),
        onSecondaryContainerLight = Color(0xFF473346),
        lightBgGradient = listOf(Color(0xFFF1EEF8), Color(0xFFEBE6F4), Color(0xFFF6EFF4)),
        lightOrbA = Color(0xFFCEC5E4),
        lightOrbB = Color(0xFFDFC7DA),
        primaryDark = Color(0xFFB3A7D4),
        primaryContainerDark = Color(0xFF352F4B),
        onPrimaryContainerDark = Color(0xFFEBE6F7),
        secondaryDark = Color(0xFFC6AEC5),
        secondaryContainerDark = Color(0xFF433343),
        onSecondaryContainerDark = Color(0xFFF1E7F0),
        darkBgGradient = listOf(Color(0xFF151320), Color(0xFF201C2E), Color(0xFF241D2A)),
        darkOrbA = Color(0xFF3F365E),
        darkOrbB = Color(0xFF4F384E),
        darkGlassBase = Color(0xFF211D30),
        swatchA = Color(0xFF8B7FA8),
        swatchB = Color(0xFFDBD4EC),
    )

    val OAT_MILK = MorandiThemeSpec(
        preset = MorandiThemePreset.OAT_MILK,
        primaryLight = Color(0xFF9A7D65),
        primaryContainerLight = Color(0xFFEFE5DC),
        onPrimaryContainerLight = Color(0xFF4A3727),
        secondaryLight = Color(0xFF8A917D),
        secondaryContainerLight = Color(0xFFE8ECE2),
        onSecondaryContainerLight = Color(0xFF3A4031),
        lightBgGradient = listOf(Color(0xFFF7F2EC), Color(0xFFF2EAE0), Color(0xFFF6F4EE)),
        lightOrbA = Color(0xFFE0CEBC),
        lightOrbB = Color(0xFFD5D9C8),
        primaryDark = Color(0xFFCBB19A),
        primaryContainerDark = Color(0xFF443529),
        onPrimaryContainerDark = Color(0xFFF3EAE1),
        secondaryDark = Color(0xFFB3BAA6),
        secondaryContainerDark = Color(0xFF373D2F),
        onSecondaryContainerDark = Color(0xFFECEFE6),
        darkBgGradient = listOf(Color(0xFF1A1613), Color(0xFF25201B), Color(0xFF21201C)),
        darkOrbA = Color(0xFF524031),
        darkOrbB = Color(0xFF3E4535),
        darkGlassBase = Color(0xFF26201B),
        swatchA = Color(0xFF9E826C),
        swatchB = Color(0xFFE9DDD1),
    )

    val SEA_SALT = MorandiThemeSpec(
        preset = MorandiThemePreset.SEA_SALT,
        primaryLight = Color(0xFF5B8C94),
        primaryContainerLight = Color(0xFFD9ECEF),
        onPrimaryContainerLight = Color(0xFF204248),
        secondaryLight = Color(0xFF7B94A6),
        secondaryContainerLight = Color(0xFFE0EAF1),
        onSecondaryContainerLight = Color(0xFF2C3F4D),
        lightBgGradient = listOf(Color(0xFFECF4F5), Color(0xFFE5EFF1), Color(0xFFF2F3F0)),
        lightOrbA = Color(0xFFB7D7DC),
        lightOrbB = Color(0xFFC8D7E4),
        primaryDark = Color(0xFF8CC0C8),
        primaryContainerDark = Color(0xFF224046),
        onPrimaryContainerDark = Color(0xFFDCEFF2),
        secondaryDark = Color(0xFFA2BDD0),
        secondaryContainerDark = Color(0xFF2A3E4C),
        onSecondaryContainerDark = Color(0xFFE2EDF4),
        darkBgGradient = listOf(Color(0xFF10191C), Color(0xFF172429), Color(0xFF1A2229)),
        darkOrbA = Color(0xFF284B52),
        darkOrbB = Color(0xFF304354),
        darkGlassBase = Color(0xFF18252A),
        swatchA = Color(0xFF62929A),
        swatchB = Color(0xFFCAE2E6),
    )

    fun of(preset: MorandiThemePreset): MorandiThemeSpec = when (preset) {
        MorandiThemePreset.MIST_BLUE -> MIST_BLUE
        MorandiThemePreset.SAGE_GREEN -> SAGE_GREEN
        MorandiThemePreset.BLUSH_ROSE -> BLUSH_ROSE
        MorandiThemePreset.LAVENDER_MIST -> LAVENDER_MIST
        MorandiThemePreset.OAT_MILK -> OAT_MILK
        MorandiThemePreset.SEA_SALT -> SEA_SALT
    }
}

val LightOnSurface = Color(0xFF252D38)
val LightOnSurfaceVariant = Color(0xFF636E7B)
val DarkOnSurface = Color(0xFFECEFF4)
val DarkOnSurfaceVariant = Color(0xFFA0AABB)
