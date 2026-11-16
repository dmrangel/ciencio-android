package io.github.dmrangel.ciencio.ui.telas

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.dmrangel.ciencio.dados.local.ArquivosFotos
import io.github.dmrangel.ciencio.dados.local.Banco
import io.github.dmrangel.ciencio.dados.local.MinhaCuriosidade
import io.github.dmrangel.ciencio.dados.local.MinhaFoto
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.ui.componentes.AvisoLocal
import io.github.dmrangel.ciencio.ui.componentes.ChipArea
import io.github.dmrangel.ciencio.ui.componentes.Imagem
import io.github.dmrangel.ciencio.ui.tema.Cores
import kotlinx.coroutines.launch

/** Formulário para o usuário criar uma curiosidade ou adicionar uma foto. Tudo fica salvo no aparelho. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdicionarTela(tipoInicial: TipoConteudo, fechar: () -> Unit) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()

    var tipo by rememberSaveable { mutableStateOf(tipoInicial) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var texto by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf(Area.BIOLOGIA) }
    var caminhoFoto by rememberSaveable { mutableStateOf<String?>(null) }
    var processandoFoto by rememberSaveable { mutableStateOf(false) }
    var uriCamera by rememberSaveable { mutableStateOf<Uri?>(null) }

    fun usarFoto(origem: Uri) {
        processandoFoto = true
        escopo.launch {
            val novo = ArquivosFotos.salvar(contexto, origem)
            // A foto da câmera fica num arquivo temporário: apaga depois de copiar, para não
            // deixar fotos esquecidas no cache.
            ArquivosFotos.apagarTemporarioDaCamera(contexto, origem)
            if (novo != null) {
                ArquivosFotos.apagar(caminhoFoto) // troca de foto: apaga a anterior
                caminhoFoto = novo
            }
            processandoFoto = false
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) usarFoto(uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tirou ->
        val uri = uriCamera
        if (tirou && uri != null) usarFoto(uri)
    }

    val podeSalvar = !processandoFoto && when (tipo) {
        TipoConteudo.CURIOSIDADE -> titulo.isNotBlank() && texto.isNotBlank()
        TipoConteudo.FOTO -> caminhoFoto != null
    }

    fun cancelar() {
        ArquivosFotos.apagar(caminhoFoto) // a foto escolhida não foi usada
        fechar()
    }

    fun salvar() {
        val dao = Banco.obter(contexto).dao()
        escopo.launch {
            when (tipo) {
                TipoConteudo.CURIOSIDADE -> dao.inserirCuriosidade(
                    MinhaCuriosidade(titulo = titulo.trim(), texto = texto.trim(), area = area.chave, caminhoFoto = caminhoFoto)
                )
                TipoConteudo.FOTO -> caminhoFoto?.let {
                    dao.inserirFoto(MinhaFoto(legenda = titulo.trim(), area = area.chave, caminhoFoto = it))
                }
            }
            fechar()
        }
    }

    BackHandler(onBack = ::cancelar)

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopAppBar(
            title = { Text(if (tipo == TipoConteudo.CURIOSIDADE) "Nova curiosidade" else "Nova foto") },
            navigationIcon = {
                IconButton(onClick = ::cancelar) { Icon(Icons.Outlined.Close, contentDescription = "Cancelar") }
            },
            actions = {
                TextButton(onClick = ::salvar, enabled = podeSalvar) { Text("Salvar") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Cores.Fundo),
        )

        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TipoConteudo.entries.forEachIndexed { i, opcao ->
                    SegmentedButton(
                        selected = tipo == opcao,
                        onClick = { tipo = opcao },
                        shape = SegmentedButtonDefaults.itemShape(i, TipoConteudo.entries.size),
                    ) { Text(opcao.nome) }
                }
            }

            Secao(if (tipo == TipoConteudo.CURIOSIDADE) "Foto (opcional)" else "Foto") {
                val foto = caminhoFoto
                when {
                    processandoFoto -> Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Cores.Verde)
                    }

                    foto != null -> Box {
                        Imagem(foto, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)), Icons.Outlined.Image)
                        IconButton(
                            onClick = { ArquivosFotos.apagar(foto); caminhoFoto = null },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x99000000)),
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        ) { Icon(Icons.Outlined.Close, contentDescription = "Remover foto", tint = Color.White) }
                    }

                    else -> Column(
                        Modifier.fillMaxWidth().height(180.dp).border(1.5.dp, Cores.Borda, RoundedCornerShape(16.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(32.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val uri = ArquivosFotos.uriParaCamera(contexto)
                                uriCamera = uri
                                runCatching { camera.launch(uri) }
                            }) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Câmera")
                            }
                            OutlinedButton(onClick = {
                                galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Galeria")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text(if (tipo == TipoConteudo.CURIOSIDADE) "Título" else "Legenda") },
                placeholder = { Text(if (tipo == TipoConteudo.CURIOSIDADE) "Ex.: Polvos têm três corações" else "O que aparece na foto?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (tipo == TipoConteudo.CURIOSIDADE) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("Texto") },
                    placeholder = { Text("Explique em poucas linhas") },
                    minLines = 4,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Secao("Área") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Area.entries.forEach { opcao ->
                        ChipArea(opcao.nome, opcao.icone, area == opcao) { area = opcao }
                    }
                }
            }

            AvisoLocal("Fica salvo só neste aparelho.")
        }
    }
}

@Composable
private fun Secao(titulo: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = Cores.TextoApoio)
        conteudo()
    }
}
