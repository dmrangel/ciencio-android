package io.github.dmrangel.ciencio.traducao

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Tradução inglês → português feita no próprio aparelho (ML Kit).
 * Na primeira vez baixa um modelo de uns 30 MB; depois funciona offline.
 */
object Tradutor {
    private val cliente by lazy {
        Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.PORTUGUESE)
                .build()
        )
    }

    /** Traduz os textos na ordem. Lança exceção se o modelo não puder ser baixado. */
    suspend fun traduzir(vararg textos: String): List<String> {
        cliente.downloadModelIfNeeded(DownloadConditions.Builder().build()).aguardar()
        return textos.map { if (it.isBlank()) it else cliente.translate(it).aguardar() }
    }
}

/** Espera uma Task do Google Play Services sem bloquear a thread. */
private suspend fun <T> Task<T>.aguardar(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
