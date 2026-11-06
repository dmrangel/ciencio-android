package io.github.dmrangel.ciencio.ui.tema

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.dmrangel.ciencio.R

/** Cores do app: paleta do tema escuro do design system do Modrinth (igual ao app iOS e ao site). */
object Cores {
    val Fundo = Color(0xFF16181C)
    val Superficie = Color(0xFF27292E)
    val Superficie2 = Color(0xFF34363C)
    val Borda = Color(0xFF42444A)
    val Texto = Color(0xFFFFFFFF)
    val TextoBase = Color(0xFFB0BAC5)
    val TextoApoio = Color(0xFF96A2B0)
    val Verde = Color(0xFF1BD96A)
    /** Verde translúcido para itens selecionados e etiquetas. */
    val VerdeSuave = Color(0x401BD96A)
}

/** Fonte da marca e dos títulos (Space Grotesk Bold, licença OFL). */
val SpaceGrotesk = FontFamily(Font(R.font.space_grotesk_bold, FontWeight.Bold))

private val esquemaEscuro = darkColorScheme(
    primary = Cores.Verde,
    onPrimary = Color.Black,
    secondaryContainer = Cores.VerdeSuave,
    onSecondaryContainer = Cores.Verde,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
    surface = Cores.Fundo,
    onSurface = Cores.Texto,
    surfaceVariant = Cores.Superficie,
    onSurfaceVariant = Cores.TextoApoio,
    surfaceContainer = Cores.Fundo,
    surfaceContainerHigh = Cores.Superficie,
    surfaceContainerHighest = Cores.Superficie2,
    outline = Cores.Borda,
    outlineVariant = Cores.Superficie2,
)

private val tipografia = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold),
    )
}

/** Estilo dos rótulos pequenos em maiúsculas (ex.: "BIOLOGIA"). */
val EstiloRotulo = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)

@Composable
fun TemaCiencio(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquemaEscuro, typography = tipografia, content = conteudo)
}
