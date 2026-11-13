package io.github.dmrangel.ciencio.ui.telas

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dmrangel.ciencio.dados.Catalogo
import io.github.dmrangel.ciencio.dados.Preferencias
import io.github.dmrangel.ciencio.dados.modelos.ImagemResolvida
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.ConteudoDetalhe
import io.github.dmrangel.ciencio.dados.modelos.Curiosidade
import io.github.dmrangel.ciencio.dados.rede.FotoDoDia
import io.github.dmrangel.ciencio.dados.rede.ImagensCuriosidades
import io.github.dmrangel.ciencio.dados.rede.NasaServico
import io.github.dmrangel.ciencio.traducao.Tradutor
import io.github.dmrangel.ciencio.ui.componentes.ChipArea
import io.github.dmrangel.ciencio.ui.componentes.Imagem
import io.github.dmrangel.ciencio.ui.componentes.LinhaCuriosidade
import io.github.dmrangel.ciencio.ui.componentes.LogoMarca
import io.github.dmrangel.ciencio.ui.componentes.cartao
import io.github.dmrangel.ciencio.ui.tema.Cores
import io.github.dmrangel.ciencio.ui.tema.EstiloRotulo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ptBR = Locale("pt", "BR")

class DescobrirViewModel(app: Application) : AndroidViewModel(app) {
    /** Catálogo na ordem do arquivo: a curiosidade do dia sai daqui, para ser a mesma o dia todo. */
    val catalogo: List<Curiosidade> = Catalogo.carregar(app)
    /** Mesmo catálogo embaralhado, para a lista variar a cada abertura. */
    val curiosidades: List<Curiosidade> = catalogo.shuffled()

    /** Imagem da curiosidade usada no destaque quando a NASA não responde. */
    var imagemDestaque by mutableStateOf<ImagemResolvida?>(null)
        private set

    var fotoDoDia by mutableStateOf<FotoDoDia?>(null)
        private set
    var tituloTraduzido by mutableStateOf<String?>(null)
        private set
    var textoTraduzido by mutableStateOf<String?>(null)
        private set
    /** Vira `true` depois da primeira tentativa (com sucesso ou não), para o detalhe não tentar de novo. */
    var traducaoTentada by mutableStateOf(false)
        private set
    var falhouNasa by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val foto = try {
                NasaServico.fotoDoDia()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (foto != null) {
                fotoDoDia = foto
                if (Preferencias.deveTraduzir(app)) traduzir(foto) else traducaoTentada = true
            } else {
                falhouNasa = true
                // Sem a foto da NASA, o destaque vira uma curiosidade do catálogo: busca a imagem dela.
                Catalogo.doDia(catalogo)?.let { imagemDestaque = ImagensCuriosidades.resolver(it) }
            }
        }
    }

    private suspend fun traduzir(foto: FotoDoDia) {
        try {
            val (titulo, texto) = Tradutor.traduzir(foto.title, foto.explanation)
            tituloTraduzido = titulo
            textoTraduzido = texto
        } catch (e: Exception) {
            // Sem modelo de tradução (sem internet, por exemplo): mostra o original.
        } finally {
            traducaoTentada = true
        }
    }

    /** Destaque do dia: a foto da NASA, ou uma curiosidade do catálogo se a NASA falhar. */
    fun destaque(): ConteudoDetalhe? {
        val rotulo = "Curiosidade do dia · " + LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM", ptBR))
        fotoDoDia?.let { foto ->
            val traduzido = tituloTraduzido != null
            return ConteudoDetalhe(
                titulo = tituloTraduzido ?: foto.title,
                texto = textoTraduzido ?: foto.explanation,
                area = Area.ESPACO,
                imagem = foto.imagemUrl,
                rotulo = rotulo,
                fonte = "NASA · Astronomy Picture of the Day",
                link = foto.paginaUrl,
                credito = foto.credito,
                // A tradução é tentada só uma vez, aqui. O detalhe apenas mostra o resultado.
                emIngles = !traducaoTentada,
                avisoIdioma = when {
                    !traducaoTentada -> null
                    traduzido -> "Traduzido automaticamente do inglês"
                    else -> "Texto original em inglês"
                },
            )
        }
        if (falhouNasa) {
            Catalogo.doDia(catalogo)?.let { return ConteudoDetalhe.de(it, imagemDestaque).copy(rotulo = rotulo) }
        }
        return null
    }
}

@Composable
fun DescobrirTela(abrirDetalhe: (ConteudoDetalhe) -> Unit, modelo: DescobrirViewModel = viewModel()) {
    val contexto = LocalContext.current
    var areaSelecionada by rememberSaveable { mutableStateOf<Area?>(null) }
    // Chave da área favorita já aplicada ao filtro ("" = Todas; null = ainda não lida).
    var favoritaAplicada by rememberSaveable { mutableStateOf<String?>(null) }

    // O filtro abre na área favorita dos Ajustes e muda na hora se ela mudar.
    // Girar a tela não desfaz um filtro escolhido à mão.
    LaunchedEffect(Unit) {
        Preferencias.areaFavorita(contexto).collect { favorita ->
            val chave = favorita?.chave.orEmpty()
            if (chave != favoritaAplicada) {
                areaSelecionada = favorita
                favoritaAplicada = chave
            }
        }
    }
    val filtradas = modelo.curiosidades.filter { areaSelecionada == null || it.area == areaSelecionada }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(
                Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LogoMarca()
                Text(
                    LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ptBR)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Cores.TextoApoio,
                )
            }
        }

        item {
            CartaoDestaque(modelo.destaque(), abrirDetalhe, Modifier.padding(horizontal = 16.dp))
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { ChipArea("Todas", null, areaSelecionada == null) { areaSelecionada = null } }
                items(Area.entries) { area ->
                    ChipArea(area.nome, area.icone, areaSelecionada == area) { areaSelecionada = area }
                }
            }
        }

        item {
            Text("MAIS CURIOSIDADES", style = EstiloRotulo, color = Cores.TextoApoio, modifier = Modifier.padding(horizontal = 16.dp))
        }

        items(filtradas, key = { it.id }) { curiosidade ->
            ItemCuriosidade(curiosidade, abrirDetalhe, Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun CartaoDestaque(destaque: ConteudoDetalhe?, abrirDetalhe: (ConteudoDetalhe) -> Unit, modifier: Modifier = Modifier) {
    if (destaque == null) {
        Box(
            modifier.fillMaxWidth().height(280.dp).cartao(20.dp).semantics { contentDescription = "Carregando curiosidade do dia" },
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator(color = Cores.Verde) }
        return
    }
    Column(modifier.fillMaxWidth().cartao(20.dp).clickable { abrirDetalhe(destaque) }) {
        Imagem(
            origem = destaque.imagem,
            icone = destaque.area?.icone ?: Icons.Outlined.AutoAwesome,
            tamanhoIcone = 56.dp,
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                ("Curiosidade do dia · " + (destaque.area?.nome ?: "")).uppercase(),
                style = EstiloRotulo,
                color = Cores.Verde,
            )
            Text(destaque.titulo, style = MaterialTheme.typography.headlineSmall, color = Cores.Texto)
        }
    }
}

/** Uma curiosidade do catálogo na lista: busca a imagem dela e leva para o detalhe com imagem e crédito. */
@Composable
private fun ItemCuriosidade(curiosidade: Curiosidade, abrirDetalhe: (ConteudoDetalhe) -> Unit, modifier: Modifier = Modifier) {
    var imagem by remember(curiosidade.id) { mutableStateOf(ImagensCuriosidades.emCache(curiosidade)) }
    LaunchedEffect(curiosidade.id) {
        if (imagem == null) imagem = ImagensCuriosidades.resolver(curiosidade)
    }
    LinhaCuriosidade(
        titulo = curiosidade.titulo,
        texto = curiosidade.texto,
        area = curiosidade.area,
        imagem = imagem?.miniatura,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { abrirDetalhe(ConteudoDetalhe.de(curiosidade, imagem)) },
    )
}
