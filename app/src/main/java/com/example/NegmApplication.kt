package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.core.security.KeystoreCryptoManager
import com.example.core.util.HostInfoProvider
import com.example.core.util.NetworkMonitor
import com.example.data.local.NegmDatabase
import com.example.data.preferences.NegmPreferencesRepository
import com.example.marketplace.MarketplaceManager
import com.example.notifications.NegmNotificationChannels
import com.example.notifications.NegmWatchdogWorker
import com.example.storage.VirtualStorageManager
import com.example.updater.GitHubReleaseService
import com.example.virtualization.CompatibilityWorkspaceEngineAdapter
import com.example.virtualization.NativeVirtualizationHook
import com.example.virtualization.VirtualAppManager
import com.example.virtualization.VirtualEnvironmentManager

class NegmContainer(app: Application) {
    val cryptoManager = KeystoreCryptoManager()
    val hostInfoProvider = HostInfoProvider(app)
    val networkMonitor = NetworkMonitor(app)
    val database = NegmDatabase.getInstance(app)
    val preferencesRepository = NegmPreferencesRepository(app)
    val storageManager = VirtualStorageManager(app, cryptoManager)
    val engineAdapter = CompatibilityWorkspaceEngineAdapter(storageManager)
    val nativeVirtualizationHook = NativeVirtualizationHook(hostInfoProvider)
    val environmentManager = VirtualEnvironmentManager(
        environmentDao = database.environmentDao(),
        appDao = database.appDao(),
        backupDao = database.backupDao(),
        journalDao = database.operationJournalDao(),
        storageManager = storageManager,
        engineAdapter = engineAdapter,
        cryptoManager = cryptoManager
    )
    val appManager = VirtualAppManager(
        context = app,
        appDao = database.appDao(),
        cryptoManager = cryptoManager
    )
    val marketplaceManager = MarketplaceManager(
        context = app,
        storageManager = storageManager,
        appManager = appManager,
        cryptoManager = cryptoManager
    )
    val releaseService = GitHubReleaseService()
}

class NegmApplication : Application(), Configuration.Provider {
    lateinit var container: NegmContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = NegmContainer(this)
        NegmNotificationChannels.ensureChannels(this)
        NegmWatchdogWorker.schedule(this)
    }
}
