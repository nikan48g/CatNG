package com.v2ray.ang.ui.bento

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.component.ServerRowUiModel

data class BentoPick(
    val guid: String,
    val remarks: String,
    val detail: String,
    val pingMs: Long,
)

internal fun fastestPicks(
    rows: List<ServerRowUiModel>,
    selectedGuid: String?,
    limit: Int = 3,
): List<BentoPick> {
    if (limit <= 0) return emptyList()
    return rows.asSequence()
        .filter { it.guid != selectedGuid && it.testDelayMillis > 0L }
        .sortedBy { it.testDelayMillis }
        .take(limit)
        .map { BentoPick(it.guid, it.remarks, it.statistics, it.testDelayMillis) }
        .toList()
}

fun isAutoEligible(profiles: Collection<ProfileItem>): Boolean =
    profiles.none { profile ->
        when (profile.configType) {
            EConfigType.AETHER,
            EConfigType.UAC_XRAY,
            EConfigType.UAC_TOR,
            EConfigType.UAC_POW,
            EConfigType.UAC_DIRECT,
            EConfigType.MASTERDNS,
            EConfigType.STORMDNS,
            EConfigType.COTTENDNS,
            EConfigType.SOAR -> true
            else -> false
        }
    }

fun homeSceneState(isRunning: Boolean, status: MainStatus): SceneState = when {
    !isRunning -> SceneState.Idle
    status is MainStatus.Connecting -> SceneState.Connecting
    else -> SceneState.Connected
}
