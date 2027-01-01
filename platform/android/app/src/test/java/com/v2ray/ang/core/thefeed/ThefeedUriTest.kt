package com.v2ray.ang.core.thefeed

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ThefeedUriTest {

    private fun profile(
        nickname: String = "",
        domain: String = "nws.thefeed.website",
        key: String = "sarto",
        serverKey: String? = null,
        extraDomains: List<String>? = null,
    ) = ThefeedProfile(
        id = "p1",
        nickname = nickname,
        config = ThefeedConfig(
            domain = domain,
            key = key,
            serverKey = serverKey,
            extraDomains = extraDomains,
        ),
    )

    @Test
    fun `round trip keeps profile fields and strips 53 suffix`() {
        val original = profile(
            nickname = "اخبار و تحلیل",
            serverKey = "bsxz20Z9FWr1h24ATWHoo9cKwfphLpgLoJDhr-KT_f8",
            extraDomains = listOf("nws.thefeed.asia", "ws1.feedthefeed.store"),
        )
        val resolvers = listOf("8.8.8.8:53", "1.1.1.1:5353", "9.9.9.9:53")

        val uri = ThefeedUri.build(original, resolvers)
        val parsed = ThefeedUri.parse(uri)

        assertNotNull(parsed)
        assertEquals(original.config.domain, parsed!!.domain)
        assertEquals(original.config.key, parsed.key)
        assertEquals(original.nickname, parsed.nickname)
        assertEquals(original.config.serverKey, parsed.serverKey)
        assertEquals(original.config.extraDomains, parsed.extraDomains)
        assertEquals(listOf("8.8.8.8", "1.1.1.1:5353", "9.9.9.9"), parsed.resolvers)
        assertTrue(uri.endsWith("&r=8.8.8.8%2C1.1.1.1:5353%2C9.9.9.9"))
    }

    @Test
    fun `r parameter is always last and empty share keeps empty resolvers`() {
        val uri = ThefeedUri.build(profile(serverKey = "abc", extraDomains = listOf("a.example")), emptyList())

        assertTrue(uri.endsWith("&r="))
        val parsed = ThefeedUri.parse(uri)!!
        assertEquals(emptyList<String>(), parsed.resolvers)
        assertTrue(uri.indexOf("sk=") < uri.indexOf("r="))
        assertTrue(uri.indexOf("d=") < uri.indexOf("r="))
    }

    @Test
    fun `nickname equal to domain is omitted`() {
        val uri = ThefeedUri.build(profile(nickname = "nws.thefeed.website"), emptyList())
        assertFalse(uri.contains("n="))

        val parsed = ThefeedUri.parse(uri)!!
        assertEquals("", parsed.nickname)
    }

    @Test
    fun `parse rejects malformed input`() {
        assertNull(ThefeedUri.parse("https://example.com/#thefeed://x/y"))
        assertNull(ThefeedUri.parse("thefeed://"))
        assertNull(ThefeedUri.parse("thefeed:///key?r="))
        assertNull(ThefeedUri.parse("thefeed://domain/?r="))
        assertNull(ThefeedUri.parse("thefeed://dom%ZZ/key"))
        assertNull(ThefeedUri.parse("thefeed://dom/key?r=8.8.8.8%2"))
    }

    @Test
    fun `parse tolerates bad d and n encoding but keeps domain and key`() {
        val parsed = ThefeedUri.parse("thefeed://dom/key?n=%E0%A4%A&d=%ZZ&sk=%20k%20")!!
        assertEquals("dom", parsed.domain)
        assertEquals("key", parsed.key)
        assertEquals("", parsed.nickname)
        assertEquals(emptyList<String>(), parsed.extraDomains)
        assertEquals("%20k%20", parsed.serverKey)
    }

    @Test
    fun `sanitizeNickname extracts n from pasted uri and normalizes text`() {
        assertEquals(
            "My Feed",
            ThefeedUri.sanitizeNickname("thefeed://dom/key?n=My+Feed&r=8.8.8.8"),
        )
        assertEquals(
            "نام من",
            ThefeedUri.sanitizeNickname("thefeed://dom/key?n=%D9%86%D8%A7%D9%85%20%D9%85%D9%86&r="),
        )
        assertEquals(
            "Ali",
            ThefeedUri.sanitizeNickname("  Ali\u200F\u0007  📋 Copied from thefeed"),
        )
        // Control characters (including newlines and tabs) are stripped before whitespace collapses.
        assertEquals(
            "ab c",
            ThefeedUri.sanitizeNickname("a\n\tb\r c"),
        )
        val long = "x".repeat(40)
        assertEquals(32, ThefeedUri.sanitizeNickname(long).length)
    }

    @Test
    fun `server key states match web ui`() {
        val valid = "bsxz20Z9FWr1h24ATWHoo9cKwfphLpgLoJDhr-KT_f8"
        assertEquals(ThefeedUri.ServerKeyState.OK, ThefeedUri.serverKeyState(valid))
        assertEquals(ThefeedUri.ServerKeyState.NONE, ThefeedUri.serverKeyState(null))
        assertEquals(ThefeedUri.ServerKeyState.NONE, ThefeedUri.serverKeyState(""))
        assertEquals(ThefeedUri.ServerKeyState.INVALID, ThefeedUri.serverKeyState("short"))
        assertEquals(ThefeedUri.ServerKeyState.INVALID, ThefeedUri.serverKeyState("not*base64!"))
        assertEquals(32, ThefeedUri.serverKeyByteLength(valid))
    }

    @Test
    fun `seed builds five active profiles with resolver preset`() {
        var counter = 0
        val seed = ThefeedSeed.create { "id-${++counter}" }

        assertEquals(ThefeedDefaults.profiles.size, seed.items.size)
        assertEquals(5, seed.items.size)
        assertEquals("id-1", seed.activeId)
        assertTrue(seed.items.all { it.id.startsWith("id-") })
        assertEquals(seed.items.size, seed.items.map { it.id }.toSet().size)
        assertEquals(ThefeedDefaults.profiles.map { it.domain }, seed.items.map { it.config.domain })
        assertEquals(ThefeedDefaults.resolvers.toList(), seed.bank)
        assertEquals(listOf(ThefeedSeed.DEFAULT_LIST_NAME), seed.lists.map { it.name })
        assertEquals(seed.selectedList, ThefeedSeed.DEFAULT_LIST_NAME)
        assertEquals(ThefeedDefaults.resolvers.toList(), seed.activeResolvers())
        assertTrue(seed.items.all { it.config.queryMode == "single" && it.config.rateLimit == 6.0 })
    }

    @Test
    fun `engine processes require matching binary path`(@TempDir procDir: File) {
        val binary = "/data/app/lib/x86_64/libthefeed_client.so"
        fun writeProc(pid: Int, argv: String, environ: String?) {
            val dir = File(procDir, pid.toString()).apply { mkdirs() }
            File(dir, "cmdline").writeBytes(argv.toByteArray(Charsets.UTF_8))
            if (environ != null) {
                File(dir, "environ").writeBytes(environ.toByteArray(Charsets.UTF_8))
            }
        }
        writeProc(100, "$binary\u0000--port\u000012345\u0000", "PATTNG_THEFEED_OWNER=200\u0000")
        writeProc(101, "/other/bin\u0000--port\u000012345\u0000", "PATTNG_THEFEED_OWNER=200\u0000")
        writeProc(200, "com.catng.app\u0000", null)
        writeProc(102, "$binary\u0000", null)

        val found = ThefeedManager.engineProcesses(binary, procDir)
        val byPid = found.associateBy { it.pid }

        assertEquals(setOf(100, 102), byPid.keys)
        assertEquals(true, byPid.getValue(100).ownerAlive)
        assertNull(byPid.getValue(102).ownerAlive)
        assertEquals(listOf(binary, "--port", "12345"), byPid.getValue(100).argv)
        assertEquals(200, ThefeedManager.ownerPid(listOf("A=1", "PATTNG_THEFEED_OWNER=200")))
        assertNull(ThefeedManager.ownerPid(listOf("A=1")))
        assertNotEquals(true, byPid.getValue(102).ownerAlive)
    }

    @Test
    fun `engine processes report dead owner`(@TempDir procDir: File) {
        val binary = "/lib/libthefeed_client.so"
        val dir = File(procDir, "300").apply { mkdirs() }
        File(dir, "cmdline").writeBytes("$binary\u0000".toByteArray(Charsets.UTF_8))
        File(dir, "environ").writeBytes("PATTNG_THEFEED_OWNER=999\u0000".toByteArray(Charsets.UTF_8))

        val found = ThefeedManager.engineProcesses(binary, procDir)

        assertEquals(1, found.size)
        assertEquals(false, found.single().ownerAlive)
    }
}
