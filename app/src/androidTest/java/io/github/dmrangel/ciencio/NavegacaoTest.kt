package io.github.dmrangel.ciencio

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Testes de interface: rodam num emulador ou aparelho (Android Studio ou `./gradlew connectedAndroidTest`). */
@RunWith(AndroidJUnit4::class)
class NavegacaoTest {
    @get:Rule val regra = createAndroidComposeRule<MainActivity>()

    @Test
    fun abreComAsTresAbas() {
        regra.onNodeWithText("Descobrir").assertExists()
        regra.onNodeWithText("Fotos").assertExists()
        regra.onNodeWithText("Minhas").assertExists()
    }

    @Test
    fun maisAbreOFormularioECancelarFecha() {
        regra.onNodeWithText("Minhas").performClick()
        regra.onNodeWithContentDescription("Adicionar curiosidade ou foto").performClick()
        regra.onNodeWithText("Nova curiosidade").assertExists()
        regra.onNodeWithContentDescription("Cancelar").performClick()
        regra.onNodeWithText("Nova curiosidade").assertDoesNotExist()
    }

    @Test
    fun engrenagemAbreAjustesQueLevaACreditos() {
        regra.onNodeWithText("Minhas").performClick()
        regra.onNodeWithContentDescription("Ajustes").performClick()
        regra.onNodeWithText("Créditos e licenças").performClick()
        regra.onNodeWithText("Space Grotesk").assertExists()
        regra.onNodeWithContentDescription("Voltar").performClick()
        regra.onNodeWithContentDescription("Voltar").performClick()
        regra.onNodeWithText("Créditos e licenças").assertDoesNotExist()
    }
}
