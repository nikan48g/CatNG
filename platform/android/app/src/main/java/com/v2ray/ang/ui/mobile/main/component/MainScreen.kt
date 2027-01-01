package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.core.ConnectionStatsMonitor
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.bento.BentoDestination
import com.v2ray.ang.ui.bento.BentoDock
import com.v2ray.ang.ui.bento.BentoDockReservedHeight
import com.v2ray.ang.ui.bento.BentoMetrics
import com.v2ray.ang.ui.bento.BentoConnectBar
import com.v2ray.ang.ui.bento.BentoSlideHeight
import com.v2ray.ang.ui.bento.BentoSlideToConnect
import com.v2ray.ang.ui.bento.BentoPreferences
import com.v2ray.ang.ui.bento.MainTab
import com.v2ray.ang.ui.bento.SceneState
import com.v2ray.ang.ui.bento.fastestPicks
import com.v2ray.ang.ui.bento.homeSceneState
import com.v2ray.ang.ui.bento.rememberBentoDockTabs
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val BentoDockGap = 8.dp

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onSelectDestination: (BentoDestination) -> Unit,
    onAction: (MainAction) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val activeProfile by mainViewModel.activeProfile.collectAsStateWithLifecycle()
    val groups = uiState.groups
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()
    val isRunning = uiState.isRunning
    val displayText = mainViewModel.formatStatus(uiState.status)
    val slideText = displayText.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() } ?: displayText
    val selectedGuid = uiState.selectedGuid
    val doubleColumnDisplay = uiState.doubleColumnDisplay
    val confirmRemove = uiState.confirmRemove
    val shareQRCodeBitmap = uiState.shareQRCodeBitmap
    val dockTabs = rememberBentoDockTabs()
    val connectStyle by remember { BentoPreferences.connectStyleFlow() }.collectAsStateWithLifecycle()
    val design by com.v2ray.ang.ui.mobile.compose.ThemeManager.design.collectAsStateWithLifecycle()
    val tabStateHolder = rememberSaveableStateHolder()

    // PattNG: a move of a profile the storage refused is told once, each refusal by its number, so that one set again
    // right after the last was told is told too; the groups are shown anew, as stored.
    val context = LocalContext.current
    val failureText = stringResource(R.string.toast_failure)
    val moveRefusal = uiState.moveRefusal
    LaunchedEffect(moveRefusal) {
        if (moveRefusal != null) {
            context.toastError(failureText)
            onAction(MainAction.MoveRefusalShown(moveRefusal))
        }
    }

    val scope = rememberCoroutineScope()
    var showSearch by rememberSaveable { mutableStateOf(false) }
    val searchQuery = uiState.searchQuery
    var showDelAllConfirm by remember { mutableStateOf(false) }
    var showDelDuplicateConfirm by remember { mutableStateOf(false) }
    var showDelInvalidConfirm by remember { mutableStateOf(false) }
    var showSubscriptionUpdateDialog by remember { mutableStateOf(false) }
    var showRemoveConfirm by rememberSaveable(stateSaver = ServerDeleteTarget.Saver) {
        mutableStateOf<ServerDeleteTarget?>(null)
    }

    var shareTarget by remember { mutableStateOf<Triple<String, ProfileItem, Boolean>?>(null) }
    val removeServer: (String, String) -> Unit = { guid, profileName ->
        if (confirmRemove) {
            showRemoveConfirm = ServerDeleteTarget(guid, profileName)
        } else {
            onAction(MainAction.RemoveServer(guid))
        }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { groups.size.coerceAtLeast(1) }
    )

    LaunchedEffect(groups, uiState.selectedGroupId) {
        if (groups.isEmpty()) return@LaunchedEffect
        val selectedIndex = groups.indexOfFirst { it.id == uiState.selectedGroupId }
            .takeIf { it >= 0 } ?: 0
        if (!pagerState.isScrollInProgress && pagerState.settledPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    val latestGroups by rememberUpdatedState(groups)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val currentGroups = latestGroups
                if (page in currentGroups.indices) {
                    onAction(MainAction.SelectGroup(currentGroups[page].id))
                }
            }
    }

    val monitor = remember(mainViewModel) { ConnectionStatsMonitor() }
    val statsActive =
        selectedTab == MainTab.Home && homeSceneState(isRunning, uiState.status) == SceneState.Connected
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, statsActive) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            monitor.update(this, isRunning = statsActive, connected = statsActive)
            awaitCancellation()
        }
    }
    DisposableEffect(mainViewModel) {
        onDispose { monitor.reset() }
    }
    val stats by monitor.stats.collectAsStateWithLifecycle()

    MainDialogs(
        showDelAllConfirm = showDelAllConfirm,
        onDismissDelAll = { showDelAllConfirm = false },
        onConfirmDelAll = { showDelAllConfirm = false; onAction(MainAction.RemoveAllServers) },
        showDelDuplicateConfirm = showDelDuplicateConfirm,
        onDismissDelDuplicate = { showDelDuplicateConfirm = false },
        onConfirmDelDuplicate = { showDelDuplicateConfirm = false; onAction(MainAction.RemoveDuplicateServers) },
        showDelInvalidConfirm = showDelInvalidConfirm,
        onDismissDelInvalid = { showDelInvalidConfirm = false },
        onConfirmDelInvalid = { showDelInvalidConfirm = false; onAction(MainAction.RemoveInvalidServers) },
        showRemoveConfirm = showRemoveConfirm,
        onDismissRemove = { showRemoveConfirm = null },
        onConfirmRemove = { guid -> showRemoveConfirm = null; onAction(MainAction.RemoveServer(guid)) },
    )

    if (shareTarget != null) {
        val (guid, profile, more) = shareTarget!!
        ShareMethodDialog(
            guid = guid,
            profile = profile,
            more = more,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }
    if (shareQRCodeBitmap != null) {
        QRCodeDialog(bitmap = shareQRCodeBitmap, onDismiss = { onAction(MainAction.DismissQRCodeDialog) })
    }
    if (showSubscriptionUpdateDialog) {
        SubscriptionUpdateDialog(
            onLoadingStateChanged = { loading -> mainViewModel.setLoading(loading) },
            onUpdated = {
                onAction(MainAction.RefreshGroups)
                mainViewModel.refreshSelectedGuid()
            },
            onDismiss = { showSubscriptionUpdateDialog = false }
        )
    }

    val bottomInset = BentoSlideHeight + BentoDockGap + BentoDockReservedHeight()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            topBar = {
                when (selectedTab) {
                    MainTab.Home -> BentoHomeTopBar(
                        isRunning = isRunning,
                        status = uiState.status,
                    )
                    MainTab.Configs -> MainTopBar(
                        isLoading = isLoading,
                        isRunning = isRunning,
                        status = uiState.status,
                        showSearch = showSearch,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { onAction(MainAction.Search(it)) },
                        onSearchClose = {
                            onAction(MainAction.Search(""))
                            showSearch = false
                        },
                        onSearchToggle = { show: Boolean -> showSearch = show },
                        onAction = onAction,
                        onMoreMenuAction = { action ->
                            when (action) {
                                MainMoreMenuAction.RestartService -> onAction(MainAction.RestartService)
                                MainMoreMenuAction.DeleteAll -> showDelAllConfirm = true
                                MainMoreMenuAction.DeleteDuplicate -> showDelDuplicateConfirm = true
                                MainMoreMenuAction.DeleteInvalid -> showDelInvalidConfirm = true
                                MainMoreMenuAction.ExportAll -> onAction(MainAction.ExportAll)
                                MainMoreMenuAction.LocateSelected -> onAction(MainAction.LocateSelectedServer)
                                MainMoreMenuAction.SortByTestResults -> onAction(MainAction.SortByTestResults)
                                MainMoreMenuAction.TestAll -> onAction(MainAction.TestAllServers)
                                MainMoreMenuAction.TestAllRealPing -> onAction(MainAction.TestRealAllServers)
                                MainMoreMenuAction.UpdateSubscriptions -> onAction(MainAction.UpdateSubscriptions)
                                MainMoreMenuAction.UpdateSubscriptionsMore -> showSubscriptionUpdateDialog = true
                            }
                        },
                    )
                }
            },
            floatingActionButton = {},
        ) { innerPadding ->
            val layoutDirection = LocalLayoutDirection.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        top = innerPadding.calculateTopPadding(),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                        bottom = bottomInset,
                    )
            ) {
                when (selectedTab) {
                    MainTab.Home -> tabStateHolder.SaveableStateProvider(MainTab.Home.name) {
                        val groupState by mainViewModel.serverGroupState(uiState.selectedGroupId)
                            .collectAsStateWithLifecycle()
                        val picks = remember(groupState.rows, selectedGuid) {
                            fastestPicks(groupState.rows, selectedGuid)
                        }
                        val onSelectServer: (String) -> Unit = { guid -> onAction(MainAction.SelectServer(guid)) }
                        val onTestCurrent: () -> Unit = { onAction(MainAction.TestCurrentServer) }
                        val onOpenConfigs: () -> Unit = { onSelectTab(MainTab.Configs) }
                        when (design) {
                            "glass" -> GlassHomeScreen(
                                uiState = uiState, activeProfile = activeProfile, stats = stats, picks = picks,
                                onSelectServer = onSelectServer, onTestCurrent = onTestCurrent, onOpenConfigs = onOpenConfigs,
                            )
                            "noir" -> NoirHomeScreen(
                                uiState = uiState, activeProfile = activeProfile, stats = stats, picks = picks,
                                onSelectServer = onSelectServer, onTestCurrent = onTestCurrent, onOpenConfigs = onOpenConfigs,
                            )
                            "pixel" -> PixelHomeScreen(
                                uiState = uiState, activeProfile = activeProfile, stats = stats, picks = picks,
                                onSelectServer = onSelectServer, onTestCurrent = onTestCurrent, onOpenConfigs = onOpenConfigs,
                            )
                            "classic" -> ClassicHomeScreen(
                                uiState = uiState, activeProfile = activeProfile, stats = stats, picks = picks,
                                onSelectServer = onSelectServer, onTestCurrent = onTestCurrent, onOpenConfigs = onOpenConfigs,
                            )
                            else -> BentoHomeScreen(
                                uiState = uiState, activeProfile = activeProfile, stats = stats, picks = picks,
                                onSelectServer = onSelectServer, onTestCurrent = onTestCurrent, onOpenConfigs = onOpenConfigs,
                            )
                        }
                    }
                    MainTab.Configs -> tabStateHolder.SaveableStateProvider(MainTab.Configs.name) {
                        if (groups.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (groups.size > 1) {
                                    GroupTabBar(
                                        groups = groups,
                                        selectedTabIndex = pagerState.currentPage.coerceIn(0, groups.lastIndex),
                                        mainViewModel = mainViewModel,
                                        onTabClick = { targetIndex ->
                                            scope.launch {
                                                pagerState.navigateToPageOptimized(
                                                    targetPage = targetIndex,
                                                    animateAdjacentPage = true
                                                )
                                            }
                                        }
                                    )
                                }

                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    userScrollEnabled = true,
                                    beyondViewportPageCount = 1,
                                    key = { page -> groups.getOrNull(page)?.id ?: "group-page-$page" }
                                ) { page ->
                                    val group = groups.getOrNull(page) ?: return@HorizontalPager

                                    GroupPagerPage(
                                        groupId = group.id,
                                        mainViewModel = mainViewModel,
                                        selectedGuid = selectedGuid,
                                        locateTarget = uiState.locateTarget,
                                        doubleColumnDisplay = doubleColumnDisplay,
                                        searchQuery = searchQuery,
                                        onSelectServer = { guid -> onAction(MainAction.SelectServer(guid)) },
                                        onEditServer = { guid, profile -> onAction(MainAction.EditServer(guid, profile)) },
                                        onShareServer = { guid, profile ->
                                            shareTarget = Triple(guid, profile, false)
                                        },
                                        onMoreServer = { guid, profile ->
                                            shareTarget = Triple(guid, profile, true)
                                        },
                                        onRemoveServer = removeServer,
                                        contentPadding = PaddingValues(bottom = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            BentoConnectBar(
                style = connectStyle,
                displayText = slideText,
                isRunning = isRunning,
                status = uiState.status,
                onToggle = { onAction(MainAction.ToggleService) },
                modifier = Modifier.padding(horizontal = BentoMetrics.gutter),
            )
            Spacer(Modifier.height(BentoDockGap))
            BentoDock(
                tabs = dockTabs,
                current = when (selectedTab) {
                    MainTab.Home -> BentoDestination.Home
                    MainTab.Configs -> BentoDestination.Configs
                },
                onSelect = { destination ->
                    when (destination) {
                        BentoDestination.Home -> onSelectTab(MainTab.Home)
                        BentoDestination.Configs -> onSelectTab(MainTab.Configs)
                        else -> onSelectDestination(destination)
                    }
                },
            )
        }
    }
}
