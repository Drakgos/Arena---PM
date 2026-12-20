package pt.ipt.tpsi.quizarena.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ArenaBg = Color(0xFF0F1226)
val ArenaSurface = Color(0xFF1A1E3A)
val ArenaSurface2 = Color(0xFF252A4D)
val ArenaAccent = Color(0xFF7C5CFF)
val ArenaYellow = Color(0xFFFFD166)
val ArenaGreen = Color(0xFF06D6A0)
val ArenaRed = Color(0xFFEF476F)
val ArenaCyan = Color(0xFF4CC9F0)
val Gold = Color(0xFFFFC94D)
val Silver = Color(0xFFC9D1E0)
val Bronze = Color(0xFFD08C5B)

/** Cores dos cartões de resposta (estilo quiz). */
val OptionColors = listOf(ArenaRed, ArenaCyan, ArenaYellow, ArenaGreen, ArenaAccent, Color(0xFFFF9F1C))

private val scheme = darkColorScheme(
    primary = ArenaAccent,
    onPrimary = Color.White,
    secondary = ArenaYellow,
    onSecondary = Color.Black,
    tertiary = ArenaGreen,
    background = ArenaBg,
    onBackground = Color.White,
    surface = ArenaSurface,
    onSurface = Color.White,
    surfaceVariant = ArenaSurface2,
    onSurfaceVariant = Color(0xFFB8BEDC),
    error = ArenaRed,
)

private val typography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Black, fontSize = 52.sp, letterSpacing = 6.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp),
)

@Composable
fun QuizArenaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
