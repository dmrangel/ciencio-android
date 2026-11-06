package io.github.dmrangel.ciencio.dados.rede

import io.github.dmrangel.ciencio.dados.modelos.Curiosidade
import io.github.dmrangel.ciencio.dados.modelos.ImagemResolvida
import io.github.dmrangel.ciencio.dados.modelos.ReferenciaImagem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.net.URLDecoder
import java.net.URLEncoder

@Serializable
private data class RespostaTaxa(val results: List<Taxon> = emptyList()) {
    @Serializable data class Taxon(@SerialName("default_photo") val defaultPhoto: Foto? = null)
    @Serializable data class Foto(
        @SerialName("medium_url") val mediumUrl: String? = null,
        @SerialName("square_url") val squareUrl: String? = null,
        val attribution: String? = null,
    )
}

@Serializable
private data class ResumoWikipedia(val thumbnail: Imagem? = null, val originalimage: Imagem? = null) {
    @Serializable data class Imagem(val source: String)
}

@Serializable
private data class RespostaCommons(val query: Consulta? = null) {
    @Serializable data class Consulta(val pages: List<Pagina> = emptyList())
    @Serializable data class Pagina(val imageinfo: List<Info>? = null)
    @Serializable data class Info(val thumburl: String? = null, val extmetadata: Metadados? = null)
    @Serializable data class Metadados(
        @SerialName("Artist") val artista: Campo? = null,
        @SerialName("LicenseShortName") val licenca: Campo? = null,
    )
    @Serializable data class Campo(val value: String)
}

/**
 * Encontra uma imagem para cada curiosidade do catálogo, a partir do campo `imagem` do JSON.
 * Guarda o resultado em memória e une pedidos repetidos da mesma curiosidade.
 */
object ImagensCuriosidades {
    private val resolvidas = mutableMapOf<String, ImagemResolvida?>()
    private val emAndamento = mutableMapOf<String, CompletableDeferred<ImagemResolvida?>>()
    private val trava = Mutex()

    fun emCache(c: Curiosidade): ImagemResolvida? = resolvidas[c.id]

    suspend fun resolver(c: Curiosidade): ImagemResolvida? {
        val referencia = c.imagem ?: return null

        var dono = false
        val pedido = trava.withLock {
            if (resolvidas.containsKey(c.id)) return resolvidas[c.id]
            emAndamento.getOrPut(c.id) { dono = true; CompletableDeferred() }
        }
        if (!dono) return pedido.await()

        val resultado = runCatching { buscar(referencia) }.getOrNull()
        trava.withLock {
            // Falhas não ficam guardadas, para tentar de novo na próxima vez.
            if (resultado != null) resolvidas[c.id] = resultado
            emAndamento.remove(c.id)
        }
        pedido.complete(resultado)
        return resultado
    }

    private suspend fun buscar(r: ReferenciaImagem): ImagemResolvida? = when (r.fonte) {
        ReferenciaImagem.Fonte.INATURALIST -> doINaturalist(r.termo)
        ReferenciaImagem.Fonte.NASA -> daNasa(r.termo)
        ReferenciaImagem.Fonte.WIKIPEDIA -> daWikipedia(r.termo)
    }

    private suspend fun doINaturalist(especie: String): ImagemResolvida? {
        val resposta: RespostaTaxa = Http.get(
            Http.url("https://api.inaturalist.org/v1/taxa", mapOf("q" to especie, "per_page" to "1", "locale" to "pt-BR"))
        )
        val foto = resposta.results.firstOrNull()?.defaultPhoto ?: return null
        val grande = foto.mediumUrl ?: return null
        val pequena = foto.squareUrl?.replace("/square.", "/small.") ?: grande
        return ImagemResolvida(pequena, grande, (foto.attribution ?: "Foto do iNaturalist") + " · iNaturalist")
    }

    private suspend fun daNasa(busca: String): ImagemResolvida? {
        val foto = NasaServico.buscarImagens(busca, quantidade = 1).firstOrNull() ?: return null
        return ImagemResolvida(foto.miniatura, foto.imagem, foto.credito + " · NASA")
    }

    private suspend fun daWikipedia(artigo: String): ImagemResolvida? {
        val titulo = URLEncoder.encode(artigo.replace(' ', '_'), "UTF-8").replace("+", "%20")
        val resumo: ResumoWikipedia = Http.get("https://pt.wikipedia.org/api/rest_v1/page/summary/$titulo")
        val original = resumo.originalimage?.source ?: return null
        val miniatura = resumo.thumbnail?.source ?: original

        // O nome do arquivo no Commons é o fim da URL da imagem original.
        val arquivo = URLDecoder.decode(original.substringAfterLast('/'), "UTF-8")
        val info = runCatching {
            Http.get<RespostaCommons>(
                Http.url(
                    "https://commons.wikimedia.org/w/api.php",
                    mapOf(
                        "action" to "query",
                        "format" to "json",
                        "formatversion" to "2",
                        "prop" to "imageinfo",
                        "iiprop" to "extmetadata|url",
                        "iiurlwidth" to "1000",
                        "titles" to "File:$arquivo",
                    ),
                )
            ).query?.pages?.firstOrNull()?.imageinfo?.firstOrNull()
        }.getOrNull()

        val autor = info?.extmetadata?.artista?.value?.semHtml()
        val licenca = info?.extmetadata?.licenca?.value
        val credito = listOfNotNull(autor?.let { "Imagem: $it" } ?: "Imagem via Wikipédia", licenca).joinToString(" · ")
        return ImagemResolvida(miniatura, info?.thumburl ?: original, credito)
    }

    /** O Commons devolve o autor em HTML (com links). Fica só o texto. */
    private fun String.semHtml(): String =
        replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ").trim()
}
