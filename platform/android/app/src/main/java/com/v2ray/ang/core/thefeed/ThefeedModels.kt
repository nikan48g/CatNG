package com.v2ray.ang.core.thefeed

import java.security.SecureRandom

/**
 * Wire models for Thefeed's profiles API (v0.46.1). Optional fields are nullable because the
 * engine omits empty values from its JSON and Gson bypasses Kotlin constructors.
 */
data class ThefeedConfig(
    val domain: String = "",
    val extraDomains: List<String>? = null,
    val key: String = "",
    val resolvers: List<String>? = null,
    val serverKey: String? = null,
    val queryMode: String = "single",
    val rateLimit: Double = 6.0,
    val timeout: Double? = null,
    val scatter: Int? = null,
    val autoScan: Boolean? = null,
) {
    val extraDomainsOrEmpty: List<String> get() = extraDomains.orEmpty()
    val serverKeyOrEmpty: String get() = serverKey.orEmpty()
}

data class ThefeedProfile(
    val id: String = "",
    val nickname: String = "",
    val config: ThefeedConfig = ThefeedConfig(),
    val autoUpdate: List<String>? = null,
    val autoUpdateInterval: Int? = null,
    val pinnedChannels: List<String>? = null,
) {
    val displayName: String get() = nickname.ifBlank { config.domain }
}

data class ThefeedActiveList(
    val name: String = "",
    val resolvers: List<String>? = null,
    val lastUsed: Long? = null,
) {
    val resolverItems: List<String> get() = resolvers.orEmpty()
}

data class ThefeedProfileList(
    val active: String? = null,
    val profiles: List<ThefeedProfile>? = null,
    val resolverBank: List<String>? = null,
    val activeLists: List<ThefeedActiveList>? = null,
    val selectedList: String? = null,
    /** The web UI's theme; first-run data sets "dark" to match CatNG. */
    val theme: String? = null,
    val lang: String? = null,
) {
    val activeId: String get() = active.orEmpty()
    val items: List<ThefeedProfile> get() = profiles.orEmpty()
    val bank: List<String> get() = resolverBank.orEmpty()
    val lists: List<ThefeedActiveList> get() = activeLists.orEmpty()

    fun activeProfile(): ThefeedProfile? = items.firstOrNull { it.id == activeId }
    fun activeResolvers(): List<String> =
        lists.firstOrNull { it.name.equals(selectedList.orEmpty(), ignoreCase = true) }?.resolverItems.orEmpty()
}

data class ThefeedSaveResponse(
    val ok: Boolean = false,
    val profiles: ThefeedProfileList? = null,
)

data class ThefeedBankAddResponse(
    val ok: Boolean = false,
    val added: Int = 0,
    val count: Int = 0,
    val total: Int = 0,
)

/** Builds the first-run profiles.json that the engine does not create on its own. */
object ThefeedSeed {
    const val DEFAULT_LIST_NAME = "Default"

    private val random = SecureRandom()

    fun randomId(): String {
        val bytes = ByteArray(8)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun create(idGenerator: () -> String = ::randomId): ThefeedProfileList {
        val profiles = ThefeedDefaults.profiles.map { preset ->
            ThefeedProfile(
                id = idGenerator(),
                nickname = preset.nickname,
                config = ThefeedConfig(
                    domain = preset.domain,
                    extraDomains = preset.extraDomains.takeIf { it.isNotEmpty() },
                    key = preset.key,
                    serverKey = preset.serverKey,
                    queryMode = "single",
                    rateLimit = 6.0,
                ),
            )
        }
        val resolvers = ThefeedDefaults.resolvers.toList()
        return ThefeedProfileList(
            active = profiles.firstOrNull()?.id.orEmpty(),
            profiles = profiles,
            resolverBank = resolvers,
            activeLists = listOf(ThefeedActiveList(name = DEFAULT_LIST_NAME, resolvers = resolvers)),
            selectedList = DEFAULT_LIST_NAME,
            theme = "dark",
        )
    }
}
