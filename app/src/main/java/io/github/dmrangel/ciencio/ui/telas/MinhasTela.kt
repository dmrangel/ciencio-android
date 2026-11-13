package io.github.dmrangel.ciencio.ui.telas

import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dmrangel.ciencio.dados.local.ArquivosFotos
import io.github.dmrangel.ciencio.dados.local.Banco
import io.github.dmrangel.ciencio.dados.local.MinhaCuriosidade
import io.github.dmrangel.ciencio.dados.local.MinhaFoto
import io.github.dmrangel.ciencio.dados.local.paraDetalhe
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.ConteudoDetalhe
import io.github.dmrangel.ciencio.ui.componentes.AvisoLocal
import io.github.dmrangel.ciencio.ui.componentes.Imagem
import io.github.dmrangel.ciencio.ui.componentes.LinhaCuriosidade
import io.github.dmrangel.ciencio.ui.tema.Cores
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TipoConteudo(val nome: String, val nomePlural: String) {
    CURIOSIDADE("Curiosidade", "Curiosidades"),
    FOTO("Foto", "Fotos"),
}

class MinhasViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = Banco.obter(app).dao()

    val curiosidades = dao.curiosidades().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val fotos = dao.fotos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun apagar(curiosidade: MinhaCuriosidade) = viewModelScope.launch {
        dao.apagarCuriosidade(curiosidade)
        ArquivosFotos.apagar(curiosidade.caminhoFoto)
    }

    fun apagar(foto: MinhaFoto) = viewModelScope.launch {
        dao.apagarFoto(foto)
        ArquivosFotos.apagar(foto.caminhoFoto)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MinhasTela(
    abrirDetalhe: (ConteudoDetalhe) -> Unit,
    adicionar: (TipoConteudo) -> Unit,
    abrirAjustes: () -> Unit,
    modelo: MinhasViewModel = viewModel(),
) {
    val curiosidades by modelo.curiosidades.collectAsStateWithLifecycle()
    val fotos by modelo.fotos.collectAsStateWithLifecycle()
    var tipo by rememberSaveable { mutableStateOf(TipoConteudo.CURIOSIDADE) }

    // Item que o usuário segurou para apagar (pede confirmação antes).
    var paraApagar by remember { mutableStateOf<Any?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Minhas") },
            navigationIcon = {
                IconButton(onClick = abrirAjustes) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Ajustes", tint = Cores.TextoApoio)
                }
            },
            actions = {
                IconButton(onClick = { adicionar(tipo) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Adicionar curiosidade ou foto", tint = Cores.Verde)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cores.Fundo),
        )

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            TipoConteudo.entries.forEachIndexed { i, opcao ->
                SegmentedButton(
                    selected = tipo == opcao,
                    onClick = { tipo = opcao },
                    shape = SegmentedButtonDefaults.itemShape(i, TipoConteudo.entries.size),
                ) { Text(opcao.nomePlural) }
            }
        }

        AvisoLocal(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))

        when (tipo) {
            TipoConteudo.CURIOSIDADE ->
                if (curiosidades.isEmpty()) {
                    Vazio("Nenhuma curiosidade ainda", "Toque em + para guardar a primeira.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(curiosidades, key = { it.id }) { c ->
                            LinhaCuriosidade(
                                titulo = c.titulo,
                                texto = c.texto,
                                area = Area.daChave(c.area),
                                imagem = c.caminhoFoto,
                                criadaEm = c.criadaEm,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { abrirDetalhe(c.paraDetalhe()) },
                                        onLongClick = { paraApagar = c },
                                        onLongClickLabel = "Apagar",
                                    ),
                            )
                        }
                    }
                }

            TipoConteudo.FOTO ->
                if (fotos.isEmpty()) {
                    Vazio("Nenhuma foto ainda", "Toque em + para adicionar uma foto da galeria ou da câmera.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 110.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(fotos, key = { it.id }) { f ->
                            Imagem(
                                origem = f.caminhoFoto,
                                icone = Icons.Outlined.Image,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .semantics { contentDescription = f.legenda.ifBlank { "Foto sem legenda" } }
                                    .combinedClickable(
                                        onClick = { abrirDetalhe(f.paraDetalhe()) },
                                        onLongClick = { paraApagar = f },
                                        onLongClickLabel = "Apagar",
                                    ),
                            )
                        }
                    }
                }
        }
    }

    paraApagar?.let { item ->
        AlertDialog(
            onDismissRequest = { paraApagar = null },
            title = { Text("Apagar?") },
            text = { Text("Isso remove o item deste aparelho. Não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    when (item) {
                        is MinhaCuriosidade -> modelo.apagar(item)
                        is MinhaFoto -> modelo.apagar(item)
                    }
                    paraApagar = null
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { paraApagar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Vazio(titulo: String, texto: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, color = Cores.Texto)
            Text(texto, color = Cores.TextoApoio)
        }
    }
}
