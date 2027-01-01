package com.v2ray.ang.enums

import com.v2ray.ang.AppConfig

/**
 * CatNG: the four bundled DNS tunnel engines. Each one runs as a native process listening on the
 * loopback SOCKS5 port [AppConfig.PORT_DNS_SOCKS]; Xray reaches it through an ordinary SOCKS
 * outbound, so a DNS profile behaves like any other profile.
 */
enum class DnsEngine(
    val configType: EConfigType,
    val protocolScheme: String,
    val binaryName: String,
    val logTag: String,
    val title: String,
) {
    MASTER(EConfigType.MASTERDNS, AppConfig.MASTERDNS, "libmasterdns_client.so", "masterdns", "MasterDNS"),
    STORM(EConfigType.STORMDNS, AppConfig.STORMDNS, "libstormdns_client.so", "stormdns", "StormDNS"),
    COTTEN(EConfigType.COTTENDNS, AppConfig.COTTENDNS, "libcottendns_client.so", "cottendns", "CottenDNS"),
    SOAR(EConfigType.SOAR, AppConfig.SOAR, "libsoar_client.so", "soar", "Soar");

    companion object {
        fun fromConfigType(type: EConfigType?): DnsEngine? = entries.firstOrNull { it.configType == type }

        fun fromScheme(scheme: String?): DnsEngine? {
            val normalized = scheme?.trim()?.trimEnd(':', '/')?.lowercase() ?: return null
            return entries.firstOrNull { it.protocolScheme.trimEnd(':', '/').lowercase() == normalized }
        }
    }
}
