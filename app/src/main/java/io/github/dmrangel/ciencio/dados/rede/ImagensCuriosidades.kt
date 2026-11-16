package io.github.dmrangel.ciencio.dados.rede

import io.github.dmrangel.ciencio.dados.modelos.Curiosidade
import io.github.dmrangel.ciencio.dados.modelos.ImagemResolvida
import io.github.dmrangel.ciencio.dados.modelos.ReferenciaImagem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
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
        @SerialName("attribution_name") val attributionName: String? = null,
        @SerialName("license_code") val licenseCode: String? = null,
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

        var resultado: ImagemResolvida? = null
        try {
            resultado = buscar(referencia)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Falhas não ficam guardadas, para tentar de novo na próxima vez.
        } finally {
            // Roda mesmo se a tela saiu no meio do pedido: sem isso, quem esperava este
            // resultado ficaria esperando para sempre e a imagem nunca mais seria buscada.
            withContext(NonCancellable) {
                trava.withLock {
                    if (resultado != null) resolvidas[c.id] = resultado
                    emAndamento.remove(c.id)
                }
            }
            pedido.complete(resultado)
        }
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
        val foto = resposta.results.firstOrNull()?.defaultPhoto
        val grande = Http.httpsOuNulo(foto?.mediumUrl)
        // A foto padrão da espécie pode ser "todos os direitos reservados" (sem license_code).
        // Nesse caso o app não pode exibi-la: procura uma observação com licença aberta.
        if (foto == null || grande == null || foto.licenseCode.isNullOrBlank()) {
            return INaturalistServico.fotoLicenciada(especie)
        }
        val pequena = Http.httpsOuNulo(foto.squareUrl?.replace("/square.", "/small.")) ?: grande
        return ImagemResolvida(pequena, grande, INaturalistServico.credito(foto.attributionName, foto.licenseCode))
    }

    private suspend fun daNasa(busca: String): ImagemResolvida? {
        val foto = NasaServico.buscarImagens(busca, quantidade = 1).firstOrNull() ?: return null
        return ImagemResolvida(foto.miniatura, foto.imagem, foto.credito + " · NASA")
    }

    private suspend fun daWikipedia(artigo: String): ImagemResolvida? {
        val titulo = URLEncoder.encode(artigo.replace(' ', '_'), "UTF-8").replace("+", "%20")
        val resumo: ResumoWikipedia = Http.get("https://pt.wikipedia.org/api/rest_v1/page/summary/$titulo")
        val original = Http.httpsOuNulo(resumo.originalimage?.source) ?: return null
        val miniatura = Http.httpsOuNulo(resumo.thumbnail?.source) ?: original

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
                        // A Wikimedia só serve miniaturas em larguras padronizadas (960 é uma delas;
                        // 1000 responde erro 400).
                        "iiurlwidth" to "960",
                        "titles" to "File:${nomeDoArquivo(original)}",
                    ),
                )
            ).query?.pages?.firstOrNull()?.imageinfo?.firstOrNull()
        }.getOrNull()

        val autor = info?.extmetadata?.artista?.value?.semHtml()?.takeIf { it.isNotEmpty() }
        val licenca = info?.extmetadata?.licenca?.value
        val credito = listOfNotNull(autor?.let { "Imagem: $it" } ?: "Imagem via Wikipédia", licenca).joinToString(" · ")
        // Sem a resposta do Commons, usa a miniatura (tamanho padronizado) em vez do original, que pode ser enorme.
        return ImagemResolvida(miniatura, Http.httpsOuNulo(info?.thumburl) ?: miniatura, credito)
    }

    /**
     * Nome do arquivo no Commons a partir da URL da imagem: o último trecho do caminho,
     * sem os parâmetros que a Wikipédia acrescenta (?utm_source=...).
     */
    fun nomeDoArquivo(url: String): String =
        URLDecoder.decode(url.substringBefore('?').substringBefore('#').substringAfterLast('/').replace("+", "%2B"), "UTF-8")

    /** O Commons devolve o autor em HTML (com links). Fica só o texto. */
    private fun String.semHtml(): String =
        replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ").trim()
}
