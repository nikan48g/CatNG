package com.v2ray.ang.ui.mobile

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.FormTextField
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.server.AetherLogPanel
import com.v2ray.ang.ui.mobile.server.ProgressMark
import com.v2ray.ang.vm.ResolverEditViewModel

/**
 * "New Resolver" page, also used to edit a custom resolver list: remark, resolver list, a scan
 * button that probes the listed resolvers and a log panel like the Aether pages.
 */
class ResolverEditActivity : BaseComponentActivity() {
    private val editListId by lazy { intent.getStringExtra(EXTRA_LIST_ID)?.takeIf { it.isNotBlank() } }

    private val viewModel: ResolverEditViewModel by viewModels {
        ResolverEditViewModel.factory(editListId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        val context = LocalContext.current
        val name by viewModel.name.collectAsStateWithLifecycle()
        val text by viewModel.text.collectAsStateWithLifecycle()
        val log by viewModel.log.collectAsStateWithLifecycle()
        val scanning by viewModel.isScanning.collectAsStateWithLifecycle()
        val error by viewModel.error.collectAsStateWithLifecycle()
        val savedId by viewModel.savedId.collectAsStateWithLifecycle()
        val scrollState = rememberScrollState()

        LaunchedEffect(error) {
            error?.let {
                context.toastError(it)
                viewModel.clearError()
            }
        }
        LaunchedEffect(savedId) {
            savedId?.let { id ->
                setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_RESULT_ID, id))
                finish()
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = {
                AppTopBar(
                    title = stringResource(
                        if (editListId == null) R.string.resolver_title_new else R.string.resolver_title_edit
                    ),
                    onBackClick = { finish() },
                    isLoading = scanning,
                    actions = {
                        IconButton(onClick = viewModel::save, enabled = !scanning) {
                            Icon(
                                painterResource(R.drawable.ic_fab_check),
                                contentDescription = stringResource(R.string.acc_save)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(scrollState)
                    .verticalScrollbar(scrollState)
                    .padding(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormTextField(
                    label = stringResource(R.string.resolver_lab_name),
                    value = name,
                    onValueChange = viewModel::setName,
                    enabled = !scanning,
                    maxLines = 1,
                )
                FormTextField(
                    label = stringResource(R.string.resolver_lab_list),
                    value = text,
                    onValueChange = viewModel::setText,
                    enabled = !scanning,
                    keyboardType = KeyboardType.Uri,
                    maxLines = 10,
                    supportingText = stringResource(R.string.resolver_list_hint),
                )
                Button(
                    onClick = viewModel::startScan,
                    enabled = !scanning && text.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    if (scanning) ProgressMark()
                    Text(
                        stringResource(
                            if (scanning) R.string.resolver_action_scanning else R.string.resolver_action_scan
                        )
                    )
                }
                if (scanning) {
                    TextButton(
                        onClick = viewModel::cancelScan,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
                AetherLogPanel(
                    entries = log,
                    emptyText = R.string.resolver_log_empty,
                )
                NavigationBarsSpacer()
            }
        }
    }

    companion object {
        const val EXTRA_LIST_ID = "resolverListId"
        const val EXTRA_RESULT_ID = "resolverListResultId"
    }
}
