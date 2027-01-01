package com.v2ray.ang.ui.mobile.main.component

import com.v2ray.ang.R
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainAction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MainAddMenuTest {

    @Test
    fun `root offers import and manual add`() {
        val rows = addMenuRows(AddMenuScreen())
        assertEquals(2, rows.size)
        assertEquals(R.string.menu_add_title_import, rows[0].labelRes)
        assertEquals(AddMenuScreen(AddMenuLevel.IMPORT), rows[0].target)
        assertTrue(rows[0].showChevron)
        assertEquals(R.string.menu_add_title_manual, rows[1].labelRes)
        assertEquals(AddMenuScreen(AddMenuLevel.MANUAL_CATEGORIES), rows[1].target)
        assertTrue(rows[0].action == null && rows[1].action == null)
    }

    @Test
    fun `import submenu has a back row and the three import methods`() {
        val rows = addMenuRows(AddMenuScreen(AddMenuLevel.IMPORT))
        assertEquals(4, rows.size)
        assertEquals(R.string.menu_add_back, rows[0].labelRes)
        assertEquals(AddMenuLevel.ROOT, rows[0].target?.level)
        assertNull(rows[0].action)
        assertEquals(listOf(MainAction.ImportQRcode, MainAction.ImportClipboard, MainAction.ImportConfigLocal), rows.drop(1).map { it.action })
    }

    @Test
    fun `manual categories list protocols structures aether uac and dns`() {
        val rows = addMenuRows(AddMenuScreen(AddMenuLevel.MANUAL_CATEGORIES))
        assertEquals(6, rows.size)
        assertEquals(R.string.menu_add_back, rows[0].labelRes)
        assertEquals(AddMenuLevel.ROOT, rows[0].target?.level)
        assertEquals(
            listOf(AddMenuCategory.PROTOCOLS, AddMenuCategory.STRUCTURES, AddMenuCategory.AETHER, AddMenuCategory.UAC, AddMenuCategory.DNS),
            rows.drop(1).map { it.target?.category },
        )
        rows.drop(1).forEach {
            assertEquals(AddMenuLevel.MANUAL_ITEMS, it.target?.level)
            assertTrue(it.showChevron)
            assertNull(it.action)
        }
    }

    @Test
    fun `protocol items cover every manual proxy protocol`() {
        val rows = addMenuRows(AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, AddMenuCategory.PROTOCOLS))
        assertEquals(R.string.menu_add_back, rows[0].labelRes)
        assertEquals(AddMenuLevel.MANUAL_CATEGORIES, rows[0].target?.level)
        val actions = rows.drop(1).mapNotNull { it.action as? MainAction.ImportManually }.map { it.type }
        assertEquals(
            listOf(
                EConfigType.VMESS, EConfigType.VLESS, EConfigType.SHADOWSOCKS, EConfigType.SOCKS, EConfigType.HTTP,
                EConfigType.TROJAN, EConfigType.WIREGUARD, EConfigType.HYSTERIA2, EConfigType.MASQUE,
            ).map { it.value },
            actions,
        )
    }

    @Test
    fun `aether category holds the aether editor`() {
        val rows = addMenuRows(AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, AddMenuCategory.AETHER))
        assertEquals(R.string.menu_add_back, rows[0].labelRes)
        assertEquals(
            listOf(EConfigType.AETHER.value),
            rows.drop(1).map { (it.action as MainAction.ImportManually).type },
        )
    }

    @Test
    fun `uac category holds all four uac engines`() {
        val rows = addMenuRows(AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, AddMenuCategory.UAC))
        assertEquals(R.string.menu_add_back, rows[0].labelRes)
        assertEquals(
            listOf(EConfigType.UAC_XRAY.value, EConfigType.UAC_TOR.value, EConfigType.UAC_POW.value, EConfigType.UAC_DIRECT.value),
            rows.drop(1).map { (it.action as MainAction.ImportManually).type },
        )
    }

    @Test
    fun `structure and dns items map to their editors`() {
        val structures = addMenuRows(AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, AddMenuCategory.STRUCTURES))
        assertEquals(R.string.menu_add_back, structures[0].labelRes)
        assertEquals(
            listOf(EConfigType.POLICYGROUP.value, EConfigType.PROXYCHAIN.value),
            structures.drop(1).map { (it.action as MainAction.ImportManually).type },
        )

        val dns = addMenuRows(AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, AddMenuCategory.DNS))
        assertEquals(R.string.menu_add_back, dns[0].labelRes)
        assertEquals(
            listOf("MasterDNS", "StormDNS", "CottenDNS", "Soar"),
            dns.drop(1).map { com.v2ray.ang.enums.DnsEngine.fromConfigType(EConfigType.fromInt((it.action as MainAction.ImportManually).type))?.title },
        )
        assertEquals(
            listOf(EConfigType.MASTERDNS.value, EConfigType.STORMDNS.value, EConfigType.COTTENDNS.value, EConfigType.SOAR.value),
            dns.drop(1).map { (it.action as MainAction.ImportManually).type },
        )
    }

    @Test
    fun `back rows walk the menu tree one level at a time`() {
        val dnsItems = AddMenuScreen(AddMenuLevel.MANUAL_ITEMS, AddMenuCategory.DNS)
        val categories = addMenuRows(dnsItems).first().target
        assertEquals(AddMenuScreen(AddMenuLevel.MANUAL_CATEGORIES), categories)
        val root = addMenuRows(categories!!).first().target
        assertEquals(AddMenuScreen(AddMenuLevel.ROOT), root)
        assertEquals(AddMenuScreen(AddMenuLevel.ROOT), addMenuRows(AddMenuScreen(AddMenuLevel.IMPORT)).first().target)
    }
}
