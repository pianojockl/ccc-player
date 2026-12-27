package org.pianojockl.cccplayer

import android.content.Context
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.OkHttpClient
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.data.api.CccApi
import org.pianojockl.cccplayer.data.history.AppDatabase
import org.pianojockl.cccplayer.data.settings.UserSettings
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.build(appContext)

    val settings: UserSettings = UserSettings(appContext)

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(appContext.cacheDir, "http-cache"), 32L * 1024 * 1024))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(40, TimeUnit.SECONDS)
        .build()

    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val api: CccApi = CccApi(httpClient, json)

    val repository: CccRepository = CccRepository(api, database.historyDao(), settings)
}
