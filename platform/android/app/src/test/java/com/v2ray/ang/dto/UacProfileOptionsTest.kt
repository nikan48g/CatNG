package com.v2ray.ang.dto

import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.UacEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UacProfileOptionsTest {
    @Test
    fun `uac engine types map to the four config types and schemes`() {
        assertEquals(EConfigType.UAC_XRAY, UacEngine.XRAY.configType)
        assertEquals(EConfigType.UAC_TOR, UacEngine.TOR.configType)
        assertEquals(EConfigType.UAC_POW, UacEngine.POW.configType)
        assertEquals(EConfigType.UAC_DIRECT, UacEngine.DIRECT.configType)
        assertEquals(UacEngine.DIRECT, UacEngine.fromScheme("uac-direct:"))
        assertEquals(false, UacEngine.XRAY.usesNativeCore)
        assertEquals(true, UacEngine.TOR.usesNativeCore)
        assertEquals(true, UacEngine.POW.usesNativeCore)
        assertEquals(true, UacEngine.DIRECT.usesNativeCore)
    }

    @Test
    fun `options normalize values and round trip through json`() {
        val options = UacProfileOptions(
            xrayUri = "  vless://x  ",
            xraySourceUrl = " ",
            torExitCountry = " us ",
            torTransport = "Obfs4",
            torBridges = "  obfs4 line  ",
            powProtocol = "WIREGUARD",
            powMasqueTransport = "H2",
            powScanMode = "fast",
            powH2Fragment = false,
            directTransport = "h3_stun",
            directScanMode = "DEEP",
        ).normalized()
        assertEquals("vless://x", options.xrayUri)
        assertEquals(UacProfileOptions.DEFAULT_XRAY_SOURCE, options.xraySourceUrl)
        assertEquals("US", options.torExitCountry)
        assertEquals("obfs4", options.torTransport)
        assertEquals("obfs4 line", options.torBridges)
        assertEquals("wireguard", options.powProtocol)
        assertEquals("h2", options.powMasqueTransport)
        assertEquals("balanced", options.powScanMode)
        assertEquals(false, options.powH2Fragment)
        assertEquals("h3_stun", options.directTransport)
        assertEquals("balanced", options.directScanMode)

        val restored = UacProfileOptions.fromJson(options.toJson())
        assertEquals(options, restored)
        assertEquals(UacProfileOptions(), UacProfileOptions.fromJson("not json"))
        assertNull(UacProfileOptions.normalizeCountry("USA").ifBlank { null })
        assertEquals("DE", UacProfileOptions.normalizeCountry("de"))
    }

    @Test
    fun `xray parser accepts only supported links`() {
        assertNull(com.v2ray.ang.core.UacXraySource.parseUri(""))
        assertNull(com.v2ray.ang.core.UacXraySource.parseUri("https://example.com/config"))
        assertNull(com.v2ray.ang.core.UacXraySource.parseUri("vmess://abc"))
    }
}
