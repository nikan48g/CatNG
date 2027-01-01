package com.v2ray.ang.ui.bento

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

/**
 * One entry of the Bento credit board. [size] and [tone] encode how large the contribution is:
 * the biggest tiles (Wide, Lime/Stage/Violet) go to the projects and people the app is built on,
 * smaller tiles to supporting libraries, fonts and data.
 */
data class BentoCreditTile(
    val key: String,
    val title: String,
    val role: String,
    @DrawableRes val iconRes: Int,
    val tone: BentoToneKind,
    val size: BentoTileSize,
    val onClick: () -> Unit,
)

@Composable
fun BentoCreditBoard(
    tiles: List<BentoCreditTile>,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val columns = if (configuration.screenWidthDp >= 600) 4 else 2
    val placed = remember(tiles, columns) {
        BentoTiles.pack(tiles.map { BentoTileSlot(it.key, it.size) }, columns)
    }
    val tilesByKey = remember(tiles) { tiles.associateBy { it.key } }
    val totalRows = BentoTiles.rowsOf(placed)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        val gap = 10.dp
        val rowHeight = 132.dp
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
            placed.forEachIndexed { index, item ->
                val tile = tilesByKey[item.slot.key] ?: return@forEachIndexed
                key(tile.key) {
                    CreditTile(
                        tile = tile,
                        index = index,
                        wide = item.cols > 1,
                        tall = item.rows > 1,
                        modifier = Modifier
                            .offset(x = xOf(item.col), y = yOf(item.row))
                            .size(width = widthOf(item.cols), height = heightOf(item.rows)),
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditTile(
    tile: BentoCreditTile,
    index: Int,
    wide: Boolean,
    tall: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = Bento.colors
    val tone = c.tone(tile.tone)
    val shape = when {
        wide -> BentoShapes.tile(prominent = true)
        tall -> BentoShapes.block()
        else -> BentoShapes.small()
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "credit-tile-press",
    )
    val description = "${tile.title} — ${tile.role}"

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(tone.container)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = source,
                indication = ripple(color = tone.content),
                role = Role.Button,
                onClick = tile.onClick,
            )
            .padding(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BentoBadge(
                    iconRes = tile.iconRes,
                    container = tone.content.copy(alpha = 0.16f),
                    content = tone.content,
                    size = 32.dp,
                    shape = RoundedCornerShape(11.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = tone.content.copy(alpha = 0.55f),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = if (wide) 16.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = tone.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (tile.role.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tile.role,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    ),
                    color = tone.content.copy(alpha = 0.78f),
                    maxLines = if (tall) 4 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
