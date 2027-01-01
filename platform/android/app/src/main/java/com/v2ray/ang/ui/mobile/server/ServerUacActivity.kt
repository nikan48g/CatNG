package com.v2ray.ang.ui.mobile.server

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.core.UacXraySource
import com.v2ray.ang.dto.UacProfileOptions
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.UacEngine
import com.v2ray.ang.extension.toast
import com.v2ray.ang.ui.mobile.compose.FormDropdownField
import com.v2ray.ang.ui.mobile.compose.FormTextField
import com.v2ray.ang.ui.mobile.compose.SettingsSwitchItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Editor for the four UAC engines. Every profile stores its engine options as JSON in [ProfileItem.uacOptions]. */
class ServerUacActivity : BaseServerActivity() {

    override val serverConfigType: EConfigType by lazy {
        val raw = EConfigType.fromInt(intent.getIntExtra("createConfigType", EConfigType.UAC_TOR.value))
        raw?.takeIf { UacEngine.fromConfigType(it) != null } ?: EConfigType.UAC_TOR
    }

    @Composable
    override fun EditorContent() {
        val engine = requireNotNull(UacEngine.fromConfigType(serverConfigType))
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var state by remember(initialConfig) { mutableStateOf(UacEditorState.fromProfile(initialConfig)) }
        var fetching by remember { mutableStateOf(false) }
        var status by remember { mutableStateOf("") }

        fun saveNow() {
            if (isFinishing) return
            viewModel.saveServer(state.toProfile(initialConfig, serverConfigType))
        }

        fun fetch(saveAfter: Boolean) {
            if (fetching) return
            fetching = true
            status = context.getString(R.string.uac_fetching)
            scope.launch {
                val result = withContext(Dispatchers.IO) { UacXraySource.fetchBest(state.xraySourceUrl) }
                fetching = false
                result.onSuccess { uri ->
                    state = state.copy(xrayUri = uri)
                    status = context.getString(R.string.uac_fetch_success)
                    if (saveAfter) saveNow()
                }.onFailure { error ->
                    status = context.getString(R.string.uac_fetch_failed, error.message ?: error.javaClass.simpleName)
                    context.toast(status)
                }
            }
        }

        ServerEditorScaffold(
            title = engine.title,
            onSaveClick = {
                if (state.remarks.isBlank()) {
                    context.toast(R.string.server_lab_remarks)
                } else if (engine == UacEngine.XRAY && state.xrayUri.isBlank()) {
                    fetch(saveAfter = true)
                } else {
                    saveNow()
                }
            }
        ) {
            UacSectionTitle(R.string.uac_section_basic)
            FormTextField(
                label = stringResource(R.string.uac_label_required, stringResource(R.string.server_lab_remarks)),
                value = state.remarks,
                onValueChange = { state = state.copy(remarks = it) },
            )
            UacSectionTitle(R.string.uac_section_engine)
            when (engine) {
                UacEngine.XRAY -> {
                    FormTextField(
                        label = stringResource(R.string.uac_lab_xray_source),
                        value = state.xraySourceUrl,
                        onValueChange = { state = state.copy(xraySourceUrl = it) },
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                        maxLines = 3,
                        supportingText = stringResource(R.string.uac_hint_xray_source),
                    )
                    Button(
                        onClick = { fetch(saveAfter = false) },
                        enabled = !fetching,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Text(stringResource(if (fetching) R.string.uac_fetching else R.string.uac_action_fetch))
                    }
                    if (status.isNotBlank()) {
                        Text(
                            text = status,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    if (state.xrayUri.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.uac_xray_selected, state.xrayUri.take(96)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }

                UacEngine.TOR -> {
                    FormTextField(
                        label = stringResource(R.string.uac_lab_tor_country),
                        value = state.torExitCountry,
                        onValueChange = { state = state.copy(torExitCountry = it.uppercase()) },
                        placeholder = stringResource(R.string.uac_hint_tor_country),
                        maxLines = 1,
                    )
                    UacDropdown(
                        label = stringResource(R.string.uac_lab_tor_transport),
                        value = state.torTransport,
                        options = listOf("auto" to stringResource(R.string.uac_option_tor_auto), "webtunnel" to "WebTunnel", "obfs4" to "obfs4"),
                        onSelect = { state = state.copy(torTransport = it) },
                    )
                    FormTextField(
                        label = stringResource(R.string.uac_lab_tor_bridges),
                        value = state.torBridges,
                        onValueChange = { state = state.copy(torBridges = it) },
                        placeholder = stringResource(R.string.uac_hint_tor_bridges),
                        maxLines = 5,
                    )
                }

                UacEngine.POW -> {
                    UacDropdown(
                        label = stringResource(R.string.uac_lab_pow_protocol),
                        value = state.powProtocol,
                        options = listOf("masque" to "MASQUE", "wireguard" to "WireGuard"),
                        onSelect = { state = state.copy(powProtocol = it) },
                    )
                    UacDropdown(
                        label = stringResource(R.string.uac_lab_pow_masque_transport),
                        value = state.powMasqueTransport,
                        options = listOf("h3" to "HTTP/3", "h2" to "HTTP/2"),
                        onSelect = { state = state.copy(powMasqueTransport = it) },
                    )
                    UacDropdown(
                        label = stringResource(R.string.uac_lab_scan_mode),
                        value = state.powScanMode,
                        options = scanModeOptions(),
                        onSelect = { state = state.copy(powScanMode = it) },
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.uac_lab_h2_fragment),
                        summary = stringResource(R.string.uac_hint_h2_fragment),
                        checked = state.powH2Fragment,
                        onCheckedChange = { state = state.copy(powH2Fragment = it) },
                    )
                }

                UacEngine.DIRECT -> {
                    UacDropdown(
                        label = stringResource(R.string.uac_lab_direct_transport),
                        value = state.directTransport,
                        options = listOf("h2" to "H2", "h3_stun" to stringResource(R.string.uac_option_direct_h3)),
                        onSelect = { state = state.copy(directTransport = it) },
                    )
                    UacDropdown(
                        label = stringResource(R.string.uac_lab_scan_mode),
                        value = state.directScanMode,
                        options = scanModeOptions(),
                        onSelect = { state = state.copy(directScanMode = it) },
                    )
                }
            }
        }
    }

    @Composable
    private fun scanModeOptions(): List<Pair<String, String>> = listOf(
        "turbo" to stringResource(R.string.uac_option_scan_turbo),
        "balanced" to stringResource(R.string.uac_option_scan_balanced),
        "thorough" to stringResource(R.string.uac_option_scan_thorough),
    )
}

private data class UacEditorState(
    val remarks: String = "",
    val xrayUri: String = "",
    val xraySourceUrl: String = UacProfileOptions.DEFAULT_XRAY_SOURCE,
    val torExitCountry: String = "",
    val torTransport: String = "auto",
    val torBridges: String = "",
    val powProtocol: String = "masque",
    val powMasqueTransport: String = "h3",
    val powScanMode: String = "balanced",
    val powH2Fragment: Boolean = true,
    val directTransport: String = "h2",
    val directScanMode: String = "balanced",
) {
    fun toOptions(): UacProfileOptions = UacProfileOptions(
        xrayUri = xrayUri,
        xraySourceUrl = xraySourceUrl,
        torExitCountry = torExitCountry,
        torTransport = torTransport,
        torBridges = torBridges,
        powProtocol = powProtocol,
        powMasqueTransport = powMasqueTransport,
        powScanMode = powScanMode,
        powH2Fragment = powH2Fragment,
        directTransport = directTransport,
        directScanMode = directScanMode,
    ).normalized()

    fun toProfile(initial: ProfileItem, type: EConfigType): ProfileItem = initial.copy(
        configType = type,
        remarks = remarks.trim(),
        server = null,
        serverPort = null,
        dnsOptions = null,
        uacOptions = toOptions().toJson(),
    )

    companion object {
        fun fromProfile(profile: ProfileItem): UacEditorState {
            val options = UacProfileOptions.fromJson(profile.uacOptions)
            return UacEditorState(
                remarks = profile.remarks,
                xrayUri = options.xrayUri,
                xraySourceUrl = options.xraySourceUrl,
                torExitCountry = options.torExitCountry,
                torTransport = options.torTransport,
                torBridges = options.torBridges,
                powProtocol = options.powProtocol,
                powMasqueTransport = options.powMasqueTransport,
                powScanMode = options.powScanMode,
                powH2Fragment = options.powH2Fragment,
                directTransport = options.directTransport,
                directScanMode = options.directScanMode,
            )
        }
    }
}

@Composable
private fun UacSectionTitle(title: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        HorizontalDivider(
            modifier = Modifier.padding(top = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun UacDropdown(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    val current = options.firstOrNull { it.first == value }?.second ?: value
    FormDropdownField(
        label = label,
        value = current,
        options = options.map { it.second },
        onValueChange = { picked -> options.firstOrNull { it.second == picked }?.let { onSelect(it.first) } },
    )
}
