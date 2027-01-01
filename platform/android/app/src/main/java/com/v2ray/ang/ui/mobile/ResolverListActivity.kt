package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.core.ResolverList
import com.v2ray.ang.core.displayName
import com.v2ray.ang.ui.bento.Bento
import com.v2ray.ang.ui.bento.BentoBadge
import com.v2ray.ang.ui.bento.BentoCard
import com.v2ray.ang.ui.bento.BentoDestination
import com.v2ray.ang.ui.bento.BentoDock
import com.v2ray.ang.ui.bento.BentoDockReservedHeight
import com.v2ray.ang.ui.bento.BentoIconButton
import com.v2ray.ang.ui.bento.BentoNavigator
import com.v2ray.ang.ui.bento.BentoPill
import com.v2ray.ang.ui.bento.BentoShapes
import com.v2ray.ang.ui.bento.rememberBentoDockTabs
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.DeleteConfirmDialog
import com.v2ray.ang.vm.ResolverListViewModel

/** Sidebar "Resolvers" page: lists the built-in WhiteDNS resolver list and custom ones. */
class ResolverListActivity : BaseComponentActivity() {
    private val viewModel: ResolverListViewModel by viewModels { ResolverListViewModel.Factory }

    private val editorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        ResolverListScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
            onAddClick = { editorLauncher.launch(Intent(this, ResolverEditActivity::class.java)) },
            onEditClick = { list ->
                editorLauncher.launch(
                    Intent(this, ResolverEditActivity::class.java)
                        .putExtra(ResolverEditActivity.EXTRA_LIST_ID, list.id)
                )
            },
        )
    }

    override fun onResume() {
        super.onResume()
        com.v2ray.ang.ui.bento.BentoPendingSettings.applyPendingRestart(this)
        viewModel.reload()
    }
}

@Composable
private fun ResolverListScreen(
    viewModel: ResolverListViewModel,
    onBackClick: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (ResolverList) -> Unit,
) {
    val context = LocalContext.current
    val c = Bento.colors
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<ResolverList?>(null) }
    val dockTabs = rememberBentoDockTabs()
    val dockReserved = BentoDockReservedHeight()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.title_resolvers),
                    onBackClick = onBackClick,
                    actions = {
                        BentoIconButton(
                            iconRes = R.drawable.ic_add_plain_24dp,
                            label = stringResource(R.string.resolver_add),
                            onClick = onAddClick,
                            container = c.surface,
                            content = c.ink,
                        )
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = dockReserved + 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(items = lists, key = { _, list -> list.id }) { _, list ->
                    ResolverListRow(
                        list = list,
                        onEdit = { onEditClick(list) },
                        onDelete = { deleteTarget = list },
                    )
                }
            }
        }
        BentoDock(
            tabs = dockTabs,
            current = BentoDestination.Resolvers,
            onSelect = { destination ->
                if (destination != BentoDestination.Resolvers) {
                    BentoNavigator.open(context, destination)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            message = stringResource(R.string.resolver_delete_confirm),
            itemName = target.displayName(context),
            onConfirm = {
                deleteTarget = null
                viewModel.delete(target.id)
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun ResolverListRow(
    list: ResolverList,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val c = Bento.colors
    BentoCard(
        tone = if (list.builtIn) c.homeTone else c.surfaceTone,
        shape = BentoShapes.small(),
        modifier = Modifier.fillMaxWidth(),
        onClick = if (list.builtIn) null else onEdit,
        contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BentoBadge(
                iconRes = R.drawable.ic_dns_24dp,
                container = if (list.builtIn) c.stage else c.surface2,
                content = if (list.builtIn) c.goodOnStage else c.muted,
                size = 42.dp,
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = list.displayName(context),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (list.builtIn) {
                        Spacer(Modifier.width(8.dp))
                        BentoPill(
                            text = stringResource(R.string.resolver_builtin_badge),
                            container = c.stage,
                            content = c.onStage,
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
                Text(
                    text = stringResource(R.string.resolver_count, list.count),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!list.builtIn) {
                BentoIconButton(
                    iconRes = R.drawable.ic_edit_24dp,
                    label = stringResource(R.string.acc_edit),
                    onClick = onEdit,
                    container = Color.Transparent,
                    content = c.muted,
                    size = 38.dp,
                )
                BentoIconButton(
                    iconRes = R.drawable.ic_delete_24dp,
                    label = stringResource(R.string.acc_delete),
                    onClick = onDelete,
                    container = Color.Transparent,
                    content = c.muted,
                    size = 38.dp,
                )
            }
        }
    }
}
