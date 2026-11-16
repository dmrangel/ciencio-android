package io.github.dmrangel.ciencio.dados.rede

import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.FotoCientifica
import io.github.dmrangel.ciencio.dados.modelos.ImagemResolvida
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class RespostaObservacoes(val results: List<Observacao> = emptyList()) {
    @Serializable data class Observacao(
        val id: Long,
        val uri: String? = null,
        @SerialName("place_guess") val placeGuess: String? = null,
        val taxon: Taxon? = null,
        val user: Usuario? = null,
        val photos: List<Foto> = emptyList(),
    )
    @Serializable data class Taxon(
        val name: String,
        @SerialName("preferred_common_name") val preferredCommonName: String? = null,
    )
    @Serializable data class Usuario(val login: String? = null, val name: String? = null)
    @Serializable data class Foto(
        val url: String,
        @SerialName("license_code") val licenseCode: String? = null,
    )
}

/**
 * Fotos de natureza do iNaturalist (api.inaturalist.org). Não precisa de chave.
 * Limite pedido: no máximo ~60 requisições por minuto.
 * O app só mostra fotos com licença Creative Commons, sempre com autor e licença no crédito.
 */
object INaturalistServico {
    /** Licenças que permitem mostrar a foto num app, com crédito. */
    private const val LICENCAS = "cc0,cc-by,cc-by-nc,cc-by-sa,cc-by-nc-sa"

    /** Crédito montado pelo app (o texto pronto da API vem em idiomas variados). */
    fun credito(autor: String?, licenca: String?): String {
        val nome = autor?.trim()?.takeIf { it.isNotEmpty() } ?: "autor não informado"
        return "Foto: $nome · ${nomeDaLicenca(licenca)} · iNaturalist"
    }

    /** "cc-by-nc" → "CC BY-NC"; "cc0" → "CC0". */
    fun nomeDaLicenca(codigo: String?): String {
        val limpo = codigo?.trim()?.lowercase().orEmpty()
        return when {
            limpo.isEmpty() -> "licença não informada"
            limpo == "cc0" -> "CC0"
            limpo.startsWith("cc-") -> "CC " + limpo.removePrefix("cc-").uppercase()
            else -> limpo.uppercase()
        }
    }

    private suspend fun observacoes(parametros: Map<String, String>): List<RespostaObservacoes.Observacao> {
        val resposta: RespostaObservacoes = Http.get(
            Http.url(
                "https://api.inaturalist.org/v1/observations",
                mapOf(
                    "photos" to "true",
                    "quality_grade" to "research",
                    "photo_license" to LICENCAS,
                    "order_by" to "votes",
                    "locale" to "pt-BR",
                ) + parametros,
            )
        )
        return resposta.results
    }

    /** A foto com licença aberta mais votada de uma espécie, para ilustrar uma curiosidade. */
    suspend fun fotoLicenciada(especie: String): ImagemResolvida? {
        val obs = observacoes(mapOf("taxon_name" to especie, "per_page" to "1")).firstOrNull() ?: return null
        val foto = obs.photos.firstOrNull { !it.licenseCode.isNullOrBlank() } ?: return null
        val base = Http.httpsOuNulo(foto.url) ?: return null
        return ImagemResolvida(
            miniatura = base.replace("/square.", "/small."),
            imagem = base.replace("/square.", "/medium."),
            credito = credito(obs.user?.name?.takeIf { it.isNotBlank() } ?: obs.user?.login, foto.licenseCode),
        )
    }

    suspend fun buscarFotos(pagina: Int = 1): List<FotoCientifica> {
        return observacoes(mapOf("per_page" to "30", "page" to "$pagina")).mapNotNull { obs ->
            // O filtro da API já exige licença; confere de novo para nunca mostrar foto sem licença.
            val foto = obs.photos.firstOrNull { !it.licenseCode.isNullOrBlank() } ?: return@mapNotNull null
            val base = Http.httpsOuNulo(foto.url) ?: return@mapNotNull null
            val nomeCientifico = obs.taxon?.name ?: "Espécie não identificada"
            val titulo = obs.taxon?.preferredCommonName?.replaceFirstChar { it.uppercase() } ?: nomeCientifico

            val descricao = buildString {
                append("Nome científico: $nomeCientifico.")
                if (!obs.placeGuess.isNullOrBlank()) append("\nObservado em: ${obs.placeGuess}.")
            }

            FotoCientifica(
                id = "inat-${obs.id}",
                titulo = titulo,
                descricao = descricao,
                // As URLs vêm no tamanho "square"; trocamos pelo tamanho desejado.
                miniatura = base.replace("/square.", "/medium."),
                imagem = base.replace("/square.", "/large."),
                credito = credito(obs.user?.name?.takeIf { it.isNotBlank() } ?: obs.user?.login, foto.licenseCode),
                fonte = "iNaturalist",
                link = Http.httpsOuNulo(obs.uri),
                area = Area.BIOLOGIA,
                emIngles = false,
            )
        }
    }
}
