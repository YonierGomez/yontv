package com.yontv.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

const val USER_AGENT = "YonTV/1.0 (Android; Media3)"

class YonTVApplication : Application(), SingletonImageLoader.Factory {

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            // Wikimedia y varios CDNs rechazan el User-Agent genérico de OkHttp.
            .addInterceptor { chain ->
                val request = chain.request()
                if (request.header("User-Agent") != null) chain.proceed(request)
                else chain.proceed(request.newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .build()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { httpClient })) }
            .crossfade(true)
            .build()
}
