package com.draxilmotion.liftarm

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache

class LiftarmApplication : Application(), ImageLoaderFactory {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(com.draxilmotion.liftarm.util.AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        com.draxilmotion.liftarm.util.AppBackup.applyPending(this)
        com.draxilmotion.liftarm.util.AppLanguage.ensureDefault(this)
        Thread {
            cacheDir.resolve("image_cache").deleteRecursively()
            cacheDir.listFiles { f -> f.isFile && f.name.startsWith("project_share_") }?.forEach { it.delete() }
        }.start()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .diskCache {
                DiskCache.Builder()
                    .directory(filesDir.resolve("image_cache"))
                    .maxSizeBytes(60L * 1024 * 1024)
                    .build()
            }
            .okHttpClient {
                okhttp3.OkHttpClient.Builder()
                    .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(90, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
    }
}
