package com.v2ray.ang.ui.bento

import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.MmkvManager

object BentoPreferences {

    fun dockTabs(): List<BentoDestination> =
        BentoNav.parse(MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_DOCK_TABS))

    fun saveDockTabs(tabs: List<BentoDestination>) {
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_DOCK_TABS, BentoNav.encode(tabs))
    }

    fun settingsTiles(
        available: Collection<String>,
        defaults: List<BentoTileSlot>,
    ): BentoLayout =
        BentoTiles.decode(
            raw = MmkvManager.decodeSettingsString(AppConfig.PREF_BENTO_SETTINGS_TILES),
            available = available,
            defaults = defaults,
        )

    fun saveSettingsTiles(layout: BentoLayout) {
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_SETTINGS_TILES, BentoTiles.encode(layout))
    }

    fun dockAutoHide(): Boolean =
        MmkvManager.decodeSettingsBool(AppConfig.PREF_BENTO_DOCK_AUTO_HIDE, true)

    fun saveDockAutoHide(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_BENTO_DOCK_AUTO_HIDE, enabled)
    }
}
