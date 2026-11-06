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

    private fun pasta(context: Context) = File(context.filesDir, "fotos").apply { mkdirs() }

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

            val maior = maxOf(bitmap.width, bitmap.height)
            if (maior > LADO_MAXIMO) {
                val escala = LADO_MAXIMO.toFloat() / maior
                bitmap = Bitmap.createScaledBitmap(bitmap, (bitmap.width * escala).toInt(), (bitmap.height * escala).toInt(), true)
            }

            val destino = File(pasta(context), "${UUID.randomUUID()}.jpg")
            destino.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            destino.absolutePath
        }.getOrNull()
    }

    fun apagar(caminho: String?) {
        if (caminho != null) runCatching { File(caminho).delete() }
    }
}
