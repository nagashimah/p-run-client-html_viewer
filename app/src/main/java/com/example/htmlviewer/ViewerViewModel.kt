package com.example.htmlviewer

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.htmlviewer.data.CatalogBridge
import com.example.htmlviewer.data.CatalogReader
import com.example.htmlviewer.data.UsbVolume
import com.example.htmlviewer.data.UsbVolumes
import com.example.htmlviewer.domain.LocalPaths
import com.example.htmlviewer.domain.RemovableVolume
import java.io.Closeable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ViewerScreen {
    data object Home : ViewerScreen

    data class Folder(
        val label: String,
        val pages: List<String>,
        val truncated: Boolean,
    ) : ViewerScreen

    data class Page(
        val path: String,
        val fromFolder: Boolean,
        val folderBacked: Boolean,
    ) : ViewerScreen
}

class ViewerViewModel(application: Application) : AndroidViewModel(application) {
    val bridge = CatalogBridge()

    var screen by mutableStateOf<ViewerScreen>(ViewerScreen.Home)
        private set
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var noticeId by mutableLongStateOf(0L)
        private set
    var recentFileLabel by mutableStateOf<String?>(null)
        private set
    var usbChoices by mutableStateOf<List<UsbVolume>>(emptyList())
        private set

    private val prefs = application.getSharedPreferences("html_viewer", Application.MODE_PRIVATE)
    private val stopWatchingVolumes: Closeable = UsbVolumes.watch(application, ::onVolumeStateChanged)
    private var loadJob: Job? = null
    private var generation = 0
    private var folderLabel = ""
    private var folderPages: List<String> = emptyList()
    private var folderTruncated = false
    private var folderFiles: Map<String, Uri> = emptyMap()
    private var activeUri: Uri? = null

    init {
        // Drop legacy folder-recent prefs; home no longer shows them.
        prefs.edit().remove(KEY_TREE_URI).remove(KEY_TREE_LABEL).apply()
        refreshRecents()
    }

    override fun onCleared() {
        stopWatchingVolumes.close()
        super.onCleared()
    }

    /** One mounted drive opens immediately. Several drives wait for a choice. */
    fun usbRootOrChoose(): String? {
        val volumes = UsbVolumes.mounted(getApplication())
        return when {
            volumes.isEmpty() -> {
                notify("USBメモリが見つかりません。接続してからもう一度開いてください")
                null
            }
            volumes.size == 1 -> volumes.first().rootUri
            else -> {
                usbChoices = volumes
                null
            }
        }
    }

    fun dismissUsbChoices() {
        usbChoices = emptyList()
    }

    fun onHostResume() {
        val uri = activeUri ?: return
        if (screen is ViewerScreen.Home && !busy) return
        val ticket = generation
        viewModelScope.launch {
            val readable = withContext(Dispatchers.IO) {
                CatalogReader.canRead(getApplication(), uri)
            }
            if (readable || ticket != generation || activeUri != uri) return@launch
            abandonToHome(unreadableMessage(uri))
        }
    }

    fun onVolumeStateChanged(rootUri: String, state: String) {
        if (!RemovableVolume.isDisconnected(state)) return
        val current = activeUri ?: return
        if (!RemovableVolume.sameVolume(current.toString(), rootUri)) return
        abandonToHome("USBメモリが取り外されました")
    }

    fun openFile(uri: Uri, remember: Boolean) {
        launchLoad(failureMessage(uri, folder = false)) { ticket ->
            val app = getApplication<Application>()
            val opened = withContext(Dispatchers.IO) {
                val name = CatalogReader.displayName(app.contentResolver, uri)
                if (!CatalogReader.sniffHtml(app.contentResolver, uri, name)) null else name
            }
            if (ticket != generation) return@launchLoad
            if (opened == null) {
                notify("HTMLファイルを選んでください")
                return@launchLoad
            }
            val path = LocalPaths.child("/", opened) ?: "/page.html"
            if (remember) persist(KEY_FILE_URI, KEY_FILE_LABEL, uri, opened)
            folderFiles = emptyMap()
            activeUri = uri
            bridge.files = mapOf(path to uri)
            screen = ViewerScreen.Page(path = path, fromFolder = false, folderBacked = false)
        }
    }

    fun openTree(uri: Uri) {
        launchLoad(failureMessage(uri, folder = true)) { ticket ->
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) { CatalogReader.readTree(app, uri) }
            if (ticket != generation) return@launchLoad
            when (result) {
                CatalogReader.ReadResult.Failed -> notify(failureMessage(uri, folder = true))
                is CatalogReader.ReadResult.Ok -> showTree(uri, result)
            }
        }
    }

    fun reopenRecentFile() {
        val raw = prefs.getString(KEY_FILE_URI, null) ?: return
        openFile(Uri.parse(raw), remember = false)
    }

    fun openPage(path: String) {
        bridge.files = folderFiles
        screen = ViewerScreen.Page(path = path, fromFolder = true, folderBacked = true)
    }

    fun closePage() {
        val current = screen
        screen = if (current is ViewerScreen.Page && current.fromFolder) {
            ViewerScreen.Folder(folderLabel, folderPages, folderTruncated)
        } else {
            ViewerScreen.Home
        }
    }

    fun closeFolder() {
        screen = ViewerScreen.Home
    }

    fun blockNavigation() {
        notify("このリンクは、開いたフォルダの外です")
    }

    private fun showTree(uri: Uri, result: CatalogReader.ReadResult.Ok) {
        activeUri = uri
        folderFiles = result.files
        folderLabel = result.label
        folderTruncated = result.truncated
        folderPages = LocalPaths.htmlPages(result.files.keys)
        bridge.files = result.files
        screen = when {
            folderPages.isEmpty() -> ViewerScreen.Folder(result.label, emptyList(), result.truncated)
            folderPages.size == 1 -> ViewerScreen.Page(
                path = folderPages.first(),
                fromFolder = false,
                folderBacked = true,
            )
            else -> ViewerScreen.Folder(result.label, folderPages, result.truncated)
        }
        when {
            folderPages.isEmpty() -> notify("HTMLファイルがありません")
            result.truncated -> notify("フォルダの一部だけを読み込みました")
        }
    }

    private fun failureMessage(uri: Uri, folder: Boolean): String {
        return if (RemovableVolume.looksRemovable(uri.toString())) {
            "USBメモリを読み取れません。接続を確認してください"
        } else if (folder) {
            "フォルダを読めませんでした"
        } else {
            "ファイルを読めませんでした"
        }
    }

    private fun unreadableMessage(uri: Uri): String {
        return if (RemovableVolume.looksRemovable(uri.toString())) {
            "USBメモリが取り外されました"
        } else {
            "フォルダを読み取れなくなりました"
        }
    }

    private fun abandonToHome(message: String) {
        if (screen is ViewerScreen.Home && !busy) return
        generation += 1
        loadJob?.cancel()
        busy = false
        bridge.files = emptyMap()
        folderFiles = emptyMap()
        folderPages = emptyList()
        activeUri = null
        usbChoices = emptyList()
        screen = ViewerScreen.Home
        notify(message)
    }

    private fun launchLoad(failureMessage: String, block: suspend (ticket: Int) -> Unit) {
        val ticket = ++generation
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            busy = true
            try {
                block(ticket)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (ticket == generation) notify(failureMessage)
            } finally {
                if (ticket == generation) busy = false
            }
        }
    }

    private fun persist(uriKey: String, labelKey: String, uri: Uri, label: String) {
        val resolver = getApplication<Application>().contentResolver
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        val previous = prefs.getString(uriKey, null)?.let(Uri::parse)
        try {
            resolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            return
        }
        if (previous != null && previous != uri) {
            try {
                resolver.releasePersistableUriPermission(previous, flags)
            } catch (_: SecurityException) {
                // The previous grant may already be gone.
            }
        }
        prefs.edit().putString(uriKey, uri.toString()).putString(labelKey, label).apply()
        refreshRecents()
    }

    private fun refreshRecents() {
        recentFileLabel = permittedLabel(KEY_FILE_URI, KEY_FILE_LABEL)
    }

    private fun permittedLabel(uriKey: String, labelKey: String): String? {
        val raw = prefs.getString(uriKey, null) ?: return null
        val uri = Uri.parse(raw)
        val held = getApplication<Application>().contentResolver.persistedUriPermissions.any {
            it.isReadPermission && it.uri == uri
        }
        if (!held) {
            prefs.edit().remove(uriKey).remove(labelKey).apply()
            return null
        }
        return prefs.getString(labelKey, null)
    }

    private fun notify(text: String) {
        notice = text
        noticeId += 1
    }

    private companion object {
        const val KEY_FILE_URI = "file_uri"
        const val KEY_FILE_LABEL = "file_label"
        const val KEY_TREE_URI = "tree_uri"
        const val KEY_TREE_LABEL = "tree_label"
    }
}
