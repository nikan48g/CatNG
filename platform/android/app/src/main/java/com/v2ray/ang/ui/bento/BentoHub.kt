package com.v2ray.ang.ui.bento

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.v2ray.ang.R

data class BentoHubEntry(
    val key: String,
    val title: String,
    val summary: String,
    @DrawableRes val iconRes: Int,
    val tone: BentoToneKind,
    val keywords: List<String>,
    val onClick: () -> Unit,
)

internal fun bentoHubMatches(entry: BentoHubEntry, query: String): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    return entry.title.contains(needle, ignoreCase = true) ||
        entry.summary.contains(needle, ignoreCase = true) ||
        entry.keywords.any { it.contains(needle, ignoreCase = true) }
}

private class HubDragState {
    var key by mutableStateOf<String?>(null)
    var offset by mutableStateOf(Offset.Zero)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoHub(
    entries: List<BentoHubEntry>,
    layout: BentoLayout,
    onLayoutChange: (BentoLayout) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
    defaults: List<BentoTileSlot> = entries.map { BentoTileSlot(it.key, BentoTileSize.Small) },
) {
    val c = Bento.colors
    val configuration = LocalConfiguration.current
    val columns = if (configuration.screenWidthDp >= 600) 4 else 2
    val density = LocalDensity.current

    var query by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf(false) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val dragState = remember { HubDragState() }

    BackHandler(enabled = editing && !showHidden) {
        editing = false
    }

    val entriesByKey = remember(entries) { entries.associateBy { it.key } }
    val searching = query.isNotBlank()
    val editMode = editing && !searching

    val visibleKeys = layout.visible.map { it.key }.filter { it in entriesByKey }
    val filteredKeys = if (!searching) {
        visibleKeys
    } else {
        visibleKeys.filter { key -> entriesByKey[key]?.let { bentoHubMatches(it, query) } == true }
    }
    val slotByKey = layout.visible.associateBy { it.key }
    val placed = remember(filteredKeys, slotByKey, columns) {
        BentoTiles.pack(
            filteredKeys.map { key -> slotByKey[key] ?: BentoTileSlot(key, BentoTileSize.Small) },
            columns,
        )
    }
    val totalRows = BentoTiles.rowsOf(placed)
    val hiddenKeys = layout.hidden.filter { it in entriesByKey }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        header()
        BentoSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.menu_item_search),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BentoMetrics.gutter, vertical = 4.dp),
        )

        if (editMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BentoMetrics.gutter, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BentoChip(
                    label = stringResource(R.string.bento_hub_add_hidden),
                    selected = false,
                    onClick = { showHidden = true },
                    trailing = hiddenKeys.size.takeIf { it > 0 }?.toString(),
                )
                BentoChip(
                    label = stringResource(R.string.bento_hub_reset),
                    selected = false,
                    onClick = {
                        onLayoutChange(BentoTiles.reset(entries.map { it.key }, defaults))
                    },
                )
                Spacer(Modifier.weight(1f))
                BentoChip(
                    label = stringResource(R.string.bento_hub_done),
                    selected = true,
                    onClick = { editing = false },
                )
            }
        } else if (visibleKeys.isNotEmpty()) {
            Text(
                text = stringResource(R.string.bento_hub_edit_hint),
                style = MaterialTheme.typography.labelMedium,
                color = c.muted,
                modifier = Modifier.padding(horizontal = BentoMetrics.gutter + 4.dp, vertical = 2.dp),
            )
        }

        if (placed.isEmpty()) {
            if (searching) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = BentoMetrics.gutter, vertical = 24.dp)
                        .clip(BentoShapes.card())
                        .background(c.surface)
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BentoBadge(
                            iconRes = R.drawable.ic_search_24dp,
                            container = c.surface2,
                            content = c.muted,
                            size = 56.dp,
                            shape = RoundedCornerShape(20.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.bento_hub_empty_search),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = BentoMetrics.gutter, vertical = 24.dp)
                        .clip(BentoShapes.card())
                        .background(c.surface)
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BentoBadge(
                        iconRes = R.drawable.ic_layers_24dp,
                        container = c.surface2,
                        content = c.muted,
                        size = 56.dp,
                        shape = RoundedCornerShape(20.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.bento_hub_empty_layout),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BentoChip(
                            label = stringResource(R.string.bento_hub_add_hidden),
                            selected = false,
                            onClick = { showHidden = true },
                        )
                        BentoChip(
                            label = stringResource(R.string.bento_hub_reset),
                            selected = true,
                            onClick = {
                                onLayoutChange(BentoTiles.reset(entries.map { it.key }, defaults))
                            },
                        )
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BentoMetrics.gutter, vertical = 6.dp),
            ) {
                val gap = 10.dp
                val rowHeight = 112.dp
                val cellWidth = (maxWidth - gap * (columns - 1).toFloat()) / columns.toFloat()
                val boardHeight = (rowHeight + gap) * totalRows.toFloat() - gap

                fun xOf(col: Int): Dp = (cellWidth + gap) * col.toFloat()
                fun yOf(row: Int): Dp = (rowHeight + gap) * row.toFloat()
                fun widthOf(cols: Int): Dp = cellWidth * cols.toFloat() + gap * (cols - 1).toFloat()
                fun heightOf(rows: Int): Dp = rowHeight * rows.toFloat() + gap * (rows - 1).toFloat()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(boardHeight),
                ) {
                    placed.forEachIndexed { placedIndex, item ->
                        val entry = entriesByKey[item.slot.key] ?: return@forEachIndexed
                        val tileCenterPx = with(density) {
                            Offset(
                                x = (xOf(item.col) + widthOf(item.cols) / 2f).toPx(),
                                y = (yOf(item.row) + heightOf(item.rows) / 2f).toPx(),
                            )
                        }
                        key(entry.key) {
                            HubTile(
                                entry = entry,
                                index = visibleKeys.indexOf(entry.key).takeIf { it >= 0 } ?: placedIndex,
                                tall = item.rows > 1,
                                editing = editMode,
                                dragState = dragState,
                                onClick = entry.onClick,
                                onLongPress = { if (!searching) editing = true },
                                onResize = { onLayoutChange(layout.resized(entry.key)) },
                                onHide = { onLayoutChange(layout.without(entry.key)) },
                                onDragStart = {
                                    dragState.key = entry.key
                                    dragState.offset = Offset.Zero
                                },
                                onDrag = { delta -> dragState.offset += delta },
                                onDragEnd = {
                                    val dragged = tileCenterPx + dragState.offset
                                    val nearest = placed.minByOrNull { candidate ->
                                        val center = with(density) {
                                            Offset(
                                                x = (xOf(candidate.col) + widthOf(candidate.cols) / 2f).toPx(),
                                                y = (yOf(candidate.row) + heightOf(candidate.rows) / 2f).toPx(),
                                            )
                                        }
                                        (center - dragged).getDistanceSquared()
                                    }
                                    val fromIndex = placed.indexOfFirst { it.slot.key == entry.key }
                                    val toIndex = placed.indexOfFirst { it.slot.key == nearest?.slot?.key }
                                    dragState.key = null
                                    dragState.offset = Offset.Zero
                                    if (toIndex >= 0 && toIndex != fromIndex) {
                                        onLayoutChange(layout.moved(entry.key, toIndex))
                                    }
                                },
                                onDragCancel = {
                                    dragState.key = null
                                    dragState.offset = Offset.Zero
                                },
                                modifier = Modifier
                                    .offset(x = xOf(item.col), y = yOf(item.row))
                                    .size(width = widthOf(item.cols), height = heightOf(item.rows))
                                    .zIndex(if (dragState.key == entry.key) 1f else 0f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHidden) {
        ModalBottomSheet(
            onDismissRequest = { showHidden = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.bento_hub_hidden_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.ink,
                )
                Spacer(Modifier.height(10.dp))
                if (hiddenKeys.isEmpty()) {
                    Text(
                        text = stringResource(R.string.bento_hub_all_shown),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                    )
                } else {
                    hiddenKeys.forEach { key ->
                        val entry = entriesByKey[key] ?: return@forEach
                        val tone = c.tone(entry.tone)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(c.surface2)
                                .clickable(role = Role.Button) {
                                    onLayoutChange(layout.with(key))
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BentoBadge(
                                iconRes = entry.iconRes,
                                container = tone.container,
                                content = tone.content,
                                size = 36.dp,
                                shape = RoundedCornerShape(12.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (entry.summary.isNotBlank()) {
                                    Text(
                                        text = entry.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_add_24dp),
                                contentDescription = stringResource(R.string.bento_hub_add_tile),
                                tint = c.lime,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    BentoChip(
                        label = stringResource(R.string.bento_hub_done),
                        selected = true,
                        onClick = { showHidden = false },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HubTile(
    entry: BentoHubEntry,
    index: Int,
    tall: Boolean,
    editing: Boolean,
    dragState: HubDragState,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onResize: () -> Unit,
    onHide: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val tone = c.tone(entry.tone)
    val shape = if (tall) BentoShapes.block() else BentoShapes.small()
    val dragging = dragState.key == entry.key
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = modifier
            .graphicsLayer {
                if (dragging) {
                    translationX = dragState.offset.x
                    translationY = dragState.offset.y
                    scaleX = 1.04f
                    scaleY = 1.04f
                    shadowElevation = 14.dp.toPx()
                }
            }
            .clip(shape)
            .background(tone.container)
            .then(
                if (!editing) {
                    Modifier.combinedClickable(
                        onClick = { currentOnClick() },
                        onLongClick = { currentOnLongPress() },
                        role = Role.Button,
                    )
                } else {
                    Modifier.pointerInput(entry.key) {
                        detectDragGestures(
                            onDragStart = { currentOnDragStart() },
                            onDrag = { change, amount ->
                                change.consume()
                                currentOnDrag(amount)
                            },
                            onDragEnd = { currentOnDragEnd() },
                            onDragCancel = { currentOnDragCancel() },
                        )
                    }
                },
            )
            .padding(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BentoBadge(
                    iconRes = entry.iconRes,
                    container = tone.content.copy(alpha = 0.16f),
                    content = tone.content,
                    size = 32.dp,
                    shape = RoundedCornerShape(11.dp),
                )
                Spacer(Modifier.weight(1f))
                if (!editing) {
                    Text(
                        text = (index + 1).toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = tone.content.copy(alpha = 0.55f),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = tone.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.summary.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.summary,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    color = tone.content.copy(alpha = 0.78f),
                    maxLines = if (tall) 4 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (editing) Modifier.padding(end = 28.dp) else Modifier,
                )
            }
        }
        if (editing) {
            BentoIconButton(
                iconRes = R.drawable.ic_delete_24dp,
                label = stringResource(R.string.bento_hub_hide),
                onClick = onHide,
                container = tone.content.copy(alpha = 0.18f),
                content = tone.content,
                size = 30.dp,
                modifier = Modifier.align(Alignment.TopEnd),
            )
            BentoIconButton(
                iconRes = R.drawable.ic_swap_vert_24dp,
                label = stringResource(R.string.bento_hub_resize),
                onClick = onResize,
                container = tone.content.copy(alpha = 0.18f),
                content = tone.content,
                size = 30.dp,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}
