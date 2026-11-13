package io.github.dmrangel.ciencio.dados.rede

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class ErroApi(val status: Int) : IOException(
    when (status) {
        429 -> "Muitas requisições. Tente de novo em alguns minutos."
        else -> "O servidor respondeu com erro $status."
    }
)

/** O servidor respondeu 200, mas com dados que não fazem sentido. */
class RespostaInvalida : IOException("O servidor respondeu com dados inesperados.")

/** Cliente HTTP mínimo usado por todos os serviços. */
object Http {
    /** A Wikimedia e o iNaturalist pedem um User-Agent que identifique o app. */
    const val USER_AGENT = "ciencio-android/0.1 (app educacional)"

    val cliente: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { cadeia ->
            cadeia.proceed(cadeia.request().newBuilder().header("User-Agent", USER_AGENT).build())
        }
        .build()

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun url(base: String, parametros: Map<String, String>): String {
        val construtor = base.toHttpUrl().newBuilder()
        parametros.forEach { (chave, valor) -> construtor.addQueryParameter(chave, valor) }
        return construtor.build().toString()
    }

    suspend fun texto(url: String): String = withContext(Dispatchers.IO) {
        cliente.newCall(Request.Builder().url(url).build()).execute().use { resposta ->
            if (!resposta.isSuccessful) throw ErroApi(resposta.code)
            resposta.body?.string() ?: ""
        }
    }

    suspend inline fun <reified T> get(url: String): T = json.decodeFromString(texto(url))
}
