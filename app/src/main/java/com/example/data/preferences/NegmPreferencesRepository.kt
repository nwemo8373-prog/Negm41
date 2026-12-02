package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.negmDataStore: DataStore<Preferences> by preferencesDataStore(name = "negm_settings")

data class NegmUserPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val activeEnvironmentId: String? = null,
    val githubOwner: String = "OWNER",
    val githubRepo: String = "REPOSITORY",
    val isKeepAlive24x7Enabled: Boolean = true,
    val isNotificationBridgeEnabled: Boolean = true,
    val bridgedPackages: Set<String> = DEFAULT_BRIDGED_PACKAGES,
    val savedSafTreeUri: String? = null,
    val lastNotifiedReleaseTag: String? = null
) {
    companion object {
        val DEFAULT_BRIDGED_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "org.thoughtcrime.securesms"
        )
    }
}

class NegmPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ACTIVE_ENV_ID = stringPreferencesKey("active_env_id")
        val GITHUB_OWNER = stringPreferencesKey("github_owner")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val KEEP_ALIVE_24_7 = booleanPreferencesKey("keep_alive_24_7")
        val NOTIFICATION_BRIDGE = booleanPreferencesKey("notification_bridge")
        val BRIDGED_PACKAGES = stringSetPreferencesKey("bridged_packages")
        val SAVED_SAF_TREE_URI = stringPreferencesKey("saved_saf_tree_uri")
        val LAST_NOTIFIED_TAG = stringPreferencesKey("last_notified_tag")
    }

    val preferences: Flow<NegmUserPreferences> = context.negmDataStore.data.map { prefs ->
        NegmUserPreferences(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            activeEnvironmentId = prefs[Keys.ACTIVE_ENV_ID],
            githubOwner = prefs[Keys.GITHUB_OWNER] ?: "OWNER",
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "REPOSITORY",
            isKeepAlive24x7Enabled = prefs[Keys.KEEP_ALIVE_24_7] ?: true,
            isNotificationBridgeEnabled = prefs[Keys.NOTIFICATION_BRIDGE] ?: true,
            bridgedPackages = prefs[Keys.BRIDGED_PACKAGES]
                ?: NegmUserPreferences.DEFAULT_BRIDGED_PACKAGES,
            savedSafTreeUri = prefs[Keys.SAVED_SAF_TREE_URI],
            lastNotifiedReleaseTag = prefs[Keys.LAST_NOTIFIED_TAG]
        )
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.negmDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setActiveEnvironmentId(envId: String?) {
        context.negmDataStore.edit {
            if (envId == null) it.remove(Keys.ACTIVE_ENV_ID) else it[Keys.ACTIVE_ENV_ID] = envId
        }
    }

    suspend fun setGitHubRepo(owner: String, repo: String) {
        context.negmDataStore.edit {
            it[Keys.GITHUB_OWNER] = owner.trim().ifBlank { "OWNER" }
            it[Keys.GITHUB_REPO] = repo.trim().ifBlank { "REPOSITORY" }
        }
    }

    suspend fun setKeepAlive24x7(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.KEEP_ALIVE_24_7] = enabled }
    }

    suspend fun setNotificationBridge(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_BRIDGE] = enabled }
    }

    suspend fun toggleBridgedPackage(packageName: String, enabled: Boolean) {
        context.negmDataStore.edit { prefs ->
            val current = prefs[Keys.BRIDGED_PACKAGES]
                ?: NegmUserPreferences.DEFAULT_BRIDGED_PACKAGES
            prefs[Keys.BRIDGED_PACKAGES] = if (enabled) current + packageName else current - packageName
        }
    }

    suspend fun setSavedSafTreeUri(uriString: String?) {
        context.negmDataStore.edit {
            if (uriString == null) it.remove(Keys.SAVED_SAF_TREE_URI)
            else it[Keys.SAVED_SAF_TREE_URI] = uriString
        }
    }

    suspend fun setLastNotifiedReleaseTag(tag: String) {
        context.negmDataStore.edit { it[Keys.LAST_NOTIFIED_TAG] = tag }
    }
}
