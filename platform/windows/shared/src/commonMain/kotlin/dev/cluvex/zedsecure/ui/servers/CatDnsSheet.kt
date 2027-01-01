@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.cluvex.zedsecure.ui.servers

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import dev.cluvex.zedsecure.domain.config.CatDnsProfile
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import dev.cluvex.zedsecure.ui.components.PickerField
import dev.cluvex.zedsecure.ui.platform.appVerticalScroll
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CatDnsSheet(
    initial: CatDnsProfile? = null,
    initialName: String = "",
    onDismiss: () -> Unit,
    onSave: (name: String, CatDnsProfile) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var engine by remember { mutableStateOf(initial?.engineId ?: CatDnsProfile.ENGINE_MASTER) }
    var domains by remember { mutableStateOf(initial?.domains ?: "") }
    var key by remember { mutableStateOf(initial?.encryptionKey ?: "") }
    var method by remember { mutableStateOf(initial?.encryptionMethod ?: 1) }
    var resolvers by remember { mutableStateOf(initial?.resolvers ?: "") }
    var cottenPreset by remember { mutableStateOf(initial?.cottenPreset ?: "default") }
    var cottenMode by remember { mutableStateOf(initial?.cottenTunnelMode ?: "legacy") }
    var cottenTransport by remember { mutableStateOf(initial?.cottenTransport ?: "preset") }
    var cottenIpMode by remember { mutableStateOf(initial?.cottenIpMode ?: "auto") }
    var soarTransport by remember { mutableStateOf(initial?.soarTransport ?: "auto") }
    var soarDiscovery by remember { mutableStateOf(initial?.soarDiscovery ?: true) }
    var soarCountry by remember { mutableStateOf(initial?.soarCountry ?: "IR") }
    var advancedOpen by remember { mutableStateOf(false) }

    val draft = CatDnsProfile(
        engine = engine,
        domains = domains,
        encryptionKey = key,
        encryptionMethod = method,
        resolvers = resolvers,
        cottenPreset = cottenPreset,
        cottenTunnelMode = cottenMode,
        cottenTransport = cottenTransport,
        cottenIpMode = cottenIpMode,
        soarTransport = soarTransport,
        soarDiscovery = soarDiscovery,
        soarCountry = soarCountry,
    )
    val problem = draft.problem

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
                stringResource(Res.string.catdns_add_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            SheetField(name, Res.string.manual_remark) { name = it }
            PickerField(
                label = stringResource(Res.string.catdns_engine),
                options = listOf(
                    CatDnsProfile.ENGINE_MASTER to "MasterDNS",
                    CatDnsProfile.ENGINE_STORM to "StormDNS",
                    CatDnsProfile.ENGINE_COTTEN to "CottenDNS",
                    CatDnsProfile.ENGINE_SOAR to "Soar",
                ),
                selected = engine,
                onSelect = { engine = it },
            )
            SheetField(
                domains,
                Res.string.catdns_domains,
                placeholder = if (engine == CatDnsProfile.ENGINE_SOAR) "t.example.com" else "t.example.com",
            ) { domains = it }
            if (engine == CatDnsProfile.ENGINE_SOAR) {
                SheetField(key, Res.string.catdns_soar_key) { key = it }
            } else {
                SheetField(key, Res.string.catdns_key) { key = it }
                PickerField(
                    label = stringResource(Res.string.catdns_method),
                    options = listOf(0 to "None", 1 to "XOR", 2 to "ChaCha20", 3 to "AES-128-GCM", 4 to "AES-192-GCM", 5 to "AES-256-GCM"),
                    selected = method,
                    onSelect = { method = it },
                )
            }
            SheetField(
                resolvers,
                Res.string.catdns_resolvers,
                placeholder = "8.8.8.8\n1.1.1.1",
                minLines = 2,
            ) { resolvers = it }

            TextButton(onClick = { advancedOpen = !advancedOpen }) {
                Text(stringResource(Res.string.catdns_advanced))
            }
            AnimatedVisibility(advancedOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (engine == CatDnsProfile.ENGINE_COTTEN) {
                        PickerField(
                            label = stringResource(Res.string.catdns_cotten_mode),
                            options = listOf("legacy" to "Legacy", "cottenmax" to "CottenMax"),
                            selected = cottenMode,
                            onSelect = { cottenMode = it },
                        )
                        PickerField(
                            label = stringResource(Res.string.catdns_cotten_preset),
                            options = listOf("default" to "Default", "speed" to "Speed", "survival" to "Survival", "tcp-survival" to "TCP survival"),
                            selected = cottenPreset,
                            onSelect = { cottenPreset = it },
                        )
                        PickerField(
                            label = stringResource(Res.string.catdns_cotten_transport),
                            options = listOf("preset" to "Preset", "auto" to "Auto", "udp" to "UDP", "tcp" to "TCP", "dot" to "DoT", "doh" to "DoH", "doh3" to "DoH3", "doq" to "DoQ"),
                            selected = cottenTransport,
                            onSelect = { cottenTransport = it },
                        )
                        PickerField(
                            label = stringResource(Res.string.catdns_cotten_ip_mode),
                            options = listOf("auto" to "Auto", "dual" to "Dual", "ipv4" to "IPv4", "ipv6" to "IPv6"),
                            selected = cottenIpMode,
                            onSelect = { cottenIpMode = it },
                        )
                    }
                    if (engine == CatDnsProfile.ENGINE_SOAR) {
                        PickerField(
                            label = stringResource(Res.string.catdns_soar_transport),
                            options = listOf("auto" to "Auto", "on" to "On", "only" to "Only", "off" to "Off"),
                            selected = soarTransport,
                            onSelect = { soarTransport = it },
                        )
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(Res.string.catdns_soar_discovery),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Switch(checked = soarDiscovery, onCheckedChange = { soarDiscovery = it })
                        }
                        SheetField(soarCountry, Res.string.catdns_soar_country, placeholder = "IR") { soarCountry = it }
                    }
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

@Composable
internal fun SheetField(
    value: String,
    labelRes: StringResource,
    placeholder: String? = null,
    minLines: Int = 1,
    error: String? = null,
    supporting: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(labelRes)) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        isError = error != null,
        supportingText = (error ?: supporting)?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    )
}
