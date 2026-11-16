package io.github.dmrangel.ciencio

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import io.github.dmrangel.ciencio.dados.rede.Http

class CiencioApp : Application(), SingletonImageLoader.Factory {
    /**
     * As imagens são baixadas com o mesmo cliente HTTP das APIs, que se identifica no User-Agent.
     * Com o identificador padrão ("okhttp/..."), a Wikimedia recusa as imagens com erro 403.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { Http.cliente })) }
            .build()
}
