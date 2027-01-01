package com.v2ray.ang.ui.bento

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BentoTilesTest {

    private val defaults = listOf(
        BentoTileSlot("a", BentoTileSize.Small),
        BentoTileSlot("b", BentoTileSize.Wide),
        BentoTileSlot("c", BentoTileSize.Tall),
    )

    @Test
    fun defaultLayoutUsesDefaultsAndHiddenTail() {
        assertEquals(
            BentoLayout(defaults, emptyList()),
            BentoTiles.reset(listOf("a", "b", "c"), defaults),
        )
        assertEquals(
            BentoLayout(defaults.take(2), emptyList()),
            BentoTiles.decode(null, listOf("a", "b"), defaults),
        )
        assertEquals(
            BentoLayout(listOf(BentoTileSlot("a", BentoTileSize.Small)), listOf("b")),
            BentoTiles.decode("a:s|b,c", listOf("a", "b"), defaults),
        )
    }

    @Test
    fun encodeDecodeRoundTripsVisibleSizesAndHidden() {
        val layout = BentoLayout(
            visible = listOf(
                BentoTileSlot("a", BentoTileSize.Wide),
                BentoTileSlot("c", BentoTileSize.Small),
            ),
            hidden = listOf("b"),
        )
        val encoded = BentoTiles.encode(layout)
        assertEquals("a:w,c:s|b", encoded)
        assertEquals(layout, BentoTiles.decode(encoded, listOf("a", "b", "c"), defaults))
    }

    @Test
    fun newAvailableKeysAppearAndUnknownKeysDrop() {
        val layout = BentoTiles.decode("a:w,unknown:s|b", listOf("a", "b", "d"), defaults)
        assertEquals(
            listOf(
                BentoTileSlot("a", BentoTileSize.Wide),
                BentoTileSlot("d", BentoTileSize.Small),
            ),
            layout.visible,
        )
        assertEquals(listOf("b"), layout.hidden)
    }

    @Test
    fun resizeCyclesSmallWideTallAndClampsUnknown() {
        assertEquals(BentoTileSize.Wide, BentoTileSize.Small.next())
        assertEquals(BentoTileSize.Tall, BentoTileSize.Wide.next())
        assertEquals(BentoTileSize.Small, BentoTileSize.Tall.next())

        val layout = BentoLayout(listOf(BentoTileSlot("a", BentoTileSize.Small)), emptyList())
        assertEquals(BentoTileSize.Wide, layout.resized("a").visible.single().size)
        assertEquals(BentoTileSize.Tall, layout.resized("a").resized("a").visible.single().size)
        assertEquals(BentoTileSize.Small, layout.resized("a").resized("a").resized("a").visible.single().size)
        assertEquals(layout, layout.resized("missing"))

        val fallback = BentoTiles.decode("a:z", listOf("a"), listOf(BentoTileSlot("a", BentoTileSize.Wide)))
        assertEquals(BentoTileSize.Wide, fallback.visible.single().size)
    }

    @Test
    fun withoutMovesToHiddenAndWithRestoresAtEnd() {
        val layout = BentoLayout(defaults, emptyList())
        val withoutB = layout.without("b")
        assertEquals(listOf("a", "c"), withoutB.visible.map { it.key })
        assertEquals(listOf("b"), withoutB.hidden)
        assertEquals(withoutB, withoutB.without("b"))

        val restored = withoutB.with("b")
        assertEquals(listOf("a", "c", "b"), restored.visible.map { it.key })
        assertEquals(emptyList<String>(), restored.hidden)

        val restoredWide = withoutB.with("b", BentoTileSize.Wide)
        assertEquals(BentoTileSize.Wide, restoredWide.visible.last().size)
    }

    @Test
    fun movedClampsToVisibleBounds() {
        val layout = BentoLayout(defaults, emptyList())
        assertEquals(listOf("c", "a", "b"), layout.moved("c", 0).visible.map { it.key })
        assertEquals(listOf("a", "b", "c"), layout.moved("c", 99).visible.map { it.key })
        assertEquals(listOf("a", "b", "c"), layout.moved("a", -5).visible.map { it.key })
        assertEquals(listOf("a", "c", "b"), layout.moved("b", 2).visible.map { it.key })
        assertEquals(layout, layout.moved("missing", 0))
    }

    @Test
    fun packPlacesWideAndTallTilesInTwoAndFourColumns() {
        val slots = listOf(
            BentoTileSlot("a", BentoTileSize.Wide),
            BentoTileSlot("b", BentoTileSize.Small),
            BentoTileSlot("c", BentoTileSize.Small),
        )
        val two = BentoTiles.pack(slots, 2)
        assertEquals(listOf(BentoPlaced(slots[0], 0, 0, 2, 1), BentoPlaced(slots[1], 0, 1, 1, 1), BentoPlaced(slots[2], 1, 1, 1, 1)), two)
        assertEquals(2, BentoTiles.rowsOf(two))

        val four = BentoTiles.pack(slots, 4)
        assertEquals(listOf(BentoPlaced(slots[0], 0, 0, 2, 1), BentoPlaced(slots[1], 2, 0, 1, 1), BentoPlaced(slots[2], 3, 0, 1, 1)), four)
        assertEquals(1, BentoTiles.rowsOf(four))

        val tall = listOf(BentoTileSlot("t", BentoTileSize.Tall), BentoTileSlot("s", BentoTileSize.Small))
        assertEquals(
            listOf(BentoPlaced(tall[0], 0, 0, 1, 2), BentoPlaced(tall[1], 1, 0, 1, 1)),
            BentoTiles.pack(tall, 2),
        )
        val narrow = BentoTiles.pack(listOf(BentoTileSlot("w", BentoTileSize.Wide)), 1)
        assertEquals(listOf(BentoPlaced(BentoTileSlot("w", BentoTileSize.Wide), 0, 0, 1, 1)), narrow)
    }
}
