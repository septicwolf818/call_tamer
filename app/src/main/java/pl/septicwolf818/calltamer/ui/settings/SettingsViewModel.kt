package pl.septicwolf818.calltamer.ui.settings

import android.Manifest
import android.app.role.RoleManager
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.septicwolf818.calltamer.data.preferences.AppLanguage
import pl.septicwolf818.calltamer.data.preferences.SettingsRepository
import pl.septicwolf818.calltamer.data.preferences.ThemeMode
import pl.septicwolf818.calltamer.data.repository.BlockRepository
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val blockRepository: BlockRepository
) : ViewModel() {

    private val _isScreenRoleHeld = MutableStateFlow(false)
    val isScreenRoleHeld: StateFlow<Boolean> = _isScreenRoleHeld.asStateFlow()

    val notifyRejectedCalls: StateFlow<Boolean> = settingsRepository.notifyRejectedCalls
    val notifySilencedCalls: StateFlow<Boolean> = settingsRepository.notifySilencedCalls
    val notifyBlockExpiry: StateFlow<Boolean> = settingsRepository.notifyBlockExpiry

    val allNotificationsEnabled: StateFlow<Boolean> = settingsRepository.allNotificationsEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = notifyRejectedCalls.value &&
                notifySilencedCalls.value &&
                notifyBlockExpiry.value
        )

    private val _isIgnoringBatteryOptimizations = MutableStateFlow(false)
    val isIgnoringBatteryOptimizations: StateFlow<Boolean> =
        _isIgnoringBatteryOptimizations.asStateFlow()

    private val _hasPhoneCallFgsPermission = MutableStateFlow(false)
    val hasPhoneCallFgsPermission: StateFlow<Boolean> =
        _hasPhoneCallFgsPermission.asStateFlow()

    val activeBlockCount: StateFlow<Int> = blockRepository.observeActiveRules()
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode

    val currentLanguage: AppLanguage
        get() = settingsRepository.currentLanguage

    init {
        checkRoleStatus()
        refreshBatteryOptimizationStatus()
        refreshPhoneCallFgsPermission()
    }

    fun checkRoleStatus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
            _isScreenRoleHeld.value = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        settingsRepository.setThemeMode(mode)
    }

    fun setNotifyRejectedCalls(enabled: Boolean) {
        settingsRepository.setNotifyRejectedCalls(enabled)
    }

    fun setNotifySilencedCalls(enabled: Boolean) {
        settingsRepository.setNotifySilencedCalls(enabled)
    }

    fun setNotifyBlockExpiry(enabled: Boolean) {
        settingsRepository.setNotifyBlockExpiry(enabled)
    }

    fun setAllNotificationsEnabled(enabled: Boolean) {
        settingsRepository.setAllNotifications(enabled)
    }

    fun setLanguage(language: AppLanguage) {
        settingsRepository.setLanguage(language)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager.applicationLocales = when (language) {
                AppLanguage.ENGLISH -> LocaleList.forLanguageTags("en")
                AppLanguage.POLISH -> LocaleList.forLanguageTags("pl")
                AppLanguage.SYSTEM -> LocaleList.getEmptyLocaleList()
            }
        }
    }

    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            if (powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } else {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = android.net.Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun refreshBatteryOptimizationStatus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            _isIgnoringBatteryOptimizations.value =
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }
    }

    fun refreshPhoneCallFgsPermission() {
        _hasPhoneCallFgsPermission.value =
            context.checkSelfPermission(
                Manifest.permission.FOREGROUND_SERVICE_PHONE_CALL
            ) == PackageManager.PERMISSION_GRANTED
    }
}
