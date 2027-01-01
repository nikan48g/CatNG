@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.cluvex.zedsecure.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import dev.cluvex.zedsecure.ui.platform.LocalPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
fun ThefeedPage(
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    val platform = LocalPlatform.current
    val tools = platform.thefeedTools
    SettingsPageScaffold(
        title = stringResource(Res.string.thefeed_title),
        subtitle = stringResource(Res.string.thefeed_subtitle),
        art = SettingsArts.Dns,
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        if (tools == null) {
            Text(
                stringResource(Res.string.thefeed_not_bundled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            return@SettingsPageScaffold
        }
        val status by tools.status.collectAsState()
        val scope = rememberCoroutineScope()
        var busy by remember { mutableStateOf(false) }
        var failure by remember { mutableStateOf("") }

        SettingsGroup(stringResource(Res.string.thefeed_title)) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val line = when {
                    busy || status.starting -> stringResource(Res.string.thefeed_starting)
                    status.running -> stringResource(Res.string.thefeed_running, status.url)
                    status.lastError.isNotBlank() -> status.lastError
                    else -> stringResource(Res.string.thefeed_stopped)
                }
                Text(
                    line,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (status.running) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (status.lastError.isNotBlank() && !status.running) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                if (failure.isNotBlank()) {
                    Text(failure, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (status.dataDir.isNotBlank()) {
                    Text(
                        stringResource(Res.string.thefeed_data_dir, status.dataDir),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SettingsGroup {
            SettingsMenuRow(
                title = if (status.running) stringResource(Res.string.thefeed_open) else stringResource(Res.string.thefeed_start),
                subtitle = status.url.ifBlank { stringResource(Res.string.thefeed_subtitle) },
                art = SettingsArts.Dns,
            ) {
                if (busy) return@SettingsMenuRow
                busy = true
                failure = ""
                scope.launch {
                    val result = runCatching { withContext(Dispatchers.IO) { tools.start().getOrThrow() } }
                    busy = false
                    result.fold(
                        onSuccess = { url -> platform.openUri(url) },
                        onFailure = { failure = it.message ?: it.toString() },
                    )
                }
            }
            if (status.running) {
                SettingsMenuRow(
                    title = stringResource(Res.string.thefeed_stop),
                    subtitle = status.url,
                    art = SettingsArts.Support,
                ) {
                    tools.stop()
                }
            }
        }

        Text(
            stringResource(Res.string.thefeed_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
        )
    }
}
