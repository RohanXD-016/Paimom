package com.dartotsu.app

import android.app.Application
import com.dartotsu.app.data.local.DartotsuDatabase
import com.dartotsu.app.data.local.PreferencesRepository
import com.dartotsu.app.data.remote.AnilistClient
import com.dartotsu.app.data.repository.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var currentToken: String = ""

    val preferencesRepository = PreferencesRepository(application)
    val database = DartotsuDatabase.getInstance(application)
    val anilistClient = AnilistClient(tokenProvider = { currentToken })
    val mediaRepository = MediaRepository(
        anilistClient = anilistClient,
        mediaEntryDao = database.mediaEntryDao(),
        searchHistoryDao = database.searchHistoryDao(),
        preferencesRepository = preferencesRepository,
    )

    init {
        appScope.launch {
            preferencesRepository.preferences.collectLatest { prefs ->
                currentToken = prefs.anilistToken
            }
        }
    }
}

class DartotsuApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
