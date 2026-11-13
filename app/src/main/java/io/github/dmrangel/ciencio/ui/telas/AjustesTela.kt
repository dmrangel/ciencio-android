package io.github.dmrangel.ciencio.ui.telas

import android.app.Application
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.dmrangel.ciencio.BuildConfig
import io.github.dmrangel.ciencio.dados.Links
import io.github.dmrangel.ciencio.dados.Preferencias
import io.github.dmrangel.ciencio.dados.local.Armazenamento
import io.github.dmrangel.ciencio.dados.local.Banco
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.ui.componentes.cartao
import io.github.dmrangel.ciencio.ui.tema.Cores
import io.github.dmrangel.ciencio.ui.tema.EstiloRotulo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val VermelhoApagar = Color(0xFFFF6B6B)

class AjustesViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = Banco.obter(app).dao()

    val traduzirIngles = Preferencias.traduzirIngles(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val areaFavorita = Preferencias.areaFavorita(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val qtdCuriosidades = dao.curiosidades().map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val qtdFotos = dao.fotos().map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** `null` enquanto calcula. */
    var tamanhoConteudo by mutableStateOf<Long?>(null)
        private set
    var tamanhoCache by mutableStateOf(0L)
        private set

    init {
        medir()
    }

    fun medir() {
        tamanhoConteudo = null
        viewModelScope.launch {
            tamanhoCache = Armazenamento.tamanhoCacheImagens(app)
            tamanhoConteudo = Armazenamento.tamanhoConteudo(app)
        }
    }

    fun definirTraduzir(valor: Boolean) = viewModelScope.launch { Preferencias.definirTraduzirIngles(app, valor) }
    fun definirFavorita(area: Area?) = viewModelScope.launch { Preferencias.definirAreaFavorita(app, area) }

    fun limparCache() = viewModelScope.launch {
        Armazenamento.limparCacheImagens(app)
        medir()
    }

    fun apagarTudo() = viewModelScope.launch {
        Armazenamento.apagarTudo(app)
        medir()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesTela(voltar: () -> Unit, abrirCreditos: () -> Unit, modelo: AjustesViewModel = viewModel()) {
    val contexto = LocalContext.current
    val abrirLink = LocalUriHandler.current

    val traduzir by modelo.traduzirIngles.collectAsStateWithLifecycle()
    val favorita by modelo.areaFavorita.collectAsStateWithLifecycle()
    val qtdCuriosidades by modelo.qtdCuriosidades.collectAsStateWithLifecycle()
    val qtdFotos by modelo.qtdFotos.collectAsStateWithLifecycle()

    var menuAreaAberto by remember { mutableStateOf(false) }
    var confirmandoApagar by remember { mutableStateOf(false) }
    val temConteudo = qtdCuriosidades + qtdFotos > 0

    fun compartilharApp() {
        val link = Links.PLAY_STORE ?: Links.SITE
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Conheça o ciênc.io: curiosidades científicas em português.\n$link")
        contexto.startActivity(Intent.createChooser(intent, null))
    }

    Column(Modifier.fillMaxSize()) {
        BarraComVoltar("Ajustes", voltar)

        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // ---- Leitura
            Secao(
                titulo = "Leitura",
                rodape = "A tradução é feita no próprio aparelho. A área favorita é o filtro que a aba Descobrir já abre selecionado.",
            ) {
                Linha(
                    titulo = "Traduzir textos em inglês",
                    alternado = traduzir,
                    aoClicar = { modelo.definirTraduzir(!traduzir) },
                ) {
                    Switch(
                        checked = traduzir,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedTrackColor = Cores.Verde, checkedThumbColor = Color.Black),
                    )
                }
                Divisor()
                Box {
                    Linha(titulo = "Área favorita", aoClicar = { menuAreaAberto = true }) {
                        Text(favorita?.nome ?: "Todas", color = Cores.TextoApoio)
                        Icon(Icons.Outlined.UnfoldMore, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuAreaAberto,
                        onDismissRequest = { menuAreaAberto = false },
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        (listOf<Area?>(null) + Area.entries).forEach { opcao ->
                            DropdownMenuItem(
                                text = { Text(opcao?.nome ?: "Todas", color = if (opcao == favorita) Cores.Verde else Cores.Texto) },
                                onClick = {
                                    modelo.definirFavorita(opcao)
                                    menuAreaAberto = false
                                },
                            )
                        }
                    }
                }
            }

            // ---- Armazenamento
            Secao(
                titulo = "Armazenamento",
                rodape = "O cache guarda as imagens da NASA, do iNaturalist e da Wikipédia para abrir mais rápido. Limpar não apaga nada seu.",
            ) {
                Linha(titulo = "Suas curiosidades e fotos") {
                    val tamanho = modelo.tamanhoConteudo
                    if (tamanho == null) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Cores.TextoApoio, strokeWidth = 2.dp)
                    } else {
                        Text(Armazenamento.formatar(tamanho), color = Cores.TextoApoio)
                    }
                }
                Divisor()
                Linha(
                    titulo = "Limpar cache de imagens",
                    corTitulo = Cores.Verde,
                    habilitada = modelo.tamanhoCache > 0,
                    aoClicar = { modelo.limparCache() },
                ) {
                    Text(Armazenamento.formatar(modelo.tamanhoCache), color = Cores.TextoApoio)
                }
                Divisor()
                Linha(
                    titulo = "Apagar todo o meu conteúdo",
                    corTitulo = VermelhoApagar,
                    habilitada = temConteudo,
                    aoClicar = { confirmandoApagar = true },
                )
            }

            // ---- Sobre
            Secao(titulo = "Sobre") {
                Links.PLAY_STORE?.let { loja ->
                    Linha(titulo = "Avaliar o ciênc.io", icone = Icons.Outlined.StarOutline, aoClicar = { abrirLink.openUri(loja) })
                    Divisor()
                }
                Linha(titulo = "Compartilhar o app", icone = Icons.Outlined.Share, aoClicar = ::compartilharApp)
                Divisor()
                Linha(titulo = "Suporte", icone = Icons.AutoMirrored.Outlined.HelpOutline, aoClicar = { abrirLink.openUri(Links.SUPORTE) }) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(18.dp))
                }
                Divisor()
                Linha(titulo = "Política de privacidade", icone = Icons.Outlined.PanTool, aoClicar = { abrirLink.openUri(Links.PRIVACIDADE) }) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(18.dp))
                }
                Divisor()
                Linha(titulo = "Créditos e licenças", icone = Icons.Outlined.Description, aoClicar = abrirCreditos)
            }

            Text(
                "ciênc.io ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = Cores.TextoApoio,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmandoApagar) {
        AlertDialog(
            onDismissRequest = { confirmandoApagar = false },
            title = { Text("Apagar todo o seu conteúdo?") },
            text = { Text("Suas curiosidades e fotos estão só neste aparelho. Depois de apagar, não dá para recuperar.") },
            confirmButton = {
                TextButton(onClick = {
                    modelo.apagarTudo()
                    confirmandoApagar = false
                }) {
                    Text("Apagar ${Armazenamento.descreverConteudo(qtdCuriosidades, qtdFotos)}", color = VermelhoApagar)
                }
            },
            dismissButton = { TextButton(onClick = { confirmandoApagar = false }) { Text("Cancelar") } },
        )
    }
}

/** Créditos das fontes de conteúdo e licença da fonte tipográfica. */
@Composable
fun CreditosTela(voltar: () -> Unit, abrirLicencaFonte: () -> Unit) {
    val abrirLink = LocalUriHandler.current
    val fontes = listOf(
        Triple(
            "NASA",
            "Foto do dia (APOD) e NASA Image and Video Library. Imagens da NASA são de domínio público, salvo indicação do autor.",
            "https://www.nasa.gov/nasa-brand-center/images-and-media/",
        ),
        Triple(
            "iNaturalist",
            "Fotos de natureza enviadas pela comunidade, sob licenças Creative Commons. O autor e a licença aparecem em cada foto.",
            "https://www.inaturalist.org/pages/terms",
        ),
        Triple(
            "Wikipédia e Wikimedia Commons",
            "Imagens de algumas curiosidades. O autor e a licença aparecem em cada imagem.",
            "https://commons.wikimedia.org/wiki/Commons:Reusing_content_outside_Wikimedia",
        ),
    )

    Column(Modifier.fillMaxSize()) {
        BarraComVoltar("Créditos e licenças", voltar)
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Secao(titulo = "Conteúdo") {
                fontes.forEachIndexed { i, (nome, descricao, link) ->
                    if (i > 0) Divisor()
                    Linha(titulo = nome, descricao = descricao, aoClicar = { abrirLink.openUri(link) }) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = Cores.TextoApoio, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Secao(titulo = "Fonte", rodape = "Usada no nome do app, sob a SIL Open Font License 1.1.") {
                Linha(titulo = "Space Grotesk", aoClicar = abrirLicencaFonte)
            }
        }
    }
}

/** Texto completo da SIL Open Font License, que precisa acompanhar o app. */
@Composable
fun LicencaFonteTela(voltar: () -> Unit) {
    val contexto = LocalContext.current
    val texto = remember {
        runCatching { contexto.assets.open("SpaceGrotesk-OFL.txt").bufferedReader().use { it.readText() } }
            .getOrDefault("SIL Open Font License 1.1")
    }
    Column(Modifier.fillMaxSize()) {
        BarraComVoltar("Space Grotesk", voltar)
        Text(
            texto,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = Cores.TextoBase,
            modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
        )
    }
}

// ---- Peças de lista no estilo de ajustes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraComVoltar(titulo: String, voltar: () -> Unit) {
    TopAppBar(
        title = { Text(titulo) },
        navigationIcon = {
            IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar") }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Cores.Fundo),
    )
}

@Composable
private fun Secao(titulo: String, rodape: String? = null, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo.uppercase(), style = EstiloRotulo, color = Cores.TextoApoio, modifier = Modifier.padding(horizontal = 4.dp))
        Column(Modifier.fillMaxWidth().cartao(14.dp)) { conteudo() }
        rodape?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = Cores.TextoApoio, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
private fun Linha(
    titulo: String,
    descricao: String? = null,
    icone: ImageVector? = null,
    corTitulo: Color = Cores.Texto,
    habilitada: Boolean = true,
    /** Para linhas com interruptor: o estado atual (a linha inteira liga e desliga). */
    alternado: Boolean? = null,
    aoClicar: (() -> Unit)? = null,
    final: @Composable () -> Unit = {},
) {
    val alfa = if (habilitada) 1f else 0.4f
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(
                when {
                    aoClicar == null -> Modifier
                    alternado != null -> Modifier.toggleable(alternado, habilitada, Role.Switch) { aoClicar() }
                    else -> Modifier.clickable(enabled = habilitada, role = Role.Button, onClick = aoClicar)
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icon(icone, contentDescription = null, tint = Cores.Verde.copy(alpha = alfa), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge, color = corTitulo.copy(alpha = alfa))
            descricao?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Cores.TextoApoio) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { final() }
    }
}

@Composable
private fun Divisor() {
    HorizontalDivider(color = Cores.Superficie2, modifier = Modifier.padding(start = 16.dp))
}
