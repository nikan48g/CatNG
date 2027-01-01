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

fun formatSessionTime(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hours = safe / 3_600
    val minutes = (safe % 3_600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(java.util.Locale.ROOT, "%02d:%02d", minutes, secs)
    }
}

fun coreLabel(scene: CoreScene): String = when (scene) {
    CoreScene.Idle -> "CatNG"
    CoreScene.Xray -> "Xray"
    CoreScene.Aether -> "Aether"
    CoreScene.Uac -> "UAC"
    CoreScene.Dns -> "DNS"
}
