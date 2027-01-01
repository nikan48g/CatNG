package com.v2ray.ang.ui.bento

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType

enum class CoreScene { Idle, Xray, Aether, Uac, Dns }

enum class SceneState { Idle, Connecting, Connected }

fun coreSceneFor(profile: ProfileItem?): CoreScene = when (profile?.configType) {
    null -> CoreScene.Idle
    EConfigType.AETHER -> CoreScene.Aether
    EConfigType.UAC_XRAY,
    EConfigType.UAC_TOR,
    EConfigType.UAC_POW,
    EConfigType.UAC_DIRECT -> CoreScene.Uac
    EConfigType.MASTERDNS,
    EConfigType.STORMDNS,
    EConfigType.COTTENDNS,
    EConfigType.SOAR -> CoreScene.Dns
    else -> CoreScene.Xray
}
