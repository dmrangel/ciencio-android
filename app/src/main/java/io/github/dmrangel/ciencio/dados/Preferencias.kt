package io.github.dmrangel.ciencio.dados

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.dmrangel.ciencio.dados.modelos.Area
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.armazenamento by preferencesDataStore(name = "preferencias")

/** Preferências do usuário, guardadas só no aparelho (DataStore). Mesmas chaves do app iOS. */
object Preferencias {
    /** Boolean, padrão `true`: traduz automaticamente textos em inglês (NASA). */
    private val TRADUZIR_INGLES = booleanPreferencesKey("traduzirIngles")
    /** String com a chave de uma [Area]; vazio = "Todas". */
    private val AREA_FAVORITA = stringPreferencesKey("areaFavorita")

    fun traduzirIngles(context: Context): Flow<Boolean> =
        context.armazenamento.data.map { it[TRADUZIR_INGLES] ?: true }

    suspend fun deveTraduzir(context: Context): Boolean = traduzirIngles(context).first()

    suspend fun definirTraduzirIngles(context: Context, valor: Boolean) {
        context.armazenamento.edit { it[TRADUZIR_INGLES] = valor }
    }

    /** Área favorita, ou `null` para "Todas". */
    fun areaFavorita(context: Context): Flow<Area?> =
        context.armazenamento.data.map { prefs ->
            prefs[AREA_FAVORITA]?.takeIf { it.isNotEmpty() }?.let { chave -> Area.entries.firstOrNull { it.chave == chave } }
        }

    suspend fun definirAreaFavorita(context: Context, area: Area?) {
        context.armazenamento.edit { it[AREA_FAVORITA] = area?.chave.orEmpty() }
    }
}

/** Endereços externos usados pelo app. */
object Links {
    const val SITE = "https://dmrangel.github.io/ciencio-web/"
    const val SUPORTE = "https://dmrangel.github.io/ciencio-web/suporte.html"
    const val PRIVACIDADE = "https://dmrangel.github.io/ciencio-web/privacidade.html"

    /**
     * Página do app na Play Store. Enquanto for `null` (app ainda não publicado),
     * "Avaliar" fica escondido e "Compartilhar" usa o site.
     * Depois de publicar: "https://play.google.com/store/apps/details?id=io.github.dmrangel.ciencio"
     */
    val PLAY_STORE: String? = null
}
