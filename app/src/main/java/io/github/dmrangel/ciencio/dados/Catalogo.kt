package io.github.dmrangel.ciencio.dados

import android.content.Context
import io.github.dmrangel.ciencio.dados.modelos.Curiosidade
import io.github.dmrangel.ciencio.dados.rede.Http
import java.time.LocalDate

/** Carrega as curiosidades em português que vêm junto com o app (`assets/curiosidades.json`). */
object Catalogo {
    fun carregar(context: Context): List<Curiosidade> = runCatching {
        val texto = context.assets.open("curiosidades.json").bufferedReader().use { it.readText() }
        Http.json.decodeFromString<List<Curiosidade>>(texto)
    }.getOrElse { emptyList() }

    /** Escolhe uma curiosidade fixa para o dia (usada quando a NASA não responde). */
    fun doDia(lista: List<Curiosidade>, data: LocalDate = LocalDate.now()): Curiosidade? =
        if (lista.isEmpty()) null else lista[(data.toEpochDay() % lista.size).toInt()]
}
