package com.v2ray.ang.ui.bento

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.PerAppProxyActivity
import com.v2ray.ang.ui.mobile.ResolverListActivity
import com.v2ray.ang.ui.mobile.RoutingSettingActivity
import com.v2ray.ang.ui.mobile.SettingsActivity
import com.v2ray.ang.ui.mobile.SubSettingActivity
import com.v2ray.ang.ui.mobile.ThefeedActivity
import com.v2ray.ang.ui.mobile.main.MainActivity

@StringRes
fun BentoDestination.titleRes(): Int = when (this) {
    BentoDestination.Home -> R.string.title_home
    BentoDestination.Configs -> R.string.title_configs
    BentoDestination.Resolvers -> R.string.title_resolvers
    BentoDestination.Thefeed -> R.string.title_thefeed
    BentoDestination.Subscriptions -> R.string.title_sub_setting
    BentoDestination.Routing -> R.string.routing_settings_title
    BentoDestination.PerApp -> R.string.per_app_proxy_settings
    BentoDestination.Settings -> R.string.title_settings
}

@DrawableRes
fun BentoDestination.iconRes(): Int = when (this) {
    BentoDestination.Home -> R.drawable.ic_brand_mark_24dp
    BentoDestination.Configs -> R.drawable.ic_layers_24dp
    BentoDestination.Resolvers -> R.drawable.ic_dns_24dp
    BentoDestination.Thefeed -> R.drawable.ic_thefeed_24dp
    BentoDestination.Subscriptions -> R.drawable.ic_subscriptions_24dp
    BentoDestination.Routing -> R.drawable.ic_routing_24dp
    BentoDestination.PerApp -> R.drawable.ic_per_apps_24dp
    BentoDestination.Settings -> R.drawable.ic_settings_24dp
}

fun BentoDestination.toMainTab(): MainTab? = when (this) {
    BentoDestination.Home -> MainTab.Home
    BentoDestination.Configs -> MainTab.Configs
    else -> null
}

fun landingTab(refreshAfterImport: Boolean): MainTab =
    if (refreshAfterImport) MainTab.Configs else MainTab.Home

/**
 * The tab MainActivity should show for an incoming intent.
 *
 * Refresh-after-import (scanner/url import) forces Configs so the imported profile is visible.
 * An explicit dock/back-stack request wins over everything. A notification or launcher tap on an
 * existing task carries neither extra, and [resetToHome] brings it back to Home; on initial
 * creation the restored tab is kept instead.
 */
fun nextMainTab(
    current: MainTab,
    requestedTab: String?,
    refreshAfterImport: Boolean,
    resetToHome: Boolean,
): MainTab = when {
    refreshAfterImport -> MainTab.Configs
    requestedTab == BentoNavigator.MAIN_TAB_CONFIGS -> MainTab.Configs
    requestedTab == BentoNavigator.MAIN_TAB_HOME -> MainTab.Home
    resetToHome -> MainTab.Home
    else -> current
}

object BentoNavigator {
    const val EXTRA_MAIN_TAB = "com.v2ray.ang.extra.MAIN_TAB"
    const val MAIN_TAB_HOME = "home"
    const val MAIN_TAB_CONFIGS = "configs"

    fun intent(context: Context, destination: BentoDestination): Intent {
        val intent = when (destination) {
            BentoDestination.Home -> Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_MAIN_TAB, MAIN_TAB_HOME)
            BentoDestination.Configs -> Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_MAIN_TAB, MAIN_TAB_CONFIGS)
            BentoDestination.Resolvers -> Intent(context, ResolverListActivity::class.java)
            BentoDestination.Thefeed -> Intent(context, ThefeedActivity::class.java)
            BentoDestination.Subscriptions -> Intent(context, SubSettingActivity::class.java)
            BentoDestination.Routing -> Intent(context, RoutingSettingActivity::class.java)
            BentoDestination.PerApp -> Intent(context, PerAppProxyActivity::class.java)
            BentoDestination.Settings -> Intent(context, SettingsActivity::class.java)
        }
        return intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    /**
     * Switches to a dock tab in place: an existing tab activity is reordered to the front instead
     * of being finished and recreated, the transition animation is suppressed, and the previous
     * tab stays in the task so its scroll/page state is still there when the user comes back.
     */
    fun open(context: Context, destination: BentoDestination) {
        if (context is MainActivity && (destination == BentoDestination.Home || destination == BentoDestination.Configs)) {
            return
        }
        val tabIntent = Intent(intent(context, destination)).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        context.startActivity(tabIntent)
        if (context is Activity) {
            @Suppress("DEPRECATION")
            context.overridePendingTransition(0, 0)
        }
    }
}
