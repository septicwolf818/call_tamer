package pl.septicwolf818.calltamer.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStorage(value: String?): ThemeMode = when (value) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

enum class AppLanguage(val storageValue: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    POLISH("pl");

    companion object {
        fun fromStorage(value: String?): AppLanguage = when (value) {
            "en" -> ENGLISH
            "pl" -> POLISH
            else -> SYSTEM
        }
    }
}

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("calltamer_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, null))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    val currentLanguage: AppLanguage
        get() = AppLanguage.fromStorage(prefs.getString(KEY_LANGUAGE, null))

    // Per-type notification preferences (app-side state).
    //
    // Why app-side state and not channel importance:
    //   Android allows an app to LOWER a channel's importance but never RAISE it
    //   above the last effective value. Once a channel is at importance 0 (whether
    //   we muted it or the user did in system Settings), the app has no public
    //   API to bring it back — even deleteNotificationChannel +
    //   createNotificationChannel just re-runs the same rule. So toggling the
    //   channel's importance as our on/off state is fundamentally broken: the
    //   "off" direction always works, the "on" direction never does.
    //
    // Instead:
    //   - Channels keep their natural importance forever (the user's
    //     system-level choice, visible in Android Settings).
    //   - The in-app toggles gate *whether the app posts* the notification.
    //   - "Mute everything" is expressed by the app simply not posting.
    //   - If the user wants a hard mute, they turn the channel off in system
    //     Settings — which we can never override, and shouldn't try to.
    private val _notifyRejectedCalls = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_REJECTED, true))
    val notifyRejectedCalls: StateFlow<Boolean> = _notifyRejectedCalls.asStateFlow()
    private val _notifySilencedCalls = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_SILENCED, true))
    val notifySilencedCalls: StateFlow<Boolean> = _notifySilencedCalls.asStateFlow()
    private val _notifyBlockExpiry = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_EXPIRY, true))
    val notifyBlockExpiry: StateFlow<Boolean> = _notifyBlockExpiry.asStateFlow()

    val allNotificationsEnabled: Flow<Boolean> =
        combine(_notifyRejectedCalls, _notifySilencedCalls, _notifyBlockExpiry) { a, b, c ->
            a && b && c
        }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name.lowercase()).apply()
        _themeMode.value = mode
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.storageValue).apply()
    }

    fun setNotifyRejectedCalls(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_REJECTED, enabled).apply()
        _notifyRejectedCalls.value = enabled
    }

    fun setNotifySilencedCalls(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_SILENCED, enabled).apply()
        _notifySilencedCalls.value = enabled
    }

    fun setNotifyBlockExpiry(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_EXPIRY, enabled).apply()
        _notifyBlockExpiry.value = enabled
    }

    fun setAllNotifications(enabled: Boolean) {
        setNotifyRejectedCalls(enabled)
        setNotifySilencedCalls(enabled)
        setNotifyBlockExpiry(enabled)
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_LANGUAGE = "language"
        const val KEY_NOTIFY_REJECTED = "notify_rejected_calls"
        const val KEY_NOTIFY_SILENCED = "notify_silenced_calls"
        const val KEY_NOTIFY_EXPIRY = "notify_block_expiry"
    }
}
