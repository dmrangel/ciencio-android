package io.github.dmrangel.ciencio

import io.github.dmrangel.ciencio.dados.local.ArquivosFotos
import io.github.dmrangel.ciencio.dados.local.Armazenamento
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ArmazenamentoTest {
    @get:Rule val pastaTemporaria = TemporaryFolder()

    @Test
    fun reducaoDeFotoLimitaOLadoMaior() {
        assertEquals(1000 to 750, ArquivosFotos.dimensoesReduzidas(4000, 3000, 1000))
        assertEquals(750 to 1000, ArquivosFotos.dimensoesReduzidas(3000, 4000, 1000))
        assertEquals(800 to 600, ArquivosFotos.dimensoesReduzidas(800, 600, 1000))
    }

    @Test
    fun textoDaConfirmacaoDeApagar() {
        assertEquals("1 curiosidade", Armazenamento.descreverConteudo(1, 0))
        assertEquals("3 curiosidades e 1 foto", Armazenamento.descreverConteudo(3, 1))
        assertEquals("2 fotos", Armazenamento.descreverConteudo(0, 2))
    }

    @Test
    fun tamanhoDaPastaSomaAsSubpastas() {
        val raiz = pastaTemporaria.newFolder("conteudo")
        File(raiz, "a.bin").writeBytes(ByteArray(100))
        File(raiz, "sub/mais").mkdirs()
        File(raiz, "sub/b.bin").writeBytes(ByteArray(250))
        File(raiz, "sub/mais/c.bin").writeBytes(ByteArray(50))

        assertEquals(400L, Armazenamento.tamanhoDaPasta(raiz))
        assertEquals(0L, Armazenamento.tamanhoDaPasta(File(raiz, "nao-existe")))
    }

    @Test
    fun tamanhoLegivelEmPortugues() {
        assertEquals("512 bytes", Armazenamento.formatar(512))
        assertEquals("106 kB", Armazenamento.formatar(106_000))
        assertEquals("2,9 MB", Armazenamento.formatar(2_900_000))
    }
}
