package com.techenglish.app.core.config

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Runtime and remote-toggleable feature flags for Stage 4B/4C modules.
 * All production-ready sections are enabled by default in both debug and release builds
 * and can still be disabled remotely via [applyRemoteConfig].
 */
object FeatureFlags {
    const val DEFAULT_STAGE_4B_ENABLED = true
    const val DEFAULT_STAGE_4C_ENABLED = true

    private val _stage4bEnabled = MutableStateFlow(DEFAULT_STAGE_4B_ENABLED)
    private val _stage4cEnabled = MutableStateFlow(DEFAULT_STAGE_4C_ENABLED)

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
        _stage4bEnabled.value = DEFAULT_STAGE_4B_ENABLED
        _stage4cEnabled.value = DEFAULT_STAGE_4C_ENABLED
    }
}
