package com.example.htmlviewer.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.htmlviewer.domain.LocalPaths

/** Path to content URI map. Replaced as a whole so readers can keep a stable snapshot. */
class CatalogBridge {
    @Volatile
    var files: Map<String, Uri> = emptyMap()
}

object CatalogReader {
    const val MAX_FILES = 4000
    const val MAX_DEPTH = 16

    sealed interface ReadResult {
        data class Ok(
            val files: Map<String, Uri>,
            val label: String,
            val truncated: Boolean,
        ) : ReadResult

        data object Failed : ReadResult
    }

    fun displayName(resolver: ContentResolver, uri: Uri): String {
        val queried = try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index < 0) null else cursor.getString(index)
            }
        } catch (_: Exception) {
            null
        }
        val raw = queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "page.html"
        return if (LocalPaths.isSafeFileName(raw)) raw else "page.html"
    }

    fun sniffHtml(resolver: ContentResolver, uri: Uri, name: String): Boolean {
        if (LocalPaths.isHtmlFileName(name)) return true
        val head = try {
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(512)
                val count = input.read(buffer)
                if (count <= 0) "" else String(buffer, 0, count, Charsets.ISO_8859_1)
            }
        } catch (_: Exception) {
            null
        } ?: return false
        return LocalPaths.looksLikeHtml(name, head)
    }

    fun readTree(context: Context, treeUri: Uri): ReadResult {
        val root = DocumentFile.fromTreeUri(context, treeUri)
        if (root == null || !root.isDirectory) return ReadResult.Failed
        val files = LinkedHashMap<String, Uri>()
        var truncated = false

        fun walk(directory: DocumentFile, parent: String, depth: Int) {
            if (truncated || files.size >= MAX_FILES) {
                truncated = true
                return
            }
            if (depth > MAX_DEPTH) {
                truncated = true
                return
            }
            val children = directory.listFiles()
            for (child in children) {
                if (files.size >= MAX_FILES) {
                    truncated = true
                    return
                }
                val name = child.name ?: continue
                val path = LocalPaths.child(parent, name) ?: continue
                when {
                    child.isDirectory -> walk(child, path, depth + 1)
                    child.isFile -> files[path] = child.uri
                }
            }
        }

        walk(root, "/", 0)
        val label = root.name?.takeIf { it.isNotBlank() } ?: "フォルダ"
        return ReadResult.Ok(files, label, truncated)
    }

    fun canRead(context: Context, uri: Uri): Boolean {
        return try {
            val tree = DocumentFile.fromTreeUri(context, uri)
            if (tree != null) return tree.exists() && tree.canRead()
            context.contentResolver.openInputStream(uri)?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }
}
