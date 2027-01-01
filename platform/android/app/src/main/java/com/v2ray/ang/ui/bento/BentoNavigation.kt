package com.v2ray.ang.ui.bento

enum class MainTab { Home, Configs }

enum class BentoDestination {
    Home,
    Configs,
    Resolvers,
    Thefeed,
    Subscriptions,
    Routing,
    PerApp,
    Settings,
}

object BentoNav {
    const val MAX_TABS = 5

    val FIXED: Set<BentoDestination> = setOf(BentoDestination.Home, BentoDestination.Settings)

    val DEFAULT: List<BentoDestination> = listOf(
        BentoDestination.Home,
        BentoDestination.Configs,
        BentoDestination.Resolvers,
        BentoDestination.Thefeed,
        BentoDestination.Settings,
    )

    fun parse(raw: String?): List<BentoDestination> {
        if (raw.isNullOrBlank()) return DEFAULT
        val picked = raw.split(',')
            .mapNotNull { token ->
                val name = token.trim()
                BentoDestination.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
            }
            .distinct()
        if (picked.isEmpty()) return DEFAULT
        return normalize(picked)
    }

    fun encode(tabs: List<BentoDestination>): String =
        normalize(tabs).joinToString(",") { it.name }

    fun normalize(tabs: List<BentoDestination>): List<BentoDestination> {
        val middle = tabs.filter { it !in FIXED }.distinct().toMutableList()
        while (middle.size > MAX_TABS - FIXED.size) {
            middle.removeAt(middle.lastIndex)
        }
        return buildList {
            add(BentoDestination.Home)
            addAll(middle)
            add(BentoDestination.Settings)
        }
    }
}
