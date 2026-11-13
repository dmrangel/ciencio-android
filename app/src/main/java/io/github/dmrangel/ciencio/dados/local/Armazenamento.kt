package io.github.dmrangel.ciencio.dados.local

import android.content.Context
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Espaço ocupado no aparelho e limpeza, para a tela de Ajustes. */
object Armazenamento {
    private val ptBR = Locale("pt", "BR")

    /** Espaço do conteúdo do usuário: o banco (com os arquivos -wal/-shm) e a pasta de fotos. */
    suspend fun tamanhoConteudo(context: Context): Long = withContext(Dispatchers.IO) {
        val banco = context.getDatabasePath(Banco.NOME_ARQUIVO)
        val arquivosBanco = listOf(banco, File(banco.path + "-wal"), File(banco.path + "-shm"), File(banco.path + "-journal"))
        arquivosBanco.sumOf { if (it.isFile) it.length() else 0L } + tamanhoDaPasta(ArquivosFotos.pasta(context))
    }

    /** Soma o tamanho de todos os arquivos da pasta, incluindo as subpastas. */
    fun tamanhoDaPasta(pasta: File): Long =
        if (!pasta.exists()) 0L else pasta.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** Espaço das imagens baixadas no cache em disco do Coil. */
    fun tamanhoCacheImagens(context: Context): Long =
        SingletonImageLoader.get(context).diskCache?.size ?: 0L

    /** Apaga as imagens baixadas da memória e do disco. Elas são baixadas de novo quando aparecerem. */
    suspend fun limparCacheImagens(context: Context) = withContext(Dispatchers.IO) {
        val carregador = SingletonImageLoader.get(context)
        withContext(Dispatchers.Main) { carregador.memoryCache?.clear() }
        carregador.diskCache?.clear()
    }

    /** Apaga todas as curiosidades e fotos do usuário (banco e arquivos). */
    suspend fun apagarTudo(context: Context) = withContext(Dispatchers.IO) {
        val dao = Banco.obter(context).dao()
        dao.apagarTodasCuriosidades()
        dao.apagarTodasFotos()
        ArquivosFotos.apagarTodas(context)
    }

    /** Formato legível em português: "512 bytes", "106 kB", "2,9 MB", "1,25 GB". */
    fun formatar(bytes: Long): String = when {
        bytes < 1_000 -> "$bytes bytes"
        bytes < 1_000_000 -> "${Math.round(bytes / 1_000.0)} kB"
        bytes < 1_000_000_000 -> String.format(ptBR, "%.1f MB", bytes / 1_000_000.0)
        else -> String.format(ptBR, "%.2f GB", bytes / 1_000_000_000.0)
    }

    /** Texto da confirmação de apagar: "1 curiosidade", "3 curiosidades e 1 foto", "2 fotos". */
    fun descreverConteudo(curiosidades: Int, fotos: Int): String {
        val partes = buildList {
            if (curiosidades > 0) add(if (curiosidades == 1) "1 curiosidade" else "$curiosidades curiosidades")
            if (fotos > 0) add(if (fotos == 1) "1 foto" else "$fotos fotos")
        }
        return if (partes.isEmpty()) "tudo" else partes.joinToString(" e ")
    }
}
