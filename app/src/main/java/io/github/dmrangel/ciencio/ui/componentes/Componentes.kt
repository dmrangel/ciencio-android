package io.github.dmrangel.ciencio.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.ui.tema.Cores
import io.github.dmrangel.ciencio.ui.tema.EstiloRotulo
import io.github.dmrangel.ciencio.ui.tema.SpaceGrotesk
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Botão-pílula para escolher uma área (ou "Todas"). */
@Composable
fun ChipArea(titulo: String, icone: ImageVector?, selecionado: Boolean, aoClicar: () -> Unit) {
    FilterChip(
        selected = selecionado,
        onClick = aoClicar,
        label = { Text(titulo) },
        leadingIcon = if (icone != null) {
            { Icon(icone, contentDescription = null, Modifier.size(18.dp)) }
        } else {
            null
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Cores.Superficie,
            labelColor = Cores.Texto,
            iconColor = Cores.Texto,
            selectedContainerColor = Cores.VerdeSuave,
            selectedLabelColor = Cores.Verde,
            selectedLeadingIconColor = Cores.Verde,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selecionado,
            borderColor = Cores.Borda,
            selectedBorderColor = Cores.Verde.copy(alpha = 0.5f),
        ),
    )
}

/** Fundo cinza com o ícone da área, usado quando não há imagem (ou enquanto carrega). */
@Composable
fun MarcadorImagem(icone: ImageVector, modifier: Modifier = Modifier, tamanhoIcone: Dp = 28.dp) {
    Box(modifier.background(Cores.Superficie2), contentAlignment = Alignment.Center) {
        Icon(icone, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(tamanhoIcone))
    }
}

/**
 * Imagem de uma URL ou de um arquivo local, cortada para preencher o espaço.
 * O marcador fica por baixo e aparece enquanto a imagem carrega ou se ela falhar.
 * O Coil já guarda as imagens em cache (memória e disco), então rolar as listas não baixa de novo.
 */
@Composable
fun Imagem(
    origem: String?,
    modifier: Modifier = Modifier,
    icone: ImageVector = Icons.Outlined.Image,
    descricao: String? = null,
    tamanhoIcone: Dp = 28.dp,
    /** Usada se [origem] falhar ao carregar (ex.: a miniatura no lugar da imagem grande). */
    reserva: String? = null,
) {
    var falhou by remember(origem) { mutableStateOf(false) }
    val atual = if (falhou && reserva != null) reserva else origem
    Box(modifier) {
        MarcadorImagem(icone, Modifier.fillMaxSize(), tamanhoIcone)
        if (atual != null) {
            AsyncImage(
                model = if (atual.startsWith("/")) File(atual) else atual,
                contentDescription = descricao,
                contentScale = ContentScale.Crop,
                onError = { falhou = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private val formatoDataCurta = SimpleDateFormat("d MMM", Locale("pt", "BR"))

/** Linha de lista para uma curiosidade (miniatura + área + título + resumo). */
@Composable
fun LinhaCuriosidade(
    titulo: String,
    texto: String,
    area: Area,
    modifier: Modifier = Modifier,
    imagem: String? = null,
    criadaEm: Long? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .cartao()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Imagem(
            origem = imagem,
            icone = area.icone,
            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(area.nome.uppercase(), style = EstiloRotulo, color = Cores.TextoApoio)
                Spacer(Modifier.weight(1f))
                if (criadaEm != null) {
                    Text(formatoDataCurta.format(Date(criadaEm)), style = MaterialTheme.typography.labelMedium, color = Cores.TextoApoio)
                }
            }
            Text(titulo, fontFamily = SpaceGrotesk, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
            Text(
                texto,
                style = MaterialTheme.typography.bodyMedium,
                color = Cores.TextoApoio,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Cartão escuro com borda, igual ao do app iOS. */
fun Modifier.cartao(raio: Dp = 16.dp): Modifier = this
    .clip(RoundedCornerShape(raio))
    .background(Cores.Superficie)
    .border(1.dp, Cores.Superficie2, RoundedCornerShape(raio))

/** Aviso de que o conteúdo fica só no aparelho. */
@Composable
fun AvisoLocal(texto: String = "Salvo só neste aparelho. Sem conta, sem nuvem.", modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = Cores.TextoApoio)
    }
}
