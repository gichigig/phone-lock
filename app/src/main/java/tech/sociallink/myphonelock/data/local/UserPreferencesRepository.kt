package tech.sociallink.myphonelock.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tech.sociallink.myphonelock.data.model.LockMode

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focus_lock_preferences")

class UserPreferencesRepository(private val context: Context) {

    companion object {
        private val KEY_DEFAULT_DURATION = intPreferencesKey("default_duration_minutes")
        private val KEY_DEFAULT_ALLOWED_PACKAGES = stringSetPreferencesKey("default_allowed_packages")
        private val KEY_LOCK_TASK_SYSTEM_INFO = booleanPreferencesKey("lock_task_system_info")
        private val KEY_LOCK_TASK_NOTIFICATIONS = booleanPreferencesKey("lock_task_notifications")
        private val KEY_LOCK_TASK_GLOBAL_ACTIONS = booleanPreferencesKey("lock_task_global_actions")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_SELECTED_LOCK_MODE = stringPreferencesKey("selected_lock_mode")

        const val DEFAULT_DURATION_MINS = 25
    }

    val defaultDurationMinutes: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_DEFAULT_DURATION] ?: DEFAULT_DURATION_MINS
    }

    val defaultAllowedPackages: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_DEFAULT_ALLOWED_PACKAGES] ?: emptySet()
    }

    val isSystemInfoAllowed: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_LOCK_TASK_SYSTEM_INFO] ?: true
    }

    val isNotificationsAllowed: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_LOCK_TASK_NOTIFICATIONS] ?: false
    }

    val isGlobalActionsAllowed: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_LOCK_TASK_GLOBAL_ACTIONS] ?: true
    }

    val hasCompletedOnboarding: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }

    val selectedLockMode: Flow<LockMode> = context.dataStore.data.map { preferences ->
        val modeName = preferences[KEY_SELECTED_LOCK_MODE]
        if (modeName != null) {
            try {
                LockMode.valueOf(modeName)
            } catch (_: Exception) {
                LockMode.SOFT_LOCK
            }
        } else {
            LockMode.SOFT_LOCK
        }
    }

    suspend fun setDefaultDuration(minutes: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_DURATION] = minutes
        }
    }

    suspend fun setDefaultAllowedPackages(packages: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[KEY_DEFAULT_ALLOWED_PACKAGES] = packages
        }
    }

    suspend fun setSystemInfoAllowed(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LOCK_TASK_SYSTEM_INFO] = enabled
        }
    }

    suspend fun setNotificationsAllowed(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LOCK_TASK_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setGlobalActionsAllowed(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LOCK_TASK_GLOBAL_ACTIONS] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setSelectedLockMode(mode: LockMode) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SELECTED_LOCK_MODE] = mode.name
        }
    }
}

