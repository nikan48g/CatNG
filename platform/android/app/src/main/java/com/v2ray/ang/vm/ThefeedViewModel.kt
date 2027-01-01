package com.v2ray.ang.vm

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.v2ray.ang.R
import com.v2ray.ang.core.thefeed.ThefeedConfig
import com.v2ray.ang.core.thefeed.ThefeedManager
import com.v2ray.ang.core.thefeed.ThefeedProfile
import com.v2ray.ang.core.thefeed.ThefeedProfileList
import com.v2ray.ang.core.thefeed.ThefeedUri
import com.v2ray.ang.util.QRCodeDecoder
import com.v2ray.ang.util.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Profile list and share/import flows for the native Thefeed section. The engine itself is
 * owned by [ThefeedManager]; every mutation here talks to its loopback API.
 */
class ThefeedViewModel(application: Application) : BaseViewModel(application) {
    companion object {
        val Factory = viewModelFactory {
            initializer { ThefeedViewModel(checkNotNull(this[APPLICATION_KEY])) }
        }
    }

    private val _profiles = MutableStateFlow<ThefeedProfileList?>(null)
    val profiles: StateFlow<ThefeedProfileList?> = _profiles.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private val _qrCode = MutableStateFlow<Bitmap?>(null)
    val qrCode: StateFlow<Bitmap?> = _qrCode.asStateFlow()

    private val _resolverPrompt = MutableStateFlow<ThefeedUri.Parsed?>(null)
    val resolverPrompt: StateFlow<ThefeedUri.Parsed?> = _resolverPrompt.asStateFlow()

    private var qrJob: Job? = null

    fun reload() {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            try {
                _profiles.value = ThefeedManager.loadProfiles(app)
                _loadError.value = null
            } catch (e: Exception) {
                if (_profiles.value == null) _loadError.value = friendlyMessage(e)
                else toastError(friendlyMessage(e))
            } finally {
                _loading.value = false
            }
        }
    }

    fun saveProfile(profile: ThefeedProfile, isUpdate: Boolean, onDone: (Boolean) -> Unit = {}) {
        launchOperation({
            if (isUpdate) {
                ThefeedManager.updateProfile(app, profile, skipCheck = true)
            } else {
                ThefeedManager.createProfile(app, profile, skipCheck = true)
            }
        }, onDone)
    }

    fun deleteProfile(profileId: String, onDone: (Boolean) -> Unit = {}) {
        launchOperation({ ThefeedManager.deleteProfile(app, profileId, skipCheck = true) }, onDone)
    }

    fun activateProfile(profileId: String) {
        if (_busy.value || _profiles.value?.activeId == profileId) return
        _busy.value = true
        viewModelScope.launch {
            try {
                ThefeedManager.switchProfile(app, profileId, skipCheck = true)
                _profiles.value = ThefeedManager.loadProfiles(app)
            } catch (e: Exception) {
                toastError(friendlyMessage(e))
            } finally {
                _busy.value = false
            }
        }
    }

    /** Resolvers packed into a shared link: the default share source is the shared bank. */
    private fun shareResolvers(list: ThefeedProfileList?): List<String> {
        if (list == null) return emptyList()
        return list.bank.ifEmpty { list.activeResolvers() }
    }

    private fun shareUri(profile: ThefeedProfile): String =
        ThefeedUri.build(profile, shareResolvers(_profiles.value))

    fun shareClipboard(profile: ThefeedProfile) {
        val uri = shareUri(profile)
        if (uri.isEmpty()) {
            toastError(R.string.toast_none_data)
            return
        }
        Utils.setClipboard(app, uri)
        toastSuccess(R.string.toast_success)
    }

    fun shareQrCode(profile: ThefeedProfile) {
        val uri = shareUri(profile)
        if (uri.isEmpty()) {
            toastError(R.string.toast_none_data)
            return
        }
        dismissQrCode()
        qrJob = viewModelScope.launch {
            val bitmap = withContext(Dispatchers.Default) { QRCodeDecoder.createQRCode(uri) }
            if (bitmap == null) toastError(R.string.toast_failure) else _qrCode.value = bitmap
        }
    }

    fun dismissQrCode() {
        qrJob?.cancel()
        qrJob = null
        _qrCode.value = null
    }

    /**
     * Parses a `thefeed://` link (clipboard or QR). If the link carries resolvers and the shared
     * bank already has entries, asks before merging them; otherwise merges automatically.
     */
    fun importFromText(raw: String) {
        val parsed = ThefeedUri.parse(raw.trim()) ?: run {
            toastError(R.string.thefeed_import_invalid)
            return
        }
        val bankCount = _profiles.value?.bank?.size ?: 0
        if (parsed.resolvers.isNotEmpty() && bankCount > 0) {
            _resolverPrompt.value = parsed
        } else {
            finishImport(parsed, addResolvers = parsed.resolvers.isNotEmpty())
        }
    }

    fun cancelResolverPrompt() {
        _resolverPrompt.value = null
    }

    fun finishImport(parsed: ThefeedUri.Parsed, addResolvers: Boolean) {
        _resolverPrompt.value = null
        if (_busy.value) return
        val profile = ThefeedProfile(
            id = "",
            nickname = parsed.nickname.ifEmpty { parsed.domain },
            config = ThefeedConfig(
                domain = parsed.domain,
                extraDomains = parsed.extraDomains.takeIf { it.isNotEmpty() },
                key = parsed.key,
                serverKey = parsed.serverKey.ifEmpty { null },
                queryMode = "single",
                rateLimit = 6.0,
            ),
        )
        launchOperation({
            if (addResolvers && parsed.resolvers.isNotEmpty()) {
                // A bad resolver list must not stop the profile from being imported, like upstream.
                try {
                    ThefeedManager.addResolversToBank(app, parsed.resolvers)
                } catch (_: Exception) {
                }
            }
            ThefeedManager.createProfile(app, profile, skipCheck = true)
        }, onSuccess = { toastSuccess(R.string.thefeed_import_success) })
    }

    private fun launchOperation(
        block: suspend () -> ThefeedProfileList,
        onDone: (Boolean) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (_busy.value) {
            onDone(false)
            return
        }
        _busy.value = true
        viewModelScope.launch {
            var ok = false
            try {
                _profiles.value = block()
                _loadError.value = null
                ok = true
                onSuccess()
            } catch (e: Exception) {
                toastError(friendlyMessage(e))
            } finally {
                _busy.value = false
            }
            onDone(ok)
        }
    }

    private fun friendlyMessage(e: Exception): String {
        val raw = e.message?.trim().orEmpty()
        if (raw.contains("invalid domain", ignoreCase = true)) return getString(R.string.thefeed_domain_invalid)
        return raw.ifEmpty { getString(R.string.toast_failure) }
    }
}
