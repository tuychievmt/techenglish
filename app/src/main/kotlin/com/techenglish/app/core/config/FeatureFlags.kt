package com.techenglish.app.core.config

import com.techenglish.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Runtime and remote-toggleable feature flags gating experimental Stage 4B/4C capabilities.
 * Enabled by default in [BuildConfig.DEBUG] so QA/debug builds can exercise all features.
 */
object FeatureFlags {
    private val _stage4bEnabled = MutableStateFlow(BuildConfig.DEBUG)
    private val _stage4cEnabled = MutableStateFlow(BuildConfig.DEBUG)

    val stage4bEnabledFlow: StateFlow<Boolean> = _stage4bEnabled.asStateFlow()
    val stage4cEnabledFlow: StateFlow<Boolean> = _stage4cEnabled.asStateFlow()

    val stage4bEnabled: Boolean
        get() = _stage4bEnabled.value

    val stage4cEnabled: Boolean
        get() = _stage4cEnabled.value

    fun setStage4bEnabled(enabled: Boolean) {
        _stage4bEnabled.value = enabled
    }

    fun setStage4cEnabled(enabled: Boolean) {
        _stage4cEnabled.value = enabled
    }

    fun applyRemoteConfig(stage4b: Boolean? = null, stage4c: Boolean? = null) {
        stage4b?.let { _stage4bEnabled.value = it }
        stage4c?.let { _stage4cEnabled.value = it }
    }

    fun resetToDefaults() {
        _stage4bEnabled.value = BuildConfig.DEBUG
        _stage4cEnabled.value = BuildConfig.DEBUG
    }
}
