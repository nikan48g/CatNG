package com.v2ray.ang.ui.bento.scenes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.CoreScene
import com.v2ray.ang.ui.bento.SceneState

@Composable
fun CoreSceneHost(
    scene: CoreScene,
    state: SceneState,
    modifier: Modifier = Modifier,
) {
    val inspection = LocalInspectionMode.current
    val reduceMotion = Bento.reduceMotion || inspection
    Box(modifier = modifier) {
        when (scene) {
            CoreScene.Idle -> IdleScene(state, reduceMotion, Modifier.fillMaxSize())
            CoreScene.Xray -> XrayRoomScene(state, reduceMotion, Modifier.fillMaxSize())
            CoreScene.Aether -> AetherGateScene(state, reduceMotion, Modifier.fillMaxSize())
            CoreScene.Uac -> UacVaultScene(state, reduceMotion, Modifier.fillMaxSize())
            CoreScene.Dns -> DnsRootsScene(state, reduceMotion, Modifier.fillMaxSize())
        }
    }
}

@Composable
internal fun rememberScenePhase(
    animate: Boolean,
    durationMillis: Int,
    label: String,
): Float {
    if (!animate) return 0f
    val transition = rememberInfiniteTransition(label = label)
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = label,
    )
    return phase
}

internal fun stateOpenness(state: SceneState): Float = when (state) {
    SceneState.Idle -> 0.32f
    SceneState.Connecting -> 0.62f
    SceneState.Connected -> 1f
}
