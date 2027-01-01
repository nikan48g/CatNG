package com.v2ray.ang.ui.bento

enum class BentoTileSize(val code: Char, val cols: Int, val rows: Int) {
    Small('s', 1, 1),
    Wide('w', 2, 1),
    Tall('t', 1, 2);

    fun next(): BentoTileSize = when (this) {
        Small -> Wide
        Wide -> Tall
        Tall -> Small
    }
}

data class BentoTileSlot(val key: String, val size: BentoTileSize)

data class BentoLayout(
    val visible: List<BentoTileSlot>,
    val hidden: List<String>,
) {
    fun with(key: String, size: BentoTileSize = BentoTileSize.Small): BentoLayout =
        BentoLayout(
            visible = visible.filterNot { it.key == key } + BentoTileSlot(key, size),
            hidden = hidden.filterNot { it == key },
        )

    fun without(key: String): BentoLayout {
        if (visible.none { it.key == key }) return this
        return BentoLayout(
            visible = visible.filterNot { it.key == key },
            hidden = (hidden + key).distinct(),
        )
    }

    fun resized(key: String): BentoLayout =
        BentoLayout(
            visible = visible.map { slot ->
                if (slot.key == key) slot.copy(size = slot.size.next()) else slot
            },
            hidden = hidden,
        )

    fun moved(key: String, index: Int): BentoLayout {
        val from = visible.indexOfFirst { it.key == key }
        if (from < 0) return this
        val list = visible.toMutableList()
        val slot = list.removeAt(from)
        list.add(index.coerceIn(0, list.size), slot)
        return BentoLayout(list, hidden)
    }
}

data class BentoPlaced(
    val slot: BentoTileSlot,
    val col: Int,
    val row: Int,
    val cols: Int,
    val rows: Int,
)

object BentoTiles {

    fun decode(
        raw: String?,
        available: Collection<String>,
        defaults: List<BentoTileSlot>,
    ): BentoLayout {
        val allowed = available.toSet()
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) {
            val visible = defaults
                .filter { it.key in allowed }
                .distinctBy { it.key }
            return BentoLayout(visible, emptyList())
        }

        val visiblePart = text.substringBefore('|')
        val hiddenPart = if ('|' in text) text.substringAfter('|') else ""
        val seen = HashSet<String>()

        val visible = visiblePart.split(',').mapNotNull { item ->
            val key = item.substringBefore(':').trim()
            if (key.isEmpty() || key !in allowed || !seen.add(key)) return@mapNotNull null
            val size = item.substringAfter(':', "").trim().firstOrNull()
                ?.let { code -> BentoTileSize.entries.firstOrNull { it.code == code } }
                ?: defaultSize(key, defaults)
            BentoTileSlot(key, size)
        }

        val hidden = hiddenPart.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it in allowed && seen.add(it) }
            .distinct()

        val missing = ArrayList<BentoTileSlot>()
        defaults.forEach { slot ->
            if (slot.key in allowed && seen.add(slot.key)) {
                missing += slot
            }
        }
        available.forEach { key ->
            if (seen.add(key)) {
                missing += BentoTileSlot(key, BentoTileSize.Small)
            }
        }

        return BentoLayout(visible + missing, hidden)
    }

    fun encode(layout: BentoLayout): String {
        val visible = layout.visible.joinToString(",") { "${it.key}:${it.size.code}" }
        val hidden = layout.hidden.joinToString(",")
        return if (layout.hidden.isEmpty()) visible else "$visible|$hidden"
    }

    fun reset(available: Collection<String>, defaults: List<BentoTileSlot>): BentoLayout =
        decode(null, available, defaults)

    fun pack(slots: List<BentoTileSlot>, columns: Int): List<BentoPlaced> {
        val width = columns.coerceAtLeast(1)
        val taken = ArrayList<BooleanArray>()

        fun free(row: Int, col: Int): Boolean = row >= taken.size || !taken[row][col]

        fun take(row: Int, col: Int) {
            while (taken.size <= row) taken += BooleanArray(width)
            taken[row][col] = true
        }

        val placed = ArrayList<BentoPlaced>(slots.size)
        for (slot in slots) {
            val w = slot.size.cols.coerceAtMost(width).coerceAtLeast(1)
            val h = slot.size.rows.coerceAtLeast(1)
            var row = 0
            var done = false
            while (!done) {
                for (col in 0..width - w) {
                    val fits = (row until row + h).all { r ->
                        (col until col + w).all { c -> free(r, c) }
                    }
                    if (fits) {
                        for (r in row until row + h) {
                            for (c in col until col + w) take(r, c)
                        }
                        placed += BentoPlaced(slot, col, row, w, h)
                        done = true
                        break
                    }
                }
                row++
            }
        }
        return placed
    }

    fun rowsOf(placed: List<BentoPlaced>): Int =
        placed.maxOfOrNull { it.row + it.rows } ?: 0

    private fun defaultSize(key: String, defaults: List<BentoTileSlot>): BentoTileSize =
        defaults.firstOrNull { it.key == key }?.size ?: BentoTileSize.Small
}
