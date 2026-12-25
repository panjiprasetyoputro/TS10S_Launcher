package com.panji.headunitlauncher.data.theme

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Method

/**
 * Tracks vehicle headlight / illumination (ILL) state from Topway MCU signals
 * and Android system night mode configuration changes.
 */
class McuIlluminationRepository(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isHeadlightNight = MutableStateFlow(readCurrentNightState())
    val isHeadlightNight: StateFlow<Boolean> = _isHeadlightNight.asStateFlow()

    private var lastMcuBroadcastState: Boolean? = null
    private var isRegistered = false
    private var pollingEnabled = false
    private var pollJob: Job? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
                refresh()
                return
            }
            val parsed = parseIlluminationIntent(intent)
            if (parsed != null) {
                lastMcuBroadcastState = parsed
                // Prefer authoritative MCU system property/setting if available
                _isHeadlightNight.value = readMcuPropertyOrSetting() ?: parsed
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun start() {
        if (!isRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_CONFIGURATION_CHANGED)
                MCU_ILL_ACTIONS.forEach { addAction(it) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            isRegistered = true
        }
        refresh()
        updatePollingJob()
    }

    fun setPollingEnabled(enabled: Boolean) {
        if (pollingEnabled == enabled) return
        pollingEnabled = enabled
        updatePollingJob()
    }

    private fun updatePollingJob() {
        pollJob?.cancel()
        pollJob = null
        if (!pollingEnabled || !isRegistered) return
        pollJob = scope.launch {
            while (true) {
                delay(3000L)
                refreshAsync()
            }
        }
    }

    fun stop() {
        if (isRegistered) {
            runCatching { context.unregisterReceiver(receiver) }
            isRegistered = false
        }
        pollJob?.cancel()
        pollJob = null
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        val uiNight = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val mcuProp = readMcuPropertyOrSetting()
        _isHeadlightNight.value = mcuProp ?: lastMcuBroadcastState ?: uiNight
    }

    fun refresh() {
        _isHeadlightNight.value = readCurrentNightState()
    }

    private fun refreshAsync() {
        scope.launch {
            val next = withContext(Dispatchers.IO) { readCurrentNightState() }
            _isHeadlightNight.value = next
        }
    }

    private fun readCurrentNightState(): Boolean {
        val mcuProp = readMcuPropertyOrSetting()
        if (mcuProp != null) return mcuProp
        lastMcuBroadcastState?.let { return it }
        return isSystemNightMode(context.resources.configuration)
    }

    private fun readMcuPropertyOrSetting(): Boolean? {
        for (key in SYSTEM_SETTING_KEYS) {
            val sysVal = runCatching { Settings.System.getInt(context.contentResolver, key) }.getOrNull()
            if (sysVal != null) return sysVal != 0
            val globalVal = runCatching { Settings.Global.getInt(context.contentResolver, key) }.getOrNull()
            if (globalVal != null) return globalVal != 0
        }
        for (prop in SYSTEM_PROPERTY_KEYS) {
            val raw = readSystemProperty(prop) ?: continue
            when (raw.trim().lowercase()) {
                "1", "true", "on", "yes" -> return true
                "0", "false", "off", "no" -> return false
            }
        }
        return null
    }

    private fun readSystemProperty(key: String): String? {
        return runCatching {
            val method = systemPropertiesGetMethod ?: return null
            val value = method.invoke(null, key, "") as? String
            value?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    companion object {
        @SuppressLint("PrivateApi")
        private val systemPropertiesGetMethod: Method? = runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            clazz.getMethod("get", String::class.java, String::class.java)
        }.getOrNull()
        private val MCU_ILL_ACTIONS = listOf(
            "com.tw.ill",
            "com.tw.ACTION_ILL",
            "com.tw.car.ill",
            "com.tw.ACTION_ILL_STATE",
            "com.ts.ill",
            "com.ts.MainUI.ILL",
            "com.fyt.ill",
            "com.autonavi.amapauto.ill",
        )

        private val EXTRA_KEYS = listOf("ill", "state", "status", "value", "night", "isNight", "light", "headlight")
        private val SYSTEM_SETTING_KEYS = listOf("tw_ill_state", "ill_state", "car_ill_state", "headlight_state")
        private val SYSTEM_PROPERTY_KEYS = listOf("tw.ill", "persist.tw.ill", "sys.tw.ill", "sys.fyt.ill")

        fun isSystemNightMode(config: Configuration): Boolean {
            return (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }

        fun parseIlluminationIntent(intent: Intent): Boolean? {
            val extras = intent.extras ?: return null
            for (key in EXTRA_KEYS) {
                if (!extras.containsKey(key)) continue
                @Suppress("DEPRECATION")
                when (val value = extras.get(key)) {
                    is Boolean -> return value
                    is Number -> return value.toInt() != 0
                    is String -> when (value.trim().lowercase()) {
                        "1", "true", "on", "yes", "night" -> return true
                        "0", "false", "off", "no", "day" -> return false
                    }
                }
            }
            return null
        }
    }
}
