package io.github.dmrangel.ciencio.ui.telas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dmrangel.ciencio.dados.modelos.ConteudoDetalhe
import io.github.dmrangel.ciencio.dados.modelos.FotoCientifica
import io.github.dmrangel.ciencio.dados.rede.INaturalistServico
import io.github.dmrangel.ciencio.dados.rede.NasaServico
import io.github.dmrangel.ciencio.ui.componentes.Imagem
import io.github.dmrangel.ciencio.ui.tema.Cores
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class FotosViewModel : ViewModel() {
    var fotos by mutableStateOf<List<FotoCientifica>>(emptyList())
        private set
    var carregando by mutableStateOf(false)
        private set
    var erro by mutableStateOf<String?>(null)
        private set

    init {
        carregar()
    }

    /**
     * Busca NASA e iNaturalist ao mesmo tempo e intercala os resultados.
     * Se uma das fontes falhar, mostra só a outra.
     */
    fun carregar() {
        if (carregando) return
        carregando = true
        viewModelScope.launch {
            val (deNasa, deINat) = coroutineScope {
                val nasa = async { runCatching { NasaServico.buscarImagens(NasaServico.termos.random()) }.getOrDefault(emptyList()) }
                val natureza = async { runCatching { INaturalistServico.buscarFotos((1..5).random()) }.getOrDefault(emptyList()) }
                nasa.await() to natureza.await()
            }
            if (deNasa.isEmpty() && deINat.isEmpty()) {
                erro = "Não foi possível carregar as fotos. Verifique a conexão e puxe para atualizar."
            } else {
                erro = null
                fotos = buildList {
                    for (i in 0 until maxOf(deNasa.size, deINat.size)) {
                        deNasa.getOrNull(i)?.let { add(it) }
                        deINat.getOrNull(i)?.let { add(it) }
                    }
                }
            }
            carregando = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FotosTela(abrirDetalhe: (ConteudoDetalhe) -> Unit, modelo: FotosViewModel = viewModel()) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Fotos") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cores.Fundo),
        )
        PullToRefreshBox(
            isRefreshing = modelo.carregando && modelo.fotos.isNotEmpty(),
            onRefresh = modelo::carregar,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                modelo.fotos.isEmpty() && modelo.carregando ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Cores.Verde) }

                modelo.fotos.isEmpty() && modelo.erro != null ->
                    // Precisa rolar para o "puxar para atualizar" funcionar mesmo com a tela vazia.
                    LazyVerticalGrid(GridCells.Fixed(1), Modifier.fillMaxSize()) {
                        item {
                            Column(Modifier.padding(32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Sem fotos", style = MaterialTheme.typography.titleLarge, color = Cores.Texto)
                                Text(modelo.erro.orEmpty(), color = Cores.TextoApoio, textAlign = TextAlign.Start)
                            }
                        }
                    }

                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(modelo.fotos, key = { it.id }) { foto ->
                        Imagem(
                            origem = foto.miniatura,
                            icone = foto.area.icone,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .semantics { contentDescription = foto.titulo }
                                .clickable { abrirDetalhe(ConteudoDetalhe.de(foto)) },
                        )
                    }
                }
            }
        }
    }
}
