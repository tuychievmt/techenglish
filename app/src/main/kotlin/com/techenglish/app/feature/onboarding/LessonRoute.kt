package com.techenglish.app.feature.onboarding

import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId

/**
 * Navigation contract of the unified lesson screen: `lesson/{trackId}/{nodeId}?isOnboarding={isOnboarding}`.
 *
 * Phase 4 (`feature/lesson/LessonScreen`) plugs its screen into this route; until then
 * [OnboardingLessonBridgeScreen] runs the lesson so the lesson-first onboarding works end to end.
 */
object LessonRoute {
    const val ARG_TRACK_ID: String = "trackId"
    const val ARG_NODE_ID: String = "nodeId"
    const val ARG_IS_ONBOARDING: String = "isOnboarding"

    const val PATTERN: String = "lesson/{$ARG_TRACK_ID}/{$ARG_NODE_ID}?$ARG_IS_ONBOARDING={$ARG_IS_ONBOARDING}"

    fun create(trackId: LearningTrackId, nodeId: String, isOnboarding: Boolean = false): String =
        "lesson/${trackId.name}/$nodeId?$ARG_IS_ONBOARDING=$isOnboarding"

    /** Validates raw navigation arguments against the offline [TrackCatalog]; null when the route is stale. */
    fun parse(rawTrackId: String?, rawNodeId: String?, isOnboarding: Boolean): LessonRouteArgs? {
        val trackId = LearningTrackId.fromRaw(rawTrackId) ?: return null
        val nodeId = rawNodeId?.takeIf { it.isNotBlank() } ?: return null
        if (TrackCatalog.track(trackId).findNode(nodeId) == null) return null
        return LessonRouteArgs(trackId, nodeId, isOnboarding)
    }
}

data class LessonRouteArgs(
    val trackId: LearningTrackId,
    val nodeId: String,
    val isOnboarding: Boolean
)
