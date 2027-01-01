@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.cluvex.zedsecure.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cluvex.zedsecure.shared.resources.Res
import dev.cluvex.zedsecure.shared.resources.*
import dev.cluvex.zedsecure.ui.bento.Bento
import dev.cluvex.zedsecure.ui.bento.BentoCard
import dev.cluvex.zedsecure.ui.bento.BentoToneKind
import dev.cluvex.zedsecure.ui.bento.BentoType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CreditsPage(
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    SettingsPageScaffold(
        title = stringResource(Res.string.credits_title),
        subtitle = stringResource(Res.string.credits_subtitle),
        art = SettingsArts.Support,
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        SectionLabel(Res.string.credits_thanks)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CreditTile(Res.string.credits_cluvexstudio, Res.string.credits_cluvexstudio_role, BentoToneKind.Lime, Modifier.weight(1f))
            CreditTile(Res.string.credits_patterniha, Res.string.credits_patterniha_role, BentoToneKind.Violet, Modifier.weight(1f))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CreditTile(Res.string.credits_sarto, Res.string.credits_sarto_role, BentoToneKind.Pink, Modifier.weight(1f))
            CreditTile(Res.string.credits_floxu1, Res.string.credits_floxu1_role, BentoToneKind.Coral, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            CreditTile(Res.string.credits_dns_authors, Res.string.credits_dns_authors_role, BentoToneKind.Blue, Modifier.weight(1f))
        }

        SectionLabel(Res.string.credits_zedsecure)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            CreditTextTile(
                title = "ZedSecure · CluvexStudio",
                role = stringResource(Res.string.credits_zedsecure_body),
                kind = BentoToneKind.Stage,
                modifier = Modifier.weight(1f),
                wide = true,
            )
        }

        SectionLabel(Res.string.credits_engines)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CreditTextTile("Aether · AGPL-3.0", "WARP, MASQUE, Tor, Psiphon", BentoToneKind.Lime, Modifier.weight(1f), wide = true)
            CreditTextTile("UAC engines · AGPL-3.0", "Xray, Tor, PoW, Direct", BentoToneKind.Coral, Modifier.weight(1f), wide = true)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CreditTextTile("Thefeed · MIT", "DNS reader and messenger", BentoToneKind.Pink, Modifier.weight(1f), wide = true)
            CreditTextTile("DNS tunnels · MIT / Apache-2.0", "MasterDNS, StormDNS, CottenDNS, Soar", BentoToneKind.Cyan, Modifier.weight(1f), wide = true)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            CreditTextTile(
                title = "Xray · Psiphon · Tor · sing-box",
                role = "Matching upstream engines and pluggable transports, with hev-socks5-tunnel and zeptun.",
                kind = BentoToneKind.Violet,
                modifier = Modifier.weight(1f),
                wide = true,
            )
        }

        SectionLabel(Res.string.credits_prior)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            BentoCard(
                tone = Bento.colors.tone(BentoToneKind.Surface),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Text(
                    stringResource(Res.string.credits_prior_body),
                    style = BentoType.body(),
                    color = Bento.colors.ink,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 2.dp),
    )
}

@Composable
private fun CreditTile(
    name: StringResource,
    role: StringResource,
    kind: BentoToneKind,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    CreditCard(stringResource(name), stringResource(role), kind, modifier, wide)
}

@Composable
private fun CreditTextTile(
    title: String,
    role: String,
    kind: BentoToneKind,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    CreditCard(title, role, kind, modifier, wide)
}

@Composable
private fun CreditCard(
    title: String,
    role: String,
    kind: BentoToneKind,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    val tone = Bento.colors.tone(kind)
    val color = tone.content
    BentoCard(
        tone = tone,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (wide) 4.dp else 6.dp),
    ) {
        Text(
            title,
            style = BentoType.rowTitle().copy(fontSize = if (wide) 15.sp else 18.sp),
            color = color,
            fontWeight = FontWeight.Bold,
        )
        Text(
            role,
            style = BentoType.body().copy(fontSize = if (wide) 12.sp else 13.sp),
            color = color.copy(alpha = 0.82f),
        )
    }
}
