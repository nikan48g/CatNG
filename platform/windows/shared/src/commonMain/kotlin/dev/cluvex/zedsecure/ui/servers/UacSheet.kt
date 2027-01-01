@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.cluvex.zedsecure.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cluvex.zedsecure.domain.config.UacProfile
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import dev.cluvex.zedsecure.ui.components.PickerField
import dev.cluvex.zedsecure.ui.platform.appVerticalScroll
import org.jetbrains.compose.resources.stringResource

@Composable
fun UacSheet(
    initial: UacProfile? = null,
    initialName: String = "",
    fixedEngine: String? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, UacProfile) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var engine by remember { mutableStateOf(fixedEngine ?: initial?.engineId ?: UacProfile.ENGINE_TOR) }
    var xrayUri by remember { mutableStateOf(initial?.xrayUri ?: "") }
    var torCountry by remember { mutableStateOf(initial?.torExitCountry ?: "") }
    var torTransport by remember { mutableStateOf(initial?.torTransport ?: "auto") }
    var torBridges by remember { mutableStateOf(initial?.torBridges ?: "") }
    var powProtocol by remember { mutableStateOf(initial?.powProtocol ?: "masque") }
    var powTransport by remember { mutableStateOf(initial?.powMasqueTransport ?: "h3") }
    var powScan by remember { mutableStateOf(initial?.powScanMode ?: "balanced") }
    var powFragment by remember { mutableStateOf(initial?.powH2Fragment ?: true) }
    var directTransport by remember { mutableStateOf(initial?.directTransport ?: "h2") }
    var directScan by remember { mutableStateOf(initial?.directScanMode ?: "balanced") }

    val draft = UacProfile(
        engine = engine,
        xrayUri = xrayUri,
        xraySourceUrl = initial?.xraySourceUrl ?: UacProfile.DEFAULT_XRAY_SOURCE,
        torExitCountry = torCountry,
        torTransport = torTransport,
        torBridges = torBridges,
        powProtocol = powProtocol,
        powMasqueTransport = powTransport,
        powScanMode = powScan,
        powH2Fragment = powFragment,
        directTransport = directTransport,
        directScanMode = directScan,
    )
    val problem = draft.problem
    val scanModes = listOf("turbo" to "Turbo", "balanced" to "Balanced", "thorough" to "Thorough")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .appVerticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(Res.string.uac_add_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            SheetField(name, Res.string.manual_remark) { name = it }
            if (fixedEngine == null) {
                PickerField(
                    label = stringResource(Res.string.uac_engine),
                    options = listOf(
                        UacProfile.ENGINE_XRAY to "UAC Xray",
                        UacProfile.ENGINE_TOR to "UAC Tor",
                        UacProfile.ENGINE_POW to "UAC PoW",
                        UacProfile.ENGINE_DIRECT to "UAC Direct",
                    ),
                    selected = engine,
                    onSelect = { engine = it },
                )
            }
            when (engine) {
                UacProfile.ENGINE_XRAY -> {
                    SheetField(
                        xrayUri,
                        Res.string.uac_xray_uri,
                        placeholder = stringResource(Res.string.uac_xray_uri_placeholder),
                        minLines = 2,
                    ) { xrayUri = it }
                }
                UacProfile.ENGINE_TOR -> {
                    SheetField(torCountry, Res.string.uac_tor_country, placeholder = "NL") { torCountry = it.uppercase() }
                    PickerField(
                        label = stringResource(Res.string.uac_tor_transport),
                        options = listOf("auto" to "Auto", "webtunnel" to "WebTunnel", "obfs4" to "obfs4"),
                        selected = torTransport,
                        onSelect = { torTransport = it },
                    )
                    SheetField(torBridges, Res.string.uac_tor_bridges, minLines = 3) { torBridges = it }
                }
                UacProfile.ENGINE_POW -> {
                    PickerField(
                        label = stringResource(Res.string.uac_pow_protocol),
                        options = listOf("masque" to "MASQUE", "wireguard" to "WireGuard"),
                        selected = powProtocol,
                        onSelect = { powProtocol = it },
                    )
                    PickerField(
                        label = stringResource(Res.string.uac_pow_transport),
                        options = listOf("h3" to "HTTP/3", "h2" to "HTTP/2"),
                        selected = powTransport,
                        onSelect = { powTransport = it },
                    )
                    PickerField(
                        label = stringResource(Res.string.uac_scan_mode),
                        options = scanModes,
                        selected = powScan,
                        onSelect = { powScan = it },
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.uac_h2_fragment),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Switch(checked = powFragment, onCheckedChange = { powFragment = it })
                    }
                }
                else -> {
                    PickerField(
                        label = stringResource(Res.string.uac_direct_transport),
                        options = listOf("h2" to "HTTP/2", "h3_stun" to "HTTP/3 STUN"),
                        selected = directTransport,
                        onSelect = { directTransport = it },
                    )
                    PickerField(
                        label = stringResource(Res.string.uac_scan_mode),
                        options = scanModes,
                        selected = directScan,
                        onSelect = { directScan = it },
                    )
                }
            }
            if (problem != null) {
                Text(
                    problem,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = { onSave(name, draft.normalized()) },
                enabled = problem == null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.action_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
