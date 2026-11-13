package io.github.dmrangel.ciencio.dados.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import io.github.dmrangel.ciencio.dados.modelos.Area
import io.github.dmrangel.ciencio.dados.modelos.ConteudoDetalhe
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Curiosidade criada pelo usuário. Fica salva só no aparelho. */
@Entity(tableName = "minhas_curiosidades")
data class MinhaCuriosidade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val texto: String,
    val area: String,
    /** Caminho do arquivo da foto em `files/fotos`, ou null. */
    val caminhoFoto: String? = null,
    val criadaEm: Long = System.currentTimeMillis(),
)

/** Foto adicionada pelo usuário. Fica salva só no aparelho. */
@Entity(tableName = "minhas_fotos")
data class MinhaFoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val legenda: String,
    val area: String,
    val caminhoFoto: String,
    val criadaEm: Long = System.currentTimeMillis(),
)

@Dao
interface ConteudoLocalDao {
    @Query("SELECT * FROM minhas_curiosidades ORDER BY criadaEm DESC")
    fun curiosidades(): Flow<List<MinhaCuriosidade>>

    @Query("SELECT * FROM minhas_fotos ORDER BY criadaEm DESC")
    fun fotos(): Flow<List<MinhaFoto>>

    @Insert suspend fun inserirCuriosidade(curiosidade: MinhaCuriosidade)
    @Insert suspend fun inserirFoto(foto: MinhaFoto)
    @Delete suspend fun apagarCuriosidade(curiosidade: MinhaCuriosidade)
    @Delete suspend fun apagarFoto(foto: MinhaFoto)

    @Query("DELETE FROM minhas_curiosidades") suspend fun apagarTodasCuriosidades()
    @Query("DELETE FROM minhas_fotos") suspend fun apagarTodasFotos()
}

@Database(entities = [MinhaCuriosidade::class, MinhaFoto::class], version = 1, exportSchema = false)
abstract class Banco : RoomDatabase() {
    abstract fun dao(): ConteudoLocalDao

    companion object {
        const val NOME_ARQUIVO = "ciencio.db"

        @Volatile private var instancia: Banco? = null

        fun obter(context: Context): Banco = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, Banco::class.java, NOME_ARQUIVO)
                .build()
                .also { instancia = it }
        }
    }
}

private val formatoData = SimpleDateFormat("d MMM", Locale("pt", "BR"))

fun MinhaCuriosidade.paraDetalhe() = ConteudoDetalhe(
    titulo = titulo,
    texto = texto,
    area = Area.daChave(area),
    imagem = caminhoFoto,
    rotulo = "Adicionada em " + formatoData.format(Date(criadaEm)),
    fonte = "Você",
)

fun MinhaFoto.paraDetalhe() = ConteudoDetalhe(
    titulo = legenda.ifBlank { "Sem legenda" },
    texto = "",
    area = Area.daChave(area),
    imagem = caminhoFoto,
    rotulo = "Adicionada em " + formatoData.format(Date(criadaEm)),
    fonte = "Você",
)
