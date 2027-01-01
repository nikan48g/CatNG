package com.v2ray.ang.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.v2ray.ang.R
import com.v2ray.ang.core.DnsResolvers
import com.v2ray.ang.core.ResolverListStore
import com.v2ray.ang.core.ResolverScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** State and actions of the "New Resolver" page: remark, resolver list, scanner and log. */
class ResolverEditViewModel(
    application: Application,
    private val editingId: String?,
) : BaseViewModel(application) {
    companion object {
        fun factory(editingId: String?) = viewModelFactory {
            initializer { ResolverEditViewModel(checkNotNull(this[APPLICATION_KEY]), editingId) }
        }
    }

    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()

    private val _log = MutableStateFlow<List<AetherLogEntry>>(emptyList())
    val log: StateFlow<List<AetherLogEntry>> = _log.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _savedId = MutableStateFlow<String?>(null)
    val savedId: StateFlow<String?> = _savedId.asStateFlow()

    private val logIds = AtomicLong(0)
    private val scanCancelled = AtomicBoolean(false)
    private var scanJob: Job? = null

    init {
        val existing = editingId?.let { ResolverListStore.find(it) }
        if (existing != null && !existing.builtIn) {
            _name.value = existing.name
            _text.value = existing.resolvers.joinToString("\n")
        }
    }

    fun setName(value: String) {
        _name.value = value
    }

    fun setText(value: String) {
        _text.value = value
    }

    fun clearError() {
        _error.value = null
    }

    fun startScan() {
        if (_isScanning.value) return
        val entries = DnsResolvers.parse(_text.value)
        if (entries.isEmpty()) {
            _error.value = getString(R.string.resolver_scan_empty)
            return
        }
        scanCancelled.set(false)
        _isScanning.value = true
        _log.value = emptyList()
        appendLog(getString(R.string.resolver_scan_started, entries.size), Log.INFO)

        scanJob = viewModelScope.launch {
            try {
                val results = ResolverScanner.scan(
                    entries = entries,
                    shouldStop = { scanCancelled.get() },
                    onResult = { _, result ->
                        val message = if (result.valid) {
                            getString(R.string.resolver_scan_ok, result.entry, result.latencyMs)
                        } else {
                            getString(R.string.resolver_scan_failed, result.entry, reasonLabel(result.reason))
                        }
                        appendLog(message, if (result.valid) Log.INFO else Log.WARN)
                    },
                )
                if (!scanCancelled.get()) {
                    val valid = results.filter { it.valid }.sortedBy { it.latencyMs }
                    _text.value = valid.joinToString("\n") { it.entry }
                    appendLog(
                        getString(R.string.resolver_scan_done, valid.size, entries.size),
                        if (valid.isEmpty()) Log.WARN else Log.INFO,
                    )
                }
            } catch (_: Exception) {
                if (!scanCancelled.get()) {
                    appendLog(getString(R.string.resolver_scan_failed_all), Log.ERROR)
                }
            } finally {
                _isScanning.value = false
                scanJob = null
            }
        }
    }

    fun cancelScan() {
        if (!_isScanning.value) return
        scanCancelled.set(true)
        scanJob?.cancel()
        scanJob = null
        _isScanning.value = false
        appendLog(getString(R.string.resolver_scan_cancelled), Log.WARN)
    }

    fun save() {
        val cleanName = _name.value.trim()
        val entries = DnsResolvers.parse(_text.value)
        if (cleanName.isEmpty()) {
            _error.value = getString(R.string.resolver_error_name_required)
            return
        }
        if (entries.isEmpty()) {
            _error.value = getString(R.string.resolver_error_list_required)
            return
        }
        val invalid = entries.firstOrNull { !DnsResolvers.isValid(it) }
        if (invalid != null) {
            _error.value = getString(R.string.dns_error_resolver_invalid, invalid)
            return
        }
        val duplicate = ResolverListStore.all().firstOrNull {
            !it.builtIn && it.id != editingId && it.name.equals(cleanName, ignoreCase = true)
        }
        if (duplicate != null) {
            _error.value = getString(R.string.resolver_error_name_exists)
            return
        }
        val saved = if (editingId == null) {
            ResolverListStore.create(app, cleanName, _text.value)
        } else {
            ResolverListStore.update(app, editingId, cleanName, _text.value)
        }
        if (saved == null) {
            _error.value = getString(R.string.toast_failure)
        } else {
            _savedId.value = saved.id
        }
    }

    private fun reasonLabel(reason: String?): String = when (reason) {
        "timeout" -> getString(R.string.resolver_scan_reason_timeout)
        "invalid" -> getString(R.string.resolver_scan_reason_invalid)
        "range" -> getString(R.string.resolver_scan_reason_range)
        "bad reply" -> getString(R.string.resolver_scan_reason_bad_reply)
        "error" -> getString(R.string.resolver_scan_reason_error)
        else -> reason ?: getString(R.string.resolver_scan_reason_error)
    }

    private fun appendLog(message: String, priority: Int) {
        val entry = AetherLogEntry(
            id = logIds.incrementAndGet(),
            priority = priority,
            text = AetherLogText.Raw(message),
        )
        _log.update { (it + entry).takeLast(500) }
    }
}
