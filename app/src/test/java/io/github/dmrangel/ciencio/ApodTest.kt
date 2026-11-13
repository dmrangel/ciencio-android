package io.github.dmrangel.ciencio

import io.github.dmrangel.ciencio.dados.rede.FotoDoDia
import io.github.dmrangel.ciencio.dados.rede.NasaServico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime

class ApodTest {
    private fun foto(
        data: String = "2026-11-06",
        tipo: String = "image",
        url: String? = "https://apod.nasa.gov/apod/image/2611/foto.jpg",
        miniatura: String? = null,
        autor: String? = null,
    ) = FotoDoDia(
        date = data,
        title = "Título",
        explanation = "Texto",
        mediaType = tipo,
        url = url,
        thumbnailUrl = miniatura,
        copyright = autor,
    )

    @Test
    fun paginaOficialEhMontadaPelaData() {
        assertEquals("https://apod.nasa.gov/apod/ap261106.html", foto(data = "2026-11-06").paginaUrl)
    }

    @Test
    fun videoUsaAMiniatura() {
        val video = foto(tipo = "video", url = "https://www.youtube.com/embed/abc", miniatura = "https://img.youtube.com/vi/abc/0.jpg")
        assertEquals("https://img.youtube.com/vi/abc/0.jpg", video.imagemUrl)
        assertTrue(video.pareceValida)
    }

    @Test
    fun creditoSemAutorEhDominioPublico() {
        assertEquals("Imagem: NASA (domínio público)", foto(autor = null).credito)
        assertEquals("Imagem: Fulano de Tal", foto(autor = "\nFulano de Tal\n").credito)
    }

    @Test
    fun respostaComOLogoDaNasaEhRecusada() {
        assertTrue(foto().pareceValida)
        assertFalse(foto(url = "https://www.nasa.gov/wp-content/themes/nasa/assets/images/nasa-logo.svg").pareceValida)
        assertFalse(foto(url = null).pareceValida)
    }

    @Test
    fun datasPedidasSeguemNovaYork() {
        // 14/11 às 00:30 em Brasília ainda é 13/11 em Nova York.
        val agora = OffsetDateTime.parse("2026-11-14T00:30:00-03:00").toInstant()
        assertEquals(listOf("2026-11-13", "2026-11-12"), NasaServico.datasApod(agora))
    }
}
