package com.volgatrail.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.volgatrail.app.R

enum class AppearanceMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    fun label(english: Boolean): String = when (this) {
        SYSTEM -> if (english) "System" else "Системная"
        LIGHT -> if (english) "Light" else "Светлая"
        DARK -> if (english) "Dark" else "Тёмная"
    }

    companion object {
        fun fromId(value: String?): AppearanceMode =
            entries.firstOrNull { it.id == value } ?: SYSTEM
    }
}

enum class VolgaTrailThemeId(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val taglineRu: String,
    val taglineEn: String,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme
) {
    WHITE_NIGHTS(
        id = "white_nights",
        nameRu = "Белые ночи",
        nameEn = "White Nights",
        taglineRu = "Сумеречный синий Невы и бледный закат",
        taglineEn = "Twilight Neva blue and soft rose dusk",
        lightColors = lightColorScheme(
            primary = Color(0xFF3B4D7A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD8E1F8),
            onPrimaryContainer = Color(0xFF0F1B3A),
            secondary = Color(0xFF7D5566),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF4DCE5),
            onSecondaryContainer = Color(0xFF2D151F),
            tertiary = Color(0xFF446778),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCFE6F0),
            onTertiaryContainer = Color(0xFF0E2530),
            background = Color(0xFFF7F7FA),
            onBackground = Color(0xFF161924),
            surface = Color(0xFFF7F7FA),
            onSurface = Color(0xFF161924),
            surfaceVariant = Color(0xFFE3E5EE),
            onSurfaceVariant = Color(0xFF464B5B),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF1F2F7),
            surfaceContainer = Color(0xFFECEEF4),
            surfaceContainerHigh = Color(0xFFE5E8F0),
            surfaceContainerHighest = Color(0xFFDFE2EB),
            outline = Color(0xFF737888),
            outlineVariant = Color(0xFFC7CBD8),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFB3C3EC),
            onPrimary = Color(0xFF1C2B54),
            primaryContainer = Color(0xFF2E3F6B),
            onPrimaryContainer = Color(0xFFD8E1F8),
            secondary = Color(0xFFE1B8C9),
            onSecondary = Color(0xFF442533),
            secondaryContainer = Color(0xFF5D3A49),
            onSecondaryContainer = Color(0xFFF4DCE5),
            tertiary = Color(0xFFA2C9DA),
            onTertiary = Color(0xFF153442),
            tertiaryContainer = Color(0xFF2A4B5C),
            onTertiaryContainer = Color(0xFFCFE6F0),
            background = Color(0xFF101219),
            onBackground = Color(0xFFE3E5EE),
            surface = Color(0xFF101219),
            onSurface = Color(0xFFE3E5EE),
            surfaceVariant = Color(0xFF262A38),
            onSurfaceVariant = Color(0xFFB5BACB),
            surfaceContainerLowest = Color(0xFF0B0D12),
            surfaceContainerLow = Color(0xFF161923),
            surfaceContainer = Color(0xFF1B1E2A),
            surfaceContainerHigh = Color(0xFF232735),
            surfaceContainerHighest = Color(0xFF2D3243),
            outline = Color(0xFF6F7588),
            outlineVariant = Color(0xFF373D4F),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    KREMLIN_RUBY(
        id = "kremlin_ruby",
        nameRu = "Кремлёвский рубин",
        nameEn = "Kremlin Ruby",
        taglineRu = "Глубокий кармин и тёплый камень",
        taglineEn = "Deep carmine brick and warm limestone",
        lightColors = lightColorScheme(
            primary = Color(0xFF8C2430),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFAD8DB),
            onPrimaryContainer = Color(0xFF38070D),
            secondary = Color(0xFF6D5849),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF2DFD2),
            onSecondaryContainer = Color(0xFF26170C),
            tertiary = Color(0xFF3E5A68),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCDE2EB),
            onTertiaryContainer = Color(0xFF0D222D),
            background = Color(0xFFFAF7F6),
            onBackground = Color(0xFF201819),
            surface = Color(0xFFFAF7F6),
            onSurface = Color(0xFF201819),
            surfaceVariant = Color(0xFFECE2E2),
            onSurfaceVariant = Color(0xFF554546),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5EFEF),
            surfaceContainer = Color(0xFFEEE8E8),
            surfaceContainerHigh = Color(0xFFE8E1E1),
            surfaceContainerHighest = Color(0xFFE1D9D9),
            outline = Color(0xFF837172),
            outlineVariant = Color(0xFFD2C4C4),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFF4A8B0),
            onPrimary = Color(0xFF520E17),
            primaryContainer = Color(0xFF701924),
            onPrimaryContainer = Color(0xFFFAD8DB),
            secondary = Color(0xFFDCC1B0),
            onSecondary = Color(0xFF3C2A1E),
            secondaryContainer = Color(0xFF543F31),
            onSecondaryContainer = Color(0xFFF2DFD2),
            tertiary = Color(0xFFA2C4D4),
            onTertiary = Color(0xFF152E3A),
            tertiaryContainer = Color(0xFF284654),
            onTertiaryContainer = Color(0xFFCDE2EB),
            background = Color(0xFF161112),
            onBackground = Color(0xFFECE2E2),
            surface = Color(0xFF161112),
            onSurface = Color(0xFFECE2E2),
            surfaceVariant = Color(0xFF332829),
            onSurfaceVariant = Color(0xFFC8B8B9),
            surfaceContainerLowest = Color(0xFF100C0D),
            surfaceContainerLow = Color(0xFF1E1718),
            surfaceContainer = Color(0xFF241C1D),
            surfaceContainerHigh = Color(0xFF2D2425),
            surfaceContainerHighest = Color(0xFF382E2F),
            outline = Color(0xFF857374),
            outlineVariant = Color(0xFF46393A),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    BAIKAL_ICE(
        id = "baikal_ice",
        nameRu = "Байкальский лёд",
        nameEn = "Baikal Ice",
        taglineRu = "Ледниковая лазурь и морозный сланец",
        taglineEn = "Glacier cerulean and frost slate",
        lightColors = lightColorScheme(
            primary = Color(0xFF0E5A7B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC5E8FA),
            onPrimaryContainer = Color(0xFF032A3C),
            secondary = Color(0xFF476475),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD2E5F0),
            onSecondaryContainer = Color(0xFF102430),
            tertiary = Color(0xFF266F7A),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFC0ECF2),
            onTertiaryContainer = Color(0xFF052B31),
            background = Color(0xFFF5F9FC),
            onBackground = Color(0xFF121C22),
            surface = Color(0xFFF5F9FC),
            onSurface = Color(0xFF121C22),
            surfaceVariant = Color(0xFFDDE7EE),
            onSurfaceVariant = Color(0xFF3F505B),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEEF4F8),
            surfaceContainer = Color(0xFFE7EFF4),
            surfaceContainerHigh = Color(0xFFE0E9EF),
            surfaceContainerHighest = Color(0xFFD8E3EA),
            outline = Color(0xFF6E808C),
            outlineVariant = Color(0xFFC1CFD9),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF7FD0F2),
            onPrimary = Color(0xFF053348),
            primaryContainer = Color(0xFF0B4964),
            onPrimaryContainer = Color(0xFFC5E8FA),
            secondary = Color(0xFFAEC8D8),
            onSecondary = Color(0xFF1A3240),
            secondaryContainer = Color(0xFF2E4959),
            onSecondaryContainer = Color(0xFFD2E5F0),
            tertiary = Color(0xFF8CD5DE),
            onTertiary = Color(0xFF08353B),
            tertiaryContainer = Color(0xFF145058),
            onTertiaryContainer = Color(0xFFC0ECF2),
            background = Color(0xFF0C1419),
            onBackground = Color(0xFFE0EAF0),
            surface = Color(0xFF0C1419),
            onSurface = Color(0xFFE0EAF0),
            surfaceVariant = Color(0xFF202F39),
            onSurfaceVariant = Color(0xFFADBFCA),
            surfaceContainerLowest = Color(0xFF080E12),
            surfaceContainerLow = Color(0xFF121B22),
            surfaceContainer = Color(0xFF162129),
            surfaceContainerHigh = Color(0xFF1E2B34),
            surfaceContainerHighest = Color(0xFF273640),
            outline = Color(0xFF667B88),
            outlineVariant = Color(0xFF2E404C),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    SIBERIAN_TAIGA(
        id = "siberian_taiga",
        nameRu = "Сибирская тайга",
        nameEn = "Siberian Taiga",
        taglineRu = "Хвойный лес и северный мох",
        taglineEn = "Deep spruce and northern moss",
        lightColors = lightColorScheme(
            primary = Color(0xFF2B5B45),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCBE8D8),
            onPrimaryContainer = Color(0xFF0A2A1C),
            secondary = Color(0xFF6D5D42),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEEE0C8),
            onSecondaryContainer = Color(0xFF261E0F),
            tertiary = Color(0xFF42636E),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCFE4EC),
            onTertiaryContainer = Color(0xFF10242B),
            background = Color(0xFFF6F8F6),
            onBackground = Color(0xFF151E19),
            surface = Color(0xFFF6F8F6),
            onSurface = Color(0xFF151E19),
            surfaceVariant = Color(0xFFDFE7E1),
            onSurfaceVariant = Color(0xFF435149),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF0F4F1),
            surfaceContainer = Color(0xFFE9EFEA),
            surfaceContainerHigh = Color(0xFFE2E9E4),
            surfaceContainerHighest = Color(0xFFDBE3DD),
            outline = Color(0xFF708076),
            outlineVariant = Color(0xFFC3D0C7),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF93CBAE),
            onPrimary = Color(0xFF0E3826),
            primaryContainer = Color(0xFF1E4C37),
            onPrimaryContainer = Color(0xFFCBE8D8),
            secondary = Color(0xFFD5C19E),
            onSecondary = Color(0xFF392E19),
            secondaryContainer = Color(0xFF51432A),
            onSecondaryContainer = Color(0xFFEEE0C8),
            tertiary = Color(0xFFA2C4CF),
            onTertiary = Color(0xFF18313A),
            tertiaryContainer = Color(0xFF2B4954),
            onTertiaryContainer = Color(0xFFCFE4EC),
            background = Color(0xFF0E1511),
            onBackground = Color(0xFFE1E8E3),
            surface = Color(0xFF0E1511),
            onSurface = Color(0xFFE1E8E3),
            surfaceVariant = Color(0xFF243129),
            onSurfaceVariant = Color(0xFFB2C1B8),
            surfaceContainerLowest = Color(0xFF0A0F0C),
            surfaceContainerLow = Color(0xFF141D18),
            surfaceContainer = Color(0xFF18221D),
            surfaceContainerHigh = Color(0xFF202C25),
            surfaceContainerHighest = Color(0xFF2A3730),
            outline = Color(0xFF6B7D72),
            outlineVariant = Color(0xFF33433A),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    NORTHERN_AURORA(
        id = "northern_aurora",
        nameRu = "Северное сияние",
        nameEn = "Northern Aurora",
        taglineRu = "Бирюзовое свечение и полярный индиго",
        taglineEn = "Teal aurora glow and polar indigo",
        lightColors = lightColorScheme(
            primary = Color(0xFF0B6B6B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC2ECEB),
            onPrimaryContainer = Color(0xFF022B2B),
            secondary = Color(0xFF564A7A),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE2DDF5),
            onSecondaryContainer = Color(0xFF1B1236),
            tertiary = Color(0xFF2D5C7A),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCBE4F6),
            onTertiaryContainer = Color(0xFF092536),
            background = Color(0xFFF5F9F9),
            onBackground = Color(0xFF131D1E),
            surface = Color(0xFFF5F9F9),
            onSurface = Color(0xFF131D1E),
            surfaceVariant = Color(0xFFDDE8E8),
            onSurfaceVariant = Color(0xFF3F5152),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEDF4F4),
            surfaceContainer = Color(0xFFE7EFEF),
            surfaceContainerHigh = Color(0xFFE0E9E9),
            surfaceContainerHighest = Color(0xFFD8E3E3),
            outline = Color(0xFF6D8080),
            outlineVariant = Color(0xFFC0D0D0),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF7CD4D3),
            onPrimary = Color(0xFF033737),
            primaryContainer = Color(0xFF0A4F4F),
            onPrimaryContainer = Color(0xFFC2ECEB),
            secondary = Color(0xFFC4B8EB),
            onSecondary = Color(0xFF281F4A),
            secondaryContainer = Color(0xFF3E3461),
            onSecondaryContainer = Color(0xFFE2DDF5),
            tertiary = Color(0xFF9AC5E2),
            onTertiary = Color(0xFF0E3046),
            tertiaryContainer = Color(0xFF1F4761),
            onTertiaryContainer = Color(0xFFCBE4F6),
            background = Color(0xFF0C1416),
            onBackground = Color(0xFFE0E9EB),
            surface = Color(0xFF0C1416),
            onSurface = Color(0xFFE0E9EB),
            surfaceVariant = Color(0xFF203033),
            onSurfaceVariant = Color(0xFFADC0C2),
            surfaceContainerLowest = Color(0xFF080E10),
            surfaceContainerLow = Color(0xFF121C1E),
            surfaceContainer = Color(0xFF162224),
            surfaceContainerHigh = Color(0xFF1E2C2E),
            surfaceContainerHighest = Color(0xFF273739),
            outline = Color(0xFF667C7E),
            outlineVariant = Color(0xFF2F4244),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    GOLDEN_RING(
        id = "golden_ring",
        nameRu = "Золотое кольцо",
        nameEn = "Golden Ring",
        taglineRu = "Охра куполов и тёплая терракота",
        taglineEn = "Dome ochre and warm terracotta",
        lightColors = lightColorScheme(
            primary = Color(0xFF875812),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF9E0B4),
            onPrimaryContainer = Color(0xFF2D1B00),
            secondary = Color(0xFF7D4838),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF7D8CE),
            onSecondaryContainer = Color(0xFF2E120A),
            tertiary = Color(0xFF3F5F6B),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCDE2EB),
            onTertiaryContainer = Color(0xFF10242C),
            background = Color(0xFFFAF8F4),
            onBackground = Color(0xFF1E1A14),
            surface = Color(0xFFFAF8F4),
            onSurface = Color(0xFF1E1A14),
            surfaceVariant = Color(0xFFECE5DA),
            onSurfaceVariant = Color(0xFF544B3F),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5F1EB),
            surfaceContainer = Color(0xFFEEE9E1),
            surfaceContainerHigh = Color(0xFFE8E2D9),
            surfaceContainerHighest = Color(0xFFE1DBD0),
            outline = Color(0xFF817667),
            outlineVariant = Color(0xFFD3C9BA),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFE8BD74),
            onPrimary = Color(0xFF462C00),
            primaryContainer = Color(0xFF664206),
            onPrimaryContainer = Color(0xFFF9E0B4),
            secondary = Color(0xFFE6B4A4),
            onSecondary = Color(0xFF461F13),
            secondaryContainer = Color(0xFF613426),
            onSecondaryContainer = Color(0xFFF7D8CE),
            tertiary = Color(0xFFA2C2CF),
            onTertiary = Color(0xFF16313C),
            tertiaryContainer = Color(0xFF2B4954),
            onTertiaryContainer = Color(0xFFCDE2EB),
            background = Color(0xFF16120D),
            onBackground = Color(0xFFECE5DB),
            surface = Color(0xFF16120D),
            onSurface = Color(0xFFECE5DB),
            surfaceVariant = Color(0xFF332C23),
            onSurfaceVariant = Color(0xFFC9BCA9),
            surfaceContainerLowest = Color(0xFF100D09),
            surfaceContainerLow = Color(0xFF1D1812),
            surfaceContainer = Color(0xFF231D16),
            surfaceContainerHigh = Color(0xFF2C251C),
            surfaceContainerHighest = Color(0xFF372F25),
            outline = Color(0xFF847868),
            outlineVariant = Color(0xFF453C31),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    VOLGA_SUNSET(
        id = "volga_sunset",
        nameRu = "Закат над Волгой",
        nameEn = "Volga Sunset",
        taglineRu = "Тёплый янтарь, закат и речной синий",
        taglineEn = "Warm sunset amber and river blue",
        lightColors = lightColorScheme(
            primary = Color(0xFF9A521B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE0C8),
            onPrimaryContainer = Color(0xFF331500),
            secondary = Color(0xFF1A4E6E),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCEE7F8),
            onSecondaryContainer = Color(0xFF06273B),
            tertiary = Color(0xFF6D5A47),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFEDE0D1),
            onTertiaryContainer = Color(0xFF251A0E),
            background = Color(0xFFFAF7F4),
            onBackground = Color(0xFF1F1A16),
            surface = Color(0xFFFAF7F4),
            onSurface = Color(0xFF1F1A16),
            surfaceVariant = Color(0xFFECE4DC),
            onSurfaceVariant = Color(0xFF534940),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5F0EB),
            surfaceContainer = Color(0xFFEEE8E2),
            surfaceContainerHigh = Color(0xFFE8E1DA),
            surfaceContainerHighest = Color(0xFFE0D9D1),
            outline = Color(0xFF807468),
            outlineVariant = Color(0xFFD2C7BC),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFF0BA88),
            onPrimary = Color(0xFF4A2506),
            primaryContainer = Color(0xFF6E380E),
            onPrimaryContainer = Color(0xFFFCE0C8),
            secondary = Color(0xFF8BC8EA),
            onSecondary = Color(0xFF083249),
            secondaryContainer = Color(0xFF124562),
            onSecondaryContainer = Color(0xFFCEE7F8),
            tertiary = Color(0xFFD6C2AE),
            onTertiary = Color(0xFF392B1B),
            tertiaryContainer = Color(0xFF51402D),
            onTertiaryContainer = Color(0xFFEDE0D1),
            background = Color(0xFF16120F),
            onBackground = Color(0xFFEDE5DF),
            surface = Color(0xFF16120F),
            onSurface = Color(0xFFEDE5DF),
            surfaceVariant = Color(0xFF332B25),
            onSurfaceVariant = Color(0xFFC8BBAE),
            surfaceContainerLowest = Color(0xFF100C0A),
            surfaceContainerLow = Color(0xFF1D1814),
            surfaceContainer = Color(0xFF231D18),
            surfaceContainerHigh = Color(0xFF2C241E),
            surfaceContainerHighest = Color(0xFF372E27),
            outline = Color(0xFF837669),
            outlineVariant = Color(0xFF443B33),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    CAUCASUS_MOUNTAINS(
        id = "caucasus_mountains",
        nameRu = "Кавказские горы",
        nameEn = "Caucasus Mountains",
        taglineRu = "Горный сланец, альпийский шалфей и камень",
        taglineEn = "Alpine slate, steppe sage, and stone",
        lightColors = lightColorScheme(
            primary = Color(0xFF47644D),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD2E7D5),
            onPrimaryContainer = Color(0xFF102415),
            secondary = Color(0xFF64556E),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE8DFF0),
            onSecondaryContainer = Color(0xFF201528),
            tertiary = Color(0xFF805D3D),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF2E0CE),
            onTertiaryContainer = Color(0xFF2B1A09),
            background = Color(0xFFF7F8F5),
            onBackground = Color(0xFF171D18),
            surface = Color(0xFFF7F8F5),
            onSurface = Color(0xFF171D18),
            surfaceVariant = Color(0xFFE2E6E0),
            onSurfaceVariant = Color(0xFF465047),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF1F3EE),
            surfaceContainer = Color(0xFFEBEEE8),
            surfaceContainerHigh = Color(0xFFE4E8E1),
            surfaceContainerHighest = Color(0xFFDDE2DA),
            outline = Color(0xFF727C73),
            outlineVariant = Color(0xFFC6CEC7),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFFA6C9AD),
            onPrimary = Color(0xFF193520),
            primaryContainer = Color(0xFF304D36),
            onPrimaryContainer = Color(0xFFD2E7D5),
            secondary = Color(0xFFCBB9DA),
            onSecondary = Color(0xFF31243B),
            secondaryContainer = Color(0xFF483A52),
            onSecondaryContainer = Color(0xFFE8DFF0),
            tertiary = Color(0xFFDEBFA1),
            onTertiary = Color(0xFF3D2814),
            tertiaryContainer = Color(0xFF5A3E24),
            onTertiaryContainer = Color(0xFFF2E0CE),
            background = Color(0xFF101511),
            onBackground = Color(0xFFE2E7E2),
            surface = Color(0xFF101511),
            onSurface = Color(0xFFE2E7E2),
            surfaceVariant = Color(0xFF263028),
            onSurfaceVariant = Color(0xFFB5C1B6),
            surfaceContainerLowest = Color(0xFF0B0F0C),
            surfaceContainerLow = Color(0xFF161D17),
            surfaceContainer = Color(0xFF1B231C),
            surfaceContainerHigh = Color(0xFF232C24),
            surfaceContainerHighest = Color(0xFF2D372E),
            outline = Color(0xFF6F7B70),
            outlineVariant = Color(0xFF374339),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    HERMITAGE_EMERALD(
        id = "hermitage_emerald",
        nameRu = "Изумруд Эрмитажа",
        nameEn = "Hermitage Emerald",
        taglineRu = "Глубокий малахит и музейная бронза",
        taglineEn = "Deep malachite emerald and museum bronze",
        lightColors = lightColorScheme(
            primary = Color(0xFF195E4B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC3EAD9),
            onPrimaryContainer = Color(0xFF04291E),
            secondary = Color(0xFF855436),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF6DDD0),
            onSecondaryContainer = Color(0xFF2F1708),
            tertiary = Color(0xFF3E5E66),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFCCE4EA),
            onTertiaryContainer = Color(0xFF0E2429),
            background = Color(0xFFF5F8F6),
            onBackground = Color(0xFF131D19),
            surface = Color(0xFFF5F8F6),
            onSurface = Color(0xFF131D19),
            surfaceVariant = Color(0xFFDCE7E2),
            onSurfaceVariant = Color(0xFF3E5049),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEEF3F0),
            surfaceContainer = Color(0xFFE7EEEA),
            surfaceContainerHigh = Color(0xFFE0E8E4),
            surfaceContainerHighest = Color(0xFFD8E2DD),
            outline = Color(0xFF6D7F78),
            outlineVariant = Color(0xFFC0CFC8),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF82D1B4),
            onPrimary = Color(0xFF063829),
            primaryContainer = Color(0xFF104F3C),
            onPrimaryContainer = Color(0xFFC3EAD9),
            secondary = Color(0xFFE8B89A),
            onSecondary = Color(0xFF472511),
            secondaryContainer = Color(0xFF623920),
            onSecondaryContainer = Color(0xFFF6DDD0),
            tertiary = Color(0xFF9EC3CC),
            onTertiary = Color(0xFF143138),
            tertiaryContainer = Color(0xFF284850),
            onTertiaryContainer = Color(0xFFCCE4EA),
            background = Color(0xFF0D1412),
            onBackground = Color(0xFFE0E8E4),
            surface = Color(0xFF0D1412),
            onSurface = Color(0xFFE0E8E4),
            surfaceVariant = Color(0xFF20302A),
            onSurfaceVariant = Color(0xFFAEBFB8),
            surfaceContainerLowest = Color(0xFF090F0D),
            surfaceContainerLow = Color(0xFF131C19),
            surfaceContainer = Color(0xFF17221E),
            surfaceContainerHigh = Color(0xFF1F2C27),
            surfaceContainerHighest = Color(0xFF283731),
            outline = Color(0xFF677C73),
            outlineVariant = Color(0xFF2F423B),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    ),
    ARCTIC_EXPEDITION(
        id = "arctic_expedition",
        nameRu = "Арктическая экспедиция",
        nameEn = "Arctic Expedition",
        taglineRu = "Холодный стальной синий и чистый снег",
        taglineEn = "Steel expedition blue and crisp snow",
        lightColors = lightColorScheme(
            primary = Color(0xFF1E4C6E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCDE3F5),
            onPrimaryContainer = Color(0xFF062135),
            secondary = Color(0xFF4F5D6B),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD9E3EC),
            onSecondaryContainer = Color(0xFF121E29),
            tertiary = Color(0xFF9E4E34),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFADBD0),
            onTertiaryContainer = Color(0xFF351206),
            background = Color(0xFFF6F8FA),
            onBackground = Color(0xFF141B22),
            surface = Color(0xFFF6F8FA),
            onSurface = Color(0xFF141B22),
            surfaceVariant = Color(0xFFE0E7EE),
            onSurfaceVariant = Color(0xFF434F5B),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF0F4F7),
            surfaceContainer = Color(0xFFE9EEF3),
            surfaceContainerHigh = Color(0xFFE2E8EE),
            surfaceContainerHighest = Color(0xFFDAE2E9),
            outline = Color(0xFF707E8B),
            outlineVariant = Color(0xFFC3CFD9),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B)
        ),
        darkColors = darkColorScheme(
            primary = Color(0xFF90C5EC),
            onPrimary = Color(0xFF09314E),
            primaryContainer = Color(0xFF164263),
            onPrimaryContainer = Color(0xFFCDE3F5),
            secondary = Color(0xFFB4C4D4),
            onSecondary = Color(0xFF21303E),
            secondaryContainer = Color(0xFF374654),
            onSecondaryContainer = Color(0xFFD9E3EC),
            tertiary = Color(0xFFF2B29A),
            onTertiary = Color(0xFF4D1E0D),
            tertiaryContainer = Color(0xFF6B321C),
            onTertiaryContainer = Color(0xFFFADBD0),
            background = Color(0xFF0D1318),
            onBackground = Color(0xFFE2E8EE),
            surface = Color(0xFF0D1318),
            onSurface = Color(0xFFE2E8EE),
            surfaceVariant = Color(0xFF232E38),
            onSurfaceVariant = Color(0xFFB0BECB),
            surfaceContainerLowest = Color(0xFF090E12),
            surfaceContainerLow = Color(0xFF131B22),
            surfaceContainer = Color(0xFF172029),
            surfaceContainerHigh = Color(0xFF1F2A33),
            surfaceContainerHighest = Color(0xFF293540),
            outline = Color(0xFF697987),
            outlineVariant = Color(0xFF32404D),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC)
        )
    );

    fun displayName(english: Boolean): String = if (english) nameEn else nameRu
    fun tagline(english: Boolean): String = if (english) taglineEn else taglineRu

    companion object {
        val DEFAULT: VolgaTrailThemeId = WHITE_NIGHTS

        fun isValidId(value: String?): Boolean =
            value != null && entries.any { it.id == value }

        fun fromId(value: String?): VolgaTrailThemeId =
            entries.firstOrNull { it.id == value } ?: DEFAULT
    }
}

val VolgaDisplayFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

val VolgaBodyFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val VolgaTrailTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = VolgaDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = VolgaDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = VolgaDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = VolgaDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = VolgaDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = VolgaBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

val VolgaTrailShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalReducedMotion = androidx.compose.runtime.compositionLocalOf { false }
val LocalEnhancedFocusOutlines = androidx.compose.runtime.compositionLocalOf { false }
val LocalExplicitStatusLabels = androidx.compose.runtime.compositionLocalOf { true }

fun applyHighContrastColorScheme(base: ColorScheme, isDark: Boolean): ColorScheme =
    if (isDark) {
        base.copy(
            background = Color(0xFF000000),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF000000),
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF1A1A1A),
            onSurfaceVariant = Color(0xFFEAEAEA),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0D0D0D),
            surfaceContainer = Color(0xFF141414),
            surfaceContainerHigh = Color(0xFF1E1E1E),
            surfaceContainerHighest = Color(0xFF282828),
            outline = Color(0xFFFFFFFF),
            outlineVariant = Color(0xFFCCCCCC)
        )
    } else {
        base.copy(
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF000000),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF000000),
            surfaceVariant = Color(0xFFE6E6E6),
            onSurfaceVariant = Color(0xFF1A1A1A),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5F5F5),
            surfaceContainer = Color(0xFFEEEEEE),
            surfaceContainerHigh = Color(0xFFE2E2E2),
            surfaceContainerHighest = Color(0xFFD6D6D6),
            outline = Color(0xFF000000),
            outlineVariant = Color(0xFF424242)
        )
    }

@Composable
fun VolgaTrailTheme(
    themeId: VolgaTrailThemeId,
    appearanceMode: AppearanceMode,
    accessibilitySettings: AccessibilitySettings = AccessibilitySettings(),
    effectiveReducedMotion: Boolean = accessibilitySettings.reducedMotion,
    content: @Composable () -> Unit
) {
    val useDark = when (appearanceMode) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }
    val baseScheme = if (useDark) themeId.darkColors else themeId.lightColors
    val colorScheme = if (accessibilitySettings.highContrast) {
        applyHighContrastColorScheme(baseScheme, useDark)
    } else {
        baseScheme
    }

    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    // Replace (do NOT multiply) system fontScale when an explicit in-app percentage is chosen.
    val resolvedDensity = if (accessibilitySettings.textScalePercent != null) {
        androidx.compose.ui.unit.Density(
            density = currentDensity.density,
            fontScale = accessibilitySettings.clampedPercent(accessibilitySettings.textScalePercent) / 100f
        )
    } else {
        currentDensity
    }

    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides resolvedDensity,
        LocalReducedMotion provides effectiveReducedMotion,
        LocalEnhancedFocusOutlines provides accessibilitySettings.enhancedFocusOutlines,
        LocalExplicitStatusLabels provides accessibilitySettings.explicitStatusLabels
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VolgaTrailTypography,
            shapes = VolgaTrailShapes,
            content = content
        )
    }
}
