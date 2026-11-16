package io.github.dmrangel.ciencio.ui.telas

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.dmrangel.ciencio.dados.Preferencias
import io.github.dmrangel.ciencio.dados.modelos.ConteudoDetalhe
import io.github.dmrangel.ciencio.dados.rede.Http
import io.github.dmrangel.ciencio.traducao.Tradutor
import io.github.dmrangel.ciencio.ui.componentes.Imagem
import io.github.dmrangel.ciencio.ui.componentes.cartao
import io.github.dmrangel.ciencio.ui.tema.Cores
import io.github.dmrangel.ciencio.ui.tema.EstiloRotulo

private enum class EstadoTraducao { NENHUMA, TRADUZINDO, TRADUZIDO, FALHOU }

/**
 * Tela de detalhe usada por todo tipo de conteúdo.
 * Quando o conteúdo está em inglês, traduz título e texto no próprio aparelho (ML Kit).
 */
@Composable
fun DetalheTela(conteudo: ConteudoDetalhe, voltar: () -> Unit) {
    val contexto = LocalContext.current
    val abrirLink = LocalUriHandler.current

    var titulo by remember(conteudo) { mutableStateOf(conteudo.titulo) }
    var texto by remember(conteudo) { mutableStateOf(conteudo.texto) }
    var estado by remember(conteudo) { mutableStateOf(EstadoTraducao.NENHUMA) }

    LaunchedEffect(conteudo) {
        if (!conteudo.emIngles) return@LaunchedEffect
        if (!Preferencias.deveTraduzir(contexto)) {
            // Tradução desligada nos Ajustes: mostra o original com o aviso.
            estado = EstadoTraducao.FALHOU
            return@LaunchedEffect
        }
        estado = EstadoTraducao.TRADUZINDO
        estado = try {
            val traduzidos = Tradutor.traduzir(conteudo.titulo, conteudo.texto)
            titulo = traduzidos[0]
            texto = traduzidos[1]
            EstadoTraducao.TRADUZIDO
        } catch (e: Exception) {
            EstadoTraducao.FALHOU
        }
    }

    fun compartilhar() {
        val mensagem = listOfNotNull(conteudo.titulo, conteudo.link ?: conteudo.texto.takeIf { it.isNotBlank() }).joinToString("\n\n")
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, mensagem)
        contexto.startActivity(Intent.createChooser(intent, null))
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(340.dp)) {
            Imagem(
                origem = conteudo.imagem ?: conteudo.miniatura,
                reserva = conteudo.miniatura,
                icone = conteudo.area?.icone ?: Icons.Outlined.AutoAwesome,
                tamanhoIcone = 64.dp,
                descricao = conteudo.titulo,
                modifier = Modifier.fillMaxSize(),
            )
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp)) {
                BotaoRedondo(Icons.AutoMirrored.Outlined.ArrowBack, "Voltar", voltar)
                Spacer(Modifier.weight(1f))
                BotaoRedondo(Icons.Outlined.Share, "Compartilhar", ::compartilhar)
            }
        }

        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                conteudo.area?.let { area ->
                    Row(
                        Modifier.background(Cores.VerdeSuave, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(area.icone, contentDescription = null, tint = Cores.Verde, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(area.nome, style = MaterialTheme.typography.labelLarge, color = Cores.Verde)
                    }
                }
                conteudo.rotulo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cores.TextoApoio) }
            }

            Text(titulo, style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)

            if (texto.isNotBlank()) {
                Text(texto, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoBase)
            }

            when (estado) {
                EstadoTraducao.TRADUZINDO -> Aviso(Icons.Outlined.Translate, "Traduzindo do inglês…")
                EstadoTraducao.TRADUZIDO -> Aviso(Icons.Outlined.Translate, "Traduzido automaticamente do inglês")
                EstadoTraducao.FALHOU -> Aviso(Icons.Outlined.Language, "Texto original em inglês")
                EstadoTraducao.NENHUMA -> conteudo.avisoIdioma?.let { Aviso(Icons.Outlined.Translate, it) }
            }

            conteudo.credito?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cores.TextoApoio) }

            if (conteudo.fonte != null || conteudo.link != null) {
                Row(
                    Modifier.fillMaxWidth().cartao(14.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("FONTE", style = EstiloRotulo, color = Cores.TextoApoio)
                        Text(conteudo.fonte ?: "Link externo", style = MaterialTheme.typography.bodyMedium, color = Cores.Texto)
                    }
                    // Só abre endereços https: os links vêm de APIs externas.
                    Http.httpsOuNulo(conteudo.link)?.let { link ->
                        TextButton(onClick = { runCatching { abrirLink.openUri(link) } }) {
                            Text("Ver original", color = Cores.Verde)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotaoRedondo(icone: ImageVector, descricao: String, aoClicar: () -> Unit) {
    IconButton(onClick = aoClicar, modifier = Modifier.background(Color(0xB316181C), CircleShape)) {
        Icon(icone, contentDescription = descricao, tint = Cores.Texto)
    }
}

@Composable
private fun Aviso(icone: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icone, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = Cores.TextoApoio)
    }
}
