package io.github.dmrangel.ciencio.dados.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Guarda as fotos do usuário como arquivos JPEG em `files/fotos`, já reduzidas,
 * para não encher o armazenamento nem travar as listas.
 */
object ArquivosFotos {
    private const val LADO_MAXIMO = 2048

    fun pasta(context: Context) = File(context.filesDir, "fotos").apply { mkdirs() }

    /** Tamanho final mantendo a proporção, com o lado maior limitado a [ladoMaximo]. */
    fun dimensoesReduzidas(largura: Int, altura: Int, ladoMaximo: Int): Pair<Int, Int> {
        val maior = maxOf(largura, altura)
        if (maior <= ladoMaximo) return largura to altura
        val escala = ladoMaximo.toDouble() / maior
        return Math.round(largura * escala).toInt() to Math.round(altura * escala).toInt()
    }

    /** Cria um arquivo temporário para a câmera escrever e devolve o Uri dele. */
    fun uriParaCamera(context: Context): Uri {
        val pastaCamera = File(context.cacheDir, "camera").apply { mkdirs() }
        val arquivo = File(pastaCamera, "foto-${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arquivo)
    }

    /** Lê a imagem do Uri (galeria ou câmera), reduz e salva. Devolve o caminho do arquivo. */
    suspend fun salvar(context: Context, origem: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver

            // 1ª leitura: só o tamanho, para escolher a redução sem carregar a foto inteira.
            val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(origem)?.use { BitmapFactory.decodeStream(it, null, limites) }
            var amostra = 1
            while (maxOf(limites.outWidth, limites.outHeight) / (amostra * 2) >= LADO_MAXIMO) amostra *= 2

            val opcoes = BitmapFactory.Options().apply { inSampleSize = amostra }
            var bitmap = resolver.openInputStream(origem)?.use { BitmapFactory.decodeStream(it, null, opcoes) }
                ?: return@runCatching null

            // Fotos da câmera vêm "deitadas" com a orientação no EXIF: endireita.
            val rotacao = resolver.openInputStream(origem)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
            if (rotacao != 0f) {
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(rotacao) }, true)
            }

            val (largura, altura) = dimensoesReduzidas(bitmap.width, bitmap.height, LADO_MAXIMO)
            if (largura != bitmap.width || altura != bitmap.height) {
                bitmap = Bitmap.createScaledBitmap(bitmap, largura, altura, true)
            }

            val destino = File(pasta(context), "${UUID.randomUUID()}.jpg")
            destino.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            destino.absolutePath
        }.getOrNull()
    }

    fun apagar(caminho: String?) {
        if (caminho != null) runCatching { File(caminho).delete() }
    }

    /** Apaga o arquivo temporário da câmera, se [uri] for um dos criados por [uriParaCamera]. */
    fun apagarTemporarioDaCamera(context: Context, uri: Uri) {
        if (uri.authority != "${context.packageName}.fileprovider") return
        val nome = uri.lastPathSegment?.substringAfterLast('/') ?: return
        runCatching { File(File(context.cacheDir, "camera"), nome).delete() }
    }

    /** Apaga todas as fotos salvas pelo usuário. */
    fun apagarTodas(context: Context) {
        pasta(context).listFiles()?.forEach { runCatching { it.deleteRecursively() } }
    }
}
