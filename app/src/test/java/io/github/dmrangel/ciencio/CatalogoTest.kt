package io.github.dmrangel.ciencio

import io.github.dmrangel.ciencio.dados.Catalogo
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.Curiosidade
import io.github.dmrangel.ciencio.dados.rede.Http
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDateTime

class CatalogoTest {
    /** Os testes de unidade rodam a partir da pasta do módulo `app`. */
    private val catalogo: List<Curiosidade> by lazy {
        Http.json.decodeFromString(File("src/main/assets/curiosidades.json").readText())
    }

    @Test
    fun catalogoCarregaSemIdsRepetidosNemTextosVazios() {
        assertTrue(catalogo.isNotEmpty())
        assertEquals("ids repetidos", catalogo.size, catalogo.map { it.id }.toSet().size)
        catalogo.forEach {
            assertTrue("título vazio em ${it.id}", it.titulo.isNotBlank())
            assertTrue("texto vazio em ${it.id}", it.texto.isNotBlank())
        }
    }

    @Test
    fun todasAsAreasTemCuriosidades() {
        Area.entries.forEach { area -> assertTrue("sem curiosidades de ${area.nome}", catalogo.any { it.area == area }) }
    }

    @Test
    fun curiosidadeDoDiaEhAMesmaODiaTodoEMudaNoDiaSeguinte() {
        val manha = LocalDateTime.of(2026, 11, 13, 9, 0).toLocalDate()
        val noite = LocalDateTime.of(2026, 11, 13, 19, 0).toLocalDate()
        val amanha = LocalDateTime.of(2026, 11, 14, 9, 0).toLocalDate()

        assertEquals(Catalogo.doDia(catalogo, manha), Catalogo.doDia(catalogo, noite))
        assertNotEquals(Catalogo.doDia(catalogo, manha), Catalogo.doDia(catalogo, amanha))
    }

    @Test
    fun curiosidadeDoDiaEhNulaParaListaVazia() {
        assertNull(Catalogo.doDia(emptyList()))
    }
}
