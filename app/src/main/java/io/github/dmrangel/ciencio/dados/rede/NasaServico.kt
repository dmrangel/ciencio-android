package io.github.dmrangel.ciencio.dados.rede

import io.github.dmrangel.ciencio.BuildConfig
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.FotoCientifica
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Resposta da API APOD (Astronomy Picture of the Day): https://api.nasa.gov */
@Serializable
data class FotoDoDia(
    val date: String,
    val title: String,
    val explanation: String,
    @SerialName("media_type") val mediaType: String,
    val url: String? = null,
    val hdurl: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    val copyright: String? = null,
) {
    /** Imagem a mostrar. Quando o APOD do dia é um vídeo, usa a miniatura. */
    val imagemUrl: String? get() = if (mediaType == "image") url else thumbnailUrl

    /** Página oficial do APOD do dia (ex.: https://apod.nasa.gov/apod/ap261106.html). */
    val paginaUrl: String
        get() {
            val partes = date.split("-")
            if (partes.size != 3) return "https://apod.nasa.gov/apod/"
            return "https://apod.nasa.gov/apod/ap${partes[0].takeLast(2)}${partes[1]}${partes[2]}.html"
        }

    val credito: String
        get() {
            val autor = copyright?.replace("\n", " ")?.trim()
            return if (autor.isNullOrEmpty()) "Imagem: NASA (domínio público)" else "Imagem: $autor"
        }
}

@Serializable
private data class BuscaNasa(val collection: Colecao) {
    @Serializable data class Colecao(val items: List<Item> = emptyList())
    @Serializable data class Item(val data: List<Dados> = emptyList(), val links: List<Link>? = null)
    @Serializable data class Dados(
        @SerialName("nasa_id") val nasaId: String,
        val title: String,
        val description: String? = null,
        val center: String? = null,
        val photographer: String? = null,
        @SerialName("secondary_creator") val secondaryCreator: String? = null,
    )
    @Serializable data class Link(val href: String, val rel: String? = null)
}

object NasaServico {
    /** Termos usados para variar as imagens da aba Fotos. */
    val termos = listOf(
        "nebula", "galaxy", "aurora", "earth from space", "mars surface",
        "jupiter", "saturn", "hubble", "webb telescope", "solar flare", "moon",
    )

    /** Foto do dia (APOD). Pede a miniatura quando o conteúdo do dia é vídeo. */
    suspend fun fotoDoDia(): FotoDoDia = Http.get(
        Http.url("https://api.nasa.gov/planetary/apod", mapOf("api_key" to BuildConfig.NASA_API_KEY, "thumbs" to "true"))
    )

    /** Busca imagens na NASA Image and Video Library (images.nasa.gov). Não precisa de chave. */
    suspend fun buscarImagens(termo: String, pagina: Int = 1, quantidade: Int = 30): List<FotoCientifica> {
        val resposta: BuscaNasa = Http.get(
            Http.url(
                "https://images-api.nasa.gov/search",
                mapOf("q" to termo, "media_type" to "image", "page" to "$pagina", "page_size" to "$quantidade"),
            )
        )
        return resposta.collection.items.mapNotNull { item ->
            val dados = item.data.firstOrNull() ?: return@mapNotNull null
            val previa = item.links?.firstOrNull { it.rel == "preview" }?.href ?: return@mapNotNull null
            val autor = dados.photographer ?: dados.secondaryCreator ?: dados.center?.let { "NASA $it" } ?: "NASA"
            FotoCientifica(
                id = "nasa-${dados.nasaId}",
                titulo = dados.title,
                descricao = dados.description,
                miniatura = previa,
                // As imagens seguem o padrão "...~thumb.jpg"; "~medium" é a versão maior.
                imagem = previa.replace("~thumb", "~medium"),
                credito = "Imagem: $autor",
                fonte = "NASA Image Library",
                link = "https://images.nasa.gov/details/${dados.nasaId}",
                area = Area.ESPACO,
                emIngles = true,
            )
        }
    }
}
