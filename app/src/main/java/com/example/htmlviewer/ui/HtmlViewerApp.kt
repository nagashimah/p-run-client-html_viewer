package com.example.htmlviewer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.htmlviewer.ViewerScreen
import com.example.htmlviewer.ViewerViewModel
import com.example.htmlviewer.domain.LocalPaths

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HtmlViewerApp(
    vm: ViewerViewModel,
    onOpenFile: () -> Unit,
    onOpenFolder: () -> Unit,
    onOpenUsb: () -> Unit,
    onOpenUsbVolume: (String) -> Unit,
) {
    val web = remember { WebController() }
    val snackbar = remember { SnackbarHostState() }
    val screen = vm.screen
    LaunchedEffect(vm.noticeId) {
        val text = vm.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
    }
    BackHandler(enabled = vm.usbChoices.isNotEmpty() || screen !is ViewerScreen.Home) {
        if (vm.usbChoices.isNotEmpty()) {
            vm.dismissUsbChoices()
            return@BackHandler
        }
        when (screen) {
            is ViewerScreen.Page -> if (!web.goBack()) vm.closePage()
            is ViewerScreen.Folder -> vm.closeFolder()
            ViewerScreen.Home -> Unit
        }
    }
    if (vm.usbChoices.isNotEmpty()) {
        UsbPickerDialog(
            volumes = vm.usbChoices.map { it.label to it.rootUri },
            onPick = { root ->
                vm.dismissUsbChoices()
                onOpenUsbVolume(root)
            },
            onDismiss = vm::dismissUsbChoices,
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        },
        topBar = {
            ViewerTopBar(
                screen = screen,
                pageTitle = web.pageTitle,
                canGoForward = web.canGoForward,
                onBack = {
                    val moved = screen is ViewerScreen.Page && web.goBack()
                    if (!moved) {
                        if (screen is ViewerScreen.Page) vm.closePage() else vm.closeFolder()
                    }
                },
                onForward = web::goForward,
                onReload = web::reload,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                ViewerScreen.Home -> HomePane(
                    recentFile = vm.recentFileLabel,
                    enabled = !vm.busy,
                    onOpenFile = onOpenFile,
                    onOpenFolder = onOpenFolder,
                    onOpenUsb = onOpenUsb,
                    onReopenFile = vm::reopenRecentFile,
                )
                is ViewerScreen.Folder -> FolderPane(
                    screen = screen,
                    enabled = !vm.busy,
                    onOpenPage = vm::openPage,
                )
                is ViewerScreen.Page -> PagePane(
                    screen = screen,
                    controller = web,
                    bridge = vm.bridge,
                    onBlocked = vm::blockNavigation,
                )
            }
            if (vm.busy) {
                BusyOverlay()
            }
        }
    }
}

@Composable
private fun UsbPickerDialog(
    volumes: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("USBメモリ", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "表示するドライブを選んでください",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                volumes.forEach { (label, root) ->
                    Surface(
                        onClick = { onPick(root) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(icon = AppIcons.UsbDrive, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewerTopBar(
    screen: ViewerScreen,
    pageTitle: String,
    canGoForward: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
) {
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
        scrolledContainerColor = MaterialTheme.colorScheme.surface,
    )
    val iconColors = IconButtonDefaults.iconButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface,
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
    )
    if (screen is ViewerScreen.Home) return
    Column {
        when (screen) {
            ViewerScreen.Home -> Unit
            is ViewerScreen.Folder -> TopAppBar(
                title = {
                    Text(
                        screen.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, colors = iconColors) {
                        Icon(
                            AppIcons.Close,
                            contentDescription = "閉じる",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                colors = colors,
            )
            is ViewerScreen.Page -> TopAppBar(
                title = {
                    Text(
                        pageTitle.ifEmpty { fileName(screen.path) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, colors = iconColors) {
                        Icon(
                            AppIcons.ArrowBack,
                            contentDescription = "戻る",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onForward,
                        enabled = canGoForward,
                        colors = iconColors,
                    ) {
                        Icon(
                            AppIcons.ArrowForward,
                            contentDescription = "進む",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = onReload, colors = iconColors) {
                        Icon(
                            AppIcons.Refresh,
                            contentDescription = "再読み込み",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                colors = colors,
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun HomePane(
    recentFile: String?,
    enabled: Boolean,
    onOpenFile: () -> Unit,
    onOpenFolder: () -> Unit,
    onOpenUsb: () -> Unit,
    onReopenFile: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Spacer(Modifier.height(20.dp))
            BrandHeader()
            Spacer(Modifier.height(28.dp))
            Text(
                "端末内とUSBメモリのHTMLを、オフラインのまま表示します。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "通信は行いません。フォルダやUSBを開くと、同じツリー内の画像・CSSも表示できます。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))
            ActionGroup {
                ActionRow(
                    icon = AppIcons.HtmlFile,
                    title = "HTMLファイルを開く",
                    subtitle = "単一ファイルを表示",
                    enabled = enabled,
                    onClick = onOpenFile,
                )
                ActionDivider()
                ActionRow(
                    icon = AppIcons.Folder,
                    title = "フォルダを開く",
                    subtitle = "一覧から選んで表示",
                    enabled = enabled,
                    onClick = onOpenFolder,
                )
                ActionDivider()
                ActionRow(
                    icon = AppIcons.UsbDrive,
                    title = "USBメモリを開く",
                    subtitle = "接続中のドライブから表示",
                    enabled = enabled,
                    onClick = onOpenUsb,
                )
            }
            if (recentFile != null) {
                Spacer(Modifier.height(28.dp))
                Text(
                    "前回のファイル",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                ActionGroup {
                    ActionRow(
                        icon = AppIcons.HtmlFile,
                        title = recentFile,
                        subtitle = "ファイル",
                        enabled = enabled,
                        onClick = onReopenFile,
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Brand,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                "Viewer",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "ローカル専用",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ActionGroup(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large,
            ),
    ) {
        Column { content() }
    }
}

@Composable
private fun ActionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val contentAlpha = if (enabled) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = icon, contentDescription = null, alpha = contentAlpha)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f * contentAlpha),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    contentDescription: String?,
    alpha: Float = 1f,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f * alpha)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = alpha),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun FolderPane(
    screen: ViewerScreen.Folder,
    enabled: Boolean,
    onOpenPage: (String) -> Unit,
) {
    if (screen.pages.isEmpty()) {
        EmptyFolderState()
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Text(
                text = if (screen.truncated) {
                    "${screen.pages.size}件（一部）"
                } else {
                    "${screen.pages.size}件"
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(screen.pages, key = { it }) { path ->
            val relative = path.removePrefix("/")
            val name = relative.substringAfterLast('/')
            val directory = relative.substringBeforeLast('/', missingDelimiterValue = "")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, role = Role.Button) { onOpenPage(path) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(icon = AppIcons.HtmlFile, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (directory.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            directory,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun EmptyFolderState() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.EmptyFolder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "HTMLファイルがありません",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "別のフォルダかUSBメモリを開いてください",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PagePane(
    screen: ViewerScreen.Page,
    controller: WebController,
    bridge: com.example.htmlviewer.data.CatalogBridge,
    onBlocked: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (!screen.folderBacked) {
            SingleFileBanner()
        }
        LocalHtmlView(
            url = LocalPaths.pageUrl(screen.path),
            controller = controller,
            bridge = bridge,
            onBlocked = onBlocked,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun SingleFileBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            "フォルダかUSBを開くと、画像とCSSも表示できます",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun BusyOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Image,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 6.dp,
        ) {
            Box(
                modifier = Modifier.padding(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(36.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun fileName(path: String): String {
    return path.substringAfterLast('/').ifEmpty { "HTML" }
}
