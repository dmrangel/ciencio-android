package io.github.dmrangel.ciencio.dados.rede

import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.FotoCientifica
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class RespostaObservacoes(val results: List<Observacao> = emptyList()) {
    @Serializable data class Observacao(
        val id: Long,
        val uri: String? = null,
        @SerialName("place_guess") val placeGuess: String? = null,
        val taxon: Taxon? = null,
        val photos: List<Foto> = emptyList(),
    )
    @Serializable data class Taxon(
        val name: String,
        @SerialName("preferred_common_name") val preferredCommonName: String? = null,
    )
    @Serializable data class Foto(
        val url: String,
        val attribution: String? = null,
        @SerialName("license_code") val licenseCode: String? = null,
    )
}

/**
 * Fotos de natureza do iNaturalist (api.inaturalist.org). Não precisa de chave.
 * Limite pedido: no máximo ~60 requisições por minuto.
 * Toda foto exige crédito do autor e licença: mostrar sempre `credito`.
 */
object INaturalistServico {
    /** Licenças que permitem mostrar a foto num app, com crédito. */
    private const val LICENCAS = "cc0,cc-by,cc-by-nc,cc-by-sa,cc-by-nc-sa"

    suspend fun buscarFotos(pagina: Int = 1): List<FotoCientifica> {
        val resposta: RespostaObservacoes = Http.get(
            Http.url(
                "https://api.inaturalist.org/v1/observations",
                mapOf(
                    "photos" to "true",
                    "quality_grade" to "research",
                    "photo_license" to LICENCAS,
                    "order_by" to "votes",
                    "locale" to "pt-BR",
                    "per_page" to "30",
                    "page" to "$pagina",
                ),
            )
        )
        return resposta.results.mapNotNull { obs ->
            val foto = obs.photos.firstOrNull() ?: return@mapNotNull null
            val nomeCientifico = obs.taxon?.name ?: "Espécie não identificada"
            val titulo = obs.taxon?.preferredCommonName?.replaceFirstChar { it.uppercase() } ?: nomeCientifico

            val descricao = buildString {
                append("Nome científico: $nomeCientifico.")
                if (!obs.placeGuess.isNullOrBlank()) append("\nObservado em: ${obs.placeGuess}.")
            }
            val licenca = foto.licenseCode?.uppercase() ?: "licença não informada"

            FotoCientifica(
                id = "inat-${obs.id}",
                titulo = titulo,
                descricao = descricao,
                // As URLs vêm no tamanho "square"; trocamos pelo tamanho desejado.
                miniatura = foto.url.replace("/square.", "/medium."),
                imagem = foto.url.replace("/square.", "/large."),
                credito = foto.attribution ?: "Foto do iNaturalist ($licenca)",
                fonte = "iNaturalist",
                link = obs.uri,
                area = Area.BIOLOGIA,
                emIngles = false,
            )
        }
    }
}
