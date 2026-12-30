package com.example.c001apk.compose

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.logic.update.UpdateInstaller
import com.example.c001apk.compose.util.BoundedImageInterceptor
import com.example.c001apk.compose.util.AddCookiesInterceptor
import com.example.c001apk.compose.util.PreviewImageFileLoader
import com.example.c001apk.imageviewer.ImageViewer
import com.example.c001apk.compose.util.dp
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import me.zhanghai.android.appiconloader.coil.AppIconFetcher
import me.zhanghai.android.appiconloader.coil.AppIconKeyer
import okhttp3.OkHttpClient

/** Created by bggRGjQaUbCoE on 2024/5/29 */
lateinit var c001Application: C001Application

@HiltAndroidApp
class C001Application : Application(), ImageLoaderFactory {

    @Inject lateinit var updateInstaller: UpdateInstaller

    override fun onCreate() {
        super.onCreate()

        c001Application = this
        updateInstaller.initialize(this)
        registerActivityLifecycleCallbacks(
            com.example.c001apk.compose.logic.network.CaptchaCoordinator,
        )
        registerActivityLifecycleCallbacks(
            com.example.c001apk.compose.logic.update.ApkDownloadInstaller,
        )
        com.example.c001apk.compose.logic.network.session.ApiSessions.initialize(this)
        ImageViewer.initialize(PreviewImageFileLoader(this)) { AppLanguage.wrap(it) }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .crossfade(true)
            .okHttpClient {
                OkHttpClient.Builder()
                    .addNetworkInterceptor(AddCookiesInterceptor)
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .callTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
            }
            .components {
                add(BoundedImageInterceptor())
                add(AppIconKeyer())
                add(AppIconFetcher.Factory(48.dp, false, this@C001Application))
            }
            .build()
}
