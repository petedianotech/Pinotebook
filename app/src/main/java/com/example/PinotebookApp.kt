package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.PinotebookDatabase
import com.example.data.PinotebookRepository
import com.example.data.PreferencesRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PinotebookApp : Application(), ImageLoaderFactory {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: PinotebookDatabase by lazy { PinotebookDatabase.getInstance(this) }
    val repository: PinotebookRepository by lazy { PinotebookRepository(this, database) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }

    override fun onCreate() {
        super.onCreate()
        // Create notification channels off the main thread for instant cold start
        appScope.launch {
            ReminderScheduler.ensureChannels(this@PinotebookApp)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    // Keep RAM footprint low: cap decoded image cache at 12% of app heap
                    .maxSizePercent(0.12)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(24L * 1024 * 1024) // 24 MB cap
                    .build()
            }
            .allowRgb565(true) // Halves thumbnail memory usage
            .crossfade(false) // Faster scrolling & lower GPU cost
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            runCatching {
                coil.Coil.imageLoader(this).memoryCache?.clear()
            }
        }
    }
}
