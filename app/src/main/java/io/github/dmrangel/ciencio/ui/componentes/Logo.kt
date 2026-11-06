package io.github.dmrangel.ciencio.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dmrangel.ciencio.ui.tema.Cores
import io.github.dmrangel.ciencio.ui.tema.SpaceGrotesk

/**
 * O símbolo do ciênc.io: um "c" aberto em direção a uma lua.
 * Mesma geometria do logo do site e do app iOS, numa grade de 32 × 32.
 */
@Composable
fun LogoSimbolo(tamanho: Dp = 32.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(tamanho)) {
        val u = size.width / 32f
        // Arco de 280°, com a abertura virada para a lua (canto superior direito).
        drawArc(
            color = Cores.Verde,
            startAngle = -5f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(7f * u, 11f * u),
            size = Size(14f * u, 14f * u),
            style = Stroke(width = 3f * u, cap = StrokeCap.Round),
        )
        drawCircle(color = Cores.Verde, radius = 2.5f * u, center = Offset(21.78f * u, 10.22f * u))
    }
}

/** Marca completa: símbolo num quadrado arredondado + nome "ciênc.io" em Space Grotesk. */
@Composable
fun LogoMarca(modifier: Modifier = Modifier, tamanhoSimbolo: Dp = 36.dp) {
    Row(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "ciênc.io"
            heading()
        },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.background(Cores.Superficie, RoundedCornerShape(tamanhoSimbolo / 4))) {
            LogoSimbolo(tamanhoSimbolo)
        }
        Text(
            "ciênc.io",
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = (-0.5).sp,
            color = Cores.Texto,
        )
    }
}
