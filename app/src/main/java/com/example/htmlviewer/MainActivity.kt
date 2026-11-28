package com.example.htmlviewer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.viewModels
import com.example.htmlviewer.ui.HtmlViewerApp
import com.example.htmlviewer.ui.HtmlViewerTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ViewerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openFile = registerForActivityResult(OpenHtmlFile()) { uri ->
            if (uri != null) viewModel.openFile(uri, remember = true)
        }
        val openTree = registerForActivityResult(OpenGrantedTree()) { uri ->
            if (uri != null) viewModel.openTree(uri)
        }
        if (savedInstanceState == null) handleViewIntent(intent)
        setContent {
            HtmlViewerTheme {
                HtmlViewerApp(
                    vm = viewModel,
                    onOpenFile = { openFile.launch(Unit) },
                    onOpenFolder = { openTree.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)) },
                    onOpenUsb = {
                        val root = viewModel.usbRootOrChoose()
                        if (root != null) openTree.launch(usbTreeIntent(root))
                    },
                    onOpenUsbVolume = { root -> openTree.launch(usbTreeIntent(root)) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHostResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (uri.scheme != "content") return
        viewModel.openFile(uri, remember = true)
    }
}

private class OpenHtmlFile : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/html"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "text/html",
                    "application/xhtml+xml",
                    "text/plain",
                    "application/octet-stream",
                ),
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        if (resultCode != Activity.RESULT_OK) return null
        return intent?.data
    }
}

private fun usbTreeIntent(rootUri: String): Intent {
    return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        .putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(rootUri))
}

private class OpenGrantedTree : ActivityResultContract<Intent, Uri?>() {
    override fun createIntent(context: Context, input: Intent): Intent {
        return Intent(input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        if (resultCode != Activity.RESULT_OK) return null
        return intent?.data
    }
}
