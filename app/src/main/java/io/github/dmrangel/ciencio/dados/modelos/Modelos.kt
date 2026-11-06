package io.github.dmrangel.ciencio.dados.modelos

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** As áreas científicas usadas para filtrar e organizar o conteúdo. */
@Serializable
enum class Area(val nome: String) {
    @SerialName("biologia") BIOLOGIA("Biologia"),
    @SerialName("espaco") ESPACO("Espaço"),
    @SerialName("fisica") FISICA("Física"),
    @SerialName("quimica") QUIMICA("Química"),
    @SerialName("matematica") MATEMATICA("Matemática");

    val icone: ImageVector
        get() = when (this) {
            BIOLOGIA -> Icons.Outlined.Eco
            ESPACO -> Icons.Outlined.NightsStay
            FISICA -> Icons.Outlined.Science
            QUIMICA -> Icons.Outlined.Biotech
            MATEMATICA -> Icons.Outlined.Functions
        }

    /** Valor salvo no banco local (mesmo usado no JSON). */
    val chave: String get() = name.lowercase()

    companion object {
        fun daChave(chave: String): Area = entries.firstOrNull { it.chave == chave } ?: BIOLOGIA
    }
}

/** Uma curiosidade do catálogo que vem junto com o app (`assets/curiosidades.json`). */
@Serializable
data class Curiosidade(
    val id: String,
    val titulo: String,
    val texto: String,
    val area: Area,
    val fonte: String? = null,
    val link: String? = null,
    val imagem: ReferenciaImagem? = null,
)

/** Diz a qual API pedir a imagem de uma curiosidade e com que termo. */
@Serializable
data class ReferenciaImagem(
    val fonte: Fonte,
    val termo: String,
) {
    @Serializable
    enum class Fonte {
        /** `termo` = nome científico da espécie (ex.: "Octopus vulgaris"). */
        @SerialName("inaturalist") INATURALIST,
        /** `termo` = busca na NASA Image Library (ex.: "Olympus Mons"). */
        @SerialName("nasa") NASA,
        /** `termo` = título do artigo na Wikipédia em português (ex.: "Gálio"). */
        @SerialName("wikipedia") WIKIPEDIA,
    }
}

/** Imagem já encontrada para uma curiosidade, pronta para mostrar. */
data class ImagemResolvida(
    val miniatura: String,
    val imagem: String,
    /** Autor e licença. Mostrar sempre. */
    val credito: String,
)

/** Uma foto vinda de uma API (NASA Image Library ou iNaturalist), já no formato do app. */
data class FotoCientifica(
    val id: String,
    val titulo: String,
    val descricao: String?,
    val miniatura: String,
    val imagem: String,
    val credito: String,
    val fonte: String,
    val link: String?,
    val area: Area,
    val emIngles: Boolean,
)

/**
 * Tudo o que a tela de detalhe precisa para mostrar qualquer conteúdo:
 * curiosidade do catálogo, foto do dia da NASA, foto de API ou item do usuário.
 */
data class ConteudoDetalhe(
    val titulo: String,
    val texto: String,
    val area: Area? = null,
    /** URL remota ou caminho de arquivo local. */
    val imagem: String? = null,
    val miniatura: String? = null,
    /** Linha pequena acima do título (ex.: "Curiosidade do dia · 6 nov"). */
    val rotulo: String? = null,
    val fonte: String? = null,
    val link: String? = null,
    /** Crédito/licença da imagem. */
    val credito: String? = null,
    /** Quando `true`, a tela tenta traduzir título e texto do inglês no aparelho. */
    val emIngles: Boolean = false,
    /** Aviso fixo de idioma quando a tradução já foi tentada em outra tela. */
    val avisoIdioma: String? = null,
) {
    companion object {
        fun de(c: Curiosidade, imagem: ImagemResolvida? = null) = ConteudoDetalhe(
            titulo = c.titulo,
            texto = c.texto,
            area = c.area,
            imagem = imagem?.imagem,
            miniatura = imagem?.miniatura,
            fonte = c.fonte,
            link = c.link,
            credito = imagem?.credito,
        )

        fun de(f: FotoCientifica) = ConteudoDetalhe(
            titulo = f.titulo,
            texto = f.descricao.orEmpty(),
            area = f.area,
            imagem = f.imagem,
            miniatura = f.miniatura,
            fonte = f.fonte,
            link = f.link,
            credito = f.credito,
            emIngles = f.emIngles,
        )
    }
}
