package io.github.dmrangel.ciencio

import io.github.dmrangel.ciencio.dados.rede.Http
import io.github.dmrangel.ciencio.dados.rede.INaturalistServico
import io.github.dmrangel.ciencio.dados.rede.ImagensCuriosidades
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RedeTest {
    @Test
    fun soAceitaEnderecosHttps() {
        assertEquals("https://www.inaturalist.org/observations/1", Http.httpsOuNulo("https://www.inaturalist.org/observations/1"))
        assertEquals("https://images-assets.nasa.gov/a.jpg", Http.httpsOuNulo("http://images-assets.nasa.gov/a.jpg"))
        assertNull(Http.httpsOuNulo("intent://evil#Intent;end"))
        assertNull(Http.httpsOuNulo("file:///data/data/x"))
        assertNull(Http.httpsOuNulo("javascript:alert(1)"))
        assertNull(Http.httpsOuNulo(null))
        assertNull(Http.httpsOuNulo("  "))
    }

    @Test
    fun userAgentTrazContato() {
        assertTrue(Http.USER_AGENT.contains("https://"))
    }

    @Test
    fun nomeDoArquivoIgnoraParametrosDaUrl() {
        assertEquals(
            "GPS_Block_IIIA.jpg",
            ImagensCuriosidades.nomeDoArquivo("https://upload.wikimedia.org/wikipedia/commons/4/49/GPS_Block_IIIA.jpg?utm_source=pt.wikipedia.org&utm_campaign=api"),
        )
        assertEquals(
            "Gálio (metal).jpg",
            ImagensCuriosidades.nomeDoArquivo("https://upload.wikimedia.org/wikipedia/commons/9/92/G%C3%A1lio_%28metal%29.jpg").replace('_', ' '),
        )
    }

    @Test
    fun creditoDoINaturalistTemAutorELicenca() {
        assertEquals("CC BY-NC", INaturalistServico.nomeDaLicenca("cc-by-nc"))
        assertEquals("CC0", INaturalistServico.nomeDaLicenca("cc0"))
        assertEquals("Foto: Nimzee · CC BY-NC · iNaturalist", INaturalistServico.credito("Nimzee", "cc-by-nc"))
    }

    @Test
    fun referenciasDeImagemDaNasaUsamIdFixo() {
        // Busca por texto livre devolvia imagens erradas; os termos da NASA no catálogo são IDs de imagem.
        val catalogo = java.io.File("src/main/assets/curiosidades.json").readText()
        val termos = Regex(""""fonte":\s*"nasa",\s*"termo":\s*"([^"]+)"""").findAll(catalogo).map { it.groupValues[1] }.toList()
        assertTrue(termos.isNotEmpty())
        termos.forEach { assertTrue("termo da NASA não parece um ID: $it", !it.contains(' ')) }
    }
}
