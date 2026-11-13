package io.github.dmrangel.ciencio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.dmrangel.ciencio.dados.modelos.ConteudoDetalhe
import io.github.dmrangel.ciencio.ui.tema.Cores
import io.github.dmrangel.ciencio.ui.tema.TemaCiencio
import io.github.dmrangel.ciencio.ui.telas.AdicionarTela
import io.github.dmrangel.ciencio.ui.telas.AjustesTela
import io.github.dmrangel.ciencio.ui.telas.CreditosTela
import io.github.dmrangel.ciencio.ui.telas.LicencaFonteTela
import io.github.dmrangel.ciencio.ui.telas.DescobrirTela
import io.github.dmrangel.ciencio.ui.telas.DetalheTela
import io.github.dmrangel.ciencio.ui.telas.FotosTela
import io.github.dmrangel.ciencio.ui.telas.MinhasTela
import io.github.dmrangel.ciencio.ui.telas.TipoConteudo

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaCiencio { App() }
        }
    }
}

/** Guarda o conteúdo aberto no detalhe (sobrevive a girar a tela). */
class NavegacaoViewModel : ViewModel() {
    var detalhe by mutableStateOf<ConteudoDetalhe?>(null)
}

private val rotasSemAbas = listOf("adicionar", "ajustes", "creditos", "licenca-fonte")

private enum class Aba(val rota: String, val titulo: String, val icone: ImageVector) {
    DESCOBRIR("descobrir", "Descobrir", Icons.Outlined.Explore),
    FOTOS("fotos", "Fotos", Icons.Outlined.GridView),
    MINHAS("minhas", "Minhas", Icons.Outlined.Folder),
}

@Composable
private fun App(navegacao: NavegacaoViewModel = viewModel()) {
    val nav = rememberNavController()
    val entradaAtual by nav.currentBackStackEntryAsState()
    val rotaAtual = entradaAtual?.destination

    val abrirDetalhe: (ConteudoDetalhe) -> Unit = { conteudo ->
        navegacao.detalhe = conteudo
        nav.navigate("detalhe")
    }

    Scaffold(
        // Cada tela cuida da barra de status; o Scaffold só reserva espaço para a barra de abas.
        contentWindowInsets = WindowInsets(0),
        containerColor = Cores.Fundo,
        bottomBar = {
            // Telas de formulário e de ajustes ocupam a tela toda, sem a barra de abas.
            val rota = rotaAtual?.route.orEmpty()
            if (rotasSemAbas.none { rota.startsWith(it) }) {
                NavigationBar(containerColor = Cores.Fundo) {
                    Aba.entries.forEach { aba ->
                        val selecionada = rotaAtual?.hierarchy?.any { it.route == aba.rota } == true
                        NavigationBarItem(
                            selected = selecionada,
                            onClick = {
                                nav.navigate(aba.rota) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(aba.icone, contentDescription = null) },
                            label = { Text(aba.titulo) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Cores.Verde,
                                selectedTextColor = Cores.Verde,
                                indicatorColor = Cores.VerdeSuave,
                                unselectedIconColor = Cores.TextoApoio,
                                unselectedTextColor = Cores.TextoApoio,
                            ),
                        )
                    }
                }
            }
        },
    ) { espaco ->
        NavHost(
            navController = nav,
            startDestination = Aba.DESCOBRIR.rota,
            modifier = Modifier.fillMaxSize().background(Cores.Fundo).padding(espaco),
        ) {
            composable(Aba.DESCOBRIR.rota) { DescobrirTela(abrirDetalhe) }
            composable(Aba.FOTOS.rota) { FotosTela(abrirDetalhe) }
            composable(Aba.MINHAS.rota) {
                MinhasTela(
                    abrirDetalhe,
                    adicionar = { tipo -> nav.navigate("adicionar/${tipo.name}") },
                    abrirAjustes = { nav.navigate("ajustes") },
                )
            }
            composable("detalhe") {
                val conteudo = navegacao.detalhe
                if (conteudo != null) {
                    DetalheTela(conteudo, voltar = { nav.popBackStack() })
                } else {
                    // O app foi recriado e perdeu o conteúdo: volta para a lista.
                    LaunchedEffect(Unit) { nav.popBackStack() }
                }
            }
            composable("ajustes") {
                AjustesTela(voltar = { nav.popBackStack() }, abrirCreditos = { nav.navigate("creditos") })
            }
            composable("creditos") {
                CreditosTela(voltar = { nav.popBackStack() }, abrirLicencaFonte = { nav.navigate("licenca-fonte") })
            }
            composable("licenca-fonte") { LicencaFonteTela(voltar = { nav.popBackStack() }) }
            composable("adicionar/{tipo}") { entrada ->
                val tipo = entrada.arguments?.getString("tipo")
                    ?.let { nome -> TipoConteudo.entries.firstOrNull { it.name == nome } }
                    ?: TipoConteudo.CURIOSIDADE
                AdicionarTela(tipo, fechar = { nav.popBackStack() })
            }
        }
    }
}
