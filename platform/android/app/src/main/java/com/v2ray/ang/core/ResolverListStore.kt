package com.v2ray.ang.core

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.v2ray.ang.R
import java.io.File
import java.util.UUID

/**
 * A named resolver list shared by the DNS tunnel engine profiles (MasterDNS, StormDNS, CottenDNS,
 * Soar). The built-in list ships CatNG's own curated public resolver seed list
 * (`assets/default_resolvers.txt`); users can add scanned or hand-written lists.
 */
data class ResolverList(
    val id: String,
    val name: String,
    val resolvers: List<String>,
    val builtIn: Boolean = false,
) {
    val count: Int get() = resolvers.size
}

/** Display name of [list]; the built-in list follows the app language. */
fun ResolverList.displayName(context: Context): String =
    if (builtIn) context.getString(R.string.resolver_builtin_default_name) else name

/**
 * Persists custom resolver lists in the app's private files directory and loads the built-in list
 * from assets. Initialised once from [com.v2ray.ang.AngApplication]; engine code can resolve a
 * list id without a Context afterwards.
 */
object ResolverListStore {
    const val DEFAULT_ID = "resolver-default"
    const val DEFAULT_NAME = "Default Resolver"
    private const val BUILT_IN_ASSET = "default_resolvers.txt"
    private const val CUSTOM_FILE = "resolver_lists.json"

    private val gson = Gson()
    private val lock = Any()

    @Volatile
    private var initialized = false
    private var builtInResolvers: List<String> = emptyList()
    private var customLists: List<ResolverList> = emptyList()
    private var storageFile: File? = null

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val appContext = context.applicationContext
            builtInResolvers = loadBuiltIn(appContext)
            storageFile = File(appContext.filesDir, CUSTOM_FILE)
            customLists = readCustom(storageFile)
            initialized = true
        }
    }

    private fun ensureInitialized() {
        if (!initialized && storageFile != null) initializeFromStorage()
    }

    private fun initializeFromStorage() {
        synchronized(lock) {
            if (initialized) return
            storageFile?.let { customLists = readCustom(it) }
            initialized = true
        }
    }

    /** Loads custom lists only; requires [initialize] to have run (or a previous load). */
    private fun loadBuiltIn(context: Context): List<String> = try {
        context.assets.open(BUILT_IN_ASSET).bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith('#') }
                .distinct()
                .toList()
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun parseEntries(raw: String): List<String> =
        DnsResolvers.parse(raw).filter { DnsResolvers.isValid(it) }.distinct()

    private fun builtInList() = ResolverList(
        id = DEFAULT_ID,
        name = DEFAULT_NAME,
        resolvers = builtInResolvers,
        builtIn = true,
    )

    fun all(): List<ResolverList> {
        ensureInitialized()
        synchronized(lock) {
            return listOf(builtInList()) + customLists
        }
    }

    fun find(id: String?): ResolverList? {
        if (id.isNullOrBlank()) return null
        ensureInitialized()
        synchronized(lock) {
            if (id == DEFAULT_ID) return builtInList()
            return customLists.firstOrNull { it.id == id }
        }
    }

    /** The resolver entries of [id], or null when no list has that id. */
    fun resolvers(id: String?): List<String>? = find(id)?.resolvers

    fun create(context: Context, name: String, resolverText: String): ResolverList {
        initialize(context)
        val cleanName = name.trim()
        val list = ResolverList(
            id = "resolver-" + UUID.randomUUID().toString().replace("-", "").take(16),
            name = cleanName,
            resolvers = parseEntries(resolverText),
        )
        synchronized(lock) {
            customLists = customLists + list
            persistLocked()
        }
        return list
    }

    fun update(context: Context, id: String, name: String, resolverText: String): ResolverList? {
        initialize(context)
        if (id == DEFAULT_ID) return null
        synchronized(lock) {
            val index = customLists.indexOfFirst { it.id == id }
            if (index < 0) return null
            val updated = customLists[index].copy(name = name.trim(), resolvers = parseEntries(resolverText))
            customLists = customLists.toMutableList().also { it[index] = updated }
            persistLocked()
            return updated
        }
    }

    fun delete(context: Context, id: String): Boolean {
        initialize(context)
        if (id == DEFAULT_ID) return false
        synchronized(lock) {
            val next = customLists.filterNot { it.id == id }
            if (next.size == customLists.size) return false
            customLists = next
            persistLocked()
            return true
        }
    }

    private fun readCustom(file: File?): List<ResolverList> {
        if (file == null || !file.isFile) return emptyList()
        return try {
            val type = object : TypeToken<List<ResolverList>>() {}.type
            val loaded: List<ResolverList>? = gson.fromJson(file.readText(Charsets.UTF_8), type)
            loaded.orEmpty()
                .filter { it.id.isNotBlank() && it.id != DEFAULT_ID }
                .map { it.copy(name = it.name.trim().ifEmpty { it.id }, resolvers = it.resolvers.distinct(), builtIn = false) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistLocked() {
        val file = storageFile ?: return
        try {
            val tmp = File(file.parentFile, "$CUSTOM_FILE.tmp")
            tmp.writeText(gson.toJson(customLists), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        } catch (_: Exception) {
        }
    }

    /** Test hook: replace in-memory contents without touching storage. */
    internal fun setListsForTests(builtIn: List<String>, custom: List<ResolverList> = emptyList()) {
        synchronized(lock) {
            builtInResolvers = builtIn
            customLists = custom
            storageFile = null
            initialized = true
        }
    }
}
