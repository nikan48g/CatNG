package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoBackButton
import com.v2ray.ang.ui.bento.BentoIconButton
import com.v2ray.ang.ui.bento.BentoPill
import com.v2ray.ang.ui.bento.BentoSearchField
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainStatus

@Composable
fun BentoHomeTopBar(
    isRunning: Boolean,
    status: MainStatus,
) {
    val c = Bento.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 27.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        BentoStatusPill(isRunning = isRunning, status = status)
    }
}

@Composable
fun MainTopBar(
    isLoading: Boolean,
    isRunning: Boolean,
    status: MainStatus,
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    onSearchToggle: (Boolean) -> Unit,
    onAction: (MainAction) -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
) {
    val c = Bento.colors
    var showImportMenu by remember { mutableStateOf(false) }
    var addMenuScreen by remember { mutableStateOf(AddMenuScreen()) }
    var showMenu by remember { mutableStateOf(false) }
    val importMenuScrollState = rememberScrollState()
    val moreMenuScrollState = rememberScrollState()
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val maxMenuHeight = LocalConfiguration.current.screenHeightDp.dp - statusBarHeight - navBarHeight - 20.dp
    val menuColor = c.surface2

    if (showSearch) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BentoBackButton(onClick = onSearchClose)
            BentoSearchField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = stringResource(R.string.menu_item_search),
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                BentoStatusPill(
                    isRunning = isRunning,
                    status = status,
                    onClick = { onAction(MainAction.TestCurrentServer) },
                )
                BentoIconButton(
                    iconRes = R.drawable.ic_search_24dp,
                    label = stringResource(R.string.acc_search),
                    onClick = { onSearchToggle(true) },
                    container = c.surface,
                    content = c.ink,
                    size = 40.dp,
                )
                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                    BentoIconButton(
                        iconRes = R.drawable.ic_add_plain_24dp,
                        label = stringResource(R.string.acc_add),
                        onClick = {
                            addMenuScreen = AddMenuScreen()
                            showImportMenu = true
                        },
                        container = c.surface,
                        content = c.ink,
                        size = 40.dp,
                    )
                    LaunchedEffect(addMenuScreen) { importMenuScrollState.scrollTo(0) }
                    DropdownMenu(
                        expanded = showImportMenu,
                        onDismissRequest = {
                            showImportMenu = false
                            addMenuScreen = AddMenuScreen()
                        },
                        scrollState = importMenuScrollState,
                        containerColor = menuColor,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .heightIn(max = maxMenuHeight)
                            .verticalScrollbar(importMenuScrollState),
                    ) {
                        MainAddMenuContent(
                            screen = addMenuScreen,
                            onNavigate = { addMenuScreen = it },
                            onAction = { action ->
                                showImportMenu = false
                                addMenuScreen = AddMenuScreen()
                                onAction(action)
                            },
                        )
                    }
                }
                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                    BentoIconButton(
                        iconRes = R.drawable.ic_more_vert_24dp,
                        label = stringResource(R.string.acc_more),
                        onClick = { showMenu = true },
                        container = c.surface,
                        content = c.ink,
                        size = 40.dp,
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        scrollState = moreMenuScrollState,
                        containerColor = menuColor,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .heightIn(max = maxMenuHeight)
                            .verticalScrollbar(moreMenuScrollState),
                    ) {
                        MoreMenuContent { action ->
                            showMenu = false
                            onMoreMenuAction(action)
                        }
                    }
                }
            }
        }
    }
    if (isLoading) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            color = c.lime,
        )
    }
}

@Composable
fun BentoStatusPill(
    isRunning: Boolean,
    status: MainStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val c = Bento.colors
    val label = bentoStatusLabel(isRunning, status)
    val dot = bentoStatusDot(isRunning, status)
    val shape = RoundedCornerShape(20.dp)
    val pillModifier = if (onClick != null) {
        modifier
            .height(40.dp)
            .clip(shape)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.bento_tap_test),
                onClick = onClick,
            )
    } else {
        modifier.height(40.dp)
    }
    Box(modifier = pillModifier, contentAlignment = Alignment.Center) {
        BentoPill(
            text = label,
            container = c.surface,
            content = c.ink,
            dot = dot,
        )
    }
}
